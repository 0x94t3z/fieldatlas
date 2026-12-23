import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { tally, count, toAtlas, readVotes, votesUrl, clock, ago } from '../depack/vote.js';
import { voteTypedData, walletTypedData } from '../depack/vote-sign.js';
import { castVote, listVotes, redisStore, roundKey, MAX_SKEW } from '../server/vote.js';
import { makeVerifier } from '../server/chain.js';
import { privateKeyToAccount } from 'viem/accounts';

const config = JSON.parse(readFileSync(new URL('../depack/vote.json', import.meta.url), 'utf8'));
const choices = ['Physics', 'Algebra'];
const wallet = (n) => `0x${n.toString(16).padStart(40, '0')}`;
const vote = (n, choice, vp, created = 1) => ({ voter: wallet(n), choice, vp, created });

test('votes add up by ATLAS, and each wallet counts once with its last vote', () => {
  const count = tally([vote(1, 1, 100), vote(2, 2, 30), vote(3, 2, 40), vote(1, 2, 100, 5)], { choices, capAtlas: 1e9 });
  assert.deepEqual(count.rows.map((row) => [row.weight, row.wallets]), [[0, 0], [170, 3]]);
  assert.equal(count.wallets, 3);
  assert.equal(count.counted, 170);
  assert.equal(count.winner.name, 'Algebra');
});

test('excluded wallets are dropped whatever their letter case', () => {
  const big = '0xc698865c38eC12b475AA55764d447566dd54c758';
  const count = tally([{ voter: big.toLowerCase(), choice: 1, vp: 5e9, created: 1 }, vote(2, 2, 10)], { choices, capAtlas: 1e9, excluded: [big] });
  assert.equal(count.excludedVotes, 1);
  assert.equal(count.winner.name, 'Algebra');
  assert.equal(count.rows[0].weight, 0);
});

test('no wallet weighs more than the cap', () => {
  const count = tally([vote(1, 1, 5e9), vote(2, 2, 9e8), vote(3, 2, 2e8)], { choices, capAtlas: 1e9 });
  assert.equal(count.rows[0].weight, 1e9);
  assert.deepEqual(count.capped, [wallet(1)]);
  assert.equal(count.winner.name, 'Algebra');
});

test('a tie on ATLAS goes to more wallets; a tie on both has no winner', () => {
  assert.equal(tally([vote(1, 1, 10), vote(2, 2, 5), vote(3, 2, 5)], { choices, capAtlas: 1e9 }).winner.name, 'Algebra');
  assert.equal(tally([vote(1, 1, 10), vote(2, 2, 10)], { choices, capAtlas: 1e9 }).winner, null);
  assert.equal(tally([], { choices, capAtlas: 1e9 }).winner, null);
});

test('malformed votes are skipped', () => {
  const count = tally([
    vote(1, 0, 10), vote(2, 3, 10), vote(3, 1.5, 10), vote(4, 1, 0), vote(5, 1, -2), vote(6, 1, 'x'),
    { voter: 'nobody', choice: 1, vp: 10, created: 1 }, { voter: wallet(7), choice: { 1: 1 }, vp: 10, created: 1 },
  ], { choices, capAtlas: 1e9 });
  assert.equal(count.wallets, 0);
  assert.equal(count.winner, null);
});


// ---------- Signed votes on the server ----------
const T0 = 1_800_000_000;
const open = { ...config, round: { ...config.round, block: 40_000_000, start: T0, end: T0 + 7 * 86400 } };
// A round still waiting for its block and dates, whatever the repository's vote.json says today.
const unset = { ...config, round: { ...config.round, block: null, start: null, end: null } };
const [physics, algebra] = open.round.candidates.map((c) => c.name);
const ATLAS = 10n ** 18n;

function memoryStore() {
  const hashes = new Map();
  return {
    hashes,
    async saveIfNewer(key, field, time, value) {
      const hash = hashes.get(key) ?? new Map();
      hashes.set(key, hash);
      const old = hash.get(field);
      if (old && JSON.parse(old).time >= time) return false;
      hash.set(field, value);
      return true;
    },
    async all(key) { return [...(hashes.get(key)?.values() ?? [])]; },
  };
}

function deps(over = {}) {
  return {
    config: open, store: memoryStore(), now: () => T0 + 100,
    verify: async () => true, balanceAt: async () => 250n * ATLAS, ...over,
  };
}
const ballot = (over = {}) => ({ round: 1, collection: algebra, voter: wallet(1), time: T0 + 90, signature: `0x${'ab'.repeat(65)}`, ...over });

test('a signed vote from a holder is kept with its balance at the round block', async () => {
  const d = deps();
  const seen = [];
  d.verify = async (typed, signature, voter) => { seen.push({ typed, signature, voter }); return true; };
  d.balanceAt = async (voter, block) => { seen.push({ voter, block }); return 250n * ATLAS; };
  const { status, body } = await castVote(ballot(), d);
  assert.equal(status, 200);
  assert.deepEqual(body.vote, { voter: wallet(1), collection: algebra, round: 1, time: T0 + 90, balance: (250n * ATLAS).toString(), signature: ballot().signature });
  assert.deepEqual(seen[0].typed, voteTypedData({ round: 1, collection: algebra, voter: wallet(1), time: T0 + 90 }));
  assert.deepEqual(seen[1], { voter: wallet(1), block: 40_000_000 });
  const listed = await listVotes(1, d);
  assert.equal(listed.status, 200);
  assert.deepEqual(listed.body.votes, [body.vote]);
  assert.equal(listed.body.block, 40_000_000);
});

test('votes are refused outside the rules, before anything is kept', async () => {
  const cases = [
    [{ ...deps(), config: unset }, ballot(), 404, /No vote is open/],
    [deps(), ballot({ round: 2 }), 400, /another round/],
    [deps(), ballot({ voter: 'nobody' }), 400, /address/],
    [deps(), ballot({ signature: 'zz' }), 400, /signature/],
    [deps(), ballot({ signature: `0x${'a'.repeat(30000)}` }), 400, /signature/],
    [deps(), ballot({ collection: 'Something else' }), 400, /not in this round/],
    [deps({ now: () => T0 - 1 }), ballot({ time: T0 - 1 }), 403, /not opened/],
    [deps({ now: () => T0 + 8 * 86400 }), ballot({ time: T0 + 8 * 86400 }), 403, /closed/],
    [deps(), ballot({ time: T0 + 100 - MAX_SKEW - 1 }), 400, /clock/],
    [deps(), ballot({ time: T0 + 100 + MAX_SKEW + 1 }), 400, /clock/],
    [deps(), ballot({ time: 'soon' }), 400, /clock/],
    [deps(), ballot({ voter: config.excluded[0].address.toUpperCase().replace('0X', '0x') }), 403, /not counted/],
    [deps({ verify: async () => false }), ballot(), 401, /does not match/],
    [deps({ balanceAt: async () => 0n }), ballot(), 403, /held no ATLAS on Base at block 40000000/],
    [deps({ verify: async () => { throw new Error('rpc down'); } }), ballot(), 502, /Base could not be reached/],
    [deps({ store: { saveIfNewer: async () => { throw new Error('down'); } } }), ballot(), 503, /could not be saved/],
  ];
  for (const [d, input, status, message] of cases) {
    const result = await castVote(input, d);
    assert.equal(result.status, status, `${JSON.stringify(input).slice(0, 80)} -> ${result.body.error}`);
    assert.match(result.body.error, message);
    if (d.store.hashes) assert.equal(d.store.hashes.size, 0);
  }
  assert.equal((await castVote(null, deps())).status, 400);
});

test('a later signature replaces a wallet\'s vote; an older one cannot come back', async () => {
  const d = deps();
  assert.equal((await castVote(ballot({ collection: physics, time: T0 + 50 }), d)).status, 200);
  assert.equal((await castVote(ballot({ collection: algebra, time: T0 + 60 }), d)).status, 200);
  const replay = await castVote(ballot({ collection: physics, time: T0 + 50 }), d);
  assert.equal(replay.status, 409);
  const { body } = await listVotes(1, d);
  assert.deepEqual(body.votes.map((v) => v.collection), [algebra]);
  // The voter's letter case does not make a second vote.
  assert.equal((await castVote(ballot({ voter: wallet(1).toUpperCase().replace('0X', '0x'), time: T0 + 70 }), d)).status, 200);
  assert.equal((await listVotes(1, d)).body.votes.length, 1);
});

test('only the open round can be listed', async () => {
  assert.equal((await listVotes(2, deps())).status, 404);
  assert.equal((await listVotes(1, { ...deps(), config: unset })).status, 404);
});

test('the page counts listed votes by their whole ATLAS', () => {
  assert.equal(toAtlas((1234n * ATLAS + ATLAS / 2n).toString()), 1234.5);
  const votes = [
    { voter: wallet(1), collection: physics, time: 1, balance: (3_000_000_000n * ATLAS).toString() },
    { voter: wallet(2), collection: algebra, time: 2, balance: (400_000_000n * ATLAS).toString() },
    { voter: wallet(3), collection: algebra, time: 3, balance: (350_000_000n * ATLAS).toString() },
    { voter: config.excluded[0].address, collection: physics, time: 4, balance: (9_000_000_000n * ATLAS).toString() },
  ];
  const result = count(open, votes);
  assert.deepEqual(result.rows.map((r) => [r.weight, r.wallets]), [[1e9, 1], [7.5e8, 2]]);
  assert.equal(result.excludedVotes, 1);
  assert.equal(result.winner.name, physics);
});

test('a saved round is read from its file in the site, and an open one from the live list', async () => {
  const asked = [];
  const fetcher = async (url) => { asked.push(url); return new Response(JSON.stringify({ votes: [] })); };
  await readVotes(1, fetcher, 'https://x.test');
  await readVotes(1, fetcher, 'https://x.test', true);
  assert.deepEqual(asked, ['https://x.test/api/vote?round=1', 'https://x.test/depack/votes/round-1.json']);
  assert.equal(votesUrl(3, true), '/depack/votes/round-3.json');
});

test('the live vote list stays at the edge for a minute, so a busy page barely reads the database', async () => {
  const before = { fetch: globalThis.fetch, url: process.env.KV_REST_API_URL, token: process.env.KV_REST_API_TOKEN };
  process.env.KV_REST_API_URL = 'https://redis.test';
  process.env.KV_REST_API_TOKEN = 'test-token';
  globalThis.fetch = async () => new Response(JSON.stringify({ result: [] }));
  try {
    const { GET } = await import('../api/vote.js');
    const response = await GET(new Request(`https://x.test/api/vote?round=${config.round.id}`));
    // With no block set the round is not open, so the answer is a refusal that is never cached.
    if (Number.isInteger(config.round.block)) {
      assert.equal(response.status, 200);
      assert.equal(response.headers.get('cache-control'), 'public, max-age=0, s-maxage=60, stale-while-revalidate=60');
    } else {
      assert.equal(response.status, 404);
      assert.equal(response.headers.get('cache-control'), 'no-store');
    }
    const source = readFileSync(new URL('../api/vote.js', import.meta.url), 'utf8');
    assert.match(source, /'public, max-age=0, s-maxage=60, stale-while-revalidate=60'/);
  } finally {
    globalThis.fetch = before.fetch;
    for (const [key, value] of [['KV_REST_API_URL', before.url], ['KV_REST_API_TOKEN', before.token]]) {
      if (value === undefined) delete process.env[key]; else process.env[key] = value;
    }
  }
});

test('a real wallet signature over the page\'s message is accepted, and a changed vote is not', async () => {
  const account = privateKeyToAccount(`0x${'11'.repeat(32)}`);
  const vote = { round: 1, collection: algebra, voter: account.address, time: T0 + 90 };
  // Sign exactly what the page hands the wallet.
  const fromWallet = JSON.parse(walletTypedData(vote));
  delete fromWallet.types.EIP712Domain;
  const signature = await account.signTypedData(fromWallet);
  const asked = [];
  const client = { verifyTypedData: async () => { asked.push('base'); return false; } };
  const verify = makeVerifier(client);
  assert.equal(await verify(voteTypedData(vote), signature, account.address), true);
  assert.deepEqual(asked, []);
  assert.equal(await verify(voteTypedData({ ...vote, collection: physics }), signature, account.address), false);
  assert.deepEqual(asked, ['base']);
});

test('the Redis store keeps one hash per round and sends one script per vote', async () => {
  const sent = [];
  const fetcher = async (url, { headers, body }) => {
    sent.push({ url, auth: headers.authorization, args: JSON.parse(body) });
    const [command] = JSON.parse(body);
    return { ok: true, json: async () => ({ result: command === 'EVAL' ? 1 : ['0xa', '{"time":1}', '0xb', '{"time":2}'] }) };
  };
  const store = redisStore({ url: 'https://redis.example', token: 'secret-token', fetcher });
  assert.equal(await store.saveIfNewer(roundKey(1), '0xa', 5, '{"time":5}'), true);
  assert.deepEqual(await store.all(roundKey(1)), ['{"time":1}', '{"time":2}']);
  assert.equal(sent[0].auth, 'Bearer secret-token');
  assert.deepEqual(sent[0].args.slice(2), ['1', 'pack-vote:1', '0xa', '5', '{"time":5}']);
  assert.match(sent[0].args[1], /HGET[\s\S]*HSET/);
  assert.deepEqual(sent[1].args, ['HGETALL', 'pack-vote:1']);
  const failing = redisStore({ url: 'u', token: 't', fetcher: async () => ({ ok: false, status: 401, json: async () => ({ error: 'WRONGPASS' }) }) });
  await assert.rejects(failing.all('k'), /WRONGPASS/);
});

test('the round clock and the feed times read at a glance', () => {
  assert.equal(clock(6 * 86400 + 23 * 3600 + 59 * 60), '6d 23h');
  assert.equal(clock(5 * 3600 + 12 * 60 + 30), '5h 12m');
  assert.equal(clock(12 * 60 + 5), '12m');
  assert.equal(clock(20), '1m');
  assert.equal(ago(30), 'just now');
  assert.equal(ago(12 * 60), '12 min ago');
  assert.equal(ago(3 * 3600 + 5), '3 h ago');
  assert.equal(ago(2 * 86400 + 1), '2 d ago');
});

test('vote.json names its rules and wallets', () => {
  assert.equal(config.token, '0xb462a5039a540883508ee37b5cf3999647557ba3');
  assert.ok(config.capAtlas > 0 && config.reward > 0);
  for (const entry of config.excluded) assert.match(entry.address, /^0x[0-9a-fA-F]{40}$/);
  assert.ok(Number.isInteger(config.round.id));
  for (const key of ['block', 'start', 'end']) assert.ok(config.round[key] === null || Number.isInteger(config.round[key]), key);
  if (Number.isInteger(config.round.start)) assert.ok(config.round.end > config.round.start);
  const names = config.round.candidates.map((c) => c.name);
  assert.equal(new Set(names).size, names.length);
  for (const name of names) assert.ok(name.length > 0 && name.length <= 80);
  // A saved round has its file in the site, for the same round and block, with only the round's collections.
  assert.equal(typeof config.round.saved, 'boolean');
  const file = new URL(`../depack/votes/round-${config.round.id}.json`, import.meta.url);
  if (config.round.saved) {
    const saved = JSON.parse(readFileSync(file, 'utf8'));
    assert.equal(saved.round, config.round.id);
    assert.equal(saved.block, config.round.block);
    for (const vote of saved.votes) assert.ok(names.includes(vote.collection), vote.voter);
  } else {
    assert.ok(!existsSync(file), 'a round file exists but vote.json does not say the round is saved');
  }
});

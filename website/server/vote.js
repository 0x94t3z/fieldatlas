// Accepts and lists signed collection votes. Every outside service comes in through `deps`, so the rules here are
// tested without a network: verify(typedData, signature, voter), balanceAt(voter, block) as a BigInt of token units,
// store (see redisStore), and now() in unix seconds.
import { voteTypedData } from '../depack/vote-sign.js';

// A signed vote must reach us within this many seconds of the time it carries, so an old signature cannot be replayed
// later as a fresh vote.
export const MAX_SKEW = 600;
const MAX_SIGNATURE = 20000; // smart-wallet signatures run to a few kilobytes

const reply = (status, body) => ({ status, body });
const refuse = (status, error) => reply(status, { error });

export const roundKey = (id) => `pack-vote:${id}`;

// The round in vote.json, or null while none is open for signing.
function openRound(config) {
  const round = config.round;
  return round && Number.isInteger(round.block) && Number.isInteger(round.start) && Number.isInteger(round.end) ? round : null;
}

export async function castVote(input, { config, verify, balanceAt, store, now }) {
  const round = openRound(config);
  if (!round) return refuse(404, 'No vote is open.');
  if (!input || typeof input !== 'object') return refuse(400, 'The vote could not be read.');
  const { voter, collection, signature } = input;
  const time = Number(input.time);
  if (Number(input.round) !== round.id) return refuse(400, 'This vote is for another round.');
  if (typeof voter !== 'string' || !/^0x[0-9a-fA-F]{40}$/.test(voter)) return refuse(400, 'The wallet address could not be read.');
  if (typeof signature !== 'string' || !/^0x[0-9a-fA-F]+$/.test(signature) || signature.length > MAX_SIGNATURE) {
    return refuse(400, 'The signature could not be read.');
  }
  if (!round.candidates.some((c) => c.name === collection)) return refuse(400, 'That collection is not in this round.');
  const at = now();
  if (at < round.start) return refuse(403, 'Voting has not opened yet.');
  if (at >= round.end) return refuse(403, 'Voting has closed.');
  if (!Number.isInteger(time) || time < round.start || time >= round.end || Math.abs(at - time) > MAX_SKEW) {
    return refuse(400, 'The vote was signed with the wrong time. Check the clock on your device and sign again.');
  }
  const address = voter.toLowerCase();
  if (config.excluded.some((entry) => entry.address.toLowerCase() === address)) return refuse(403, 'This wallet is not counted in the vote.');

  let valid;
  let balance;
  try {
    valid = await verify(voteTypedData({ round: round.id, collection, voter, time }), signature, voter);
    if (valid) balance = await balanceAt(voter, round.block);
  } catch {
    return refuse(502, 'Base could not be reached. Nothing was counted; try again.');
  }
  if (!valid) return refuse(401, 'The signature does not match this wallet.');
  if (balance <= 0n) return refuse(403, `This wallet held no ATLAS on Base at block ${round.block}, when the round opened.`);

  const vote = { voter: address, collection, round: round.id, time, balance: balance.toString(), signature };
  let saved;
  try {
    saved = await store.saveIfNewer(roundKey(round.id), address, time, JSON.stringify(vote));
  } catch {
    return refuse(503, 'The vote could not be saved just now. Try again.');
  }
  if (!saved) return refuse(409, 'A later vote from this wallet is already counted.');
  return reply(200, { vote });
}

export async function listVotes(id, { config, store }) {
  const round = openRound(config);
  if (!round || round.id !== id) return refuse(404, 'No such round.');
  let stored;
  try {
    stored = await store.all(roundKey(id));
  } catch {
    return refuse(503, 'The votes could not be read just now.');
  }
  const votes = stored.map((text) => { try { return JSON.parse(text); } catch { return null; } })
    .filter(Boolean).sort((a, b) => a.time - b.time || a.voter.localeCompare(b.voter));
  return reply(200, { round: id, block: round.block, start: round.start, end: round.end, votes });
}

// Keeps a wallet's newest vote only: the check and the write run as one Redis script, so two votes sent at once
// cannot leave the older one standing.
const SAVE_IF_NEWER = `local cur = redis.call('HGET', KEYS[1], ARGV[1])
if cur then
  local ok, old = pcall(cjson.decode, cur)
  if ok and tonumber(old.time) and tonumber(old.time) >= tonumber(ARGV[2]) then return 0 end
end
redis.call('HSET', KEYS[1], ARGV[1], ARGV[3])
return 1`;

// Upstash Redis over its REST API, which a Vercel function reaches with plain fetch.
export function redisStore({ url, token, fetcher = fetch }) {
  const command = async (args) => {
    const response = await fetcher(url, {
      method: 'POST', headers: { authorization: `Bearer ${token}`, 'content-type': 'application/json' }, body: JSON.stringify(args),
    });
    const body = await response.json().catch(() => ({}));
    if (!response.ok || body.error) throw new Error(body.error ?? `Redis answered ${response.status}`);
    return body.result;
  };
  return {
    async saveIfNewer(key, field, time, value) {
      return (await command(['EVAL', SAVE_IF_NEWER, '1', key, field, String(time), value])) === 1;
    },
    async all(key) {
      const flat = (await command(['HGETALL', key])) ?? [];
      const values = [];
      for (let i = 1; i < flat.length; i += 2) values.push(flat[i]);
      return values;
    },
  };
}

import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

const config = JSON.parse(readFileSync(new URL('../depack/vote.json', import.meta.url), 'utf8'));
const names = config.round.candidates.map((c) => c.name);
const shorts = config.round.candidates.map((c) => c.short ?? c.name);
const wallet = (n) => `0x${n.toString(16).padStart(40, '0')}`;
const units = (atlas) => (BigInt(atlas) * 10n ** 18n).toString();
const now = () => Math.floor(Date.now() / 1000);
const BLOCK = 74000000;
// Test rounds start unsaved whatever the real round is, so they read the faked live list; the saved case opts in.
const roundAt = (start, end) => ({ ...config.round, block: BLOCK, start, end, saved: false });
const openRound = () => roundAt(now() - 3600, now() + 86400 + 120);
const closedRound = () => roundAt(now() - 9 * 86400, now() - 2 * 86400);
// Physics: one wallet at 3B (capped to 1B) and the maintainer's 9B (not counted). Algebra: two wallets, 400M + 350M.
const VOTES = [
  { voter: wallet(1), collection: names[0], time: now() - 9 * 3600, balance: units(3e9) },
  { voter: config.excluded[0].address.toLowerCase(), collection: names[0], time: now() - 8 * 3600, balance: units(9e9) },
  { voter: wallet(2), collection: names[1], time: now() - 5 * 3600, balance: units(4e8) },
  { voter: wallet(3), collection: names[1], time: now() - 2 * 3600, balance: units(3.5e8) },
];
const SIGNATURE = `0x${'5a'.repeat(65)}`;
const VOTER = wallet(0xbeef);

// An ABI-encoded string return, the shape of the ENS Universal Resolver's reverse() first value.
const abiString = (text) => {
  const hex = Buffer.from(text).toString('hex');
  return `0x${(32).toString(16).padStart(64, '0')}${(hex.length / 2).toString(16).padStart(64, '0')}${hex.padEnd(Math.ceil(hex.length / 64) * 64, '0')}`;
};

// Serves vote.json with the given round and answers /api/vote like the function would. Returns what was asked.
// held: the ATLAS Base reports for any wallet at the round's block; without it Base cannot be reached.
// ens: primary names by wallet, answered by the Ethereum endpoint. Basename lookups on Base find no name.
async function fakeVote(page, { round = openRound(), votes = VOTES, listStatus = 200, postReply, held, ens = {} } = {}) {
  const asked = { lists: 0, posts: [], balanceReads: [] };
  await page.route('https://mainnet.base.org/**', (route) => {
    const body = route.request().postDataJSON();
    if (Array.isArray(body)) return route.fulfill({ json: body.map((call) => ({ jsonrpc: '2.0', id: call.id, result: '0x' })) });
    if (held === undefined) return route.abort();
    asked.balanceReads.push(body.params);
    return route.fulfill({ json: { jsonrpc: '2.0', id: 1, result: `0x${BigInt(units(held)).toString(16).padStart(64, '0')}` } });
  });
  await page.route('https://ethereum-rpc.publicnode.com/**', (route) => {
    const data = route.request().postDataJSON().params[0].data;
    const address = `0x${data.slice(10 + 64 * 3, 10 + 64 * 3 + 40)}`;
    if (ens[address]) return route.fulfill({ json: { jsonrpc: '2.0', id: 1, result: abiString(ens[address]) } });
    return route.fulfill({ json: { jsonrpc: '2.0', id: 1, error: { code: 3, message: 'execution reverted' } } });
  });
  await page.route('**/depack/vote.json', (route) => route.fulfill({ json: { ...config, round } }));
  let stored = [...votes];
  await page.route('**/api/vote**', async (route) => {
    const request = route.request();
    if (request.method() === 'POST') {
      const body = request.postDataJSON();
      asked.posts.push(body);
      const reply = postReply ?? { status: 200, json: { vote: { ...body, voter: body.voter.toLowerCase(), balance: units(2e8) } } };
      if (reply.status === 200) stored = [...stored.filter((v) => v.voter !== body.voter.toLowerCase()), reply.json.vote];
      return route.fulfill(reply);
    }
    asked.lists++;
    if (listStatus !== 200) return route.fulfill({ status: listStatus, json: { error: 'down' } });
    return route.fulfill({ json: { round: round.id, block: round.block, start: round.start, end: round.end, votes: stored } });
  });
  return asked;
}

// One EIP-6963 wallet that records every request and signs with a fixed signature.
// allowed: the site was allowed before, so the wallet answers eth_accounts without a prompt.
// second: a second installed wallet that fails any request, so a wrong pick shows.
async function fakeWallet(page, { refuse = false, chain = '0x2105', voter = VOTER, allowed = false, second = false } = {}) {
  await page.addInitScript(({ voter, signature, refuse, chain, allowed, second }) => {
    window.walletCalls = [];
    let current = chain;
    const provider = {
      async request({ method, params }) {
        window.walletCalls.push({ method, params });
        if (method === 'eth_requestAccounts') return [voter];
        if (method === 'eth_accounts') return allowed ? [voter] : [];
        if (method === 'eth_chainId') return current;
        if (method === 'wallet_switchEthereumChain') { current = params[0].chainId; return null; }
        if (method === 'wallet_revokePermissions') return null;
        if (method === 'eth_signTypedData_v4') {
          if (refuse) throw Object.assign(new Error('User rejected'), { code: 4001 });
          return signature;
        }
        throw new Error(`unexpected ${method}`);
      },
    };
    const announce = (uuid, name, rdns, p) => window.dispatchEvent(new CustomEvent('eip6963:announceProvider', {
      detail: Object.freeze({ info: { uuid, name, rdns, icon: '' }, provider: p }),
    }));
    window.addEventListener('eip6963:requestProvider', () => {
      announce('test-wallet', 'Test Wallet', 'test.wallet', provider);
      if (second) announce('other-wallet', 'Other Wallet', 'other.wallet', { async request() { throw new Error('the other wallet was used'); } });
    });
  }, { voter, signature: SIGNATURE, refuse, chain, allowed, second });
}

const remembered = (page) => page.addInitScript(() => localStorage.setItem('depack-wallet', 'test.wallet'));
const methods = async (page) => (await page.evaluate(() => window.walletCalls)).map((c) => c.method);

test('an open round shows the split, the ballot and the round panel, under the published rules', async ({ page }) => {
  await fakeVote(page);
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-round')).toBeVisible();
  await expect(page.locator('.tab[aria-current="page"]')).toHaveText('Vote');
  const rows = page.locator('#vote-list .choice');
  await expect(rows).toHaveCount(2);
  // The 3B wallet counts as 1B; the maintainer's 9B is left out.
  await expect(rows.nth(0).locator('.choice-pct')).toHaveText('57%');
  await expect(rows.nth(0).locator('.choice-figures')).toHaveText(`1B ATLAS · 1 wallet · Request #${config.round.candidates[0].issue}`);
  await expect(rows.nth(1).locator('.choice-figures')).toHaveText(`750M ATLAS · 2 wallets · Request #${config.round.candidates[1].issue}`);
  await expect(rows.nth(0).locator('.choice-link')).toHaveAttribute('href', `https://github.com/0x94t3z/fieldatlas/issues/${config.round.candidates[0].issue}`);
  await expect(page.locator('#vote-split span')).toHaveCount(2);
  await expect(page.locator('#vote-legend')).toHaveText(`57% ${shorts[0]}43% ${shorts[1]}`);
  await expect(page.locator('#vote-state')).toBeHidden();
  await expect(page.locator('#clock-label')).toHaveText(`Round ${config.round.id} closes in`);
  await expect(page.locator('#clock-value')).toHaveText('1d 0h');
  await expect(page.locator('#total-voted')).toHaveText('3 wallets');
  await expect(page.locator('#total-counted')).toHaveText('1.8B');
  // The feed leaves out the excluded wallet and lists the newest first.
  await expect(page.locator('#vote-feed li')).toHaveCount(3);
  await expect(page.locator('#vote-feed li').first()).toHaveText(`0x0000…0003350M${shorts[1]}2 h ago`);
  await expect(page.locator('#vote-sign')).toHaveText('Choose a collection');
  await expect(page.locator('#vote-sign')).toBeDisabled();
  await expect(page.locator('#vote-you')).toContainText('Connect your wallet to see your weight');
  await expect(page.locator('#vote-go')).toHaveAttribute('href', `/api/vote?round=${config.round.id}`);
  await expect(page.locator('#vote-cap')).toHaveText('1,000,000,000 ATLAS');
  await expect(page.locator('#vote-reward')).toHaveText('50,000,000 ATLAS');
  await expect(page.locator('#vote-block')).toHaveText('74,000,000');
  await expect(page.locator('#vote-excluded li')).toHaveCount(config.excluded.length);
});

test('choosing a collection, then signing, sends the round message from the wallet on Base', async ({ page }) => {
  await fakeWallet(page, { chain: '0x1' });
  const asked = await fakeVote(page, { held: 2e8 });
  await page.goto('/depack/vote/');
  await page.getByLabel(names[1]).check();
  await expect(page.locator('#vote-list .choice').nth(1)).toHaveClass(/is-selected/);
  await expect(page.locator('#vote-sign')).toHaveText(`Sign vote: ${names[1]}`);
  await page.locator('#vote-sign').click();
  await expect(page.locator('#vote-status')).toHaveText(`Counted: your vote for ${names[1]}, with 200,000,000 ATLAS held at block 74,000,000.`);
  const calls = await page.evaluate(() => window.walletCalls);
  const order = calls.map((c) => c.method);
  expect(order.indexOf('wallet_switchEthereumChain')).toBeGreaterThan(-1);
  expect(order.indexOf('wallet_switchEthereumChain')).toBeLessThan(order.indexOf('eth_signTypedData_v4'));
  expect(order).not.toContain('eth_sendTransaction');
  const [address, typedJson] = calls.find((c) => c.method === 'eth_signTypedData_v4').params;
  expect(address).toBe(VOTER);
  const typed = JSON.parse(typedJson);
  expect(typed.domain).toEqual({ name: 'Field Atlas collection vote', version: '1', chainId: 8453 });
  expect(typed.primaryType).toBe('Vote');
  expect(typed.message).toMatchObject({ round: config.round.id, collection: names[1], voter: VOTER });
  expect(asked.posts).toEqual([{ round: config.round.id, collection: names[1], voter: VOTER, time: typed.message.time, signature: SIGNATURE }]);
  expect(Math.abs(typed.message.time - now())).toBeLessThan(60);
  expect(asked.balanceReads[0]).toEqual([{ to: config.token, data: `0x70a08231${VOTER.slice(2).padStart(64, '0')}` }, `0x${BLOCK.toString(16)}`]);
  // The page marks the vote, shows the weight, and puts the new vote at the top of the feed.
  await expect(page.locator('#wallet-label')).toHaveText('0x0000…beef');
  await expect(page.locator('#vote-you')).toHaveText('Voting as 0x0000…beef with 200,000,000 ATLAS held at Base block 74,000,000.');
  await expect(page.locator('#vote-list .choice').nth(1).locator('.mine')).toHaveText(' · your vote');
  await expect(page.locator('#vote-sign')).toHaveText('This is your vote');
  await expect(page.locator('#vote-sign')).toHaveClass(/is-done/);
  await expect(page.locator('#vote-feed li').first()).toHaveText(`0x0000…beef200M${shorts[1]}just now`);
  await expect(page.locator('#total-voted')).toHaveText('4 wallets');
  // The live list is cached, so the vote is added on the page rather than read back.
  expect(asked.lists).toBe(1);
  // Picking the other collection offers to change the vote.
  await page.getByLabel(names[0]).check();
  await expect(page.locator('#vote-sign')).toHaveText(`Change vote to ${names[0]}`);
});

test('a wallet with an ENS name shows the name, in the header, the weight line and the feed', async ({ page }) => {
  await remembered(page);
  await fakeWallet(page, { allowed: true });
  await fakeVote(page, { held: 2e8, ens: { [VOTER]: 'holder.eth', [wallet(2)]: 'early.eth' } });
  await page.goto('/depack/vote/');
  await expect(page.locator('#wallet-label')).toHaveText('holder.eth');
  await expect(page.locator('#vote-you')).toHaveText('Voting as holder.eth with 200,000,000 ATLAS held at Base block 74,000,000.');
  await expect(page.locator('#vote-feed .feed-who')).toHaveText(['0x0000…0003', 'early.eth', '0x0000…0001']);
  await page.locator('#wallet-button').click();
  await expect(page.locator('#wallet-title')).toHaveText('holder.eth');
  await expect(page.locator('#wallet-address')).toHaveText('0x0000…beef');
});

test('a wallet allowed on the Wanted tab reconnects here without a prompt, and sees its capped weight', async ({ page }) => {
  await remembered(page);
  await fakeWallet(page, { allowed: true });
  await fakeVote(page, { held: 3e9 });
  await page.goto('/depack/vote/');
  await expect(page.locator('#wallet-label')).toHaveText('0x0000…beef');
  await expect(page.locator('#vote-you')).toHaveText('Voting as 0x0000…beef with 3,000,000,000 ATLAS held at Base block 74,000,000. It counts as 1,000,000,000 ATLAS, the most any wallet counts for.');
  expect(await methods(page)).not.toContain('eth_requestAccounts');
  await page.locator('#wallet-button').click();
  await expect(page.locator('#wallet-atlas')).toHaveText('3,000,000,000 ATLAS');
  await page.locator('#wallet-disconnect').click();
  await expect(page.locator('#wallet-label')).toHaveText('Connect wallet');
  await expect(page.locator('#vote-you')).toContainText('Connect your wallet');
});

test('a wallet that held no ATLAS learns it before signing anything', async ({ page }) => {
  await remembered(page);
  await fakeWallet(page, { allowed: true });
  await fakeVote(page, { held: 0 });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-you')).toHaveText('0x0000…beef held no ATLAS at Base block 74,000,000, when the round opened, so it cannot vote this round. ATLAS that arrives later counts from the next round.');
  await expect(page.getByLabel(names[0])).toBeDisabled();
  await expect(page.locator('#vote-sign')).toBeDisabled();
});

test('an excluded wallet is told it does not vote, and is never asked to sign', async ({ page }) => {
  await remembered(page);
  await fakeWallet(page, { allowed: true, voter: config.excluded[0].address.toLowerCase() });
  await fakeVote(page, { held: 5e9 });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-you')).toContainText('is a maintainer or pool wallet, so it does not vote.');
  await expect(page.getByLabel(names[0])).toBeDisabled();
  await expect(page.locator('#vote-sign')).toBeDisabled();
  expect(await methods(page)).not.toContain('eth_signTypedData_v4');
});

test('with several wallets installed, signing asks which one, then signs with it', async ({ page }) => {
  await fakeWallet(page, { second: true });
  const asked = await fakeVote(page, { held: 2e8 });
  await page.goto('/depack/vote/');
  await page.getByLabel(names[0]).check();
  await page.locator('#vote-sign').click();
  const card = page.locator('#wallet');
  await expect(card).toBeVisible();
  await expect(card.locator('.wallet')).toHaveText(['Test Wallet', 'Other Wallet']);
  await card.getByRole('button', { name: 'Test Wallet' }).click();
  await expect(card).toBeHidden();
  await expect(page.locator('#vote-status')).toHaveText(`Counted: your vote for ${names[0]}, with 200,000,000 ATLAS held at block 74,000,000.`);
  expect(asked.posts).toHaveLength(1);
});

test('closing the wallet chooser cancels quietly and keeps the choice', async ({ page }) => {
  await fakeWallet(page, { second: true });
  const asked = await fakeVote(page);
  await page.goto('/depack/vote/');
  await page.getByLabel(names[0]).check();
  await page.locator('#vote-sign').click();
  await page.locator('#wallet-close').click();
  await expect(page.locator('#vote-sign')).toBeEnabled();
  await expect(page.locator('#vote-sign')).toHaveText(`Sign vote: ${names[0]}`);
  await expect(page.getByLabel(names[0])).toBeChecked();
  expect(asked.posts).toEqual([]);
});

test('a refused signature is said plainly, and nothing is sent', async ({ page }) => {
  await fakeWallet(page, { refuse: true });
  const asked = await fakeVote(page);
  await page.goto('/depack/vote/');
  await page.getByLabel(names[0]).check();
  await page.locator('#vote-sign').click();
  await expect(page.locator('#vote-status')).toHaveText('Cancelled in the wallet.');
  expect(asked.posts).toEqual([]);
  await expect(page.locator('#vote-sign')).toBeEnabled();
});

test('the server\'s reason is shown when a vote is not counted', async ({ page }) => {
  await fakeWallet(page);
  await fakeVote(page, { postReply: { status: 403, json: { error: `This wallet held no ATLAS on Base at block ${BLOCK}, when the round opened.` } } });
  await page.goto('/depack/vote/');
  await page.getByLabel(names[0]).check();
  await page.locator('#vote-sign').click();
  await expect(page.locator('#vote-status')).toHaveText(`This wallet held no ATLAS on Base at block ${BLOCK}, when the round opened.`);
  await expect(page.locator('#total-voted')).toHaveText('3 wallets');
});

test('a saved round is read from its file in the site, never from the database', async ({ page }) => {
  const asked = await fakeVote(page, { round: { ...closedRound(), saved: true } });
  let files = 0;
  await page.route(`**/depack/votes/round-${config.round.id}.json`, (route) => {
    files++;
    const r = closedRound();
    return route.fulfill({ json: { round: config.round.id, block: r.block, start: r.start, end: r.end, votes: VOTES } });
  });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-state')).toHaveText(`Closed. ${names[0]} won and becomes a 50,000,000 ATLAS reward from the contributor pool.`);
  await expect(page.locator('#vote-go')).toHaveAttribute('href', `/depack/votes/round-${config.round.id}.json`);
  expect(files).toBe(1);
  expect(asked.lists).toBe(0);
});

test('a closed round names the winner, with no ballot to sign', async ({ page }) => {
  await fakeVote(page, { round: closedRound() });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-state')).toHaveText(`Closed. ${names[0]} won and becomes a 50,000,000 ATLAS reward from the contributor pool.`);
  await expect(page.locator('.choice.is-winner')).toHaveCount(1);
  await expect(page.locator('.choice.is-winner')).toContainText(names[0]);
  await expect(page.locator('#vote-list input')).toHaveCount(0);
  await expect(page.locator('#vote-sign')).toBeHidden();
  await expect(page.locator('#clock-value')).toHaveText('Closed');
});

test('a closed tie has no winner', async ({ page }) => {
  const tie = [{ voter: wallet(1), collection: names[0], time: 1, balance: units(5) }, { voter: wallet(2), collection: names[1], time: 2, balance: units(5) }];
  await fakeVote(page, { round: closedRound(), votes: tie });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-state')).toHaveText('Closed with no winner. The round runs again.');
  await expect(page.locator('.choice.is-winner')).toHaveCount(0);
});

test('a round not yet open says when it opens, with no ballot to sign', async ({ page }) => {
  await fakeVote(page, { round: roundAt(now() + 3 * 3600 + 150, now() + 86400) });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-state')).toContainText('Voting opens');
  await expect(page.locator('#clock-label')).toHaveText(`Round ${config.round.id} opens in`);
  await expect(page.locator('#clock-value')).toHaveText('3h 2m');
  await expect(page.locator('#vote-sign')).toBeHidden();
});

test('with no round set the page says no vote is open, and the vote list is not asked for', async ({ page }) => {
  const asked = await fakeVote(page, { round: { ...config.round, block: null, start: null, end: null } });
  await page.goto('/depack/vote/');
  await page.waitForLoadState('networkidle');
  await expect(page.locator('#vote-none')).toBeVisible();
  await expect(page.locator('#vote-round')).toBeHidden();
  expect(asked.lists).toBe(0);
});

test('when the votes cannot be read the page says so', async ({ page }) => {
  await fakeVote(page, { listStatus: 503 });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-state')).toHaveText('The vote could not be read just now. Try again later.');
});

test('the vote fits a phone screen', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await remembered(page);
  await fakeWallet(page, { allowed: true });
  await fakeVote(page, { held: 2e8 });
  await page.goto('/depack/vote/');
  await expect(page.locator('#vote-list .choice')).toHaveCount(2);
  await page.locator('#pack-vote details summary').click();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
});

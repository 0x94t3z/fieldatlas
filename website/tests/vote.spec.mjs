import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

const config = JSON.parse(readFileSync(new URL('../depack/vote.json', import.meta.url), 'utf8'));
const names = config.round.candidates.map((c) => c.name);
const wallet = (n) => `0x${n.toString(16).padStart(40, '0')}`;
const units = (atlas) => (BigInt(atlas) * 10n ** 18n).toString();
const now = () => Math.floor(Date.now() / 1000);
const BLOCK = 74000000;
const roundAt = (start, end) => ({ ...config.round, block: BLOCK, start, end });
const openRound = () => roundAt(now() - 3600, now() + 86400);
const closedRound = () => roundAt(now() - 9 * 86400, now() - 2 * 86400);
// Physics: one wallet at 3B (capped to 1B) and the maintainer's 9B (not counted). Algebra: two wallets, 400M + 350M.
const VOTES = [
  { voter: wallet(1), collection: names[0], time: 1, balance: units(3e9) },
  { voter: config.excluded[0].address.toLowerCase(), collection: names[0], time: 2, balance: units(9e9) },
  { voter: wallet(2), collection: names[1], time: 3, balance: units(4e8) },
  { voter: wallet(3), collection: names[1], time: 4, balance: units(3.5e8) },
];
const SIGNATURE = `0x${'5a'.repeat(65)}`;
const VOTER = wallet(0xbeef);

// Serves vote.json with the given round and answers /api/vote like the function would. Returns what was asked.
async function fakeVote(page, { round = openRound(), votes = VOTES, listStatus = 200, postReply } = {}) {
  const asked = { lists: 0, posts: [] };
  await page.route('https://mainnet.base.org/**', (route) => route.abort());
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
async function fakeWallet(page, { refuse = false, chain = '0x2105' } = {}) {
  await page.addInitScript(({ voter, signature, refuse, chain }) => {
    window.walletCalls = [];
    let current = chain;
    const provider = {
      async request({ method, params }) {
        window.walletCalls.push({ method, params });
        if (method === 'eth_requestAccounts') return [voter];
        if (method === 'eth_chainId') return current;
        if (method === 'wallet_switchEthereumChain') { current = params[0].chainId; return null; }
        if (method === 'eth_signTypedData_v4') {
          if (refuse) throw Object.assign(new Error('User rejected'), { code: 4001 });
          return signature;
        }
        throw new Error(`unexpected ${method}`);
      },
    };
    const announce = () => window.dispatchEvent(new CustomEvent('eip6963:announceProvider', {
      detail: Object.freeze({ info: { uuid: 'test-wallet', name: 'Test Wallet', rdns: 'test.wallet', icon: '' }, provider }),
    }));
    window.addEventListener('eip6963:requestProvider', announce);
  }, { voter: VOTER, signature: SIGNATURE, refuse, chain });
}

test('an open round shows each collection by the ATLAS behind it, under the published rules', async ({ page }) => {
  await fakeVote(page);
  await page.goto('/depack/wanted/');
  const section = page.locator('#pack-vote');
  await expect(section).toBeVisible();
  const rows = section.locator('.choice');
  await expect(rows).toHaveCount(2);
  // The 3B wallet counts as 1B; the maintainer's 9B is left out.
  await expect(rows.nth(0)).toContainText(names[0]);
  await expect(rows.nth(0).locator('.choice-figures')).toHaveText('1B ATLAS · 1 wallet · 57%');
  await expect(rows.nth(1).locator('.choice-figures')).toHaveText('750M ATLAS · 2 wallets · 43%');
  await expect(rows.nth(0).locator('.choice-link')).toHaveAttribute('href', `https://github.com/0x94t3z/fieldatlas/issues/${config.round.candidates[0].issue}`);
  await expect(rows.locator('.choice-vote')).toHaveCount(2);
  await expect(section.locator('#vote-state')).toContainText('Voting closes');
  await expect(section.locator('#vote-state')).toContainText(`Base block ${BLOCK}, when the round opened`);
  await expect(section.locator('#vote-counted')).toHaveText('3 wallets counted, 1.8B ATLAS in all.');
  await expect(section.locator('#vote-go')).toHaveAttribute('href', `/api/vote?round=${config.round.id}`);
  await expect(section.locator('.is-winner')).toHaveCount(0);
  await expect(section.locator('#vote-cap')).toHaveText('1,000,000,000 ATLAS');
  await expect(section.locator('#vote-reward')).toHaveText('50,000,000 ATLAS');
  await expect(section.locator('#vote-block')).toHaveText(String(BLOCK));
  await expect(section.locator('#vote-excluded li')).toHaveCount(config.excluded.length);
});

test('voting signs the round message in the wallet, on Base, and sends it to be counted', async ({ page }) => {
  await fakeWallet(page, { chain: '0x1' });
  const asked = await fakeVote(page);
  await page.goto('/depack/wanted/');
  await page.getByRole('button', { name: `Vote for ${names[1]}` }).click();
  await expect(page.locator('#vote-status')).toHaveText(`Counted: your vote for ${names[1]}, with 200,000,000 ATLAS held at block ${BLOCK}.`);
  const calls = await page.evaluate(() => window.walletCalls);
  const methods = calls.map((c) => c.method);
  expect(methods).toContain('wallet_switchEthereumChain');
  expect(methods.indexOf('wallet_switchEthereumChain')).toBeLessThan(methods.indexOf('eth_signTypedData_v4'));
  expect(methods).not.toContain('eth_sendTransaction');
  const [address, typedJson] = calls.find((c) => c.method === 'eth_signTypedData_v4').params;
  expect(address).toBe(VOTER);
  const typed = JSON.parse(typedJson);
  expect(typed.domain).toEqual({ name: 'Field Atlas collection vote', version: '1', chainId: 8453 });
  expect(typed.primaryType).toBe('Vote');
  expect(typed.message).toMatchObject({ round: config.round.id, collection: names[1], voter: VOTER });
  expect(asked.posts).toEqual([{ round: config.round.id, collection: names[1], voter: VOTER, time: typed.message.time, signature: SIGNATURE }]);
  expect(Math.abs(typed.message.time - now())).toBeLessThan(60);
  // The counted vote is added on the page, since the live list can be up to a minute old.
  await expect(page.locator('#vote-counted')).toHaveText('4 wallets counted, 2B ATLAS in all.');
  expect(asked.lists).toBe(1);
});

test('a saved round is read from its file in the site, never from the database', async ({ page }) => {
  const asked = await fakeVote(page, { round: { ...closedRound(), saved: true } });
  let files = 0;
  await page.route(`**/depack/votes/round-${config.round.id}.json`, (route) => {
    files++;
    const r = closedRound();
    return route.fulfill({ json: { round: config.round.id, block: r.block, start: r.start, end: r.end, votes: VOTES } });
  });
  await page.goto('/depack/wanted/');
  await expect(page.locator('#vote-state')).toHaveText(`Closed. ${names[0]} won and becomes a 50,000,000 ATLAS reward from the contributor pool.`);
  await expect(page.locator('#vote-go')).toHaveAttribute('href', `/depack/votes/round-${config.round.id}.json`);
  expect(files).toBe(1);
  expect(asked.lists).toBe(0);
});

test('a refused signature is said plainly, and nothing is sent', async ({ page }) => {
  await fakeWallet(page, { refuse: true });
  const asked = await fakeVote(page);
  await page.goto('/depack/wanted/');
  await page.getByRole('button', { name: `Vote for ${names[0]}` }).click();
  await expect(page.locator('#vote-status')).toHaveText('Cancelled in the wallet.');
  expect(asked.posts).toEqual([]);
  await expect(page.locator('.choice-vote').first()).toBeEnabled();
});

test('the server\'s reason is shown when a vote is not counted', async ({ page }) => {
  await fakeWallet(page);
  await fakeVote(page, { postReply: { status: 403, json: { error: `This wallet held no ATLAS on Base at block ${BLOCK}, when the round opened.` } } });
  await page.goto('/depack/wanted/');
  await page.getByRole('button', { name: `Vote for ${names[0]}` }).click();
  await expect(page.locator('#vote-status')).toHaveText(`This wallet held no ATLAS on Base at block ${BLOCK}, when the round opened.`);
  await expect(page.locator('#vote-counted')).toHaveText('3 wallets counted, 1.8B ATLAS in all.');
});

test('a closed round names the winner and its reward, with no vote buttons', async ({ page }) => {
  await fakeVote(page, { round: closedRound() });
  await page.goto('/depack/wanted/');
  await expect(page.locator('#vote-state')).toHaveText(`Closed. ${names[0]} won and becomes a 50,000,000 ATLAS reward from the contributor pool.`);
  await expect(page.locator('.choice.is-winner')).toHaveCount(1);
  await expect(page.locator('.choice.is-winner')).toContainText(names[0]);
  await expect(page.locator('.choice-vote')).toHaveCount(0);
});

test('a closed tie has no winner', async ({ page }) => {
  const tie = [{ voter: wallet(1), collection: names[0], time: 1, balance: units(5) }, { voter: wallet(2), collection: names[1], time: 2, balance: units(5) }];
  await fakeVote(page, { round: closedRound(), votes: tie });
  await page.goto('/depack/wanted/');
  await expect(page.locator('#vote-state')).toHaveText('Closed with no winner. The round runs again.');
  await expect(page.locator('.choice.is-winner')).toHaveCount(0);
});

test('a round not yet open says when it opens and has no vote buttons', async ({ page }) => {
  await fakeVote(page, { round: roundAt(now() + 3600, now() + 86400) });
  await page.goto('/depack/wanted/');
  await expect(page.locator('#vote-state')).toContainText('Voting opens');
  await expect(page.locator('.choice-vote')).toHaveCount(0);
});

test('with no round set the section stays hidden and the vote list is not asked for', async ({ page }) => {
  const asked = await fakeVote(page, { round: { ...config.round, block: null, start: null, end: null } });
  await page.goto('/depack/wanted/');
  await page.waitForLoadState('networkidle');
  await expect(page.locator('#pack-vote')).toBeHidden();
  expect(asked.lists).toBe(0);
});

test('when the votes cannot be read the section says so', async ({ page }) => {
  await fakeVote(page, { listStatus: 503 });
  await page.goto('/depack/wanted/');
  await expect(page.locator('#vote-state')).toHaveText('The vote could not be read just now. Try again later.');
});

test('the vote fits a phone screen', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await fakeVote(page);
  await page.goto('/depack/wanted/');
  await expect(page.locator('#pack-vote .choice')).toHaveCount(2);
  await page.locator('#pack-vote details summary').click();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
});

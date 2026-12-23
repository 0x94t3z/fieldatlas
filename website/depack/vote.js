// Pack vote: ATLAS holders choose the next collection by signing a message in their wallet. Signing costs no gas
// and moves no tokens. /api/vote checks each signature and the ATLAS the wallet held on Base at the round's block,
// then keeps the wallet's latest vote. Every signed vote is public at /api/vote?round=N, and tools/vote-tally.mjs
// checks them all again and recounts with the same rules as this page. Once a round closes, its votes are saved in
// the site at /depack/votes/round-N.json, so a finished result never depends on the database.
import { CHAIN_ID, walletTypedData } from './vote-sign.js';

const CHAIN = `0x${CHAIN_ID.toString(16)}`;
const UNIT = 10n ** 18n;

// The count. Each wallet's last vote stands. Wallets in the excluded list are not counted. No wallet weighs more
// than capAtlas. The winner leads on weight, then on wallets; a tie on both has no winner.
export function tally(votes, { choices, excluded = [], capAtlas }) {
  const left = new Set(excluded.map((address) => address.toLowerCase()));
  const last = new Map();
  for (const vote of votes) {
    const voter = String(vote.voter).toLowerCase();
    const vp = Number(vote.vp);
    if (!/^0x[0-9a-f]{40}$/.test(voter) || !Number.isInteger(vote.choice) || vote.choice < 1 || vote.choice > choices.length) continue;
    if (!Number.isFinite(vp) || vp <= 0) continue;
    const before = last.get(voter);
    if (!before || vote.created >= before.created) last.set(voter, { choice: vote.choice, vp, created: vote.created });
  }
  let excludedVotes = 0;
  for (const address of left) if (last.delete(address)) excludedVotes++;
  const rows = choices.map((name, i) => ({ choice: i + 1, name, weight: 0, wallets: 0 }));
  const capped = [];
  for (const [voter, { choice, vp }] of last) {
    if (vp > capAtlas) capped.push(voter);
    rows[choice - 1].weight += Math.min(vp, capAtlas);
    rows[choice - 1].wallets++;
  }
  const counted = rows.reduce((sum, row) => sum + row.weight, 0);
  const order = [...rows].sort((a, b) => b.weight - a.weight || b.wallets - a.wallets);
  const [first, second] = order;
  const winner = first && first.weight > 0 && !(second && second.weight === first.weight && second.wallets === first.wallets) ? first : null;
  return { rows, counted, wallets: last.size, capped, excludedVotes, winner };
}

// Whole ATLAS from the stored token units, which are kept as a decimal string because they outgrow a Number.
export const toAtlas = (units) => {
  const value = BigInt(units);
  return Number(value / UNIT) + Number(value % UNIT) / 1e18;
};

// Signed votes as tally() takes them: the collection's place in the round, and the weight in whole ATLAS.
export function asTallyVotes(votes, candidates) {
  return votes.map((vote) => ({
    voter: vote.voter,
    choice: candidates.findIndex((c) => c.name === vote.collection) + 1,
    vp: toAtlas(vote.balance),
    created: vote.time,
  }));
}

// Where a round's signed votes are read: the saved file once the round is saved, the live list before that.
export const votesUrl = (id, saved = false) => (saved ? `/depack/votes/round-${id}.json` : `/api/vote?round=${id}`);

export async function readVotes(id, fetcher = fetch, origin = '', saved = false) {
  const response = await fetcher(`${origin}${votesUrl(id, saved)}`, { headers: { accept: 'application/json' } });
  if (!response.ok) throw new Error(`The vote list answered ${response.status}`);
  return response.json();
}

export function count(config, votes) {
  return tally(asTallyVotes(votes, config.round.candidates), {
    choices: config.round.candidates.map((c) => c.name),
    excluded: config.excluded.map((entry) => entry.address),
    capAtlas: config.capAtlas,
  });
}

// ---------- The section on the Wanted page ----------
const atlas = (n) => `${new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(n)} ATLAS`;
const fullAtlas = (n) => `${new Intl.NumberFormat('en', { maximumFractionDigits: 0 }).format(n)} ATLAS`;
const when = (seconds) => new Date(seconds * 1000).toLocaleString('en', {
  year: 'numeric', month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit', timeZoneName: 'short',
});
const wallets = (n) => `${n} ${n === 1 ? 'wallet' : 'wallets'}`;
const issueUrl = (n) => `https://github.com/0x94t3z/fieldatlas/issues/${n}`;
const nowSeconds = () => Math.floor(Date.now() / 1000);

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children.filter((child) => child !== null && child !== undefined));
  return node;
}

// EIP-6963: every installed wallet announces itself; window.ethereum is the fallback for older ones.
const announced = new Map();
if (typeof window !== 'undefined') {
  window.addEventListener('eip6963:announceProvider', (event) => {
    const { info, provider } = event.detail ?? {};
    if (info?.uuid && provider) announced.set(info.uuid, { name: info.name, provider });
  });
  window.dispatchEvent(new Event('eip6963:requestProvider'));
}

function pickWallet(section, say) {
  const list = [...announced.values()];
  if (list.length === 1) return Promise.resolve(list[0].provider);
  if (!list.length) return Promise.resolve(window.ethereum ?? null);
  // Several wallets: let the visitor choose instead of guessing.
  const chooser = section.querySelector('#vote-wallets');
  return new Promise((resolve) => {
    chooser.replaceChildren(...list.map((w) => {
      const button = el('button', { type: 'button', className: 'wallet', textContent: w.name });
      button.addEventListener('click', () => { chooser.hidden = true; resolve(w.provider); });
      return button;
    }));
    chooser.hidden = false;
    say('Choose a wallet.');
  });
}

async function ensureBase(provider) {
  if ((await provider.request({ method: 'eth_chainId' })) === CHAIN) return;
  try {
    await provider.request({ method: 'wallet_switchEthereumChain', params: [{ chainId: CHAIN }] });
  } catch (error) {
    if (error?.code !== 4902) throw error;
    await provider.request({ method: 'wallet_addEthereumChain', params: [{
      chainId: CHAIN, chainName: 'Base', nativeCurrency: { name: 'Ether', symbol: 'ETH', decimals: 18 },
      rpcUrls: ['https://mainnet.base.org'], blockExplorerUrls: ['https://basescan.org'],
    }] });
  }
}

function render(section, config, votes, onVote) {
  const round = config.round;
  const result = count(config, votes);
  const now = nowSeconds();
  const open = now >= round.start && now < round.end;
  const closed = now >= round.end;
  const top = Math.max(...result.rows.map((row) => row.weight), 0);
  section.querySelector('#vote-list').replaceChildren(...result.rows.map((row) => {
    const candidate = round.candidates[row.choice - 1];
    const share = result.counted > 0 ? Math.round((row.weight / result.counted) * 100) : 0;
    const bar = el('span', { className: 'choice-fill' });
    bar.style.width = `${top > 0 ? (row.weight / top) * 100 : 0}%`;
    const track = el('span', { className: 'choice-bar' }, bar);
    track.setAttribute('aria-hidden', 'true');
    let button = null;
    if (open) {
      button = el('button', { type: 'button', className: 'quiet-button choice-vote', textContent: 'Vote for this' });
      button.setAttribute('aria-label', `Vote for ${candidate.name}`);
      button.addEventListener('click', () => onVote(candidate));
    }
    const item = el('li', { className: 'choice' },
      el('div', { className: 'choice-head' },
        el('b', { textContent: candidate.name }),
        candidate.issue ? el('a', { className: 'choice-link', href: issueUrl(candidate.issue), textContent: `Request #${candidate.issue}` }) : null),
      track,
      el('div', { className: 'choice-foot' },
        el('span', { className: 'choice-figures', textContent: `${atlas(row.weight)} · ${wallets(row.wallets)} · ${share}%` }),
        button));
    if (closed && result.winner?.choice === row.choice) item.classList.add('is-winner');
    return item;
  }));

  const state = section.querySelector('#vote-state');
  const block = `Balances are read at Base block ${round.block}, when the round opened.`;
  if (now < round.start) state.textContent = `Voting opens ${when(round.start)}. ${block}`;
  else if (open) state.textContent = `Voting closes ${when(round.end)}. ${block}`;
  else {
    const won = result.winner && round.candidates[result.winner.choice - 1];
    state.textContent = won
      ? `Closed. ${won.name} won and becomes a ${fullAtlas(config.reward)} reward from the contributor pool.`
      : 'Closed with no winner. The round runs again.';
  }
  section.querySelector('#vote-counted').textContent = result.wallets
    ? `${wallets(result.wallets)} counted, ${atlas(result.counted)} in all.` : 'No votes yet.';
}

async function start() {
  const section = document.getElementById('pack-vote');
  if (!section) return;
  let config;
  try {
    config = await (await fetch('/depack/vote.json')).json();
  } catch {
    return;
  }
  const round = config.round;
  // Until a round has its block and dates, the section stays hidden.
  if (!round || !Number.isInteger(round.block) || !Number.isInteger(round.start) || !Number.isInteger(round.end)) return;
  section.querySelector('#vote-cap').textContent = fullAtlas(config.capAtlas);
  section.querySelector('#vote-reward').textContent = fullAtlas(config.reward);
  section.querySelector('#vote-block').textContent = String(round.block);
  section.querySelector('#vote-excluded').replaceChildren(...config.excluded.map((entry) =>
    el('li', {}, el('code', { textContent: entry.address }), ` ${entry.why}`)));
  const list = section.querySelector('#vote-go');
  list.href = votesUrl(round.id, round.saved === true);
  list.hidden = false;
  const status = section.querySelector('#vote-status');
  const say = (text) => { status.textContent = text; };
  let busy = false;
  let votes = [];

  async function refresh() {
    ({ votes } = await readVotes(round.id, fetch, '', round.saved === true));
    render(section, config, votes, vote);
  }

  async function vote(candidate) {
    if (busy) return;
    busy = true;
    section.querySelectorAll('.choice-vote').forEach((b) => { b.disabled = true; });
    try {
      const provider = await pickWallet(section, say);
      if (!provider) { say('No wallet in this browser. Open this page in your wallet app.'); return; }
      say('Waiting for your wallet…');
      const [voter] = await provider.request({ method: 'eth_requestAccounts' });
      await ensureBase(provider);
      const time = nowSeconds();
      say('Sign the vote in your wallet. It costs nothing and sends nothing.');
      const signature = await provider.request({
        method: 'eth_signTypedData_v4', params: [voter, walletTypedData({ round: round.id, collection: candidate.name, voter, time })],
      });
      say('Checking your vote on Base…');
      const response = await fetch('/api/vote', {
        method: 'POST', headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ round: round.id, collection: candidate.name, voter, time, signature }),
      });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) { say(body.error ?? 'The vote was not counted. Try again.'); return; }
      say(`Counted: your vote for ${candidate.name}, with ${fullAtlas(toAtlas(body.vote.balance))} held at block ${round.block}.`);
      // The live list is cached for up to a minute, so the counted vote is added here instead of read back.
      votes = [...votes.filter((v) => v.voter !== body.vote.voter), body.vote];
      render(section, config, votes, vote);
    } catch (error) {
      say(error?.code === 4001 ? 'Cancelled in the wallet.' : 'The vote was not sent. Try again.');
    } finally {
      busy = false;
      section.querySelectorAll('.choice-vote').forEach((b) => { b.disabled = false; });
    }
  }

  try {
    await refresh();
  } catch {
    section.querySelector('#vote-state').textContent = 'The vote could not be read just now. Try again later.';
  }
  section.hidden = false;
}

if (typeof document !== 'undefined') start();

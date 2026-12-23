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

// ---------- The Vote page ----------
const atlas = (n) => `${compact(n)} ATLAS`;
const compact = (n) => new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(n);
const fullAtlas = (n) => `${new Intl.NumberFormat('en', { maximumFractionDigits: 0 }).format(n)} ATLAS`;
const number = (n) => new Intl.NumberFormat('en').format(n);
const when = (seconds) => new Date(seconds * 1000).toLocaleString('en', {
  month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit', timeZoneName: 'short',
});
const wallets = (n) => `${n} ${n === 1 ? 'wallet' : 'wallets'}`;
const short = (address) => `${address.slice(0, 6)}…${address.slice(-4)}`;
const issueUrl = (n) => `https://github.com/0x94t3z/fieldatlas/issues/${n}`;
const nowSeconds = () => Math.floor(Date.now() / 1000);
const RPC = 'https://mainnet.base.org';

// "6d 23h", "5h 12m", "12m": two units at most, so the clock reads at a glance.
export function clock(seconds) {
  const d = Math.floor(seconds / 86400);
  const h = Math.floor((seconds % 86400) / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  if (d > 0) return `${d}d ${h}h`;
  if (h > 0) return `${h}h ${m}m`;
  return `${Math.max(m, 1)}m`;
}

// "just now", "12 min ago", "3 h ago", "2 d ago".
export function ago(seconds) {
  if (seconds < 60) return 'just now';
  if (seconds < 3600) return `${Math.floor(seconds / 60)} min ago`;
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} h ago`;
  return `${Math.floor(seconds / 86400)} d ago`;
}

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children.filter((child) => child !== null && child !== undefined));
  return node;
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

// The ATLAS a wallet held at the round's block, read from Base before it signs, so a wallet that cannot vote
// learns it without signing anything. The server reads the same figure again before it counts a vote.
async function balanceAt(token, address, block) {
  const data = `0x70a08231${address.slice(2).toLowerCase().padStart(64, '0')}`;
  const response = await fetch(RPC, {
    method: 'POST', headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'eth_call', params: [{ to: token, data }, `0x${block.toString(16)}`] }),
  });
  const { result } = await response.json();
  if (!/^0x[0-9a-f]*$/i.test(result ?? '')) throw new Error('No balance');
  return BigInt(result === '0x' ? 0 : result).toString();
}

function render(config, view) {
  const $ = (id) => document.getElementById(id);
  const round = config.round;
  const { votes, account, busy, balance, selected } = view;
  const result = count(config, votes);
  const now = nowSeconds();
  const open = now >= round.start && now < round.end;
  const closed = now >= round.end;
  const excluded = !!account && config.excluded.some((entry) => entry.address.toLowerCase() === account);
  const mine = account ? votes.filter((v) => v.voter === account).sort((a, b) => b.time - a.time)[0] : null;
  const blocked = excluded || balance === '0';
  const top = Math.max(...result.rows.map((row) => row.weight), 0);
  const name = (address) => view.names.get(address) ?? short(address);
  const shareOf = (row) => (result.counted > 0 ? Math.round((row.weight / result.counted) * 100) : null);

  // The split bar: each collection's share of all counted ATLAS, in its own colour.
  $('vote-split').replaceChildren(...result.rows.filter((row) => row.weight > 0).map((row) => {
    const part = el('span', { className: `c${row.choice - 1}` });
    // Grow by weight, so the parts always fill the bar exactly, with no rounding gap.
    part.style.flexGrow = String(row.weight);
    return part;
  }));
  $('vote-legend').replaceChildren(...(result.counted > 0
    ? result.rows.map((row) => el('span', { className: 'legend-item' }, el('i', { className: `c${row.choice - 1}` }),
      el('b', { textContent: `${shareOf(row)}%` }), ` ${round.candidates[row.choice - 1].short ?? round.candidates[row.choice - 1].name}`))
    : ['No votes yet.']));

  // The ballot: a radio per collection while the round is open.
  $('vote-list').replaceChildren(...result.rows.map((row) => {
    const candidate = round.candidates[row.choice - 1];
    const share = shareOf(row);
    const fill = el('span', { className: `choice-fill c${row.choice - 1}` });
    fill.style.width = `${top > 0 ? (row.weight / top) * 100 : 0}%`;
    const track = el('span', { className: 'choice-bar' }, fill);
    track.setAttribute('aria-hidden', 'true');
    const isMine = mine?.collection === candidate.name;
    const won = closed && result.winner?.choice === row.choice;
    const radio = el('input', { type: 'radio', name: 'vote-choice', value: candidate.name, checked: selected === candidate.name, disabled: !open || busy || blocked });
    radio.addEventListener('change', () => view.onSelect(candidate.name));
    const facts = el('small', { className: 'choice-figures' }, `${atlas(row.weight)} · ${wallets(row.wallets)}`,
      candidate.issue ? ' · ' : null,
      candidate.issue ? el('a', { className: 'choice-link', href: issueUrl(candidate.issue), textContent: `Request #${candidate.issue}` }) : null,
      isMine ? el('span', { className: 'mine', textContent: ' · your vote' }) : null,
      won ? el('span', { className: 'mine', textContent: ' · winner' }) : null);
    const label = el('label', { className: 'choice-label' }, open ? radio : null, el('b', { textContent: candidate.name }),
      el('span', { className: 'choice-pct', textContent: share === null ? '' : `${share}%` }));
    const item = el('li', { className: 'choice' }, label, track, facts);
    if (selected === candidate.name && open) item.classList.add('is-selected');
    if (won) item.classList.add('is-winner');
    return item;
  }));

  const state = $('vote-state');
  if (now < round.start) state.textContent = `Voting opens ${when(round.start)}.`;
  else if (open) state.textContent = '';
  else {
    const won = result.winner && round.candidates[result.winner.choice - 1];
    state.textContent = won
      ? `Closed. ${won.name} won and becomes a ${fullAtlas(config.reward)} reward from the contributor pool.`
      : 'Closed with no winner. The round runs again.';
  }

  // Who is voting, and with how much, next to the sign button.
  const you = $('vote-you');
  const at = `at Base block ${number(round.block)}`;
  you.hidden = !open;
  if (!account) {
    const connect = el('button', { type: 'button', className: 'link-button', textContent: 'Connect your wallet' });
    connect.addEventListener('click', () => view.onConnect());
    you.replaceChildren(connect, ` to see your weight: the ATLAS you held ${at}, when the round opened.`);
  } else if (excluded) {
    you.replaceChildren(el('b', { textContent: name(account) }), ' is a maintainer or pool wallet, so it does not vote.');
  } else if (balance === '0') {
    you.replaceChildren(el('b', { textContent: name(account) }), ` held no ATLAS ${at}, when the round opened, so it cannot vote this round. ATLAS that arrives later counts from the next round.`);
  } else if (balance) {
    const held = toAtlas(balance);
    const capped = held > config.capAtlas ? ` It counts as ${fullAtlas(config.capAtlas)}, the most any wallet counts for.` : '';
    you.replaceChildren('Voting as ', el('b', { textContent: name(account) }), ` with ${fullAtlas(held)} held ${at}.${capped}`);
  } else {
    you.replaceChildren('Voting as ', el('b', { textContent: name(account) }), '.');
  }

  const sign = $('vote-sign');
  sign.hidden = !open;
  $('vote-fine').hidden = !open;
  const pick = round.candidates.find((c) => c.name === selected);
  sign.disabled = busy || blocked || !pick || mine?.collection === pick?.name;
  sign.classList.toggle('is-done', !busy && !!pick && mine?.collection === pick.name);
  sign.textContent = busy ? 'Check your wallet…'
    : !pick ? 'Choose a collection'
      : mine?.collection === pick.name ? 'This is your vote'
        : mine ? `Change vote to ${pick.name}` : `Sign vote: ${pick.name}`;

  // The round panel: time, totals and the latest signed votes.
  $('clock-label').textContent = now < round.start ? `Round ${round.id} opens in` : closed ? `Round ${round.id}` : `Round ${round.id} closes in`;
  $('clock-value').textContent = closed ? 'Closed' : clock(now < round.start ? round.start - now : round.end - now);
  $('clock-at').textContent = now < round.start ? when(round.start) : when(round.end);
  $('total-voted').textContent = wallets(result.wallets);
  $('total-counted').textContent = compact(result.counted);
  const left = new Set(config.excluded.map((entry) => entry.address.toLowerCase()));
  const latest = votes.filter((v) => !left.has(v.voter)).sort((a, b) => b.time - a.time).slice(0, 6);
  $('vote-feed').replaceChildren(...latest.map((v) => el('li', {},
    el('span', { className: 'feed-who', textContent: name(v.voter) }),
    el('em', { textContent: compact(toAtlas(v.balance)) }),
    el('span', { className: 'feed-what', textContent: round.candidates.find((c) => c.name === v.collection)?.short ?? v.collection }),
    el('em', { textContent: ago(now - v.time) }))));
  $('vote-feed-empty').hidden = latest.length > 0;
  view.wanted(latest.map((v) => v.voter));
}

// The wallet on this page. It shares the Wanted tab's remembered choice, so a wallet connected on one tab
// reconnects quietly on the other. EIP-6963 lists every installed wallet; window.ethereum covers older ones.
function makeWallet(onChange) {
  const announced = new Map();
  window.addEventListener('eip6963:announceProvider', (event) => {
    const { info, provider } = event.detail ?? {};
    if (info?.uuid && provider) announced.set(info.uuid, { name: info.name, rdns: info.rdns ?? '', provider });
  });
  window.dispatchEvent(new Event('eip6963:requestProvider'));
  const remember = (rdns) => { try { if (rdns) localStorage.setItem('depack-wallet', rdns); else localStorage.removeItem('depack-wallet'); } catch { /* not kept */ } };
  const remembered = () => { try { return localStorage.getItem('depack-wallet'); } catch { return null; } };
  const watched = new WeakSet();
  const wallet = { account: null, provider: null, onBase: false };

  async function set(provider, address) {
    wallet.provider = provider;
    wallet.account = address ? address.toLowerCase() : null;
    try { wallet.onBase = wallet.account ? (await provider.request({ method: 'eth_chainId' })) === CHAIN : false; } catch { wallet.onBase = false; }
    remember(wallet.account ? [...announced.values()].find((w) => w.provider === provider)?.rdns : null);
    if (provider?.on && !watched.has(provider)) {
      watched.add(provider);
      provider.on('accountsChanged', (accounts) => { if (wallet.provider === provider) set(provider, accounts?.[0] ?? null); });
      provider.on('chainChanged', (id) => { if (wallet.provider === provider) { wallet.onBase = id === CHAIN; onChange(); } });
    }
    onChange();
  }

  // Resolves to a provider, null when the browser has none, or undefined when the visitor closes the chooser.
  wallet.pick = (chooser, say) => {
    const list = [...announced.values()];
    if (wallet.provider) return Promise.resolve(wallet.provider);
    if (list.length === 1) return Promise.resolve(list[0].provider);
    if (!list.length) return Promise.resolve(window.ethereum ?? null);
    return new Promise((resolve) => {
      wallet.stopPicking = () => { chooser.hidden = true; wallet.stopPicking = null; resolve(undefined); };
      chooser.replaceChildren(...list.map((w) => {
        const button = el('button', { type: 'button', className: 'wallet', textContent: w.name });
        button.addEventListener('click', () => { chooser.hidden = true; wallet.stopPicking = null; resolve(w.provider); });
        return button;
      }));
      chooser.hidden = false;
      say('Choose a wallet.');
    });
  };
  wallet.connectWith = async (provider) => {
    const [address] = await provider.request({ method: 'eth_requestAccounts' });
    await set(provider, address);
  };
  wallet.disconnect = async () => {
    // Wallets that support it forget this site's permission too; the page forgets the account either way.
    try { await wallet.provider?.request({ method: 'wallet_revokePermissions', params: [{ eth_accounts: {} }] }); } catch { /* not supported */ }
    await set(null, null);
  };
  // A wallet that already allowed this site reconnects without a prompt.
  const known = remembered();
  const again = known && [...announced.values()].find((w) => w.rdns === known);
  if (again) {
    again.provider.request({ method: 'eth_accounts' })
      .then((accounts) => { if (accounts?.[0] && !wallet.account) set(again.provider, accounts[0]); })
      .catch(() => {});
  }
  return wallet;
}

async function start() {
  const $ = (id) => document.getElementById(id);
  if (!$('vote-round')) return;
  let config;
  try {
    config = await (await fetch('/depack/vote.json')).json();
  } catch {
    return;
  }
  const round = config.round;
  // Until a round has its block and dates, the page says no vote is open.
  if (!round || !Number.isInteger(round.block) || !Number.isInteger(round.start) || !Number.isInteger(round.end)) return;
  $('vote-none').hidden = true;
  $('vote-round').hidden = false;
  $('vote-cap').textContent = fullAtlas(config.capAtlas);
  $('vote-reward').textContent = fullAtlas(config.reward);
  $('vote-block').textContent = number(round.block);
  $('vote-close').textContent = when(round.end);
  $('vote-excluded').replaceChildren(...config.excluded.map((entry) =>
    el('li', {}, el('code', { textContent: entry.address }), ` ${entry.why}`)));
  const list = $('vote-go');
  list.href = votesUrl(round.id, round.saved === true);
  list.hidden = false;
  const say = (text) => { $('vote-status').textContent = text; };
  const dialog = $('wallet');
  const chooser = $('wallet-wallets');
  const sayInDialog = (text) => { $('wallet-status').textContent = text; };
  const balances = new Map();
  // Basenames and ENS names, looked up once per wallet with the same check the Wanted tab uses.
  const walletName = window.depackNames?.create() ?? (async () => null);
  const asked = new Set();
  const view = { votes: [], account: null, busy: false, balance: null, selected: null, names: new Map() };
  view.wanted = (addresses) => {
    for (const address of addresses) {
      if (asked.has(address)) continue;
      asked.add(address);
      walletName(address).then((found) => { if (found) { view.names.set(address, found); draw(); } }).catch(() => {});
    }
  };
  const wallet = makeWallet(() => { draw(); weigh(); });

  function draw() {
    view.account = wallet.account;
    view.balance = view.account ? balances.get(view.account) ?? null : null;
    // Until the visitor picks, the ballot starts on their current vote.
    const mine = view.account ? view.votes.filter((v) => v.voter === view.account).sort((a, b) => b.time - a.time)[0] : null;
    if (!view.touched) view.selected = mine?.collection ?? null;
    render(config, view);
    if (view.account) view.wanted([view.account]);
    const label = view.account ? (view.names.get(view.account) ?? short(view.account)) : null;
    const button = $('wallet-button');
    $('wallet-label').textContent = label ?? 'Connect wallet';
    button.dataset.state = wallet.account ? (wallet.onBase ? 'base' : 'other') : 'none';
    button.setAttribute('aria-label', wallet.account ? `Wallet ${label}, ${wallet.account}${wallet.onBase ? ', on Base' : ', not on Base'}` : 'Connect wallet');
    $('wallet-title').textContent = label ?? 'Connect a wallet';
    $('wallet-account').hidden = !wallet.account;
    $('wallet-address').textContent = wallet.account ? short(wallet.account) : '';
    $('wallet-network').textContent = wallet.onBase ? 'Base' : 'Not Base; it switches when you vote';
    $('wallet-atlas').textContent = view.balance === null ? '…' : fullAtlas(toAtlas(view.balance));
  }

  // Reads the connected wallet's ATLAS at the round's block once, then draws again with it.
  function weigh() {
    const account = wallet.account;
    if (!account || balances.has(account)) return;
    balances.set(account, null);
    balanceAt(config.token, account, round.block)
      .then((units) => { balances.set(account, units); })
      .catch(() => { balances.delete(account); })
      .finally(() => { if (wallet.account === account) draw(); });
  }

  // Connects a wallet, choosing in the wallet card when there are several. True once one is connected.
  async function connect({ inDialog }) {
    const tell = inDialog ? sayInDialog : say;
    try {
      // Several wallets open the card to choose in; one wallet connects straight away.
      const provider = await wallet.pick(chooser, (text) => {
        if (!dialog.open) { sayInDialog(''); dialog.showModal(); }
        sayInDialog(text);
      });
      if (provider === undefined) { tell(''); return false; }
      if (!provider) { tell('No wallet in this browser. Open this page in your wallet app.'); return false; }
      tell('Waiting for your wallet…');
      await wallet.connectWith(provider);
      tell('');
      return !!wallet.account;
    } catch (error) {
      tell(error?.code === 4001 ? 'Cancelled in the wallet.' : 'The wallet did not connect.');
      return false;
    }
  }

  if (typeof dialog.showModal === 'function') {
    $('wallet-button').addEventListener('click', async () => {
      sayInDialog('');
      chooser.hidden = true;
      dialog.showModal();
      if (!wallet.account && !view.busy) await connect({ inDialog: true });
    });
    $('wallet-close').addEventListener('click', () => dialog.close());
    dialog.addEventListener('close', () => { wallet.stopPicking?.(); });
    dialog.addEventListener('click', (event) => { if (event.target === dialog) dialog.close(); });
    $('wallet-disconnect').addEventListener('click', async () => { await wallet.disconnect(); dialog.close(); });
  } else {
    $('wallet-button').hidden = true;
  }

  async function refresh() {
    ({ votes: view.votes } = await readVotes(round.id, fetch, '', round.saved === true));
    draw();
  }

  view.onSelect = (collection) => {
    view.touched = true;
    view.selected = collection;
    say('');
    draw();
  };

  view.onConnect = async () => {
    if (await connect({ inDialog: false }) && dialog.open) dialog.close();
  };

  $('vote-sign').addEventListener('click', async () => {
    const candidate = round.candidates.find((c) => c.name === view.selected);
    if (view.busy || !candidate) return;
    view.busy = true;
    say('');
    draw();
    try {
      if (!wallet.account) {
        const connected = await connect({ inDialog: false });
        if (dialog.open) dialog.close();
        if (!connected) return;
      }
      const voter = wallet.account;
      // A wallet connected just now may turn out not to count; the line above the button says why.
      if (config.excluded.some((entry) => entry.address.toLowerCase() === voter)) return;
      await ensureBase(wallet.provider);
      const time = nowSeconds();
      say('Sign the vote in your wallet. It costs nothing and sends nothing.');
      const signature = await wallet.provider.request({
        method: 'eth_signTypedData_v4', params: [voter, walletTypedData({ round: round.id, collection: candidate.name, voter, time })],
      });
      say('Checking your vote on Base…');
      const response = await fetch('/api/vote', {
        method: 'POST', headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ round: round.id, collection: candidate.name, voter, time, signature }),
      });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) { say(body.error ?? 'The vote was not counted. Try again.'); return; }
      balances.set(body.vote.voter, body.vote.balance);
      say(`Counted: your vote for ${candidate.name}, with ${fullAtlas(toAtlas(body.vote.balance))} held at block ${number(round.block)}.`);
      // The live list is cached for up to a minute, so the counted vote is added here instead of read back.
      view.votes = [...view.votes.filter((v) => v.voter !== body.vote.voter), body.vote];
      view.touched = false;
    } catch (error) {
      say(error?.code === 4001 ? 'Cancelled in the wallet.' : 'The vote was not sent. Try again.');
    } finally {
      view.busy = false;
      draw();
      weigh();
    }
  });

  try {
    await refresh();
  } catch {
    draw();
    $('vote-state').textContent = 'The vote could not be read just now. Try again later.';
  }
  weigh();
  // The clock, the feed's times and the open or closed state move on while the page stays open.
  setInterval(() => { if (!view.busy) draw(); }, 30_000);
}

if (typeof document !== 'undefined') start();

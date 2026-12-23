// Recounts a collection vote from its public signed votes, so anyone can check a result. Every vote is checked
// again: the signature must belong to the wallet, and the ATLAS it claims must match Base at the round's block.
// Usage: node tools/vote-tally.mjs [round] [--from URL | --file votes.json] [--rpc URL] [--json] [--save]
// Without --from or --file it reads depack/votes/round-N.json once the round is saved, and otherwise
// https://www.getfieldatlas.com/api/vote?round=N.
// --save keeps a closed round for good: when every vote checks out, it writes them to depack/votes/round-N.json,
// which the site then serves in place of the database. Set "saved": true for the round in depack/vote.json after.
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { count, readVotes } from '../depack/vote.js';
import { voteTypedData } from '../depack/vote-sign.js';
import { baseClient, makeBalanceReader, makeVerifier, DEFAULT_RPC } from '../server/chain.js';

const args = process.argv.slice(2);
const option = (name) => { const i = args.indexOf(name); return i >= 0 ? args[i + 1] : undefined; };
const json = args.includes('--json');
const config = JSON.parse(readFileSync(new URL('../depack/vote.json', import.meta.url), 'utf8'));
const id = Number(args.find((arg, i) => /^\d+$/.test(arg) && !['--from', '--file', '--rpc'].includes(args[i - 1])) ?? config.round.id);
if (id !== config.round.id) {
  console.error(`depack/vote.json describes round ${config.round.id}, not ${id}; check out the commit that describes round ${id}.`);
  process.exit(2);
}

if (!Number.isInteger(config.round.block)) {
  console.error('No round is open: depack/vote.json has no block for it yet.');
  process.exit(2);
}

const savedFile = new URL(`../depack/votes/round-${id}.json`, import.meta.url);
const save = args.includes('--save');
if (save && Math.floor(Date.now() / 1000) < config.round.end) {
  console.error(`Round ${id} is still open; it can be saved once it closes.`);
  process.exit(2);
}
if (save && existsSync(savedFile)) {
  console.error(`Round ${id} is already saved in depack/votes/round-${id}.json.`);
  process.exit(2);
}
const file = option('--file') ?? (!option('--from') && config.round.saved === true ? savedFile : undefined);
const listed = file
  ? JSON.parse(readFileSync(file, 'utf8'))
  : await readVotes(id, fetch, option('--from') ?? 'https://www.getfieldatlas.com');
if (listed.round !== id || listed.block !== config.round.block) {
  console.error(`The list is for round ${listed.round} at block ${listed.block}; vote.json says round ${id} at block ${config.round.block}.`);
  process.exit(2);
}

const client = baseClient(option('--rpc') ?? DEFAULT_RPC);
const verify = makeVerifier(client);
const balanceAt = makeBalanceReader(client, config.token);
const problems = [];
const checked = [];
for (const vote of listed.votes) {
  const where = `${vote.voter} at ${vote.time}`;
  if (!config.round.candidates.some((c) => c.name === vote.collection)) { problems.push(`${where}: unknown collection`); continue; }
  if (vote.time < config.round.start || vote.time >= config.round.end) { problems.push(`${where}: signed outside the round`); continue; }
  const typed = voteTypedData({ round: id, collection: vote.collection, voter: vote.voter, time: vote.time });
  if (!(await verify(typed, vote.signature, vote.voter))) { problems.push(`${where}: signature does not match`); continue; }
  const balance = await balanceAt(vote.voter, config.round.block);
  if (balance.toString() !== vote.balance) { problems.push(`${where}: listed ${vote.balance}, Base says ${balance}`); continue; }
  checked.push(vote);
}
const result = count(config, checked);

if (json) {
  console.log(JSON.stringify({ round: id, block: config.round.block, votes: listed.votes.length, problems, count: result }, null, 2));
} else {
  console.log(`Round ${id}: ${listed.votes.length} signed votes, balances at Base block ${config.round.block}.`);
  for (const problem of problems) console.log(`  Not counted: ${problem}`);
  for (const row of result.rows) console.log(`  ${row.choice}. ${row.name}: ${Math.round(row.weight).toLocaleString('en')} ATLAS, ${row.wallets} wallets`);
  console.log(`Counted ${result.wallets} wallets; ${result.excludedVotes} excluded; ${result.capped.length} capped at ${config.capAtlas.toLocaleString('en')} ATLAS.`);
  console.log(result.winner ? `Leading: ${result.winner.name}` : 'No leader: no votes, or a tie.');
}
if (problems.length) process.exitCode = 1;

if (save) {
  if (problems.length) {
    console.error('Not saved: every vote must check out before a round is kept.');
  } else {
    const { block, start, end } = config.round;
    const votes = [...listed.votes].sort((a, b) => a.time - b.time);
    mkdirSync(new URL('../depack/votes/', import.meta.url), { recursive: true });
    writeFileSync(savedFile, `${JSON.stringify({ round: id, block, start, end, votes }, null, 2)}\n`);
    console.log(`Saved ${votes.length} votes to depack/votes/round-${id}.json. Set "saved": true for round ${id} in depack/vote.json.`);
  }
}

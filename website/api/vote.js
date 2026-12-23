// Vercel function for the collection vote.
// GET  /api/vote?round=N  every signed vote in round N, public so anyone can recount it (tools/vote-tally.mjs).
// POST /api/vote          one signed vote; it is checked against Base before it is kept.
// Votes are kept in Upstash Redis, connected to the project from Vercel's Storage tab, which sets the URL and token.
import { readFileSync } from 'node:fs';
import { castVote, listVotes, redisStore } from '../server/vote.js';
import { baseClient, makeBalanceReader, makeVerifier } from '../server/chain.js';

const config = JSON.parse(readFileSync(new URL('../depack/vote.json', import.meta.url), 'utf8'));
const MAX_BODY = 32 * 1024;

function storeFromEnv() {
  const url = process.env.KV_REST_API_URL ?? process.env.UPSTASH_REDIS_REST_URL;
  const token = process.env.KV_REST_API_TOKEN ?? process.env.UPSTASH_REDIS_REST_TOKEN;
  return url && token ? redisStore({ url, token }) : null;
}

const json = (status, body, cache = 'no-store') => new Response(JSON.stringify(body), {
  status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': cache },
});

export async function GET(request) {
  const store = storeFromEnv();
  if (!store) return json(503, { error: 'The vote is not set up yet.' });
  const round = Number(new URL(request.url).searchParams.get('round'));
  const { status, body } = await listVotes(round, { config, store });
  // A minute at the edge caps reads at about one a minute however busy the page is, well inside the free plan.
  return json(status, body, status === 200 ? 'public, max-age=0, s-maxage=60, stale-while-revalidate=60' : 'no-store');
}

export async function POST(request) {
  const store = storeFromEnv();
  if (!store) return json(503, { error: 'The vote is not set up yet.' });
  const text = await request.text();
  if (text.length > MAX_BODY) return json(413, { error: 'The vote is too large.' });
  let input;
  try {
    input = JSON.parse(text);
  } catch {
    return json(400, { error: 'The vote could not be read.' });
  }
  const client = baseClient(process.env.BASE_RPC_URL || undefined);
  const { status, body } = await castVote(input, {
    config, store, now: () => Math.floor(Date.now() / 1000),
    verify: makeVerifier(client), balanceAt: makeBalanceReader(client, config.token),
  });
  return json(status, body);
}

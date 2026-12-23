import { mkdir, copyFile, readdir, rm } from 'node:fs/promises';

// Only these public assets enter the deployment. Tests and dependencies never do.
const root = new URL('./', import.meta.url);
const dist = new URL('./dist/', root);
await rm(dist, { recursive: true, force: true });
await mkdir(new URL('assets/', dist), { recursive: true });
await mkdir(new URL('vendor/', dist), { recursive: true });
await mkdir(new URL('depack/wanted/', dist), { recursive: true });
await mkdir(new URL('depack/vote/', dist), { recursive: true });
for (const file of ['index.html', 'styles.css', 'boot.js', 'game.js', 'world.js', 'audio.js', 'vendor/three.module.min.js', 'vendor/three.LICENSE', 'community.js', 'contribute.js', 'rewards.json', 'navigation.js', 'favicon.ico', 'favicon.png', 'apple-touch-icon.png', 'assets/atlas.svg', 'assets/compass.svg', 'assets/social-card.png', 'assets/social-icon.png', 'assets/bankr.svg', 'assets/dexscreener.png', 'assets/base.ico', 'assets/depack.gif', 'assets/depack.png', 'depack/index.html', 'depack/depack.css', 'depack/depack.js', 'depack/bounties.js', 'depack/names.js', 'depack/wanted/index.html', 'depack/wanted.json', 'depack/vote/index.html', 'depack/vote.js', 'depack/vote-sign.js', 'depack/vote.json', 'assets/depack-mark.gif', 'assets/depack-mark.png', 'assets/poidh.svg']) {
  await copyFile(new URL(file, root), new URL(file, dist));
}
// Saved rounds of the collection vote: every signed vote of a closed round, so its result outlives the database.
const saved = await readdir(new URL('depack/votes/', root)).catch(() => []);
const rounds = saved.filter((name) => /^round-\d+\.json$/.test(name));
if (rounds.length) await mkdir(new URL('depack/votes/', dist), { recursive: true });
for (const name of rounds) await copyFile(new URL(`depack/votes/${name}`, root), new URL(`depack/votes/${name}`, dist));
console.log(`Built ${new URL('dist/', root).pathname}`);

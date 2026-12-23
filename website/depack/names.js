// Wallet names for the de cent packs tabs: a wallet's Basename, read on Base, and otherwise its ENS primary name,
// read on Ethereum. Each name shows only after it is checked to point back to the same wallet.
// Wanted passes its own paced Base requests; Vote uses the plain batch request below.
(() => {
  const RPC = 'https://mainnet.base.org';
  // ENS's reverse registrar on Base (L2ReverseRegistrar, source verified) and the Basenames registry.
  const BASE_REVERSE = '0x0000000000d8e504002cc26e3ec46d81971c1664';
  const BASE_REGISTRY = '0xb94704422c2a1e396835a571837aa5ae53285a95';
  // The ENS Universal Resolver returns a primary name only after checking that the name resolves back to the wallet.
  const ENS_RPC = 'https://ethereum-rpc.publicnode.com';
  const ENS_RESOLVER = '0xeeeeeeee14d718c2b47d9923deab1335e144eeee';
  const pad = (hex) => hex.padStart(64, '0');
  const ZERO = /^0x0{40}$/;

  // Minimal ABI reader for the strings and addresses these calls return; positions are byte offsets.
  function reader(result) {
    const hex = result.slice(2);
    const word = (pos) => hex.slice(pos * 2, pos * 2 + 64);
    const num = (pos) => Number(BigInt(`0x${word(pos) || '0'}`));
    const address = (pos) => `0x${word(pos).slice(24)}`;
    const string = (pos) => {
      const length = num(pos);
      const bytes = hex.slice((pos + 32) * 2, (pos + 32 + length) * 2);
      return new TextDecoder().decode(Uint8Array.from(bytes.match(/../g) ?? [], (b) => parseInt(b, 16)));
    };
    return { num, address, string };
  }

  // Keccak-256, for the ENS namehash that checks a Basename points back to its wallet. BigInt lanes keep it short;
  // it runs a handful of times per visit.
  const keccak256 = (() => {
    const mask = (1n << 64n) - 1n;
    const rotl = (x, n) => ((x << BigInt(n)) | (x >> BigInt(64 - n))) & mask;
    const ROT = [0, 1, 62, 28, 27, 36, 44, 6, 55, 20, 3, 10, 43, 25, 39, 41, 45, 15, 21, 8, 18, 2, 61, 56, 14];
    const RC = [];
    for (let i = 0, R = 1; i < 24; i++) {
      let rc = 0n;
      for (let j = 0; j < 7; j++) {
        R = ((R << 1) ^ ((R >> 7) * 0x71)) % 256;
        if (R & 2) rc ^= 1n << BigInt((1 << j) - 1);
      }
      RC.push(rc);
    }
    const permute = (A) => {
      for (let round = 0; round < 24; round++) {
        const C = [0, 1, 2, 3, 4].map((x) => A[x] ^ A[x + 5] ^ A[x + 10] ^ A[x + 15] ^ A[x + 20]);
        for (let x = 0; x < 5; x++) {
          const D = C[(x + 4) % 5] ^ rotl(C[(x + 1) % 5], 1);
          for (let y = 0; y < 25; y += 5) A[x + y] ^= D;
        }
        const B = new Array(25);
        for (let x = 0; x < 5; x++) for (let y = 0; y < 5; y++) B[y + 5 * ((2 * x + 3 * y) % 5)] = rotl(A[x + 5 * y], ROT[x + 5 * y]);
        for (let y = 0; y < 25; y += 5) for (let x = 0; x < 5; x++) A[x + y] = B[x + y] ^ (~B[((x + 1) % 5) + y] & mask & B[((x + 2) % 5) + y]);
        A[0] ^= RC[round];
      }
    };
    return (bytes) => {
      const A = new Array(25).fill(0n);
      const padded = new Uint8Array(Math.floor(bytes.length / 136) * 136 + 136);
      padded.set(bytes);
      padded[bytes.length] ^= 0x01;
      padded[padded.length - 1] ^= 0x80;
      for (let off = 0; off < padded.length; off += 136) {
        for (let i = 0; i < 17; i++) {
          let lane = 0n;
          for (let b = 7; b >= 0; b--) lane = (lane << 8n) | BigInt(padded[off + i * 8 + b]);
          A[i] ^= lane;
        }
        permute(A);
      }
      return Uint8Array.from({ length: 32 }, (_, i) => Number((A[i >> 3] >> BigInt(8 * (i & 7))) & 0xffn));
    };
  })();
  const namehash = (name) => Array.from(name.split('.').reverse().reduce((node, label) => {
    const both = new Uint8Array(64);
    both.set(node);
    both.set(keccak256(new TextEncoder().encode(label)), 32);
    return keccak256(both);
  }, new Uint8Array(32)), (b) => b.toString(16).padStart(2, '0')).join('');

  const readAt = (to, data) => ['eth_call', [{ to, data }, 'latest']];
  // Spaces, control and direction-override characters could make one name look like another.
  const safeName = (name) => (/^[^\s\p{Cc}\u200b-\u200f\u202a-\u202e\u2066-\u2069]{1,80}$/u.test(name) ? name : null);

  // One batch to the public Base endpoint, replies in the order asked.
  let rpcId = 0;
  async function plainRpc(calls) {
    const body = calls.map(([method, params]) => ({ jsonrpc: '2.0', id: ++rpcId, method, params }));
    const response = await fetch(RPC, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(body) });
    if (!response.ok) throw new Error(`RPC ${response.status}`);
    const byId = new Map((await response.json()).map((reply) => [reply.id, reply]));
    return body.map(({ id }) => byId.get(id));
  }

  // rpc takes [method, params] pairs and resolves to their replies in order.
  function create(rpc = plainRpc) {
    async function baseName(address) {
      const [reply] = await rpc([readAt(BASE_REVERSE, `0x4ec3bd23${pad(address.slice(2))}`)]); // nameForAddr(address)
      if (!reply?.result || reply.result === '0x') return null;
      const r = reader(reply.result);
      const name = safeName(r.string(r.num(0)));
      if (!name?.endsWith('.base.eth')) return null;
      // Any wallet can claim any name in reverse, so the name shows only if it also points back to this wallet.
      const node = namehash(name);
      const [found] = await rpc([readAt(BASE_REGISTRY, `0x0178b8bf${node}`)]); // resolver(bytes32)
      const resolver = found?.result ? reader(found.result).address(0) : null;
      if (!resolver || ZERO.test(resolver)) return null;
      const [back] = await rpc([readAt(resolver, `0x3b3b57de${node}`)]); // addr(bytes32)
      return back?.result && reader(back.result).address(0) === address ? name : null;
    }
    async function ensName(address) {
      // reverse(bytes address, uint256 coinType 60 for Ethereum)
      const data = `0x5d78a217${pad('40')}${pad('3c')}${pad('14')}${address.slice(2).padEnd(64, '0')}`;
      const response = await fetch(ENS_RPC, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'eth_call', params: [{ to: ENS_RESOLVER, data }, 'latest'] }) });
      const r = reader((await response.json()).result);
      return safeName(r.string(r.num(0)));
    }
    const names = new Map();
    function walletName(address) {
      if (!names.has(address)) {
        names.set(address, (async () => (await baseName(address).catch(() => null)) ?? ensName(address))()
          .catch(() => { names.delete(address); return null; }));
      }
      return names.get(address);
    }
    return walletName;
  }

  window.depackNames = { create };
})();

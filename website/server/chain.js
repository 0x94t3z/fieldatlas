// Reads Base for the vote: whether a signature belongs to a wallet, and what ATLAS a wallet held at a block.
// Shared by the vote function and tools/vote-tally.mjs, so a recount checks votes exactly as they were accepted.
import { createPublicClient, http, verifyTypedData } from 'viem';
import { base } from 'viem/chains';

export const DEFAULT_RPC = 'https://mainnet.base.org';
const BALANCE_OF = [{
  type: 'function', name: 'balanceOf', stateMutability: 'view',
  inputs: [{ name: 'owner', type: 'address' }], outputs: [{ name: '', type: 'uint256' }],
}];

export function baseClient(rpc = DEFAULT_RPC) {
  return createPublicClient({ chain: base, transport: http(rpc, { timeout: 10000, retryCount: 1 }) });
}

// A regular wallet's signature is checked here without the network. Anything else, such as a smart wallet's
// (ERC-1271, or ERC-6492 before the wallet is deployed), is checked by Base itself.
export function makeVerifier(client) {
  return async (typedData, signature, address) => {
    if (signature.length === 132) {
      try {
        if (await verifyTypedData({ address, signature, ...typedData })) return true;
      } catch { /* not a plain wallet signature; ask Base below */ }
    }
    return client.verifyTypedData({ address, signature, ...typedData });
  };
}

export function makeBalanceReader(client, token) {
  return (owner, block) => client.readContract({
    address: token, abi: BALANCE_OF, functionName: 'balanceOf', args: [owner], blockNumber: BigInt(block),
  });
}

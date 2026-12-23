// The message a holder signs to vote, shared by the Wanted page, the vote function and the recount tool so all three
// read the same words. It is EIP-712 typed data on Base: wallets show each field, and smart wallets can sign it too.

export const CHAIN_ID = 8453;

export const DOMAIN = { name: 'Field Atlas collection vote', version: '1', chainId: CHAIN_ID };

export const TYPES = {
  Vote: [
    { name: 'round', type: 'uint256' },
    { name: 'collection', type: 'string' },
    { name: 'voter', type: 'address' },
    { name: 'time', type: 'uint256' },
  ],
};

// The typed data for one vote. `time` is unix seconds; a later signed vote from the same wallet replaces an earlier one.
export function voteTypedData({ round, collection, voter, time }) {
  return { domain: DOMAIN, types: TYPES, primaryType: 'Vote', message: { round, collection, voter, time } };
}

// The same, in the JSON form eth_signTypedData_v4 takes, which also lists the domain's own fields.
export function walletTypedData(vote) {
  const typed = voteTypedData(vote);
  return JSON.stringify({
    ...typed,
    types: {
      EIP712Domain: [{ name: 'name', type: 'string' }, { name: 'version', type: 'string' }, { name: 'chainId', type: 'uint256' }],
      ...typed.types,
    },
  });
}

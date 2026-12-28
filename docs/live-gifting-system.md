# TJ CHATT LIVE Gifting — Gulab Bagh system

Original TJ CHATT catalog (not a copy of any other app's artwork, names
or prices): Gulab 1, Dil Spark 5, Garam Chai 10, Mor Pankh 25,
Noor Lantern 50, Sitara Jhoomar 100, Kohinoor 250, TJ Rocket 500,
Baaz Flight 1000, Sher Roar 5000, Gulab Bagh 10000, Noor Jahan 20000 coins.

## Hisab (accounting shape, learned from how LIVE gifting works generally)

1. Viewer side: coins balance. Sending a gift debits exactly the
   catalog price from `users/{uid}/wallet/main` in the same Firestore
   batch as the gift comment and the stream counters. Rules reject any
   other amount, any forged catalog id/name/price, and any client-side
   balance increase. Coins cannot be forged by the client.
2. Host side: `giftsCount` and `giftsCoins` on the stream are an
   appreciation/popularity score only.
3. Cash: a gift is NOT a cash promise. There is no coin purchase, no
   earning/credit route, no creator payout split and no cash-out in
   this system. Those need a separate product, payment and legal
   decision (store billing fees, taxes, KYC, e-money rules) before
   anything is promised to users.
4. Animation: Small gifts show a banner, Big gifts stay longer,
   Legendary gifts (Baaz Flight, Sher Roar, Gulab Bagh, Noor Jahan)
   show a large animated emote to every viewer in the room, driven by
   the gift comment so host and viewers all see it.

## Security locks

- Catalog id + name + coins must match exactly in Firestore rules.
- Wallet debit, gift comment and stream counters move atomically.
- Balance can never increase through client rules.
- Slow-mode, banned-words, mute/kick and spam rate limits still apply
  to gift comments.

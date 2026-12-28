# TJ CHATT Design System (one scale, every screen)

Abdul (2026-12-28): front end kuch bara, kuch chota, kuch purana lagta tha.
Wajah: har screen apna size/radius use kar rahi thi. Ab ek hi scale hai —
`TjPremiumTokens` (ui/components/TjPremium.kt). Naya size invent mat karo,
token chuno. Creamy-rose identity apni hai, kisi app ki copy nahi.

| Cheez | Size |
|---|---|
| Spacing | 4 / 8 / 12 / 16 (screen) / 20 / 24 |
| Radius | 12 chota, 20 card, 28 bara sheet/dock, pill |
| Icon | 18 chota, 22 darmiyana, 26 bara |
| Avatar | 32 / 44 / 56 / 88 |
| Touch target | 48 kam se kam |
| Button | 52 height, chip 36 |
| LIVE/reels rail button | 52, header icon button 44 |
| Text | TjTypography only (Type.kt), hardcode fontSize nahi |
| Rang | Cream/Rose/Gold tokens (Color.kt), LIVE sirf crimson accent |

LIVE, feed, reels, chat, profile, call, AI — sab isi scale par hain.
Naya feature banate waqt pehle token dekho; size na mile to token add
karo aur yahan likho, screen mein naya number mat dalo.

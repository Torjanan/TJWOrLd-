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

2026-12-28 quality batch: Spacer (411 jagah), padding (299) aur
Arrangement.spacedBy (118) bhi isi scale ke token par hain —
6/10/14 jaise off-scale size nearest token (8/8/12) par aye.
IconButton touch target 48dp. Rang jo token se exact match thay
(12 jagah) token par aye; gradient ke khaas rang waisay hi hain.

2027-01-01 redesign Batch 1: 6 rang (Pearl Lavender, Aqua Mint,
Sunset Coral, Royal Sapphire, Creamy, gold branding), har screen
ek rang (`TjScreenColours`), headings Cinzel serif + body Plus
Jakarta. Detail: `docs/design-redesign-batch1.md`.

2027-01-01 BARA STRUCTURE REDESIGN Batch 1 (Abdul: main structure
bilkul change nahi hua tha): sirf rang/alfaaz nahi, asal layout
tartib nayi — shared pieces `ui/components/TjStructure.kt`
(TjSectionHeader, TjQuickActionTile, TjGlassPanel, TjSummaryStat,
TjStatePill). Home: hero panel (profile + LIVE/Reels/Story/TJ AI
tiles) -> stories section -> do-row composer -> feed section header.
Chats: header -> summary/quick-action panel -> tabs -> search ->
section-header list, card mein accent bar + time pill + preview
badge. Reels: floating top glass bar, rail glass panel, bottom
info glass card. Citizens: hero -> search -> summary stats ->
online strip -> featured wide card -> grid naye accent-band cards.
Koi naya text nahi (AppStrings purane alfaaz, paanch zuban safe).
Baqi structure batches PENDING: Profile/Settings/LIVE/TJ AI/inner
screens.

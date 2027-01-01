# TJ CHATT redesign — Batch 1 (foundation + Home + Chats + orb dock)

Abdul orders (2027-01-01): exact approved design, koi feature kam nahi
(jagah change OK), naya feature pehle batana, version 1.O/25 aur package
`com.torjanan.tjchatt` unchanged, rules deploy nahi.

## 6 rang (tokens: `ui/theme/Color.kt`)

| Rang | Design | Istemal |
|---|---|---|
| Pearl Lavender | 11 | Chatting bubbles, TJ AI, comments |
| Aqua Mint | 8 | Home, Search, Story |
| Sunset Coral | 9 | Profile, Post, Citizens, Friends, Notifications, Create |
| Royal Sapphire | 10 | LIVE top, Chats top, Calls |
| Creamy | 1 | Har screen ki bunyad, Reels frame, Settings |
| Gold branding | 2 Dark Royal Gold | TJ CHATT wordmark, TJ AI orb, top TJ |

Har family: `soft` (glass tint), `main` (ring/icon), `deep` (safed
writing, WCAG AA), `ink` (soft par gehri writing). Rose sirf Like
flower/gift pehchan hai. Writing: headings/wordmark Cinzel serif
(Design 2), body Plus Jakarta (asaan parhna) — `ui/theme/Type.kt`.

## Per-screen ek rang map

Code mein pakka: `TjScreenColours` (Color.kt). Home=Aqua Mint,
Chats/ChatDetail/Groups/Comments/AI=Pearl Lavender, Calls/LIVE=Royal
Sapphire, Profile/Post/Citizens/Friends/Notifications/Create=Sunset
Coral, Search/Story=Aqua Mint, Reels/Settings=Creamy,
Splash/Auth=Gold. Creamy bunyad + gold branding har screen par;
map screen ka pehchan rang hai. 86 inner screens apne batch mein
isi map ke rang par ayengi.

## Batch 1 mein kya bana

- Shared components (`ui/components/TjBrand.kt`): `TjWordmark`,
  `TjTopMark`, `TjAiOrb`, `TjGlassTopBar`, `TjGlassBubbleCard`,
  `TjOrbDock` — baqi batches yahi istemal karengi.
- `EmeraldHeaderBar` ab `TjGlassTopBar` hai: har screen apne rang
  mein, "TJ CHATT" gold wordmark. Call sites/features waisay hi.
- Home: Design 1 structure (story row, composer, feed card) +
  Aqua Mint + Design 16 orb dock. Feed/stories/likes (rose)/
  comments/share/download locks/profile tap sab maujood.
- Chats list Mix 1: creamy bg, pearl lavender bubble rows, aqua
  Saved card, sapphire top, gold unread badge, orb dock. Search,
  tabs (All/Groups/Calls), badges, blocked filtering, New Chat
  pill, TJ AI floating orb (content nahi chhupta) sab maujood.
- Bottom dock Design 16: tairti creamy glass patti, har tab apne
  rang ka orb, beech utha gold TJ orb = Create (maujooda kaam),
  TJ AI alag floating orb. Routes/badges/testTags unchanged.

## Baqi batches (Abdul check ke baad, isi map par)

2. Chatting system full mix (Design 16 bubbles) + group screens.
3. Profile/Post/Citizens (Design 15 grid, Sunset Coral).
4. LIVE (Design 13, sapphire top, creamy bg) + Go Live/summary.
5. Reels (creamy frame orb) + comments mix (4+1).
6. Calls (4 designs), Create (heart), Search, Friends.
7. Settings (3+4), Login/Create/Forgot (original 4).
8. Group colour/logo, Story (2-4), baqi 14+ inner screens,
   notifications, sheets/dialogs — har screen ek rang.

Naya feature koi nahi lagaya. Design images mein dikhne walay
Pinned chats / Moments grid / TJ AI home card jaisay naye hisay
Abdul ki ijazat ke baghair nahi lagaye — report mein queue hain.

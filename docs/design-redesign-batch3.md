# TJ CHATT redesign — Batch 3 (Profile/Post/Citizens + LIVE + Reels/Comments)

Abdul orders (2027-01-01): exact approved design, koi feature kam
nahi (jagah change OK), naya feature pehle batana, version 1.O/25
aur package `com.torjanan.tjchatt` unchanged, rules deploy nahi.
Batch 1 tokens/components (`TjBrand.kt`, `TjScreenColours`) hi
istemal hue — naya rang system nahi bana.

## Kya bana

- Shared (`ui/components/TjBrand.kt`): `tjCoralGridTile` (Design 15
  grid kinari), `tjLiveCreamyBackdrop` + `tjSapphireTopScrim`
  (Design 13), `tjCreamyOrbFrame` (Reels 4), `tjPearlSheetColor` +
  `TjSapphireSheetTop` + `TjThreadRail` (Comments mix 4+1).
- Profile/Post/Citizens (Design 15 grid, Sunset Coral Design 9):
  creamy bunyad coral chamak ke saath, header card coral glass gold
  kinari, avatar ring coral/gold (LIVE ring wohi), stats coral
  tiles, tabs/empty states coral, PostCard profile par coral
  (Home ki aqua shakl waisi hi — `colour` parameter), Photos
  3-column grid tiles, Reels 2-column grid tiles, Citizens
  2-column grid (hero/search full-width), hero/canvas coral-gold.
- LIVE (Design 13, sapphire top Design 10, creamy bg Design 1):
  room full-screen video creamy bunyad par, upar sapphire scrim,
  host pill/follow/viewers/close/pinned/guest slots sapphire glass
  gold kinari, comments sapphire glass, gift comment Gulab
  rose/gold, composer sapphire, co-host/share/report sapphire orb,
  gift button Gulab rose, heart rose Like wohi, host pills
  sapphire. Live feed creamy + sapphire cards, Go Live camera
  full-screen creamy bunyad sapphire top, summary creamy.
  Gift panel Gulab: creamy sheet, rose/gold tiles/tiers/recharge —
  appreciation only, koi cash wada nahi, text/locks wohi.
  Guests/moderation sheets creamy.
- Reels (Reels 4 creamy frame orb): bahar creamy bunyad, har reel
  creamy+gold gol frame mein, top back/fit/create creamy orb,
  rail buttons creamy orb gold kinari (rose Like wohi), avatar
  ring creamy/gold/rose, empty state creamy.
- Comments (mix 4+1): post/reel/video teeno sheets pearl glass,
  upar sapphire top gold kinari ke saath, har comment threaded
  rail (sapphire nuqta + pearl lakeer) aur pearl bubble mein.

## Features barqarar (koi kam nahi)

Follow/block/report, privacy public/friends/private, download
don't-share locks, rose likes, profile tabs (videos/reels/most
shared/photos/posts/favourites), edit profile, message/call,
friend request, LIVE SFU/caps/heartbeat (logic bilkul nahi
chheda), co-host maujooda hi, gifts appreciation only, reels
share/save/favourite/mute/fit-fill/delete/block, comments
report/delete/pagination/input caps. Sirf shakl/rang/jagah badli;
logic, rules, version, package nahi chhede. Saare testTags wohi.

## Naya feature queue (Abdul ki ijazat ke baghair NAHI lagaya)

- Batch 1/2 queue wohi: Pinned chats, Moments grid, TJ AI home
  card, attachment Camera/File/Location orb.
- Is batch mein koi naya feature nahi lagaya; design tasveeron
  mein dikhne wala koi naya hisa (maslan profile highlights ring,
  LIVE gift leaderboard) ijazat ke baghair nahi lagaya.

## Baqi

Phone test pending — CI green shakl ka saboot nahi, Abdul ka
phone check asal hai. Agle batches Batch 1 doc ke map par:
Calls/Create/Search/Friends, Settings/Auth, Story + baqi inner
screens/sheets/dialogs — har screen ek rang.

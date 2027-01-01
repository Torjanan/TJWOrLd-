# TJ CHATT redesign — Batch 5 FINAL (Story 2-4 + inner screens + sweep)

Abdul orders (2027-01-01): exact approved design, koi feature kam
nahi (jagah change OK), naya feature pehle batana, version 1.O/25
aur package `com.torjanan.tjchatt` unchanged, rules deploy nahi.
Batch 1 tokens/components (`TjBrand.kt`, `TjScreenColours`) hi
istemal hue — naya rang system nahi bana. Story 1 REJECTED,
istemal nahi hua.

## Story 2, 3, 4

- Story 2 create: aqua sheet/heading, background rang 6 approved
  families se (aqua/sapphire/coral/pearl/gold deep), selected dot
  gold kinari. Maujooda picker/caption/privacy/HD/upload locks
  waisay hi. Camera se seedha capture app mein hai hi nahi — woh
  naya feature hai, queue mein (neeche), banaya nahi.
- Story 3 tray bubbles: har story aqua glass bubble + gold kinari,
  aqua ring (purana pearl ring gaya), add-story badge aqua deep.
  LIVE bubble waisa hi.
- Story 4 sapphire frame viewer: full-screen story gird royal
  sapphire frame + gold kinari, top/bottom sapphire scrim, retry/
  buffering/viewers sapphire. Tap pause, mute, download lock,
  privacy, report, delete, close sab maujooda hi.

## Inner screens — har screen EK rang (6 mein se)

Map code mein pakka: `TjScreenColours` (Color.kt) Batch 5 hisa.
Shared: `tjSheetColor`, `tjInnerBubbleBorder`, `TjInnerSheetTop`,
`tjStoryTrayBubble`, `tjSapphireViewerFrame` (TjBrand.kt).

| Screen/sheet/dialog | Rang | Kahan |
|---|---|---|
| Favourites / Saved | Gold | Profile favourites tab (gold accent), saved |
| Feedback + admin inbox | Pearl Lavender | FeedbackSheet + delete dialogs |
| Gifts wallet / coin packs | Gold | LiveGiftPickerSheet (balance, packs, recharge) |
| Edit profile | Sunset Coral | EditProfileDialog card |
| Blocked / blocked profile | Royal Sapphire | Settings blocked dialog, block confirms |
| Language | Aqua Mint | Settings language dialog |
| Privacy | Royal Sapphire | Settings privacy + ChangePrivacyDialog + LIVE moderation |
| Report | Sunset Coral | ReportUi dialog, reason chips coral/gold/aqua |
| Account delete | Sunset Coral | Settings delete dialog (danger red sirf warning) |
| New chat (+ group dialogs) | Pearl Lavender | New Chat card + chat/group dialogs |
| Media viewer | Creamy | Full-screen photo gold/creamy frame |
| Help/about, terms/policy, logout, diagnostics | Creamy | Settings dialogs |
| Splash/entry, email verification | Gold | Batch 4 gold auth waisa hi, map mein pakka |
| Music (reel/video upload fields) | Sunset Coral | Reel/video dialogs |
| Filters | Aqua Mint | LIVE filter presets (neon preset aqua/coral) |
| Share | Pearl Lavender | SharePost/Video dialogs |
| Voice note / document / TJ AI image / TJ AI live voice | Pearl Lavender | TJ AI + live voice sheet + workspace |
| Offline | Royal Sapphire | OfflineBanner sapphire |
| Empty / loading | Creamy | EmptyStateCard creamy, loading dots gold |
| Permission | Royal Sapphire | Notification permission rationale dialog |
| Private locked profile | Sunset Coral | UserProfile locked/blocked dialogs |
| Follow requests | Sunset Coral | Friends requests dialogs (coral screen) |
| Co-host (LIVE guests) | Royal Sapphire | LiveGuestsAndViewersSheet + host action dialog |
| Screen share | Royal Sapphire | Call dialogs (sapphire calls) |
| Search filters | Aqua Mint | Search tabs (aqua screen, Batch 4) |

## Sweep (poora app)

- Purana blue/violet: screens/components mein old token istemal
  (Emerald*/Violet*/ElectricBlue/NeonCyan/SkyCyan/CosmicPink/
  ProfileIndigo/GlassSky/GlassViolet/Option*) ZERO reh gaya;
  legacy token VALUES bhi 6 families par repoint (Color.kt) taake
  kahin purana rang render na ho. Google "G" brand rang waisay hi.
- Dead buttons: koi nahi mila (sirf chat bubble tap jaan boojh kar
  khamosh hai, long-press actions — comment code mein hai).
- Back har jagah: dialogs/sheets ke onDismiss aur screens ke back
  maujooda hi, koi hataya nahi. Options smaller, duplicates nahi
  banaye. Unused purane imports saaf hue (shakl par asar nahi).

## Naya feature queue (Abdul ki ijazat ke baghair NAHI lagaya)

App mein hai hi nahi, is liye design bhi nahi lagaya:
analytics screen, hashtag page, QR code, archive, onboarding,
close friends, saved collections (saved/favourites maujood hai,
collections nahi), link preview, scheduled posts, referral, VIP
membership, earnings/payout screen, app update checker, story
camera capture, drafts screen (sirf TJ AI live draft text hai),
post photo upload asal % (Batch 4 queue), pinned chats, moments
grid, TJ AI home card, attachment camera/file/location orb
(Batch 1/2 queue).

## Baqi

Phone test pending — CI green shakl ka saboot nahi, Abdul ka phone
check asal hai. Rules deploy nahi hue. Version/package unchanged.

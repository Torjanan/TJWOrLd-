# Chat pin, reactions pill, profile stats (2026-12-28)

Abdul ki list se add hue. Design creamy-rose apna hai; pattern
WhatsApp/Telegram (pinned banner, reactions pill) aur
Instagram/TikTok (profile stats row) se seekha, copy nahi.

## Pinned message
- Long-press message -> "Pin message". Ek chat mein ek pin.
- Upar banner: tap = message par scroll (purana ho to load-more),
  X = unpin.
- Sirf `pinnedMessageId` + `pinnedBy` store hota hai, text copy nahi.
  Rules check karte hain ke id isi conversation ka asal message hai,
  pinnedBy khud ho, aur sirf participant pin/unpin kare.
- Pinned message delete ho to pin khud saaf ho jata hai (usi batch mein).

## Reactions pill
- Long-press -> emoji row (🌸 ❤️ 😂 😮 😢 👍 🔥). Wahi emoji dobara
  tap = reaction hat gaya. Bubble ke neeche pill mein count dikhta hai.
- `reactions` map uid -> emoji. Rules: sirf apni uid key badal sakti
  hai, value allowlist se hi hogi, participant ke ilawa koi nahi.
  Transaction se do log ek sath react karein to ek doosre ko nahi mitata.

## Profile stats
- Friends/Posts/Reels/Videos/Stories ke sath Likes/Shares/Comments row,
  apni aur doosre ki profile dono par. Count compact (1.2K, 3.4M).
- Sirf visible (privacy-filtered) loaded content ka sum hai; private
  content ka count leak nahi hota. 50+ wala load-more note waisa hi hai.

## Language switch
- Pehle se tha (English/Urdu/Pashto/Arabic/Spanish); naye feature ke
  label bhi paanchon language mein `AppStrings` mein add hue, settings
  Language row aur dialog title bhi localized hue.
- Baki purani hardcoded strings abhi bhi hain — poori app ek sath
  strings par le jana alag bara kaam hai, jhoot dawa nahi.

## Privacy Policy + Terms
- Settings -> Privacy Policy: data istemal, private/friends lock,
  don't-share, TJ AI ko data jana, coins = score cash promise nahi,
  aur Terms (spam/fake/abuse mana, report/block/delete).

## Quality upgrade is batch mein
- Pure logic (`ChatReactionLogic`, `ProfileContentLogic.stats/formatCount`)
  unit test ke sath; rules emulator test pin/reaction pass+fail dono.
- Naye icon-only button par contentDescription (pin banner, unpin).
- Text ke sath wale decorative icon par description jaan boojh kar
  nahi (screen reader duplicate parhega) — ye sahi accessibility hai.
- Baki quality list (Crashlytics, bari files todna, saari strings)
  abhi baqi hai; is batch mein nahi hua.

Quality batch 2: settings/chat/search/friends label AppStrings par
(5 language), deprecated ScreenShare/Reply icon AutoMirrored,
ChatGroupDialogs.kt + SettingsScreen.kt alag file (bari file tooti).

Worker audit (Agent 10 style) 2026-12-28 raat: LIVE session 4 ghantay
max (ek join dinon nahi chal sakta), production mein secret ghayab ho
tab bhi quota fail-closed, AI image job submit ke baad cap refund
band, Gemini doc size ghayab ho to max weight. Worker test 80/80 +
naya production fail-closed test.

Quality batch 3 (raat): padding/spacedBy token, feed/reels/video/LIVE/
AI/profile/settings/chat/components label AppStrings par (save/comments
naye), bari file tooti — ChatGroupDialogs, SettingsScreen, FeedDialogs,
ChatMessageBubble, ReelDialogs, UserProfileScreen alag file.
Performance audit fix: typing write sirf state badalne par (har harf
par nahi), doc parser zip-bomb cap (100 entries / 30MB kul).
Baki audit queue: root listeners tab-wise band, friends chunk cap,
duplicate service listener, backfill scan flag, heartbeat 300s,
TjPerf har animation par — ye bare change hain, phone test ke baad.

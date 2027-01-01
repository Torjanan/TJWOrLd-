# TJ CHATT redesign — Batch 2 (chatting + group + TJ AI + notifications)

Abdul orders (2027-01-01): exact approved design, koi feature kam
nahi (jagah change OK), naya feature pehle batana, version 1.O/25
aur package `com.torjanan.tjchatt` unchanged, rules deploy nahi.
Batch 1 tokens/components (`TjBrand.kt`, `TjScreenColours`) hi
istemal hue — naya rang system nahi bana.

## Kya bana

- Shared (`ui/components/TjBrand.kt`): `tjCreamyBackdrop`
  (creamy bunyad + screen rang ki chamak, dark mein dark royal
  gold), `TjGroupMark` (pearl orb + gold ring + TJ — group ka
  naya logo), `TjRadialOrbMenu` (Design 16 qaus menu),
  `TjPromptBubble` (TJ AI suggestion gubbaray).
- Chat conversation (Design 16, Pearl Lavender Design 11):
  creamy bg, pearl glass header gold kinari ke saath, tairte
  bubbles (apna gehra pearl safed writing, doosre ka creamy
  pearl glass gold kinari), seen tick aqua, reactions pill pearl,
  pinned banner pearl/gold, reply bar pearl, composer creamy
  glass. Gold `+` orb se radial attachment menu khulta hai:
  Photo (pearl), Video (sapphire), Voice (coral) — teeno
  maujooda kaam, purane testTags wohi.
- Group: list/header/info/create/forward har jagah `TjGroupMark`
  logo; create/info dialogs creamy pearl glass gold kinari,
  member rows pearl bubble, avatar + pearl checkbox.
- TJ AI: chamakta pearl orb hero (gold ring), prompt bubbles,
  apna bubble gehra pearl, TJ AI bubble creamy pearl glass,
  avatar `TjAiOrb`, composer/input/send/mic pearl-gold.
  Chat/image/docs/mic/Live Voice/feedback sab andar wohi,
  quotas/caps bilkul nahi chhede.
- Notifications: floating glass bubbles (`TjGlassBubbleCard`,
  Sunset Coral pehchan), avatar coral orb gold ring, unread
  gold nishan, icon rang 6-rang families se (rose sirf Like).

## Features barqarar (koi kam nahi)

Typing, seen/sent, reactions, pin/unpin + banner scroll, reply,
forward, copy, delete, report, download don't-share pill,
voice notes (record/play/download), photo/video + HD toggle +
upload progress/cancel, chat search, blocked filtering/member
naam chhupana, group admin/leave/delete/add-member limits,
calls buttons, TJ AI quotas/image/docs/mic/Live Voice/feedback,
notifications filters/mark-all-read/profile tap/pagination.
Sirf shakl/rang/jagah badli; logic, rules, version, package
nahi chhede.

## Naya feature queue (Abdul ki ijazat ke baghair NAHI lagaya)

- Attachment menu ke Camera / File / Location orb (Design 16
  tasveer mein thay, app mein ye kaam maujood nahi — naya
  feature hai, pehle Abdul ka faisla).
- Batch 1 queue wohi: Pinned chats, Moments grid, TJ AI home
  card.

## Baqi

Phone test pending — CI green shakl ka saboot nahi, Abdul ka
phone check asal hai. Agle batches Batch 1 doc ke map par:
Profile/Post/Citizens, LIVE, Reels/comments, Calls/Create/
Search/Friends, Settings/Auth, Story + baqi inner screens.

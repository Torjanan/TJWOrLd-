# TJ CHATT redesign — Batch 4 (Calls + Create + Search + Friends + Settings + Login)

Abdul orders (2027-01-01): exact approved design, koi feature kam
nahi (jagah change OK), naya feature pehle batana, version 1.O/25
aur package `com.torjanan.tjchatt` unchanged, rules deploy nahi.
Batch 1 tokens/components (`TjBrand.kt`, `TjScreenColours`) hi
istemal hue — naya rang system nahi bana.

## Kya bana

- Shared (`ui/components/TjBrand.kt`): `tjCallBubbleBar`,
  `TjGlowingVoiceOrb`, `TjCreateHeartOrb` (Create 3 heart),
  `tjAquaSheetColor`, `tjCoralSheetColor`, `tjPearlCardColor`,
  `tjCoralBubbleBorder`, `tjAquaBubbleBorder`, `tjAuthGoldFrame`.
- Calls approved set: list creamy lavender (pearl backdrop, pearl
  header, contact bubble cards), recent call activity aqua bubbles
  (aqua glass card, aqua/gold orb), video full-screen (remote
  video waisa hi) bubble controls (gehra pearl glass bubble bar,
  gold kinari; incoming accept/decline bhi bubble mein), voice
  glowing orb (avatar ke gird pearl/aqua chamak, gold ring, deep
  creamy-lavender pas-e-manzar). PiP gold frame.
- Create approved: radial orb menu (Post coral, Story aqua, Video
  coral, Reel aqua — maujooda kaam/testTags), option cards aqua
  (Go Live / Watch Live / TJ AI aqua glass, gold kinari), Create 3
  heart orb hub header mein, post editor coral (coral glass, heart
  orb, coral heading), story/reel/video editor bhi coral.
  Camera full-screen Create 3 heart: Go Live camera par heart orb
  (sajawat; camera/mic/flip/live controls maujooda hi).
- Upload progress screen: preview + caption + progress ring %
  (aqua ring, beech mein %) + public/friends/private (selected
  coral, baqi aqua chips) + don't-share toggle — story/reel/video
  teeno upload screens par ek hi `TjUploadProgressCard` +
  `PrivacyChoiceSection`. Post photo upload mein % maujood nahi
  tha, loading state waisa hi (naya % invent nahi kiya).
- Search approved: aqua mint backdrop/header/search field/tabs,
  user rows aqua bubble, reel/group rows aqua bubble cards.
  Blocked filtering aur saare tabs (Users/Posts/Videos/Reels/
  Groups) waisay hi.
- Friends approved: sunset coral backdrop/header/search/tabs,
  friend/request/suggestion cards coral bubble, coral call icons.
  Requests accept/decline/cancel, unfriend/block/report waisay hi.
- Settings 3+4: sapphire top (Design 3 header), sapphire toggles
  (checked sapphire track, gold kinari), pearl cards (Design 4
  pearl bubble card, sapphire/pearl icon orb, pearl dividers),
  language radio sapphire. Privacy/language/blocked/account
  delete/logout/verification resend sab waisay hi.
- Login/Create/Welcome/Forgot original 4: gold branding
  (`TjWordmark`), creamy card gold frame, mode chips/submit/fields
  gold, Google pill gold kinari. Colour-swapped versions REJECTED
  — istemal nahi hue. Welcome splash poora gulab + gold wordmark.

## Features barqarar (koi kam nahi)

WebRTC calls/screen share/privacy warning/audio routes/permissions,
create/upload locks (orphan-photo, length caps, HD, in-flight
dismiss lock), privacy public/friends/private + don't-share,
search blocked filtering/server search/pagination, friends
requests, settings privacy/language/account delete, auth
email/Google/forgot/verification/nonce. Sirf shakl/rang/jagah
badli; logic, rules, version, package nahi chhede. Saare testTags
wohi (create hub testTags radial orb par gaye, naam wohi).

## Naya feature queue (Abdul ki ijazat ke baghair NAHI lagaya)

- Batch 1/2 queue wohi: Pinned chats, Moments grid, TJ AI home
  card, attachment Camera/File/Location orb.
- Post photo upload ka asal % (abhi sirf loading hai; % ke liye
  upload pipeline mein progress callback lagana hoga — naya kaam,
  pehle Abdul ka faisla).
- Create camera se seedha photo/video capture (abhi camera
  full-screen sirf Go Live hai; Create se capture naya feature hai).

## Baqi

Phone test pending — CI green shakl ka saboot nahi, Abdul ka
phone check asal hai. Agla batch: Story (2-4), group colour/logo
baqi hisay, notifications/sheets/dialogs + baqi inner screens —
har screen ek rang. Rules deploy nahi hue.

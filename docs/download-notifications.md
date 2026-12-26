# Download + notifications (WhatsApp standard)

## Download
- `core/MediaDownloadHelper.kt`: saves visible media to
  Pictures/Movies/Music `TJ CHATT` (MediaStore `IS_PENDING` on Android
  10+, legacy public folder + media scan on Android 9 and below, runtime
  storage permission only there).
- Surfaces: post/video/reel overflow menu, story viewer, chat long-press
  (photo/video/voice), fullscreen photo viewer, profile photo (own +
  other; blocked user's profile photo/posts/videos offer no download).
  Only media the user can already see is offered.
- SSRF lock: https only, host allowlist `res.cloudinary.com` +
  `*.googleusercontent.com`, no userinfo/non-443 ports, every redirect
  hop re-validated, no auth header sent to the CDN, Content-Type must
  match the kind, streamed size caps (image/audio 25 MB, video 150 MB),
  filename sanitized (no path escape, one extension). Legacy base64 is
  size-capped and magic-byte sniffed; unknown payloads are refused.
- Progress/complete/failed on the Downloads notification channel;
  complete tap opens the saved file.

## Notifications
- Push is **data-only, high priority** from the live sender (Cloudflare
  Worker `POST /push/send`); `backend/fcm-functions` (needs Blaze, not
  the live sender) sends the identical shape. No FCM notification
  payload, so the app renders every push itself in foreground,
  background and killed-app states.
- One canonical dedup key per real event (`n_message_<id>`,
  `n_call_<id>`, `n_like_<item>_<sender>`, …) shared by Worker data,
  the realtime Firestore listener and the in-app stream; shown keys and
  per-chat thread history persist across process death. One event can
  never alert twice, even if both backend senders run.
- Channels: Messages (high, heads-up, sound+vibration), Social, Calls,
  Downloads (low, silent). Legacy `tj_alerts_channel` is deleted.
- Messages: per-chat MessagingStyle (last 5 lines, sender Person,
  avatar large icon fetched only from the download CDN allowlist,
  size-capped, applied as silent repost), grouped summary
  ("N messages from M chats"), badge counts, Reply (RemoteInput) +
  Mark as read actions. Social groups separately with its own summary.
- Open-chat suppression: the chat on screen in the foreground never
  alerts (no tray, no snackbar); opening a chat cancels its tray
  notification/summary and marks its notification docs read, including
  arrivals while it stays open — badge stays correct.
- Lockscreen shows name + preview, like WhatsApp.
- Reply/Mark-read receiver auth lock: the action carries the account id
  it was posted for and is dropped after logout/account switch; reply
  re-reads the conversation and refuses unless the signed-in user is
  still a participant (Firestore rules enforce the same on the write).
  FCM display likewise requires the signed-in account to match the
  addressed recipient, and respects the notifications toggle.
- Call notification style/channel unchanged; call logic untouched. A
  call already alerted via FCM never re-rings from the listener (same
  canonical key).

## Not phone-verified yet
Killed-app push, Reply/Mark-read from the tray, avatar large icon,
download to gallery (Android 10+ and legacy), and channel settings on a
real device still need Abdul's phone test after the next APK build.
Worker changes deploy via the existing GitHub→Cloudflare auto-deploy on
push. Older APKs still display data-only pushes through their existing
`onMessageReceived` path (plain alert, no grouping/reply); the new APK
adds the full WhatsApp-style rendering. Deploy Worker + APK together
when possible so dedup keys match on both sides.

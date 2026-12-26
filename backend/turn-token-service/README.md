# TJ CHATT Authenticated TURN, Cloudinary Signing, AI & Push Service (Cloudflare Workers)

This free-tier **Cloudflare Worker** serves authenticated endpoints for TJ CHATT (no Google Cloud Run, no Firebase Blaze plan, no billing card required, zero npm dependencies). Every route below requires a Firebase ID token (`Authorization: Bearer <token>`), verified via Google's public RS256 JWKs (`crypto.subtle`):
1. **WebRTC TURN (`GET /turn-credentials`)**: Issues short-lived Cloudflare TURN ICE servers.
2. **Cloudinary Signing (`POST /cloudinary/sign-upload` and `POST /cloudinary/delete`)**: Scopes assets strictly to the caller's UID — videos/thumbnails under `tj_chatt/videos/<uid>/<videoId>/...`, standalone images under `tj_chatt/images/<uid>/<imageId>` — generates a short-lived SHA-1 upload signature, and deletes owner assets without ever exposing `CLOUDINARY_API_SECRET` in the Android APK.
3. **TJ AI (`POST /ai/chat`, `POST /ai/image`)**: xKiro free-tier chat and image generation with server-fixed models/prompts and daily caps (see below).
4. **FCM Push (`POST /push/send`)**: Fixed server-side notification templates; recipient tokens and sender/recipient relationship are verified in Firestore with a service account (see below). The `FIREBASE_SERVICE_ACCOUNT_JSON` secret was added on 2026-12-25, so push is configured; `501 PUSH_NOT_CONFIGURED` is returned only if that secret is missing/invalid, and the app then falls back silently.
5. **LIVE streaming (`POST /live/session`, `/live/publish`, `/live/subscribe`, `/live/renegotiate`, `/live/close`, `/live/kick`)**: Brokers Cloudflare Realtime SFU sessions for live streams; the SFU app secret never leaves the Worker (see below). Without the SFU env/service account the routes return `503 LIVE_NOT_CONFIGURED` and the app falls back to the chat-room live.

## Deploy / Update from Mobile Browser (Cloudflare Dashboard — Beginner Guide)

1. Open [dash.cloudflare.com](https://dash.cloudflare.com) on your phone browser and sign in.
2. Tap **Compute (Workers)** → **Workers & Pages** → open your existing `tj-chatt-turn-service` Worker.
3. Tap **Edit code**, select all existing code and replace it with the updated contents of `backend/turn-token-service/index.js`, then tap **Deploy**.
4. Go back to your Worker page → **Settings** → **Variables and Secrets** and keep your TURN secrets plus add your 3 **Cloudinary Free** secrets (choose **Secret** so values stay encrypted):
   - `CLOUDFLARE_TURN_KEY_ID` (Secret — existing)
   - `CLOUDFLARE_TURN_API_TOKEN` (Secret — existing)
   - `CLOUDINARY_CLOUD_NAME` (Secret — your Cloudinary Cloud Name)
   - `CLOUDINARY_API_KEY` (Secret — your Cloudinary API Key)
   - `CLOUDINARY_API_SECRET` (Secret — your Cloudinary API Secret)
   - `XKIRO_API_KEY` (Secret — TJ AI chat/image, see below)
   - `FIREBASE_SERVICE_ACCOUNT_JSON` (Secret — FCM push, see below; only Abdul adds this, one step)
   - `CLOUDFLARE_SFU_APP_ID` (Text — LIVE streaming SFU app id, see below)
   - `CLOUDFLARE_SFU_APP_SECRET` (Secret — LIVE streaming, see below; only Abdul adds this, one step)
   - *(Optional)* `FIREBASE_PROJECT_ID` (Text — `gen-lang-client-0220970957`, already defaulted inside `index.js`)
   - *(Optional)* `FIRESTORE_DATABASE_ID` (Text — named Firestore database, already defaulted inside `index.js`)
5. Tap **Save / Deploy** and open `https://<your-worker-domain>/healthz` in your browser to verify it returns `{"ok":true}` (configuration details are intentionally not disclosed).
6. Keep `TURN_CREDENTIALS_ENDPOINT` set to `https://<your-worker-domain>/turn-credentials` — TJ CHATT automatically uses the same Worker base URL for `/cloudinary/sign-upload` and `/cloudinary/delete`.

## Local Unit Tests

```bash
node --test backend/turn-token-service/test/server.test.js
```

## Cloudinary image signing (`purpose: "image"`)

`POST /cloudinary/sign-upload` with `{ "purpose": "image", "imageId": "<id>", "fileSizeBytes": <bytes>, "format": "jpg" }`
(`format` optional; one of `jpg, jpeg, png, webp, gif, avif`). The Android photo
client's shape `{ "imageId": "<id>", "resourceType": "image", "fileSizeBytes": <bytes> }`
(no `purpose`, no `videoId`) is also accepted and inferred as an image:

- Public ID is derived server-side as `tj_chatt/images/<callerUid>/<imageId>` — the client
  cannot choose a folder or public ID. `imageId` must match `[a-zA-Z0-9_-]{4,64}`.
- `fileSizeBytes` is **required** and must be ≤ 10 MB (declared-size pre-check only;
  uploads go direct to Cloudinary, so actual bytes are enforced by Cloudinary + app checks).
- The signature includes Cloudinary's `allowed_formats` restriction
  (`jpg,jpeg,png,webp,gif,avif`), which Cloudinary enforces server-side. **The app must
  echo `allowed_formats` (response field `allowedFormats`) in the multipart upload**,
  together with `public_id`, `overwrite=true`, `timestamp`, `api_key`, `signature`,
  or Cloudinary rejects the signature.
- Daily sign caps: 60/user/day (`IMAGE_SIGN_DAILY_LIMIT_PER_USER`),
  1000/day global (`IMAGE_SIGN_DAILY_LIMIT_GLOBAL`) → `429 IMAGE_SIGN_DAILY_LIMIT`.
  Counters are durable Firestore documents (see "Durable daily caps" below);
  same-day retries of one `imageId` count once.
- Delete own image: `POST /cloudinary/delete` with `{ "purpose": "image", "imageId": "<id>" }`.

## Cloudinary video/thumbnail signing (default purpose)

`POST /cloudinary/sign-upload` with `{ "videoId": "<id>", "resourceType": "video"|"image",
"fileSizeBytes": <bytes>, "format": "mp4" }` (`format` optional). `resourceType:"image"`
is the video thumbnail (`tj_chatt/videos/<uid>/<videoId>/thumbnail`).

- `fileSizeBytes` is **required**: ≤ 100 MB video, ≤ 2 MB thumbnail (declared-size
  pre-check only, same boundary as images).
- Signed `allowed_formats`: video `mp4,mov,m4v,webm,mkv,3gp,avi,mpeg,mpg`,
  thumbnail `jpg,jpeg,png,webp,gif,avif` — Cloudinary enforces server-side; the app
  must echo `allowedFormats` in the multipart upload (current Android client does).
- Daily sign caps (durable): video 10/user/day (`VIDEO_SIGN_DAILY_LIMIT_PER_USER`),
  40/day global (`VIDEO_SIGN_DAILY_LIMIT_GLOBAL`) → `429 VIDEO_SIGN_DAILY_LIMIT`;
  thumbnail 20/user/day, 120/day global (`THUMBNAIL_SIGN_DAILY_LIMIT_*`).
  Same-day retries of one `videoId` count once (overwrite, no extra storage).

## Durable daily caps

AI chat/image, image/video/thumbnail/voice sign, TURN credential, and
push daily caps are counter
documents in Firestore (`worker_daily_counters/<day>__<hash>`, plus
`worker_sign_grants` for retry dedupe), incremented inside a Firestore
transaction with the `FIREBASE_SERVICE_ACCOUNT_JSON` service account — a new
Worker isolate/colo cannot reset them. Firestore rules deny all client access
to these collections (catch-all deny), so users cannot reset their own
counters. Docs carry `expireAt` (+3 days; push dedupe +30 days, LIVE sessions
+24 hours) and the Worker deletes expired ones itself — a Firestore TTL
policy would need billing/a card, so instead ~1 in 25 durable caps claims
schedules a best-effort background sweep (`waitUntil`, never blocking a
route) that batch-deletes up to 50 docs with `expireAt < now` from one
rotating collection (`worker_daily_counters`, `worker_sign_grants`,
`worker_push_dedupe`, `worker_live_sessions`), oldest first. Without the
service-account secret the sweep is silently skipped. If the service-account secret is missing/unreachable the Worker
falls back to per-isolate in-memory counters (softer, never uncapped); the
empty xKiro wallet remains the hard backstop against AI charges.

## TJ AI chat via xKiro (`POST /ai/chat`)

Added 2026-12-22. The Android app sends the user's Firebase ID token plus the
last messages; the Worker verifies login, applies char-weighted daily caps
(estimated kilo-token units: a short request costs 1 unit, a max-size one 5;
per-user default 20 units/day via `AI_DAILY_LIMIT_PER_USER`, global default
350 units/day via `AI_DAILY_LIMIT_GLOBAL`, env values hard-capped in code at
100/400 so config cannot reopen the free-quota drain), fixes the system
prompt and model server-side, and calls xKiro's OpenAI-compatible API. The
app falls back to Firebase Gemini if this route is unconfigured or
unavailable.

To enable (Abdul, phone browser, ~2 minutes):
1. Cloudflare dashboard → Workers & Pages → `tj-chatt-turn-service` → **Edit code**,
   replace with the updated `index.js`, **Deploy**.
2. Worker → **Settings → Variables and Secrets** → Add → type **Secret**,
   name `XKIRO_API_KEY`, value = the xKiro API key (paste only there — never
   in chat, GitHub, or the app). Save/Deploy.
3. Optional text variables: `XKIRO_MODEL` (default `qwen/qwen3.7-flash:free`;
   S11 allowlist — only the two free models in code are accepted, any paid
   value is ignored so the wallet can never be charged by config mistake;
   same lock on `XKIRO_IMAGE_MODEL`),
   `AI_DAILY_LIMIT_PER_USER`, `AI_DAILY_LIMIT_GLOBAL`.

Account trust (S10): AI, Cloudinary sign (image/video/thumbnail/voice) and
TURN routes require a trusted account — verified email on the Firebase
token (Google sign-in, the app's only method, passes immediately) or a
public profile at least `ACCOUNT_MIN_AGE_HOURS` old (default 24). Fresh
unverified/anonymous accounts get `403 ACCOUNT_NOT_TRUSTED` and cannot
drain quota. TURN credentials also have durable daily caps
(`TURN_DAILY_LIMIT_PER_USER` default 60, `TURN_DAILY_LIMIT_GLOBAL` default
2000) on top of the per-minute limit. Voice notes sign with
`purpose:"voice"` (`tj_chatt/voice/<uid>/<voiceId>`, audio format lock,
2 MB declared cap, `VOICE_SIGN_DAILY_LIMIT_*` default 100/user, 2000 global).
4. Also set a spending/quota cap on the xKiro key itself in xKiro's dashboard —
   that is the hard backstop if the Worker limits are ever bypassed.

Note: daily counters are durable in Firestore (see above); the xKiro key cap
remains the hard backstop.

## TJ AI image via xKiro (`POST /ai/image`)

Added 2026-12-24. Body: `{ "prompt": "..." }` (≤ 1000 chars). The Worker fixes the
model server-side to SenseNova U1.5 Lite (`sensenova/sensenova-u1.5-lite`, the only
xKiro image model with a free allowance: 20 free images/rolling 24h per account),
submits the generation job to xKiro, polls it, and returns `{ imageUrl, model,
remainingToday }`. Caps keep TJ CHATT inside the free allowance so the wallet is
never charged: **5/user/day, 18/global/day** (durable Firestore counters), 10/minute
per user. The hard backstop is an empty xKiro wallet — xKiro then refuses (402),
which the Worker maps to a friendly `429 AI_IMAGE_DAILY_LIMIT`. Never switch this
route to a paid image model. Uses the same `XKIRO_API_KEY` secret as `/ai/chat`;
unconfigured → `503 AI_NOT_CONFIGURED`.

## FCM push (`POST /push/send`)

The app calls this after writing the real event to Firestore. Body examples:

```json
{ "type": "message", "recipientUid": "<uid>", "conversationId": "dm_<a>_<b>", "preview": "Salam…", "eventId": "<messageId>" }
{ "type": "call", "recipientUid": "<uid>", "callId": "<callId>", "eventId": "<callId>" }
{ "type": "friend_request", "recipientUid": "<uid>", "eventId": "<friendshipId>" }
{ "type": "reaction", "recipientUid": "<uid>", "targetId": "<postId>", "targetKind": "post" }
```

- `type` (or `eventType`): `message | call | friend_request | friend_accepted | live | reaction | comment | follow`.
  The minimal Android payload `{ recipientUid, eventType, preview? }` works: the Worker
  derives the relationship server-side (deterministic `dm_<a>_<b>` conversation, ringing-call
  query, live-stream query, friendship/follow check). Sending exact ids is preferred —
  `conversationId` (needed for group chats), `callId`, live `targetId` (stream id),
  reaction/comment `targetId` + `targetKind` (`post|video|reel`, enables exact
  content-author verification so strangers reacting to public posts also notify).
  Call pushes must be sent **after** the `calls/<id>` document exists with
  `status: "ringing"`, or verification fails with 403.
- `live` with `recipientUid` = the host's own uid fans out to the host's followers
  (max 12 per invocation, subrequest budget; once per stream per follower). `live` with a
  follower's uid notifies just that follower.
- **Anti-spam by design:** title/body are fixed server-side templates; sender name comes
  from Firestore `public_profiles/<senderUid>` (fallback: verified token claim). ALL client
  text is ignored — `title`/`body`/`senderName`/`preview`/FCM token fields included. The
  message preview is derived from the verified real message document itself
  (never the conversation's `lastMessageText`, which a participant could rewrite).
  Recipient device tokens are read from Firestore `users/<recipientUid>/fcm_tokens`
  (field `token`, up to 5 newest devices) — never from the request. The **real event**
  is verified in Firestore before sending: a message the sender actually sent in a
  shared conversation within 15 minutes, a ringing call created within the last
  2 minutes, a pending/accepted friendship, a follow doc, a live stream started
  within the last hour, a recent `liked_*` reaction on the recipient's content,
  or a recent comment (in-app notification cross-checked against the comment doc).
  One event produces at most one push per recipient — a durable dedupe claim in
  `worker_push_dedupe` (released if nothing was deliverable). The
  recipient's block list and `notificationsEnabled` setting are honoured, and
  self-push is rejected. Client `eventId` is accepted but not needed; dedupe keys are
  derived server-side from the verified event.
- Caps: 20/minute per sender (per-isolate); daily caps are durable Firestore
  counters — 500/sender
  (`PUSH_DAILY_LIMIT_PER_SENDER`), 300/recipient (`PUSH_DAILY_LIMIT_PER_RECIPIENT`),
  120 per sender→recipient pair, 10000 global → `429 PUSH_DAILY_LIMIT`. Caps are
  claimed atomically in one Firestore transaction BEFORE sending (concurrent
  pushes cannot race past a cap) and released if nothing was delivered; a live
  fan-out claims sender/global caps once per actual recipient.
  Relationship/blocked failure → `403 PUSH_NOT_ALLOWED`. No tokens or notifications
  off → `200 { sent: 0, skipped: ... }`. Stale (UNREGISTERED) tokens are deleted.
- Data payload keys match `TjMessagingService`: `type, title, body, recipientId,
  senderId, senderName, targetId, conversationId, callId, callType` (call type is
  read from the call document, not the client). Calls/messages are HIGH priority;
  call TTL 60s.

### Push secret (already configured)

Abdul added the `FIREBASE_SERVICE_ACCOUNT_JSON` Worker secret on 2026-12-25,
so `/push/send` is live; `501 PUSH_NOT_CONFIGURED` now only means the secret
was removed or corrupted (the app then falls back silently and in-app
realtime notifications keep working). To rotate/replace it: Firebase console
→ Project settings → **Service accounts** → **Generate new private key**, then
Cloudflare dashboard → Workers & Pages → `tj-chatt-turn-service` → Settings →
**Variables and Secrets** → edit the `FIREBASE_SERVICE_ACCOUNT_JSON` secret
with the **entire contents** of that JSON file, pasted only there, Save/Deploy,
and delete the old key in Firebase console.

Never paste that file's contents in chat, GitHub, or the app — it is a master
key for the project.

## LIVE streaming via Cloudflare Realtime SFU (`POST /live/*`)

The Worker brokers SFU sessions so the SFU app secret
(`CLOUDFLARE_SFU_APP_SECRET`) never reaches the Android APK. All routes
require Firebase auth + a trusted account (S10) and answer JSON errors as
`{ error, code }`:

| Route | Body | Success response |
|---|---|---|
| `POST /live/session` | `{ streamId, role: "host"\|"viewer" }` | `{ sessionId, iceServers: [{ urls: "stun:stun.cloudflare.com:3478" }] }` |
| `POST /live/publish` | `{ streamId, sessionId, sdp, tracks: [{ mid, trackName }] }` | `{ sessionDescription: { type: "answer", sdp }, requiresImmediateRenegotiation }` |
| `POST /live/subscribe` | `{ streamId, sessionId }` | `{ sessionDescription: { type: "offer", sdp }, tracks: [{ mid, trackName }] }` |
| `POST /live/renegotiate` | `{ streamId, sessionId, sdp }` | `{ ok: true }` |
| `POST /live/close` | `{ streamId, sessionId, mids: [...] }` | `{ ok: true }` |
| `POST /live/kick` | `{ streamId, targetUid }` | `{ ok: true, closedSessions }` |

Security / money locks:

- The stream document (`live_streams/<streamId>`) is read with the service
  account on every route: host role requires `uid == hostId` and
  `status == "live"`. Viewer access is verified from Firestore and
  rechecked on session/subscribe/renegotiate: viewers must not be the
  host, must not be in `kickedUserIds`, must not be on the host's block
  list (`users/<hostId>/private/account.blockedUserIds`), and the stream
  `visibility` must allow them (`private` = host only, `friends` = accepted
  sorted-pair friendship doc, `public`/legacy-missing = any signed-in
  viewer; unknown values fail closed). Knowing a streamId alone never
  grants video. A viewer who loses access mid-stream has their SFU tracks
  closed and session doc deleted at the next subscribe/renegotiate, and
  `POST /live/kick` (host only, target must already be in
  `kickedUserIds`) closes a kicked viewer's SFU session immediately.
- The 100-viewer cap is rechecked at subscribe (`viewerCount`, with the
  already-counted last seat allowed) and backed by a Worker-side durable
  per-stream subscribed-slot counter, because `viewerCount` is only
  incremented by honest clients; the 101st subscribed session gets
  `409 LIVE_FULL` even if it never incremented `viewerCount`. Slots are
  released on close/kick/access-loss.
- `POST /live/close` closes the SFU tracks and deletes the session
  ownership doc, so a closed session id cannot rejoin inside its 24h doc
  TTL without a fresh session and a fresh budget count.
- On publish the Worker writes `sfuSessionId` + `sfuUpdatedAt` onto the
  stream doc (service account only — Firestore rules key allowlists exclude
  these fields, so clients cannot forge them). Subscribe reads the host
  session id from that doc, never from the client; no host session yet (or
  its tracks are gone) → `409 LIVE_NOT_PUBLISHING`.
- Every SFU session is bound to `uid + streamId + role` in a Worker-only
  `worker_live_sessions/<sessionId>` doc (Firestore rules catch-all deny
  blocks all client access) and re-verified on publish/subscribe/
  renegotiate/close (`403 LIVE_SESSION_FORBIDDEN`), so nobody can touch
  another user's session. Publish is host-session-only, `trackName` is
  locked to `video`/`audio`, max 2 tracks.
- **Budget lock:** SFU egress is free for the first 1000 GB/month and
  billed after that. A 720p viewer costs ~0.54 GB/viewer-hour, so
  successful host publishes and viewer subscribes are counted in a durable
  monthly Firestore counter (`live-viewer-joins`, month key `YYYY-MM`)
  capped at **800 joins/month** (~432 GB at 1 hour/join) →
  `429 LIVE_BUDGET_EXHAUSTED`. Host publishes count 1 too (conservative).
  `LIVE_MONTHLY_VIEWER_JOIN_CAP` (Text) can only lower the cap — 800 is a
  hard maximum in code. Session creation alone never counts (the Android
  viewer retries `LIVE_NOT_PUBLISHING` with a fresh session), and the
  budget claim made just before the publish/subscribe SFU call is released
  if that call fails, so retries and SFU outages cannot burn the budget; a
  repeat publish/subscribe on an already-counted session is not counted
  again. Per-user daily caps stay on `/live/session`: 10 host
  sessions/day, 50 viewer sessions/day (`429 LIVE_DAILY_LIMIT`), released
  if session creation fails.
- SFU upstream errors are mapped without leaking detail or the secret:
  bad/missing SFU config → `503 LIVE_NOT_CONFIGURED` (app falls back to
  chat-room live), gone session → `409 LIVE_SESSION_EXPIRED`, other
  upstream failures → `502 LIVE_UPSTREAM`; per-track `errorCode`s are
  checked on publish/subscribe (`502 LIVE_TRACK_ERROR` when every track
  failed; partial success returns the accepted tracks plus `trackErrors`).

To enable (Abdul, phone browser, one step): Cloudflare dashboard →
**Realtime** → create an SFU app, then Worker → **Settings → Variables
and Secrets** → add `CLOUDFLARE_SFU_APP_ID` (Text, the app id) and
`CLOUDFLARE_SFU_APP_SECRET` (Secret, the app secret — paste only there,
never in chat/GitHub/app). The existing `FIREBASE_SERVICE_ACCOUNT_JSON`
secret is also required. Until then `/live/*` returns
`503 LIVE_NOT_CONFIGURED` and the app uses the chat-room live.

## Auto deploy (Workers Builds)

Connected 2026-12-24: Cloudflare Workers Builds watches `main` for changes under
`backend/turn-token-service/` and deploys with `npx wrangler deploy --keep-vars`
(existing dashboard variables/secrets are preserved). Pushing Worker changes to
GitHub main is enough — no manual dashboard paste needed.

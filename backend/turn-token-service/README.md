# TJ CHATT Authenticated TURN, Cloudinary Signing, AI & Push Service (Cloudflare Workers)

This free-tier **Cloudflare Worker** serves authenticated endpoints for TJ CHATT (no Google Cloud Run, no Firebase Blaze plan, no billing card required, zero npm dependencies). Every route below requires a Firebase ID token (`Authorization: Bearer <token>`), verified via Google's public RS256 JWKs (`crypto.subtle`):
1. **WebRTC TURN (`GET /turn-credentials`)**: Issues short-lived Cloudflare TURN ICE servers.
2. **Cloudinary Signing (`POST /cloudinary/sign-upload` and `POST /cloudinary/delete`)**: Scopes assets strictly to the caller's UID — videos/thumbnails under `tj_chatt/videos/<uid>/<videoId>/...`, standalone images under `tj_chatt/images/<uid>/<imageId>` — generates a short-lived SHA-1 upload signature, and deletes owner assets without ever exposing `CLOUDINARY_API_SECRET` in the Android APK.
3. **TJ AI (`POST /ai/chat`, `POST /ai/image`)**: xKiro free-tier chat and image generation with server-fixed models/prompts and daily caps (see below).
4. **FCM Push (`POST /push/send`)**: Fixed server-side notification templates; recipient tokens and sender/recipient relationship are verified in Firestore with a service account (see below). Returns `501 PUSH_NOT_CONFIGURED` until Abdul adds the one secret — the app falls back silently.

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
- Soft per-isolate daily sign caps: 60/user/day (`IMAGE_SIGN_DAILY_LIMIT_PER_USER`),
  1000/day global (`IMAGE_SIGN_DAILY_LIMIT_GLOBAL`) → `429 IMAGE_SIGN_DAILY_LIMIT`.
- Delete own image: `POST /cloudinary/delete` with `{ "purpose": "image", "imageId": "<id>" }`.
- No `purpose` (or `"video"`) keeps the exact legacy video/thumbnail behaviour.

## TJ AI chat via xKiro (`POST /ai/chat`)

Added 2026-12-22. The Android app sends the user's Firebase ID token plus the
last messages; the Worker verifies login, applies a per-user daily limit
(default 20/day, `AI_DAILY_LIMIT_PER_USER` text variable) and a global daily
cap (default 500, `AI_DAILY_LIMIT_GLOBAL`), fixes the system prompt and model
server-side, and calls xKiro's OpenAI-compatible API. The app falls back to
Firebase Gemini if this route is unconfigured or unavailable.

To enable (Abdul, phone browser, ~2 minutes):
1. Cloudflare dashboard → Workers & Pages → `tj-chatt-turn-service` → **Edit code**,
   replace with the updated `index.js`, **Deploy**.
2. Worker → **Settings → Variables and Secrets** → Add → type **Secret**,
   name `XKIRO_API_KEY`, value = the xKiro API key (paste only there — never
   in chat, GitHub, or the app). Save/Deploy.
3. Optional text variables: `XKIRO_MODEL` (default `qwen/qwen3.7-flash:free`,
   a free-tier model; fallback `qwen/qwen3.5-flash:free`),
   `AI_DAILY_LIMIT_PER_USER`, `AI_DAILY_LIMIT_GLOBAL`.
4. Also set a spending/quota cap on the xKiro key itself in xKiro's dashboard —
   that is the hard backstop if the Worker limits are ever bypassed.

Note: daily counters are per-Worker-isolate best-effort (same as the existing
minute rate limits); the xKiro key cap is the exact enforcement.

## TJ AI image via xKiro (`POST /ai/image`)

Added 2026-12-24. Body: `{ "prompt": "..." }` (≤ 1000 chars). The Worker fixes the
model server-side to SenseNova U1.5 Lite (`sensenova/sensenova-u1.5-lite`, the only
xKiro image model with a free allowance: 20 free images/rolling 24h per account),
submits the generation job to xKiro, polls it, and returns `{ imageUrl, model,
remainingToday }`. Caps keep TJ CHATT inside the free allowance so the wallet is
never charged: **5/user/day, 18/global/day** (soft per-isolate counters), 10/minute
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
  (max 12 per invocation, subrequest budget; once per stream per day). `live` with a
  follower's uid notifies just that follower.
- **Anti-spam by design:** title/body are fixed server-side templates; sender name comes
  from Firestore `public_profiles/<senderUid>` (fallback: verified token claim). Client
  `title`/`body`/`senderName`/FCM token fields are ignored. The only client text is
  `preview` for `message`, capped at 120 chars. Recipient device tokens are read from
  Firestore `users/<recipientUid>/fcm_tokens` (field `token`, up to 5 newest devices) —
  never from the request. The relationship is verified in Firestore before sending
  (conversation participants, ringing call caller→callee, pending/accepted friendship,
  follow doc, live host + recipient-follows-host, content author = recipient), the
  recipient's block list and `notificationsEnabled` setting are honoured, and
  self-push is rejected. Send a unique `eventId` per event for dedupe.
- Caps (soft, per-Worker-isolate): 20/minute per sender; daily 500/sender
  (`PUSH_DAILY_LIMIT_PER_SENDER`), 300/recipient (`PUSH_DAILY_LIMIT_PER_RECIPIENT`),
  120 per sender→recipient pair, 10000 global → `429 PUSH_DAILY_LIMIT`.
  Relationship/blocked failure → `403 PUSH_NOT_ALLOWED`. No tokens or notifications
  off → `200 { sent: 0, skipped: ... }`. Stale (UNREGISTERED) tokens are deleted.
- Data payload keys match `TjMessagingService`: `type, title, body, recipientId,
  senderId, senderName, targetId, conversationId, callId, callType` (call type is
  read from the call document, not the client). Calls/messages are HIGH priority;
  call TTL 60s.

### The ONE step Abdul must do to enable push

1. Firebase console → Project settings → **Service accounts** → **Generate new private key**
   (downloads a JSON key file — keep it private, it is a master key for the project).
2. Cloudflare dashboard → Workers & Pages → `tj-chatt-turn-service` → Settings →
   **Variables and Secrets** → Add → type **Secret**, name `FIREBASE_SERVICE_ACCOUNT_JSON`,
   value = the **entire contents** of that downloaded JSON file, pasted only there.
   Save/Deploy.

Never paste that file's contents in chat, GitHub, or the app. Until this secret
exists, `/push/send` returns `501 PUSH_NOT_CONFIGURED` and the app falls back
silently (in-app realtime notifications keep working). If the key ever leaks,
delete it in Firebase console → Service accounts and generate a new one.

## Auto deploy (Workers Builds)

Connected 2026-12-24: Cloudflare Workers Builds watches `main` for changes under
`backend/turn-token-service/` and deploys with `npx wrangler deploy --keep-vars`
(existing dashboard variables/secrets are preserved). Pushing Worker changes to
GitHub main is enough — no manual dashboard paste needed.

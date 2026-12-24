# TJ CHATT Authenticated TURN & Cloudinary Signing Service (Cloudflare Workers)

This free-tier **Cloudflare Worker** serves two authenticated endpoints for TJ CHATT (no Google Cloud Run, no Firebase Blaze plan, no billing card required, zero npm dependencies):
1. **WebRTC TURN (`GET /turn-credentials`)**: Verifies the Firebase ID token via Google's public RS256 JWKs (`crypto.subtle`) and issues short-lived Cloudflare TURN ICE servers.
2. **Cloudinary Video Feed Signing (`POST /cloudinary/sign-upload` and `POST /cloudinary/delete`)**: Verifies the Firebase ID token, scopes assets strictly to the caller's UID (`tj_chatt/videos/<uid>/<videoId>/...`), generates a short-lived SHA-1 upload signature, and deletes owner assets without ever exposing `CLOUDINARY_API_SECRET` in the Android APK.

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
   - *(Optional)* `FIREBASE_PROJECT_ID` (Text — `gen-lang-client-0220970957`, already defaulted inside `index.js`)
5. Tap **Save / Deploy** and open `https://<your-worker-domain>/healthz` in your browser to verify it returns `{"ok":true}` (configuration details are intentionally not disclosed).
6. Keep `TURN_CREDENTIALS_ENDPOINT` set to `https://<your-worker-domain>/turn-credentials` — TJ CHATT automatically uses the same Worker base URL for `/cloudinary/sign-upload` and `/cloudinary/delete`.

## Local Unit Tests

```bash
node --test backend/turn-token-service/test/server.test.js
```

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

## Auto deploy (Workers Builds)

Connected 2026-12-24: Cloudflare Workers Builds watches `main` for changes under
`backend/turn-token-service/` and deploys with `npx wrangler deploy --keep-vars`
(existing dashboard variables/secrets are preserved). Pushing Worker changes to
GitHub main is enough — no manual dashboard paste needed.

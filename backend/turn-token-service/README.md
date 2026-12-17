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

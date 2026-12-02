# TJ CHATT Authenticated TURN Credential Service

WebRTC calls require a **TURN relay server** (in addition to STUN) for mobile data carriers, symmetric NATs, and strict firewalls. Because static TURN usernames/passwords must **never** be hardcoded in an Android APK, this backend broker verifies the caller's Firebase Auth ID token and returns short-lived TURN credentials.

## Deployment (Cloud Run / Cloud Functions / Any HTTPS Node Host)

1. Configure backend secrets in your Cloud Run service or server environment (see `.env.example`):
   - **Self-hosted `coturn`** (`use-auth-secret` + `realm` + `tls` on port `443` and UDP/TCP `3478`):
     - `TURN_SHARED_SECRET=<your_coturn_secret>`
     - `TURN_URLS=turn:turn.yourdomain.com:3478?transport=udp,turn:turn.yourdomain.com:3478?transport=tcp,turns:turn.yourdomain.com:443?transport=tcp`
   - **OR Managed TURN provider** (Cloudflare Calls TURN / Metered.ca / Twilio NTS):
     - `TURN_PROVIDER_API_URL=...`
     - `TURN_PROVIDER_API_KEY=...`
2. Deploy this directory (`npm install && npm start` on Cloud Run in project `gen-lang-client-0220970957`).
3. Pass the deployed HTTPS URL (e.g. `https://<service>/turn-credentials`) via `TURN_CREDENTIALS_ENDPOINT` in AI Studio Secrets / `.env`, then rebuild the APK.
4. Enable **Settings → TURN Relay-Only Test Mode** on two physical Android phones to verify calls succeed using `RELAY` ICE candidates only.

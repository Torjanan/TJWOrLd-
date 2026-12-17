# TJ CHATT

TJ CHATT is an Android social messaging app by TOR JANAN: chat and groups,
feed, stories, reels and video, profile/settings, notifications, an AI
assistant, and WebRTC voice/video calling with screen sharing.

Built with Kotlin and Jetpack Compose, using Firebase Auth, Firestore,
Cloud Messaging, App Check, and Firebase AI.

## Repository layout

- `app/` — the Android app (Kotlin/Compose)
- `backend/fcm-functions/` — Firebase Cloud Functions (v2) that send FCM push
  notifications
- `backend/turn-token-service/` — Cloudflare Worker that issues time-limited
  TURN credentials and signs Cloudinary uploads
- `firestore.rules` / `firestore.test.js` — Firestore security rules and tests

## Local setup

A fresh clone needs a few local files that are intentionally **not** committed
(they are covered by `.gitignore`):

1. **`app/google-services.json`** — download it from your Firebase project
   (Project settings → Your apps → Android) and place it in `app/`.
2. **`.env`** in the repository root — copy `.env.example` and set
   `TURN_CREDENTIALS_ENDPOINT` to the deployed Worker URL (public URL only;
   never put TURN/Cloudinary secrets in the app). See
   `backend/turn-token-service/README.md`.
3. **Signing keystores** — debug builds expect `debug.keystore` in the root;
   release builds use `my-upload-key.jks` (or `KEYSTORE_PATH`) with
   `STORE_PASSWORD` / `KEY_PASSWORD` environment variables. Never commit
   keystores.

Then open the project in Android Studio, or build from the command line:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Backends

- Deploy the FCM functions and Firestore rules with the Firebase CLI
  (`firebase.json` points at `backend/fcm-functions/` and `firestore.rules`).
- Deploy the TURN token service as a Cloudflare Worker; store
  `CLOUDFLARE_TURN_KEY_ID` and `CLOUDFLARE_TURN_API_TOKEN` as encrypted Worker
  secrets. See `backend/turn-token-service/README.md`.

## Tests

```sh
./gradlew testDebugUnitTest
node --test backend/fcm-functions/test/triggers.test.js
node --test backend/turn-token-service/test/server.test.js
```

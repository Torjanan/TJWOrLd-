# TJ CHATT Server-Side FCM Push Triggers (Firebase Cloud Functions v2)

These Cloud Functions watch the named Firestore database (`ai-studio-android-tjchatt-755102b5-4278-44a6-bcda-da253cb15433`) and send real Firebase Cloud Messaging (FCM) push notifications even when the recipient's phone is locked, in the background, or swiped away from Recents:

- **`onCallCreated`**: Incoming **Voice** and **Video** calls (data-only, high priority, 45s TTL)
- **`onMessageCreated`**: New chat messages, photos, and voice notes (data-only, skips `call_log`)
- **`onFriendRequestCreated`**: New pending friend requests (data-only)
- **`onFriendRequestAccepted`**: Accepted friend request notifications (data-only)

All pushes are **data-only** (no FCM notification payload): the Android
app renders them itself on the Messages/Social/Calls channels with
grouping, MessagingStyle, Reply/Mark-as-read and open-chat suppression.
Each carries the same canonical `dedupKey` as the Cloudflare Worker push
sender (`n_message_<id>`, `n_call_<id>`, …), so even if both senders run,
the phone alerts once per real event. The Worker is the live sender;
these functions need Blaze billing and are not required.

## Beginner Deployment Steps

1. Make sure **Firebase Blaze (Pay-as-you-go)** billing is enabled on project `gen-lang-client-0220970957` in Firebase Console.
2. Open **Google Cloud Shell** (or your computer terminal with `firebase-tools` installed):
   ```bash
   gcloud config set project gen-lang-client-0220970957
   gcloud services enable cloudfunctions.googleapis.com eventarc.googleapis.com firebase.googleapis.com fcm.googleapis.com
   ```
3. Install dependencies and deploy from the project root:
   ```bash
   cd backend/fcm-functions
   npm install
   cd ../..
   firebase deploy --only functions --project gen-lang-client-0220970957
   ```
4. Ensure `firebase.json` includes the `"functions"` source or deploy directly from Firebase CLI.

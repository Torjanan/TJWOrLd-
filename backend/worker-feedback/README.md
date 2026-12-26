# Worker `/feedback` route

The live TJ CHATT Worker lives in its own repo (auto-deploys on push),
so `feedback-route.js` here is the ready-to-merge route module plus
its tests. The Android app already calls `POST /feedback`
best-effort after storing feedback in Firestore; until this route is
merged into the Worker, feedback still lands in Firestore and Abdul
reads it in the in-app admin list (TJ AI → Feedback Assistant, only
visible to `bazygrbazigar@gmail.com`).

To enable push notification to Abdul:

1. Copy `feedback-route.js` into the Worker repo.
2. Wire it as shown in the file header (reuse the Worker's existing
   Firebase token verification and FCM sender; add `/feedback` to the
   protected-route list for the per-IP rate limit).
3. Set Worker env `FEEDBACK_ADMIN_UID` to Abdul's Firebase uid.
   Without it the route returns `{ ok: true, notified: false }`.

No email is sent server-side (free sending needs a provider secret);
the app has a mailto fallback button to `bazygrbazigar@gmail.com`.

Tests: `node --test backend/worker-feedback/feedback-route.test.js`

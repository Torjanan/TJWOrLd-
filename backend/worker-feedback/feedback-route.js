// TJ CHATT Worker route: POST /feedback
//
// The Android app stores feedback in Firestore first (collection
// `feedback`, capped at 5/day/user by firestore.rules) and then pings
// this route best-effort. This route only adds a push notification to
// Abdul; it is never the source of truth, so feedback still works
// before this route is deployed (the app ignores failures here) and
// Abdul can always read it in the in-app admin list (TJ AI ->
// Feedback Assistant, visible only to bazygrbazigar@gmail.com).
//
// No email is sent from here: sending mail for free needs a provider
// secret, so the app offers a mailto fallback button instead.
//
// Wiring into the live Worker (separate repo, auto-deploys on push):
//   import { handleFeedback } from "./feedback-route.js";
//   if (path === "/feedback" && method === "POST") {
//     return handleFeedback(request, env, {
//       // Reuse the Worker's existing Firebase ID-token verification.
//       verifyIdToken: async (req) => (await authenticateRequest(req, env)).uid,
//       // Reuse the Worker's existing FCM sender (same one /push/send
//       // uses). Optional: omit and the route reports notified:false.
//       notifyAdmin: async (adminUid, payload) =>
//         sendPushToUser(env, adminUid, {
//           title: "TJ CHATT Feedback",
//           body: `Naya ${payload.category} feedback aaya hai`,
//           data: { type: "feedback", feedbackId: payload.feedbackId },
//         }),
//     });
//   }
// Also add "/feedback" to the Worker's protected-route list so the
// per-IP rate limit applies.
//
// Optional Worker env/secret: FEEDBACK_ADMIN_UID = Abdul's Firebase
// uid. Without it the route still succeeds with notified:false and
// the in-app admin list remains the inbox. The uid is not a secret
// worth hiding, but it is Abdul's to set — never hardcode a guessed
// value here.

const FEEDBACK_CATEGORIES = new Set(["bug", "idea", "ai", "general"]);
const MAX_FEEDBACK_PER_DAY = 5;
const MAX_BODY_BYTES = 4096;

// Per-isolate best-effort counter (same caveat as /ai/chat). The hard
// 5/day cap lives in firestore.rules; this only stops ping spam.
const dailyPings = new Map();

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json; charset=utf-8" },
  });
}

export function feedbackDayKey(nowMs) {
  const d = new Date(nowMs);
  const pad = (v) => (v < 10 ? `0${v}` : String(v));
  return `${d.getUTCFullYear()}-${pad(d.getUTCMonth() + 1)}-${pad(d.getUTCDate())}`;
}

export function validateFeedbackPayload(payload) {
  if (!payload || typeof payload !== "object") return "Invalid feedback payload.";
  const { feedbackId, category } = payload;
  if (
    typeof feedbackId !== "string" ||
    feedbackId.length < 1 ||
    feedbackId.length > 128 ||
    !/^[a-zA-Z0-9_-]+$/.test(feedbackId)
  ) {
    return "Invalid feedbackId.";
  }
  if (typeof category !== "string" || !FEEDBACK_CATEGORIES.has(category)) {
    return "Invalid category.";
  }
  return null;
}

/**
 * @param {Request} request
 * @param {object} env Worker env (FEEDBACK_ADMIN_UID optional)
 * @param {object} deps
 * @param {(req: Request) => Promise<string>} deps.verifyIdToken
 *   Resolves the caller's Firebase uid, throws on a bad token.
 * @param {(adminUid: string, payload: object) => Promise<void>} [deps.notifyAdmin]
 *   Sends the push to Abdul. Optional.
 * @param {() => number} [deps.nowMs] Clock override for tests.
 */
export async function handleFeedback(request, env = {}, deps = {}) {
  const { verifyIdToken, notifyAdmin, nowMs = () => Date.now() } = deps;
  if (typeof verifyIdToken !== "function") {
    return jsonResponse({ error: "Feedback route is not configured." }, 503);
  }

  let uid;
  try {
    uid = await verifyIdToken(request);
  } catch {
    return jsonResponse({ error: "Unauthorized: invalid or expired Firebase token" }, 401);
  }
  if (!uid || typeof uid !== "string") {
    return jsonResponse({ error: "Unauthorized: invalid or expired Firebase token" }, 401);
  }

  const rawBody = await request.text();
  if (rawBody.length > MAX_BODY_BYTES) {
    return jsonResponse({ error: "Request body too large." }, 413);
  }
  let payload;
  try {
    payload = JSON.parse(rawBody || "{}");
  } catch {
    return jsonResponse({ error: "Invalid JSON body." }, 400);
  }
  const validationError = validateFeedbackPayload(payload);
  if (validationError) return jsonResponse({ error: validationError }, 400);

  const day = feedbackDayKey(nowMs());
  const counterKey = `${uid}:${day}`;
  const used = dailyPings.get(counterKey) || 0;
  if (used >= MAX_FEEDBACK_PER_DAY) {
    return jsonResponse(
      { error: "Aaj ke feedback ho gaye hain. Kal phir bhejna.", code: "FEEDBACK_LIMIT" },
      429
    );
  }
  dailyPings.set(counterKey, used + 1);
  // Keep the map from growing forever across days.
  if (dailyPings.size > 10000) {
    for (const key of dailyPings.keys()) {
      if (!key.endsWith(`:${day}`)) dailyPings.delete(key);
    }
  }

  const adminUid = typeof env.FEEDBACK_ADMIN_UID === "string"
    ? env.FEEDBACK_ADMIN_UID.trim()
    : "";
  let notified = false;
  if (adminUid && adminUid !== uid && typeof notifyAdmin === "function") {
    try {
      await notifyAdmin(adminUid, {
        feedbackId: payload.feedbackId,
        category: payload.category,
        fromUid: uid,
      });
      notified = true;
    } catch {
      // Push is best-effort; the Firestore doc + admin list still hold it.
      notified = false;
    }
  }

  return jsonResponse({ ok: true, notified });
}

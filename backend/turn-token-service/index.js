/**
 * TJ CHATT Authenticated TURN, Cloudinary Signing & AI Chat Service — Cloudflare Worker
 *
 * Free-tier serverless edge worker (no Node.js / Cloud Run / Express / firebase-admin dependencies).
 *
 * Security model:
 * - Verifies Firebase Auth ID tokens using Google's official RS256 public JWKs via Web Crypto (crypto.subtle).
 * - Validates JWT signature, key ID (kid), algorithm (RS256), audience (aud), issuer (iss), expiration (exp), and subject (sub).
 * - Exchanges CLOUDFLARE_TURN_KEY_ID and CLOUDFLARE_TURN_API_TOKEN (stored strictly as Cloudflare Worker Secrets)
 *   for short-lived Cloudflare TURN ICE credentials.
 * - Signs short-lived, UID-scoped Cloudinary upload and delete requests using CLOUDINARY_API_SECRET
 *   (stored strictly as a Cloudflare Worker Secret) without ever exposing secrets in responses or errors.
 *   Video/thumbnail assets live under tj_chatt/videos/<uid>/...; standalone images
 *   (purpose:"image") live under tj_chatt/images/<uid>/...; voice notes
 *   (purpose:"voice", Cloudinary resource_type "video") live under
 *   tj_chatt/voice/<uid>/.... Every sign route requires a
 *   declared fileSizeBytes under its cap, signs an allowed_formats restriction that
 *   Cloudinary enforces server-side, and counts against per-user + global daily sign
 *   caps (retries of the same videoId/imageId on the same day count once, but one
 *   grant may be re-signed at most SIGN_GRANT_MAX_ATTEMPTS_PER_DAY times per day, so a
 *   single counted grant cannot mint unlimited upload signatures). Signature-reuse
 *   locks: every grant attempt signs a DIFFERENT public_id (base + "__a<attempt>"),
 *   so an earlier signature can never overwrite the asset a later attempt created,
 *   and the signed timestamp is backdated inside Cloudinary's fixed 1-hour signature
 *   validity so a signature only stays usable for a short window after issue
 *   (15 min image/thumbnail/voice, 30 min video — long enough for a slow upload to
 *   finish, since Cloudinary validates the timestamp on the completed request).
 *   overwrite stays signed "true" because the shipped Android client hardcodes
 *   overwrite=true in the multipart body: signing "false" would make every real
 *   upload fail signature validation. Full one-time signatures need a client change
 *   (echo the grant's overwrite value), then this Worker can sign "false".
 * - Quota routes (AI chat/image, Cloudinary sign incl. voice, TURN credentials)
 *   require a trusted account (S10): the verified Firebase token must carry
 *   email_verified=true from the google.com provider specifically (the app
 *   is Google-only, so real users pass immediately; a verified password
 *   account does NOT pass on claims alone), or the account's public profile must be
 *   at least ACCOUNT_MIN_AGE_HOURS old (default 24h, read via the service
 *   account). Fresh script-made email/password or anonymous accounts cannot
 *   drain AI/upload/TURN quota. Push and own-asset delete are not gated:
 *   push already verifies the real Firestore event (S8).
 * - AI models are allowlist-locked to free models in code (S11): an env var
 *   naming a paid model is ignored and the free default is used, so a config
 *   mistake can never charge Abdul's xKiro wallet.
 * - Daily caps (AI chat/image, image/video/thumbnail/voice sign, TURN, push) are durable: counter
 *   documents in Firestore (worker_daily_counters), incremented inside a Firestore
 *   transaction via the service account, so a new Worker isolate/colo cannot reset
 *   them. Without a usable service-account secret (or if Firestore is unreachable) the
 *   Worker falls back to per-isolate in-memory counters — softer, never uncapped; the
 *   empty xKiro wallet remains the hard backstop against AI charges.
 * - Expired Worker-only docs (worker_daily_counters, worker_sign_grants,
 *   worker_push_dedupe, worker_live_sessions) clean themselves up without a
 *   Firestore TTL policy (TTL needs billing/card): on ~1 in 25 durable caps
 *   claims the Worker schedules a best-effort background sweep (waitUntil,
 *   never blocking the route) that deletes one rotating collection's docs
 *   whose expireAt has passed, oldest first, in a bounded batch. Without a
 *   usable service account the sweep is silently skipped.
 * - Sends DATA-ONLY high-priority FCM push (POST /push/send) with fixed
 *   server-side templates in the data payload: no FCM notification payload,
 *   so the Android app itself displays every push (grouping,
 *   MessagingStyle, Reply/Mark-as-read, open-chat suppression, one
 *   canonical dedup key) identically in foreground, background and
 *   killed-app states. The recipient's
 *   FCM tokens are read from Firestore (users/<uid>/fcm_tokens) with a Google service
 *   account (FIREBASE_SERVICE_ACCOUNT_JSON Worker Secret only) — client-supplied tokens,
 *   titles, bodies, previews, and sender names are never trusted. The real event behind
 *   every push type is verified against Firestore (recent message/reaction/comment,
 *   ringing call, pending/accepted friendship, follow doc, live stream) and one event
 *   produces at most one push per recipient via a durable dedupe claim
 *   (worker_push_dedupe). Without the secret the route returns 501 and the app falls
 *   back silently.
 * - Brokers LIVE streaming through the Cloudflare Realtime SFU (POST /live/session,
 *   /live/publish, /live/subscribe, /live/renegotiate, /live/close, /live/kick).
 *   The SFU app
 *   secret (CLOUDFLARE_SFU_APP_SECRET) never leaves the Worker; the host session id
 *   viewers subscribe to is read from the Firestore live_streams doc (written by
 *   this Worker on publish), never from the client. Every session is bound to its
 *   uid/stream/role in a Worker-only worker_live_sessions doc, so one user cannot
 *   publish/renegotiate/close another user's SFU session. Viewer access is
 *   re-verified from Firestore on session/subscribe/renegotiate (stream
 *   visibility public/friends/private, accepted-friendship doc for friends,
 *   host block list, kicked list), so knowing a streamId never grants video
 *   the Firestore rules would deny; a viewer who loses access mid-stream has
 *   their SFU tracks closed and ownership doc deleted. /live/kick lets the
 *   host close a kicked viewer's SFU session immediately. /live/close deletes
 *   the ownership doc, so a closed session cannot rejoin inside its doc
 *   lease (capped at createdAt + 4h) without a fresh session (and a fresh
 *   budget count). The 100-viewer
 *   cap is rechecked at subscribe and backed by a Worker-side subscribed-slot
 *   counter, because viewerCount alone is only incremented by honest clients.
 *   A subscribed viewer's seat is a lease: the ownership doc's expireAt is
 *   refreshed at publish/subscribe/renegotiate but never past createdAt + 4h,
 *   and when a session's lease expires the sweep first closes its SFU tracks
 *   (keeping doc+slot if that fails), then deletes the doc AND returns its
 *   slot in one Firestore
 *   transaction (same atomic end used by close/kick/access-loss), so a seat is
 *   released exactly once — never leaked, never double-released.
 *   Money lock: the SFU
 *   free tier is 1000 GB egress/month, so successful host publishes and viewer
 *   subscribes are counted in a durable monthly counter (live-viewer-joins,
 *   hard cap 800/month) and LIVE returns 429 LIVE_BUDGET_EXHAUSTED before the
 *   free allowance can be crossed. Session creation alone never counts: the
 *   Android viewer retries LIVE_NOT_PUBLISHING with a fresh session, and those
 *   retries must not burn the budget before any media flows. Without
 *   the SFU env or the service account the routes return 503 LIVE_NOT_CONFIGURED
 *   and the app falls back to the chat-room live.
 * - Upload size boundary: Direct media uploads go straight from the Android client to api.cloudinary.com,
 *   and Cloudinary's Upload API signature does not enforce a byte-size cap. Therefore, this Worker does NOT
 *   enforce actual uploaded file sizes (100 MB video / 10 MB image / 2 MB thumbnail). The required declared
 *   `fileSizeBytes` is pre-checked only; actual server-side byte enforcement occurs on Cloudinary's servers
 *   (and pre-upload checks run in the app). The daily sign caps bound how many max-size uploads one account
 *   (or all accounts together) can start per day even if a declared size lies.
 */

const DEFAULT_FIREBASE_PROJECT_ID = "gen-lang-client-0220970957";
const GOOGLE_FIREBASE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

const STUN_SERVERS = [
  { urls: ["stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302"] },
  { urls: ["stun:stun.cloudflare.com:3478"] },
];

const MAX_JSON_BODY_BYTES = 4096;
const MAX_AI_JSON_BODY_BYTES = 32768;
const XKIRO_CHAT_COMPLETIONS_URL = "https://api.xkiro.com/v1/chat/completions";
const XKIRO_IMAGE_GENERATIONS_URL = "https://api.xkiro.com/v1/images/generations";
// SenseNova U1.5 Lite is the only xKiro image model with a free allowance:
// 20 free images per rolling 24 hours per account (xKiro docs, verified
// 2026-12-24). The Worker caps below (5/user/day, 18/global/day) keep TJ
// CHATT inside that free allowance so Abdul's wallet is never charged.
// Counters are durable in Firestore (see enforceDailyCaps); the hard
// backstop is an empty xKiro wallet, where xKiro refuses with 402 instead
// of charging. Never switch this to a paid image model.
const XKIRO_IMAGE_MODEL = "sensenova/sensenova-u1.5-lite";
const AI_IMAGE_MAX_PROMPT_CHARS = 1000;
const AI_IMAGE_DAILY_LIMIT_PER_USER = 5;
const AI_IMAGE_DAILY_LIMIT_GLOBAL = 18;
const AI_IMAGE_POLL_INTERVAL_MS = 3000;
const AI_IMAGE_POLL_DEADLINE_MS = 110000;
// Free-tier models verified on xKiro's public model list 2026-12-22.
// S11 allowlist: XKIRO_MODEL may only pick one of these free models. Any
// other value (a paid model set by mistake, a typo, a future paid default)
// is ignored and DEFAULT_XKIRO_MODEL is used, so chat can never bill the
// wallet. Adding a new free model is a deliberate code change, not an env
// edit, on purpose.
const DEFAULT_XKIRO_MODEL = "qwen/qwen3.7-flash:free";
const FALLBACK_XKIRO_MODEL = "qwen/qwen3.5-flash:free";
const FREE_XKIRO_CHAT_MODELS = new Set([DEFAULT_XKIRO_MODEL, FALLBACK_XKIRO_MODEL]);
// Same lock for image: XKIRO_IMAGE_MODEL env may only name this free model.
const FREE_XKIRO_IMAGE_MODELS = new Set([XKIRO_IMAGE_MODEL]);
// AI backup (Abdul, 2026-12-26): Cloudflare Workers AI on the same
// account, reached only through the Worker AI binding (env.AI) — no
// API key exists to leak and nothing goes in the app. Fixed small
// model on purpose: the free pool is 10,000 Neurons/day shared by
// all users, and the existing per-user/global caps above still gate
// every request before either provider is called. On the Workers
// Free plan an exhausted pool errors, it never bills.
const WORKERS_AI_CHAT_MODEL = "@cf/meta/llama-3.1-8b-instruct-fp8-fast";
const FEEDBACK_ADMIN_EMAIL = "bazygrbazigar@gmail.com";
const FEEDBACK_CATEGORIES = new Set(["bug", "idea", "ai", "general"]);
// Feedback ping locks (Agent 4 audit 2026-12-26): one feedback doc may
// ping Abdul at most once ever (durable dedupe claim), only while the
// doc is fresh, and daily caps bound a sender/global flood even with
// many distinct feedback docs. Firestore rules already cap new docs at
// 5/day/user; these caps bound the PUSH side, including replays.
const FEEDBACK_PING_MAX_AGE_SECONDS = 15 * 60;
const FEEDBACK_PING_DAILY_LIMIT_PER_SENDER = 5;
const FEEDBACK_PING_DAILY_LIMIT_GLOBAL = 50;
const AI_SYSTEM_PROMPT =
  "You are TJ AI Assistant inside TJ CHATT DIGITAL UNIVERSE, a futuristic social, " +
  "communication, and creative workspace platform. Help users write posts and messages, " +
  "translate languages, write clean code, summarize threads, and brainstorm creative ideas " +
  "concisely, warmly, and clearly. Reply in the user's language.";
const AI_MAX_MESSAGES = 12;
const AI_MAX_MESSAGE_CHARS = 4000;
const AI_MAX_TOTAL_CHARS = 12000;
const AI_MAX_OUTPUT_TOKENS = 800;
const AI_UPSTREAM_TIMEOUT_MS = 30000;
const MAX_AUTH_HEADER_CHARS = 8192;
const UPSTREAM_FETCH_TIMEOUT_MS = 5000;
// Per-isolate in-memory minute rate limits (best-effort burst control; the
// daily caps below are the durable ones).
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_PER_UID_PER_MINUTE = 30;
const RATE_LIMIT_PER_IP_PER_MINUTE = 180; // shared mobile CGNAT: many real users, one IP

// Cloudinary sign daily caps (durable Firestore counters; env-overridable).
// One account must not be able to fill Abdul's free Cloudinary storage /
// bandwidth with repeated max-size uploads, and all accounts together stay
// bounded too. Same-day retries of one videoId/imageId count once (grant
// dedupe), so flaky-network retries do not burn a real user's quota.
const IMAGE_SIGN_DAILY_LIMIT_PER_USER = 60;
const IMAGE_SIGN_DAILY_LIMIT_GLOBAL = 1000;
const IMAGE_ALLOWED_FORMATS = ["jpg", "jpeg", "png", "webp", "gif", "avif"];
const VIDEO_SIGN_DAILY_LIMIT_PER_USER = 10;
const VIDEO_SIGN_DAILY_LIMIT_GLOBAL = 40;
const VIDEO_ALLOWED_FORMATS = [
  "mp4",
  "mov",
  "m4v",
  "webm",
  "mkv",
  "3gp",
  "avi",
  "mpeg",
  "mpg",
];
const THUMBNAIL_SIGN_DAILY_LIMIT_PER_USER = 20;
const THUMBNAIL_SIGN_DAILY_LIMIT_GLOBAL = 120;
// Voice-note sign caps. The app records max ~25s AAC (~75 KB); the declared
// size cap leaves headroom for a longer future recorder while still bounding
// abuse. Audio uploads use Cloudinary resource_type "video".
const VOICE_SIGN_DAILY_LIMIT_PER_USER = 20;
const VOICE_SIGN_DAILY_LIMIT_GLOBAL = 200;
const VOICE_ALLOWED_FORMATS = ["m4a", "aac", "mp3", "ogg", "opus"];
const MAX_VOICE_BYTES = 524_288; // 512 KB declared-size cap (app note ~75 KB)
// TURN credential daily caps (S10). The Android client caches credentials
// for their TTL, so a real caller needs only a handful per day; 60/user is
// generous headroom and still stops credential farming/sharing at scale.
const TURN_DAILY_LIMIT_PER_USER = 60;
const TURN_DAILY_LIMIT_GLOBAL = 2000;
// Cloudinary delete daily caps. One delete request fans out to up to 8
// upstream destroy calls (base id + attempt variants, video+thumbnail),
// so the per-minute limit alone let any signed-in account burn
// Cloudinary API quota all day with fake ids. 120/day per user is far
// above real cleanup (uploads themselves are capped near that), and the
// global cap bounds fresh-account farming. Env can only lower these.
const CLOUDINARY_DELETE_DAILY_LIMIT_PER_USER = 120;
const CLOUDINARY_DELETE_DAILY_LIMIT_GLOBAL = 2000;
// S10 account-trust gate: unverified accounts younger than this (by public
// profile createdAt) cannot use quota routes. Env ACCOUNT_MIN_AGE_HOURS.
const ACCOUNT_MIN_AGE_HOURS_DEFAULT = 24;
// One counted sign grant (same videoId/imageId/voiceId, same day) may be
// re-signed at most this many times in total that day. Each attempt signs a
// unique public_id (base + "__a<attempt>"), so a signature from an earlier
// attempt cannot overwrite a later attempt's asset; each signature is still
// a fresh upload capability, so unbounded same-day re-signing would defeat
// the daily sign caps. The delete route destroys the base id plus every
// attempt variant, so retry orphans stay deletable by id.
const SIGN_GRANT_MAX_ATTEMPTS_PER_DAY = 3;
// Cloudinary upload signatures are valid for a fixed 1 hour from the signed
// timestamp (Cloudinary docs); there is no shorter-expiry parameter. The
// Worker therefore backdates the timestamp so only a short window remains
// after issue. The window must still cover the whole upload (the client
// sends the file part first, so Cloudinary can only validate the signature
// once the body has arrived): 30 min for up-to-100 MB video, 15 min for
// image/thumbnail/voice. A leaked/reused signature dies with the window
// instead of living the full hour.
const CLOUDINARY_SIGNATURE_VALIDITY_SECONDS = 3600;
const CLOUDINARY_VIDEO_SIGNATURE_WINDOW_SECONDS = 30 * 60;
const CLOUDINARY_SMALL_SIGNATURE_WINDOW_SECONDS = 15 * 60;

function cloudinarySignTimestamp(nowSeconds, windowSeconds) {
  const window = Math.max(
    60,
    Math.min(windowSeconds, CLOUDINARY_SIGNATURE_VALIDITY_SECONDS)
  );
  return nowSeconds - (CLOUDINARY_SIGNATURE_VALIDITY_SECONDS - window);
}

// Per-attempt unique public_id: attempt 1/2/3 of one grant never share an
// asset, so reusing an old signature cannot overwrite a newer upload.
function cloudinaryAttemptPublicId(basePublicId, grantAttempts) {
  const attempt = Math.max(
    1,
    Math.min(Math.floor(Number(grantAttempts) || 1), SIGN_GRANT_MAX_ATTEMPTS_PER_DAY)
  );
  return `${basePublicId}__a${attempt}`;
}
// AI chat weighted budget: caps count estimated kilo-tokens, not requests.
// xKiro free allowance is ~500K tokens/day for Abdul's one account; a max
// request (12K chars in + 800 out) is ~5 units, a short one 1 unit. The
// global default (350 units/day) keeps worst-case use inside the free
// allowance with margin for the system prompt and a fallback-model retry.
const AI_DAILY_LIMIT_GLOBAL_UNITS = 350;
const AI_DAILY_LIMIT_PER_USER_UNITS = 20;
// Worker-only collections (Firestore rules deny all client access by
// default; only the service account touches these). expireAt drives the
// Worker's own expired-doc sweep (cleanupExpiredWorkerDocs) — no Firestore
// TTL policy, which would need billing/a card.
const WORKER_COUNTERS_COLLECTION = "worker_daily_counters";
const WORKER_SIGN_GRANTS_COLLECTION = "worker_sign_grants";
const WORKER_PUSH_DEDUPE_COLLECTION = "worker_push_dedupe";

// FCM push (POST /push/send). TJ CHATT uses a named Firestore database (see
// app/src/main/res/values/firebase_applet_config.xml); override with the
// FIRESTORE_DATABASE_ID text variable if it ever changes.
const DEFAULT_FIRESTORE_DATABASE_ID =
  "ai-studio-android-tjchatt-755102b5-4278-44a6-bcda-da253cb15433";
const GOOGLE_OAUTH_TOKEN_URL = "https://oauth2.googleapis.com/token";
const FIRESTORE_API_BASE = "https://firestore.googleapis.com/v1";
const FCM_API_BASE = "https://fcm.googleapis.com/v1";
const PUSH_TYPES = new Set([
  "message",
  "call",
  "friend_request",
  "friend_accepted",
  "live",
  "reaction",
  "comment",
  "follow",
]);
const PUSH_PREVIEW_MAX_CHARS = 120;
const PUSH_PER_MINUTE_PER_SENDER = 20;
// How fresh the real Firestore event behind a push must be. The Android
// client fires /push/send at tap time, often before its own Firestore write
// lands, so verification retries with short waits (see pushVerifyDelaysMs).
const PUSH_MESSAGE_EVENT_MAX_AGE_SECONDS = 15 * 60;
const PUSH_SOCIAL_EVENT_MAX_AGE_SECONDS = 10 * 60;
// A ringing call is only pushable while it can still be answered (the app
// times an unanswered ring out at ~45s); a live stream is only pushable
// near its start, so a stale ringing/live doc cannot be replayed hours
// later as a fresh call/live push.
const PUSH_CALL_EVENT_MAX_AGE_SECONDS = 2 * 60;
const PUSH_LIVE_EVENT_MAX_AGE_SECONDS = 60 * 60;
const PUSH_RELATIONSHIP_EVENT_MAX_AGE_SECONDS = 30 * 24 * 60 * 60;
// Durable daily caps (Firestore counters, same store as AI/upload caps).
const PUSH_DAILY_LIMIT_PER_SENDER = 500;
const PUSH_DAILY_LIMIT_PER_RECIPIENT = 300;
const PUSH_DAILY_LIMIT_PER_PAIR = 120;
const PUSH_DAILY_LIMIT_GLOBAL = 10000;
const PUSH_MAX_DEVICES_PER_RECIPIENT = 5;
// Live fan-out bound (subrequest budget); followers beyond this are skipped.
const PUSH_LIVE_FANOUT_MAX_FOLLOWERS = 12;
const SAFE_UID_PATTERN = /^[a-zA-Z0-9_-]{1,128}$/;
const SAFE_TARGET_ID_PATTERN = /^[a-zA-Z0-9_-]{1,128}$/;

// LIVE SFU (Cloudflare Realtime). The app secret stays in Worker Secrets;
// Android only ever talks to the /live/* routes below.
// Budget lock: SFU egress is free for the first 1000 GB/month and billed
// after that. A 720p viewer costs roughly 0.54 GB per viewer-hour, so
// capping successful publish/subscribe joins at 800/month keeps worst-case
// egress (~432 GB at one hour per join, ~864 GB at two) inside the free
// allowance. The env
// override LIVE_MONTHLY_VIEWER_JOIN_CAP can only lower the cap: 800 is a
// hard maximum in code, so a config mistake cannot reopen billing.
const LIVE_SFU_API_BASE = "https://rtc.live.cloudflare.com/v1";
const MAX_LIVE_JSON_BODY_BYTES = 65536; // SDP offers/answers are a few KB
const LIVE_VIEWER_CAP = 100; // concurrent viewers per stream (viewerCount)
const LIVE_MONTHLY_VIEWER_JOIN_CAP_DEFAULT = 800;
const LIVE_MONTHLY_VIEWER_JOIN_CAP_HARD_MAX = 800;
const LIVE_HOST_SESSION_DAILY_LIMIT = 10;
const LIVE_VIEWER_SESSION_DAILY_LIMIT = 50;
// Ownership docs (worker_live_sessions): expireAt is the session lease the
// Worker's sweep ends (closing SFU tracks first). The lease may refresh
// with activity but NEVER past createdAt + LIVE_SESSION_MAX_DURATION_SECONDS
// (see liveSessionExpireAtSeconds), so one budget unit cannot stream past
// 4 hours just by never renegotiating.
const LIVE_SESSION_DOC_TTL_SECONDS = 24 * 60 * 60;
// Ek join = ek budget unit, is liye ek session zyada se zyada 4 ghantay
// chal sakta hai; us ke baad naya session = naya budget claim. Warna ek
// join par dinon stream chala kar monthly free egress khatam ho sakta tha.
const LIVE_SESSION_MAX_DURATION_SECONDS = 4 * 60 * 60;
const WORKER_LIVE_SESSIONS_COLLECTION = "worker_live_sessions";
// Expired-doc self-cleanup (free replacement for a Firestore TTL policy,
// which needs billing/a card). Every doc in these Worker-only collections
// carries expireAt; a throttled background sweep deletes the ones whose
// expireAt has passed. One collection per sweep, rotating, oldest first,
// bounded batch: a sweep costs 2 subrequests (1 query + 1 batch-delete
// commit) no matter the batch size, well inside the free-tier budget.
const EXPIRED_WORKER_DOC_COLLECTIONS = [
  WORKER_COUNTERS_COLLECTION,
  WORKER_SIGN_GRANTS_COLLECTION,
  WORKER_PUSH_DEDUPE_COLLECTION,
  WORKER_LIVE_SESSIONS_COLLECTION,
];
const EXPIRED_CLEANUP_BATCH_SIZE = 50;
// Live-session sweep batch is smaller: each expired session ends in its own
// transaction (begin + session read + maybe counter read + commit, ~4
// subrequests) so its viewer slot is returned exactly once. 10 sessions per
// sweep bounds that at ~40 subrequests on top of the route that scheduled
// the sweep; the rotating sweep drains any backlog over later claims.
const EXPIRED_LIVE_SESSION_CLEANUP_BATCH_SIZE = 10;
// ~1 in 25 durable caps claims schedules a sweep. Probability (not a
// per-isolate request counter) so isolate churn / low traffic still cleans
// up in expectation; the min interval + in-flight guard below stop a busy
// isolate sweeping back-to-back.
const EXPIRED_CLEANUP_PROBABILITY = 0.04;
const EXPIRED_CLEANUP_MIN_INTERVAL_SECONDS = 60;
const LIVE_TRACK_NAMES = new Set(["video", "audio"]);
// LIVE declared-bitrate lock: app sender cap 1.2 Mbps video + 64 kbps
// audio = 1.264 Mbps baseline. Publish/renegotiate SDP jo rate DECLARE
// kare (b=AS kbps / b=TIAS bps, har media section ka max, kul jama)
// us ki had 1.6 Mbps hai (~26% margin) — is se zyada declare = reject,
// aur budget wazan declared rate ke hisaab se (baseline se zyada
// declare karne wala 2 unit kharch karta hai). SAAF HAD: SDP declared
// rate asal bheji gayi rate ki guarantee NAHI hai — b= line na lagana
// ya jhooti declare karna asal rate nahi rokta; ye lock sirf declared
// rate ko bandhta aur budget ko us ke mutabiq ginata hai. Asal rate
// SFU/egress taraf se hi pakri ja sakti hai.
const LIVE_BASELINE_BITRATE_BPS = 1_264_000;
const LIVE_MAX_DECLARED_BITRATE_BPS = 1_600_000;
const SAFE_SFU_SESSION_ID_PATTERN = /^[a-zA-Z0-9_-]{1,128}$/;
const SAFE_MID_PATTERN = /^[a-zA-Z0-9_-]{1,64}$/;
const LIVE_PATHS = new Set([
  "/live/session",
  "/live/publish",
  "/live/subscribe",
  "/live/renegotiate",
  "/live/close",
  "/live/kick",
]);

class BodyTooLargeError extends Error {
  constructor() {
    super("Request body too large");
    this.name = "BodyTooLargeError";
    this.statusCode = 413;
  }
}

async function fetchWithTimeout(fetchFn, url, options = {}, timeoutMs = UPSTREAM_FETCH_TIMEOUT_MS) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    // Redirect lock: upstream host code mein fixed hain, koi asal
    // route redirect par nahi chalta. Manual mode mein 307/308
    // jawab res.ok=false ban kar fail-closed hoga aur secret wali
    // body (OAuth assertion, Cloudinary signature, FCM token,
    // AI prompt) ajnabi host ko replay nahi hogi.
    return await fetchFn(url, {
      ...options,
      redirect: "manual",
      signal: controller.signal,
    });
  } finally {
    clearTimeout(timer);
  }
}

// Fixed-window limiter. Returns 0 when allowed, else seconds until reset.
function checkRateLimit(store, key, limit, nowMs) {
  if (store.size > 10000) {
    let scanned = 0;
    for (const [k, v] of store) {
      if (nowMs - v.windowStartMs >= RATE_LIMIT_WINDOW_MS) store.delete(k);
      if (++scanned >= 500) break;
    }
  }
  const entry = store.get(key);
  if (!entry || nowMs - entry.windowStartMs >= RATE_LIMIT_WINDOW_MS) {
    store.set(key, { windowStartMs: nowMs, count: 1 });
    return 0;
  }
  if (entry.count >= limit) {
    return Math.max(1, Math.ceil((entry.windowStartMs + RATE_LIMIT_WINDOW_MS - nowMs) / 1000));
  }
  entry.count += 1;
  return 0;
}


// Cloudflare Rate Limiting binding (Abdul haan 2027-01-01): per-user burst
// rok mehngi downstream cheez (TJ AI/push/LIVE/TURN) se pehle. Approximate
// hai, har location count alag; rozana caps waisay hi hain. Binding na ho
// ya error de to in-memory limit phir bhi hai, app band nahi karte.
async function bindingRateLimited(env, bindingName, key) {
  const limiter = env?.[bindingName];
  if (!limiter || typeof limiter.limit !== "function") return false;
  try {
    const { success } = await limiter.limit({ key });
    return success === false;
  } catch (err) {
    console.warn(`Rate limit binding ${bindingName} unavailable: ${err?.message || err}`);
    return false;
  }
}

// Paisay/quota route ka durable counter na mile to 503 generic:
// memory-only cap isolate badalte hi reset ho jata hai, is liye
// kharcha wala route band karna hi safe hai (fail-closed).
function quotaStoreUnavailableResponse() {
  return jsonResponse(
    { error: "Service is busy right now. Please try again later.", code: "QUOTA_STORE_UNAVAILABLE" },
    503
  );
}

function rateLimitedResponse(retryAfterSeconds) {
  return jsonResponse(
    { error: "Too many requests. Please retry later." },
    429,
    { "Retry-After": String(retryAfterSeconds) }
  );
}

function jsonResponse(payload, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      ...extraHeaders,
    },
  });
}

function base64UrlToUint8Array(input) {
  const normalized = input.replace(/-/g, "+").replace(/_/g, "/");
  const padding = normalized.length % 4 === 0 ? "" : "=".repeat(4 - (normalized.length % 4));
  const binary = atob(normalized + padding);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function decodeBase64UrlJson(segment) {
  const bytes = base64UrlToUint8Array(segment);
  const text = new TextDecoder().decode(bytes);
  return JSON.parse(text);
}

function parseJwt(token) {
  if (typeof token !== "string") {
    throw new Error("Invalid token type");
  }
  const parts = token.trim().split(".");
  if (parts.length !== 3 || parts.some((p) => p.length === 0)) {
    throw new Error("Malformed JWT structure");
  }
  const [encodedHeader, encodedPayload, encodedSignature] = parts;
  const header = decodeBase64UrlJson(encodedHeader);
  const payload = decodeBase64UrlJson(encodedPayload);
  const signature = base64UrlToUint8Array(encodedSignature);
  const signingInput = new TextEncoder().encode(`${encodedHeader}.${encodedPayload}`);
  return { header, payload, signature, signingInput };
}

function parseMaxAgeSeconds(cacheControlHeader) {
  if (!cacheControlHeader || typeof cacheControlHeader !== "string") return 3600;
  const match = cacheControlHeader.match(/max-age=(\d+)/i);
  if (!match) return 3600;
  const parsed = parseInt(match[1], 10);
  if (!Number.isFinite(parsed) || parsed <= 0) return 60;
  return Math.min(parsed, 86400);
}

const JWKS_KID_MISS_NEGATIVE_CACHE_MS = 60_000;
const JWKS_NEGATIVE_CACHE_MAX_KIDS = 256;

function createJwksResolver(fetchFn = fetch) {
  let cachedKeys = null;
  let cachedAtMs = 0;
  let expiresAtMs = 0;
  let refreshInFlight = null;
  // kid -> epoch ms until which a known-missing kid stays missing without
  // another JWKS fetch, so bogus/rotating kids cannot force a fetch per
  // request (or a burst of concurrent fetches) against Google.
  const missingKids = new Map();

  async function refreshKeysOnce() {
    const res = await fetchWithTimeout(fetchFn, GOOGLE_FIREBASE_JWKS_URL, {
      method: "GET",
      headers: { Accept: "application/json" },
    });
    if (!res.ok) {
      throw new Error(`Failed to fetch Firebase public keys (HTTP ${res.status})`);
    }
    const body = await res.json();
    if (!body || !Array.isArray(body.keys)) {
      throw new Error("Invalid Firebase JWKS response");
    }
    const maxAgeSec = parseMaxAgeSeconds(res.headers?.get?.("cache-control"));
    const now = Date.now();
    cachedKeys = body.keys;
    cachedAtMs = now;
    expiresAtMs = now + maxAgeSec * 1000;
    return cachedKeys;
  }

  // Concurrent callers share one fetch instead of stampeding Google.
  function refreshKeys() {
    if (!refreshInFlight) {
      refreshInFlight = refreshKeysOnce().finally(() => {
        refreshInFlight = null;
      });
    }
    return refreshInFlight;
  }

  return async function getKeyForKid(kid) {
    const now = Date.now();
    const negativeUntil = missingKids.get(kid) || 0;
    if (negativeUntil > now) return null;
    if (negativeUntil) missingKids.delete(kid);
    if (!cachedKeys || now >= expiresAtMs) {
      await refreshKeys();
    }
    let jwk = cachedKeys.find((k) => k && k.kid === kid);
    // Allow key rotation refresh if cache is at least 60s old
    if (!jwk && Date.now() - cachedAtMs > 60_000) {
      await refreshKeys();
      jwk = cachedKeys.find((k) => k && k.kid === kid);
    }
    if (!jwk) {
      // Negative-cache the miss until the next rotation refresh would be
      // allowed anyway, so a legitimately rotating kid is delayed no
      // longer than the pre-existing 60s refresh throttle.
      if (missingKids.size >= JWKS_NEGATIVE_CACHE_MAX_KIDS) {
        for (const [knownKid, until] of missingKids) {
          if (until <= Date.now()) missingKids.delete(knownKid);
        }
        if (missingKids.size >= JWKS_NEGATIVE_CACHE_MAX_KIDS) missingKids.clear();
      }
      missingKids.set(
        kid,
        Math.max(Date.now() + JWKS_KID_MISS_NEGATIVE_CACHE_MS, cachedAtMs + 60_000)
      );
      return null;
    }
    missingKids.delete(kid);
    return jwk;
  };
}

class FirebaseAuthError extends Error {
  constructor(message) {
    super(message);
    this.name = "FirebaseAuthError";
    this.statusCode = 401;
  }
}

async function verifyFirebaseIdToken(
  idToken,
  {
    projectId = DEFAULT_FIREBASE_PROJECT_ID,
    getKeyForKid,
    nowSeconds = Math.floor(Date.now() / 1000),
  } = {}
) {
  if (!idToken || typeof idToken !== "string") {
    throw new FirebaseAuthError("Missing Firebase ID token");
  }

  let parsed;
  try {
    parsed = parseJwt(idToken);
  } catch {
    throw new FirebaseAuthError("Invalid Firebase ID token format");
  }

  const { header, payload, signature, signingInput } = parsed;
  if (!header || header.alg !== "RS256" || typeof header.kid !== "string" || !header.kid) {
    throw new FirebaseAuthError("Unsupported or missing JWT signing algorithm/key ID");
  }

  const expectedProjectId = String(projectId || DEFAULT_FIREBASE_PROJECT_ID).trim();
  const expectedIssuer = `https://securetoken.google.com/${expectedProjectId}`;

  if (!payload || typeof payload !== "object") {
    throw new FirebaseAuthError("Invalid JWT payload");
  }
  if (payload.aud !== expectedProjectId) {
    throw new FirebaseAuthError("Token audience mismatch");
  }
  if (payload.iss !== expectedIssuer) {
    throw new FirebaseAuthError("Token issuer mismatch");
  }
  if (typeof payload.sub !== "string" || payload.sub.length === 0 || payload.sub.length > 128) {
    throw new FirebaseAuthError("Token subject (uid) missing or invalid");
  }
  if (typeof payload.exp !== "number" || payload.exp <= nowSeconds) {
    throw new FirebaseAuthError("Firebase ID token has expired");
  }
  if (typeof payload.iat !== "number" || payload.iat > nowSeconds + 300) {
    throw new FirebaseAuthError("Firebase ID token issued-at time invalid");
  }
  if (typeof payload.auth_time !== "number" || payload.auth_time > nowSeconds + 300) {
    throw new FirebaseAuthError("Firebase ID token auth_time invalid");
  }

  const jwk = await getKeyForKid(header.kid);
  if (!jwk) {
    throw new FirebaseAuthError("Matching Firebase signing key not found");
  }

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );

  const validSignature = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signature,
    signingInput
  );

  if (!validSignature) {
    throw new FirebaseAuthError("Invalid Firebase ID token signature");
  }

  return {
    uid: payload.sub,
    email: typeof payload.email === "string" ? payload.email : null,
    // S10 trust claims, from the verified token only. Firebase always sets
    // firebase.sign_in_provider; email_verified is present when the account
    // has an email. Account creation time is NOT a token claim, so age is
    // checked against the public profile document instead.
    emailVerified: payload.email_verified === true,
    signInProvider:
      typeof payload.firebase?.sign_in_provider === "string"
        ? payload.firebase.sign_in_provider
        : null,
    // Display name from the verified token claims only (never client body).
    name:
      typeof payload.name === "string"
        ? payload.name.replace(/[\u0000-\u001f\u007f]/g, " ").trim().slice(0, 60) || null
        : null,
  };
}

// Advisory Cloudinary Free limits returned to the client for pre-upload UX checks.
// Actual upload byte-size enforcement is handled by Cloudinary (and client-side checks), not this Worker.
const CLOUDINARY_FREE_ADVISORY_MAX_VIDEO_BYTES = 104_857_600; // 100 MB
const CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES = 10_485_760; // 10 MB
const MAX_THUMBNAIL_BYTES = 2_097_152; // 2 MB, matches the Android client cap
const SAFE_ID_PATTERN = /^[a-zA-Z0-9_-]{4,64}$/;
// Delete-by-id accepts the per-attempt suffix too: the app extracts the id
// segment from the delivery URL, which now ends in "__a<attempt>", so a
// max-length sign id arrives 4 chars longer. Still uid-scoped server-side.
const SAFE_DELETE_ID_PATTERN = /^[a-zA-Z0-9_-]{4,68}$/;

function computeTtlSeconds(env = {}) {
  return Math.min(
    3600,
    Math.max(300, parseInt(String(env.TURN_TTL_SECONDS || "3600"), 10) || 3600)
  );
}

function activeProviderName(env = {}) {
  const keyId = String(env.CLOUDFLARE_TURN_KEY_ID || "").trim();
  const apiToken = String(env.CLOUDFLARE_TURN_API_TOKEN || "").trim();
  return keyId && apiToken ? "cloudflare-turn" : "unconfigured";
}

function isCloudinaryConfigured(env = {}) {
  const cloudName = String(env.CLOUDINARY_CLOUD_NAME || "").trim();
  const apiKey = String(env.CLOUDINARY_API_KEY || "").trim();
  const apiSecret = String(env.CLOUDINARY_API_SECRET || "").trim();
  return Boolean(cloudName && apiKey && apiSecret);
}

function getCloudinaryCredentials(env = {}) {
  const cloudName = String(env.CLOUDINARY_CLOUD_NAME || "").trim();
  const apiKey = String(env.CLOUDINARY_API_KEY || "").trim();
  const apiSecret = String(env.CLOUDINARY_API_SECRET || "").trim();
  if (!cloudName || !apiKey || !apiSecret) return null;
  return { cloudName, apiKey, apiSecret };
}

async function sha1Hex(input) {
  const bytes = new TextEncoder().encode(input);
  const digest = await crypto.subtle.digest("SHA-1", bytes);
  const arr = new Uint8Array(digest);
  let hex = "";
  for (let i = 0; i < arr.length; i++) {
    hex += arr[i].toString(16).padStart(2, "0");
  }
  return hex;
}

/**
 * Computes Cloudinary's official SHA-1 Upload API signature over lexicographically sorted params.
 */
async function signCloudinaryParams(params, apiSecret) {
  const keys = Object.keys(params)
    .filter((k) => params[k] !== undefined && params[k] !== null && String(params[k]) !== "")
    .sort();
  const serialized = keys.map((k) => `${k}=${String(params[k])}`).join("&");
  return sha1Hex(`${serialized}${apiSecret}`);
}

async function fetchCloudflareTurnIceServers(env = {}, fetchFn = fetch) {
  const keyId = String(env.CLOUDFLARE_TURN_KEY_ID || "").trim();
  const apiToken = String(env.CLOUDFLARE_TURN_API_TOKEN || "").trim();
  if (!keyId || !apiToken) return null;

  const ttlSeconds = computeTtlSeconds(env);
  const url = `https://rtc.live.cloudflare.com/v1/turn/keys/${encodeURIComponent(
    keyId
  )}/credentials/generate-ice-servers`;

  const res = await fetchWithTimeout(fetchFn, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ ttl: ttlSeconds }),
  });

  if (!res.ok) {
    throw new Error(`Cloudflare TURN API returned HTTP ${res.status}`);
  }

  const data = await res.json();
  const rawServers = data?.iceServers ?? data?.result?.iceServers;
  const providerServers = Array.isArray(rawServers)
    ? rawServers
    : [rawServers].filter(Boolean);

  if (providerServers.length === 0) {
    throw new Error("Cloudflare TURN API returned an empty iceServers list");
  }

  return {
    ttl: ttlSeconds,
    provider: "cloudflare-turn",
    iceServers: [...STUN_SERVERS, ...providerServers],
  };
}

async function readJsonBodySafe(request, maxBytes = MAX_JSON_BODY_BYTES) {
  const declaredLength = Number(request.headers.get("content-length") || 0);
  if (Number.isFinite(declaredLength) && declaredLength > maxBytes) {
    throw new BodyTooLargeError();
  }
  try {
    // Stream the body and enforce the cap on bytes as they arrive: a
    // chunked body with no (or a lying) Content-Length must not be buffered
    // whole in memory before the size check runs.
    let text = "";
    const reader = request.body?.getReader?.();
    if (reader) {
      const decoder = new TextDecoder();
      let receivedBytes = 0;
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        receivedBytes += value?.byteLength || 0;
        if (receivedBytes > maxBytes) {
          await reader.cancel().catch(() => {});
          throw new BodyTooLargeError();
        }
        text += decoder.decode(value, { stream: true });
      }
      text += decoder.decode();
    } else {
      text = await request.text();
      if (new TextEncoder().encode(text).byteLength > maxBytes) {
        throw new BodyTooLargeError();
      }
    }
    if (!text || !text.trim()) return {};
    const parsed = JSON.parse(text);
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : null;
  } catch (err) {
    if (err instanceof BodyTooLargeError) throw err;
    return null;
  }
}

async function authenticateRequest(request, env, { verifyToken, getKeyForKid, nowSecondsFn }) {
  const authHeader = request.headers.get("authorization") || "";
  if (authHeader.length > MAX_AUTH_HEADER_CHARS) {
    throw new FirebaseAuthError("Authorization header too large");
  }
  const match = authHeader.match(/^Bearer\s+(.+)$/i);
  if (!match || !match[1].trim()) {
    throw new FirebaseAuthError("Missing Firebase Authorization Bearer token.");
  }

  const projectId =
    String(env.FIREBASE_PROJECT_ID || DEFAULT_FIREBASE_PROJECT_ID).trim();

  const decoded = verifyToken
    ? await verifyToken(match[1].trim(), env)
    : await verifyFirebaseIdToken(match[1].trim(), {
        projectId,
        getKeyForKid,
        nowSeconds: nowSecondsFn(),
      });

  if (!decoded || !decoded.uid) {
    throw new FirebaseAuthError("Invalid Firebase ID token.");
  }
  return decoded;
}

async function destroyCloudinaryAsset({
  cloudName,
  apiKey,
  apiSecret,
  publicId,
  resourceType,
  timestamp,
  fetchFn,
}) {
  const paramsToSign = {
    invalidate: "true",
    public_id: publicId,
    timestamp: String(timestamp),
  };
  const signature = await signCloudinaryParams(paramsToSign, apiSecret);
  const body = new URLSearchParams({
    public_id: publicId,
    invalidate: "true",
    timestamp: String(timestamp),
    api_key: apiKey,
    signature,
  });

  const endpoint = `https://api.cloudinary.com/v1_1/${encodeURIComponent(
    cloudName
  )}/${resourceType}/destroy`;
  const res = await fetchWithTimeout(fetchFn, endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: body.toString(),
  });
  if (!res.ok) {
    const err = new Error(`Cloudinary destroy returned HTTP ${res.status}`);
    err.statusCode = res.status;
    throw err;
  }
  const data = await res.json();
  return data?.result || "unknown";
}

// Deletes an asset by its base public_id plus every per-attempt variant
// (base + "__a1".. "__a3") a sign grant may have created, so deleting by
// videoId/imageId/voiceId still removes the uploaded asset (and any retry
// orphans) now that each attempt signs a unique public_id. The exact base
// destroy is authoritative (its result is returned, its failure throws);
// variant destroys are best-effort cleanup after it, so a variant hiccup
// never reports the main asset as undeleted. All ids stay inside the
// caller's own uid-scoped base path — variants only append the attempt
// suffix, never widen the target.
async function destroyCloudinaryAssetVariants({
  cloudName,
  apiKey,
  apiSecret,
  basePublicId,
  resourceType,
  timestamp,
  fetchFn,
}) {
  const result = await destroyCloudinaryAsset({
    cloudName,
    apiKey,
    apiSecret,
    publicId: basePublicId,
    resourceType,
    timestamp,
    fetchFn,
  });
  for (let attempt = 1; attempt <= SIGN_GRANT_MAX_ATTEMPTS_PER_DAY; attempt++) {
    try {
      await destroyCloudinaryAsset({
        cloudName,
        apiKey,
        apiSecret,
        publicId: `${basePublicId}__a${attempt}`,
        resourceType,
        timestamp,
        fetchFn,
      });
    } catch (err) {
      console.warn(`Cloudinary attempt-variant delete failed: ${err.message}`);
    }
  }
  return result;
}


function parsePositiveIntEnv(value, fallback, max) {
  const parsed = parseInt(String(value ?? ""), 10);
  if (!Number.isFinite(parsed) || parsed <= 0) return fallback;
  return Math.min(parsed, max);
}

// Per-isolate in-memory daily counters: fallback only, used when the
// Firestore service account is unavailable/unreachable. The durable path is
// enforceDailyCaps below; the hard backstop is the spending/quota cap on
// Abdul's xKiro key itself (empty wallet).
// Non-incrementing daily-limit check + explicit record, so a request that
// must pass several caps (or later validation) does not burn quota on failure.
function dailyLimitReached(store, key, limit, dayKey, amount = 1) {
  const entry = store.get(key);
  return Boolean(entry && entry.dayKey === dayKey && entry.count + amount > limit);
}

function recordDailyUse(store, key, dayKey, amount = 1) {
  const entry = store.get(key);
  if (!entry || entry.dayKey !== dayKey) {
    store.set(key, { dayKey, count: amount });
    return amount;
  }
  entry.count += amount;
  return entry.count;
}

// Gives back a claimed amount (push delivery failed / nothing deliverable),
// never below zero and never into a different day's bucket.
function releaseDailyUse(store, key, dayKey, amount = 1) {
  const entry = store.get(key);
  if (!entry || entry.dayKey !== dayKey) return;
  entry.count = Math.max(0, entry.count - amount);
}

// --- Durable daily caps + push dedupe (Firestore, service account) --------
// Counter/grant/dedupe documents live in Worker-only collections. Firestore
// rules deny every client read/write there (catch-all deny); only this
// Worker's service account can touch them, so users cannot reset their own
// counters. Doc ids are hashes so uids/keys never need path escaping.

async function sha256Hex(input) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(input));
  const arr = new Uint8Array(digest);
  let hex = "";
  for (let i = 0; i < arr.length; i++) hex += arr[i].toString(16).padStart(2, "0");
  return hex;
}

function firestoreDatabaseRoot(ctx) {
  return `projects/${ctx.projectId}/databases/${ctx.databaseId}/documents`;
}

function encodeFirestoreFields(obj) {
  const fields = {};
  for (const [key, value] of Object.entries(obj)) {
    if (typeof value === "string") fields[key] = { stringValue: value };
    else if (typeof value === "boolean") fields[key] = { booleanValue: value };
    else if (typeof value === "number" && Number.isInteger(value)) {
      fields[key] = { integerValue: String(value) };
    } else if (value instanceof Date) {
      fields[key] = { timestampValue: value.toISOString() };
    }
  }
  return fields;
}

async function firestoreCommit(ctx, writes, transaction = null) {
  const url = `${FIRESTORE_API_BASE}/${firestoreDatabaseRoot(ctx)}:commit`;
  const body = { writes };
  if (transaction) body.transaction = transaction;
  const res = await fetchWithTimeout(ctx.fetchFn, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${ctx.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });
  if (!res.ok) {
    const err = new Error(`Firestore commit failed (HTTP ${res.status})`);
    err.status = res.status;
    // Google API error mapping: ABORTED -> 409, but a failed
    // currentDocument precondition is FAILED_PRECONDITION -> 400. Keep the
    // gRPC status string so callers can tell "already exists / conflict"
    // apart from a genuinely malformed request.
    const body = await res.json().catch(() => null);
    err.grpcStatus = String(body?.error?.status || "");
    throw err;
  }
  return res.json().catch(() => null);
}

async function firestoreBeginTransaction(ctx) {
  const url = `${FIRESTORE_API_BASE}/${firestoreDatabaseRoot(ctx)}:beginTransaction`;
  const res = await fetchWithTimeout(ctx.fetchFn, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${ctx.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ options: { readWrite: {} } }),
  });
  if (!res.ok) throw new Error(`Firestore beginTransaction failed (HTTP ${res.status})`);
  const data = await res.json().catch(() => null);
  if (!data?.transaction) throw new Error("Firestore beginTransaction returned no transaction");
  return data.transaction;
}

async function firestoreRollbackBestEffort(ctx, transaction) {
  try {
    await fetchWithTimeout(
      ctx.fetchFn,
      `${FIRESTORE_API_BASE}/${firestoreDatabaseRoot(ctx)}:rollback`,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${ctx.accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ transaction }),
      }
    );
  } catch {
    // Transaction expires on its own; rollback is cleanup only.
  }
}

// Transactional read (404 -> null). Reads inside the transaction make the
// commit fail with 409 if a concurrent writer changed a counter, so two
// isolates racing the last slot cannot both pass.
async function firestoreGetDocInTransaction(ctx, path, transaction) {
  const url = `${firestoreDocUrl(ctx, path)}?transaction=${encodeURIComponent(transaction)}`;
  const res = await fetchWithTimeout(ctx.fetchFn, url, {
    method: "GET",
    headers: { Authorization: `Bearer ${ctx.accessToken}`, Accept: "application/json" },
  });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`Firestore transactional read failed (HTTP ${res.status})`);
  const data = await res.json().catch(() => null);
  return data ? decodeFirestoreFields(data.fields || {}) : null;
}

function counterDocPath(dayKey, key, hashedKey) {
  return `${WORKER_COUNTERS_COLLECTION}/${dayKey}__${hashedKey}`;
}

// Counter docs carry expireAt for the Worker's own expired-doc sweep.
// Daily counters expire 3 days after last use; a monthly counter (dayKey
// "YYYY-MM", the LIVE budget) must survive its whole month or the sweep
// would reset the budget mid-month, so it expires 3 days into next month.
function counterExpireAt(dayKey, nowSeconds) {
  const monthMatch = /^(\d{4})-(\d{2})$/.exec(String(dayKey || ""));
  if (monthMatch) {
    return new Date(
      Date.UTC(Number(monthMatch[1]), Number(monthMatch[2]), 1) +
        3 * 24 * 60 * 60 * 1000
    );
  }
  return new Date((nowSeconds + 3 * 24 * 60 * 60) * 1000);
}

// Atomically checks every cap and increments them all, or none. With a
// grantKey, the first sign for that grant on that day counts; same-day
// retries of the same grant are allowed without counting again, bounded by
// SIGN_GRANT_MAX_ATTEMPTS_PER_DAY (each attempt signs a unique public_id,
// so a retry can orphan at most one extra asset, deletable via the delete
// route's attempt variants).
// caps: [{ key, limit, amount? }] — returns { allowed, remaining,
// alreadyCounted, grantAttempts } where remaining is for caps[0] and
// grantAttempts is this sign's attempt number for the grant (1-based).
// Throws on Firestore infra errors so the
// caller can fall back to in-memory counters.
async function claimDailyCapsDurable(ctx, { caps, dayKey, nowSeconds, grantKey = null }) {
  const hashedCaps = [];
  for (const cap of caps) {
    hashedCaps.push({ ...cap, amount: cap.amount || 1, hash: await sha256Hex(cap.key) });
  }
  const grantHash = grantKey ? await sha256Hex(grantKey) : null;
  const grantPath = grantHash
    ? `${WORKER_SIGN_GRANTS_COLLECTION}/${dayKey}__${grantHash}`
    : null;
  const expireAt = counterExpireAt(dayKey, nowSeconds);

  for (let attempt = 0; attempt < 3; attempt++) {
    const transaction = await firestoreBeginTransaction(ctx);
    try {
      if (grantPath) {
        const grant = await firestoreGetDocInTransaction(ctx, grantPath, transaction);
        if (grant) {
          // Same-day retry: no new cap count, but attempts are capped so
          // one grant cannot mint unlimited signatures. Legacy grant docs
          // without attempts count as 1 (the original sign).
          const attempts = Number(grant.attempts) || 1;
          if (attempts >= SIGN_GRANT_MAX_ATTEMPTS_PER_DAY) {
            await firestoreRollbackBestEffort(ctx, transaction);
            return {
              allowed: false,
              remaining: 0,
              alreadyCounted: true,
              grantAttemptsExceeded: true,
            };
          }
          await firestoreCommit(
            ctx,
            [
              {
                update: {
                  name: `${firestoreDatabaseRoot(ctx)}/${grantPath}`,
                  fields: encodeFirestoreFields({
                    attempts: attempts + 1,
                    updatedAt: new Date(nowSeconds * 1000),
                    expireAt,
                  }),
                },
                updateMask: { fieldPaths: ["attempts", "updatedAt", "expireAt"] },
              },
            ],
            transaction
          );
          return {
            allowed: true,
            remaining: null,
            alreadyCounted: true,
            grantAttempts: attempts + 1,
          };
        }
      }
      const counts = [];
      for (const cap of hashedCaps) {
        const doc = await firestoreGetDocInTransaction(
          ctx,
          counterDocPath(dayKey, cap.key, cap.hash),
          transaction
        );
        counts.push(Number(doc?.count) || 0);
      }
      const blockedIndex = hashedCaps.findIndex(
        (cap, i) => counts[i] + cap.amount > cap.limit
      );
      if (blockedIndex >= 0) {
        await firestoreRollbackBestEffort(ctx, transaction);
        return { allowed: false, remaining: 0, alreadyCounted: false };
      }
      const writes = hashedCaps.map((cap, i) => ({
        update: {
          name: `${firestoreDatabaseRoot(ctx)}/${counterDocPath(dayKey, cap.key, cap.hash)}`,
          fields: encodeFirestoreFields({
            count: counts[i] + cap.amount,
            dayKey,
            scope: cap.key.slice(0, 200),
            updatedAt: new Date(nowSeconds * 1000),
            expireAt,
          }),
        },
        updateMask: { fieldPaths: ["count", "dayKey", "scope", "updatedAt", "expireAt"] },
      }));
      if (grantPath) {
        writes.push({
          update: {
            name: `${firestoreDatabaseRoot(ctx)}/${grantPath}`,
            fields: encodeFirestoreFields({
              dayKey,
              scope: String(grantKey).slice(0, 200),
              attempts: 1,
              createdAt: new Date(nowSeconds * 1000),
              expireAt,
            }),
          },
          currentDocument: { exists: false },
        });
      }
      await firestoreCommit(ctx, writes, transaction);
      return {
        allowed: true,
        remaining: Math.max(0, hashedCaps[0].limit - (counts[0] + hashedCaps[0].amount)),
        alreadyCounted: false,
        grantAttempts: grantPath ? 1 : null,
      };
    } catch (err) {
      await firestoreRollbackBestEffort(ctx, transaction);
      // ABORTED (409) = concurrent writer won; re-read and retry. Anything
      // else is an infra failure for the caller to handle.
      if ((err?.status === 409 || err?.grpcStatus === "ABORTED") && attempt < 2) {
        continue;
      }
      throw err;
    }
  }
  throw new Error("Firestore counter transaction kept conflicting");
}

// Gives back amounts claimed by claimDailyCapsDurable (push delivery
// failed / nothing deliverable), in one transaction, floored at zero so a
// double release or a day rollover can never mint extra quota. Throws on
// infra errors; the caller treats a failed release as conservative (the
// count simply stays claimed).
async function releaseDailyCapsDurable(ctx, { caps, dayKey, nowSeconds }) {
  const hashedCaps = [];
  for (const cap of caps) {
    hashedCaps.push({ ...cap, amount: cap.amount || 1, hash: await sha256Hex(cap.key) });
  }
  const expireAt = counterExpireAt(dayKey, nowSeconds);
  for (let attempt = 0; attempt < 3; attempt++) {
    const transaction = await firestoreBeginTransaction(ctx);
    try {
      const writes = [];
      for (const cap of hashedCaps) {
        const path = counterDocPath(dayKey, cap.key, cap.hash);
        const doc = await firestoreGetDocInTransaction(ctx, path, transaction);
        const count = Number(doc?.count) || 0;
        if (count <= 0) continue;
        writes.push({
          update: {
            name: `${firestoreDatabaseRoot(ctx)}/${path}`,
            fields: encodeFirestoreFields({
              count: Math.max(0, count - cap.amount),
              dayKey,
              scope: cap.key.slice(0, 200),
              updatedAt: new Date(nowSeconds * 1000),
              expireAt,
            }),
          },
          updateMask: { fieldPaths: ["count", "dayKey", "scope", "updatedAt", "expireAt"] },
        });
      }
      if (writes.length === 0) {
        await firestoreRollbackBestEffort(ctx, transaction);
        return;
      }
      await firestoreCommit(ctx, writes, transaction);
      return;
    } catch (err) {
      await firestoreRollbackBestEffort(ctx, transaction);
      if ((err?.status === 409 || err?.grpcStatus === "ABORTED") && attempt < 2) {
        continue;
      }
      throw err;
    }
  }
  throw new Error("Firestore counter release kept conflicting");
}

// Builds a Firestore ctx from the service-account secret, or null when the
// secret is absent/malformed/unreachable. Never logs secret material.
async function getFirestoreCtxOrNull(env, fetchFn, cache, nowSeconds) {
  let serviceAccount = null;
  try {
    serviceAccount = parseServiceAccount(env);
  } catch {
    return null;
  }
  if (!serviceAccount) return null;
  try {
    const accessToken = await getGoogleAccessToken(
      serviceAccount,
      fetchFn,
      cache,
      nowSeconds
    );
    return {
      fetchFn,
      accessToken,
      projectId: serviceAccount.projectId,
      databaseId:
        String(env.FIRESTORE_DATABASE_ID || DEFAULT_FIRESTORE_DATABASE_ID).trim() ||
        DEFAULT_FIRESTORE_DATABASE_ID,
    };
  } catch {
    return null;
  }
}

// Security: durable-cap failure must fail closed in production — a
// per-isolate memory fallback would multiply the global cap by the number
// of isolates/colos. Memory fallback is only for dev/test: an explicit
// WORKER_ENV=development/test, or no service-account secret at all (and not
// production). A configured secret with WORKER_ENV unset still fails
// closed, so a deploy that loses its vars cannot reopen the caps.
function dailyCapsFailClosed(env) {
  const workerEnv = String(env?.WORKER_ENV || "").trim().toLowerCase();
  if (workerEnv === "development" || workerEnv === "test") return false;
  const secretConfigured =
    String(env?.FIREBASE_SERVICE_ACCOUNT_JSON || "").trim().length > 0;
  return secretConfigured || workerEnv === "production";
}

// One entry point for every daily cap: durable Firestore counters when the
// service account is usable, per-isolate memory otherwise (still capped,
// just softer). memoryStore/memoryGrants are handler-scoped Maps/Sets.
async function enforceDailyCaps({
  env,
  fetchFn,
  googleOAuthCache,
  nowSeconds,
  dayKey,
  caps,
  grantKey = null,
  memoryStore,
  memoryGrants,
  onDurableClaim = null,
  requireDurable = false,
}) {
  const failClosed = requireDurable && dailyCapsFailClosed(env);
  const ctx = await getFirestoreCtxOrNull(env, fetchFn, googleOAuthCache, nowSeconds);
  if (!ctx && failClosed) {
    return { allowed: false, remaining: 0, alreadyCounted: false, durable: false, storeUnavailable: true };
  }
  if (ctx) {
    try {
      const result = await claimDailyCapsDurable(ctx, { caps, dayKey, nowSeconds, grantKey });
      // Durable store is reachable: opportune moment for the throttled
      // expired-doc sweep. The hook only schedules background work
      // (waitUntil) and must never slow or fail this claim.
      try {
        onDurableClaim?.(ctx);
      } catch {
        // Cleanup scheduling is best-effort only.
      }
      return { ...result, durable: true };
    } catch (err) {
      console.warn(`Durable daily-cap store unavailable: ${err.message}`);
      if (failClosed) {
        return { allowed: false, remaining: 0, alreadyCounted: false, durable: false, storeUnavailable: true };
      }
    }
  }
  if (grantKey && memoryGrants.has(`${dayKey}:${grantKey}`)) {
    const attempts = memoryGrants.get(`${dayKey}:${grantKey}`) || 1;
    if (attempts >= SIGN_GRANT_MAX_ATTEMPTS_PER_DAY) {
      return {
        allowed: false,
        remaining: 0,
        alreadyCounted: true,
        grantAttemptsExceeded: true,
        durable: false,
      };
    }
    memoryGrants.set(`${dayKey}:${grantKey}`, attempts + 1);
    return {
      allowed: true,
      remaining: null,
      alreadyCounted: true,
      grantAttempts: attempts + 1,
      durable: false,
    };
  }
  if (
    caps.some((cap) =>
      dailyLimitReached(memoryStore, cap.key, cap.limit, dayKey, cap.amount || 1)
    )
  ) {
    return { allowed: false, remaining: 0, alreadyCounted: false, durable: false };
  }
  let remaining = null;
  caps.forEach((cap, i) => {
    const used = recordDailyUse(memoryStore, cap.key, dayKey, cap.amount || 1);
    if (i === 0) remaining = Math.max(0, cap.limit - used);
  });
  if (grantKey) {
    if (memoryGrants.size > 10000) memoryGrants.clear();
    memoryGrants.set(`${dayKey}:${grantKey}`, 1);
  }
  return {
    allowed: true,
    remaining,
    alreadyCounted: false,
    grantAttempts: grantKey ? 1 : null,
    durable: false,
  };
}

// --- S10 account-trust gate -------------------------------------------------
// The app signs in with Google only, so a real user's token carries
// email_verified=true and sign_in_provider "google.com" and passes at once,
// even on day one. Script-made accounts (email/password, verified or not,
// or anonymous, if those providers are ever enabled) do not pass on claims
// alone, and
// must not drain AI / upload / TURN quota. They earn access only once their
// public profile is ACCOUNT_MIN_AGE_HOURS old (default 24h), which makes
// mass fresh-account farming useless for quota while never locking out an
// older account whose email simply is not verified. Account age is not a
// token claim, so it is read from public_profiles/<uid>.createdAt through
// the service account; without a usable service account an unverified
// account stays untrusted (verified users are unaffected either way).
function claimsAreTrusted(decoded) {
  if (!decoded) return false;
  // Google-only app: only a verified google.com token passes on claims.
  // Verified password/other-provider accounts must earn trust by profile
  // age (accountIsTrusted), so script-made verified accounts cannot spend
  // quota on day one.
  return (decoded.signInProvider === "google.com" || decoded.signInProvider === "password") && decoded.emailVerified === true;
}

async function accountIsTrusted({
  decoded,
  env,
  fetchFn,
  googleOAuthCache,
  nowSeconds,
  trustCache,
}) {
  if (claimsAreTrusted(decoded)) return true;
  const uid = String(decoded?.uid || "");
  if (!SAFE_UID_PATTERN.test(uid)) return false;
  // Positive age decisions are cached per isolate for an hour; a profile
  // only gets older, so a cached "trusted" can never go stale the wrong way.
  const cachedUntil = trustCache?.get(uid) || 0;
  if (cachedUntil > nowSeconds) return true;
  const ctx = await getFirestoreCtxOrNull(env, fetchFn, googleOAuthCache, nowSeconds);
  if (!ctx) return false;
  let profile = null;
  try {
    profile = await firestoreGetDoc(ctx, `public_profiles/${uid}`);
  } catch (err) {
    console.warn(`Account-age check unavailable: ${err.message}`);
    return false;
  }
  const createdAtSeconds = firestoreTimestampSeconds(profile?.createdAt);
  if (createdAtSeconds === null) return false;
  const minAgeHours = parsePositiveIntEnv(
    env.ACCOUNT_MIN_AGE_HOURS,
    ACCOUNT_MIN_AGE_HOURS_DEFAULT,
    24 * 365
  );
  const trusted = nowSeconds - createdAtSeconds >= minAgeHours * 3600;
  if (trusted && trustCache) {
    if (trustCache.size > 10000) trustCache.clear();
    trustCache.set(uid, nowSeconds + 3600);
  }
  return trusted;
}

function accountNotTrustedResponse() {
  return jsonResponse(
    {
      error:
        "Ye account abhi naya ya unverified hai, is liye ye feature abhi band hai. " +
        "Google se sign in karo, ya account purana honay par dobara try karo.",
      code: "ACCOUNT_NOT_TRUSTED",
    },
    403
  );
}

// Durable one-push-per-event claim: create-if-absent. Returns true when this
// caller claimed the event, false when it was already claimed. Throws on
// infra errors (caller falls back to the in-memory dedupe set).
async function claimPushEventDurable(ctx, dedupeKey, nowSeconds) {
  const hash = await sha256Hex(dedupeKey);
  const path = `${WORKER_PUSH_DEDUPE_COLLECTION}/${hash}`;
  try {
    await firestoreCommit(ctx, [
      {
        update: {
          name: `${firestoreDatabaseRoot(ctx)}/${path}`,
          fields: encodeFirestoreFields({
            scope: dedupeKey.slice(0, 300),
            createdAt: new Date(nowSeconds * 1000),
            expireAt: new Date((nowSeconds + 30 * 24 * 60 * 60) * 1000),
          }),
        },
        currentDocument: { exists: false },
      },
    ]);
    return { claimed: true, path };
  } catch (err) {
    // Already claimed: FAILED_PRECONDITION (HTTP 400) for the exists:false
    // precondition, or ALREADY_EXISTS (HTTP 409).
    if (
      err?.status === 409 ||
      err?.grpcStatus === "FAILED_PRECONDITION" ||
      err?.grpcStatus === "ALREADY_EXISTS"
    ) {
      return { claimed: false, path };
    }
    throw err;
  }
}

async function releasePushEventClaim(ctx, path) {
  if (!path) return;
  await firestoreDeleteDocBestEffort(
    ctx,
    `${firestoreDatabaseRoot(ctx)}/${path}`
  );
}

function validateAiMessages(body) {
  if (!body || !Array.isArray(body.messages)) return null;
  const raw = body.messages.slice(-AI_MAX_MESSAGES);
  if (raw.length === 0) return null;
  const messages = [];
  let total = 0;
  for (const item of raw) {
    if (!item || typeof item !== "object") return null;
    // Client-supplied system prompts are never honoured; the server prompt wins.
    const role = item.role === "assistant" ? "assistant" : item.role === "user" ? "user" : null;
    const content = typeof item.content === "string" ? item.content.trim() : "";
    if (!role || !content || content.length > AI_MAX_MESSAGE_CHARS) return null;
    total += content.length;
    if (total > AI_MAX_TOTAL_CHARS) return null;
    messages.push({ role, content });
  }
  if (messages[messages.length - 1].role !== "user") return null;
  return messages;
}

// Estimated kilo-token weight of one AI chat request: input chars/3
// (conservative for Urdu/emoji) + system prompt + max output tokens.
// Short chat = 1 unit, max-size request = 5 units.
function aiChatWeightUnits(messages) {
  // Script-aware estimate: ASCII/Urdu ~3 chars/token, but CJK and
  // combining-mark dense text can approach 1 token/char. Count those
  // chars at full weight so max-size token-dense requests cannot drain
  // the shared free allowance under-counted. Normal short chat stays 1.
  let estTokens = AI_SYSTEM_PROMPT.length / 3 + AI_MAX_OUTPUT_TOKENS;
  for (const m of messages) {
    for (const ch of m.content) {
      const cp = ch.codePointAt(0);
      const dense =
        (cp >= 0x2e80 && cp <= 0x9fff) || // CJK
        (cp >= 0xac00 && cp <= 0xd7af) || // Hangul
        (cp >= 0x0300 && cp <= 0x036f) || // combining marks
        cp > 0xffff; // emoji / astral
      estTokens += dense ? 1 : 1 / 3;
    }
  }
  return Math.max(1, Math.ceil(estTokens / 1000));
}

// S11: env may only select an allowlisted FREE model. A paid/unknown model
// name in XKIRO_MODEL / XKIRO_IMAGE_MODEL is ignored (free default wins), so
// no configuration mistake can make xKiro charge the wallet.
function resolveXkiroChatModel(env = {}) {
  const requested = String(env.XKIRO_MODEL || "").trim();
  if (!requested) return DEFAULT_XKIRO_MODEL;
  if (FREE_XKIRO_CHAT_MODELS.has(requested)) return requested;
  console.warn(
    `Ignoring non-allowlisted XKIRO_MODEL "${requested.slice(0, 80)}"; using free default.`
  );
  return DEFAULT_XKIRO_MODEL;
}

function resolveXkiroImageModel(env = {}) {
  const requested = String(env.XKIRO_IMAGE_MODEL || "").trim();
  if (!requested) return XKIRO_IMAGE_MODEL;
  if (FREE_XKIRO_IMAGE_MODELS.has(requested)) return requested;
  console.warn(
    `Ignoring non-allowlisted XKIRO_IMAGE_MODEL "${requested.slice(0, 80)}"; using free default.`
  );
  return XKIRO_IMAGE_MODEL;
}

async function callXkiroChat(env, fetchFn, messages) {
  const apiKey = String(env.XKIRO_API_KEY || "").trim();
  if (!apiKey) return null;
  const primaryModel = resolveXkiroChatModel(env);
  const models = primaryModel === FALLBACK_XKIRO_MODEL
    ? [primaryModel]
    : [primaryModel, FALLBACK_XKIRO_MODEL];
  let lastStatus = 0;
  let dispatched = false;
  for (const model of models) {
    dispatched = true;
    let res;
    try {
      res = await fetchWithTimeout(
      fetchFn,
      XKIRO_CHAT_COMPLETIONS_URL,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model,
          messages: [{ role: "system", content: AI_SYSTEM_PROMPT }, ...messages],
          max_tokens: AI_MAX_OUTPUT_TOKENS,
          temperature: 0.7,
          stream: false,
        }),
      },
        AI_UPSTREAM_TIMEOUT_MS
      );
    } catch (e) {
      // Request bhej di gayi, jawab gum: upstream kharch ho sakta hai,
      // cap refund nahi (refund-drain lock).
      e.capConsumed = true;
      throw e;
    }
    if (res.ok) {
      const data = await res.json().catch(() => null);
      const reply = data?.choices?.[0]?.message?.content;
      if (typeof reply === "string" && reply.trim()) {
        return { reply: reply.trim(), model };
      }
      lastStatus = 502;
      continue;
    }
    lastStatus = res.status;
    // Auth/config errors will not heal by switching model; quota/overload might.
    if (res.status !== 429 && res.status < 500) break;
  }
  const err = new Error(`xKiro request failed (HTTP ${lastStatus || "unknown"})`);
  err.statusCode = lastStatus === 429 ? 429 : 502;
  // Sirf pakki pre-generation rejection (400/401/403) refundable hai.
  // Empty-200/429/5xx par generation kharch ho sakta hai: cap khara.
  err.capConsumed = dispatched && ![400, 401, 403].includes(lastStatus);
  throw err;
}

// Workers AI fallback: same fixed system prompt + validated messages
// as xKiro, same output cap. Returns null when the binding is absent
// (older deploy / tests) so the caller can surface the xKiro error.
async function callWorkersAiChat(env, messages) {
  if (!env || !env.AI || typeof env.AI.run !== "function") return null;
  let out;
  try {
    out = await Promise.race([
    env.AI.run(WORKERS_AI_CHAT_MODEL, {
      messages: [{ role: "system", content: AI_SYSTEM_PROMPT }, ...messages],
      max_tokens: AI_MAX_OUTPUT_TOKENS,
      temperature: 0.7,
    }),
      new Promise((_, reject) =>
        setTimeout(() => reject(new Error("Workers AI timed out")), AI_UPSTREAM_TIMEOUT_MS)
      ),
    ]);
  } catch (e) {
    e.capConsumed = true;
    throw e;
  }
  const reply =
    (typeof out?.response === "string" && out.response) ||
    out?.choices?.[0]?.message?.content ||
    "";
  if (typeof reply !== "string" || !reply.trim()) {
    const err = new Error("Workers AI returned an empty reply");
    err.statusCode = 502;
    err.capConsumed = true;
    throw err;
  }
  return { reply: reply.trim(), model: WORKERS_AI_CHAT_MODEL };
}

function validateAiImagePrompt(body) {
  if (!body || typeof body.prompt !== "string") return null;
  const prompt = body.prompt.trim();
  if (!prompt || prompt.length > AI_IMAGE_MAX_PROMPT_CHARS) return null;
  return prompt;
}

function extractImageJobId(data) {
  const candidates = [data?.id, data?.job_id, data?.jobId, data?.data?.id, data?.job?.id];
  for (const c of candidates) {
    if (typeof c === "string" && c.trim()) return c.trim();
    if (typeof c === "number") return String(c);
  }
  return null;
}

function extractImageUrl(data) {
  const url = data?.data?.[0]?.url || data?.images?.[0]?.url || data?.url;
  return typeof url === "string" && /^https:\/\//.test(url) ? url : null;
}

async function callXkiroImage(env, fetchFn, prompt, { pollIntervalMs, pollDeadlineMs }) {
  const apiKey = String(env.XKIRO_API_KEY || "").trim();
  if (!apiKey) return null;
  const headers = {
    Authorization: `Bearer ${apiKey}`,
    "Content-Type": "application/json",
  };
  const imageModel = resolveXkiroImageModel(env);
  let submit;
  try {
    submit = await fetchWithTimeout(
    fetchFn,
    XKIRO_IMAGE_GENERATIONS_URL,
    {
      method: "POST",
      headers,
      body: JSON.stringify({
        model: imageModel,
        prompt,
        n: 1,
        size: "1024x1024",
        response_format: "url",
      }),
    },
      AI_UPSTREAM_TIMEOUT_MS
    );
  } catch (e) {
    e.capConsumed = true;
    throw e;
  }
  const submitData = await submit.json().catch(() => null);
  if (!submit.ok) {
    // 402 = free allowance exhausted and wallet cannot cover it. Surface a
    // friendly quota error; never retry on a paid model.
    const err = new Error(`xKiro image request failed (HTTP ${submit.status})`);
    err.statusCode = submit.status === 402 || submit.status === 429 ? 429 : 502;
    err.code = submit.status === 402 ? "AI_IMAGE_FREE_LIMIT" : "AI_IMAGE_UPSTREAM";
    err.capConsumed = ![400, 401, 402, 403, 429].includes(submit.status);
    throw err;
  }
  // Submit kamyab = upstream allowance kharch ho gayi. Is ke baad ki
  // har ghalti (timeout/poll) par cap wapas NAHI milna chahiye, warna
  // slow job free allowance kha kar bhi cap refund kar deta tha.
  const capConsumedError = (message, statusCode, code) => {
    const err = new Error(message);
    err.statusCode = statusCode;
    err.code = code;
    err.capConsumed = true;
    return err;
  };
  const immediateUrl = extractImageUrl(submitData);
  if (immediateUrl) return { imageUrl: immediateUrl, model: imageModel };
  const jobId = extractImageJobId(submitData);
  if (!jobId) {
    throw capConsumedError("xKiro image job id missing", 502, "AI_IMAGE_UPSTREAM");
  }
  const deadline = Date.now() + pollDeadlineMs;
  for (;;) {
    if (Date.now() >= deadline) {
      throw capConsumedError("xKiro image job timed out", 504, "AI_IMAGE_TIMEOUT");
    }
    await new Promise((resolve) =>
      setTimeout(resolve, Math.min(pollIntervalMs, Math.max(0, deadline - Date.now())))
    );
    const remainingMs = deadline - Date.now();
    if (remainingMs <= 0) {
      throw capConsumedError("xKiro image job timed out", 504, "AI_IMAGE_TIMEOUT");
    }
    let poll;
    try {
      poll = await fetchWithTimeout(
        fetchFn,
        `${XKIRO_IMAGE_GENERATIONS_URL}/${encodeURIComponent(jobId)}`,
        { method: "GET", headers },
        Math.min(AI_UPSTREAM_TIMEOUT_MS, remainingMs)
      );
    } catch (e) {
      throw capConsumedError("xKiro image poll network failed", 502, "AI_IMAGE_UPSTREAM");
    }
    const data = await poll.json().catch(() => null);
    if (!poll.ok) {
      throw capConsumedError(`xKiro image poll failed (HTTP ${poll.status})`, 502, "AI_IMAGE_UPSTREAM");
    }
    const status = String(data?.status || "").toLowerCase();
    if (status === "succeeded" || status === "completed" || status === "success") {
      const imageUrl = extractImageUrl(data);
      if (imageUrl) return { imageUrl, model: imageModel };
      throw capConsumedError("xKiro image job succeeded without a URL", 502, "AI_IMAGE_UPSTREAM");
    }
    if (status !== "processing" && status !== "queued" && status !== "pending" && status !== "") {
      throw capConsumedError(`xKiro image job ended with status ${status}`, 502, "AI_IMAGE_FAILED");
    }
  }
}

// ---------------------------------------------------------------------------
// FCM push (POST /push/send)
//
// Anti-spam design:
// - Authenticated Firebase ID token; sender uid/name come from verified claims
//   (display name is re-read from public_profiles, still server-side).
// - Fixed server-side templates per event type. Client title/body/senderName
//   and any client-supplied FCM token are ignored entirely; the only client
//   text allowed is a short capped preview for "message" events.
// - Recipient device tokens are read from Firestore users/<uid>/fcm_tokens
//   (field "token") using a service account — never from the request.
// - The sender/recipient relationship is verified against Firestore documents
//   (conversation participants, ringing call, friendship, follow, live host +
//   follower, content author) and the recipient's block list / notification
//   setting are honoured. No self-push.
// - Per-sender minute cap (per-isolate) plus durable daily caps
//   (per-sender, per-recipient, per sender->recipient pair, global) claimed
//   atomically in Firestore BEFORE sending and released if nothing was
//   deliverable, so concurrent pushes cannot race past a cap and a live
//   fan-out counts once per actual recipient. One event -> one push per
//   recipient via the durable dedupe claim.
// Remaining risk (honest): a legitimate participant can still trigger
// template pushes within the caps (e.g. repeated messages in a real
// conversation).
// ---------------------------------------------------------------------------

class PushConfigError extends Error {
  constructor(message) {
    super(message);
    this.name = "PushConfigError";
    this.statusCode = 501;
    this.code = "PUSH_NOT_CONFIGURED";
  }
}

// Sender avatar for the notification large icon: only the CDNs TJ CHATT
// media lives on (Cloudinary delivery + Google profile photos), https
// only — anything else in the profile field is dropped, never fetched.
function sanitizePushAvatarUrl(value) {
  if (typeof value !== "string") return "";
  const clean = value.trim();
  if (clean.length < 9 || clean.length > 2048 || /\s/.test(clean)) return "";
  let parsed;
  try {
    parsed = new URL(clean);
  } catch {
    return "";
  }
  if (parsed.protocol !== "https:" || parsed.username || parsed.password) return "";
  if (parsed.port && parsed.port !== "443") return "";
  const host = parsed.hostname.toLowerCase();
  const allowed =
    host === "res.cloudinary.com" ||
    host === "googleusercontent.com" ||
    host.endsWith(".googleusercontent.com");
  return allowed ? clean : "";
}

function sanitizePushText(value, maxChars) {
  if (typeof value !== "string") return "";
  return value
    .replace(/[\u0000-\u001f\u007f]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, maxChars);
}

// Returns { error } or a normalized request. Unknown/client-text fields
// (title, body, senderName, fcmToken, token, ...) are deliberately dropped.
function validatePushRequest(body, senderUid) {
  if (!body || typeof body !== "object") return { error: "Invalid JSON request body." };
  const type = String(body.type || body.eventType || "").trim().toLowerCase();
  if (!PUSH_TYPES.has(type)) {
    return {
      error:
        "type must be one of: message, call, friend_request, friend_accepted, live, reaction, comment, follow.",
    };
  }
  const recipientUid = String(body.recipientUid || body.recipientId || "").trim();
  if (!SAFE_UID_PATTERN.test(recipientUid)) {
    return { error: "Invalid or missing recipientUid." };
  }
  // Self-push is rejected except for "live", where recipientUid == host uid
  // means "fan out to my followers" (the Android client's convention).
  if (recipientUid === senderUid && type !== "live") {
    return { error: "Cannot send a push to yourself." };
  }
  const optionalId = (value, field) => {
    if (value === undefined || value === null || value === "") return { value: null };
    const id = String(value).trim();
    if (!SAFE_TARGET_ID_PATTERN.test(id)) return { error: `Invalid ${field}.` };
    return { value: id };
  };
  const target = optionalId(body.targetId, "targetId");
  if (target.error) return target;
  const conversation = optionalId(body.conversationId, "conversationId");
  if (conversation.error) return conversation;
  const call = optionalId(body.callId, "callId");
  if (call.error) return call;
  const event = optionalId(body.eventId, "eventId");
  if (event.error) return event;

  let targetKind = null;
  if (body.targetKind !== undefined && body.targetKind !== null && body.targetKind !== "") {
    targetKind = String(body.targetKind).trim().toLowerCase();
    if (!["post", "video", "reel"].includes(targetKind)) {
      return { error: "targetKind must be 'post', 'video', or 'reel'." };
    }
  }

  // Identifiers are optional: the Android client sends only
  // {recipientUid, eventType, preview?}. When an id is absent the Worker
  // finds the real event server-side (latest message in a shared
  // conversation, ringing call, recent reaction/comment, live stream,
  // friendship/follow doc). Sending exact ids is still preferred.
  //
  // Client text is NEVER used: body.preview/title/body are dropped for
  // every type, message included. The message preview shown in the
  // notification is read from the verified Firestore conversation
  // (lastMessageText), so a sender cannot put invented text into someone
  // else's notification without it existing in the chat itself.
  return {
    type,
    recipientUid,
    targetId: target.value,
    targetKind,
    conversationId: conversation.value,
    callId: call.value,
    eventId: event.value,
    preview: "",
  };
}

function buildPushTemplate(type, senderName, { preview = "", callType = null } = {}) {
  const name = sanitizePushText(senderName, 60) || "TJ CHATT";
  const bodies = {
    message: preview || "Sent you a message",
    call: callType === "video" ? "Incoming video call" : "Incoming voice call",
    friend_request: "Sent you a friend request",
    friend_accepted: "Accepted your friend request",
    live: "Started a live stream",
    reaction: "Reacted to your post",
    comment: "Commented on your post",
    follow: "Started following you",
  };
  return { title: name, body: bodies[type] || "New activity on TJ CHATT" };
}

function parseServiceAccount(env = {}) {
  const raw = String(env.FIREBASE_SERVICE_ACCOUNT_JSON || "").trim();
  if (!raw) return null;
  let parsed;
  try {
    parsed = JSON.parse(raw);
  } catch {
    throw new PushConfigError(
      "Service account configuration is invalid."
    );
  }
  const clientEmail = String(parsed?.client_email || "").trim();
  const privateKey = String(parsed?.private_key || "");
  const projectId = String(parsed?.project_id || "").trim();
  if (!clientEmail || !privateKey.includes("PRIVATE KEY")) {
    throw new PushConfigError(
      "Service account configuration is incomplete."
    );
  }
  const expectedProjectId = String(env.FIREBASE_PROJECT_ID || DEFAULT_FIREBASE_PROJECT_ID).trim();
  if (projectId && projectId !== expectedProjectId) {
    throw new PushConfigError(
      "FIREBASE_SERVICE_ACCOUNT_JSON belongs to a different Firebase project than this Worker serves."
    );
  }
  return { clientEmail, privateKey, projectId: projectId || expectedProjectId };
}

function bytesToBase64Url(bytes) {
  let binary = "";
  const arr = new Uint8Array(bytes);
  for (let i = 0; i < arr.length; i++) binary += String.fromCharCode(arr[i]);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function pemToPkcs8Bytes(pem) {
  const base64 = pem
    .replace(/-----BEGIN [^-]+-----/g, "")
    .replace(/-----END [^-]+-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

// Google OAuth2 service-account flow: RS256 JWT (crypto.subtle, PKCS8 import)
// exchanged at oauth2.googleapis.com/token. Access token cached in-isolate.
async function getGoogleAccessToken(serviceAccount, fetchFn, cache, nowSeconds) {
  if (
    cache.accessToken &&
    cache.clientEmail === serviceAccount.clientEmail &&
    nowSeconds < cache.expiresAtSeconds - 60
  ) {
    return cache.accessToken;
  }
  const header = { alg: "RS256", typ: "JWT" };
  const claims = {
    iss: serviceAccount.clientEmail,
    sub: serviceAccount.clientEmail,
    aud: GOOGLE_OAUTH_TOKEN_URL,
    iat: nowSeconds,
    exp: nowSeconds + 3600,
    scope:
      "https://www.googleapis.com/auth/firebase.messaging https://www.googleapis.com/auth/datastore",
  };
  const signingInput = `${bytesToBase64Url(new TextEncoder().encode(JSON.stringify(header)))}.${bytesToBase64Url(new TextEncoder().encode(JSON.stringify(claims)))}`;
  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    pemToPkcs8Bytes(serviceAccount.privateKey),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    new TextEncoder().encode(signingInput)
  );
  const assertion = `${signingInput}.${bytesToBase64Url(signature)}`;
  const res = await fetchWithTimeout(fetchFn, GOOGLE_OAUTH_TOKEN_URL, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }).toString(),
  });
  if (!res.ok) {
    throw new Error(`Google OAuth token exchange failed (HTTP ${res.status})`);
  }
  const data = await res.json().catch(() => null);
  if (!data?.access_token) throw new Error("Google OAuth response missing access_token");
  cache.accessToken = data.access_token;
  cache.clientEmail = serviceAccount.clientEmail;
  cache.expiresAtSeconds = nowSeconds + (Number(data.expires_in) || 3600);
  return cache.accessToken;
}

function decodeFirestoreValue(value) {
  if (!value || typeof value !== "object") return null;
  if ("stringValue" in value) return value.stringValue;
  if ("booleanValue" in value) return value.booleanValue;
  if ("integerValue" in value) return Number(value.integerValue);
  if ("doubleValue" in value) return Number(value.doubleValue);
  if ("timestampValue" in value) return value.timestampValue;
  if ("nullValue" in value) return null;
  if ("arrayValue" in value) {
    return (value.arrayValue?.values || []).map(decodeFirestoreValue);
  }
  if ("mapValue" in value) return decodeFirestoreFields(value.mapValue?.fields || {});
  return null;
}

function decodeFirestoreFields(fields = {}) {
  const out = {};
  for (const [key, value] of Object.entries(fields)) out[key] = decodeFirestoreValue(value);
  return out;
}

function firestoreDocUrl(ctx, path) {
  const encodedPath = path.split("/").map(encodeURIComponent).join("/");
  return `${FIRESTORE_API_BASE}/projects/${encodeURIComponent(ctx.projectId)}/databases/${encodeURIComponent(ctx.databaseId)}/documents/${encodedPath}`;
}

// Returns decoded fields, or null when the document does not exist.
async function firestoreGetDoc(ctx, path) {
  const res = await fetchWithTimeout(ctx.fetchFn, firestoreDocUrl(ctx, path), {
    method: "GET",
    headers: { Authorization: `Bearer ${ctx.accessToken}`, Accept: "application/json" },
  });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`Firestore read failed (HTTP ${res.status})`);
  const data = await res.json().catch(() => null);
  return data ? decodeFirestoreFields(data.fields || {}) : null;
}

async function firestoreListDocs(ctx, path, pageSize = 20, orderBy = null) {
  const params = new URLSearchParams({ pageSize: String(pageSize) });
  if (orderBy) params.set("orderBy", orderBy);
  const res = await fetchWithTimeout(
    ctx.fetchFn,
    `${firestoreDocUrl(ctx, path)}?${params.toString()}`,
    {
      method: "GET",
      headers: { Authorization: `Bearer ${ctx.accessToken}`, Accept: "application/json" },
    }
  );
  if (res.status === 404) return [];
  if (!res.ok) throw new Error(`Firestore list failed (HTTP ${res.status})`);
  const data = await res.json().catch(() => null);
  return (data?.documents || []).map((doc) => ({
    name: String(doc.name || ""),
    id: String(doc.name || "").split("/").pop() || "",
    fields: decodeFirestoreFields(doc.fields || {}),
  }));
}

// Structured query with equality / array-contains / comparison filters
// (single-field indexes only, no composite index needed).
// filters: [[fieldPath, stringValue] | [fieldPath, value, op], ...] where
// op is ARRAY_CONTAINS or a comparison (LESS_THAN etc.) and a Date value is
// sent as a Firestore timestampValue. orderByField sorts ascending on that
// single field (same single-field index as a comparison filter on it).
const FIRESTORE_QUERY_OPS = new Set([
  "EQUAL",
  "ARRAY_CONTAINS",
  "LESS_THAN",
  "LESS_THAN_OR_EQUAL",
  "GREATER_THAN",
  "GREATER_THAN_OR_EQUAL",
]);
async function firestoreRunQuery(ctx, collectionId, filters, limit = 5, orderByField = null, allDescendants = false) {
  const url = `${FIRESTORE_API_BASE}/projects/${encodeURIComponent(ctx.projectId)}/databases/${encodeURIComponent(ctx.databaseId)}/documents:runQuery`;
  const structuredQuery = {
    from: [{ collectionId, ...(allDescendants ? { allDescendants: true } : {}) }],
    where: {
      compositeFilter: {
        op: "AND",
        filters: filters.map(([fieldPath, value, op]) => ({
          fieldFilter: {
            field: { fieldPath },
            op: FIRESTORE_QUERY_OPS.has(op) ? op : "EQUAL",
            value:
              value instanceof Date
                ? { timestampValue: value.toISOString() }
                : { stringValue: value },
          },
        })),
      },
    },
    limit,
  };
  if (orderByField) {
    structuredQuery.orderBy = [
      { field: { fieldPath: orderByField }, direction: "ASCENDING" },
    ];
  }
  const res = await fetchWithTimeout(ctx.fetchFn, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${ctx.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ structuredQuery }),
  });
  if (!res.ok) throw new Error(`Firestore query failed (HTTP ${res.status})`);
  const data = await res.json().catch(() => null);
  if (!Array.isArray(data)) return [];
  return data
    .filter((entry) => entry?.document)
    .map((entry) => ({
      name: String(entry.document.name || ""),
      id: String(entry.document.name || "").split("/").pop() || "",
      fields: decodeFirestoreFields(entry.document.fields || {}),
    }));
}

async function firestoreDeleteDocBestEffort(ctx, documentName) {
  try {
    await fetchWithTimeout(ctx.fetchFn, `${FIRESTORE_API_BASE}/${documentName}`, {
      method: "DELETE",
      headers: { Authorization: `Bearer ${ctx.accessToken}` },
    });
  } catch {
    // Stale-token cleanup is best-effort only.
  }
}

// Deletes up to batchSize docs of ONE Worker-only collection whose expireAt
// is in the past (expireAt < now), oldest first, in a single batch-delete
// commit. Free stand-in for a Firestore TTL policy (TTL needs billing/a
// card): the Worker sweeps its own counter/grant/dedupe/live-session docs.
// Safe against refreshing writers: these doc ids are day-/event-/session-
// scoped and expireAt is only ever set at creation or pushed days ahead on
// same-day writes, so an already-expired doc is never written again (a
// monthly LIVE-budget counter's expireAt sits 3 days into next month, so
// the sweep cannot reset the budget mid-month). Docs without expireAt are
// never matched by the comparison query and are left alone. Returns the
// number deleted; throws on Firestore infra errors (caller is best-effort).

// Oversize voice sweep: declared size can lie, so periodically list the
// newest voice assets and destroy any older than 1h that exceed the cap.
// Legit notes (~75 KB) can never match. Best-effort, bounded per sweep.
async function sweepOversizeVoiceAssets(env, fetchFn, nowSeconds) {
  const creds = getCloudinaryCredentials(env || {});
  if (!creds) return 0;
  const auth = btoa(`${creds.apiKey}:${creds.apiSecret}`);
  const listUrl =
    `https://api.cloudinary.com/v1_1/${encodeURIComponent(creds.cloudName)}` +
    `/resources/video/upload?prefix=${encodeURIComponent("tj_chatt/voice/")}&max_results=100&direction=desc`;
  const res = await fetchWithTimeout(fetchFn, listUrl, {
    headers: { Authorization: `Basic ${auth}` },
  });
  if (!res.ok) return 0;
  const data = await res.json().catch(() => null);
  const resources = Array.isArray(data?.resources) ? data.resources : [];
  let deleted = 0;
  for (const r of resources) {
    if (deleted >= 20) break;
    const bytes = Number(r?.bytes || 0);
    const created = Date.parse(r?.created_at || "") / 1000;
    if (
      bytes > MAX_VOICE_BYTES &&
      Number.isFinite(created) &&
      created < nowSeconds - 3600 &&
      typeof r?.public_id === "string" &&
      r.public_id.startsWith("tj_chatt/voice/")
    ) {
      await destroyCloudinaryAsset({
        ...creds,
        publicId: r.public_id,
        resourceType: "video",
        timestamp: nowSeconds,
        fetchFn,
      }).catch(() => {});
      deleted += 1;
    }
  }
  return deleted;
}

// Ends one LIVE session exactly once: deletes its ownership doc and, when
// the session was a subscribed viewer (subscribedMids recorded at subscribe
// success, the proof a viewer slot is held), returns that slot — both in
// ONE Firestore transaction. The session doc is read inside the
// transaction, so a concurrent close/kick/sweep that ends the same session
// first makes this commit abort (409); the retry re-reads, finds the doc
// gone, and releases nothing. A plain delete-then-release pair cannot
// promise that (deleting an already-gone doc succeeds, so the loser would
// release a second time and steal another viewer's seat), and a sweep that
// only deleted the doc would leak the seat forever. With requireExpired
// (the abandoned-session sweep) the lease is rechecked on the transactional
// re-read, so a session refreshed by subscribe/renegotiate after the sweep
// query is left alone. Returns { ended, deleted, releasedSlot, doc }:
// ended = doc is gone after this call (deleted by this call or already
// gone), deleted = this call deleted it. Throws on infra errors; callers
// then keep the doc/slot claimed (conservative) for a later retry/sweep.
async function deleteLiveSessionAndReleaseViewerSlot(
  ctx,
  sessionId,
  nowSeconds,
  { requireExpired = false } = {}
) {
  if (!ctx || !SAFE_SFU_SESSION_ID_PATTERN.test(String(sessionId || ""))) {
    return { ended: false, deleted: false, releasedSlot: false, doc: null };
  }
  const sessionPath = `${WORKER_LIVE_SESSIONS_COLLECTION}/${sessionId}`;
  for (let attempt = 0; attempt < 3; attempt++) {
    const transaction = await firestoreBeginTransaction(ctx);
    try {
      const doc = await firestoreGetDocInTransaction(ctx, sessionPath, transaction);
      if (!doc) {
        // Already ended by a concurrent close/kick/sweep, which released
        // the slot in its own transaction. Release nothing here.
        await firestoreRollbackBestEffort(ctx, transaction);
        return { ended: true, deleted: false, releasedSlot: false, doc: null };
      }
      if (requireExpired) {
        const expireAtSeconds = firestoreTimestampSeconds(doc.expireAt);
        if (expireAtSeconds === null || expireAtSeconds >= nowSeconds) {
          await firestoreRollbackBestEffort(ctx, transaction);
          return { ended: false, deleted: false, releasedSlot: false, doc };
        }
      }
      const writes = [
        { delete: `${firestoreDatabaseRoot(ctx)}/${sessionPath}` },
      ];
      let releasedSlot = false;
      const holdsViewerSlot =
        doc.role === "viewer" &&
        typeof doc.subscribedMids === "string" &&
        doc.subscribedMids &&
        SAFE_TARGET_ID_PATTERN.test(String(doc.streamId || ""));
      if (holdsViewerSlot) {
        // Two counters claimed together at subscribe (claimViewerSlot):
        // the per-stream seat total and the per-user-per-stream single
        // seat. Both return in this same transaction. Legacy sessions
        // subscribed before the per-user seat existed simply have no
        // second counter (count 0, no write).
        const slotDayKey = `live-stream-${doc.streamId}`;
        const slotKeys = [`live-viewer-slot:${doc.streamId}`];
        if (typeof doc.uid === "string" && doc.uid) {
          slotKeys.push(`live-viewer-seat:${doc.streamId}:${doc.uid}`);
        }
        for (const slotKey of slotKeys) {
          const counterPath = counterDocPath(
            slotDayKey,
            slotKey,
            await sha256Hex(slotKey)
          );
          const counter = await firestoreGetDocInTransaction(
            ctx,
            counterPath,
            transaction
          );
          const count = Number(counter?.count) || 0;
          if (count > 0) {
            writes.push({
              update: {
                name: `${firestoreDatabaseRoot(ctx)}/${counterPath}`,
                fields: encodeFirestoreFields({
                  count: count - 1,
                  dayKey: slotDayKey,
                  scope: slotKey.slice(0, 200),
                  updatedAt: new Date(nowSeconds * 1000),
                  expireAt: counterExpireAt(slotDayKey, nowSeconds),
                }),
              },
              updateMask: {
                fieldPaths: ["count", "dayKey", "scope", "updatedAt", "expireAt"],
              },
            });
            releasedSlot = true;
          }
        }
      }
      await firestoreCommit(ctx, writes, transaction);
      return { ended: true, deleted: true, releasedSlot, doc };
    } catch (err) {
      await firestoreRollbackBestEffort(ctx, transaction);
      // ABORTED (409) = a concurrent end/claim touched a doc read here;
      // re-read and retry. Anything else is an infra failure.
      if ((err?.status === 409 || err?.grpcStatus === "ABORTED") && attempt < 2) {
        continue;
      }
      throw err;
    }
  }
  throw new Error("Firestore live-session end kept conflicting");
}

// Hard 4-hour lock: a session's expireAt lease is min(now + 24h lease,
// createdAt + 4h). Legacy docs without createdAt get stamped with
// createdAt=now at their next marking (liveSessionMarkFields), so they
// gain at most one final 4-hour window instead of breaking mid-stream or
// extending forever.
function liveSessionExpireAtSeconds(doc, nowSeconds) {
  const lease = nowSeconds + LIVE_SESSION_DOC_TTL_SECONDS;
  const createdAtSeconds = firestoreTimestampSeconds(doc?.createdAt);
  if (createdAtSeconds !== null) {
    return Math.min(lease, createdAtSeconds + LIVE_SESSION_MAX_DURATION_SECONDS);
  }
  return Math.min(lease, nowSeconds + LIVE_SESSION_MAX_DURATION_SECONDS);
}

function liveSessionMarkFields(doc, fields, nowSeconds) {
  return {
    ...fields,
    ...(firestoreTimestampSeconds(doc?.createdAt) === null
      ? { createdAt: new Date(nowSeconds * 1000) }
      : {}),
    expireAt: new Date(liveSessionExpireAtSeconds(doc, nowSeconds) * 1000),
  };
}

// Mids the Worker itself registered for a session (comma-joined on the
// ownership doc at publish/subscribe success), so close/kick/sweep can
// shut the SFU tracks down without trusting client-supplied mids.
function liveSessionStoredTrackMids(doc) {
  const raw = [doc?.subscribedMids, doc?.publishedMids]
    .filter((value) => typeof value === "string" && value)
    .join(",");
  return [...new Set(raw.split(","))]
    .filter((mid) => SAFE_MID_PATTERN.test(mid))
    .slice(0, 8);
}

// One SFU tracks/close; 404 (session already gone) counts as closed.
// Returns { ok, status } and never throws: callers keep the ownership
// doc/slot claimed when ok is false so a later retry can finish the job.
async function closeLiveSfuTracks(sfuConfig, fetchFn, targetSessionId, mids) {
  if (!mids || mids.length === 0) return { ok: true, status: 0 };
  if (!sfuConfig) return { ok: false, status: 0 };
  try {
    const result = await callSfuApi(
      sfuConfig,
      fetchFn,
      "PUT",
      `/sessions/${encodeURIComponent(targetSessionId)}/tracks/close`,
      { tracks: mids.map((mid) => ({ mid })), force: true }
    );
    if (result.ok || result.status === 404) return { ok: true, status: 0 };
    console.warn(`SFU upstream HTTP ${result.status} on live tracks/close`);
    return { ok: false, status: result.status };
  } catch (err) {
    console.warn(`SFU upstream unreachable on live tracks/close: ${err.message}`);
    return { ok: false, status: 0 };
  }
}

async function cleanupExpiredWorkerDocs(
  ctx,
  nowSeconds,
  collectionId,
  batchSize = EXPIRED_CLEANUP_BATCH_SIZE,
  { env = {}, fetchFn = null } = {}
) {
  if (!ctx || !EXPIRED_WORKER_DOC_COLLECTIONS.includes(collectionId)) return 0;
  const limit = Math.max(
    1,
    Math.min(
      Math.floor(batchSize) || 1,
      collectionId === WORKER_LIVE_SESSIONS_COLLECTION
        ? EXPIRED_LIVE_SESSION_CLEANUP_BATCH_SIZE
        : 100
    )
  );
  const expired = await firestoreRunQuery(
    ctx,
    collectionId,
    [["expireAt", new Date(nowSeconds * 1000), "LESS_THAN"]],
    limit,
    "expireAt"
  );
  // Delete only names the query returned from this exact collection
  // (defence in depth: a malformed/unexpected name is skipped, never
  // deleted), and only direct children of it.
  const marker = `/documents/${collectionId}/`;
  const names = expired
    .map((doc) => doc.name)
    .filter((name) => {
      const at = name.indexOf(marker);
      return at >= 0 && !name.slice(at + marker.length).includes("/");
    });
  if (names.length === 0) return 0;
  if (collectionId === WORKER_LIVE_SESSIONS_COLLECTION) {
    // Abandoned / 4-hour-expired LIVE sessions: FIRST close the SFU tracks
    // (stored published/subscribed mids, host and viewer alike) so media
    // actually stops, then end the session through the atomic
    // delete+slot-release, rechecking lease expiry on the transactional
    // re-read. Deleting the doc alone would leak a viewer's slot AND leave
    // tracks flowing past the 4-hour lock. If the SFU close fails (or SFU
    // is unconfigured while tracks exist) the doc and slot stay claimed so
    // the next sweep retries; only a successful close (or nothing to
    // close) lets the doc go. One session failing does not block the rest.
    // Limitation: this sweep is probabilistic (~1 in 25 durable caps
    // claims, throttled, rotating collections — no Cron Trigger), so an
    // expired session's tracks close on the next sweep that reaches this
    // collection, not at the exact 4-hour mark.
    const sfuConfig = getSfuConfig(env);
    let deleted = 0;
    for (const name of names) {
      const sessionId = name.slice(name.indexOf(marker) + marker.length);
      try {
        // Fresh read: close exactly the mids still registered, and only
        // while the lease is still expired (an expired doc cannot be
        // refreshed — publish/subscribe/renegotiate reject it — so this
        // cannot race a legitimate renewal).
        const doc = await firestoreGetDoc(
          ctx,
          `${WORKER_LIVE_SESSIONS_COLLECTION}/${sessionId}`
        );
        if (!doc) continue;
        const expireAtSeconds = firestoreTimestampSeconds(doc.expireAt);
        if (expireAtSeconds === null || expireAtSeconds >= nowSeconds) continue;
        const mids = liveSessionStoredTrackMids(doc);
        if (mids.length > 0) {
          const closed = await closeLiveSfuTracks(
            sfuConfig,
            fetchFn || ctx.fetchFn,
            sessionId,
            mids
          );
          if (!closed.ok) {
            console.warn(
              "Expired LIVE session sweep: SFU track close failed, keeping doc for retry"
            );
            continue;
          }
        }
        const result = await deleteLiveSessionAndReleaseViewerSlot(
          ctx,
          sessionId,
          nowSeconds,
          { requireExpired: true }
        );
        if (result.deleted) deleted += 1;
      } catch (err) {
        console.warn(`Expired LIVE session sweep failed: ${err.message}`);
      }
    }
    return deleted;
  }
  await firestoreCommit(
    ctx,
    names.map((name) => ({ delete: name }))
  );
  return names.length;
}

// Parses a Firestore timestampValue (ISO string after decoding) to epoch
// seconds, or null. Client-written timestamps are serverTimestamp() in the
// app, so they are trustworthy for recency checks.
function firestoreTimestampSeconds(value) {
  if (typeof value !== "string" || !value) return null;
  const ms = Date.parse(value);
  return Number.isFinite(ms) ? Math.floor(ms / 1000) : null;
}

function isRecentEvent(value, nowSeconds, maxAgeSeconds) {
  const ts = firestoreTimestampSeconds(value);
  if (ts === null) return false;
  // Small future allowance for clock skew between Firestore and the Worker.
  return ts <= nowSeconds + 120 && nowSeconds - ts <= maxAgeSeconds;
}

// Notification preview derived from the real message doc itself, mirroring
// the app's lastMessageText derivation (ChatAndCallRepository.sendMessage)
// without trusting the conversation's lastMessageText, which any
// participant could rewrite without sending a message.
function messageDocPreview(fields) {
  const text = typeof fields.text === "string" ? fields.text.trim() : "";
  if (text.startsWith("[TJ_VIDEO]|")) {
    const parts = text.split("|");
    // [TJ_VIDEO]|hd|durationMs|thumb|url|caption
    if (parts.length >= 5 && String(parts[4] || "").startsWith("https://")) {
      const caption = parts.slice(5).join("|").trim();
      const hdLabel = parts[1] === "1" ? " [HD]" : "";
      return caption ? `🎥${hdLabel} ${caption}` : `🎥${hdLabel} Video`;
    }
  }
  if (fields.messageType === "image") return text ? `📷 ${text}` : "📷 Photo";
  if (fields.messageType === "voice_note") {
    const secs = Number(fields.durationSec) || 0;
    return `🎤 Voice Note (${secs}s)`;
  }
  return text;
}

// Verifies the REAL event behind a push against Firestore and derives the
// server-side dedupe key (one event -> one push per recipient). Client ids
// are hints only; every branch re-reads the event document. Mutates req to
// fill derived ids. Returns { allowed, callType?, preview?, dedupeKey?,
// fanoutFollowers? }.
async function verifyPushEvent(ctx, req, senderUid, nowSeconds) {
  const { type, recipientUid } = req;

  if (type === "message") {
    // Candidates: the exact conversation (client id or deterministic DM ids)
    // plus any shared conversation where the sender spoke last (group chats,
    // where the client sends no conversationId). A candidate only counts
    // with a real recent message doc from the sender inside it; the
    // preview is derived from that message doc.
    const candidateIds = new Set(
      req.conversationId
        ? [req.conversationId]
        : [`dm_${senderUid}_${recipientUid}`, `dm_${recipientUid}_${senderUid}`]
    );
    const candidates = [];
    for (const id of candidateIds) {
      const convo = await firestoreGetDoc(ctx, `conversations/${id}`);
      if (convo) candidates.push({ id, fields: convo });
    }
    if (!req.conversationId) {
      const shared = await firestoreRunQuery(
        ctx,
        "conversations",
        [["participantUids", senderUid, "ARRAY_CONTAINS"]],
        20
      );
      for (const doc of shared) {
        if (!candidateIds.has(doc.id)) candidates.push(doc);
      }
    }
    let best = null;
    for (const candidate of candidates) {
      const fields = candidate.fields;
      const participants = Array.isArray(fields.participantUids)
        ? fields.participantUids
        : [];
      if (!participants.includes(senderUid) || !participants.includes(recipientUid)) {
        continue;
      }
      if (fields.lastMessageSenderId !== senderUid) continue;
      if (
        !isRecentEvent(fields.lastMessageAt, nowSeconds, PUSH_MESSAGE_EVENT_MAX_AGE_SECONDS)
      ) {
        continue;
      }
      // The conversation's lastMessage* alone is not proof: a participant
      // can rewrite it without sending anything. Require a real recent
      // message doc from this sender in this conversation (call_log
      // excluded: the app never pushes for call logs), and derive the
      // preview from that doc, never from lastMessageText.
      const recentMessages = await firestoreListDocs(
        ctx,
        `conversations/${candidate.id}/messages`,
        5,
        "createdAt desc"
      );
      const message = recentMessages.find(
        (doc) =>
          doc.fields.senderId === senderUid &&
          doc.fields.messageType !== "call_log" &&
          Array.isArray(doc.fields.participantUids) &&
          doc.fields.participantUids.includes(recipientUid) &&
          isRecentEvent(
            doc.fields.createdAt,
            nowSeconds,
            PUSH_MESSAGE_EVENT_MAX_AGE_SECONDS
          )
      );
      if (!message) continue;
      const ts = firestoreTimestampSeconds(message.fields.createdAt);
      if (!best || ts > best.ts) best = { ...candidate, ts, message };
    }
    if (!best) return { allowed: false };
    req.conversationId = best.id;
    return {
      allowed: true,
      preview: sanitizePushText(
        messageDocPreview(best.message.fields),
        PUSH_PREVIEW_MAX_CHARS
      ),
      // One push per real message doc per recipient: rewriting
      // lastMessageAt cannot mint a fresh dedupe key.
      dedupeKey: `message:${best.id}:${recipientUid}:${best.message.id}`,
      // Canonical on-device dedup key: identical to the in-app
      // notification doc id (n_message_<messageId>) so FCM, the realtime
      // listener and the in-app stream can never double-alert.
      clientDedupKey: `n_message_${best.message.id}`,
      eventId: best.message.id,
      conversationTitle: sanitizePushText(best.fields.title, 80),
      isGroup: best.fields.groupChat === true,
    };
  }

  if (type === "call") {
    // Recency: only a call created in the last 2 minutes can push. A stale
    // "ringing" doc (caller app died before the timeout write) must not be
    // replayable as a fresh incoming-call push hours later.
    const isFreshRingingCall = (fields) =>
      fields?.callerId === senderUid &&
      fields?.calleeId === recipientUid &&
      fields?.status === "ringing" &&
      isRecentEvent(fields.createdAt, nowSeconds, PUSH_CALL_EVENT_MAX_AGE_SECONDS);
    if (req.callId) {
      const call = await firestoreGetDoc(ctx, `calls/${req.callId}`);
      const allowed = isFreshRingingCall(call);
      return {
        allowed,
        callType: call?.callType === "video" ? "video" : "voice",
        dedupeKey: allowed ? `call:${req.callId}:${recipientUid}` : null,
        clientDedupKey: `n_call_${req.callId}`,
        eventId: req.callId,
      };
    }
    // No callId from client: find the currently ringing call sender->recipient.
    const ringing = await firestoreRunQuery(
      ctx,
      "calls",
      [
        ["callerId", senderUid],
        ["calleeId", recipientUid],
        ["status", "ringing"],
      ],
      5
    );
    const fresh = ringing.find((doc) => isFreshRingingCall(doc.fields));
    if (!fresh) return { allowed: false };
    req.callId = fresh.id;
    return {
      allowed: true,
      callType: fresh.fields.callType === "video" ? "video" : "voice",
      dedupeKey: `call:${req.callId}:${recipientUid}`,
      clientDedupKey: `n_call_${req.callId}`,
      eventId: req.callId,
    };
  }

  if (type === "friend_request" || type === "friend_accepted") {
    // friendshipId is participantUids[0] + "_" + participantUids[1]; order varies.
    for (const id of [`${senderUid}_${recipientUid}`, `${recipientUid}_${senderUid}`]) {
      const doc = await firestoreGetDoc(ctx, `friendships/${id}`);
      if (!doc) continue;
      const eventAt = doc.updatedAt || doc.createdAt;
      const recent =
        !eventAt ||
        isRecentEvent(eventAt, nowSeconds, PUSH_RELATIONSHIP_EVENT_MAX_AGE_SECONDS);
      if (type === "friend_request") {
        const allowed =
          doc.requesterId === senderUid &&
          doc.recipientId === recipientUid &&
          doc.status === "pending" &&
          recent;
        return {
          allowed,
          dedupeKey: allowed ? `friend_request:${id}` : null, // waqt nahi: delete+recreate spam band, claim 30 din expire
          clientDedupKey: `n_friend_request_${[senderUid, recipientUid].sort().join("_")}`,
          eventId: [senderUid, recipientUid].sort().join("_"),
        };
      }
      const allowed =
        doc.recipientId === senderUid &&
        doc.requesterId === recipientUid &&
        doc.status === "accepted" &&
        recent;
      return {
        allowed,
        dedupeKey: allowed ? `friend_accepted:${id}` : null,
        clientDedupKey: `n_friend_accepted_${[senderUid, recipientUid].sort().join("_")}`,
        eventId: [senderUid, recipientUid].sort().join("_"),
      };
    }
    return { allowed: false };
  }

  if (type === "follow") {
    const doc = await firestoreGetDoc(ctx, `follows/${senderUid}_${recipientUid}`);
    const allowed =
      doc?.followerId === senderUid &&
      doc?.followingId === recipientUid &&
      (!doc.createdAt ||
        isRecentEvent(doc.createdAt, nowSeconds, PUSH_RELATIONSHIP_EVENT_MAX_AGE_SECONDS));
    return {
      allowed,
      // createdAt key mein nahi: unfollow+refollow par dobara push spam band.
      dedupeKey: allowed ? `follow:${senderUid}:${recipientUid}` : null,
      clientDedupKey: `evt_follow_${senderUid}_${recipientUid}`,
      eventId: `${senderUid}_${recipientUid}`,
    };
  }

  if (type === "live") {
    // Resolve the host's currently-live stream (exact id if client sent one).
    // Recency: only a stream started in the last hour can push, so a stale
    // "live" doc (host app died before ending it) cannot be replayed as a
    // fresh "started a live stream" push days later. The push fires at
    // go-live time, well inside the window.
    const isFreshLiveStream = (fields) =>
      fields?.hostId === senderUid &&
      fields?.status === "live" &&
      isRecentEvent(fields.createdAt, nowSeconds, PUSH_LIVE_EVENT_MAX_AGE_SECONDS);
    let streamId = req.targetId;
    let streamFields = null;
    if (streamId) {
      const stream = await firestoreGetDoc(ctx, `live_streams/${streamId}`);
      if (!isFreshLiveStream(stream)) {
        return { allowed: false };
      }
      streamFields = stream;
    } else {
      const live = await firestoreRunQuery(
        ctx,
        "live_streams",
        [
          ["hostId", senderUid],
          ["status", "live"],
        ],
        5
      );
      const fresh = live.find((doc) => isFreshLiveStream(doc.fields));
      if (!fresh) return { allowed: false };
      streamId = fresh.id;
      req.targetId = streamId;
      streamFields = fresh.fields;
    }
    // Privacy: the push audience follows the stream visibility, exactly
    // like the Firestore live_started notification lock. Private stream
    // pushes nobody; friends stream only accepted friends (a mere
    // follower must not learn it exists); public stream followers (and
    // accepted friends in single-recipient mode). Legacy stream without
    // visibility reads as public.
    const streamVisibility = ["friends", "private"].includes(streamFields?.visibility)
      ? streamFields.visibility
      : "public";
    if (streamVisibility === "private") {
      return { allowed: false };
    }
    const isAcceptedFriend = async (uid) => {
      for (const id of [`${senderUid}_${uid}`, `${uid}_${senderUid}`]) {
        const doc = await firestoreGetDoc(ctx, `friendships/${id}`);
        if (doc?.status === "accepted" &&
            Array.isArray(doc.participantUids) &&
            doc.participantUids.includes(senderUid) &&
            doc.participantUids.includes(uid)) {
          return true;
        }
      }
      return false;
    };
    if (recipientUid === senderUid) {
      // Fan-out mode (bounded; Workers free tier allows ~50 subrequests
      // per invocation and each recipient costs a private-doc read +
      // token list + FCM send). Dedupe is claimed per recipient in the
      // route: live:<streamId>:<recipientUid>. Friends stream fans out
      // to accepted friends only; public stream to followers.
      if (streamVisibility === "friends") {
        const friendships = await firestoreRunQuery(
          ctx,
          "friendships",
          [
            ["participantUids", senderUid, "ARRAY_CONTAINS"],
            ["status", "accepted"],
          ],
          PUSH_LIVE_FANOUT_MAX_FOLLOWERS
        );
        const friendUids = friendships
          .map((doc) =>
            Array.isArray(doc.fields.participantUids)
              ? doc.fields.participantUids.find((uid) => uid !== senderUid)
              : null
          )
          .filter((uid) => typeof uid === "string" && uid && uid !== senderUid);
        return { allowed: true, fanoutFollowers: [...new Set(friendUids)] };
      }
      const followers = await firestoreRunQuery(
        ctx,
        "follows",
        [["followingId", senderUid]],
        PUSH_LIVE_FANOUT_MAX_FOLLOWERS
      );
      const followerUids = followers
        .map((doc) => doc.fields.followerId)
        .filter((uid) => typeof uid === "string" && uid && uid !== senderUid);
      return { allowed: true, fanoutFollowers: followerUids };
    }
    let allowed = false;
    if (streamVisibility === "friends") {
      allowed = await isAcceptedFriend(recipientUid);
    } else {
      const follow = await firestoreGetDoc(ctx, `follows/${recipientUid}_${senderUid}`);
      allowed =
        (follow?.followerId === recipientUid && follow?.followingId === senderUid) ||
        (await isAcceptedFriend(recipientUid));
    }
    return {
      allowed,
      dedupeKey: allowed ? `live:${streamId}:${recipientUid}` : null,
      clientDedupKey: `evt_live_${streamId}_${recipientUid}`,
      eventId: streamId,
    };
  }

  if (type === "reaction") {
    // Real reaction = the sender's liked_* doc, recently written, on content
    // the recipient owns. The client sends no targetId, so scan the newest
    // liked docs per kind; an exact targetId narrows the scan.
    const kinds = req.targetKind
      ? [req.targetKind]
      : ["post", "video", "reel"];
    const likedCollection = { post: "liked_posts", video: "liked_videos", reel: "liked_reels" };
    const contentCollection = { post: "posts", video: "videos", reel: "reels" };
    let best = null;
    for (const kind of kinds) {
      const likedDocs = req.targetId
        ? [
            {
              id: req.targetId,
              fields: await firestoreGetDoc(
                ctx,
                `users/${senderUid}/${likedCollection[kind]}/${req.targetId}`
              ),
            },
          ].filter((doc) => doc.fields)
        : await firestoreListDocs(
            ctx,
            `users/${senderUid}/${likedCollection[kind]}`,
            5,
            "updatedAt desc"
          );
      for (const liked of likedDocs) {
        const eventAt = liked.fields.updatedAt || liked.fields.createdAt;
        if (!isRecentEvent(eventAt, nowSeconds, PUSH_SOCIAL_EVENT_MAX_AGE_SECONDS)) {
          continue;
        }
        const item = await firestoreGetDoc(
          ctx,
          `${contentCollection[kind]}/${liked.id}`
        );
        if (item?.authorId !== recipientUid) continue;
        const ts = firestoreTimestampSeconds(eventAt);
        if (!best || ts > best.ts) {
          best = { kind, itemId: liked.id, eventAt, ts };
        }
      }
    }
    if (!best) return { allowed: false };
    req.targetId = best.itemId;
    req.targetKind = best.kind;
    return {
      allowed: true,
      // No eventAt in the key: bumping the liked doc's updatedAt (or
      // switching hearts back and forth) cannot mint repeat pushes for
      // the same item. First reaction push per item wins.
      dedupeKey: `reaction:${senderUid}:${recipientUid}:${best.kind}:${best.itemId}`,
      clientDedupKey: `n_${
        { post: "like", video: "video_like", reel: "reel_like" }[best.kind]
      }_${best.itemId}_${senderUid}`,
      eventId: best.itemId,
    };
  }

  if (type === "comment") {
    // The app writes a deterministic in-app notification per comment
    // (users/<author>/notifications/n_<type>_<commentId>) right after the
    // comment itself. Use the newest matching notification as the finder,
    // then cross-check the actual comment doc — a forged notification alone
    // (visible in-app, and rules-tied to a real comment) is not enough.
    const commentKinds = {
      comment: "posts",
      video_comment: "videos",
      reel_comment: "reels",
    };
    const notifications = await firestoreListDocs(
      ctx,
      `users/${recipientUid}/notifications`,
      20,
      "createdAt desc"
    );
    for (const notif of notifications) {
      const fields = notif.fields;
      if (fields.senderId !== senderUid) continue;
      const collection = commentKinds[fields.type];
      if (!collection) continue;
      if (req.targetId && fields.targetId !== req.targetId) continue;
      if (
        !isRecentEvent(fields.createdAt, nowSeconds, PUSH_SOCIAL_EVENT_MAX_AGE_SECONDS)
      ) {
        continue;
      }
      const parentId = String(fields.targetId || "");
      const commentId = String(fields.eventId || "");
      if (!SAFE_TARGET_ID_PATTERN.test(parentId) || !SAFE_TARGET_ID_PATTERN.test(commentId)) {
        continue;
      }
      const comment = await firestoreGetDoc(
        ctx,
        `${collection}/${parentId}/comments/${commentId}`
      );
      if (comment?.authorId !== senderUid) continue;
      req.targetId = parentId;
      return {
        allowed: true,
        dedupeKey: `comment:${senderUid}:${recipientUid}:${commentId}`,
        clientDedupKey: `n_${fields.type}_${commentId}`,
        eventId: commentId,
      };
    }
    return { allowed: false };
  }

  return { allowed: false };
}

// Returns "blocked", "notifications_disabled", or null (allowed).
async function recipientPushGate(ctx, recipientUid, senderUid) {
  const recipientPrivate = await firestoreGetDoc(
    ctx,
    `users/${recipientUid}/private/account`
  );
  const blocked = Array.isArray(recipientPrivate?.blockedUserIds)
    ? recipientPrivate.blockedUserIds
    : [];
  if (blocked.includes(senderUid)) return "blocked";
  if (recipientPrivate?.notificationsEnabled === false) return "notifications_disabled";
  return null;
}

// Sends to the recipient's Firestore-registered devices only.
// Returns { sent, failed, devices } (devices = usable token count).
async function deliverPushToRecipient(ctx, recipientUid, data, type) {
  const tokenDocs = await firestoreListDocs(ctx, `users/${recipientUid}/fcm_tokens`, 20);
  const devices = tokenDocs
    .filter(
      (doc) =>
        doc.fields.userId === recipientUid &&
        typeof doc.fields.token === "string" &&
        doc.fields.token.length >= 10 &&
        doc.fields.token.length <= 512
    )
    .sort((a, b) =>
      String(b.fields.updatedAt || "").localeCompare(String(a.fields.updatedAt || ""))
    )
    .slice(0, PUSH_MAX_DEVICES_PER_RECIPIENT);
  let sent = 0;
  let failed = 0;
  for (const device of devices) {
    const result = await sendFcmMessage(ctx, device.fields.token, data, type);
    if (result.ok) {
      sent += 1;
    } else {
      failed += 1;
      if (result.unregistered && device.name) {
        await firestoreDeleteDocBestEffort(ctx, device.name);
      }
    }
  }
  return { sent, failed, devices: devices.length };
}

// DATA-ONLY high-priority FCM: deliberately NO notification payload, so
// Android never displays the push itself — TjMessagingService renders it
// (grouping, MessagingStyle, Reply/Mark-as-read, open-chat suppression,
// canonical dedup) in foreground, background and killed-app states alike.
// Collapse key only for calls (a stale ring must not queue up); messages
// are never collapsed, so every message arrives and groups on-device.
async function sendFcmMessage(ctx, deviceToken, data, type) {
  const android = {
    priority: "HIGH",
    ttl: type === "call" ? "60s" : "86400s",
  };
  if (type === "call" && data.callId) {
    android.collapse_key = `call_${data.callId}`.slice(0, 64);
  }
  const res = await fetchWithTimeout(
    ctx.fetchFn,
    `${FCM_API_BASE}/projects/${encodeURIComponent(ctx.projectId)}/messages:send`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${ctx.accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token: deviceToken,
          data,
          android,
        },
      }),
    },
    10000
  );
  if (res.ok) return { ok: true };
  const body = await res.json().catch(() => null);
  const status = String(body?.error?.status || "");
  return { ok: false, unregistered: res.status === 404 || status === "UNREGISTERED" };
}

// --- LIVE SFU (Cloudflare Realtime) ----------------------------------------
// The Worker is the only holder of CLOUDFLARE_SFU_APP_SECRET. Android gets
// an SFU session id + SDP answers/offers through the /live/* routes; it can
// never call the SFU API itself, choose which host session to subscribe to,
// or touch another user's session (worker_live_sessions ownership docs).

function getSfuConfig(env = {}) {
  const appId = String(env.CLOUDFLARE_SFU_APP_ID || "").trim();
  const appSecret = String(env.CLOUDFLARE_SFU_APP_SECRET || "").trim();
  if (!appId || !appSecret) return null;
  if (!/^[a-zA-Z0-9_-]{1,128}$/.test(appId)) return null;
  return { appId, appSecret };
}

function liveError(status, code, error, extra = {}) {
  return jsonResponse({ error, code, ...extra }, status);
}

function liveNotConfiguredResponse() {
  return liveError(
    503,
    "LIVE_NOT_CONFIGURED",
    "Live streaming is not configured on the server right now."
  );
}

// One SFU API call. The secret goes only in the Authorization header and is
// never logged or returned. Throws on network/timeout; HTTP errors come
// back as { ok: false, status, data } for the caller to map.
async function callSfuApi(config, fetchFn, method, pathSuffix, body = null) {
  const url = `${LIVE_SFU_API_BASE}/apps/${encodeURIComponent(config.appId)}${pathSuffix}`;
  const res = await fetchWithTimeout(
    fetchFn,
    url,
    {
      method,
      headers: {
        Authorization: `Bearer ${config.appSecret}`,
        ...(body ? { "Content-Type": "application/json" } : {}),
      },
      ...(body ? { body: JSON.stringify(body) } : {}),
    },
    10000
  );
  const data = await res.json().catch(() => null);
  return { ok: res.ok, status: res.status, data };
}

// Maps an SFU HTTP error to a client response without leaking upstream
// detail. 401/403 mean our app secret is wrong/missing and a 404 on
// session creation means the app id is wrong: both are server config, so
// the app gets 503 LIVE_NOT_CONFIGURED and falls back to chat-room live.
// A 404 on a session-scoped call means that SFU session is gone.
function sfuUpstreamErrorResponse(status, { sessionScoped = false } = {}) {
  if (status === 401 || status === 403 || (status === 404 && !sessionScoped)) {
    return liveNotConfiguredResponse();
  }
  if (status === 404 && sessionScoped) {
    return liveError(
      409,
      "LIVE_SESSION_EXPIRED",
      "This live session has expired. Please rejoin the stream."
    );
  }
  return liveError(
    502,
    "LIVE_UPSTREAM",
    "Live streaming service error. Please try again."
  );
}

// Per-track errors from a tracks/new response, sanitized for the client
// (errorCode is an SFU enum string, never secret material).
function sfuTrackErrors(data) {
  if (!Array.isArray(data?.tracks)) return [];
  const errors = [];
  for (const track of data.tracks) {
    if (!track || typeof track !== "object" || !track.errorCode) continue;
    if (typeof track.errorCode !== "string" && typeof track.errorCode !== "number") {
      continue;
    }
    errors.push({
      mid:
        typeof track.mid === "string" && SAFE_MID_PATTERN.test(track.mid)
          ? track.mid
          : "",
      trackName: LIVE_TRACK_NAMES.has(track.trackName) ? track.trackName : "",
      errorCode: String(track.errorCode)
        .replace(/[^a-zA-Z0-9_-]/g, "")
        .slice(0, 64),
    });
  }
  return errors;
}

// Tracks the SFU accepted, reduced to the contract shape { mid, trackName }.
function sfuAcceptedTracks(data) {
  if (!Array.isArray(data?.tracks)) return [];
  const accepted = [];
  for (const track of data.tracks) {
    if (!track || typeof track !== "object" || track.errorCode) continue;
    if (typeof track.mid !== "string" || !SAFE_MID_PATTERN.test(track.mid)) continue;
    if (!LIVE_TRACK_NAMES.has(track.trackName)) continue;
    accepted.push({ mid: track.mid, trackName: track.trackName });
  }
  return accepted;
}

// Kul declared bitrate (bps): har m= section mein b=AS (kbps) aur
// b=TIAS (bps) mein se bara wala, sections ka jama. Session-level
// (pehle m= se pehle) b= bhi gina jata hai (conservative). Koi b=
// na ho to 0 — asal app SDP aam tor par b= nahi lagata, woh baseline
// wazan (1 unit) par chalta hai.
export function declaredSdpBitrateBps(sdp) {
  if (typeof sdp !== "string") return 0;
  let total = 0;
  let sectionMax = 0;
  for (const rawLine of sdp.split(/\r\n|\n|\r/)) {
    const line = rawLine.trim();
    if (line.startsWith("m=")) {
      total += sectionMax;
      sectionMax = 0;
      continue;
    }
    const match = /^b=(AS|TIAS):(\d{1,10})$/.exec(line);
    if (!match) continue;
    const value = Number(match[2]);
    if (!Number.isSafeInteger(value)) continue;
    const bps = match[1] === "AS" ? value * 1000 : value;
    if (bps > sectionMax) sectionMax = bps;
  }
  return total + sectionMax;
}

// Budget wazan: baseline tak 1 unit, us se zyada declared par 2.
export function liveBudgetWeight(declaredBps) {
  if (!declaredBps || declaredBps <= LIVE_BASELINE_BITRATE_BPS) return 1;
  return Math.ceil(declaredBps / LIVE_BASELINE_BITRATE_BPS);
}

function isValidSdp(sdp) {
  return typeof sdp === "string" && sdp.length >= 10 && sdp.length <= 60000;
}

function isValidSessionDescription(value, expectedType) {
  return (
    value &&
    typeof value === "object" &&
    value.type === expectedType &&
    isValidSdp(value.sdp)
  );
}

export function createWorkerHandler({
  fetchFn = fetch,
  verifyToken = null,
  nowSecondsFn = () => Math.floor(Date.now() / 1000),
  imagePollIntervalMs = AI_IMAGE_POLL_INTERVAL_MS,
  imagePollDeadlineMs = AI_IMAGE_POLL_DEADLINE_MS,
  // The Android client fires /push/send at tap time, often before its own
  // Firestore write lands; verification retries after these waits.
  pushVerifyDelaysMs = [300, 700, 1500],
  // Injectable for tests; production uses Math.random (see
  // EXPIRED_CLEANUP_PROBABILITY).
  expiredCleanupRandomFn = Math.random,
} = {}) {
  const getKeyForKid = createJwksResolver(fetchFn);
  const uidRateLimits = new Map();
  const ipRateLimits = new Map();
  // In-memory fallbacks for the durable Firestore counters/dedupe.
  const aiDailyLimits = new Map();
  const aiImageDailyLimits = new Map();
  const geminiDailyLimits = new Map();
  const imageSignDailyLimits = new Map();
  const videoSignDailyLimits = new Map();
  const pushDailyLimits = new Map();
  const signGrantsMemory = new Map(); // grantKey -> attempts today
  const pushEventIds = new Set(); // dedupe keys claimed in this isolate
  const turnDailyLimits = new Map();
  const cloudinaryDeleteDailyLimits = new Map();
  const voiceSignDailyLimits = new Map();
  const liveDailyLimits = new Map(); // LIVE session/budget cap fallback
  const accountTrustCache = new Map(); // uid -> trusted-until epoch seconds
  const googleOAuthCache = { accessToken: null, clientEmail: null, expiresAtSeconds: 0 };
  // Expired-doc sweep throttle state (per isolate).
  let expiredCleanupInFlight = false;
  let expiredCleanupLastAttemptSeconds = 0;
  let expiredCleanupCollectionIndex = 0;

  // Best-effort background sweep of expired Worker-only docs, scheduled
  // from durable caps claims (the moment a usable service-account ctx is
  // already in hand — no extra OAuth fetch, and no ctx means no service
  // account, so it silently skips). Throttled by probability + min interval
  // + one-in-flight, one rotating collection per sweep, and run under
  // waitUntil so no route waits on it. Failures only log; the next sweep
  // retries whatever is left.
  const maybeScheduleExpiredCleanup = (ctx, nowSeconds, executionCtx, env = {}) => {
    if (!ctx || expiredCleanupInFlight) return;
    if (nowSeconds - expiredCleanupLastAttemptSeconds < EXPIRED_CLEANUP_MIN_INTERVAL_SECONDS) {
      return;
    }
    if (expiredCleanupRandomFn() >= EXPIRED_CLEANUP_PROBABILITY) return;
    expiredCleanupLastAttemptSeconds = nowSeconds;
    expiredCleanupInFlight = true;
    const collectionId =
      EXPIRED_WORKER_DOC_COLLECTIONS[
        expiredCleanupCollectionIndex % EXPIRED_WORKER_DOC_COLLECTIONS.length
      ];
    expiredCleanupCollectionIndex += 1;
    const sweep = (async () => {
      try {
        await cleanupExpiredWorkerDocs(ctx, nowSeconds, collectionId, undefined, {
          env,
          fetchFn,
        });
        await sweepOversizeVoiceAssets(env, fetchFn, nowSeconds).catch(() => 0);
      } catch (err) {
        console.warn(`Expired-doc cleanup (${collectionId}) skipped: ${err?.message || err}`);
      } finally {
        expiredCleanupInFlight = false;
      }
    })();
    try {
      // Cloudflare keeps the isolate alive for waitUntil work after the
      // response; without it (tests / older runtime) the sweep still runs
      // fire-and-forget and simply may not finish — next sweep retries.
      executionCtx?.waitUntil?.(sweep);
    } catch {
      // waitUntil unavailable/closed: sweep above is already running.
    }
  };

  return async function fetchHandler(request, env = {}, executionCtx = null) {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method.toUpperCase();

    if ((path === "/" || path === "/healthz") && method === "GET") {
      // No configuration/provider disclosure on the unauthenticated probe.
      return jsonResponse({ ok: true });
    }

    const isProtectedRoute =
      path === "/turn-credentials" ||
      path === "/cloudinary/sign-upload" ||
      path === "/cloudinary/delete" ||
      path === "/ai/chat" ||
      path === "/ai/image" ||
      path === "/ai/gemini-claim" ||
      path === "/push/send" ||
      path === "/feedback" ||
      LIVE_PATHS.has(path);
    if (isProtectedRoute) {
      // Only Cloudflare's own header is trusted for the per-IP limit:
      // x-forwarded-for is client-supplied and rotating it would evade the
      // limit (or frame another address). Cloudflare always sets
      // cf-connecting-ip in production; absent it, all callers share one
      // conservative "unknown" bucket.
      const clientIp = request.headers.get("cf-connecting-ip") || "unknown";
      const ipRetryAfter = checkRateLimit(
        ipRateLimits,
        clientIp,
        RATE_LIMIT_PER_IP_PER_MINUTE,
        Date.now()
      );
      if (ipRetryAfter > 0) return rateLimitedResponse(ipRetryAfter);
    }

    const uidRetryAfter = (uid, route) =>
      checkRateLimit(
        uidRateLimits,
        `${route}:${uid}`,
        RATE_LIMIT_PER_UID_PER_MINUTE,
        Date.now()
      );

    // Every durable caps claim is a chance to schedule the expired-doc
    // sweep in the background (see maybeScheduleExpiredCleanup).
    const enforceCaps = (args) =>
      enforceDailyCaps({
        ...args,
        onDurableClaim: (ctx) =>
          maybeScheduleExpiredCleanup(ctx, args.nowSeconds, executionCtx, args.env),
      });

    // Give back a caps claim when the guarded upstream call failed, so
    // an outage does not burn the user's/global daily quota.
    const releaseCaps = async ({ caps, dayKey, durable, memoryStore }) => {
      try {
        if (durable) {
          const nowSeconds = nowSecondsFn();
          const ctx = await getFirestoreCtxOrNull(env, fetchFn, googleOAuthCache, nowSeconds);
          if (ctx) await releaseDailyCapsDurable(ctx, { caps, dayKey, nowSeconds });
        } else {
          for (const cap of caps) {
            releaseDailyUse(memoryStore, cap.key, dayKey, cap.amount || 1);
          }
        }
      } catch (err) {
        console.warn(`Cap release unavailable: ${err.message}`);
      }
    };

    // S10: quota routes only. Returns a 403 response, or null when trusted.
    const requireTrustedAccount = async (decoded) => {
      const trusted = await accountIsTrusted({
        decoded,
        env,
        fetchFn,
        googleOAuthCache,
        nowSeconds: nowSecondsFn(),
        trustCache: accountTrustCache,
      });
      return trusted ? null : accountNotTrustedResponse();
    };

    if (path === "/turn-credentials" && (method === "GET" || method === "POST")) {
      try {
        const decoded = await authenticateRequest(request, env, { verifyToken, getKeyForKid, nowSecondsFn });
        const retryAfter = uidRetryAfter(decoded.uid, "turn");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if (await bindingRateLimited(env, "TURN_RATE_LIMITER", `turn:${decoded.uid}`)) return rateLimitedResponse(60);

        // S10: fresh/unverified accounts get no TURN credentials at all
        // (the client falls back to STUN-only), and even trusted accounts
        // have a durable per-user + global daily credential cap on top of
        // the minute limit, so credentials cannot be farmed or shared at
        // scale. The client caches credentials for their TTL, so real
        // callers stay far below the cap.
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;

        if (activeProviderName(env) === "unconfigured") {
          return jsonResponse(
            {
              error:
                "Call relay service is not configured right now. Please try again later.",
            },
            503
          );
        }

        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const capResult = await enforceCaps({
          env,
          fetchFn,
          googleOAuthCache,
          nowSeconds,
          dayKey,
          caps: [
            {
              key: `turn-user:${decoded.uid}`,
              limit: parsePositiveIntEnv(
                env.TURN_DAILY_LIMIT_PER_USER,
                TURN_DAILY_LIMIT_PER_USER,
                TURN_DAILY_LIMIT_PER_USER
              ),
            },
            {
              key: "turn-global",
              limit: parsePositiveIntEnv(
                env.TURN_DAILY_LIMIT_GLOBAL,
                TURN_DAILY_LIMIT_GLOBAL,
                TURN_DAILY_LIMIT_GLOBAL
              ),
            },
          ],
          memoryStore: turnDailyLimits,
          memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (capResult.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!capResult.allowed) {
          return jsonResponse(
            {
              error: "Daily call relay limit reached. Please try again tomorrow.",
              code: "TURN_DAILY_LIMIT",
            },
            429
          );
        }

        const payload = await fetchCloudflareTurnIceServers(env, fetchFn);
        if (!payload) {
          await releaseCaps({
            caps: [
              { key: `turn-user:${decoded.uid}` },
              { key: "turn-global" },
            ],
            dayKey, durable: capResult.durable, memoryStore: turnDailyLimits,
          });
          return jsonResponse(
            {
              error:
                "Call relay service is not configured right now. Please try again later.",
            },
            503
          );
        }

        return jsonResponse({ ...payload, remainingToday: capResult.remaining }, 200);
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        return jsonResponse(
          { error: "Failed to issue ephemeral TURN credentials" },
          500
        );
      }
    }

    if (path === "/cloudinary/sign-upload" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = uidRetryAfter(decoded.uid, "cloudinary-sign");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);

        // S10: fresh/unverified accounts cannot spend upload quota.
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;

        const creds = getCloudinaryCredentials(env);
        if (!creds) {
          return jsonResponse(
            {
              error:
                "Upload service is not configured right now. Please try again later.",
            },
            503
          );
        }

        const body = await readJsonBodySafe(request);
        if (!body) {
          return jsonResponse({ error: "Invalid JSON request body." }, 400);
        }

        // purpose distinguishes standalone images from the legacy video flow.
        // Absent/"video" keeps the exact old behaviour (video + thumbnail).
        // The Android photo client sends {imageId, resourceType:"image"}
        // without purpose, so infer image when imageId is present and no
        // videoId is.
        const purpose = String(
          body.purpose ||
            (body.voiceId && !body.videoId && !body.imageId
              ? "voice"
              : body.imageId && !body.videoId
                ? "image"
                : "video")
        )
          .trim()
          .toLowerCase();
        if (purpose !== "video" && purpose !== "image" && purpose !== "voice") {
          return jsonResponse(
            { error: "purpose must be 'video', 'image', or 'voice'." },
            400
          );
        }

        if (purpose === "voice") {
          // Chat voice notes: signed direct upload to Cloudinary under
          // tj_chatt/voice/<uid>/<voiceId> (resource_type "video", which is
          // how Cloudinary stores audio). Same locks as every sign route:
          // declared size required + capped, signed allowed_formats audio
          // lock, per-user + global durable daily caps, same-day retry of
          // one voiceId counts once.
          const voiceId = String(body.voiceId || "").trim();
          if (!SAFE_ID_PATTERN.test(voiceId)) {
            return jsonResponse({ error: "Invalid or missing voiceId." }, 400);
          }
          const voiceResourceType = String(body.resourceType || "video")
            .trim()
            .toLowerCase();
          if (voiceResourceType !== "video") {
            return jsonResponse(
              { error: "resourceType must be 'video' for purpose 'voice'." },
              400
            );
          }
          let format = null;
          if (body.format !== undefined && body.format !== null && body.format !== "") {
            format = String(body.format).trim().toLowerCase().replace(/^\./, "");
            if (!VOICE_ALLOWED_FORMATS.includes(format)) {
              return jsonResponse(
                { error: `format must be one of: ${VOICE_ALLOWED_FORMATS.join(", ")}.` },
                400
              );
            }
          }
          if (
            typeof body.fileSizeBytes !== "number" ||
            !Number.isSafeInteger(body.fileSizeBytes) ||
            body.fileSizeBytes <= 0
          ) {
            return jsonResponse(
              { error: "fileSizeBytes (positive integer) is required for voice uploads." },
              400
            );
          }
          if (body.fileSizeBytes > MAX_VOICE_BYTES) {
            return jsonResponse(
              { error: "Declared fileSizeBytes exceeds the 512 KB voice note limit." },
              413
            );
          }

          const nowSeconds = nowSecondsFn();
          const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
          const capResult = await enforceCaps({
            env,
            fetchFn,
            googleOAuthCache,
            nowSeconds,
            dayKey,
            caps: [
              {
                key: `voice-sign-user:${decoded.uid}`,
                limit: parsePositiveIntEnv(
                  env.VOICE_SIGN_DAILY_LIMIT_PER_USER,
                  VOICE_SIGN_DAILY_LIMIT_PER_USER,
                  VOICE_SIGN_DAILY_LIMIT_PER_USER
                ),
              },
              {
                key: "voice-sign-global",
                limit: parsePositiveIntEnv(
                  env.VOICE_SIGN_DAILY_LIMIT_GLOBAL,
                  VOICE_SIGN_DAILY_LIMIT_GLOBAL,
                  VOICE_SIGN_DAILY_LIMIT_GLOBAL
                ),
              },
            ],
            grantKey: `voice-sign:${decoded.uid}:${voiceId}`,
            memoryStore: voiceSignDailyLimits,
            memoryGrants: signGrantsMemory,
          requireDurable: true,
          });
          if (capResult.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!capResult.allowed) {
            return jsonResponse(
              {
                error: "Daily voice note limit reached. Please try again tomorrow.",
                code: "VOICE_SIGN_DAILY_LIMIT",
              },
              429
            );
          }

          const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
          // Unique per grant attempt + short signature window: reusing
          // this signature cannot overwrite a later attempt's note, and
          // it expires minutes after issue instead of living an hour.
          const publicId = cloudinaryAttemptPublicId(
            `tj_chatt/voice/${safeUid}/${voiceId}`,
            capResult.grantAttempts
          );
          const timestamp = cloudinarySignTimestamp(
            nowSeconds,
            CLOUDINARY_SMALL_SIGNATURE_WINDOW_SECONDS
          );
          const allowedFormats = VOICE_ALLOWED_FORMATS.join(",");
          const signature = await signCloudinaryParams(
            {
              allowed_formats: allowedFormats,
              overwrite: "true",
              public_id: publicId,
              timestamp: String(timestamp),
            },
            creds.apiSecret
          );

          return jsonResponse(
            {
              cloudName: creds.cloudName,
              apiKey: creds.apiKey,
              timestamp,
              signature,
              publicId,
              resourceType: "video",
              purpose: "voice",
              voiceId,
              overwrite: true,
              // Client MUST echo allowed_formats in the multipart upload or
              // Cloudinary rejects the signature.
              allowedFormats,
              format,
              uploadUrl: `https://api.cloudinary.com/v1_1/${encodeURIComponent(
                creds.cloudName
              )}/video/upload`,
              maxVoiceBytes: MAX_VOICE_BYTES,
              remainingToday: capResult.remaining,
              sizeLimitEnforcedByWorker: false,
            },
            200
          );
        }

        if (purpose === "image") {
          const imageId = String(body.imageId || "").trim();
          if (!SAFE_ID_PATTERN.test(imageId)) {
            return jsonResponse({ error: "Invalid or missing imageId." }, 400);
          }
          const imageResourceType = String(body.resourceType || "image").trim().toLowerCase();
          if (imageResourceType !== "image") {
            return jsonResponse(
              { error: "resourceType must be 'image' for purpose 'image'." },
              400
            );
          }
          // No client-chosen folder/publicId: the path is derived from the
          // verified uid only. Declared format is validated and the signed
          // allowed_formats parameter makes Cloudinary enforce it server-side.
          let format = null;
          if (body.format !== undefined && body.format !== null && body.format !== "") {
            format = String(body.format).trim().toLowerCase().replace(/^\./, "");
            if (!IMAGE_ALLOWED_FORMATS.includes(format)) {
              return jsonResponse(
                { error: `format must be one of: ${IMAGE_ALLOWED_FORMATS.join(", ")}.` },
                400
              );
            }
          }
          // Declared size is REQUIRED for images and capped at 10 MB. This is
          // a pre-check of the declared value only (direct uploads bypass the
          // Worker); Cloudinary's own limits remain the byte backstop.
          if (
            typeof body.fileSizeBytes !== "number" ||
            !Number.isSafeInteger(body.fileSizeBytes) ||
            body.fileSizeBytes <= 0
          ) {
            return jsonResponse(
              { error: "fileSizeBytes (positive integer) is required for image uploads." },
              400
            );
          }
          if (body.fileSizeBytes > CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES) {
            return jsonResponse(
              { error: "Declared fileSizeBytes exceeds the 10 MB image limit." },
              413
            );
          }

          const nowSeconds = nowSecondsFn();
          const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
          const perUserLimit = parsePositiveIntEnv(
            env.IMAGE_SIGN_DAILY_LIMIT_PER_USER,
            IMAGE_SIGN_DAILY_LIMIT_PER_USER,
            IMAGE_SIGN_DAILY_LIMIT_PER_USER
          );
          const globalLimit = parsePositiveIntEnv(
            env.IMAGE_SIGN_DAILY_LIMIT_GLOBAL,
            IMAGE_SIGN_DAILY_LIMIT_GLOBAL,
            IMAGE_SIGN_DAILY_LIMIT_GLOBAL
          );
          const capResult = await enforceCaps({
            env,
            fetchFn,
            googleOAuthCache,
            nowSeconds,
            dayKey,
            caps: [
              { key: `image-sign-user:${decoded.uid}`, limit: perUserLimit },
              { key: "image-sign-global", limit: globalLimit },
            ],
            // Same-day retry of one imageId counts once so flaky-network
            // retries stay free; each attempt signs a unique public_id.
            grantKey: `image-sign:${decoded.uid}:${imageId}`,
            memoryStore: imageSignDailyLimits,
            memoryGrants: signGrantsMemory,
          requireDurable: true,
          });
          if (capResult.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!capResult.allowed) {
            return jsonResponse(
              {
                error: "Daily image upload limit reached. Please try again tomorrow.",
                code: "IMAGE_SIGN_DAILY_LIMIT",
              },
              429
            );
          }

          const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
          const publicId = cloudinaryAttemptPublicId(
            `tj_chatt/images/${safeUid}/${imageId}`,
            capResult.grantAttempts
          );
          const timestamp = cloudinarySignTimestamp(
            nowSeconds,
            CLOUDINARY_SMALL_SIGNATURE_WINDOW_SECONDS
          );
          const allowedFormats = IMAGE_ALLOWED_FORMATS.join(",");
          const signature = await signCloudinaryParams(
            {
              allowed_formats: allowedFormats,
              overwrite: "true",
              public_id: publicId,
              timestamp: String(timestamp),
            },
            creds.apiSecret
          );

          return jsonResponse(
            {
              cloudName: creds.cloudName,
              apiKey: creds.apiKey,
              timestamp,
              signature,
              publicId,
              resourceType: "image",
              purpose: "image",
              imageId,
              overwrite: true,
              // Client MUST echo allowed_formats in the multipart upload or
              // Cloudinary rejects the signature.
              allowedFormats,
              format,
              uploadUrl: `https://api.cloudinary.com/v1_1/${encodeURIComponent(
                creds.cloudName
              )}/image/upload`,
              maxImageBytes: CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES,
              remainingToday: capResult.remaining,
              sizeLimitEnforcedByWorker: false,
            },
            200
          );
        }

        const videoId = String(body.videoId || "").trim();
        const resourceType = String(body.resourceType || "video").trim().toLowerCase();
        if (!SAFE_ID_PATTERN.test(videoId)) {
          return jsonResponse({ error: "Invalid or missing videoId." }, 400);
        }
        if (resourceType !== "video" && resourceType !== "image") {
          return jsonResponse(
            { error: "resourceType must be 'video' or 'image'." },
            400
          );
        }

        const isThumbnail = resourceType === "image";
        const advisoryLimitBytes = isThumbnail
          ? MAX_THUMBNAIL_BYTES
          : CLOUDINARY_FREE_ADVISORY_MAX_VIDEO_BYTES;
        const formatAllowlist = isThumbnail ? IMAGE_ALLOWED_FORMATS : VIDEO_ALLOWED_FORMATS;

        // Declared format, when sent, must be on the allowlist; the signed
        // allowed_formats below makes Cloudinary enforce it server-side
        // either way (a video grant can no longer upload arbitrary files).
        let format = null;
        if (body.format !== undefined && body.format !== null && body.format !== "") {
          format = String(body.format).trim().toLowerCase().replace(/^\./, "");
          if (!formatAllowlist.includes(format)) {
            return jsonResponse(
              { error: `format must be one of: ${formatAllowlist.join(", ")}.` },
              400
            );
          }
        }

        // Declared size is REQUIRED (every Android caller sends it) and
        // capped. Direct uploads bypass the Worker, so this pre-checks the
        // declared value only; the daily sign caps below bound how many
        // max-size uploads can start even if a declared size lies.
        if (
          typeof body.fileSizeBytes !== "number" ||
          !Number.isSafeInteger(body.fileSizeBytes) ||
          body.fileSizeBytes <= 0
        ) {
          return jsonResponse(
            { error: "fileSizeBytes (positive integer) is required for video uploads." },
            400
          );
        }
        if (body.fileSizeBytes > advisoryLimitBytes) {
          const limitLabel = isThumbnail ? "2 MB" : "100 MB";
          const kindLabel = isThumbnail ? "thumbnail" : "video";
          return jsonResponse(
            {
              error: `Declared fileSizeBytes exceeds the ${limitLabel} ${kindLabel} limit.`,
            },
            413
          );
        }

        // Per-user + global daily sign caps (durable Firestore counters).
        // Without this, one account could start a fresh 100 MB upload every
        // few seconds and fill the free Cloudinary account for everyone.
        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const perUserLimit = parsePositiveIntEnv(
          isThumbnail
            ? env.THUMBNAIL_SIGN_DAILY_LIMIT_PER_USER
            : env.VIDEO_SIGN_DAILY_LIMIT_PER_USER,
          isThumbnail
            ? THUMBNAIL_SIGN_DAILY_LIMIT_PER_USER
            : VIDEO_SIGN_DAILY_LIMIT_PER_USER,
          isThumbnail
            ? THUMBNAIL_SIGN_DAILY_LIMIT_PER_USER
            : VIDEO_SIGN_DAILY_LIMIT_PER_USER
        );
        const globalLimit = parsePositiveIntEnv(
          isThumbnail
            ? env.THUMBNAIL_SIGN_DAILY_LIMIT_GLOBAL
            : env.VIDEO_SIGN_DAILY_LIMIT_GLOBAL,
          isThumbnail
            ? THUMBNAIL_SIGN_DAILY_LIMIT_GLOBAL
            : VIDEO_SIGN_DAILY_LIMIT_GLOBAL,
          isThumbnail
            ? THUMBNAIL_SIGN_DAILY_LIMIT_GLOBAL
            : VIDEO_SIGN_DAILY_LIMIT_GLOBAL
        );
        const leaf = isThumbnail ? "thumbnail" : "video";
        const capResult = await enforceCaps({
          env,
          fetchFn,
          googleOAuthCache,
          nowSeconds,
          dayKey,
          caps: [
            { key: `${leaf}-sign-user:${decoded.uid}`, limit: perUserLimit },
            { key: `${leaf}-sign-global`, limit: globalLimit },
          ],
          // Same-day retry of one videoId+leaf counts once, so upload
          // retries stay free; each attempt signs a unique public_id.
          grantKey: `${leaf}-sign:${decoded.uid}:${videoId}`,
          memoryStore: videoSignDailyLimits,
          memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (capResult.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!capResult.allowed) {
          return jsonResponse(
            {
              error: isThumbnail
                ? "Daily thumbnail upload limit reached. Please try again tomorrow."
                : "Daily video upload limit reached. Please try again tomorrow.",
              code: isThumbnail
                ? "THUMBNAIL_SIGN_DAILY_LIMIT"
                : "VIDEO_SIGN_DAILY_LIMIT",
            },
            429
          );
        }

        const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
        const publicId = cloudinaryAttemptPublicId(
          `tj_chatt/videos/${safeUid}/${videoId}/${leaf}`,
          capResult.grantAttempts
        );
        // Video gets the longer window: a 100 MB upload on a slow phone
        // connection must still finish inside the signature's validity.
        const timestamp = cloudinarySignTimestamp(
          nowSeconds,
          isThumbnail
            ? CLOUDINARY_SMALL_SIGNATURE_WINDOW_SECONDS
            : CLOUDINARY_VIDEO_SIGNATURE_WINDOW_SECONDS
        );
        const allowedFormats = formatAllowlist.join(",");
        const signature = await signCloudinaryParams(
          {
            allowed_formats: allowedFormats,
            overwrite: "true",
            public_id: publicId,
            timestamp: String(timestamp),
          },
          creds.apiSecret
        );

        return jsonResponse(
          {
            cloudName: creds.cloudName,
            apiKey: creds.apiKey,
            timestamp,
            signature,
            publicId,
            resourceType,
            overwrite: true,
            // Client MUST echo allowed_formats in the multipart upload or
            // Cloudinary rejects the signature (current Android client does).
            allowedFormats,
            format,
            uploadUrl: `https://api.cloudinary.com/v1_1/${encodeURIComponent(
              creds.cloudName
            )}/${resourceType}/upload`,
            maxVideoBytes: CLOUDINARY_FREE_ADVISORY_MAX_VIDEO_BYTES,
            maxImageBytes: CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES,
            maxThumbnailBytes: MAX_THUMBNAIL_BYTES,
            remainingToday: capResult.remaining,
            sizeLimitEnforcedByWorker: false,
          },
          200
        );
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        return jsonResponse(
          { error: "Failed to issue Cloudinary upload signature" },
          500
        );
      }
    }

    if (path === "/cloudinary/delete" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;
        const retryAfter = uidRetryAfter(decoded.uid, "cloudinary-delete");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);

        const creds = getCloudinaryCredentials(env);
        if (!creds) {
          return jsonResponse(
            {
              error:
                "Upload service is not configured right now. Please try again later.",
            },
            503
          );
        }

        const body = await readJsonBodySafe(request);
        if (!body) {
          return jsonResponse({ error: "Invalid JSON request body." }, 400);
        }

        // purpose:"image" deletes only the caller's own standalone image
        // (path derived from verified uid + validated imageId, never a
        // client-supplied publicId). Absent/"video" = legacy behaviour.
        const purpose = String(
          body.purpose ||
            (body.voiceId && !body.videoId && !body.imageId
              ? "voice"
              : body.imageId && !body.videoId
                ? "image"
                : "video")
        )
          .trim()
          .toLowerCase();
        if (purpose !== "video" && purpose !== "image" && purpose !== "voice") {
          return jsonResponse(
            { error: "purpose must be 'video', 'image', or 'voice'." },
            400
          );
        }
        // Validate first and build the delete plan, so an invalid
        // request never burns the daily cap below. Every path is
        // derived from the verified uid + a validated id, never from a
        // client-supplied publicId.
        const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
        const deleteTargets = [];
        if (purpose === "voice") {
          const voiceId = String(body.voiceId || "").trim();
          if (!SAFE_DELETE_ID_PATTERN.test(voiceId)) {
            return jsonResponse({ error: "Invalid or missing voiceId." }, 400);
          }
          // Base id + per-attempt variants: the uploaded note lives at
          // voiceId__a<attempt>, and the app may send either form.
          deleteTargets.push({
            key: "voice",
            basePublicId: `tj_chatt/voice/${safeUid}/${voiceId}`,
            resourceType: "video",
          });
        } else if (purpose === "image") {
          const imageId = String(body.imageId || "").trim();
          if (!SAFE_DELETE_ID_PATTERN.test(imageId)) {
            return jsonResponse({ error: "Invalid or missing imageId." }, 400);
          }
          deleteTargets.push({
            key: "image",
            basePublicId: `tj_chatt/images/${safeUid}/${imageId}`,
            resourceType: "image",
          });
        } else {
          const videoId = String(body.videoId || "").trim();
          const resourceType = String(body.resourceType || "both").trim().toLowerCase();
          if (!SAFE_DELETE_ID_PATTERN.test(videoId)) {
            return jsonResponse({ error: "Invalid or missing videoId." }, 400);
          }
          if (
            resourceType !== "video" &&
            resourceType !== "image" &&
            resourceType !== "both"
          ) {
            return jsonResponse(
              { error: "resourceType must be 'video', 'image', or 'both'." },
              400
            );
          }
          if (resourceType === "video" || resourceType === "both") {
            deleteTargets.push({
              key: "video",
              basePublicId: `tj_chatt/videos/${safeUid}/${videoId}/video`,
              resourceType: "video",
            });
          }
          if (resourceType === "image" || resourceType === "both") {
            deleteTargets.push({
              key: "thumbnail",
              basePublicId: `tj_chatt/videos/${safeUid}/${videoId}/thumbnail`,
              resourceType: "image",
            });
          }
        }

        // Daily cap (durable): one request is up to 8 upstream destroy
        // calls, so fake-id loops must stop at 429 instead of burning
        // Cloudinary quota all day. Real cleanup stays far below this.
        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const deleteCaps = [
          {
            key: `cloudinary-delete-user:${decoded.uid}`,
            limit: parsePositiveIntEnv(
              env.CLOUDINARY_DELETE_DAILY_LIMIT_PER_USER,
              CLOUDINARY_DELETE_DAILY_LIMIT_PER_USER,
              CLOUDINARY_DELETE_DAILY_LIMIT_PER_USER
            ),
          },
          {
            key: "cloudinary-delete-global",
            limit: parsePositiveIntEnv(
              env.CLOUDINARY_DELETE_DAILY_LIMIT_GLOBAL,
              CLOUDINARY_DELETE_DAILY_LIMIT_GLOBAL,
              CLOUDINARY_DELETE_DAILY_LIMIT_GLOBAL
            ),
          },
        ];
        const capResult = await enforceCaps({
          env,
          fetchFn,
          googleOAuthCache,
          nowSeconds,
          dayKey,
          caps: deleteCaps,
          memoryStore: cloudinaryDeleteDailyLimits,
          memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (capResult.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!capResult.allowed) {
          return jsonResponse(
            {
              error: "Daily delete limit reached. Please try again tomorrow.",
              code: "CLOUDINARY_DELETE_DAILY_LIMIT",
            },
            429
          );
        }

        const timestamp = nowSeconds;
        const results = {};
        try {
          for (const target of deleteTargets) {
            results[target.key] = await destroyCloudinaryAssetVariants({
              ...creds,
              basePublicId: target.basePublicId,
              resourceType: target.resourceType,
              timestamp,
              fetchFn,
            });
          }
        } catch (err) {
          // Refund sirf network/5xx par: 429 (upstream rate limit) par
          // cap wapas nahi, warna loop quota kha kar bhi refund leta rahega.
          const st = err?.statusCode;
          if (!st || st >= 500) await releaseCaps({
            caps: deleteCaps.map((cap) => ({ key: cap.key })),
            dayKey,
            durable: capResult.durable,
            memoryStore: cloudinaryDeleteDailyLimits,
          });
          throw err;
        }

        return jsonResponse({ ok: true, results }, 200);
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        return jsonResponse(
          { error: "Failed to delete Cloudinary video assets" },
          500
        );
      }
    }


    if (path === "/ai/chat" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = checkRateLimit(
          uidRateLimits,
          `ai:${decoded.uid}`,
          10,
          Date.now()
        );
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if (await bindingRateLimited(env, "AI_RATE_LIMITER", `ai:${decoded.uid}`)) return rateLimitedResponse(60);

        // S10: fresh/unverified accounts cannot spend AI quota.
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;

        const hasXkiro = Boolean(String(env.XKIRO_API_KEY || "").trim());
        const hasWorkersAi = Boolean(env.AI && typeof env.AI.run === "function");
        if (!hasXkiro && !hasWorkersAi) {
          return jsonResponse(
            {
              error:
                "TJ AI service is not configured right now. Please try again later.",
              code: "AI_NOT_CONFIGURED",
            },
            503
          );
        }

        const body = await readJsonBodySafe(request, MAX_AI_JSON_BODY_BYTES);
        const messages = validateAiMessages(body);
        if (!messages) {
          return jsonResponse({ error: "Invalid messages.", code: "AI_BAD_REQUEST" }, 400);
        }

        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        // Weighted caps (estimated kilo-tokens, see aiChatWeightUnits):
        // env limits are units too and are hard-capped so a config value
        // cannot reopen the xKiro free-quota drain.
        const perUserLimit = parsePositiveIntEnv(
          env.AI_DAILY_LIMIT_PER_USER,
          AI_DAILY_LIMIT_PER_USER_UNITS,
          AI_DAILY_LIMIT_PER_USER_UNITS
        );
        const globalLimit = parsePositiveIntEnv(
          env.AI_DAILY_LIMIT_GLOBAL,
          AI_DAILY_LIMIT_GLOBAL_UNITS,
          AI_DAILY_LIMIT_GLOBAL_UNITS
        );
        const weight = aiChatWeightUnits(messages);
        // Atomic durable caps: both counters move together or neither does,
        // and a new isolate cannot reset them.
        const userCheck = await enforceCaps({
          env,
          fetchFn,
          googleOAuthCache,
          nowSeconds,
          dayKey,
          caps: [
            { key: `ai-user:${decoded.uid}`, limit: perUserLimit, amount: weight },
            { key: "ai-global", limit: globalLimit, amount: weight },
          ],
          memoryStore: aiDailyLimits,
          memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (userCheck.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!userCheck.allowed) {
          return jsonResponse(
            { error: "Daily AI limit reached. Please try again tomorrow.", code: "AI_DAILY_LIMIT" },
            429
          );
        }

        let result = null;
        let xkiroError = null;
        if (hasXkiro) {
          try {
            result = await callXkiroChat(env, fetchFn, messages);
          } catch (err) {
            xkiroError = err;
          }
        }
        if (!result) {
          // xKiro quota/upstream down (or not configured): Workers AI
          // backup answers instead, under the same caps already
          // claimed above. If the backup also fails, the original
          // xKiro error wins so quota stays a friendly 429.
          let workersError = null;
          try {
            result = await callWorkersAiChat(env, messages);
          } catch (e) {
            workersError = e;
            result = null;
          }
          if (!result) {
            // Refund sirf jab koi upstream generation dispatch hi nahi
            // hui; warna fail/empty loop quota kha kar refund leta rahega.
            if (!xkiroError?.capConsumed && !workersError?.capConsumed) await releaseCaps({
              caps: [
                { key: `ai-user:${decoded.uid}`, amount: weight },
                { key: "ai-global", amount: weight },
              ],
              dayKey, durable: userCheck.durable, memoryStore: aiDailyLimits,
            });
            throw xkiroError || new Error("AI unavailable");
          }
        }
        return jsonResponse(
          { reply: result.reply, model: result.model, remainingToday: userCheck.remaining },
          200
        );
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        if (err?.statusCode === 429) {
          return jsonResponse(
            { error: "TJ AI quota is busy right now. Please retry later.", code: "AI_QUOTA" },
            429
          );
        }
        return jsonResponse(
          { error: "TJ AI could not reply right now. Please retry.", code: "AI_UPSTREAM" },
          502
        );
      }
    }

    if (path === "/ai/image" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = checkRateLimit(
          uidRateLimits,
          `ai-image:${decoded.uid}`,
          10,
          Date.now()
        );
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if (await bindingRateLimited(env, "AI_RATE_LIMITER", `ai-image:${decoded.uid}`)) return rateLimitedResponse(60);

        // S10: fresh/unverified accounts cannot spend AI image quota.
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;

        if (!String(env.XKIRO_API_KEY || "").trim()) {
          return jsonResponse(
            {
              error:
                "TJ AI service is not configured right now. Please try again later.",
              code: "AI_NOT_CONFIGURED",
            },
            503
          );
        }

        const body = await readJsonBodySafe(request, MAX_AI_JSON_BODY_BYTES);
        const prompt = validateAiImagePrompt(body);
        if (!prompt) {
          return jsonResponse(
            { error: "Image prompt is missing or too long.", code: "AI_BAD_REQUEST" },
            400
          );
        }

        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        // Atomic durable caps: the global 18/day stays inside xKiro's 20
        // free images/day across ALL isolates, not per isolate.
        const userCheck = await enforceCaps({
          env,
          fetchFn,
          googleOAuthCache,
          nowSeconds,
          dayKey,
          caps: [
            { key: `ai-image-user:${decoded.uid}`, limit: AI_IMAGE_DAILY_LIMIT_PER_USER },
            { key: "ai-image-global", limit: AI_IMAGE_DAILY_LIMIT_GLOBAL },
          ],
          memoryStore: aiImageDailyLimits,
          memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (userCheck.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!userCheck.allowed) {
          return jsonResponse(
            {
              error: "Aaj ki free images khatam ho gayi hain. Kal dobara try karo.",
              code: "AI_IMAGE_DAILY_LIMIT",
            },
            429
          );
        }

        let result;
        try {
          result = await callXkiroImage(env, fetchFn, prompt, {
            pollIntervalMs: imagePollIntervalMs,
            pollDeadlineMs: imagePollDeadlineMs,
          });
        } catch (err) {
          // Job submit ho chuka ho to cap wapas nahi (allowance kharch).
          if (!err?.capConsumed) {
            await releaseCaps({
              caps: [
                { key: `ai-image-user:${decoded.uid}` },
                { key: "ai-image-global" },
              ],
              dayKey, durable: userCheck.durable, memoryStore: aiImageDailyLimits,
            });
          }
          throw err;
        }
        return jsonResponse(
          { imageUrl: result.imageUrl, model: result.model, remainingToday: userCheck.remaining },
          200
        );
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        if (err?.code === "AI_IMAGE_FREE_LIMIT" || err?.statusCode === 429) {
          return jsonResponse(
            {
              error: "Aaj ki free images khatam ho gayi hain. Kal dobara try karo.",
              code: "AI_IMAGE_DAILY_LIMIT",
            },
            429
          );
        }
        if (err?.code === "AI_IMAGE_TIMEOUT") {
          return jsonResponse(
            {
              error: "Image banne mein zyada time lag gaya. Thodi dair baad dobara try karo.",
              code: "AI_IMAGE_TIMEOUT",
            },
            504
          );
        }
        return jsonResponse(
          { error: "Image nahi ban saki. Dobara try karo.", code: "AI_IMAGE_UPSTREAM" },
          502
        );
      }
    }


    if (path === "/ai/gemini-claim" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken, getKeyForKid, nowSecondsFn,
        });
        const retryAfter = checkRateLimit(uidRateLimits, `ai-gemini:${decoded.uid}`, 30, Date.now());
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if (await bindingRateLimited(env, "AI_RATE_LIMITER", `ai-gemini:${decoded.uid}`)) return rateLimitedResponse(60);
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;
        const body = await readJsonBodySafe(request, MAX_AI_JSON_BODY_BYTES);
        const kind = body?.kind;
        if (kind !== "doc" && kind !== "live" && kind !== "chat") {
          return jsonResponse({ error: "Invalid kind.", code: "AI_BAD_REQUEST" }, 400);
        }
        // Doc weight by size (units of ~100KB, floor 5, max 20); live = 1 session.
        // Floor 5: sizeKb jhoot chhota likhne ka faida band (Abdul quota faisla note).
        const sizeKb = Math.max(0, Math.min(12288, Number(body?.sizeKb) || 0));
        // sizeKb client batata hai: doc par 0/ghayab size ka matlab sab se
        // bara weight (20), warna bara doc 1 unit mein nikal jata tha.
        // Imaandar app asal size bhejta hai, usay koi farq nahi.
        const amount =
          kind === "doc"
            ? sizeKb > 0
              ? Math.max(5, Math.min(20, Math.ceil(sizeKb / 100)))
              : 20
            : 1;
        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const caps = kind === "chat"
          ? [
              { key: `gemini-chat-user:${decoded.uid}`, limit: 20, amount: 1 },
              { key: "gemini-chat-global", limit: 350, amount: 1 },
            ]
          : kind === "doc"
          ? [
              { key: `gemini-doc-user:${decoded.uid}`, limit: 40, amount },
              { key: "gemini-doc-global", limit: 400, amount },
            ]
          : [
              { key: `gemini-live-user:${decoded.uid}`, limit: 10, amount },
              { key: "gemini-live-global", limit: 100, amount },
            ];
        const check = await enforceCaps({
          env, fetchFn, googleOAuthCache, nowSeconds, dayKey, caps,
          memoryStore: geminiDailyLimits, memoryGrants: signGrantsMemory,
          requireDurable: true,
        });
        if (check.storeUnavailable) return quotaStoreUnavailableResponse();
        if (!check.allowed) {
          return jsonResponse(
            { error: "Aaj ki TJ AI limit poori ho gayi hai. Kal dobara try karo.", code: "AI_GEMINI_DAILY_LIMIT" },
            429
          );
        }
        return jsonResponse({ ok: true, remainingToday: check.remaining }, 200);
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse({ error: "Unauthorized: invalid or expired Firebase token" }, 401);
        }
        return jsonResponse({ error: "TJ AI claim failed.", code: "AI_UPSTREAM" }, 502);
      }
    }

    if (path === "/feedback" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = checkRateLimit(
          uidRateLimits,
          `feedback:${decoded.uid}`,
          10,
          Date.now()
        );
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);

        const body = await readJsonBodySafe(request);
        const feedbackId = typeof body?.feedbackId === "string" ? body.feedbackId : "";
        const category = typeof body?.category === "string" ? body.category : "";
        if (
          !/^[a-zA-Z0-9_-]{1,128}$/.test(feedbackId) ||
          !FEEDBACK_CATEGORIES.has(category)
        ) {
          return jsonResponse({ error: "Invalid feedback.", code: "FEEDBACK_BAD_REQUEST" }, 400);
        }

        // The Firestore doc is the source of truth (rules cap it at
        // 5/day/user); this route only pings Abdul. Verify the real
        // doc belongs to the caller so nobody can fake pings, and
        // never put feedback text in the push.
        const nowSeconds = nowSecondsFn();
        const ctx = await getFirestoreCtxOrNull(env, fetchFn, googleOAuthCache, nowSeconds);
        if (!ctx) return jsonResponse({ ok: true, notified: false }, 200);
        const doc = await firestoreGetDoc(ctx, `feedback/${feedbackId}`);
        if (!doc || doc.authorId !== decoded.uid || doc.category !== category) {
          return jsonResponse({ error: "Feedback not found.", code: "FEEDBACK_NOT_FOUND" }, 404);
        }
        // Replay lock: only a fresh doc may ping. An old feedbackId
        // resent later (the audit's spam route) never pings again.
        if (!isRecentEvent(doc.createdAt, nowSeconds, FEEDBACK_PING_MAX_AGE_SECONDS)) {
          return jsonResponse({ ok: true, notified: false }, 200);
        }

        // Admin uid: explicit env wins; otherwise resolve Abdul's
        // account by the admin email in his private account doc
        // (service-account read, never client-supplied). Fail closed
        // on ambiguity: the private doc carries no email_verified, so
        // if two accounts ever claim the admin email the ping goes
        // nowhere rather than to a possible impostor.
        let adminUid = String(env.FEEDBACK_ADMIN_UID || "").trim();
        if (!adminUid) {
          const rows = await firestoreRunQuery(
            ctx,
            "private",
            [["email", FEEDBACK_ADMIN_EMAIL]],
            2,
            null,
            true
          );
          const candidates = new Set();
          for (const row of rows) {
            const parts = row.name.split("/");
            const usersIdx = parts.indexOf("users");
            if (usersIdx >= 0 && parts[usersIdx + 1]) {
              candidates.add(parts[usersIdx + 1]);
            }
          }
          if (candidates.size !== 1) {
            return jsonResponse({ ok: true, notified: false }, 200);
          }
          adminUid = [...candidates][0];
        }
        if (!adminUid || adminUid === decoded.uid) {
          return jsonResponse({ ok: true, notified: false }, 200);
        }
        const gate = await recipientPushGate(ctx, adminUid, decoded.uid);
        if (gate) return jsonResponse({ ok: true, notified: false }, 200);

        // One feedback doc -> at most one ping, claimed durably before
        // sending (same create-if-absent claim as /push/send), with an
        // in-memory fast path/fallback per isolate.
        const dedupeKey = `feedback:${feedbackId}:${adminUid}`;
        let claimPath = null;
        if (pushEventIds.has(dedupeKey)) {
          return jsonResponse({ ok: true, notified: false }, 200);
        }
        try {
          const claim = await claimPushEventDurable(ctx, dedupeKey, nowSeconds);
          if (!claim.claimed) {
            return jsonResponse({ ok: true, notified: false }, 200);
          }
          claimPath = claim.path;
        } catch (err) {
          console.warn(`Durable feedback dedupe unavailable: ${err.message}`);
        }
        if (pushEventIds.size > 10000) pushEventIds.clear();
        pushEventIds.add(dedupeKey);
        const releaseClaim = async () => {
          pushEventIds.delete(dedupeKey);
          await releasePushEventClaim(ctx, claimPath);
        };

        // Daily ping caps, claimed atomically (durable counters; memory
        // fallback only in dev/test — in production a failed durable claim
        // skips the ping instead of multiplying caps per isolate, see
        // dailyCapsFailClosed). Released when nothing was actually
        // delivered so a tokenless admin does not burn the sender's
        // quota; the dedupe claim is released too so a later retry can
        // still ping once.
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const caps = [
          {
            key: `feedback-ping-sender:${decoded.uid}`,
            limit: FEEDBACK_PING_DAILY_LIMIT_PER_SENDER,
          },
          { key: "feedback-ping-global", limit: FEEDBACK_PING_DAILY_LIMIT_GLOBAL },
        ];
        let capsDurable = true;
        try {
          const result = await claimDailyCapsDurable(ctx, {
            caps,
            dayKey,
            nowSeconds,
          });
          if (!result.allowed) {
            await releaseClaim();
            return jsonResponse({ ok: true, notified: false }, 200);
          }
        } catch (err) {
          console.warn(`Durable feedback cap claim unavailable: ${err.message}`);
          if (dailyCapsFailClosed(env)) {
            // Feedback doc is already saved; only the ping is skipped.
            // Release the dedupe claim so a retry after Firestore recovers
            // can still ping once.
            await releaseClaim();
            return jsonResponse({ ok: true, notified: false }, 200);
          }
          capsDurable = false;
          if (
            caps.some((c) => dailyLimitReached(pushDailyLimits, c.key, c.limit, dayKey, 1))
          ) {
            await releaseClaim();
            return jsonResponse({ ok: true, notified: false }, 200);
          }
          for (const cap of caps) recordDailyUse(pushDailyLimits, cap.key, dayKey, 1);
        }
        const releaseCaps = async () => {
          if (!capsDurable) {
            for (const cap of caps) releaseDailyUse(pushDailyLimits, cap.key, dayKey, 1);
            return;
          }
          try {
            await releaseDailyCapsDurable(ctx, { caps, dayKey, nowSeconds });
          } catch (err) {
            console.warn(`Durable feedback cap release unavailable: ${err.message}`);
          }
        };

        let delivered;
        try {
          delivered = await deliverPushToRecipient(
            ctx,
            adminUid,
            {
              type: "feedback",
              title: "TJ CHATT Feedback",
              body: `Naya ${category} feedback aaya hai`,
              feedbackId,
              senderUid: decoded.uid,
            },
            "feedback"
          );
        } catch (err) {
          await releaseCaps();
          await releaseClaim();
          throw err;
        }
        if (!(delivered.sent > 0)) {
          await releaseCaps();
          await releaseClaim();
        }
        return jsonResponse({ ok: true, notified: delivered.sent > 0 }, 200);
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        // Push is best-effort; feedback itself is already stored.
        return jsonResponse({ ok: true, notified: false }, 200);
      }
    }

    if (path === "/push/send" && method === "POST") {
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = checkRateLimit(
          uidRateLimits,
          `push:${decoded.uid}`,
          PUSH_PER_MINUTE_PER_SENDER,
          Date.now()
        );
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if (await bindingRateLimited(env, "PUSH_RATE_LIMITER", `push:${decoded.uid}`)) return rateLimitedResponse(60);

        const body = await readJsonBodySafe(request);
        const req = validatePushRequest(body, decoded.uid);
        if (req.error) {
          return jsonResponse({ error: req.error, code: "PUSH_BAD_REQUEST" }, 400);
        }

        // Missing/invalid service-account secret: 501, app falls back silently.
        const serviceAccount = parseServiceAccount(env);
        if (!serviceAccount) {
          return jsonResponse(
            {
              error:
                "Push service is not configured right now.",
              code: "PUSH_NOT_CONFIGURED",
            },
            501
          );
        }

        const nowSeconds = nowSecondsFn();
        const dayKey = new Date(nowSeconds * 1000).toISOString().slice(0, 10);
        const isLiveFanout = req.type === "live" && req.recipientUid === decoded.uid;

        // Durable daily caps, namespaced so they never collide with the
        // AI/upload counters in the same collection.
        const caps = [
          {
            key: `push-sender:${decoded.uid}`,
            limit: parsePositiveIntEnv(
              env.PUSH_DAILY_LIMIT_PER_SENDER,
              PUSH_DAILY_LIMIT_PER_SENDER,
              PUSH_DAILY_LIMIT_PER_SENDER
            ),
          },
          {
            key: `push-recipient:${req.recipientUid}`,
            limit: parsePositiveIntEnv(
              env.PUSH_DAILY_LIMIT_PER_RECIPIENT,
              PUSH_DAILY_LIMIT_PER_RECIPIENT,
              PUSH_DAILY_LIMIT_PER_RECIPIENT
            ),
          },
          {
            key: `push-pair:${decoded.uid}->${req.recipientUid}`,
            limit: PUSH_DAILY_LIMIT_PER_PAIR,
          },
          { key: "push-global", limit: PUSH_DAILY_LIMIT_GLOBAL },
        ];
        const activeCaps = isLiveFanout
          ? caps.filter(
              (c) => c.key.startsWith("push-sender:") || c.key === "push-global"
            )
          : caps;

        const accessToken = await getGoogleAccessToken(
          serviceAccount,
          fetchFn,
          googleOAuthCache,
          nowSeconds
        );
        const ctx = {
          fetchFn,
          accessToken,
          projectId: serviceAccount.projectId,
          databaseId:
            String(env.FIRESTORE_DATABASE_ID || DEFAULT_FIRESTORE_DATABASE_ID).trim() ||
            DEFAULT_FIRESTORE_DATABASE_ID,
        };

        // Daily caps are CLAIMED atomically before sending (one Firestore
        // transaction increments every counter or none), never pre-checked
        // and recorded after: concurrent pushes racing the last slot
        // cannot all pass. A claim is released when nothing was actually
        // delivered (no tokens / every FCM send failed / delivery threw),
        // so an undeliverable recipient does not burn the sender's quota.
        // Security: in production a failed durable claim fails closed
        // (unavailable -> generic 503, nothing sent, no cap consumed);
        // the per-isolate memory fallback would multiply the global cap
        // by isolate count, so it exists only for dev/test (see
        // dailyCapsFailClosed), where it checks + records with no await
        // in between, atomic within this isolate.
        const claimCaps = async (capList) => {
          try {
            const result = await claimDailyCapsDurable(ctx, {
              caps: capList,
              dayKey,
              nowSeconds: nowSecondsFn(),
            });
            maybeScheduleExpiredCleanup(ctx, nowSecondsFn(), executionCtx, env);
            return { allowed: result.allowed, durable: true };
          } catch (err) {
            console.warn(`Durable push-cap claim unavailable: ${err.message}`);
            if (dailyCapsFailClosed(env)) {
              return { allowed: false, durable: false, unavailable: true };
            }
            if (
              capList.some((c) =>
                dailyLimitReached(pushDailyLimits, c.key, c.limit, dayKey, c.amount || 1)
              )
            ) {
              return { allowed: false, durable: false };
            }
            for (const cap of capList) {
              recordDailyUse(pushDailyLimits, cap.key, dayKey, cap.amount || 1);
            }
            return { allowed: true, durable: false };
          }
        };
        const releaseCaps = async (capList, claimInfo) => {
          if (!claimInfo?.allowed) return;
          if (!claimInfo.durable) {
            for (const cap of capList) {
              releaseDailyUse(pushDailyLimits, cap.key, dayKey, cap.amount || 1);
            }
            return;
          }
          try {
            await releaseDailyCapsDurable(ctx, {
              caps: capList,
              dayKey,
              nowSeconds: nowSecondsFn(),
            });
          } catch (err) {
            // Conservative: the count stays claimed rather than risk
            // minting quota back on a release we cannot confirm.
            console.warn(`Durable push-cap release unavailable: ${err.message}`);
          }
        };
        // Recipient block list + notification setting (server-side read).
        // Live fan-out checks each follower individually below.
        if (!isLiveFanout) {
          const gate = await recipientPushGate(ctx, req.recipientUid, decoded.uid);
          if (gate === "blocked") {
            return jsonResponse(
              { error: "Push not allowed for this recipient.", code: "PUSH_NOT_ALLOWED" },
              403
            );
          }
          if (gate === "notifications_disabled") {
            return jsonResponse(
              { ok: true, sent: 0, skipped: "notifications_disabled" },
              200
            );
          }
        }

        // Verify the real event. The client fires at tap time, often before
        // its Firestore write lands, so retry with short waits before
        // denying. A fake/repeat push finds no fresh event and is denied.
        let event = await verifyPushEvent(ctx, req, decoded.uid, nowSecondsFn());
        for (const delayMs of pushVerifyDelaysMs) {
          if (event.allowed) break;
          if (delayMs > 0) {
            await new Promise((resolve) => setTimeout(resolve, delayMs));
          }
          event = await verifyPushEvent(ctx, req, decoded.uid, nowSecondsFn());
        }
        if (!event.allowed) {
          return jsonResponse(
            { error: "Push not allowed for this recipient.", code: "PUSH_NOT_ALLOWED" },
            403
          );
        }

        // One event -> one push per recipient, claimed durably before
        // sending (create-if-absent), released if nothing was deliverable.
        // In-memory set is the fast path + fallback if Firestore errors.
        const claimEvent = async (dedupeKey) => {
          if (pushEventIds.has(dedupeKey)) return { claimed: false, path: null };
          try {
            const result = await claimPushEventDurable(ctx, dedupeKey, nowSecondsFn());
            if (result.claimed) {
              if (pushEventIds.size > 10000) pushEventIds.clear();
              pushEventIds.add(dedupeKey);
            }
            return result;
          } catch (err) {
            console.warn(`Durable push dedupe unavailable: ${err.message}`);
            if (pushEventIds.size > 10000) pushEventIds.clear();
            pushEventIds.add(dedupeKey);
            return { claimed: true, path: null };
          }
        };
        const releaseEvent = async (dedupeKey, path) => {
          pushEventIds.delete(dedupeKey);
          await releasePushEventClaim(ctx, path);
        };

        // Sender display name: public profile (server-side), else token claim.
        const senderProfile = await firestoreGetDoc(ctx, `public_profiles/${decoded.uid}`);
        const senderName =
          sanitizePushText(senderProfile?.displayName, 60) || decoded.name || "TJ CHATT";
        const template = buildPushTemplate(req.type, senderName, {
          // Preview comes from the verified Firestore event, never the client.
          preview: event.preview || "",
          callType: event.callType,
        });
        const baseData = {
          type: req.type,
          title: template.title,
          body: template.body,
          senderId: decoded.uid,
          senderName,
          senderAvatarUrl: sanitizePushAvatarUrl(senderProfile?.avatarUrl),
          targetId: req.targetId || req.conversationId || req.callId || decoded.uid,
          conversationId: req.conversationId || "",
          conversationTitle: event.conversationTitle || "",
          isGroup: event.isGroup ? "true" : "false",
          callId: req.callId || "",
          callType: event.callType || "",
          // One canonical dedup key per real event, shared with the
          // in-app notification doc id — see verifyPushEvent.
          dedupKey: event.clientDedupKey || "",
          eventId: event.eventId || "",
          sentAt: String(Date.now()),
        };

        if (isLiveFanout) {
          const followers = event.fanoutFollowers || [];
          if (followers.length === 0) {
            return jsonResponse({ ok: true, sent: 0, skipped: "no_followers" }, 200);
          }
          let sent = 0;
          let failed = 0;
          let recipients = 0;
          let duplicates = 0;
          let capped = 0;
          let capUnavailable = 0;
          for (const followerUid of followers) {
            // Sender + global caps claim once PER RECIPIENT (amount =
            // recipients in total), together with that follower's pair +
            // recipient caps, in one atomic claim before delivering.
            const followerCaps = [
              ...activeCaps,
              {
                key: `push-pair:${decoded.uid}->${followerUid}`,
                limit: PUSH_DAILY_LIMIT_PER_PAIR,
              },
              {
                key: `push-recipient:${followerUid}`,
                limit: caps[1].limit,
              },
            ];
            if ((await recipientPushGate(ctx, followerUid, decoded.uid)) !== null) continue;
            const dedupeKey = `live:${req.targetId}:${followerUid}`;
            const claim = await claimEvent(dedupeKey);
            if (!claim.claimed) {
              duplicates += 1;
              continue;
            }
            const capClaim = await claimCaps(followerCaps);
            if (!capClaim.allowed) {
              if (capClaim.unavailable) capUnavailable += 1;
              else capped += 1;
              await releaseEvent(dedupeKey, claim.path);
              continue;
            }
            let result;
            try {
              result = await deliverPushToRecipient(
                ctx,
                followerUid,
                {
                  ...baseData,
                  recipientId: followerUid,
                  dedupKey: `evt_live_${req.targetId}_${followerUid}`,
                  eventId: req.targetId || "",
                },
                req.type
              );
            } catch (err) {
              await releaseCaps(followerCaps, capClaim);
              await releaseEvent(dedupeKey, claim.path);
              failed += 1;
              continue;
            }
            if (result.devices === 0 || result.sent === 0) {
              // Nothing delivered: give the cap claim and the event claim
              // back so a later retry is not lost.
              await releaseCaps(followerCaps, capClaim);
              await releaseEvent(dedupeKey, claim.path);
              failed += result.failed;
              continue;
            }
            recipients += 1;
            sent += result.sent;
            failed += result.failed;
          }
          if (recipients === 0 && duplicates > 0 && capped === 0) {
            return jsonResponse({ ok: true, sent: 0, duplicate: true }, 200);
          }
          if (recipients === 0 && capped > 0 && duplicates === 0 && failed === 0) {
            return jsonResponse(
              { error: "Daily push limit reached.", code: "PUSH_DAILY_LIMIT" },
              429
            );
          }
          if (
            recipients === 0 &&
            capUnavailable > 0 &&
            capped === 0 &&
            duplicates === 0 &&
            failed === 0
          ) {
            return jsonResponse(
              { error: "Push could not be sent right now.", code: "PUSH_UPSTREAM" },
              503
            );
          }
          return jsonResponse({ ok: true, sent, failed, recipients }, 200);
        }

        const claim = await claimEvent(event.dedupeKey);
        if (!claim.claimed) {
          return jsonResponse({ ok: true, sent: 0, duplicate: true }, 200);
        }
        // Atomic cap claim after the event claim so a repeat of an
        // already-sent event answers "duplicate" (idempotent) instead of
        // 429; release the event claim when the cap blocks this send.
        const capClaim = await claimCaps(activeCaps);
        if (!capClaim.allowed) {
          await releaseEvent(event.dedupeKey, claim.path);
          if (capClaim.unavailable) {
            return jsonResponse(
              { error: "Push could not be sent right now.", code: "PUSH_UPSTREAM" },
              503
            );
          }
          return jsonResponse(
            { error: "Daily push limit reached.", code: "PUSH_DAILY_LIMIT" },
            429
          );
        }
        let result;
        try {
          result = await deliverPushToRecipient(
            ctx,
            req.recipientUid,
            { ...baseData, recipientId: req.recipientUid },
            req.type
          );
        } catch (err) {
          await releaseCaps(activeCaps, capClaim);
          await releaseEvent(event.dedupeKey, claim.path);
          throw err;
        }
        if (result.devices === 0 || result.sent === 0) {
          // Nothing delivered: release both claims so a later token
          // registration / retry does not lose this event's one push
          // forever, and the undelivered push burns no daily quota.
          await releaseCaps(activeCaps, capClaim);
          await releaseEvent(event.dedupeKey, claim.path);
          if (result.devices === 0) {
            return jsonResponse({ ok: true, sent: 0, skipped: "no_tokens" }, 200);
          }
          return jsonResponse({ ok: true, sent: 0, failed: result.failed }, 200);
        }
        return jsonResponse({ ok: true, sent: result.sent, failed: result.failed }, 200);
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        if (err instanceof PushConfigError || err?.statusCode === 501) {
          return jsonResponse({ error: err.message, code: "PUSH_NOT_CONFIGURED" }, 501);
        }
        return jsonResponse(
          { error: "Push could not be sent right now.", code: "PUSH_UPSTREAM" },
          502
        );
      }
    }

    if (LIVE_PATHS.has(path) && method === "POST") {
      // LIVE SFU broker. Contract (Android builds on exactly this):
      //   POST /live/session     { streamId, role } -> { sessionId, iceServers }
      //   POST /live/publish     { streamId, sessionId, sdp, tracks } -> { sessionDescription }
      //   POST /live/subscribe   { streamId, sessionId } -> { sessionDescription, tracks }
      //   POST /live/renegotiate { streamId, sessionId, sdp } -> { ok: true }
      //   POST /live/close       { streamId, sessionId, mids } -> { ok: true }
      //   POST /live/kick        { streamId, targetUid } -> { ok: true, closedSessions }
      // Locks: Firebase auth + trusted account (S10) + uid/IP minute limits;
      // the stream doc is read with the service account (host/kicked/cap/
      // visibility/block checks are server-side, never client claims); the
      // host session a
      // viewer subscribes to comes from that doc, never from the client;
      // every SFU session is bound to uid+streamId+role in a Worker-only
      // worker_live_sessions doc (Firestore rules deny all client access to
      // it via the catch-all deny) and re-verified on every later route, so
      // nobody can publish/renegotiate/close another user's session. The
      // monthly budget is claimed at publish/subscribe (just before that SFU
      // call, released on any failure), never at session creation, so
      // LIVE_NOT_PUBLISHING retries with fresh sessions cost nothing; the
      // per-user daily session caps stay on /live/session.
      try {
        const decoded = await authenticateRequest(request, env, {
          verifyToken,
          getKeyForKid,
          nowSecondsFn,
        });
        const retryAfter = uidRetryAfter(decoded.uid, "live");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);
        if ((path === "/live/session" || path === "/live/publish" || path === "/live/subscribe") &&
            await bindingRateLimited(env, "LIVE_RATE_LIMITER", `live:${decoded.uid}`)) return rateLimitedResponse(60);

        // S10: fresh/unverified accounts cannot spend SFU egress quota.
        const untrusted = await requireTrustedAccount(decoded);
        if (untrusted) return untrusted;

        const body = await readJsonBodySafe(request, MAX_LIVE_JSON_BODY_BYTES);
        if (!body) {
          return liveError(400, "LIVE_BAD_REQUEST", "Invalid JSON request body.");
        }
        const streamId = typeof body.streamId === "string" ? body.streamId.trim() : "";
        if (!SAFE_TARGET_ID_PATTERN.test(streamId)) {
          return liveError(400, "LIVE_BAD_REQUEST", "Invalid or missing streamId.");
        }

        // Route-specific field validation (pure, before any config/Firestore).
        let role = null;
        let sessionId = null;
        let sdp = null;
        let publishTracks = null;
        let publishBudgetWeight = 1;
        let closeMids = null;
        let kickTargetUid = null;
        if (path === "/live/session") {
          role = body.role;
          if (role !== "host" && role !== "viewer") {
            return liveError(400, "LIVE_BAD_REQUEST", "role must be 'host' or 'viewer'.");
          }
        } else if (path === "/live/kick") {
          kickTargetUid =
            typeof body.targetUid === "string"
              ? body.targetUid.trim()
              : typeof body.targetUserId === "string"
                ? body.targetUserId.trim()
                : "";
          if (!SAFE_UID_PATTERN.test(kickTargetUid)) {
            return liveError(400, "LIVE_BAD_REQUEST", "Invalid or missing targetUid.");
          }
        } else {
          sessionId = typeof body.sessionId === "string" ? body.sessionId.trim() : "";
          if (!SAFE_SFU_SESSION_ID_PATTERN.test(sessionId)) {
            return liveError(400, "LIVE_BAD_REQUEST", "Invalid or missing sessionId.");
          }
          if (path === "/live/publish" || path === "/live/renegotiate") {
            sdp = body.sdp;
            if (!isValidSdp(sdp)) {
              return liveError(400, "LIVE_BAD_REQUEST", "Invalid or missing sdp.");
            }
            // Declared-bitrate lock (upar comment: declared != asal
            // guarantee). Had se zyada declare = SFU/budget se pehle
            // reject; wazan declared rate ke hisaab se.
            const declaredBps = declaredSdpBitrateBps(sdp);
            if (declaredBps > LIVE_MAX_DECLARED_BITRATE_BPS) {
              return liveError(
                400,
                "LIVE_BITRATE_TOO_HIGH",
                "Declared live bitrate is above the TJ CHATT limit."
              );
            }
            publishBudgetWeight = liveBudgetWeight(declaredBps);
          }
          if (path === "/live/publish") {
            if (!Array.isArray(body.tracks) || body.tracks.length < 1 || body.tracks.length > 2) {
              return liveError(
                400,
                "LIVE_BAD_REQUEST",
                "tracks must contain 1 or 2 entries (video/audio)."
              );
            }
            const seenMids = new Set();
            const seenNames = new Set();
            publishTracks = [];
            for (const track of body.tracks) {
              const mid = track && typeof track === "object" ? track.mid : null;
              const trackName = track && typeof track === "object" ? track.trackName : null;
              if (typeof mid !== "string" || !SAFE_MID_PATTERN.test(mid)) {
                return liveError(400, "LIVE_BAD_REQUEST", "Invalid track mid.");
              }
              if (!LIVE_TRACK_NAMES.has(trackName)) {
                return liveError(
                  400,
                  "LIVE_BAD_REQUEST",
                  "trackName must be 'video' or 'audio'."
                );
              }
              if (seenMids.has(mid) || seenNames.has(trackName)) {
                return liveError(400, "LIVE_BAD_REQUEST", "Duplicate track mid/trackName.");
              }
              seenMids.add(mid);
              seenNames.add(trackName);
              publishTracks.push({ location: "local", mid, trackName });
            }
          }
          if (path === "/live/close") {
            if (!Array.isArray(body.mids) || body.mids.length > 8) {
              return liveError(400, "LIVE_BAD_REQUEST", "mids must be an array of at most 8.");
            }
            closeMids = [];
            for (const mid of body.mids) {
              if (typeof mid !== "string" || !SAFE_MID_PATTERN.test(mid)) {
                return liveError(400, "LIVE_BAD_REQUEST", "Invalid mid in mids.");
              }
              if (!closeMids.includes(mid)) closeMids.push(mid);
            }
          }
        }

        // SFU env or service account missing: 503 so the app falls back to
        // the chat-room live instead of showing a broken stream.
        const sfuConfig = getSfuConfig(env);
        const nowSeconds = nowSecondsFn();
        const ctx = sfuConfig
          ? await getFirestoreCtxOrNull(env, fetchFn, googleOAuthCache, nowSeconds)
          : null;
        if (!sfuConfig || !ctx) return liveNotConfiguredResponse();

        // Reads the stream doc server-side. undefined = Firestore infra
        // error (502), null = no such stream (404).
        const readStream = async () => {
          try {
            return await firestoreGetDoc(ctx, `live_streams/${streamId}`);
          } catch (err) {
            console.warn(`LIVE stream read unavailable: ${err.message}`);
            return undefined;
          }
        };
        const streamGateError = (stream) => {
          if (stream === undefined) {
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          if (!stream) {
            return liveError(404, "LIVE_NOT_FOUND", "This live stream does not exist.");
          }
          if (stream.status !== "live") {
            return liveError(409, "LIVE_NOT_LIVE", "This live stream has ended.");
          }
          return null;
        };
        // Session ownership: the doc written at /live/session creation is
        // the only proof a session belongs to this uid/stream/role.
        const verifySessionOwnership = async (allowedRoles) => {
          let doc = null;
          try {
            doc = await firestoreGetDoc(
              ctx,
              `${WORKER_LIVE_SESSIONS_COLLECTION}/${sessionId}`
            );
          } catch (err) {
            console.warn(`LIVE session ownership read unavailable: ${err.message}`);
            return {
              response: liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again."),
            };
          }
          if (
            !doc ||
            doc.uid !== decoded.uid ||
            doc.streamId !== streamId ||
            !allowedRoles.includes(doc.role)
          ) {
            return {
              response: liveError(
                403,
                "LIVE_SESSION_FORBIDDEN",
                "This live session does not belong to you."
              ),
            };
          }
          const expireAtSeconds = firestoreTimestampSeconds(doc.expireAt);
          if (expireAtSeconds !== null && expireAtSeconds <= nowSeconds) {
            return {
              response: liveError(
                409,
                "LIVE_SESSION_EXPIRED",
                "This live session has expired. Please rejoin the stream."
              ),
            };
          }
          return { doc };
        };
        // SFU call with error mapping; label is a route name only (never a
        // session id or secret) for the server log.
        const sfuCall = async (sfuMethod, pathSuffix, payload = null, opts = {}) => {
          try {
            const result = await callSfuApi(sfuConfig, fetchFn, sfuMethod, pathSuffix, payload);
            if (!result.ok) {
              console.warn(`SFU upstream HTTP ${result.status} on ${opts.label || path}`);
              return { response: sfuUpstreamErrorResponse(result.status, opts) };
            }
            return { result };
          } catch (err) {
            console.warn(`SFU upstream unreachable on ${opts.label || path}: ${err.message}`);
            return {
              response: liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again."),
            };
          }
        };
        const patchStreamSfuSession = async (value) => {
          await firestoreCommit(ctx, [
            {
              update: {
                name: `${firestoreDatabaseRoot(ctx)}/live_streams/${streamId}`,
                fields: encodeFirestoreFields({
                  sfuSessionId: value,
                  sfuUpdatedAt: new Date(nowSecondsFn() * 1000),
                }),
              },
              updateMask: { fieldPaths: ["sfuSessionId", "sfuUpdatedAt"] },
            },
          ]);
        };

        // Viewer access, verified from Firestore (never client claims) and
        // rechecked on session/subscribe/renegotiate: a private stream is
        // host-only, a friends stream needs the accepted sorted-pair
        // friendship doc (same semantics as firestore.rules), and a viewer
        // on the host's block list (users/<host>/private/account) or the
        // stream's kicked list never gets video. Legacy streams without a
        // visibility field read as public; an unknown non-empty value fails
        // closed, matching the rules read lock. Any Firestore read failure
        // fails closed with 502 instead of letting the viewer in.
        const viewerAccessError = async (stream) => {
          const hostId = typeof stream?.hostId === "string" ? stream.hostId : "";
          if (hostId === decoded.uid) {
            return liveError(403, "LIVE_FORBIDDEN", "The host cannot join as a viewer.");
          }
          if (
            Array.isArray(stream?.kickedUserIds) &&
            stream.kickedUserIds.includes(decoded.uid)
          ) {
            return liveError(403, "LIVE_FORBIDDEN", "You were removed from this live stream.");
          }
          if (!SAFE_UID_PATTERN.test(hostId)) {
            return liveError(403, "LIVE_FORBIDDEN", "You cannot join this live stream.");
          }
          const visibility =
            typeof stream.visibility === "string" && stream.visibility.trim()
              ? stream.visibility.trim().toLowerCase()
              : "public";
          if (visibility === "private") {
            return liveError(403, "LIVE_FORBIDDEN", "This live stream is private.");
          }
          if (visibility !== "public" && visibility !== "friends") {
            return liveError(403, "LIVE_FORBIDDEN", "You cannot join this live stream.");
          }
          try {
            if (visibility === "friends") {
              const [first, second] =
                hostId < decoded.uid ? [hostId, decoded.uid] : [decoded.uid, hostId];
              const friendship = await firestoreGetDoc(
                ctx,
                `friendships/${first}_${second}`
              );
              const isFriend =
                friendship?.status === "accepted" &&
                Array.isArray(friendship.participantUids) &&
                friendship.participantUids.includes(hostId) &&
                friendship.participantUids.includes(decoded.uid);
              if (!isFriend) {
                return liveError(
                  403,
                  "LIVE_FORBIDDEN",
                  "This live stream is for the host's friends only."
                );
              }
            }
            const hostPrivate = await firestoreGetDoc(
              ctx,
              `users/${hostId}/private/account`
            );
            const blocked = Array.isArray(hostPrivate?.blockedUserIds)
              ? hostPrivate.blockedUserIds
              : [];
            if (blocked.includes(decoded.uid)) {
              // Generic wording: do not confirm the block to the viewer.
              return liveError(403, "LIVE_FORBIDDEN", "You cannot join this live stream.");
            }
          } catch (err) {
            console.warn(`LIVE viewer access read unavailable: ${err.message}`);
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          return null;
        };
        // Mids the Worker itself registered for a session (comma-joined on
        // the ownership doc at publish/subscribe success), so close/kick can
        // shut the SFU tracks down without trusting client-supplied mids.
        const storedTrackMids = liveSessionStoredTrackMids;
        const closeSfuTracks = (targetSessionId, mids) =>
          closeLiveSfuTracks(sfuConfig, fetchFn, targetSessionId, mids);
        // Ends a session atomically (ownership-doc delete + viewer-slot
        // release in one transaction, one retry): after this the session
        // id is dead at the Worker even though its expireAt has not
        // passed, so it cannot subscribe/renegotiate/rejoin for free, and
        // its seat is returned exactly once even if close/kick/sweep race.
        // A failed end keeps doc + slot claimed (conservative) so a retry
        // or the abandoned-session sweep can still finish the job.
        const endLiveSession = async (targetSessionId) => {
          for (let attempt = 0; attempt < 2; attempt++) {
            try {
              return await deleteLiveSessionAndReleaseViewerSlot(
                ctx,
                targetSessionId,
                nowSecondsFn()
              );
            } catch (err) {
              console.warn(`LIVE session end failed: ${err.message}`);
            }
          }
          return { ended: false, deleted: false, releasedSlot: false };
        };
        // Viewer-slot counter (see claimViewerSlot below): one durable
        // counter per stream, claimed at first successful subscribe path
        // and released exactly once when that session ends (close/kick/
        // access-loss) or its lease expires and the sweep ends it.
        // Seat claim is two caps in ONE durable transaction: the stream
        // total (100) and this user's single seat on this stream, so
        // concurrent subscribes from many sessions of one account
        // cannot fill the room — exactly one wins the per-user seat,
        // the rest get LIVE_FULL. Sequential reconnect is handled
        // before the claim by terminating the old subscribed session.
        const viewerSlotCaps = (amount = 1) => [
          { key: `live-viewer-slot:${streamId}`, limit: LIVE_VIEWER_CAP, amount },
          {
            key: `live-viewer-seat:${streamId}:${decoded.uid}`,
            limit: 1,
            amount,
          },
        ];
        const viewerSlotDayKey = `live-stream-${streamId}`;
        // Ends one viewer SFU session for good: close its tracks (stored
        // mids; legacy sessions without them get the usual viewer mids
        // 0/1 as a best effort), delete the ownership doc, give the viewer
        // slot back. Used by kick and by access-loss on subscribe/
        // renegotiate, so kicked/blocked/private video actually stops
        // instead of only blocking the next join.
        const terminateViewerSession = async (targetSessionId, ownershipDoc) => {
          const mids = storedTrackMids(ownershipDoc);
          const closed = await closeSfuTracks(
            targetSessionId,
            mids.length > 0 ? mids : ["0", "1"]
          );
          if (!closed.ok) {
            // Keep the ownership doc (and viewer slot) when the SFU close
            // failed: the viewer is access-blocked either way, and a
            // repeated kick / next subscribe-renegotiate can retry the
            // track close instead of losing track of the session.
            return { sfuClosed: false, sfuStatus: closed.status || 0, deleted: false };
          }
          // Atomic end: doc delete + slot release in one transaction,
          // so a concurrent close/sweep cannot release the seat twice.
          const ended = await endLiveSession(targetSessionId);
          return { sfuClosed: true, sfuStatus: 0, deleted: ended.ended };
        };
        // 4-hour hard lock on every media-starting step: a session at/past
        // createdAt + 4h (e.g. a legacy doc whose expireAt was refreshed
        // under the old 24h lease) cannot publish/subscribe/renegotiate
        // again; its tracks are closed and the client must take a fresh
        // session (fresh budget unit). Legacy docs without createdAt are
        // stamped at first marking instead of being cut off here.
        const sessionDurationLockError = async (ownershipDoc) => {
          const createdAtSeconds = firestoreTimestampSeconds(
            ownershipDoc?.createdAt
          );
          if (
            createdAtSeconds === null ||
            nowSeconds < createdAtSeconds + LIVE_SESSION_MAX_DURATION_SECONDS
          ) {
            return null;
          }
          await terminateViewerSession(sessionId, ownershipDoc).catch(() => {});
          return liveError(
            429,
            "LIVE_SESSION_EXPIRED",
            "Live session time khatam ho gaya hai. Dobara join karo."
          );
        };
        // 100-viewer cap from the stream doc, rechecked at session AND
        // subscribe (sessions created while the room had space must not
        // all subscribe past the cap). The viewer who is already counted
        // in viewerCount (their viewers/<uid> doc exists, count == cap)
        // is the legitimate last seat, not an overflow; an already-
        // subscribed session is already inside and is never re-capped.
        const viewerCapError = async (stream, ownershipDoc = null) => {
          if (
            typeof ownershipDoc?.subscribedMids === "string" &&
            ownershipDoc.subscribedMids
          ) {
            return null;
          }
          const count = Number(stream?.viewerCount) || 0;
          if (count < LIVE_VIEWER_CAP) return null;
          if (count === LIVE_VIEWER_CAP) {
            try {
              const viewerDoc = await firestoreGetDoc(
                ctx,
                `live_streams/${streamId}/viewers/${decoded.uid}`
              );
              if (viewerDoc?.userId === decoded.uid) return null;
            } catch (err) {
              console.warn(`LIVE viewer doc read unavailable: ${err.message}`);
              return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
            }
          }
          return liveError(409, "LIVE_FULL", "This live stream is full right now.");
        };

        // Cap claims for this request. Claimed BEFORE the SFU call they guard
        // (so no egress spend starts uncounted or past the budget) and
        // released on any failure, so only a successful publish/subscribe
        // keeps its monthly budget count and only a created session keeps
        // its per-user daily count. A failed release stays claimed
        // (conservative side of the money lock).
        const isoNow = new Date(nowSeconds * 1000).toISOString();
        const dayKey = isoNow.slice(0, 10);
        const monthKey = isoNow.slice(0, 7);
        const claimedCaps = [];
        const claimLiveCaps = async (caps, capDayKey) => {
          const result = await enforceCaps({
            env,
            fetchFn,
            googleOAuthCache,
            nowSeconds,
            dayKey: capDayKey,
            caps,
            memoryStore: liveDailyLimits,
            memoryGrants: signGrantsMemory,
          requireDurable: true,
          });
          if (result.allowed) {
            claimedCaps.push({ caps, dayKey: capDayKey, durable: result.durable });
          }
          return result;
        };
        const releaseLiveCaps = async () => {
          for (const claim of claimedCaps.splice(0)) {
            try {
              if (claim.durable) {
                await releaseDailyCapsDurable(ctx, {
                  caps: claim.caps,
                  dayKey: claim.dayKey,
                  nowSeconds: nowSecondsFn(),
                });
              } else {
                for (const cap of claim.caps) {
                  releaseDailyUse(liveDailyLimits, cap.key, claim.dayKey, cap.amount || 1);
                }
              }
            } catch (err) {
              console.warn(`LIVE cap release unavailable: ${err.message}`);
            }
          }
        };
        // Monthly budget (dayKey YYYY-MM). Host publishes count 1 too
        // (conservative). A session already counted this month — marked on
        // its ownership doc after its first successful publish/subscribe —
        // is not counted again on a repeat call.
        const claimLiveBudget = async (ownershipDoc, weight = 1) => {
          if (ownershipDoc?.budgetMonth === monthKey) {
            return { allowed: true, alreadyCounted: true };
          }
          return claimLiveCaps(
            [
              {
                key: "live-viewer-joins",
                limit: parsePositiveIntEnv(
                  env.LIVE_MONTHLY_VIEWER_JOIN_CAP,
                  LIVE_MONTHLY_VIEWER_JOIN_CAP_DEFAULT,
                  LIVE_MONTHLY_VIEWER_JOIN_CAP_HARD_MAX
                ),
                amount: weight,
              },
              // Per-user monthly sub-cap: one account cannot burn the
              // whole 800/month budget alone.
              {
                key: `live-viewer-joins-user:${decoded.uid}`,
                limit: 100,
                amount: weight,
              },
            ],
            monthKey
          );
        };
        // Marks the ownership doc after a successful publish/subscribe:
        // budgetMonth stops a repeat call double-counting the monthly
        // budget, subscribedMids/publishedMids let close/kick shut the
        // exact SFU tracks down and prove a viewer slot is held. One
        // retry; a failed marker stays conservative (a repeat call may
        // count/claim once more, never free).
        const markLiveSession = async (fields) => {
          if (Object.keys(fields).length === 0) return;
          for (let attempt = 0; attempt < 2; attempt++) {
            try {
              await firestoreCommit(ctx, [
                {
                  update: {
                    name: `${firestoreDatabaseRoot(ctx)}/${WORKER_LIVE_SESSIONS_COLLECTION}/${sessionId}`,
                    fields: encodeFirestoreFields(fields),
                  },
                  updateMask: { fieldPaths: Object.keys(fields) },
                },
              ]);
              return;
            } catch (err) {
              console.warn(`LIVE session marker write failed: ${err.message}`);
            }
          }
        };
        // Worker-side viewer-slot claim: viewerCount is only incremented
        // by honest clients (joinAsViewer), so a client that skips it
        // could subscribe past 100 on the stream-doc check alone. This
        // durable per-stream counter counts actual subscribed sessions,
        // claimed transactionally just before the subscribe SFU call and
        // released on subscribe failure, close, kick, or access loss.
        // Fail-closed: if the durable store is unreachable the subscribe
        // does not proceed uncounted. An already-subscribed session holds
        // its slot and never claims a second one.
        const claimViewerSlot = async (ownershipDoc) => {
          if (
            typeof ownershipDoc?.subscribedMids === "string" &&
            ownershipDoc.subscribedMids
          ) {
            return { allowed: true, alreadyHeld: true };
          }
          try {
            const result = await claimDailyCapsDurable(ctx, {
              caps: viewerSlotCaps(1),
              dayKey: viewerSlotDayKey,
              nowSeconds,
            });
            if (result.allowed) {
              claimedCaps.push({
                caps: viewerSlotCaps(1),
                dayKey: viewerSlotDayKey,
                durable: true,
              });
            }
            return result;
          } catch (err) {
            console.warn(`LIVE viewer slot claim unavailable: ${err.message}`);
            return { allowed: false, unavailable: true };
          }
        };
        const liveBudgetExhausted = () =>
          liveError(
            429,
            "LIVE_BUDGET_EXHAUSTED",
            "This month's free live streaming budget is full. Please try again next month."
          );

        if (path === "/live/session") {
          const stream = await readStream();
          const gate = streamGateError(stream);
          if (gate) return gate;
          if (role === "host") {
            if (stream.hostId !== decoded.uid) {
              return liveError(403, "LIVE_FORBIDDEN", "Only the host can start this live session.");
            }
          } else {
            // Visibility (public/friends/private) + host block list +
            // kicked list, verified from Firestore before any SFU
            // session exists for this viewer.
            const accessError = await viewerAccessError(stream);
            if (accessError) return accessError;
            const capError = await viewerCapError(stream);
            if (capError) return capError;
          }

          // Per-user daily session cap only, claimed before the SFU session
          // exists and released if creation fails. The monthly budget is
          // NOT counted here: a viewer whose subscribe gets
          // LIVE_NOT_PUBLISHING retries with a fresh session (up to 15x in
          // the Android client), and counting sessions would burn the
          // budget before any media flows. Budget counts at successful
          // publish/subscribe instead (claimLiveBudget).
          const userCap = await claimLiveCaps(
            [
              {
                key: `live-${role}-session-user:${decoded.uid}`,
                limit:
                  role === "host"
                    ? LIVE_HOST_SESSION_DAILY_LIMIT
                    : LIVE_VIEWER_SESSION_DAILY_LIMIT,
              },
            ],
            dayKey
          );
          if (userCap.storeUnavailable) {
            return liveError(503, "LIVE_NOT_CONFIGURED", "Live streaming service error. Please try again.");
          }
          if (!userCap.allowed) {
            return liveError(
              429,
              "LIVE_DAILY_LIMIT",
              "Daily live session limit reached. Please try again tomorrow."
            );
          }

          const created = await sfuCall("POST", "/sessions/new", null, {
            label: "live/session",
          });
          if (created.response) {
            await releaseLiveCaps();
            return created.response;
          }
          const newSessionId = created.result.data?.sessionId;
          if (
            typeof newSessionId !== "string" ||
            !SAFE_SFU_SESSION_ID_PATTERN.test(newSessionId)
          ) {
            await releaseLiveCaps();
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }

          // Bind the session to uid+stream+role before handing it out.
          // Create-if-absent: a colliding/replayed id fails closed.
          try {
            await firestoreCommit(ctx, [
              {
                update: {
                  name: `${firestoreDatabaseRoot(ctx)}/${WORKER_LIVE_SESSIONS_COLLECTION}/${newSessionId}`,
                  fields: encodeFirestoreFields({
                    uid: decoded.uid,
                    streamId,
                    role,
                    createdAt: new Date(nowSeconds * 1000),
                    // 4-hour hard lock from creation (see
                    // liveSessionExpireAtSeconds): marking can refresh
                    // the lease but never past this instant.
                    expireAt: new Date(
                      (nowSeconds + LIVE_SESSION_MAX_DURATION_SECONDS) * 1000
                    ),
                  }),
                },
                currentDocument: { exists: false },
              },
            ]);
          } catch (err) {
            console.warn(`LIVE session ownership write failed: ${err.message}`);
            await releaseLiveCaps();
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }

          return jsonResponse({
            sessionId: newSessionId,
            iceServers: [{ urls: "stun:stun.cloudflare.com:3478" }],
          });
        }

        if (path === "/live/publish") {
          const ownership = await verifySessionOwnership(["host"]);
          if (ownership.response) return ownership.response;
          const durationLock = await sessionDurationLockError(ownership.doc);
          if (durationLock) return durationLock;
          const stream = await readStream();
          const gate = streamGateError(stream);
          if (gate) return gate;
          if (stream.hostId !== decoded.uid) {
            return liveError(403, "LIVE_FORBIDDEN", "Only the host can publish to this live stream.");
          }
          // Duplicate-publish lock: a session that already published
          // (publishedMids recorded) never calls the SFU again — a
          // repeat tracks/new would add duplicate tracks on one budget
          // unit and overwrite the recorded mids, orphaning the first
          // tracks from close. Reconnect takes a fresh session.
          if (
            typeof ownership.doc?.publishedMids === "string" &&
            ownership.doc.publishedMids
          ) {
            return liveError(
              409,
              "LIVE_ALREADY_PUBLISHED",
              "This live session is already publishing. Start a new session to reconnect."
            );
          }

          // Monthly budget counts a successful publish only: claim now
          // (429 before any SFU spend when exhausted), release on every
          // failure path below.
          const budgetCap = await claimLiveBudget(ownership.doc, publishBudgetWeight);
          if (budgetCap.storeUnavailable) return liveError(503, "LIVE_NOT_CONFIGURED", "Live streaming service error. Please try again.");
          if (!budgetCap.allowed) return liveBudgetExhausted();

          const published = await sfuCall(
            "POST",
            `/sessions/${encodeURIComponent(sessionId)}/tracks/new`,
            {
              sessionDescription: { type: "offer", sdp },
              tracks: publishTracks,
            },
            { label: "live/publish", sessionScoped: true }
          );
          if (published.response) {
            await releaseLiveCaps();
            return published.response;
          }
          const data = published.result.data;
          const trackErrors = sfuTrackErrors(data);
          const accepted = sfuAcceptedTracks(data);
          if (!isValidSessionDescription(data?.sessionDescription, "answer")) {
            await releaseLiveCaps();
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          if (Array.isArray(data?.tracks) && accepted.length === 0 && trackErrors.length > 0) {
            await releaseLiveCaps();
            return liveError(
              502,
              "LIVE_TRACK_ERROR",
              "Live tracks could not be published. Please try again.",
              { tracks: trackErrors }
            );
          }

          // Register the host session on the stream doc: this is the only
          // place viewers' subscribe reads it from. Service-account write,
          // so clients cannot forge it (rules create/update key allowlists
          // exclude sfuSessionId). One retry; if it still fails the publish
          // is not usable by viewers, so fail loudly instead of silently.
          let patched = false;
          for (let attempt = 0; attempt < 2 && !patched; attempt++) {
            try {
              await patchStreamSfuSession(sessionId);
              patched = true;
            } catch (err) {
              console.warn(`LIVE host session patch failed: ${err.message}`);
            }
          }
          if (!patched) {
            await releaseLiveCaps();
            return liveError(
              502,
              "LIVE_UPSTREAM",
              "Live publish could not be registered. Please try again."
            );
          }

          // Publish is live and registered: keep the budget count, and mark
          // the session so a repeat publish does not count again and close
          // can shut the exact published tracks down. expireAt refreshes
          // with activity but is capped at createdAt + 4h (hard lock).
          await markLiveSession(
            liveSessionMarkFields(
              ownership.doc,
              {
                ...(budgetCap.alreadyCounted ? {} : { budgetMonth: monthKey }),
                ...(accepted.length > 0
                  ? { publishedMids: accepted.map((track) => track.mid).join(",") }
                  : {}),
              },
              nowSeconds
            )
          );
          return jsonResponse({
            sessionDescription: {
              type: data.sessionDescription.type,
              sdp: data.sessionDescription.sdp,
            },
            requiresImmediateRenegotiation: data.requiresImmediateRenegotiation === true,
            ...(trackErrors.length > 0 ? { trackErrors } : {}),
          });
        }

        if (path === "/live/subscribe") {
          const ownership = await verifySessionOwnership(["viewer"]);
          if (ownership.response) return ownership.response;
          const durationLock = await sessionDurationLockError(ownership.doc);
          if (durationLock) return durationLock;
          const stream = await readStream();
          const gate = streamGateError(stream);
          if (gate) return gate;
          // Access is rechecked at subscribe, not only at session
          // creation: kicked/blocked/visibility-changed since the session
          // was created means no media, and any tracks this session
          // already holds are closed so the video actually stops.
          const accessError = await viewerAccessError(stream);
          if (accessError) {
            if (accessError.status === 403) {
              await terminateViewerSession(sessionId, ownership.doc);
            }
            return accessError;
          }
          // Duplicate-subscribe lock: a session that already subscribed
          // (subscribedMids recorded) never calls the SFU again — a
          // repeat tracks/new would stack duplicate tracks on one
          // budget unit + one seat and overwrite the recorded mids,
          // orphaning the first tracks from close/kick. No budget or
          // slot is claimed on this path. Reconnect = fresh session.
          if (
            typeof ownership.doc?.subscribedMids === "string" &&
            ownership.doc.subscribedMids
          ) {
            return liveError(
              409,
              "LIVE_ALREADY_SUBSCRIBED",
              "This live session is already subscribed. Start a new session to reconnect."
            );
          }
          // Host session comes from the stream doc only — a client-supplied
          // host session id is never read, so viewers cannot subscribe to
          // arbitrary SFU sessions/tracks.
          const hostSessionId =
            typeof stream.sfuSessionId === "string" ? stream.sfuSessionId.trim() : "";
          if (
            !SAFE_SFU_SESSION_ID_PATTERN.test(hostSessionId) ||
            hostSessionId === sessionId
          ) {
            // Before any budget claim: the client's fresh-session retries
            // against this response must not burn the monthly budget.
            return liveError(
              409,
              "LIVE_NOT_PUBLISHING",
              "The host has not started publishing yet. Please retry in a moment."
            );
          }

          // One subscribed seat per user per stream: terminate this
          // user's other subscribed sessions on this stream first
          // (tracks closed + seat returned), so many sessions of one
          // account cannot fill the 100 seats. Terminating (instead of
          // 409) keeps the real reconnect flow working — app killed,
          // old session never closed, fresh session subscribes and the
          // stale one is ended here. Fail-closed: if the old sessions
          // cannot be listed or ended, no new seat is claimed.
          let replacedSeat = false;
          try {
            const ownSessions = await firestoreRunQuery(
              ctx,
              WORKER_LIVE_SESSIONS_COLLECTION,
              [["uid", decoded.uid]],
              200
            );
            const staleSubscribed = ownSessions.filter(
              (doc) =>
                doc.id !== sessionId &&
                doc.fields?.streamId === streamId &&
                doc.fields?.role === "viewer" &&
                typeof doc.fields?.subscribedMids === "string" &&
                doc.fields.subscribedMids &&
                SAFE_SFU_SESSION_ID_PATTERN.test(doc.id)
            );
            for (const stale of staleSubscribed) {
              const result = await terminateViewerSession(stale.id, stale.fields);
              if (!result.sfuClosed || !result.deleted) {
                return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
              }
              replacedSeat = true;
            }
          } catch (err) {
            console.warn(`LIVE stale viewer session check unavailable: ${err.message}`);
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          // Viewer cap rechecked at subscribe: sessions created while the
          // room had space must not all subscribe past 100. A viewer
          // replacing their own seat was already inside, never re-capped.
          if (!replacedSeat) {
            const capError = await viewerCapError(stream, ownership.doc);
            if (capError) return capError;
          }

          // Monthly budget counts a successful subscribe only: claim now
          // (429 before any SFU spend when exhausted), release on every
          // failure path below, including tracks-gone LIVE_NOT_PUBLISHING.
          const budgetCap = await claimLiveBudget(ownership.doc);
          if (budgetCap.storeUnavailable) return liveError(503, "LIVE_NOT_CONFIGURED", "Live streaming service error. Please try again.");
          if (!budgetCap.allowed) return liveBudgetExhausted();

          // Worker-side viewer slot (actual subscribed sessions, not the
          // client-maintained viewerCount): the 101st subscribed session
          // is refused even if it never incremented viewerCount. Released
          // with the budget claim on every failure path below.
          const slotCap = await claimViewerSlot(ownership.doc);
          if (!slotCap.allowed) {
            await releaseLiveCaps();
            if (slotCap.unavailable) {
              return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
            }
            return liveError(409, "LIVE_FULL", "This live stream is full right now.");
          }

          const subscribed = await sfuCall(
            "POST",
            `/sessions/${encodeURIComponent(sessionId)}/tracks/new`,
            {
              tracks: [
                { location: "remote", sessionId: hostSessionId, trackName: "video" },
                { location: "remote", sessionId: hostSessionId, trackName: "audio" },
              ],
            },
            { label: "live/subscribe", sessionScoped: true }
          );
          if (subscribed.response) {
            await releaseLiveCaps();
            return subscribed.response;
          }
          const data = subscribed.result.data;
          const trackErrors = sfuTrackErrors(data);
          const accepted = sfuAcceptedTracks(data);
          if (accepted.length === 0) {
            await releaseLiveCaps();
            // Host session exists on paper but has no live tracks (host
            // dropped/reconnecting): same client handling as not publishing.
            if (trackErrors.length > 0) {
              return liveError(
                409,
                "LIVE_NOT_PUBLISHING",
                "The host is not publishing right now. Please retry in a moment.",
                { tracks: trackErrors }
              );
            }
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          if (!isValidSessionDescription(data?.sessionDescription, "offer")) {
            await releaseLiveCaps();
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }

          // Media will flow: keep the budget count and viewer slot, and
          // mark the session (budget month + subscribed mids) so a repeat
          // subscribe counts/claims nothing again and close/kick can shut
          // these exact tracks down. subscribedMids is also the sweep's
          // proof this session holds a seat; expireAt refreshes the seat
          // lease from subscribe time but never past createdAt + 4h, so an
          // abandoned viewer (app killed, never closes) returns the seat
          // and has their tracks closed when the lease expires.
          await markLiveSession(
            liveSessionMarkFields(
              ownership.doc,
              {
                ...(budgetCap.alreadyCounted ? {} : { budgetMonth: monthKey }),
                subscribedMids: accepted.map((track) => track.mid).join(","),
              },
              nowSeconds
            )
          );
          return jsonResponse({
            sessionDescription: {
              type: data.sessionDescription.type,
              sdp: data.sessionDescription.sdp,
            },
            tracks: accepted,
            ...(trackErrors.length > 0 ? { trackErrors } : {}),
          });
        }

        if (path === "/live/renegotiate") {
          const ownership = await verifySessionOwnership(["host", "viewer"]);
          if (ownership.response) return ownership.response;
          // Renegotiate is the step that actually starts viewer media
          // after subscribe, so access is rechecked here too: a viewer
          // kicked/blocked (or a stream turned private/friends) between
          // subscribe and renegotiate gets their SFU tracks closed and
          // session deleted instead of a working answer. The host must
          // still be the host of a still-live stream.
          const stream = await readStream();
          const gate = streamGateError(stream);
          if (gate) {
            if (ownership.doc.role === "viewer" && gate.status !== 502) {
              await terminateViewerSession(sessionId, ownership.doc);
            }
            return gate;
          }
          if (ownership.doc.role === "host") {
            if (stream.hostId !== decoded.uid) {
              return liveError(403, "LIVE_FORBIDDEN", "Only the host can publish to this live stream.");
            }
          } else {
            const accessError = await viewerAccessError(stream);
            if (accessError) {
              if (accessError.status === 403) {
                await terminateViewerSession(sessionId, ownership.doc);
              }
              return accessError;
            }
          }
          const durationLock = await sessionDurationLockError(ownership.doc);
          if (durationLock) return durationLock;
          const renegotiated = await sfuCall(
            "PUT",
            `/sessions/${encodeURIComponent(sessionId)}/renegotiate`,
            { sessionDescription: { type: "answer", sdp } },
            { label: "live/renegotiate", sessionScoped: true }
          );
          if (renegotiated.response) return renegotiated.response;
          // Activity renews the seat/session lease, capped at
          // createdAt + 4h so renegotiation cannot extend past the lock.
          await markLiveSession(
            liveSessionMarkFields(ownership.doc, {}, nowSeconds)
          );
          return jsonResponse({ ok: true });
        }

        if (path === "/live/kick") {
          // Host-only SFU teardown for a viewer the host has already
          // kicked in Firestore (kickedUserIds is the source of truth;
          // this route refuses to close anyone not on that list, so it
          // cannot be used as a generic session-killer). Closes every
          // viewer SFU session the target holds on this stream, deletes
          // the ownership docs, and returns their viewer slots — kicked
          // video stops now, not at the viewer's next request.
          const stream = await readStream();
          if (stream === undefined) {
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          if (!stream) {
            return liveError(404, "LIVE_NOT_FOUND", "This live stream does not exist.");
          }
          if (stream.hostId !== decoded.uid) {
            return liveError(403, "LIVE_FORBIDDEN", "Only the host can remove viewers from this live stream.");
          }
          if (kickTargetUid === decoded.uid) {
            return liveError(400, "LIVE_BAD_REQUEST", "The host cannot kick themselves.");
          }
          if (
            !Array.isArray(stream.kickedUserIds) ||
            !stream.kickedUserIds.includes(kickTargetUid)
          ) {
            return liveError(
              403,
              "LIVE_FORBIDDEN",
              "This viewer has not been removed from the live stream."
            );
          }
          // Query by uid (viewer sessions are daily-capped, so this stays
          // small) and filter to this stream in code: single-field index,
          // no composite index needed.
          let targetSessions;
          try {
            targetSessions = await firestoreRunQuery(
              ctx,
              WORKER_LIVE_SESSIONS_COLLECTION,
              [["uid", kickTargetUid]],
              200
            );
          } catch (err) {
            console.warn(`LIVE kick session query unavailable: ${err.message}`);
            return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
          }
          const viewerSessions = targetSessions.filter(
            (doc) =>
              doc.fields?.streamId === streamId &&
              doc.fields?.role === "viewer" &&
              SAFE_SFU_SESSION_ID_PATTERN.test(doc.id)
          );
          let closedSessions = 0;
          let sfuFailed = false;
          for (const doc of viewerSessions) {
            const result = await terminateViewerSession(doc.id, doc.fields);
            if (result.sfuClosed) closedSessions += 1;
            else sfuFailed = true;
          }
          if (sfuFailed) {
            // The kicked viewer is access-blocked from rejoining/
            // renegotiating either way, and the kept ownership doc lets
            // a repeated kick retry the SFU track close; surface the
            // partial failure honestly instead of claiming tracks are down.
            return liveError(
              502,
              "LIVE_UPSTREAM",
              "Viewer removed, but closing their video failed. Please try again.",
              { closedSessions }
            );
          }
          return jsonResponse({ ok: true, closedSessions });
        }

        // POST /live/close
        const ownership = await verifySessionOwnership(["host", "viewer"]);
        if (ownership.response) return ownership.response;
        // Close ends the session for good: SFU tracks are closed (client
        // mids, or the Worker-stored mids when the client sends none) and
        // the ownership doc is deleted, so the same session id cannot
        // subscribe again inside its lease without a fresh session and
        // a fresh budget count. The ownership delete + slot release run
        // even when the SFU close fails — a dead-at-the-Worker session
        // cannot rejoin either way.
        const effectiveCloseMids =
          closeMids.length > 0 ? closeMids : storedTrackMids(ownership.doc);
        const sfuClose = await closeSfuTracks(sessionId, effectiveCloseMids);
        if (ownership.doc.role === "host") {
          // Clear the registered host session (only if it is still this
          // one — a reconnect may already have published a newer session)
          // so new viewers get LIVE_NOT_PUBLISHING instead of dead tracks.
          try {
            const stream = await firestoreGetDoc(ctx, `live_streams/${streamId}`);
            if (stream?.sfuSessionId === sessionId) {
              await patchStreamSfuSession("");
            }
          } catch (err) {
            console.warn(`LIVE host session clear failed: ${err.message}`);
          }
        }
        // Atomic end (doc delete + slot release in one transaction):
        // previously the slot was released even when the delete failed,
        // so a retried close released it again and could let the room
        // past 100. Now a failed end releases nothing and the retry (or
        // the lease-expiry sweep) finishes it exactly once.
        const sessionEnd = await endLiveSession(sessionId);
        const sessionDeleted = sessionEnd.ended;
        if (!sfuClose.ok) {
          return sfuClose.status
            ? sfuUpstreamErrorResponse(sfuClose.status, { sessionScoped: true })
            : liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
        }
        if (!sessionDeleted) {
          return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
        }
        return jsonResponse({ ok: true });
      } catch (err) {
        if (err instanceof BodyTooLargeError || err?.statusCode === 413) {
          return jsonResponse({ error: "Request body too large." }, 413);
        }
        if (err instanceof FirebaseAuthError || err?.statusCode === 401) {
          return jsonResponse(
            { error: "Unauthorized: invalid or expired Firebase token" },
            401
          );
        }
        console.warn(`LIVE route failed: ${err?.message || err}`);
        return liveError(502, "LIVE_UPSTREAM", "Live streaming service error. Please try again.");
      }
    }

    return jsonResponse({ error: "Not found" }, 404);
  };
}

const defaultHandler = createWorkerHandler();

export default {
  async fetch(request, env, ctx) {
    return defaultHandler(request, env, ctx);
  },
};

export {
  DEFAULT_FIREBASE_PROJECT_ID,
  GOOGLE_FIREBASE_JWKS_URL,
  FirebaseAuthError,
  activeProviderName,
  computeTtlSeconds,
  createJwksResolver,
  readJsonBodySafe,
  fetchCloudflareTurnIceServers,
  fetchWithTimeout,
  isCloudinaryConfigured,
  signCloudinaryParams,
  verifyFirebaseIdToken,
  validateAiMessages,
  validateAiImagePrompt,
  validatePushRequest,
  buildPushTemplate,
  IMAGE_ALLOWED_FORMATS,
  VIDEO_ALLOWED_FORMATS,
  VOICE_ALLOWED_FORMATS,
  DEFAULT_XKIRO_MODEL,
  FALLBACK_XKIRO_MODEL,
  XKIRO_IMAGE_MODEL,
  WORKERS_AI_CHAT_MODEL,
  callWorkersAiChat,
  resolveXkiroChatModel,
  resolveXkiroImageModel,
  claimsAreTrusted,
  aiChatWeightUnits,
  messageDocPreview,
  SIGN_GRANT_MAX_ATTEMPTS_PER_DAY,
  CLOUDINARY_SIGNATURE_VALIDITY_SECONDS,
  CLOUDINARY_VIDEO_SIGNATURE_WINDOW_SECONDS,
  CLOUDINARY_SMALL_SIGNATURE_WINDOW_SECONDS,
  cloudinarySignTimestamp,
  cloudinaryAttemptPublicId,
  cleanupExpiredWorkerDocs,
  deleteLiveSessionAndReleaseViewerSlot,
  liveSessionExpireAtSeconds,
  dailyCapsFailClosed,
  EXPIRED_WORKER_DOC_COLLECTIONS,
  EXPIRED_CLEANUP_BATCH_SIZE,
  EXPIRED_LIVE_SESSION_CLEANUP_BATCH_SIZE,
};

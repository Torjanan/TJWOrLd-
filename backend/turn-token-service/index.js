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
 *   (purpose:"image") live under tj_chatt/images/<uid>/... with a required declared-size
 *   cap, a signed allowed_formats restriction, and soft per-user/global daily sign caps.
 * - Sends FCM push (POST /push/send) with fixed server-side templates. The recipient's
 *   FCM tokens are read from Firestore (users/<uid>/fcm_tokens) with a Google service
 *   account (FIREBASE_SERVICE_ACCOUNT_JSON Worker Secret only) — client-supplied tokens,
 *   titles, bodies, and sender names are never trusted. Sender/recipient relationship is
 *   verified against Firestore documents before sending; without the secret the route
 *   returns 501 and the app falls back silently.
 * - Upload size boundary: Direct media uploads go straight from the Android client to api.cloudinary.com,
 *   and Cloudinary's Upload API signature does not enforce a byte-size cap. Therefore, this Worker does NOT
 *   enforce actual uploaded file sizes (100 MB video / 10 MB image). If the client passes an optional
 *   declared `fileSizeBytes` to POST /cloudinary/sign-upload, the Worker pre-checks only that declared value;
 *   actual server-side byte enforcement occurs on Cloudinary's servers (and pre-upload checks run in the app).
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
// In-memory counters are per-isolate best-effort (same caveat as /ai/chat);
// the hard backstop is an empty xKiro wallet, where xKiro refuses with 402
// instead of charging. Never switch this to a paid image model.
const XKIRO_IMAGE_MODEL = "sensenova/sensenova-u1.5-lite";
const AI_IMAGE_MAX_PROMPT_CHARS = 1000;
const AI_IMAGE_DAILY_LIMIT_PER_USER = 5;
const AI_IMAGE_DAILY_LIMIT_GLOBAL = 18;
const AI_IMAGE_POLL_INTERVAL_MS = 3000;
const AI_IMAGE_POLL_DEADLINE_MS = 110000;
// Free-tier model verified on xKiro's public model list 2026-12-22. Override
// with the XKIRO_MODEL text variable in Cloudflare if Abdul chooses another.
const DEFAULT_XKIRO_MODEL = "qwen/qwen3.7-flash:free";
const FALLBACK_XKIRO_MODEL = "qwen/qwen3.5-flash:free";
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
// Per-isolate in-memory rate limits (best-effort; a KV/Durable Object binding
// can replace checkRateLimit's store later for cross-isolate enforcement).
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_PER_UID_PER_MINUTE = 30;
const RATE_LIMIT_PER_IP_PER_MINUTE = 60;

// Standalone image signing (purpose:"image"). Daily caps are per-isolate
// best-effort like the AI counters: they slow abuse, they are not exact
// cross-isolate enforcement. Cloudinary account limits are the hard backstop.
const IMAGE_SIGN_DAILY_LIMIT_PER_USER = 60;
const IMAGE_SIGN_DAILY_LIMIT_GLOBAL = 1000;
const IMAGE_ALLOWED_FORMATS = ["jpg", "jpeg", "png", "webp", "gif", "avif"];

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
// Soft per-isolate daily caps (same caveat as above).
const PUSH_DAILY_LIMIT_PER_SENDER = 500;
const PUSH_DAILY_LIMIT_PER_RECIPIENT = 300;
const PUSH_DAILY_LIMIT_PER_PAIR = 120;
const PUSH_DAILY_LIMIT_GLOBAL = 10000;
const PUSH_MAX_DEVICES_PER_RECIPIENT = 5;
// Live fan-out bound (subrequest budget); followers beyond this are skipped.
const PUSH_LIVE_FANOUT_MAX_FOLLOWERS = 12;
const SAFE_UID_PATTERN = /^[a-zA-Z0-9_-]{1,128}$/;
const SAFE_TARGET_ID_PATTERN = /^[a-zA-Z0-9_-]{1,128}$/;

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
    return await fetchFn(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

// Fixed-window limiter. Returns 0 when allowed, else seconds until reset.
function checkRateLimit(store, key, limit, nowMs) {
  if (store.size > 10000) {
    for (const [k, v] of store) {
      if (nowMs - v.windowStartMs >= RATE_LIMIT_WINDOW_MS) store.delete(k);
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

function createJwksResolver(fetchFn = fetch) {
  let cachedKeys = null;
  let cachedAtMs = 0;
  let expiresAtMs = 0;

  async function refreshKeys() {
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

  return async function getKeyForKid(kid) {
    const now = Date.now();
    if (!cachedKeys || now >= expiresAtMs) {
      await refreshKeys();
    }
    let jwk = cachedKeys.find((k) => k && k.kid === kid);
    // Allow key rotation refresh if cache is at least 60s old
    if (!jwk && now - cachedAtMs > 60_000) {
      await refreshKeys();
      jwk = cachedKeys.find((k) => k && k.kid === kid);
    }
    return jwk || null;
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
const SAFE_ID_PATTERN = /^[a-zA-Z0-9_-]{4,64}$/;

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
    const text = await request.text();
    if (text.length > maxBytes) {
      throw new BodyTooLargeError();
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
    throw new Error(`Cloudinary destroy returned HTTP ${res.status}`);
  }
  const data = await res.json();
  return data?.result || "unknown";
}


function parsePositiveIntEnv(value, fallback, max) {
  const parsed = parseInt(String(value ?? ""), 10);
  if (!Number.isFinite(parsed) || parsed <= 0) return fallback;
  return Math.min(parsed, max);
}

// Best-effort per-isolate daily counters (same caveat as the minute limiter:
// a KV/Durable Object binding can replace this store for exact enforcement).
// The hard backstop is the spending/quota cap on Abdul's xKiro key itself.
function checkDailyLimit(store, key, limit, dayKey) {
  const entry = store.get(key);
  if (!entry || entry.dayKey !== dayKey) {
    store.set(key, { dayKey, count: 1 });
    return { allowed: true, remaining: Math.max(0, limit - 1) };
  }
  if (entry.count >= limit) return { allowed: false, remaining: 0 };
  entry.count += 1;
  return { allowed: true, remaining: Math.max(0, limit - entry.count) };
}

// Non-incrementing daily-limit check + explicit record, so a request that
// must pass several caps (or later validation) does not burn quota on failure.
function dailyLimitReached(store, key, limit, dayKey) {
  const entry = store.get(key);
  return Boolean(entry && entry.dayKey === dayKey && entry.count >= limit);
}

function recordDailyUse(store, key, dayKey) {
  const entry = store.get(key);
  if (!entry || entry.dayKey !== dayKey) {
    store.set(key, { dayKey, count: 1 });
    return 1;
  }
  entry.count += 1;
  return entry.count;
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

async function callXkiroChat(env, fetchFn, messages) {
  const apiKey = String(env.XKIRO_API_KEY || "").trim();
  if (!apiKey) return null;
  const primaryModel = String(env.XKIRO_MODEL || DEFAULT_XKIRO_MODEL).trim() || DEFAULT_XKIRO_MODEL;
  const models = primaryModel === FALLBACK_XKIRO_MODEL
    ? [primaryModel]
    : [primaryModel, FALLBACK_XKIRO_MODEL];
  let lastStatus = 0;
  for (const model of models) {
    const res = await fetchWithTimeout(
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
  throw err;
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
  const submit = await fetchWithTimeout(
    fetchFn,
    XKIRO_IMAGE_GENERATIONS_URL,
    {
      method: "POST",
      headers,
      body: JSON.stringify({
        model: XKIRO_IMAGE_MODEL,
        prompt,
        n: 1,
        size: "1024x1024",
        response_format: "url",
      }),
    },
    AI_UPSTREAM_TIMEOUT_MS
  );
  const submitData = await submit.json().catch(() => null);
  if (!submit.ok) {
    // 402 = free allowance exhausted and wallet cannot cover it. Surface a
    // friendly quota error; never retry on a paid model.
    const err = new Error(`xKiro image request failed (HTTP ${submit.status})`);
    err.statusCode = submit.status === 402 || submit.status === 429 ? 429 : 502;
    err.code = submit.status === 402 ? "AI_IMAGE_FREE_LIMIT" : "AI_IMAGE_UPSTREAM";
    throw err;
  }
  const immediateUrl = extractImageUrl(submitData);
  if (immediateUrl) return { imageUrl: immediateUrl, model: XKIRO_IMAGE_MODEL };
  const jobId = extractImageJobId(submitData);
  if (!jobId) {
    const err = new Error("xKiro image job id missing");
    err.statusCode = 502;
    err.code = "AI_IMAGE_UPSTREAM";
    throw err;
  }
  const deadline = Date.now() + pollDeadlineMs;
  for (;;) {
    if (Date.now() >= deadline) {
      const err = new Error("xKiro image job timed out");
      err.statusCode = 504;
      err.code = "AI_IMAGE_TIMEOUT";
      throw err;
    }
    await new Promise((resolve) => setTimeout(resolve, pollIntervalMs));
    const poll = await fetchWithTimeout(
      fetchFn,
      `${XKIRO_IMAGE_GENERATIONS_URL}/${encodeURIComponent(jobId)}`,
      { method: "GET", headers },
      AI_UPSTREAM_TIMEOUT_MS
    );
    const data = await poll.json().catch(() => null);
    if (!poll.ok) {
      const err = new Error(`xKiro image poll failed (HTTP ${poll.status})`);
      err.statusCode = 502;
      err.code = "AI_IMAGE_UPSTREAM";
      throw err;
    }
    const status = String(data?.status || "").toLowerCase();
    if (status === "succeeded" || status === "completed" || status === "success") {
      const imageUrl = extractImageUrl(data);
      if (imageUrl) return { imageUrl, model: XKIRO_IMAGE_MODEL };
      const err = new Error("xKiro image job succeeded without a URL");
      err.statusCode = 502;
      err.code = "AI_IMAGE_UPSTREAM";
      throw err;
    }
    if (status !== "processing" && status !== "queued" && status !== "pending" && status !== "") {
      const err = new Error(`xKiro image job ended with status ${status}`);
      err.statusCode = 502;
      err.code = "AI_IMAGE_FAILED";
      throw err;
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
// - Soft per-isolate caps: per-sender minute + daily, per-recipient daily,
//   per sender->recipient pair daily, global daily; optional eventId dedupe.
// Remaining risk (honest): caps/dedupe are per-isolate best-effort, and a
// legitimate participant can still trigger template pushes within the caps
// (e.g. repeated messages in a real conversation). Exact enforcement would
// need a KV/Durable Object store or a Blaze Cloud Function trigger.
// ---------------------------------------------------------------------------

class PushConfigError extends Error {
  constructor(message) {
    super(message);
    this.name = "PushConfigError";
    this.statusCode = 501;
    this.code = "PUSH_NOT_CONFIGURED";
  }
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
  // derives the relationship server-side (deterministic DM id, ringing-call
  // query, live-stream query, friendship/follow check). Sending the exact
  // ids is still preferred — it enables group-chat messages and exact
  // content-author verification for reactions/comments.

  // Only message events may carry client text, capped and sanitized.
  const preview =
    type === "message" ? sanitizePushText(body.preview, PUSH_PREVIEW_MAX_CHARS) : "";

  return {
    type,
    recipientUid,
    targetId: target.value,
    targetKind,
    conversationId: conversation.value,
    callId: call.value,
    eventId: event.value,
    preview,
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
      "FIREBASE_SERVICE_ACCOUNT_JSON secret is not valid JSON. Paste the full service-account key file contents as the secret value."
    );
  }
  const clientEmail = String(parsed?.client_email || "").trim();
  const privateKey = String(parsed?.private_key || "");
  const projectId = String(parsed?.project_id || "").trim();
  if (!clientEmail || !privateKey.includes("PRIVATE KEY")) {
    throw new PushConfigError(
      "FIREBASE_SERVICE_ACCOUNT_JSON secret is missing client_email/private_key. Paste the full service-account key file contents as the secret value."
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

async function firestoreListDocs(ctx, path, pageSize = 20) {
  const res = await fetchWithTimeout(
    ctx.fetchFn,
    `${firestoreDocUrl(ctx, path)}?pageSize=${pageSize}`,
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
    fields: decodeFirestoreFields(doc.fields || {}),
  }));
}

// Equality-only structured query (no composite index needed for equality
// filters). filters: [[fieldPath, stringValue], ...]. Returns decoded docs.
async function firestoreRunQuery(ctx, collectionId, filters, limit = 5) {
  const url = `${FIRESTORE_API_BASE}/projects/${encodeURIComponent(ctx.projectId)}/databases/${encodeURIComponent(ctx.databaseId)}/documents:runQuery`;
  const res = await fetchWithTimeout(ctx.fetchFn, url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${ctx.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      structuredQuery: {
        from: [{ collectionId }],
        where: {
          compositeFilter: {
            op: "AND",
            filters: filters.map(([fieldPath, value]) => ({
              fieldFilter: {
                field: { fieldPath },
                op: "EQUAL",
                value: { stringValue: value },
              },
            })),
          },
        },
        limit,
      },
    }),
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

// Verifies the real relationship behind the event. Mutates req to fill in
// derived ids (conversationId/callId/targetId) when the client omitted them.
// Returns { allowed, callType, fanoutFollowers? }.
async function verifyPushRelationship(ctx, req, senderUid) {
  const { type, recipientUid } = req;
  if (type === "message") {
    const candidateIds = req.conversationId
      ? [req.conversationId]
      : [`dm_${senderUid}_${recipientUid}`, `dm_${recipientUid}_${senderUid}`];
    for (const id of candidateIds) {
      const convo = await firestoreGetDoc(ctx, `conversations/${id}`);
      const participants = Array.isArray(convo?.participantUids) ? convo.participantUids : [];
      if (participants.includes(senderUid) && participants.includes(recipientUid)) {
        req.conversationId = id;
        return { allowed: true };
      }
    }
    return { allowed: false };
  }
  if (type === "call") {
    if (req.callId) {
      const call = await firestoreGetDoc(ctx, `calls/${req.callId}`);
      return {
        allowed:
          call?.callerId === senderUid &&
          call?.calleeId === recipientUid &&
          call?.status === "ringing",
        callType: call?.callType === "video" ? "video" : "voice",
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
    if (ringing.length === 0) return { allowed: false };
    req.callId = ringing[0].id;
    return {
      allowed: true,
      callType: ringing[0].fields.callType === "video" ? "video" : "voice",
    };
  }
  if (type === "friend_request" || type === "friend_accepted") {
    // friendshipId is participantUids[0] + "_" + participantUids[1]; order varies.
    for (const id of [`${senderUid}_${recipientUid}`, `${recipientUid}_${senderUid}`]) {
      const doc = await firestoreGetDoc(ctx, `friendships/${id}`);
      if (!doc) continue;
      if (type === "friend_request") {
        return {
          allowed:
            doc.requesterId === senderUid &&
            doc.recipientId === recipientUid &&
            doc.status === "pending",
        };
      }
      return {
        allowed:
          doc.recipientId === senderUid &&
          doc.requesterId === recipientUid &&
          doc.status === "accepted",
      };
    }
    return { allowed: false };
  }
  if (type === "follow") {
    const doc = await firestoreGetDoc(ctx, `follows/${senderUid}_${recipientUid}`);
    return { allowed: doc?.followerId === senderUid && doc?.followingId === recipientUid };
  }
  if (type === "live") {
    // Resolve the host's currently-live stream (exact id if client sent one).
    let streamId = req.targetId;
    if (streamId) {
      const stream = await firestoreGetDoc(ctx, `live_streams/${streamId}`);
      if (stream?.hostId !== senderUid || stream?.status !== "live") {
        return { allowed: false };
      }
    } else {
      const live = await firestoreRunQuery(
        ctx,
        "live_streams",
        [
          ["hostId", senderUid],
          ["status", "live"],
        ],
        1
      );
      if (live.length === 0) return { allowed: false };
      streamId = live[0].id;
      req.targetId = streamId;
    }
    if (recipientUid === senderUid) {
      // Fan-out mode: notify the host's followers (bounded; Workers free
      // tier allows ~50 subrequests per invocation and each follower costs
      // a private-doc read + token list + FCM send).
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
    const follow = await firestoreGetDoc(ctx, `follows/${recipientUid}_${senderUid}`);
    return {
      allowed: follow?.followerId === recipientUid && follow?.followingId === senderUid,
    };
  }
  // reaction / comment
  if (req.targetId) {
    // Recipient must own the target content.
    const collections = req.targetKind
      ? [{ post: "posts", video: "videos", reel: "reels" }[req.targetKind]]
      : ["posts", "videos", "reels"];
    for (const collection of collections) {
      const doc = await firestoreGetDoc(ctx, `${collection}/${req.targetId}`);
      if (doc?.authorId === recipientUid) return { allowed: true };
    }
    return { allowed: false };
  }
  // No target from client: require an existing friendship or follow either
  // way, so strangers cannot template-spam arbitrary users. (Sending
  // targetId+targetKind enables exact author checks for public content.)
  for (const id of [`${senderUid}_${recipientUid}`, `${recipientUid}_${senderUid}`]) {
    const friendship = await firestoreGetDoc(ctx, `friendships/${id}`);
    if (friendship?.status === "accepted") return { allowed: true };
  }
  for (const id of [`${senderUid}_${recipientUid}`, `${recipientUid}_${senderUid}`]) {
    const follow = await firestoreGetDoc(ctx, `follows/${id}`);
    if (follow?.followerId && follow?.followingId) return { allowed: true };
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
async function deliverPushToRecipient(ctx, recipientUid, template, data, type) {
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
    const result = await sendFcmMessage(ctx, device.fields.token, template, data, type);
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

async function sendFcmMessage(ctx, deviceToken, notification, data, type) {
  const collapseKey =
    type === "call"
      ? `call_${data.callId}`
      : type === "message"
        ? `msg_${data.conversationId}`
        : `${type}_${data.senderId}`;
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
          notification,
          data,
          android: {
            priority: type === "call" || type === "message" ? "HIGH" : "NORMAL",
            ttl: type === "call" ? "60s" : "86400s",
            collapse_key: collapseKey.slice(0, 64),
          },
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

export function createWorkerHandler({
  fetchFn = fetch,
  verifyToken = null,
  nowSecondsFn = () => Math.floor(Date.now() / 1000),
  imagePollIntervalMs = AI_IMAGE_POLL_INTERVAL_MS,
  imagePollDeadlineMs = AI_IMAGE_POLL_DEADLINE_MS,
} = {}) {
  const getKeyForKid = createJwksResolver(fetchFn);
  const uidRateLimits = new Map();
  const ipRateLimits = new Map();
  const aiDailyLimits = new Map();
  const aiImageDailyLimits = new Map();
  const imageSignDailyLimits = new Map();
  const pushDailyLimits = new Map();
  const pushEventIds = new Map(); // eventId dedupe key -> dayKey (soft, per-isolate)
  const googleOAuthCache = { accessToken: null, clientEmail: null, expiresAtSeconds: 0 };

  return async function fetchHandler(request, env = {}) {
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
      path === "/push/send";
    if (isProtectedRoute) {
      const clientIp =
        request.headers.get("cf-connecting-ip") ||
        (request.headers.get("x-forwarded-for") || "").split(",")[0].trim() ||
        "unknown";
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

    if (path === "/turn-credentials" && (method === "GET" || method === "POST")) {
      try {
        const decoded = await authenticateRequest(request, env, { verifyToken, getKeyForKid, nowSecondsFn });
        const retryAfter = uidRetryAfter(decoded.uid, "turn");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);

        const payload = await fetchCloudflareTurnIceServers(env, fetchFn);
        if (!payload) {
          return jsonResponse(
            {
              error:
                "TURN Worker secrets are not configured. Set CLOUDFLARE_TURN_KEY_ID and CLOUDFLARE_TURN_API_TOKEN in Cloudflare Worker Secrets.",
            },
            503
          );
        }

        return jsonResponse(payload, 200);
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

        const creds = getCloudinaryCredentials(env);
        if (!creds) {
          return jsonResponse(
            {
              error:
                "Cloudinary Worker secrets are not configured. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET in Cloudflare Worker Secrets.",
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
          body.purpose || (body.imageId && !body.videoId ? "image" : "video")
        )
          .trim()
          .toLowerCase();
        if (purpose !== "video" && purpose !== "image") {
          return jsonResponse({ error: "purpose must be 'video' or 'image'." }, 400);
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

          const dayKey = new Date(nowSecondsFn() * 1000).toISOString().slice(0, 10);
          const perUserLimit = parsePositiveIntEnv(
            env.IMAGE_SIGN_DAILY_LIMIT_PER_USER,
            IMAGE_SIGN_DAILY_LIMIT_PER_USER,
            10000
          );
          const globalLimit = parsePositiveIntEnv(
            env.IMAGE_SIGN_DAILY_LIMIT_GLOBAL,
            IMAGE_SIGN_DAILY_LIMIT_GLOBAL,
            1000000
          );
          if (
            dailyLimitReached(imageSignDailyLimits, `user:${decoded.uid}`, perUserLimit, dayKey) ||
            dailyLimitReached(imageSignDailyLimits, "global", globalLimit, dayKey)
          ) {
            return jsonResponse(
              {
                error: "Daily image upload limit reached. Please try again tomorrow.",
                code: "IMAGE_SIGN_DAILY_LIMIT",
              },
              429
            );
          }
          const usedToday = recordDailyUse(imageSignDailyLimits, `user:${decoded.uid}`, dayKey);
          recordDailyUse(imageSignDailyLimits, "global", dayKey);

          const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
          const publicId = `tj_chatt/images/${safeUid}/${imageId}`;
          const timestamp = nowSecondsFn();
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
              remainingToday: Math.max(0, perUserLimit - usedToday),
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

        const advisoryLimitBytes =
          resourceType === "image"
            ? CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES
            : CLOUDINARY_FREE_ADVISORY_MAX_VIDEO_BYTES;

        // Optional pre-sign validation of client-declared fileSizeBytes.
        // Note: Direct uploads go straight to api.cloudinary.com, so this does not enforce actual transferred bytes.
        if (body.fileSizeBytes !== undefined && body.fileSizeBytes !== null) {
          if (
            typeof body.fileSizeBytes !== "number" ||
            !Number.isSafeInteger(body.fileSizeBytes) ||
            body.fileSizeBytes <= 0
          ) {
            return jsonResponse(
              { error: "fileSizeBytes must be a positive integer when provided." },
              400
            );
          }
          if (body.fileSizeBytes > advisoryLimitBytes) {
            const limitLabel = resourceType === "image" ? "10 MB" : "100 MB";
            return jsonResponse(
              {
                error: `Declared fileSizeBytes exceeds Cloudinary Free's ${limitLabel} ${resourceType} limit.`,
              },
              413
            );
          }
        }

        const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
        const leaf = resourceType === "image" ? "thumbnail" : "video";
        const publicId = `tj_chatt/videos/${safeUid}/${videoId}/${leaf}`;
        const timestamp = nowSecondsFn();

        const signature = await signCloudinaryParams(
          {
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
            uploadUrl: `https://api.cloudinary.com/v1_1/${encodeURIComponent(
              creds.cloudName
            )}/${resourceType}/upload`,
            maxVideoBytes: CLOUDINARY_FREE_ADVISORY_MAX_VIDEO_BYTES,
            maxImageBytes: CLOUDINARY_FREE_ADVISORY_MAX_IMAGE_BYTES,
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
        const retryAfter = uidRetryAfter(decoded.uid, "cloudinary-delete");
        if (retryAfter > 0) return rateLimitedResponse(retryAfter);

        const creds = getCloudinaryCredentials(env);
        if (!creds) {
          return jsonResponse(
            {
              error:
                "Cloudinary Worker secrets are not configured. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET in Cloudflare Worker Secrets.",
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
          body.purpose || (body.imageId && !body.videoId ? "image" : "video")
        )
          .trim()
          .toLowerCase();
        if (purpose !== "video" && purpose !== "image") {
          return jsonResponse({ error: "purpose must be 'video' or 'image'." }, 400);
        }
        if (purpose === "image") {
          const imageId = String(body.imageId || "").trim();
          if (!SAFE_ID_PATTERN.test(imageId)) {
            return jsonResponse({ error: "Invalid or missing imageId." }, 400);
          }
          const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
          const result = await destroyCloudinaryAsset({
            ...creds,
            publicId: `tj_chatt/images/${safeUid}/${imageId}`,
            resourceType: "image",
            timestamp: nowSecondsFn(),
            fetchFn,
          });
          return jsonResponse({ ok: true, results: { image: result } }, 200);
        }

        const videoId = String(body.videoId || "").trim();
        const resourceType = String(body.resourceType || "both").trim().toLowerCase();
        if (!SAFE_ID_PATTERN.test(videoId)) {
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

        const safeUid = String(decoded.uid).replace(/[^a-zA-Z0-9_-]/g, "_");
        const timestamp = nowSecondsFn();
        const results = {};

        if (resourceType === "video" || resourceType === "both") {
          results.video = await destroyCloudinaryAsset({
            ...creds,
            publicId: `tj_chatt/videos/${safeUid}/${videoId}/video`,
            resourceType: "video",
            timestamp,
            fetchFn,
          });
        }
        if (resourceType === "image" || resourceType === "both") {
          results.thumbnail = await destroyCloudinaryAsset({
            ...creds,
            publicId: `tj_chatt/videos/${safeUid}/${videoId}/thumbnail`,
            resourceType: "image",
            timestamp,
            fetchFn,
          });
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

        if (!String(env.XKIRO_API_KEY || "").trim()) {
          return jsonResponse(
            {
              error:
                "AI Worker secret is not configured. Set XKIRO_API_KEY in Cloudflare Worker Secrets.",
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

        const dayKey = new Date(nowSecondsFn() * 1000).toISOString().slice(0, 10);
        const perUserLimit = parsePositiveIntEnv(env.AI_DAILY_LIMIT_PER_USER, 20, 1000);
        const globalLimit = parsePositiveIntEnv(env.AI_DAILY_LIMIT_GLOBAL, 500, 100000);
        const userCheck = checkDailyLimit(aiDailyLimits, `user:${decoded.uid}`, perUserLimit, dayKey);
        if (!userCheck.allowed) {
          return jsonResponse(
            { error: "Daily AI limit reached. Please try again tomorrow.", code: "AI_DAILY_LIMIT" },
            429
          );
        }
        const globalCheck = checkDailyLimit(aiDailyLimits, "global", globalLimit, dayKey);
        if (!globalCheck.allowed) {
          return jsonResponse(
            { error: "TJ AI is busy today. Please try again tomorrow.", code: "AI_DAILY_LIMIT" },
            429
          );
        }

        const result = await callXkiroChat(env, fetchFn, messages);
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

        if (!String(env.XKIRO_API_KEY || "").trim()) {
          return jsonResponse(
            {
              error:
                "AI Worker secret is not configured. Set XKIRO_API_KEY in Cloudflare Worker Secrets.",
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

        const dayKey = new Date(nowSecondsFn() * 1000).toISOString().slice(0, 10);
        const userCheck = checkDailyLimit(
          aiImageDailyLimits,
          `image-user:${decoded.uid}`,
          AI_IMAGE_DAILY_LIMIT_PER_USER,
          dayKey
        );
        if (!userCheck.allowed) {
          return jsonResponse(
            {
              error: "Aaj ki free image limit khatam ho gayi hai. Kal dobara try karo.",
              code: "AI_IMAGE_DAILY_LIMIT",
            },
            429
          );
        }
        const globalCheck = checkDailyLimit(
          aiImageDailyLimits,
          "image-global",
          AI_IMAGE_DAILY_LIMIT_GLOBAL,
          dayKey
        );
        if (!globalCheck.allowed) {
          return jsonResponse(
            {
              error: "Aaj ki free images khatam ho gayi hain. Kal dobara try karo.",
              code: "AI_IMAGE_DAILY_LIMIT",
            },
            429
          );
        }

        const result = await callXkiroImage(env, fetchFn, prompt, {
          pollIntervalMs: imagePollIntervalMs,
          pollDeadlineMs: imagePollDeadlineMs,
        });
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
                "Push is not configured. Set FIREBASE_SERVICE_ACCOUNT_JSON in Cloudflare Worker Secrets.",
              code: "PUSH_NOT_CONFIGURED",
            },
            501
          );
        }

        const dayKey = new Date(nowSecondsFn() * 1000).toISOString().slice(0, 10);
        const dedupeKey = req.eventId
          ? `${decoded.uid}:${req.type}:${req.recipientUid}:${req.eventId}`
          : null;
        if (dedupeKey && pushEventIds.get(dedupeKey) === dayKey) {
          return jsonResponse({ ok: true, sent: 0, duplicate: true }, 200);
        }

        const caps = [
          {
            key: `sender:${decoded.uid}`,
            limit: parsePositiveIntEnv(
              env.PUSH_DAILY_LIMIT_PER_SENDER,
              PUSH_DAILY_LIMIT_PER_SENDER,
              100000
            ),
          },
          {
            key: `recipient:${req.recipientUid}`,
            limit: parsePositiveIntEnv(
              env.PUSH_DAILY_LIMIT_PER_RECIPIENT,
              PUSH_DAILY_LIMIT_PER_RECIPIENT,
              100000
            ),
          },
          {
            key: `pair:${decoded.uid}->${req.recipientUid}`,
            limit: PUSH_DAILY_LIMIT_PER_PAIR,
          },
          { key: "global", limit: PUSH_DAILY_LIMIT_GLOBAL },
        ];
        const isLiveFanout = req.type === "live" && req.recipientUid === decoded.uid;
        const activeCaps = isLiveFanout
          ? caps.filter((c) => c.key.startsWith("sender:") || c.key === "global")
          : caps;
        if (activeCaps.some((c) => dailyLimitReached(pushDailyLimits, c.key, c.limit, dayKey))) {
          return jsonResponse(
            { error: "Daily push limit reached.", code: "PUSH_DAILY_LIMIT" },
            429
          );
        }

        const accessToken = await getGoogleAccessToken(
          serviceAccount,
          fetchFn,
          googleOAuthCache,
          nowSecondsFn()
        );
        const ctx = {
          fetchFn,
          accessToken,
          projectId: serviceAccount.projectId,
          databaseId:
            String(env.FIRESTORE_DATABASE_ID || DEFAULT_FIRESTORE_DATABASE_ID).trim() ||
            DEFAULT_FIRESTORE_DATABASE_ID,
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

        const relationship = await verifyPushRelationship(ctx, req, decoded.uid);
        if (!relationship.allowed) {
          return jsonResponse(
            { error: "Push not allowed for this recipient.", code: "PUSH_NOT_ALLOWED" },
            403
          );
        }

        // Implicit dedupe when the client sent no eventId: one push per
        // ringing call, one live fan-out per stream per day.
        const implicitDedupeKey =
          req.type === "call" && req.callId
            ? `${decoded.uid}:call:${req.recipientUid}:${req.callId}`
            : isLiveFanout && req.targetId
              ? `${decoded.uid}:live:${req.targetId}`
              : null;
        if (implicitDedupeKey && pushEventIds.get(implicitDedupeKey) === dayKey) {
          return jsonResponse({ ok: true, sent: 0, duplicate: true }, 200);
        }
        const rememberEvent = () => {
          if (pushEventIds.size > 10000) pushEventIds.clear();
          if (dedupeKey) pushEventIds.set(dedupeKey, dayKey);
          if (implicitDedupeKey) pushEventIds.set(implicitDedupeKey, dayKey);
        };

        // Sender display name: public profile (server-side), else token claim.
        const senderProfile = await firestoreGetDoc(ctx, `public_profiles/${decoded.uid}`);
        const senderName =
          sanitizePushText(senderProfile?.displayName, 60) || decoded.name || "TJ CHATT";
        const template = buildPushTemplate(req.type, senderName, {
          preview: req.preview,
          callType: relationship.callType,
        });
        const baseData = {
          type: req.type,
          title: template.title,
          body: template.body,
          senderId: decoded.uid,
          senderName,
          targetId: req.targetId || req.conversationId || req.callId || decoded.uid,
          conversationId: req.conversationId || "",
          callId: req.callId || "",
          callType: relationship.callType || "",
        };

        if (isLiveFanout) {
          const followers = relationship.fanoutFollowers || [];
          if (followers.length === 0) {
            return jsonResponse({ ok: true, sent: 0, skipped: "no_followers" }, 200);
          }
          for (const cap of activeCaps) recordDailyUse(pushDailyLimits, cap.key, dayKey);
          rememberEvent();
          let sent = 0;
          let failed = 0;
          let recipients = 0;
          for (const followerUid of followers) {
            const pairKey = `pair:${decoded.uid}->${followerUid}`;
            const recipientKey = `recipient:${followerUid}`;
            if (
              dailyLimitReached(pushDailyLimits, pairKey, PUSH_DAILY_LIMIT_PER_PAIR, dayKey) ||
              dailyLimitReached(
                pushDailyLimits,
                recipientKey,
                PUSH_DAILY_LIMIT_PER_RECIPIENT,
                dayKey
              )
            ) {
              continue;
            }
            if ((await recipientPushGate(ctx, followerUid, decoded.uid)) !== null) continue;
            const result = await deliverPushToRecipient(
              ctx,
              followerUid,
              template,
              { ...baseData, recipientId: followerUid },
              req.type
            );
            if (result.devices === 0) continue;
            recordDailyUse(pushDailyLimits, pairKey, dayKey);
            recordDailyUse(pushDailyLimits, recipientKey, dayKey);
            recipients += 1;
            sent += result.sent;
            failed += result.failed;
          }
          return jsonResponse({ ok: true, sent, failed, recipients }, 200);
        }

        const result = await deliverPushToRecipient(
          ctx,
          req.recipientUid,
          template,
          { ...baseData, recipientId: req.recipientUid },
          req.type
        );
        if (result.devices === 0) {
          return jsonResponse({ ok: true, sent: 0, skipped: "no_tokens" }, 200);
        }
        // Count quota only once a real send has happened.
        for (const cap of activeCaps) recordDailyUse(pushDailyLimits, cap.key, dayKey);
        rememberEvent();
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

    return jsonResponse({ error: "Not found" }, 404);
  };
}

const defaultHandler = createWorkerHandler();

export default {
  async fetch(request, env, _ctx) {
    return defaultHandler(request, env);
  },
};

export {
  DEFAULT_FIREBASE_PROJECT_ID,
  GOOGLE_FIREBASE_JWKS_URL,
  FirebaseAuthError,
  activeProviderName,
  computeTtlSeconds,
  createJwksResolver,
  fetchCloudflareTurnIceServers,
  isCloudinaryConfigured,
  signCloudinaryParams,
  verifyFirebaseIdToken,
  validateAiMessages,
  validateAiImagePrompt,
  validatePushRequest,
  buildPushTemplate,
  IMAGE_ALLOWED_FORMATS,
  DEFAULT_XKIRO_MODEL,
  XKIRO_IMAGE_MODEL,
};

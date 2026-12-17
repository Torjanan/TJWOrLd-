/**
 * TJ CHATT Authenticated TURN & Cloudinary Signing Service — Cloudflare Worker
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
const MAX_AUTH_HEADER_CHARS = 8192;
const UPSTREAM_FETCH_TIMEOUT_MS = 5000;
// Per-isolate in-memory rate limits (best-effort; a KV/Durable Object binding
// can replace checkRateLimit's store later for cross-isolate enforcement).
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_PER_UID_PER_MINUTE = 30;
const RATE_LIMIT_PER_IP_PER_MINUTE = 60;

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

async function readJsonBodySafe(request) {
  const declaredLength = Number(request.headers.get("content-length") || 0);
  if (Number.isFinite(declaredLength) && declaredLength > MAX_JSON_BODY_BYTES) {
    throw new BodyTooLargeError();
  }
  try {
    const text = await request.text();
    if (text.length > MAX_JSON_BODY_BYTES) {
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

export function createWorkerHandler({
  fetchFn = fetch,
  verifyToken = null,
  nowSecondsFn = () => Math.floor(Date.now() / 1000),
} = {}) {
  const getKeyForKid = createJwksResolver(fetchFn);
  const uidRateLimits = new Map();
  const ipRateLimits = new Map();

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
      path === "/cloudinary/delete";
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
};

/**
 * Authenticated Ephemeral TURN Credential Broker for TJ CHATT.
 *
 * Security model:
 * - Verifies Firebase Auth ID Token (Authorization: Bearer <token>) before issuing credentials.
 * - Supports either HMAC-SHA1 time-limited coturn credentials (RFC 5766) OR
 *   a managed TURN provider REST API (Cloudflare Calls / Metered.ca).
 * - Keeps all TURN secrets strictly in backend environment variables, never in the APK.
 */
const http = require("node:http");
const crypto = require("node:crypto");
const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

initializeApp({ credential: applicationDefault() });

const PORT = parseInt(process.env.PORT || "8080", 10);
const TTL_SECONDS = Math.max(300, parseInt(process.env.TURN_TTL_SECONDS || "3600", 10));

const STUN_SERVERS = [
  { urls: ["stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302"] },
  { urls: ["stun:stun.cloudflare.com:3478"] },
];

function generateCoturnIceServers(uid) {
  const secret = process.env.TURN_SHARED_SECRET;
  const rawUrls = process.env.TURN_URLS;
  if (!secret || !rawUrls) return null;

  const urls = rawUrls
    .split(",")
    .map((u) => u.trim())
    .filter(Boolean);
  if (urls.length === 0) return null;

  const expiry = Math.floor(Date.now() / 1000) + TTL_SECONDS;
  const username = `${expiry}:${uid}`;
  const credential = crypto
    .createHmac("sha1", secret)
    .update(username)
    .digest("base64");

  return {
    ttl: TTL_SECONDS,
    iceServers: [
      ...STUN_SERVERS,
      {
        urls,
        username,
        credential,
      },
    ],
  };
}

async function fetchManagedProviderIceServers() {
  const apiUrl = process.env.TURN_PROVIDER_API_URL;
  const apiKey = process.env.TURN_PROVIDER_API_KEY;
  if (!apiUrl || !apiKey) return null;

  const res = await fetch(apiUrl, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ ttl: TTL_SECONDS }),
  });

  if (!res.ok) {
    throw new Error(`TURN provider error: HTTP ${res.status}`);
  }
  const data = await res.json();
  const providerServers = Array.isArray(data.iceServers) ? data.iceServers : [data.iceServers].filter(Boolean);
  return {
    ttl: TTL_SECONDS,
    iceServers: [...STUN_SERVERS, ...providerServers],
  };
}

const server = http.createServer(async (req, res) => {
  res.setHeader("Content-Type", "application/json");
  if (req.url !== "/turn-credentials" || (req.method !== "GET" && req.method !== "POST")) {
    res.writeHead(404);
    res.end(JSON.stringify({ error: "Not found" }));
    return;
  }

  try {
    const authHeader = req.headers.authorization || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      res.writeHead(401);
      res.end(JSON.stringify({ error: "Missing Firebase Authorization Bearer token." }));
      return;
    }

    const decoded = await getAuth().verifyIdToken(match[1]);
    const payload =
      generateCoturnIceServers(decoded.uid) ||
      (await fetchManagedProviderIceServers());

    if (!payload) {
      res.writeHead(503);
      res.end(
        JSON.stringify({
          error: "TURN service not configured on server (set TURN_SHARED_SECRET + TURN_URLS or TURN_PROVIDER_API_URL + TURN_PROVIDER_API_KEY).",
        })
      );
      return;
    }

    res.writeHead(200);
    res.end(JSON.stringify(payload));
  } catch (err) {
    const code = err?.code?.startsWith("auth/") ? 401 : 500;
    res.writeHead(code);
    res.end(JSON.stringify({ error: err.message || "Failed to issue TURN credentials" }));
  }
});

server.listen(PORT, () => {
  console.log(`TJ CHATT TURN broker listening on port ${PORT}`);
});

package com.example.call

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.webrtc.PeerConnection
import java.util.concurrent.TimeUnit

data class IceResolution(
    val iceServers: List<PeerConnection.IceServer>,
    val hasTurn: Boolean,
    val statusNote: String
)

/**
 * Resolves STUN + time-limited authenticated TURN ICE servers from a backend token broker
 * (`BuildConfig.TURN_CREDENTIALS_ENDPOINT`) authenticated with the user's Firebase ID Token.
 * Never hardcodes static TURN usernames, passwords, or shared secrets in the APK.
 */
object TurnCredentialProvider {
    private const val TAG = "TurnCredProvider"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedTurnServers: List<PeerConnection.IceServer> = emptyList()

    @Volatile
    private var cacheExpiresAtMs: Long = 0L

    fun defaultStunServers(): List<PeerConnection.IceServer> = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun4.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
    )

    internal fun isValidTurnEndpointUrl(rawEndpoint: String): Boolean {
        val endpoint = rawEndpoint.trim()
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) return false
        // Reject accidentally embedded userinfo (user:pass@host)
        val authority = endpoint.substringAfter("://").substringBefore("/")
        return !authority.contains("@")
    }

    fun isTurnEndpointConfigured(): Boolean =
        isValidTurnEndpointUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)

    internal fun computeSafeCacheTtlMs(ttlSeconds: Long): Long {
        val clamped = ttlSeconds.coerceIn(120L, 86_400L)
        return (clamped - 120L).coerceAtLeast(60L) * 1000L
    }

    internal fun isAuthenticatedTurnEntry(
        urls: List<String>,
        username: String?,
        credential: String?
    ): Boolean {
        if (urls.isEmpty()) return false
        val hasTurnUrl = urls.any {
            it.startsWith("turn:", ignoreCase = true) || it.startsWith("turns:", ignoreCase = true)
        }
        return hasTurnUrl && !username.isNullOrBlank() && !credential.isNullOrBlank()
    }

    suspend fun resolveIceServers(): IceResolution {
        val stunServers = defaultStunServers()
        val endpoint = BuildConfig.TURN_CREDENTIALS_ENDPOINT.trim()
        if (!isTurnEndpointConfigured()) {
            return IceResolution(
                iceServers = stunServers,
                hasTurn = false,
                statusNote = "STUN only (no TURN endpoint configured)"
            )
        }

        val now = System.currentTimeMillis()
        val existingCache = cachedTurnServers
        if (existingCache.isNotEmpty() && now < cacheExpiresAtMs) {
            return IceResolution(
                iceServers = stunServers + existingCache,
                hasTurn = true,
                statusNote = "STUN + Authenticated TURN"
            )
        }

        return try {
            val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            if (idToken.isNullOrBlank()) {
                return IceResolution(
                    iceServers = stunServers,
                    hasTurn = false,
                    statusNote = "Sign-in token unavailable for TURN; using STUN"
                )
            }

            val parsed = withContext(Dispatchers.IO) {
                val request = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Authorization", "Bearer $idToken")
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("TURN broker returned HTTP ${response.code}")
                    }
                    parseTurnResponse(bodyText)
                }
            }

            if (parsed.turnServers.isNotEmpty()) {
                val safeTtlMs = computeSafeCacheTtlMs(parsed.ttlSeconds)
                cachedTurnServers = parsed.turnServers
                cacheExpiresAtMs = System.currentTimeMillis() + safeTtlMs
                Log.d(TAG, "Fetched ${parsed.turnServers.size} authenticated TURN entries (ttl=${parsed.ttlSeconds}s)")
                IceResolution(
                    iceServers = parsed.allServers.ifEmpty { stunServers + parsed.turnServers },
                    hasTurn = true,
                    statusNote = "STUN + Authenticated TURN"
                )
            } else {
                IceResolution(
                    iceServers = stunServers,
                    hasTurn = false,
                    statusNote = "TURN broker returned no relay servers; using STUN"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch time-limited TURN credentials: ${e.message}")
            IceResolution(
                iceServers = stunServers,
                hasTurn = false,
                statusNote = "TURN fetch failed (${e.localizedMessage ?: "network error"}); using STUN"
            )
        }
    }

    internal data class ParsedTurnPayload(
        val ttlSeconds: Long,
        val turnServers: List<PeerConnection.IceServer>,
        val allServers: List<PeerConnection.IceServer>
    )

    internal fun parseTurnResponse(jsonBody: String): ParsedTurnPayload {
        val root = JSONObject(jsonBody)
        val ttl = root.optLong("ttl", 3600L).coerceIn(120L, 86_400L)
        val array = root.optJSONArray("iceServers") ?: JSONArray()
        val all = mutableListOf<PeerConnection.IceServer>()
        val turnOnly = mutableListOf<PeerConnection.IceServer>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val urls = extractUrls(item)
            if (urls.isEmpty()) continue
            val username = item.optString("username", "")
            val credential = item.optString("credential", "")
            val builder = PeerConnection.IceServer.builder(urls)
            if (username.isNotBlank() && credential.isNotBlank()) {
                builder.setUsername(username)
                builder.setPassword(credential)
            }
            val server = builder.createIceServer()
            all.add(server)
            if (isAuthenticatedTurnEntry(urls, username, credential)) {
                turnOnly.add(server)
            }
        }
        return ParsedTurnPayload(ttlSeconds = ttl, turnServers = turnOnly, allServers = all)
    }

    private fun extractUrls(item: JSONObject): List<String> {
        val urlsArray = item.optJSONArray("urls")
        if (urlsArray != null) {
            return (0 until urlsArray.length())
                .mapNotNull { urlsArray.optString(it)?.takeIf { u -> u.isNotBlank() } }
        }
        val singleUrls = item.optString("urls", "").takeIf { it.isNotBlank() }
            ?: item.optString("url", "").takeIf { it.isNotBlank() }
        return listOfNotNull(singleUrls)
    }
}

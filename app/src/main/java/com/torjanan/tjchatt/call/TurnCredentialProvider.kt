package com.torjanan.tjchatt.call

import android.util.Log
import com.torjanan.tjchatt.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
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

    internal fun normalizeTurnEndpointUrl(rawEndpoint: String): String {
        val trimmed = rawEndpoint.trim()
        if (trimmed.isEmpty()) return ""
        val afterScheme = trimmed.substringAfter("://", missingDelimiterValue = "")
        if (afterScheme.isBlank()) return trimmed
        val pathStart = afterScheme.indexOf('/')
        return when {
            pathStart == -1 -> "$trimmed/turn-credentials"
            afterScheme.substring(pathStart) == "/" -> "${trimmed.dropLast(1)}/turn-credentials"
            else -> trimmed
        }
    }

    internal fun isValidTurnEndpointUrl(rawEndpoint: String): Boolean {
        val endpoint = rawEndpoint.trim()
        val isHttps = endpoint.startsWith("https://")
        val isHttp = endpoint.startsWith("http://")
        if (!isHttps && !isHttp) return false
        // Reject accidentally embedded userinfo (user:pass@host)
        val authority = endpoint.substringAfter("://").substringBefore("/")
        if (authority.contains("@")) return false
        if (isHttps) return true
        // The request carries a Firebase bearer token, so plain HTTP is only
        // acceptable for local development (emulator / loopback).
        val host = authority.substringBefore(":").lowercase()
        return host == "10.0.2.2" || host == "localhost" || host == "127.0.0.1"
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
        val endpoint = normalizeTurnEndpointUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)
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
            val initialToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            if (initialToken.isNullOrBlank()) {
                return IceResolution(
                    iceServers = stunServers,
                    hasTurn = false,
                    statusNote = "Sign-in token unavailable for TURN; using STUN"
                )
            }

            val parsed = try {
                fetchTurnPayload(endpoint, initialToken)
            } catch (authError: UnauthorizedTurnException) {
                val refreshedToken = Firebase.auth.currentUser?.getIdToken(true)?.await()?.token
                if (refreshedToken.isNullOrBlank()) throw authError
                fetchTurnPayload(endpoint, refreshedToken)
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

    private class UnauthorizedTurnException : IllegalStateException("TURN broker returned HTTP 401")

    private suspend fun fetchTurnPayload(endpoint: String, idToken: String): ParsedTurnPayload =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(endpoint)
                .get()
                .header("Authorization", "Bearer $idToken")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (response.code == 401) {
                    throw UnauthorizedTurnException()
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException("TURN broker returned HTTP ${response.code}")
                }
                parseTurnResponse(bodyText)
            }
        }

    internal data class ParsedTurnPayload(
        val ttlSeconds: Long,
        val turnServers: List<PeerConnection.IceServer>,
        val allServers: List<PeerConnection.IceServer>
    )

    internal fun parseTurnResponse(jsonBody: String): ParsedTurnPayload {
        val root = JsonMiniParser(jsonBody).parseValue() as? Map<*, *>
            ?: throw IllegalArgumentException("TURN response root must be a JSON object")
        val rawTtl = (root["ttl"] as? Number)?.toLong() ?: 3600L
        val ttl = rawTtl.coerceIn(120L, 86_400L)

        val serverMaps: List<Map<*, *>> = when (val ice = root["iceServers"]) {
            is List<*> -> ice.filterIsInstance<Map<*, *>>()
            is Map<*, *> -> listOf(ice)
            else -> emptyList()
        }

        val all = mutableListOf<PeerConnection.IceServer>()
        val turnOnly = mutableListOf<PeerConnection.IceServer>()

        for (item in serverMaps) {
            val urls = extractUrls(item)
            if (urls.isEmpty()) continue
            val username = (item["username"] as? String).orEmpty()
            val credential = (item["credential"] as? String).orEmpty()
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

    private fun extractUrls(item: Map<*, *>): List<String> {
        val urlsValue = item["urls"] ?: item["url"]
        return when (urlsValue) {
            is List<*> -> urlsValue.mapNotNull { (it as? String)?.takeIf { u -> u.isNotBlank() } }
            is String -> listOfNotNull(urlsValue.takeIf { it.isNotBlank() })
            else -> emptyList()
        }
    }

    private class JsonMiniParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (!peek('"')) throw IllegalArgumentException("Expected object key at $pos")
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val code = src.substring(pos, pos + 4).toInt(16)
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek('-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun <T> expectLiteral(literal: String, value: T): T {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at $pos")
            }
            pos += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(c: Char): Boolean = pos < src.length && src[pos] == c

        private fun expect(c: Char) {
            if (pos >= src.length || src[pos] != c) {
                throw IllegalArgumentException("Expected '$c' at $pos")
            }
            pos++
        }
    }
}

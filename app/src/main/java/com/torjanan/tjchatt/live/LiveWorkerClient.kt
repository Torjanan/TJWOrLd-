package com.torjanan.tjchatt.live

import com.google.firebase.auth.FirebaseAuth
import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** One ICE server entry returned by the Worker for a LIVE SFU session. */
data class LiveIceServer(
    val urls: List<String>,
    val username: String? = null,
    val credential: String? = null
)

/** SFU session created by `POST /live/session`. */
data class LiveSession(
    val sessionId: String,
    val iceServers: List<LiveIceServer>
)

/** A published/subscribed track reference: SDP mid plus the host-chosen track name. */
data class LiveTrackRef(
    val mid: String,
    val trackName: String
)

/** Remote SDP handed back by the Worker (publish answer / subscribe offer). */
data class LiveRemoteDescription(
    val type: String,
    val sdp: String
)

/** Result of `POST /live/subscribe`: SFU offer plus the host tracks it carries. */
data class LiveSubscribeResult(
    val description: LiveRemoteDescription,
    val tracks: List<LiveTrackRef>
)

/**
 * Typed LIVE Worker failure. [code] carries the Worker's machine-readable
 * error code (LIVE_NOT_CONFIGURED, LIVE_BUDGET_EXHAUSTED, LIVE_NOT_PUBLISHING,
 * ...) so the room can fall back to the chat room honestly instead of
 * crashing or pretending video is on its way.
 */
class LiveWorkerException(
    val statusCode: Int,
    val code: String,
    message: String
) : IllegalStateException(message) {

    /** Host has not published (yet) — viewer may retry for a while. */
    val isNotPublishing: Boolean
        get() = code == CODE_NOT_PUBLISHING

    /**
     * Retrying right now cannot help (SFU not configured, free budget spent,
     * rate limited, bad request). The room stays a chat room.
     */
    val isTerminalFallback: Boolean
        get() = statusCode == 429 || code in TERMINAL_CODES

    companion object {
        const val CODE_NOT_CONFIGURED = "LIVE_NOT_CONFIGURED"
        const val CODE_BUDGET_EXHAUSTED = "LIVE_BUDGET_EXHAUSTED"
        const val CODE_NOT_PUBLISHING = "LIVE_NOT_PUBLISHING"
        const val CODE_NOT_SIGNED_IN = "LIVE_NOT_SIGNED_IN"
        const val CODE_BAD_RESPONSE = "LIVE_BAD_RESPONSE"
        const val CODE_NETWORK = "LIVE_NETWORK"

        private val TERMINAL_CODES = setOf(
            CODE_NOT_CONFIGURED,
            CODE_BUDGET_EXHAUSTED,
            CODE_NOT_SIGNED_IN
        )
    }
}

/**
 * Client for the TJ CHATT Worker LIVE (Cloudflare Realtime SFU) routes.
 *
 * Contract (Worker owns the SFU app secret; the APK only ever sends the
 * signed-in user's Firebase ID token):
 * - POST /live/session     {streamId, role:"host"|"viewer"} -> {sessionId, iceServers:[{urls}]}
 * - POST /live/publish     {streamId, sessionId, sdp, tracks:[{mid,trackName}]}
 *                          -> {sessionDescription:{type,sdp}}
 * - POST /live/subscribe   {streamId, sessionId}
 *                          -> {sessionDescription:{type,sdp}, tracks:[{mid,trackName}]}
 * - POST /live/renegotiate {streamId, sessionId, sdp} -> {ok:true}
 * - POST /live/close       {streamId, sessionId, mids} -> {ok:true}
 * - POST /live/kick        {streamId, targetUid} -> {ok:true, closedSessions}
 *
 * Every failure is a [LiveWorkerException] with the Worker's `code` field
 * preserved; nothing here throws raw JSON/IO exceptions at the UI layer.
 */
class LiveWorkerClient(
    private val endpointProvider: () -> String = { BuildConfig.TURN_CREDENTIALS_ENDPOINT },
    private val tokenProvider: suspend (forceRefresh: Boolean) -> String? = { forceRefresh ->
        FirebaseAuth.getInstance().currentUser
            ?.getIdToken(forceRefresh)?.await()?.token
            ?.takeIf { it.isNotBlank() }
    }
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    /** Short-timeout client so leaving a room never waits on a dead network. */
    private val closeHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun createSession(streamId: String, role: String): LiveSession {
        val body = post(
            path = PATH_SESSION,
            payload = JSONObject()
                .put("streamId", streamId)
                .put("role", role)
        )
        return parseSession(body)
    }

    suspend fun publish(
        streamId: String,
        sessionId: String,
        sdp: String,
        tracks: List<LiveTrackRef>
    ): LiveRemoteDescription {
        val body = post(
            path = PATH_PUBLISH,
            payload = buildPublishPayload(streamId, sessionId, sdp, tracks)
        )
        return parseSessionDescription(body)
    }

    suspend fun subscribe(streamId: String, sessionId: String): LiveSubscribeResult {
        val body = post(
            path = PATH_SUBSCRIBE,
            payload = JSONObject()
                .put("streamId", streamId)
                .put("sessionId", sessionId)
        )
        return parseSubscribe(body)
    }

    suspend fun renegotiate(streamId: String, sessionId: String, sdp: String) {
        post(
            path = PATH_RENEGOTIATE,
            payload = JSONObject()
                .put("streamId", streamId)
                .put("sessionId", sessionId)
                .put("sdp", sdp)
        )
    }

    /**
     * Best-effort track close on leave/end. Never throws (except coroutine
     * cancellation): if this fails the SFU drops the tracks when the
     * PeerConnection dies anyway, so the room exit must not block on it.
     */
    suspend fun closeQuietly(streamId: String, sessionId: String, mids: List<String>) {
        try {
            post(
                path = PATH_CLOSE,
                payload = JSONObject()
                    .put("streamId", streamId)
                    .put("sessionId", sessionId)
                    .put("mids", JSONArray(mids)),
                client = closeHttpClient
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Best effort only — see KDoc.
        }
    }

    /**
     * Best-effort SFU teardown for a viewer the host just kicked in
     * Firestore (kickedUserIds is written first; the Worker verifies the
     * caller is the host and the target is on that list, then closes the
     * target's SFU tracks so their video stops immediately instead of
     * playing on). Never throws (except coroutine cancellation): the
     * Firestore kick already stands even if this call fails, and the
     * Worker rechecks the kicked list on the viewer's next
     * subscribe/renegotiate and terminates the session there.
     */
    suspend fun kickViewerQuietly(streamId: String, targetUid: String) {
        try {
            post(
                path = PATH_KICK,
                payload = buildKickPayload(streamId, targetUid),
                client = closeHttpClient
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Best effort only — see KDoc.
        }
    }

    private suspend fun post(
        path: String,
        payload: JSONObject,
        client: OkHttpClient = httpClient
    ): String {
        val url = deriveLiveUrl(endpointProvider(), path)
        if (url.isBlank()) {
            throw LiveWorkerException(
                statusCode = 0,
                code = LiveWorkerException.CODE_NOT_CONFIGURED,
                message = "LIVE video service configure nahi hai."
            )
        }
        val token = tokenProvider(false)
            ?: throw LiveWorkerException(
                statusCode = 401,
                code = LiveWorkerException.CODE_NOT_SIGNED_IN,
                message = "LIVE video ke liye dobara sign in karo."
            )
        return try {
            executePost(client, url, payload, token)
        } catch (e: LiveWorkerException) {
            if (e.statusCode != 401) throw e
            // One forced-refresh retry for an expired ID token (same pattern
            // as CloudinaryUploadClient).
            val refreshed = tokenProvider(true) ?: throw e
            executePost(client, url, payload, refreshed)
        }
    }

    private suspend fun executePost(
        client: OkHttpClient,
        url: String,
        payload: JSONObject,
        firebaseIdToken: String
    ): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw parseError(response.code, bodyText)
                }
                bodyText
            }
        } catch (e: LiveWorkerException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw LiveWorkerException(
                statusCode = 0,
                code = LiveWorkerException.CODE_NETWORK,
                message = e.localizedMessage ?: "Network error. Dobara try karo."
            )
        }
    }

    companion object {
        const val PATH_SESSION = "/live/session"
        const val PATH_PUBLISH = "/live/publish"
        const val PATH_SUBSCRIBE = "/live/subscribe"
        const val PATH_RENEGOTIATE = "/live/renegotiate"
        const val PATH_CLOSE = "/live/close"
        const val PATH_KICK = "/live/kick"

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        /** Worker base URL comes from the same derivation as every other Worker route. */
        internal fun deriveLiveUrl(rawTurnEndpoint: String, path: String): String {
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else base + path
        }

        internal fun buildPublishPayload(
            streamId: String,
            sessionId: String,
            sdp: String,
            tracks: List<LiveTrackRef>
        ): JSONObject {
            val tracksJson = JSONArray()
            tracks.forEach { track ->
                tracksJson.put(
                    JSONObject()
                        .put("mid", track.mid)
                        .put("trackName", track.trackName)
                )
            }
            return JSONObject()
                .put("streamId", streamId)
                .put("sessionId", sessionId)
                .put("sdp", sdp)
                .put("tracks", tracksJson)
        }

        internal fun buildKickPayload(streamId: String, targetUid: String): JSONObject =
            JSONObject()
                .put("streamId", streamId)
                .put("targetUid", targetUid)

        internal fun parseSession(bodyText: String): LiveSession {
            val json = parseJsonObject(bodyText)
            val sessionId = json.optString("sessionId").trim()
            if (sessionId.isBlank()) {
                throw badResponse("LIVE session id nahi mila.")
            }
            val iceServers = mutableListOf<LiveIceServer>()
            val serversJson = json.optJSONArray("iceServers")
            if (serversJson != null) {
                for (i in 0 until serversJson.length()) {
                    val server = serversJson.optJSONObject(i) ?: continue
                    val urls = parseIceUrls(server)
                    if (urls.isEmpty()) continue
                    iceServers.add(
                        LiveIceServer(
                            urls = urls,
                            username = server.optString("username").takeIf { it.isNotBlank() },
                            credential = server.optString("credential").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            return LiveSession(sessionId = sessionId, iceServers = iceServers)
        }

        /** SFU answers have used both `"urls": "stun:..."` and `"urls": ["stun:..."]`. */
        private fun parseIceUrls(server: JSONObject): List<String> {
            val urlsArray = server.optJSONArray("urls")
            if (urlsArray != null) {
                return (0 until urlsArray.length())
                    .map { urlsArray.optString(it).trim() }
                    .filter { it.isNotBlank() }
            }
            val single = server.optString("urls").trim()
            return if (single.isBlank()) emptyList() else listOf(single)
        }

        internal fun parseSessionDescription(bodyText: String): LiveRemoteDescription {
            val json = parseJsonObject(bodyText)
            val description = json.optJSONObject("sessionDescription")
                ?: throw badResponse("LIVE session description nahi mila.")
            val sdp = description.optString("sdp")
            if (sdp.isBlank()) {
                throw badResponse("LIVE session description khali hai.")
            }
            return LiveRemoteDescription(
                type = description.optString("type").trim().lowercase(),
                sdp = sdp
            )
        }

        internal fun parseSubscribe(bodyText: String): LiveSubscribeResult {
            val description = parseSessionDescription(bodyText)
            val json = parseJsonObject(bodyText)
            val tracks = mutableListOf<LiveTrackRef>()
            val tracksJson = json.optJSONArray("tracks")
            if (tracksJson != null) {
                for (i in 0 until tracksJson.length()) {
                    val track = tracksJson.optJSONObject(i) ?: continue
                    val mid = track.optString("mid").trim()
                    val trackName = track.optString("trackName").trim()
                    if (mid.isNotBlank() || trackName.isNotBlank()) {
                        tracks.add(LiveTrackRef(mid = mid, trackName = trackName))
                    }
                }
            }
            return LiveSubscribeResult(description = description, tracks = tracks)
        }

        internal fun parseError(statusCode: Int, bodyText: String): LiveWorkerException {
            val json = runCatching { JSONObject(bodyText) }.getOrNull()
            val code = json?.optString("code")?.trim().orEmpty()
            val message = json?.optString("error")?.takeIf { it.isNotBlank() }
                ?: json?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "LIVE video abhi available nahi hai."
            return LiveWorkerException(
                statusCode = statusCode,
                code = code,
                message = message
            )
        }

        private fun parseJsonObject(bodyText: String): JSONObject =
            runCatching { JSONObject(bodyText) }.getOrElse {
                throw badResponse("LIVE video ka jawab samajh nahi aya.")
            }

        private fun badResponse(message: String): LiveWorkerException =
            LiveWorkerException(
                statusCode = 0,
                code = LiveWorkerException.CODE_BAD_RESPONSE,
                message = message
            )
    }
}

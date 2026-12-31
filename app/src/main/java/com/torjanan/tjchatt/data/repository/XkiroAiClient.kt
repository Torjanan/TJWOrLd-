package com.torjanan.tjchatt.data.repository

import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.data.model.AiChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class XkiroAiException(
    val statusCode: Int,
    val code: String,
    message: String
) : IllegalStateException(message)

/**
 * TJ AI chat via the TJ CHATT Cloudflare Worker (`POST /ai/chat`).
 * The xKiro API key lives only as a Worker secret — never in the APK.
 * The Worker verifies the Firebase ID token, applies per-user daily
 * limits, fixes the model/system prompt, and calls xKiro server-side.
 */
class XkiroAiClient(
    private val endpointProvider: () -> String = { BuildConfig.TURN_CREDENTIALS_ENDPOINT }
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(70, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
            .build()
    }

    suspend fun chat(
        firebaseIdToken: String,
        prompt: String,
        priorMessages: List<AiChatMessage>
    ): String = withContext(Dispatchers.IO) {
        val url = deriveAiChatUrl(endpointProvider())
        if (url.isBlank()) {
            throw XkiroAiException(0, "AI_NOT_CONFIGURED", "AI Worker endpoint is not configured.")
        }
        // Worker caps total message text at 12,000 chars; keep history well
        // under it by trimming the oldest messages first, otherwise long
        // chats always fail on the Worker route.
        val cappedPrompt = prompt.take(4000)
        val history = priorMessages
            .filter { !it.streaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(11)
            .map { msg -> (if (msg.fromUser) "user" else "assistant") to msg.text.take(2000) }
            .toMutableList()
        var totalChars = cappedPrompt.length + history.sumOf { it.second.length }
        while (totalChars > 10_000 && history.isNotEmpty()) {
            totalChars -= history.removeAt(0).second.length
        }
        val messages = JSONArray()
        history.forEach { (role, text) ->
            messages.put(JSONObject().put("role", role).put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", cappedPrompt))
        val payload = JSONObject().put("messages", messages).toString()

        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(bodyText) }.getOrNull()
            if (!response.isSuccessful) {
                throw XkiroAiException(
                    statusCode = response.code,
                    code = json?.optString("code").orEmpty(),
                    message = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "TJ AI could not reply right now."
                )
            }
            val reply = json?.optString("reply").orEmpty()
            if (reply.isBlank()) {
                throw XkiroAiException(response.code, "AI_EMPTY", "TJ AI returned an empty reply.")
            }
            reply
        }
    }

    /**
     * Image generation via Worker `POST /ai/image` (xKiro SenseNova free
     * allowance, capped server-side). Returns the generated image CDN URL.
     * The Worker polls the async xKiro job, so this call can take a while.
     */
    suspend fun generateImage(firebaseIdToken: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val url = deriveAiImageUrl(endpointProvider())
            if (url.isBlank()) {
                throw XkiroAiException(0, "AI_NOT_CONFIGURED", "AI Worker endpoint is not configured.")
            }
            val payload = JSONObject().put("prompt", prompt.take(1000)).toString()
            val request = Request.Builder()
                .url(url)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Accept", "application/json")
                .build()
            imageHttpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyText) }.getOrNull()
                if (!response.isSuccessful) {
                    throw XkiroAiException(
                        statusCode = response.code,
                        code = json?.optString("code").orEmpty(),
                        message = json?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: "Image nahi ban saki. Dobara try karo."
                    )
                }
                val imageUrl = json?.optString("imageUrl").orEmpty()
                if (!imageUrl.startsWith("https://")) {
                    throw XkiroAiException(response.code, "AI_EMPTY", "Image nahi ban saki. Dobara try karo.")
                }
                imageUrl
            }
        }

    /** Server cap claim before direct Gemini use (doc/live/chat fallback). */
    suspend fun claimGemini(firebaseIdToken: String, kind: String, sizeKb: Long = 0) =
        withContext(Dispatchers.IO) {
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(endpointProvider())
            if (base.isEmpty()) {
                throw XkiroAiException(0, "AI_NOT_CONFIGURED", "AI Worker endpoint is not configured.")
            }
            val payload = JSONObject().put("kind", kind).put("sizeKb", sizeKb).toString()
            val request = Request.Builder()
                .url("$base/ai/gemini-claim")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val json = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                    throw XkiroAiException(
                        statusCode = response.code,
                        code = json?.optString("code").orEmpty(),
                        message = json?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: "Aaj ki TJ AI limit poori ho gayi hai. Kal dobara try karo."
                    )
                }
            }
        }

    private val imageHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(150, TimeUnit.SECONDS)
            .callTimeout(160, TimeUnit.SECONDS)
            .build()
    }

    companion object {
        fun deriveAiChatUrl(rawTurnEndpoint: String): String {
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/ai/chat"
        }

        fun deriveAiImageUrl(rawTurnEndpoint: String): String {
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/ai/image"
        }
    }
}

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
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(50, TimeUnit.SECONDS)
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
        val messages = JSONArray()
        priorMessages
            .filter { !it.streaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(11)
            .forEach { msg ->
                messages.put(
                    JSONObject()
                        .put("role", if (msg.fromUser) "user" else "assistant")
                        .put("content", msg.text.take(4000))
                )
            }
        messages.put(JSONObject().put("role", "user").put("content", prompt.take(4000)))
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

    companion object {
        fun deriveAiChatUrl(rawTurnEndpoint: String): String {
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/ai/chat"
        }
    }
}

package com.torjanan.tjchatt.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Primary chat route: xKiro via the TJ CHATT Cloudflare Worker (`/ai/chat`,
 * key held only as a Worker secret, per-user daily limit server-side).
 * Falls back to Gemini via Firebase AI Logic when the Worker route is
 * unconfigured, quota-limited, or unavailable. Image generation stays on
 * Firebase. Streams multi-turn responses and generates images from Gemini via Firebase AI Logic
 * (protected by App Check & Auth). Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) as primary
 * with automatic split-timeout failover to `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL)
 * on overload, 429, 503, 504, or timeout, plus `gemini-nano-banana-2.1` for image generation.
 */
class AiAssistantRepository {
    private val systemPrompt = content {
        text(
            "You are TJ AI Assistant inside TJ CHATT DIGITAL UNIVERSE, a futuristic social, " +
                "communication, and creative workspace platform. Help users write posts and messages, " +
                "translate languages, write clean code, summarize threads, and brainstorm creative ideas " +
                "concisely, warmly, and clearly."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private suspend fun maybeRefreshAppCheck(forceRefreshAppCheck: Boolean) {
        if (!forceRefreshAppCheck) return
        val now = android.os.SystemClock.elapsedRealtime()
        val cooldownPassed = lastForceRefreshMs == Long.MIN_VALUE ||
            (now - lastForceRefreshMs) > FORCE_REFRESH_COOLDOWN_MS
        if (cooldownPassed) {
            lastForceRefreshMs = now
            try {
                withTimeout(8_000L) {
                    FirebaseAppCheck.getInstance().getAppCheckToken(true).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Fail fast on explicit App Check / rate-limit errors so Firebase.ai doesn't
                // issue a duplicate failing exchange and trigger "Too many attempts".
                val msg = e.localizedMessage.orEmpty()
                if (isAppCheckFailureMessage(msg)) {
                    throw e
                }
            }
        }
    }

    suspend fun streamReply(
        prompt: String,
        priorMessages: List<AiChatMessage> = emptyList(),
        forceRefreshAppCheck: Boolean = false,
        onStatus: (String) -> Unit = {},
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        if (Firebase.auth.currentUser == null) {
            throw IllegalStateException("Please sign in with Google before using TJ AI.")
        }

        // xKiro-via-Worker first; any failure falls through to Firebase Gemini.
        try {
            val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            if (!idToken.isNullOrBlank()) {
                onStatus("Thinking...")
                val reply = XkiroAiClient().chat(idToken, prompt, priorMessages)
                onChunk(reply)
                return@withContext reply
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "xKiro Worker route unavailable; falling back to Firebase Gemini", e)
            onChunk("")
        }

        maybeRefreshAppCheck(forceRefreshAppCheck)

        val history = priorMessages
            .filter { !it.streaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.fromUser) "user" else "model") {
                    text(msg.text)
                }
            }

        onStatus("Thinking...")
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamWithModel(
                    model = primaryModel,
                    prompt = prompt,
                    history = history,
                    onChunk = onChunk
                )
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out; failing over to $FALLBACK_MODEL_NAME", e)
            onChunk("")
            onStatus("Switching to fast model...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(
                    model = fallbackModel,
                    prompt = prompt,
                    history = history,
                    onChunk = onChunk
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
            onChunk("")
            onStatus("Model busy, switching to fast model...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(
                    model = fallbackModel,
                    prompt = prompt,
                    history = history,
                    onChunk = onChunk
                )
            }
        }
    }

    suspend fun generateImage(
        prompt: String,
        forceRefreshAppCheck: Boolean = false
    ): Bitmap = withContext(Dispatchers.IO) {
        if (Firebase.auth.currentUser == null) {
            throw IllegalStateException("Please sign in with Google before generating images with TJ AI.")
        }

        maybeRefreshAppCheck(forceRefreshAppCheck)

        withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(prompt)
            val generatedBitmap = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
            generatedBitmap ?: throw IllegalStateException(
                "TJ AI did not return an image for this prompt. Try refining your description."
            )
        }
    }

    private suspend fun streamWithModel(
        model: GenerativeModel,
        prompt: String,
        history: List<Content>,
        onChunk: (String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        chat.sendMessageStream(prompt).collect { chunk ->
            val text = chunk.text
            if (!text.isNullOrEmpty()) {
                accumulated.append(text)
                onChunk(accumulated.toString())
            }
        }
        if (accumulated.isNotBlank()) {
            return accumulated.toString()
        }

        val fallbackChat = model.startChat(history = history)
        val unary = fallbackChat.sendMessage(prompt)
        return unary.text.orEmpty()
    }

    internal companion object {
        private const val TAG = "AiAssistantRepo"
        const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
        const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
            "try again later"
        )

        private const val FORCE_REFRESH_COOLDOWN_MS = 10_000L

        @Volatile
        private var lastForceRefreshMs: Long = Long.MIN_VALUE

        fun isTransientAiFailure(e: Throwable): Boolean {
            if (e is RequestTimeoutException || e is QuotaExceededException) {
                return true
            }
            if (e is ServerException) {
                return isTransientMessage(e.message.orEmpty())
            }
            return false
        }

        internal fun isAppCheckFailureMessage(rawMessage: String): Boolean {
            val lower = rawMessage.lowercase()
            return "app check" in lower ||
                "appcheck" in lower ||
                "attestation" in lower ||
                "too many attempts" in lower ||
                "debug token" in lower ||
                ("403" in lower && "permission_denied" !in lower)
        }

        internal fun isTransientMessage(rawMessage: String): Boolean {
            val message = rawMessage.lowercase()
            if ("app check" in message || "appcheck" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
    }
}

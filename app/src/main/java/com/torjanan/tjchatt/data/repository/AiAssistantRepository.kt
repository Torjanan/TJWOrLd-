package com.torjanan.tjchatt.data.repository

import android.util.Log
import com.torjanan.tjchatt.core.UploadedDocFile
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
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
import org.json.JSONObject

data class ExtractedDocMetric(
    val label: String,
    val value: String
)

data class ExtractedDocData(
    val documentTitle: String,
    val documentType: String,
    val executiveSummary: String,
    val keyPoints: List<String>,
    val entitiesAndMetrics: List<ExtractedDocMetric>,
    val actionItems: List<String>
)

data class LiveVoicePreset(
    val id: String,
    val label: String,
    val tone: String
)

/**
 * Primary chat route: xKiro via the TJ CHATT Cloudflare Worker (`/ai/chat`, key held only
 * as a Worker secret), falling back to Firebase Gemini. Streams multi-turn responses,
 * document analysis, structured extraction, image generation (Worker/xKiro free route),
 * and Gemini Live bidirectional voice sessions via Firebase AI Logic (protected by App Check & Auth).
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) as primary with automatic split-timeout failover
 * to `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL).
 */
class AiAssistantRepository {
    private val systemPrompt = content {
        text(
            "You are TJ AI Assistant inside TJ CHATT DIGITAL UNIVERSE, a futuristic social, " +
                "communication, and creative workspace platform. Help users write posts and messages, " +
                "translate languages, analyze documents, write clean code, summarize threads, and " +
                "brainstorm creative ideas concisely, warmly, and clearly."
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

    private fun createStructuredDocModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = Schema.obj(
                    mapOf(
                        "documentTitle" to Schema.string("Clear title or subject of the uploaded file"),
                        "documentType" to Schema.string("Document category such as Report, Invoice, Deck, Spreadsheet, Contract, or Notes"),
                        "executiveSummary" to Schema.string("Concise 2-4 sentence summary grounded strictly in the uploaded file"),
                        "keyPoints" to Schema.array(Schema.string("Key bullet takeaway grounded in the file")),
                        "entitiesAndMetrics" to Schema.array(
                            Schema.obj(
                                mapOf(
                                    "label" to Schema.string("Field, person, date, or metric name"),
                                    "value" to Schema.string("Exact value from the document")
                                ),
                                listOf("label", "value")
                            )
                        ),
                        "actionItems" to Schema.array(Schema.string("Recommended next steps or action items mentioned in the document"))
                    ),
                    listOf("documentTitle", "documentType", "executiveSummary", "keyPoints", "entitiesAndMetrics", "actionItems")
                )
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

    private val primaryStructuredDocModel by lazy {
        createStructuredDocModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackStructuredDocModel by lazy {
        createStructuredDocModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun createLiveModel(
        voiceName: String,
        forceRefreshAppCheck: Boolean = false
    ): LiveGenerativeModel {
        if (Firebase.auth.currentUser == null) {
            throw IllegalStateException("Please sign in with Google before starting TJ Live AI.")
        }
        maybeRefreshAppCheck(forceRefreshAppCheck)

        val liveConfig = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice(resolveLiveVoicePreset(voiceName)))
            inputAudioTranscription = AudioTranscriptionConfig()
            outputAudioTranscription = AudioTranscriptionConfig()
        }
        val liveSystemPrompt = content {
            text(
                "You are TJ Live AI, a warm, natural real-time voice companion inside TJ CHATT DIGITAL UNIVERSE. " +
                    "Keep spoken replies concise, conversational, helpful, and easy to listen to."
            )
        }
        return Firebase.ai.liveModel(
            modelName = LIVE_MODEL_NAME,
            generationConfig = liveConfig,
            systemInstruction = liveSystemPrompt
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

    /** Worker cap claim; throws with clear message when daily cap hit,
     *  so Gemini is never called past the server limit. */
    suspend fun claimGeminiOrThrow(kind: String, sizeKb: Long = 0) {
        val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
        if (idToken.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before using TJ AI.")
        }
        XkiroAiClient().claimGemini(idToken, kind, sizeKb)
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

        // xKiro-via-Worker first. Definitive Worker errors (daily limit,
        // quota, not configured) are shown to the user as-is; only
        // transient failures fall through to Firebase Gemini, and the
        // Worker reason is kept if Gemini fails too.
        var xkiroFailure: String? = null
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
        } catch (e: XkiroAiException) {
            val definitive = e.statusCode == 429 || e.statusCode == 503 ||
                e.code.contains("LIMIT", ignoreCase = true) ||
                e.code.contains("QUOTA", ignoreCase = true) ||
                e.code.contains("NOT_CONFIGURED", ignoreCase = true)
            if (definitive) throw e
            xkiroFailure = e.message
            Log.w(TAG, "xKiro Worker route unavailable; falling back to Firebase Gemini", e)
            onChunk("")
        } catch (e: Exception) {
            xkiroFailure = e.localizedMessage
            Log.w(TAG, "xKiro Worker route unavailable; falling back to Firebase Gemini", e)
            onChunk("")
        }

        claimGeminiOrThrow("chat")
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
                val workerReason = xkiroFailure?.takeIf { it.isNotBlank() }
                if (workerReason != null) {
                    throw IllegalStateException(
                        "TJ AI could not reply. Worker: $workerReason " +
                            "Gemini: ${e.localizedMessage ?: "unavailable"}"
                    )
                }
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

    suspend fun streamDocumentAnalysis(
        doc: UploadedDocFile,
        questionPrompt: String,
        priorDocHistory: List<AiChatMessage> = emptyList(),
        forceRefreshAppCheck: Boolean = false,
        onStatus: (String) -> Unit = {},
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        if (Firebase.auth.currentUser == null) {
            throw IllegalStateException("Please sign in with Google before analyzing documents with TJ AI.")
        }

        claimGeminiOrThrow("doc", doc.inlineBytes.size / 1024L)
        maybeRefreshAppCheck(forceRefreshAppCheck)

        val docContent = buildDocumentPromptContent(doc, questionPrompt, priorDocHistory)
        onStatus("Analyzing ${doc.fileName}...")
        try {
            withTimeout(DOC_PRIMARY_TIMEOUT_MS) {
                streamContentWithModel(primaryModel, docContent, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary doc analysis timed out; failing over to $FALLBACK_MODEL_NAME", e)
            onChunk("")
            onStatus("Switching to fast doc analyzer...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamContentWithModel(fallbackModel, docContent, onChunk)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary doc analysis hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
            onChunk("")
            onStatus("Doc model busy, switching to fast model...")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamContentWithModel(fallbackModel, docContent, onChunk)
            }
        }
    }

    suspend fun extractDocumentStructuredData(
        doc: UploadedDocFile,
        forceRefreshAppCheck: Boolean = false
    ): ExtractedDocData = withContext(Dispatchers.IO) {
        if (Firebase.auth.currentUser == null) {
            throw IllegalStateException("Please sign in with Google before extracting document data.")
        }
        claimGeminiOrThrow("doc", doc.inlineBytes.size / 1024L)
        maybeRefreshAppCheck(forceRefreshAppCheck)

        val extractionContent = content(role = "user") {
            inlineData(doc.inlineBytes, doc.sendMimeType)
            text(
                "Analyze this uploaded ${doc.extension.uppercase()} document ('${doc.fileName}', ${doc.formattedSize}) " +
                    "and extract its title, document type, concise executive summary, key points, key entities/metrics " +
                    "(such as totals, dates, names, percentages, IDs), and action items. Strictly use facts present in the file."
            )
        }

        val rawJson = try {
            withTimeout(DOC_PRIMARY_TIMEOUT_MS) {
                collectJsonStream(primaryStructuredDocModel, extractionContent)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary structured extraction timed out; failing over to $FALLBACK_MODEL_NAME", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectJsonStream(fallbackStructuredDocModel, extractionContent)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary structured extraction transient error; failing over to $FALLBACK_MODEL_NAME", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectJsonStream(fallbackStructuredDocModel, extractionContent)
            }
        }

        parseExtractedDocDataJson(rawJson, fallbackTitle = doc.fileName)
    }

    private fun buildDocumentPromptContent(
        doc: UploadedDocFile,
        questionPrompt: String,
        priorDocHistory: List<AiChatMessage>
    ): Content {
        val recentContext = priorDocHistory
            .filter { !it.streaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(6)
            .joinToString("\n") { msg ->
                val speaker = if (msg.fromUser) "User" else "Assistant"
                "$speaker: ${msg.text.take(600)}"
            }
        val promptBody = buildString {
            append("Uploaded document: ").append(doc.fileName)
            append(" (").append(doc.extension.uppercase()).append(", ").append(doc.formattedSize).append(").\n")
            append("Answer strictly grounded in the uploaded document content. If a requested detail does not appear in the file, state that clearly.\n\n")
            if (recentContext.isNotBlank()) {
                append("Recent conversation context about this document:\n")
                append(recentContext)
                append("\n\n")
            }
            append("User request: ").append(questionPrompt)
        }
        return content(role = "user") {
            inlineData(doc.inlineBytes, doc.sendMimeType)
            text(promptBody)
        }
    }

    private suspend fun streamContentWithModel(
        model: GenerativeModel,
        docContent: Content,
        onChunk: (String) -> Unit
    ): String {
        val accumulated = StringBuilder()
        model.generateContentStream(docContent).collect { chunk ->
            val text = chunk.text
            if (!text.isNullOrEmpty()) {
                accumulated.append(text)
                onChunk(accumulated.toString())
            }
        }
        if (accumulated.isNotBlank()) {
            return accumulated.toString()
        }
        val unary = model.generateContent(docContent)
        return unary.text.orEmpty()
    }

    private suspend fun collectJsonStream(
        model: GenerativeModel,
        docContent: Content
    ): String {
        val sb = StringBuilder()
        model.generateContentStream(docContent).collect { chunk ->
            sb.append(chunk.text.orEmpty())
        }
        val result = sb.toString().trim()
        if (result.isNotBlank()) return result
        return model.generateContent(docContent).text.orEmpty().trim()
    }

    /**
     * Image generation via the Worker `/ai/image` route (xKiro SenseNova
     * free allowance, capped server-side). The old Gemini image model has
     * no free tier and only produced quota errors, so it is gone — no paid
     * image path remains reachable. Returns the image CDN URL.
     */
    suspend fun generateImage(prompt: String): String = withContext(Dispatchers.IO) {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google before generating images with TJ AI.")
        val idToken = user.getIdToken(false).await()?.token
        if (idToken.isNullOrBlank()) {
            throw IllegalStateException("Authentication required. Please sign in with Google again.")
        }
        withTimeout(IMAGE_TIMEOUT_MS) {
            XkiroAiClient().generateImage(idToken, prompt)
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
        // Image generation model lives server-side in the Worker
        // (sensenova/sensenova-u1.5-lite, free allowance). No image model
        // is called from the app, so no paid Gemini image path exists.
        // Stable Live model (Agent 2 verified 2026-12-26: Firebase AI Logic
        // supported, Gemini Developer API free tier, no card). Preview model
        // hata diya: woh band ho sakta tha aur billing mang sakta tha.
        const val LIVE_MODEL_NAME = "gemini-4-live"
        // Free tier quota poore project par shared hai (per-user nahi), is
        // liye app-side lock: ek user roz itni sessions, ek session itni
        // lambi. Security note: ye client cap hai, reinstall se reset ho
        // sakta hai; asal taala Spark free tier hai (billing link nahi,
        // quota khatam to request rukti hai, bill nahi aata).
        const val LIVE_DAILY_SESSION_CAP = 10
        const val LIVE_SESSION_MAX_MS = 10 * 60 * 1000L

        fun isLiveDailyCapReached(sessionsToday: Int): Boolean =
            sessionsToday >= LIVE_DAILY_SESSION_CAP

        fun liveUsageKey(uid: String, dayKey: String): String =
            "live_sessions_${uid}_$dayKey"

        /** Sirf maloom preset chalega; ajnabi naam par pehla preset. */
        fun resolveLiveVoicePreset(voiceName: String): String =
            LIVE_VOICE_PRESETS.firstOrNull { it.id == voiceName }?.id
                ?: LIVE_VOICE_PRESETS.first().id
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val DOC_PRIMARY_TIMEOUT_MS = 32_000L
        private const val FALLBACK_TIMEOUT_MS = 40_000L
        private const val IMAGE_TIMEOUT_MS = 170_000L

        val LIVE_VOICE_PRESETS = listOf(
            LiveVoicePreset("Puck", "Puck", "Upbeat & Crisp"),
            LiveVoicePreset("Aoede", "Aoede", "Warm & Clear"),
            LiveVoicePreset("Kore", "Kore", "Calm & Balanced"),
            LiveVoicePreset("Fenrir", "Fenrir", "Deep & Bold"),
            LiveVoicePreset("Zephyr", "Zephyr", "Bright & Friendly")
        )

        fun parseExtractedDocDataJson(rawJson: String, fallbackTitle: String = "Document"): ExtractedDocData {
            val obj = JSONObject(rawJson.trim())
            val title = obj.optString("documentTitle").ifBlank { fallbackTitle }
            val type = obj.optString("documentType").ifBlank { "Document" }
            val summary = obj.optString("executiveSummary")

            val keyPointsArray = obj.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (keyPointsArray != null) {
                    for (i in 0 until keyPointsArray.length()) {
                        val item = keyPointsArray.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            val metricsArray = obj.optJSONArray("entitiesAndMetrics")
            val metrics = buildList {
                if (metricsArray != null) {
                    for (i in 0 until metricsArray.length()) {
                        val mObj = metricsArray.optJSONObject(i) ?: continue
                        val label = mObj.optString("label").trim()
                        val value = mObj.optString("value").trim()
                        if (label.isNotEmpty() && value.isNotEmpty()) {
                            add(ExtractedDocMetric(label = label, value = value))
                        }
                    }
                }
            }

            val actionsArray = obj.optJSONArray("actionItems")
            val actionItems = buildList {
                if (actionsArray != null) {
                    for (i in 0 until actionsArray.length()) {
                        val item = actionsArray.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            return ExtractedDocData(
                documentTitle = title,
                documentType = type,
                executiveSummary = summary,
                keyPoints = keyPoints,
                entitiesAndMetrics = metrics,
                actionItems = actionItems
            )
        }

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

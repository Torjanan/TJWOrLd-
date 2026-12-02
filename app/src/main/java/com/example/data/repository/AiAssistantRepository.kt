package com.example.data.repository

import com.example.data.model.AiChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Streams multi-turn responses from Gemini via Firebase AI Logic (protected by App Check & Auth),
 * with explicit App Check verification and automatic unary fallback if SSE streaming stalls on slow networks.
 */
class AiAssistantRepository {
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are TJ AI Assistant inside TJ CHATT, a social and messaging platform. " +
                        "Help users write messages, translate languages, summarize conversations or posts, " +
                        "and brainstorm ideas concisely, warmly, and clearly."
                )
            }
        )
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

        if (forceRefreshAppCheck) {
            val now = android.os.SystemClock.elapsedRealtime()
            if ((now - lastForceRefreshMs) > 60_000L) {
                lastForceRefreshMs = now
                try {
                    withTimeout(8_000L) {
                        FirebaseAppCheck.getInstance().getAppCheckToken(true).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Let Firebase.ai report exact attestation status or proceed with cached token
                }
            }
        }

        val history = priorMessages
            .filter { !it.streaming && it.text.isNotBlank() && it.id != "welcome" }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.fromUser) "user" else "model") {
                    text(msg.text)
                }
            }

        onStatus("Thinking...")
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        var streamStalled = false

        try {
            withTimeout(45_000L) {
                coroutineScope {
                    var gotFirstChunk = false
                    var streamJob: Job? = null
                    val watchdogJob = launch {
                        delay(18_000L)
                        if (!gotFirstChunk) {
                            streamStalled = true
                            streamJob?.cancel()
                        }
                    }
                    streamJob = launch {
                        chat.sendMessageStream(prompt).collect { chunk ->
                            val text = chunk.text.orEmpty()
                            if (text.isNotEmpty()) {
                                gotFirstChunk = true
                                watchdogJob.cancel()
                                accumulated.append(text)
                                onChunk(accumulated.toString())
                            }
                        }
                    }
                    streamJob.join()
                    watchdogJob.cancel()
                }
            }
        } catch (e: TimeoutCancellationException) {
            if (accumulated.isBlank()) {
                streamStalled = true
            } else {
                return@withContext accumulated.toString()
            }
        }

        if (accumulated.isNotBlank()) {
            return@withContext accumulated.toString()
        }

        // Fallback to unary request when stream stalled or produced no text chunks.
        if (streamStalled || accumulated.isBlank()) {
            onStatus("Fetching direct response...")
            val fallbackChat = model.startChat(history = history)
            val response = withTimeout(25_000L) {
                fallbackChat.sendMessage(prompt)
            }
            return@withContext response.text.orEmpty()
        }

        accumulated.toString()
    }

    private companion object {
        @Volatile
        private var lastForceRefreshMs: Long = 0L
    }
}

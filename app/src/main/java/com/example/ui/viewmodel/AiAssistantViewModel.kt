package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.AppCheckDiagnostic
import com.example.core.diagnoseAppCheck
import com.example.core.getLocalAppCheckDebugTokenOrNull
import com.example.data.model.AiChatMessage
import com.example.data.repository.AiAssistantRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Generating(val statusText: String = "Thinking...") : AiUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val failedPrompt: String? = null
    ) : AiUiState
}

/**
 * ViewModel for TJ AI Assistant powered by Firebase AI Logic streaming + App Check diagnostics.
 */
class AiAssistantViewModel(
    private val repository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Hello! I'm TJ AI Assistant. Ask me anything — write posts, translate messages, summarize threads, or brainstorm ideas!"
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _appCheckDiagnostic = MutableStateFlow<AppCheckDiagnostic?>(null)
    val appCheckDiagnostic: StateFlow<AppCheckDiagnostic?> = _appCheckDiagnostic.asStateFlow()

    private var generationJob: Job? = null
    private var activeAssistantMsgId: String? = null

    fun refreshAppCheckDiagnostic(context: Context, forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _appCheckDiagnostic.value = diagnoseAppCheck(context, forceRefresh = forceRefresh)
        }
    }

    fun sendPrompt(context: Context, userText: String, forceRefreshAppCheck: Boolean = false) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _uiState.value is AiUiState.Generating) return

        val priorHistory = _messages.value
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = trimmed
        )
        val assistantMsgId = UUID.randomUUID().toString()
        activeAssistantMsgId = assistantMsgId
        val placeholderMsg = AiChatMessage(
            id = assistantMsgId,
            fromUser = false,
            text = "",
            streaming = true
        )
        _messages.update { it + userMsg + placeholderMsg }
        _uiState.value = AiUiState.Generating("Thinking...")

        generationJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamReply(
                    prompt = trimmed,
                    priorMessages = priorHistory,
                    forceRefreshAppCheck = forceRefreshAppCheck,
                    onStatus = { status ->
                        if (_uiState.value is AiUiState.Generating) {
                            _uiState.value = AiUiState.Generating(status)
                        }
                    },
                    onChunk = { partialText ->
                        _messages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = partialText, streaming = true)
                                } else {
                                    msg
                                }
                            }
                        }
                    }
                )
                if (finalReply.isBlank()) {
                    _messages.update { list -> list.filterNot { it.id == assistantMsgId } }
                    _uiState.value = AiUiState.Error(
                        message = "TJ AI returned an empty response. Please try again.",
                        failedPrompt = trimmed
                    )
                } else {
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = finalReply, streaming = false)
                            } else {
                                msg
                            }
                        }
                    }
                    _uiState.value = AiUiState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _messages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _uiState.value = AiUiState.Error(
                    message = "Request timed out. Check your internet connection and tap Retry.",
                    failedPrompt = trimmed
                )
            } catch (e: CancellationException) {
                _messages.update { list -> list.filterNot { it.id == assistantMsgId && it.text.isBlank() } }
                if (_uiState.value is AiUiState.Generating) {
                    _uiState.value = AiUiState.Idle
                }
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _messages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _uiState.value = mapErrorToUiState(context, e, trimmed)
            } finally {
                if (activeAssistantMsgId == assistantMsgId) {
                    activeAssistantMsgId = null
                }
            }
        }
    }

    fun cancelGeneration() {
        val pendingId = activeAssistantMsgId
        generationJob?.cancel()
        generationJob = null
        if (pendingId != null) {
            _messages.update { list ->
                list.mapNotNull { msg ->
                    if (msg.id == pendingId) {
                        if (msg.text.isBlank()) null else msg.copy(streaming = false)
                    } else msg
                }
            }
        }
        _uiState.value = AiUiState.Idle
    }

    fun retryLastFailed(context: Context) {
        val failed = (_uiState.value as? AiUiState.Error)?.failedPrompt ?: return
        sendPrompt(context, failed, forceRefreshAppCheck = true)
    }

    private fun mapErrorToUiState(
        context: Context,
        e: Throwable,
        prompt: String
    ): AiUiState.Error {
        val raw = buildString {
            append(e.localizedMessage ?: e.javaClass.simpleName)
            e.cause?.localizedMessage?.let { append(" ").append(it) }
        }
        val lower = raw.lowercase()
        val localToken = getLocalAppCheckDebugTokenOrNull(context)

        if (lower.contains("too many attempts")) {
            val msg = if (BuildConfig.DEBUG) {
                "Firebase App Check temporarily rate-limited this device ('Too many attempts'). Wait about 1 minute, make sure your device debug token is added in Firebase Console -> App Check -> Apps -> Manage debug tokens, then tap Retry."
            } else {
                "Security verification was temporarily rate-limited. Wait about 1 minute and tap Retry."
            }
            return AiUiState.Error(
                message = msg,
                isAppCheckError = true,
                debugTokenUuid = localToken,
                failedPrompt = prompt
            )
        }

        val isAppCheck = lower.contains("403") ||
            lower.contains("app check") ||
            lower.contains("appcheck") ||
            lower.contains("attestation") ||
            lower.contains("firebase-appcheck")

        if (isAppCheck) {
            val msg = if (BuildConfig.DEBUG) {
                "Firebase App Check rejected this debug APK request. Register this phone's debug token UUID in Firebase Console -> App Check -> Apps -> TJ CHATT -> Manage debug tokens, or install a signed Release build."
            } else {
                "Firebase App Check verification failed. Ensure Google Play / reCAPTCHA App Check is active for this signed release."
            }
            return AiUiState.Error(
                message = msg,
                isAppCheckError = true,
                debugTokenUuid = localToken,
                failedPrompt = prompt
            )
        }

        if (lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted")) {
            return AiUiState.Error(
                message = "TJ AI quota limit reached temporarily. Please wait a minute and try again.",
                failedPrompt = prompt
            )
        }

        if (lower.contains("401") || lower.contains("unauthenticated") || lower.contains("sign in")) {
            return AiUiState.Error(
                message = "Authentication required. Please sign out and sign in with Google again.",
                failedPrompt = prompt
            )
        }

        if (e is IOException || lower.contains("unable to resolve host") || lower.contains("network") || lower.contains("unavailable")) {
            return AiUiState.Error(
                message = "Network connection unavailable. Check Wi-Fi or mobile data and tap Retry.",
                failedPrompt = prompt
            )
        }

        return AiUiState.Error(
            message = raw.ifBlank { "Unable to reach TJ AI right now." },
            failedPrompt = prompt
        )
    }

    fun clearError() {
        if (_uiState.value is AiUiState.Error) {
            _uiState.value = AiUiState.Idle
        }
    }

    private companion object {
        const val TAG = "AiAssistantVM"
    }
}

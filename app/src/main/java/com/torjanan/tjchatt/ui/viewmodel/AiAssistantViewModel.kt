package com.torjanan.tjchatt.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.core.diagnoseAppCheck
import com.torjanan.tjchatt.core.getFirebaseAppIdentity
import com.torjanan.tjchatt.core.getLocalAppCheckDebugTokenOrNull
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.data.repository.AiAssistantRepository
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

enum class AiWorkspaceMode(val label: String, val hint: String) {
    CHAT("Chat", "Ask TJ AI anything..."),
    IMAGE_GEN("Image Gen", "Describe an image for TJ AI to create..."),
    WRITING("Writing", "Describe what to write, polish, or caption..."),
    TRANSLATE("Translate", "Paste text and target language (Urdu, Pashto, Arabic, English...)"),
    CODING("Coding", "Ask for Kotlin, Compose, Python, JS, or bug fixes..."),
    CREATIVE("Creative", "Brainstorm 3D universe ideas, stories, or scripts...")
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Generating(val statusText: String = "Thinking...") : AiUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val firebaseProjectId: String? = null,
        val firebaseAppId: String? = null,
        val failedPrompt: String? = null
    ) : AiUiState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data class Generating(val prompt: String) : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val firebaseProjectId: String? = null,
        val firebaseAppId: String? = null,
        val failedPrompt: String? = null
    ) : ImageGenUiState
}

/**
 * ViewModel for TJ AI Workspace powered by Firebase AI Logic streaming + real image generation
 * + App Check diagnostics.
 */
class AiAssistantViewModel(
    private val repository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(AiWorkspaceMode.CHAT)
    val selectedMode: StateFlow<AiWorkspaceMode> = _selectedMode.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Welcome to TJ AI Studio! Switch between Chat, Image Gen, Writing, Translate, Coding, and Creative tools anytime."
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _appCheckDiagnostic = MutableStateFlow<AppCheckDiagnostic?>(null)
    val appCheckDiagnostic: StateFlow<AppCheckDiagnostic?> = _appCheckDiagnostic.asStateFlow()

    private var generationJob: Job? = null
    private var imageGenerationJob: Job? = null
    private var activeAssistantMsgId: String? = null
    private var lastAttemptFailedAppCheck: Boolean = false

    fun selectMode(mode: AiWorkspaceMode) {
        _selectedMode.value = mode
    }

    fun refreshAppCheckDiagnostic(context: Context, forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val diag = diagnoseAppCheck(context, forceRefresh = forceRefresh)
            _appCheckDiagnostic.value = diag
            if (diag.tokenVerified) {
                lastAttemptFailedAppCheck = false
            }
        }
    }

    fun sendPrompt(context: Context, userText: String, forceRefreshAppCheck: Boolean = false) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return

        if (_selectedMode.value == AiWorkspaceMode.IMAGE_GEN) {
            generateAiImage(context, trimmed, forceRefreshAppCheck)
            return
        }

        if (_uiState.value is AiUiState.Generating) return

        val modePrefix = when (_selectedMode.value) {
            AiWorkspaceMode.WRITING -> "[Writing Studio Mode] "
            AiWorkspaceMode.TRANSLATE -> "[Translation Mode] "
            AiWorkspaceMode.CODING -> "[Coding Assistant Mode] "
            AiWorkspaceMode.CREATIVE -> "[Creative Studio Mode] "
            else -> ""
        }
        val modelPrompt = modePrefix + trimmed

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

        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck

        generationJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamReply(
                    prompt = modelPrompt,
                    priorMessages = priorHistory,
                    forceRefreshAppCheck = shouldForceRefresh,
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
                    lastAttemptFailedAppCheck = false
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
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _uiState.value = mapped
            } finally {
                if (activeAssistantMsgId == assistantMsgId) {
                    activeAssistantMsgId = null
                }
            }
        }
    }

    fun generateAiImage(
        context: Context,
        promptText: String,
        forceRefreshAppCheck: Boolean = false
    ) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() || _imageGenState.value is ImageGenUiState.Generating) return

        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        _imageGenState.value = ImageGenUiState.Generating(trimmed)
        imageGenerationJob = viewModelScope.launch {
            try {
                val bitmap = repository.generateImage(
                    prompt = trimmed,
                    forceRefreshAppCheck = shouldForceRefresh
                )
                lastAttemptFailedAppCheck = false
                _imageGenState.value = ImageGenUiState.Success(bitmap = bitmap, prompt = trimmed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageGenState.value = ImageGenUiState.Error(
                    message = "Image generation timed out. Check your connection and tap Retry.",
                    failedPrompt = trimmed
                )
            } catch (e: CancellationException) {
                if (_imageGenState.value is ImageGenUiState.Generating) {
                    _imageGenState.value = ImageGenUiState.Idle
                }
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Firebase AI image generation failed", e)
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _imageGenState.value = ImageGenUiState.Error(
                    message = mapped.message,
                    isAppCheckError = mapped.isAppCheckError,
                    debugTokenUuid = mapped.debugTokenUuid,
                    firebaseProjectId = mapped.firebaseProjectId,
                    firebaseAppId = mapped.firebaseAppId,
                    failedPrompt = mapped.failedPrompt
                )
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

    fun cancelImageGeneration() {
        imageGenerationJob?.cancel()
        imageGenerationJob = null
        if (_imageGenState.value is ImageGenUiState.Generating) {
            _imageGenState.value = ImageGenUiState.Idle
        }
    }

    fun retryLastFailed(context: Context) {
        val failed = (_uiState.value as? AiUiState.Error)?.failedPrompt ?: return
        sendPrompt(context, failed, forceRefreshAppCheck = true)
    }

    fun retryFailedImage(context: Context) {
        val failed = (_imageGenState.value as? ImageGenUiState.Error)?.failedPrompt ?: return
        generateAiImage(context, failed, forceRefreshAppCheck = true)
    }

    fun clearError() {
        if (_uiState.value is AiUiState.Error) {
            _uiState.value = AiUiState.Idle
        }
    }

    fun clearImageError() {
        if (_imageGenState.value is ImageGenUiState.Error) {
            _imageGenState.value = ImageGenUiState.Idle
        }
    }

    private fun mapErrorToUiState(
        context: Context,
        e: Throwable,
        prompt: String
    ): AiUiState.Error {
        val raw = buildString {
            append(e.localizedMessage ?: e.javaClass.simpleName)
            e.cause?.localizedMessage?.let { causeMsg ->
                if (causeMsg.isNotBlank() && !contains(causeMsg)) {
                    append(" (").append(causeMsg).append(")")
                }
            }
        }.trim()
        val lower = raw.lowercase()
        val localToken = getLocalAppCheckDebugTokenOrNull(context)
        val (projectId, appId) = getFirebaseAppIdentity(context)

        if (lower.contains("too many attempts")) {
            val msg = if (BuildConfig.DEBUG) {
                "App Check rate-limited token exchange ('Too many attempts'). Wait ~1 minute, verify the Device Debug Token below is saved under Project $projectId -> App Check -> Apps -> $appId, then tap Verify Token or Retry."
            } else {
                "Security verification was temporarily rate-limited. Wait about 1 minute and tap Retry."
            }
            return AiUiState.Error(
                message = msg,
                isAppCheckError = true,
                debugTokenUuid = localToken,
                firebaseProjectId = projectId,
                firebaseAppId = appId,
                failedPrompt = prompt
            )
        }

        val isApiOrBillingIssue = lower.contains("has not been used") ||
            lower.contains("is disabled") ||
            lower.contains("billing") ||
            lower.contains("blaze") ||
            lower.contains("generative language") ||
            lower.contains("ai logic api")
        if (isApiOrBillingIssue) {
            return AiUiState.Error(
                message = "Firebase AI service reported a project configuration/billing restriction: ${raw.take(200)}",
                isAppCheckError = false,
                debugTokenUuid = null,
                failedPrompt = prompt
            )
        }

        val isExplicitAppCheck = lower.contains("app check") ||
            lower.contains("appcheck") ||
            lower.contains("attestation") ||
            lower.contains("firebase-appcheck") ||
            lower.contains("app_check")
        val is403AppCheck = lower.contains("403") && !lower.contains("permission_denied")

        if (isExplicitAppCheck || is403AppCheck) {
            val detail = raw.take(160)
            val msg = if (BuildConfig.DEBUG) {
                "App Check attestation did not pass ($detail). Register this Device Debug Token under Firebase Project $projectId (App ID $appId), then tap Verify Token or Retry."
            } else {
                "App Check verification failed ($detail). Ensure reCAPTCHA / Play Integrity App Check is enabled for this signed build."
            }
            return AiUiState.Error(
                message = msg,
                isAppCheckError = true,
                debugTokenUuid = localToken,
                firebaseProjectId = projectId,
                firebaseAppId = appId,
                failedPrompt = prompt
            )
        }

        if (lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("resource exhausted")) {
            return AiUiState.Error(
                message = "TJ AI quota limit reached temporarily. Please wait a minute and tap Retry.",
                failedPrompt = prompt
            )
        }

        if (lower.contains("overloaded") || lower.contains("high demand") || lower.contains("503") || lower.contains("504") || lower.contains("try again later")) {
            return AiUiState.Error(
                message = "TJ AI servers are experiencing high demand right now. Please wait a few seconds and tap Retry.",
                failedPrompt = prompt
            )
        }

        if (lower.contains("401") || lower.contains("unauthenticated") || lower.contains("sign in")) {
            return AiUiState.Error(
                message = "Authentication required. Please sign out and sign in with Google again.",
                failedPrompt = prompt
            )
        }

        if (e is IOException || lower.contains("unable to resolve host") || lower.contains("network") || lower.contains("failed to connect")) {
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

    private companion object {
        const val TAG = "AiAssistantVM"
    }
}

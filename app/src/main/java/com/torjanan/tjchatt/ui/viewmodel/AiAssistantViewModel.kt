package com.torjanan.tjchatt.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.DocumentParserHelper
import com.torjanan.tjchatt.core.UploadedDocFile
import com.torjanan.tjchatt.core.diagnoseAppCheck
import com.torjanan.tjchatt.core.getFirebaseAppIdentity
import com.torjanan.tjchatt.core.getLocalAppCheckDebugTokenOrNull
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.data.repository.AiAssistantRepository
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Generating(val statusText: String = "Thinking...") : AiUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val firebaseProjectId: String? = null,
        val firebaseAppId: String? = null,
        val failedPrompt: String? = null,
        // "chat", "image" or "doc" — so Retry repeats the same kind of work.
        val failedKind: String = "chat"
    ) : AiUiState
}

sealed interface LiveAiUiState {
    data object Disconnected : LiveAiUiState
    data class Connecting(val voiceName: String) : LiveAiUiState
    data class Active(
        val voiceName: String,
        val liveUserTranscript: String = "",
        val liveAiTranscript: String = "",
        val isAiSpeaking: Boolean = false
    ) : LiveAiUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val firebaseProjectId: String? = null,
        val firebaseAppId: String? = null
    ) : LiveAiUiState
}

/**
 * ViewModel for the single TJ AI chat (WhatsApp Meta AI style): ONE thread
 * where everything happens — text chat (xKiro free models via Worker),
 * image generation (xKiro SenseNova free allowance via Worker, image bubble
 * in the thread), document attach + analysis in the thread, and Gemini
 * Live voice opened from the same screen. There are no separate
 * Chat/Live/Docs/Image/Writing/Translate/Coding sections anymore.
 */
@OptIn(PublicPreviewAPI::class)
class AiAssistantViewModel(
    private val repository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Salam! Main TJ AI hoon. Yahi ek chat mein sab kaam hoga — sawal poochho, " +
                    "\"image banao\" likho to tasveer bana dunga, + se document lagao to samjha dunga, " +
                    "aur upar wale button se Live Voice par baat bhi kar sakte ho."
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _attachedDocument = MutableStateFlow<UploadedDocFile?>(null)
    val attachedDocument: StateFlow<UploadedDocFile?> = _attachedDocument.asStateFlow()

    private val _selectedLiveVoice = MutableStateFlow(AiAssistantRepository.LIVE_VOICE_PRESETS.first().id)
    val selectedLiveVoice: StateFlow<String> = _selectedLiveVoice.asStateFlow()

    private val _liveState = MutableStateFlow<LiveAiUiState>(LiveAiUiState.Disconnected)
    val liveState: StateFlow<LiveAiUiState> = _liveState.asStateFlow()

    private val _liveTranscripts = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val liveTranscripts: StateFlow<List<AiChatMessage>> = _liveTranscripts.asStateFlow()

    private val _appCheckDiagnostic = MutableStateFlow<AppCheckDiagnostic?>(null)
    val appCheckDiagnostic: StateFlow<AppCheckDiagnostic?> = _appCheckDiagnostic.asStateFlow()

    private var generationJob: Job? = null
    private var activeAssistantMsgId: String? = null
    private var liveSessionJob: Job? = null
    private var liveTimeoutJob: Job? = null
    private var activeLiveSession: LiveSession? = null
    private var lastAttemptFailedAppCheck: Boolean = false
    private var pendingUserTurnBuffer: String = ""
    private var pendingAiTurnBuffer: String = ""

    fun selectLiveVoice(voiceId: String) {
        _selectedLiveVoice.value = voiceId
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

    private fun appendUserBubble(text: String, attachmentName: String? = null) {
        _messages.update {
            it + AiChatMessage(
                id = UUID.randomUUID().toString(),
                fromUser = true,
                text = text,
                attachmentName = attachmentName
            )
        }
    }

    private fun appendAssistantPlaceholder(): String {
        val id = UUID.randomUUID().toString()
        activeAssistantMsgId = id
        _messages.update {
            it + AiChatMessage(id = id, fromUser = false, text = "", streaming = true)
        }
        return id
    }

    private fun updateAssistantBubble(id: String, text: String, streaming: Boolean, imageUrl: String? = null) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == id) {
                    msg.copy(text = text, streaming = streaming, imageUrl = imageUrl ?: msg.imageUrl)
                } else msg
            }
        }
    }

    private fun removeAssistantBubble(id: String) {
        _messages.update { list -> list.filterNot { it.id == id } }
    }

    fun attachDocumentFromUri(context: Context, uri: Uri) {
        if (_uiState.value is AiUiState.Generating) return
        _uiState.value = AiUiState.Generating("File parh raha hoon...")
        generationJob = viewModelScope.launch {
            try {
                val loadedDoc = withContext(Dispatchers.IO) {
                    DocumentParserHelper.loadFromUri(context, uri)
                }
                _attachedDocument.value = loadedDoc
                appendUserBubble(
                    text = loadedDoc.fileName,
                    attachmentName = "${loadedDoc.extension.uppercase()} • ${loadedDoc.formattedSize}"
                )
                _messages.update {
                    it + AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        fromUser = false,
                        text = "File mil gayi: ${loadedDoc.fileName}. ${loadedDoc.previewNote}. " +
                            "Ab is ke baare mein kuch bhi poochho — summary, key points, dates, sab yahi chat mein milega. " +
                            "Normal chat ke liye upar file wale chip se file hata do."
                    )
                }
                _uiState.value = AiUiState.Idle
            } catch (e: CancellationException) {
                if (_uiState.value is AiUiState.Generating) _uiState.value = AiUiState.Idle
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to read document URI", e)
                _uiState.value = AiUiState.Error(
                    message = e.localizedMessage ?: "Ye file nahi parh saka. Doosri file try karo."
                )
            }
        }
    }

    fun clearAttachedDocument() {
        _attachedDocument.value = null
    }

    /**
     * Single entry point for the one TJ AI chat. Routing is predictable:
     * explicit image request (or + > Image banao) -> image bubble;
     * document attached -> answer about that document;
     * otherwise normal free chat (writing/translate/coding are just prompts).
     */
    fun sendPrompt(
        context: Context,
        userText: String,
        forceImage: Boolean = false,
        forceRefreshAppCheck: Boolean = false
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _uiState.value is AiUiState.Generating) return
        when {
            forceImage || isImageRequest(trimmed) ->
                generateAiImage(context, trimmed, forceRefreshAppCheck)
            _attachedDocument.value != null ->
                askAboutDocument(context, trimmed, forceRefreshAppCheck)
            else -> sendChatPrompt(context, trimmed, forceRefreshAppCheck)
        }
    }

    private fun sendChatPrompt(context: Context, trimmed: String, forceRefreshAppCheck: Boolean) {
        val priorHistory = _messages.value
        appendUserBubble(trimmed)
        val assistantMsgId = appendAssistantPlaceholder()
        _uiState.value = AiUiState.Generating("Thinking...")
        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        generationJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamReply(
                    prompt = trimmed,
                    priorMessages = priorHistory,
                    forceRefreshAppCheck = shouldForceRefresh,
                    onStatus = { status ->
                        if (_uiState.value is AiUiState.Generating) {
                            _uiState.value = AiUiState.Generating(status)
                        }
                    },
                    onChunk = { partialText ->
                        updateAssistantBubble(assistantMsgId, partialText, streaming = true)
                    }
                )
                if (finalReply.isBlank()) {
                    removeAssistantBubble(assistantMsgId)
                    _uiState.value = AiUiState.Error(
                        message = "TJ AI returned an empty response. Please try again.",
                        failedPrompt = trimmed,
                        failedKind = "chat"
                    )
                } else {
                    lastAttemptFailedAppCheck = false
                    updateAssistantBubble(assistantMsgId, finalReply, streaming = false)
                    _uiState.value = AiUiState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                removeAssistantBubble(assistantMsgId)
                _uiState.value = AiUiState.Error(
                    message = "Request timed out. Check your internet connection and tap Retry.",
                    failedPrompt = trimmed,
                    failedKind = "chat"
                )
            } catch (e: CancellationException) {
                _messages.update { list ->
                    list.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                }
                if (_uiState.value is AiUiState.Generating) _uiState.value = AiUiState.Idle
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "AI generation failed", e)
                removeAssistantBubble(assistantMsgId)
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _uiState.value = mapped.copy(failedKind = "chat")
            } finally {
                if (activeAssistantMsgId == assistantMsgId) activeAssistantMsgId = null
            }
        }
    }

    private fun generateAiImage(context: Context, trimmed: String, forceRefreshAppCheck: Boolean) {
        appendUserBubble(trimmed)
        val assistantMsgId = appendAssistantPlaceholder()
        updateAssistantBubble(assistantMsgId, "Image bana raha hoon, thoda intezaar karo...", streaming = true)
        _uiState.value = AiUiState.Generating("Image bana raha hoon...")
        generationJob = viewModelScope.launch {
            try {
                val imageUrl = repository.generateImage(prompt = trimmed)
                lastAttemptFailedAppCheck = false
                updateAssistantBubble(
                    assistantMsgId,
                    "Ye lo, image tayyar hai.",
                    streaming = false,
                    imageUrl = imageUrl
                )
                _uiState.value = AiUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                removeAssistantBubble(assistantMsgId)
                _uiState.value = AiUiState.Error(
                    message = "Image banne mein zyada time lag gaya. Thodi dair baad dobara try karo.",
                    failedPrompt = trimmed,
                    failedKind = "image"
                )
            } catch (e: CancellationException) {
                removeAssistantBubble(assistantMsgId)
                if (_uiState.value is AiUiState.Generating) _uiState.value = AiUiState.Idle
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Image generation failed", e)
                removeAssistantBubble(assistantMsgId)
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _uiState.value = mapped.copy(failedKind = "image")
            } finally {
                if (activeAssistantMsgId == assistantMsgId) activeAssistantMsgId = null
            }
        }
    }

    private fun askAboutDocument(context: Context, trimmed: String, forceRefreshAppCheck: Boolean) {
        val doc = _attachedDocument.value ?: return
        val priorHistory = _messages.value
        appendUserBubble(trimmed)
        val assistantMsgId = appendAssistantPlaceholder()
        _uiState.value = AiUiState.Generating("Analyzing ${doc.fileName}...")
        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        generationJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamDocumentAnalysis(
                    doc = doc,
                    questionPrompt = trimmed,
                    priorDocHistory = priorHistory,
                    forceRefreshAppCheck = shouldForceRefresh,
                    onStatus = { status ->
                        if (_uiState.value is AiUiState.Generating) {
                            _uiState.value = AiUiState.Generating(status)
                        }
                    },
                    onChunk = { partialText ->
                        updateAssistantBubble(assistantMsgId, partialText, streaming = true)
                    }
                )
                if (finalReply.isBlank()) {
                    removeAssistantBubble(assistantMsgId)
                    _uiState.value = AiUiState.Error(
                        message = "TJ AI returned an empty response for this document.",
                        failedPrompt = trimmed,
                        failedKind = "doc"
                    )
                } else {
                    lastAttemptFailedAppCheck = false
                    updateAssistantBubble(assistantMsgId, finalReply, streaming = false)
                    _uiState.value = AiUiState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document analysis timed out", e)
                removeAssistantBubble(assistantMsgId)
                _uiState.value = AiUiState.Error(
                    message = "Document analysis timed out. Check your connection and tap Retry.",
                    failedPrompt = trimmed,
                    failedKind = "doc"
                )
            } catch (e: CancellationException) {
                _messages.update { list ->
                    list.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                }
                if (_uiState.value is AiUiState.Generating) _uiState.value = AiUiState.Idle
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Document analysis failed", e)
                removeAssistantBubble(assistantMsgId)
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _uiState.value = mapped.copy(failedKind = "doc")
            } finally {
                if (activeAssistantMsgId == assistantMsgId) activeAssistantMsgId = null
            }
        }
    }

    fun extractStructuredDataFromDocument(context: Context) {
        val doc = _attachedDocument.value ?: run {
            _uiState.value = AiUiState.Error("Pehle + se ek document lagao, phir data nikalo.")
            return
        }
        if (_uiState.value is AiUiState.Generating) return
        appendUserBubble("Is file ka data nikalo")
        val assistantMsgId = appendAssistantPlaceholder()
        _uiState.value = AiUiState.Generating("Data nikaal raha hoon...")
        val shouldForceRefresh = lastAttemptFailedAppCheck
        generationJob = viewModelScope.launch {
            try {
                val data = repository.extractDocumentStructuredData(
                    doc = doc,
                    forceRefreshAppCheck = shouldForceRefresh
                )
                lastAttemptFailedAppCheck = false
                val text = buildString {
                    append(data.documentTitle)
                    if (data.documentType.isNotBlank()) append(" (").append(data.documentType).append(")")
                    if (data.executiveSummary.isNotBlank()) append("\n\n").append(data.executiveSummary)
                    if (data.keyPoints.isNotEmpty()) {
                        append("\n\nKey points:")
                        data.keyPoints.forEach { append("\n• ").append(it) }
                    }
                    if (data.entitiesAndMetrics.isNotEmpty()) {
                        append("\n\nImportant data:")
                        data.entitiesAndMetrics.forEach { append("\n• ").append(it.label).append(": ").append(it.value) }
                    }
                    if (data.actionItems.isNotEmpty()) {
                        append("\n\nAction items:")
                        data.actionItems.forEach { append("\n• ").append(it) }
                    }
                }
                updateAssistantBubble(assistantMsgId, text, streaming = false)
                _uiState.value = AiUiState.Idle
            } catch (e: CancellationException) {
                removeAssistantBubble(assistantMsgId)
                if (_uiState.value is AiUiState.Generating) _uiState.value = AiUiState.Idle
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Structured extraction failed", e)
                removeAssistantBubble(assistantMsgId)
                val mapped = mapErrorToUiState(context, e, "Is file ka data nikalo")
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _uiState.value = mapped.copy(failedKind = "doc")
            } finally {
                if (activeAssistantMsgId == assistantMsgId) activeAssistantMsgId = null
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
                        if (msg.text.isBlank() || msg.imageUrl == null && msg.streaming) {
                            if (msg.text.isBlank()) null else msg.copy(streaming = false)
                        } else msg.copy(streaming = false)
                    } else msg
                }
            }
        }
        _uiState.value = AiUiState.Idle
    }

    fun retryLastFailed(context: Context) {
        val error = _uiState.value as? AiUiState.Error ?: return
        val failed = error.failedPrompt ?: return
        if (error.failedKind == "doc" && _attachedDocument.value == null) {
            _uiState.value = AiUiState.Error(
                message = "File hat gayi hai. Dobara file lagao, phir sawal poochho."
            )
            return
        }
        // Remove the failed user bubble so retry does not duplicate it
        // in the chat or in the history sent to the model.
        _messages.update { list ->
            val idx = list.indexOfLast { it.fromUser && it.text == failed }
            if (idx < 0) list else list.filterIndexed { i, _ -> i != idx }
        }
        _uiState.value = AiUiState.Idle
        sendPrompt(
            context = context,
            userText = failed,
            forceImage = error.failedKind == "image",
            forceRefreshAppCheck = true
        )
    }

    fun clearError() {
        if (_uiState.value is AiUiState.Error) {
            _uiState.value = AiUiState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveTimeoutJob?.cancel()
        liveSessionJob?.cancel()
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
        }
    }

    fun startLiveSession(context: Context, forceRefreshAppCheck: Boolean = false) {
        if (_liveState.value is LiveAiUiState.Connecting || _liveState.value is LiveAiUiState.Active) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _liveState.value = LiveAiUiState.Error(
                message = "Microphone permission is required for Live Voice. Please allow microphone access and try again."
            )
            return
        }

        // Per-user daily cap: free quota poore project par shared hai,
        // ek banda sab ka hissa na kha jaye.
        val livePrefs = context.getSharedPreferences(LIVE_USAGE_PREFS, Context.MODE_PRIVATE)
        val liveUid = FirebaseAuth.getInstance().currentUser?.uid ?: "signed-out"
        val liveDay = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val liveKey = AiAssistantRepository.liveUsageKey(liveUid, liveDay)
        if (AiAssistantRepository.isLiveDailyCapReached(livePrefs.getInt(liveKey, 0))) {
            _liveState.value = LiveAiUiState.Error(
                message = "Aaj ki Live Voice limit poori ho gayi hai " +
                    "(${AiAssistantRepository.LIVE_DAILY_SESSION_CAP} sessions). Kal dobara try karo."
            )
            return
        }

        AudioNotePlayer.stop()
        val voice = AiAssistantRepository.resolveLiveVoicePreset(_selectedLiveVoice.value)
        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        pendingUserTurnBuffer = ""
        pendingAiTurnBuffer = ""
        _liveState.value = LiveAiUiState.Connecting(voice)

        liveSessionJob = viewModelScope.launch {
            try {
                // Server cap (reinstall-proof); SharedPreferences is only a hint.
                repository.claimGeminiOrThrow("live")
                val model = repository.createLiveModel(
                    voiceName = voice,
                    forceRefreshAppCheck = shouldForceRefresh
                )
                val session = withTimeout(20_000L) {
                    model.connect()
                }
                activeLiveSession = session
                lastAttemptFailedAppCheck = false
                livePrefs.edit()
                    .putInt(liveKey, livePrefs.getInt(liveKey, 0) + 1)
                    .apply()
                _liveState.value = LiveAiUiState.Active(voiceName = voice)
                // Session ki max muddat: waqt poora ho to khud band,
                // taake bhooli hui session quota na khaati rahe.
                liveTimeoutJob?.cancel()
                liveTimeoutJob = viewModelScope.launch {
                    delay(AiAssistantRepository.LIVE_SESSION_MAX_MS)
                    if (_liveState.value is LiveAiUiState.Active) {
                        flushPendingLiveTurns()
                        liveSessionJob?.cancel()
                        liveSessionJob = null
                        cleanupLiveSessionInternal()
                        _liveState.value = LiveAiUiState.Error(
                            message = "Live Voice session ki max muddat " +
                                "(${AiAssistantRepository.LIVE_SESSION_MAX_MS / 60000} minute) poori ho gayi. " +
                                "Chaho to dobara start kar lo."
                        )
                    }
                }
                session.startAudioConversation(
                    functionCallHandler = null,
                    transcriptHandler = { input, output ->
                        handleLiveTranscripts(
                            inputText = input?.text,
                            outputText = output?.text
                        )
                    },
                    goAwayHandler = { _ ->
                        stopLiveSession()
                    },
                    enableInterruptions = true
                )
            } catch (e: CancellationException) {
                cleanupLiveSessionInternal()
                if (_liveState.value is LiveAiUiState.Connecting) {
                    _liveState.value = LiveAiUiState.Disconnected
                }
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Gemini Live connection failed", e)
                cleanupLiveSessionInternal()
                val mapped = mapErrorToUiState(context, e, "Live Voice")
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _liveState.value = LiveAiUiState.Error(
                    message = mapped.message,
                    isAppCheckError = mapped.isAppCheckError,
                    debugTokenUuid = mapped.debugTokenUuid,
                    firebaseProjectId = mapped.firebaseProjectId,
                    firebaseAppId = mapped.firebaseAppId
                )
            }
        }
    }

    fun stopLiveSession() {
        flushPendingLiveTurns()
        liveTimeoutJob?.cancel()
        liveTimeoutJob = null
        liveSessionJob?.cancel()
        liveSessionJob = null
        viewModelScope.launch(NonCancellable) {
            cleanupLiveSessionInternal()
            _liveState.value = LiveAiUiState.Disconnected
        }
    }

    fun sendLiveTextMessage(context: Context, text: String) {
        val trimmed = text.trim()
        val session = activeLiveSession
        if (trimmed.isEmpty()) return
        if (session == null || session.isClosed() || _liveState.value !is LiveAiUiState.Active) {
            _liveState.value = LiveAiUiState.Error("Start a Live Voice session first to send real-time messages.")
            return
        }
        viewModelScope.launch {
            try {
                flushPendingLiveTurns()
                _liveTranscripts.update {
                    it + AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        fromUser = true,
                        text = trimmed
                    )
                }
                session.send(trimmed, turnComplete = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Failed sending live text", e)
                val mapped = mapErrorToUiState(context, e, trimmed)
                _liveState.value = LiveAiUiState.Error(
                    message = mapped.message,
                    isAppCheckError = mapped.isAppCheckError,
                    debugTokenUuid = mapped.debugTokenUuid,
                    firebaseProjectId = mapped.firebaseProjectId,
                    firebaseAppId = mapped.firebaseAppId
                )
            }
        }
    }

    fun clearLiveError() {
        if (_liveState.value is LiveAiUiState.Error) {
            _liveState.value = LiveAiUiState.Disconnected
        }
    }

    fun clearLiveTranscripts() {
        pendingUserTurnBuffer = ""
        pendingAiTurnBuffer = ""
        _liveTranscripts.value = emptyList()
    }

    private fun handleLiveTranscripts(inputText: String?, outputText: String?) {
        val inText = inputText?.trim().orEmpty()
        val outText = outputText?.trim().orEmpty()

        if (inText.isNotEmpty()) {
            if (pendingAiTurnBuffer.isNotBlank()) {
                val aiTurn = pendingAiTurnBuffer.trim()
                pendingAiTurnBuffer = ""
                _liveTranscripts.update { list ->
                    if (list.lastOrNull()?.let { !it.fromUser && it.text == aiTurn } == true) list
                    else list + AiChatMessage(id = UUID.randomUUID().toString(), fromUser = false, text = aiTurn)
                }
            }
            pendingUserTurnBuffer = mergeTranscriptSegment(pendingUserTurnBuffer, inText)
        }

        if (outText.isNotEmpty()) {
            if (pendingUserTurnBuffer.isNotBlank()) {
                val userTurn = pendingUserTurnBuffer.trim()
                pendingUserTurnBuffer = ""
                _liveTranscripts.update { list ->
                    if (list.lastOrNull()?.let { it.fromUser && it.text == userTurn } == true) list
                    else list + AiChatMessage(id = UUID.randomUUID().toString(), fromUser = true, text = userTurn)
                }
            }
            pendingAiTurnBuffer = mergeTranscriptSegment(pendingAiTurnBuffer, outText)
        }

        val current = _liveState.value
        if (current is LiveAiUiState.Active) {
            _liveState.value = current.copy(
                liveUserTranscript = pendingUserTurnBuffer,
                liveAiTranscript = pendingAiTurnBuffer,
                isAiSpeaking = pendingAiTurnBuffer.isNotBlank()
            )
        }
    }

    private fun flushPendingLiveTurns() {
        val u = pendingUserTurnBuffer.trim()
        val a = pendingAiTurnBuffer.trim()
        pendingUserTurnBuffer = ""
        pendingAiTurnBuffer = ""
        if (u.isEmpty() && a.isEmpty()) return
        _liveTranscripts.update { current ->
            val updated = current.toMutableList()
            if (u.isNotEmpty() && updated.lastOrNull()?.let { it.fromUser && it.text == u } != true) {
                updated.add(AiChatMessage(id = UUID.randomUUID().toString(), fromUser = true, text = u))
            }
            if (a.isNotEmpty() && updated.lastOrNull()?.let { !it.fromUser && it.text == a } != true) {
                updated.add(AiChatMessage(id = UUID.randomUUID().toString(), fromUser = false, text = a))
            }
            updated
        }
    }

    private suspend fun cleanupLiveSessionInternal() {
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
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

    internal companion object {
        private const val TAG = "AiAssistantVM"
        private const val LIVE_USAGE_PREFS = "tj_live_voice_usage"

        private val IMAGE_NOUNS = listOf(
            "image", "photo", "picture", "tasveer", "tasvir", "pic", "poster",
            "logo", "wallpaper", "drawing", "artwork", "painting"
        )
        private val IMAGE_VERBS = listOf(
            "banao", "bana do", "bana kar", "banado", "make", "create",
            "generate", "draw", "design karo", "bana"
        )

        /**
         * Predictable image-request detection (English + Roman Urdu):
         * an image noun together with a make/draw verb, e.g.
         * "image banao", "ek tasveer bana do", "draw a cat photo".
         * Plain questions about images stay normal chat.
         */
        fun isImageRequest(text: String): Boolean {
            val lower = " ${text.lowercase().trim()} "
            val hasNoun = IMAGE_NOUNS.any { noun ->
                lower.contains(" $noun ") || lower.contains(" $noun,") ||
                    lower.contains(" $noun.") || lower.contains(" $noun:")
            }
            if (!hasNoun) return false
            return IMAGE_VERBS.any { verb -> lower.contains(verb) }
        }

        fun mergeTranscriptSegment(existing: String, incoming: String): String {
            val cur = existing.trim()
            val next = incoming.trim()
            if (cur.isEmpty()) return next
            if (next.isEmpty()) return cur
            if (next.startsWith(cur)) return next
            if (cur.endsWith(next)) return cur
            val joiner = if (next.first() in listOf('.', ',', '!', '?', ':', ';', '\'', '’')) "" else " "
            return "$cur$joiner$next"
        }
    }
}

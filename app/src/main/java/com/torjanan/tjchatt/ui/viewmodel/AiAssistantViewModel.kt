package com.torjanan.tjchatt.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import com.torjanan.tjchatt.data.repository.ExtractedDocData
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class AiWorkspaceMode(val label: String, val hint: String) {
    CHAT("Chat", "Ask TJ AI anything..."),
    LIVE("Live Voice", "Send a quick message to Live AI..."),
    DOCS("Docs & Files", "Ask a question about the uploaded file..."),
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

sealed interface DocExtractionUiState {
    data object Idle : DocExtractionUiState
    data class Extracting(val fileName: String) : DocExtractionUiState
    data class Success(val data: ExtractedDocData) : DocExtractionUiState
    data class Error(
        val message: String,
        val isAppCheckError: Boolean = false,
        val debugTokenUuid: String? = null,
        val firebaseProjectId: String? = null,
        val firebaseAppId: String? = null
    ) : DocExtractionUiState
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
 * ViewModel for TJ AI Workspace powered by Firebase AI Logic:
 * - Multi-turn Chat / Writing / Translate / Coding / Creative streaming
 * - Gemini Live real-time bidirectional voice + live transcription
 * - Document & File Analyzer (PDF, DOCX, XLSX, PPTX) + structured Schema JSON extraction
 * - AI Image Studio + App Check diagnostics
 */
@OptIn(PublicPreviewAPI::class)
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
                text = "Welcome to TJ AI Studio! Switch between Chat, Live Voice, Docs & Files, Image Gen, Writing, Translate, Coding, and Creative tools anytime."
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _attachedDocument = MutableStateFlow<UploadedDocFile?>(null)
    val attachedDocument: StateFlow<UploadedDocFile?> = _attachedDocument.asStateFlow()

    private val _docMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val docMessages: StateFlow<List<AiChatMessage>> = _docMessages.asStateFlow()

    private val _docUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val docUiState: StateFlow<AiUiState> = _docUiState.asStateFlow()

    private val _docExtractionState = MutableStateFlow<DocExtractionUiState>(DocExtractionUiState.Idle)
    val docExtractionState: StateFlow<DocExtractionUiState> = _docExtractionState.asStateFlow()

    private val _selectedLiveVoice = MutableStateFlow(AiAssistantRepository.LIVE_VOICE_PRESETS.first().id)
    val selectedLiveVoice: StateFlow<String> = _selectedLiveVoice.asStateFlow()

    private val _liveState = MutableStateFlow<LiveAiUiState>(LiveAiUiState.Disconnected)
    val liveState: StateFlow<LiveAiUiState> = _liveState.asStateFlow()

    private val _liveTranscripts = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val liveTranscripts: StateFlow<List<AiChatMessage>> = _liveTranscripts.asStateFlow()

    private val _appCheckDiagnostic = MutableStateFlow<AppCheckDiagnostic?>(null)
    val appCheckDiagnostic: StateFlow<AppCheckDiagnostic?> = _appCheckDiagnostic.asStateFlow()

    private var generationJob: Job? = null
    private var docAnalysisJob: Job? = null
    private var docExtractionJob: Job? = null
    private var imageGenerationJob: Job? = null
    private var liveSessionJob: Job? = null
    private var activeLiveSession: LiveSession? = null
    private var activeAssistantMsgId: String? = null
    private var activeDocAssistantMsgId: String? = null
    private var lastAttemptFailedAppCheck: Boolean = false
    private var pendingUserTurnBuffer: String = ""
    private var pendingAiTurnBuffer: String = ""

    fun selectMode(mode: AiWorkspaceMode) {
        if (_selectedMode.value == AiWorkspaceMode.LIVE && mode != AiWorkspaceMode.LIVE) {
            stopLiveSession()
        }
        _selectedMode.value = mode
    }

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

    fun attachDocumentFromUri(context: Context, uri: Uri) {
        docAnalysisJob?.cancel()
        docExtractionJob?.cancel()
        _docUiState.value = AiUiState.Generating("Reading file...")
        _docExtractionState.value = DocExtractionUiState.Idle

        viewModelScope.launch {
            try {
                val loadedDoc = withContext(Dispatchers.IO) {
                    DocumentParserHelper.loadFromUri(context, uri)
                }
                _attachedDocument.value = loadedDoc
                _docMessages.value = listOf(
                    AiChatMessage(
                        id = "doc_ready_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = "Loaded ${loadedDoc.fileName} (${loadedDoc.extension.uppercase()}, ${loadedDoc.formattedSize}). ${loadedDoc.previewNote}. Tap Summarize Key Points, Extract Structured Data, or ask any question below."
                    )
                )
                _docUiState.value = AiUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to read document URI", e)
                _docUiState.value = AiUiState.Error(
                    message = e.localizedMessage ?: "Unable to read the selected file."
                )
            }
        }
    }

    fun clearAttachedDocument() {
        docAnalysisJob?.cancel()
        docExtractionJob?.cancel()
        _attachedDocument.value = null
        _docMessages.value = emptyList()
        _docUiState.value = AiUiState.Idle
        _docExtractionState.value = DocExtractionUiState.Idle
    }

    fun askAboutDocument(context: Context, promptText: String, forceRefreshAppCheck: Boolean = false) {
        val doc = _attachedDocument.value ?: run {
            _docUiState.value = AiUiState.Error("Please upload a PDF, Word, Excel, or PowerPoint file first.")
            return
        }
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() || _docUiState.value is AiUiState.Generating) return

        val priorHistory = _docMessages.value
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = trimmed
        )
        val assistantMsgId = UUID.randomUUID().toString()
        activeDocAssistantMsgId = assistantMsgId
        val placeholderMsg = AiChatMessage(
            id = assistantMsgId,
            fromUser = false,
            text = "",
            streaming = true
        )
        _docMessages.update { it + userMsg + placeholderMsg }
        _docUiState.value = AiUiState.Generating("Analyzing ${doc.fileName}...")

        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        docAnalysisJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamDocumentAnalysis(
                    doc = doc,
                    questionPrompt = trimmed,
                    priorDocHistory = priorHistory,
                    forceRefreshAppCheck = shouldForceRefresh,
                    onStatus = { status ->
                        if (_docUiState.value is AiUiState.Generating) {
                            _docUiState.value = AiUiState.Generating(status)
                        }
                    },
                    onChunk = { partialText ->
                        _docMessages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = partialText, streaming = true)
                                } else msg
                            }
                        }
                    }
                )
                if (finalReply.isBlank()) {
                    _docMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                    _docUiState.value = AiUiState.Error(
                        message = "TJ AI returned an empty response for this document.",
                        failedPrompt = trimmed
                    )
                } else {
                    lastAttemptFailedAppCheck = false
                    _docMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = finalReply, streaming = false)
                            } else msg
                        }
                    }
                    _docUiState.value = AiUiState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document analysis timed out", e)
                _docMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _docUiState.value = AiUiState.Error(
                    message = "Document analysis timed out. Check your connection and tap Retry.",
                    failedPrompt = trimmed
                )
            } catch (e: CancellationException) {
                _docMessages.update { list -> list.filterNot { it.id == assistantMsgId && it.text.isBlank() } }
                if (_docUiState.value is AiUiState.Generating) {
                    _docUiState.value = AiUiState.Idle
                }
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Document analysis failed", e)
                _docMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                val mapped = mapErrorToUiState(context, e, trimmed)
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _docUiState.value = mapped
            } finally {
                if (activeDocAssistantMsgId == assistantMsgId) {
                    activeDocAssistantMsgId = null
                }
            }
        }
    }

    fun extractStructuredDataFromDocument(context: Context, forceRefreshAppCheck: Boolean = false) {
        val doc = _attachedDocument.value ?: run {
            _docExtractionState.value = DocExtractionUiState.Error("Upload a document first to extract structured data.")
            return
        }
        if (_docExtractionState.value is DocExtractionUiState.Extracting) return

        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        _docExtractionState.value = DocExtractionUiState.Extracting(doc.fileName)
        docExtractionJob = viewModelScope.launch {
            try {
                val extracted = repository.extractDocumentStructuredData(
                    doc = doc,
                    forceRefreshAppCheck = shouldForceRefresh
                )
                lastAttemptFailedAppCheck = false
                _docExtractionState.value = DocExtractionUiState.Success(extracted)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured extraction timed out", e)
                _docExtractionState.value = DocExtractionUiState.Error(
                    message = "Structured extraction timed out. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                if (_docExtractionState.value is DocExtractionUiState.Extracting) {
                    _docExtractionState.value = DocExtractionUiState.Idle
                }
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Structured extraction failed", e)
                val mapped = mapErrorToUiState(context, e, "Extract structured data")
                lastAttemptFailedAppCheck = mapped.isAppCheckError
                _docExtractionState.value = DocExtractionUiState.Error(
                    message = mapped.message,
                    isAppCheckError = mapped.isAppCheckError,
                    debugTokenUuid = mapped.debugTokenUuid,
                    firebaseProjectId = mapped.firebaseProjectId,
                    firebaseAppId = mapped.firebaseAppId
                )
            }
        }
    }

    fun cancelDocAnalysis() {
        val pendingId = activeDocAssistantMsgId
        docAnalysisJob?.cancel()
        docAnalysisJob = null
        if (pendingId != null) {
            _docMessages.update { list ->
                list.mapNotNull { msg ->
                    if (msg.id == pendingId) {
                        if (msg.text.isBlank()) null else msg.copy(streaming = false)
                    } else msg
                }
            }
        }
        _docUiState.value = AiUiState.Idle
    }

    fun retryFailedDoc(context: Context) {
        val failed = (_docUiState.value as? AiUiState.Error)?.failedPrompt ?: return
        askAboutDocument(context, failed, forceRefreshAppCheck = true)
    }

    fun clearDocError() {
        if (_docUiState.value is AiUiState.Error) {
            _docUiState.value = AiUiState.Idle
        }
    }

    fun clearDocExtractionError() {
        if (_docExtractionState.value is DocExtractionUiState.Error) {
            _docExtractionState.value = DocExtractionUiState.Idle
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

        AudioNotePlayer.stop()
        val voice = _selectedLiveVoice.value
        val shouldForceRefresh = forceRefreshAppCheck || lastAttemptFailedAppCheck
        pendingUserTurnBuffer = ""
        pendingAiTurnBuffer = ""
        _liveState.value = LiveAiUiState.Connecting(voice)

        liveSessionJob = viewModelScope.launch {
            try {
                val model = repository.createLiveModel(
                    voiceName = voice,
                    forceRefreshAppCheck = shouldForceRefresh
                )
                val session = withTimeout(20_000L) {
                    model.connect()
                }
                activeLiveSession = session
                lastAttemptFailedAppCheck = false
                _liveState.value = LiveAiUiState.Active(voiceName = voice)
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

    fun sendPrompt(context: Context, userText: String, forceRefreshAppCheck: Boolean = false) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return

        when (_selectedMode.value) {
            AiWorkspaceMode.IMAGE_GEN -> {
                generateAiImage(context, trimmed, forceRefreshAppCheck)
                return
            }
            AiWorkspaceMode.DOCS -> {
                askAboutDocument(context, trimmed, forceRefreshAppCheck)
                return
            }
            AiWorkspaceMode.LIVE -> {
                sendLiveTextMessage(context, trimmed)
                return
            }
            else -> Unit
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

    override fun onCleared() {
        super.onCleared()
        liveSessionJob?.cancel()
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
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

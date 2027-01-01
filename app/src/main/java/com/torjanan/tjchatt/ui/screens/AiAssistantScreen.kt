package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.core.DocumentParserHelper
import com.torjanan.tjchatt.core.UploadedDocFile
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.viewmodel.AiUiState
import com.torjanan.tjchatt.ui.viewmodel.LiveAiUiState
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.theme.TjSceneDC0B1124
import androidx.compose.foundation.border
import com.torjanan.tjchatt.ui.components.TjAiOrb
import com.torjanan.tjchatt.ui.components.TjDockPanel
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjPromptBubble
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColours

/**
 * TJ AI — ONE chat section, WhatsApp Meta AI style. Everything happens in
 * this single thread: text chat, image generation (image bubble), document
 * attach + analysis, mic voice input, and Live Voice opened as a sheet
 * from the header. No separate Chat/Live/Docs/Image/Writing sections.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    uiState: AiUiState,
    attachedDoc: UploadedDocFile? = null,
    liveState: LiveAiUiState = LiveAiUiState.Disconnected,
    selectedLiveVoice: String = "Puck",
    liveTranscripts: List<AiChatMessage> = emptyList(),
    appCheckDiagnostic: AppCheckDiagnostic? = null,
    onBack: () -> Unit = {},
    onSendPrompt: (String, Boolean) -> Unit,
    onAttachDocumentUri: (Uri) -> Unit = {},
    onClearDocument: () -> Unit = {},
    onExtractDocData: () -> Unit = {},
    onSelectLiveVoice: (String) -> Unit = {},
    onStartLive: () -> Unit = {},
    onStopLive: () -> Unit = {},
    onClearLiveTranscripts: () -> Unit = {},
    onRetryFailed: () -> Unit,
    onVerifyAppCheck: () -> Unit = {},
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
    onDismissLiveError: () -> Unit = {},
    openFeedbackInbox: Boolean = false,
    onFeedbackInboxConsumed: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.isDark
    var input by rememberSaveable { mutableStateOf("") }
    var imageModeNext by rememberSaveable { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showLiveSheet by rememberSaveable { mutableStateOf(false) }
    // Feedback assistant is a separate sheet; it never touches the
    // chat/image/file/mic/Live Voice state above.
    var showFeedbackSheet by rememberSaveable { mutableStateOf(false) }
    // Feedback push tap seedha admin inbox khole (sheet ke andar hai).
    LaunchedEffect(openFeedbackInbox) {
        if (openFeedbackInbox) {
            showFeedbackSheet = true
            onFeedbackInboxConsumed()
        }
    }
    val listState = rememberLazyListState()
    val isGenerating = uiState is AiUiState.Generating

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onAttachDocumentUri(uri)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                input = if (input.isBlank()) spoken else "$input $spoken"
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text, messages.lastOrNull()?.imageUrl) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val suggestionChips: List<Pair<String, () -> Unit>> = when {
        attachedDoc != null -> listOf(
            strings.aiMakeSummary to { onSendPrompt(strings.aiPromptSummary, false) },
            strings.aiKeyPoints to { onSendPrompt(strings.aiPromptKeyPoints, false) },
            strings.aiDatesNumbers to { onSendPrompt(strings.aiPromptDates, false) },
            strings.aiExtractData to { onExtractDocData() }
        )
        messages.size <= 2 -> listOf(
            strings.makeImage to { imageModeNext = true },
            strings.aiWritePost to { onSendPrompt(strings.aiPromptWritePost, false) },
            strings.aiTranslate to { onSendPrompt(strings.aiPromptTranslate, false) },
            strings.aiWriteCode to { onSendPrompt(strings.aiPromptWriteCode, false) },
            strings.aiGiveIdeas to { onSendPrompt(strings.aiPromptGiveIdeas, false) }
        )
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Ai))
            .imePadding()
    ) {
        EmeraldHeaderBar(
            title = "TJ AI",
            subtitle = strings.aiOneChatSubtitle,
            showBack = true,
            showLogo = true,
            section = TjUniverseSection.AI,
            onBack = onBack,
            actions = {
                TjGlassIconButton(
                    onClick = { showFeedbackSheet = true },
                    modifier = Modifier.testTag("ai_feedback_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Feedback,
                        contentDescription = strings.feedbackAssistant,
                        tint = LocalContentColor.current
                    )
                }
                TjGlassIconButton(
                    onClick = { showLiveSheet = true },
                    modifier = Modifier.testTag("ai_live_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = strings.liveVoiceLabel,
                        tint = LocalContentColor.current
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
        ) {
            if (uiState is AiUiState.Error) {
                AiErrorBanner(
                    context = context,
                    message = uiState.message,
                    isAppCheckError = uiState.isAppCheckError,
                    debugTokenUuid = uiState.debugTokenUuid,
                    firebaseProjectId = uiState.firebaseProjectId,
                    firebaseAppId = uiState.firebaseAppId,
                    appCheckDiagnostic = appCheckDiagnostic,
                    hasRetry = !uiState.failedPrompt.isNullOrBlank(),
                    onVerifyAppCheck = onVerifyAppCheck,
                    onRetry = onRetryFailed,
                    onDismiss = onDismissError
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
            ) {
                item(key = "tj_ai_orb_hero") {
                    // Batch 2 structure: orb ab glass hero dock mein,
                    // section header ke sath — sirf sajawat nahi.
                    TjDockPanel(accent = PearlLavenderDeep, modifier = Modifier.fillMaxWidth()) {
                    TjSectionHeader(title = strings.tabAi, accent = PearlLavenderDeep)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(118.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            TjGold.copy(alpha = 0.35f),
                                            PearlLavender.copy(alpha = 0.22f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            TjAiOrb(size = 84.dp)
                        }
                    }
                    }
                }
                itemsIndexed(messages, key = { index, msg -> "${msg.id.ifBlank { "ai" }}_$index" }) { _, msg ->
                    AiChatBubble(context = context, msg = msg, isDark = isDark, uiState = uiState)
                }
            }

            if (suggestionChips.isNotEmpty()) {
                // Batch 2 structure: chips ki lambi line khatam —
                // tools ab 2-column grid dock mein, saare ek nazar.
                TjDockPanel(
                    accent = PearlLavenderDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                ) {
                    suggestionChips.chunked(2).forEach { rowChips ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            rowChips.forEach { (label, action) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    TjPromptBubble(
                                        label = label,
                                        enabled = !isGenerating,
                                        onClick = action
                                    )
                                }
                            }
                            if (rowChips.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = if (isDark) TjSceneDC0B1124 else CreamySoft.copy(alpha = 0.97f),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    if (isDark) listOf(SpecularWhiteHigh, PearlLavender.copy(alpha = 0.4f), SpecularWhiteLow)
                    else listOf(PearlLavender.copy(alpha = 0.65f), TjGold.copy(alpha = 0.5f))
                )
            ),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            ) {
                if (attachedDoc != null || imageModeNext) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        if (attachedDoc != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PearlLavenderSoft.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = PearlLavenderDeep,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                    Text(
                                        text = attachedDoc.fileName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.widthIn(max = 200.dp)
                                    )
                                    IconButton(
                                        onClick = onClearDocument,
                                        modifier = Modifier.size(TjPremiumTokens.TouchTarget)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = strings.removeFile,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                    }
                                }
                            }
                        }
                        if (imageModeNext) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PearlLavenderSoft.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Image,
                                        contentDescription = null,
                                        tint = PearlLavenderDeep,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                    Text(
                                        text = strings.makeImage,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { imageModeNext = false },
                                        modifier = Modifier.size(TjPremiumTokens.TouchTarget)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = strings.turnOffImageMode,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        TjGlassIconButton(
                            onClick = { showAttachMenu = true },
                            enabled = !isGenerating,
                            modifier = Modifier.testTag("ai_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = strings.attachLabel,
                                tint = TjGoldDeep
                            )
                        }
                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.makeImage) },
                                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    imageModeNext = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.feedbackAssistant) },
                                leadingIcon = { Icon(Icons.Filled.Feedback, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    showFeedbackSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.attachDocument) },
                                leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    docPickerLauncher.launch(DocumentParserHelper.SUPPORTED_PICKER_MIME_TYPES)
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                when {
                                    imageModeNext -> strings.aiImagePromptHint
                                    attachedDoc != null -> strings.aiFileQuestionHint
                                    else -> strings.aiAskAnythingHint
                                }
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PearlLavenderSoft.copy(alpha = 0.55f),
                            unfocusedContainerColor = PearlLavenderSoft.copy(alpha = 0.4f),
                            focusedBorderColor = PearlLavenderDeep,
                            unfocusedBorderColor = PearlLavender.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))

                    TjGlassIconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo, main sun raha hoon...")
                            }
                            runCatching { speechLauncher.launch(intent) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        strings.voiceInputUnavailable,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.testTag("ai_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = strings.voiceInputLabel,
                            tint = PearlLavenderDeep
                        )
                    }

                    val canSend = input.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isGenerating -> Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.error,
                                            MaterialTheme.colorScheme.error
                                        )
                                    )
                                    canSend -> Brush.linearGradient(
                                        listOf(PearlLavenderDeep, PearlLavenderInk)
                                    )
                                    else -> Brush.linearGradient(
                                        listOf(PearlLavenderSoft, PearlLavenderSoft)
                                    )
                                }
                            )
                            .border(1.2.dp, TjGold.copy(alpha = 0.75f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        TjGlassIconButton(
                            onClick = {
                                if (isGenerating) {
                                    onCancel()
                                } else if (canSend) {
                                    val prompt = input
                                    val forceImage = imageModeNext
                                    input = ""
                                    imageModeNext = false
                                    onSendPrompt(prompt, forceImage)
                                }
                            },
                            enabled = isGenerating || canSend,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_send_button")
                        ) {
                            Icon(
                                imageVector = if (isGenerating) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                                contentDescription = if (isGenerating) strings.stopLabel else strings.sendLabel,
                                tint = if (isGenerating || canSend) LocalContentColor.current
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLiveSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showLiveSheet = false
                onStopLive()
            },
            sheetState = sheetState,
            containerColor = tjSheetColor(TjScreenColours.TjAiLiveVoice)
        ) {
            Column(modifier = Modifier.heightIn(min = 420.dp, max = 720.dp)) {
                AiLiveWorkspace(
                    context = context,
                    liveState = liveState,
                    selectedVoice = selectedLiveVoice,
                    transcripts = liveTranscripts,
                    appCheckDiagnostic = appCheckDiagnostic,
                    onSelectVoice = onSelectLiveVoice,
                    onStartLive = onStartLive,
                    onStopLive = onStopLive,
                    onClearTranscripts = onClearLiveTranscripts,
                    onVerifyAppCheck = onVerifyAppCheck,
                    onDismissError = onDismissLiveError,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showFeedbackSheet) {
        FeedbackSheet(onDismiss = { showFeedbackSheet = false })
    }
}

@Composable
private fun AiChatBubble(
    context: Context,
    msg: AiChatMessage,
    isDark: Boolean,
    uiState: AiUiState
) {
    val strings = LocalAppStrings.current
    val bubbleShape = if (msg.fromUser) {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 22.dp)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!msg.fromUser) {
            TjAiOrb(size = 36.dp, contentDescription = strings.tabAi)
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
        }
        Surface(
            color = when {
                msg.fromUser -> Color.Transparent
                isDark -> UniverseGlassDark
                else -> CreamySoft.copy(alpha = 0.94f)
            },
            shape = bubbleShape,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        PearlLavender.copy(alpha = 0.65f),
                        TjGold.copy(alpha = 0.5f),
                        PearlLavenderSoft
                    )
                )
            ),
            shadowElevation = 7.dp,
            modifier = Modifier
                .widthIn(max = 315.dp)
                .then(
                    if (msg.fromUser) {
                        Modifier
                            .clip(bubbleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(PearlLavenderDeep, PearlLavenderInk)
                                )
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceMd)) {
                if (msg.attachmentName != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Description,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Column {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = msg.attachmentName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                } else if (msg.streaming && msg.text.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = PearlLavenderDeep,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = (uiState as? AiUiState.Generating)?.statusText ?: strings.aiThinking,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    if (!msg.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = msg.imageUrl,
                            contentDescription = strings.aiGeneratedImage,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        )
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    }
                    if (msg.streaming) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = PearlLavenderDeep,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!msg.fromUser && !msg.streaming && msg.id != "welcome" && msg.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(strings.tabAi, msg.text))
                                    Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(50),
                                color = PearlLavenderSoft.copy(alpha = 0.9f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = strings.copyLabel,
                                        tint = PearlLavenderDeep,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                    Text(
                                        text = strings.copyLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PearlLavenderDeep
                                    )
                                }
                            }
                            if (!msg.imageUrl.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Surface(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg.imageUrl)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, strings.shareAiImage)
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = PearlLavenderSoft.copy(alpha = 0.9f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = strings.shareImageLabel,
                                            tint = PearlLavenderDeep,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(
                                            text = strings.shareLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PearlLavenderDeep
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiErrorBanner(
    context: Context,
    message: String,
    isAppCheckError: Boolean,
    debugTokenUuid: String?,
    firebaseProjectId: String?,
    firebaseAppId: String?,
    appCheckDiagnostic: AppCheckDiagnostic?,
    hasRetry: Boolean,
    onVerifyAppCheck: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
    ) {
        Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.dismissError,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (isAppCheckError && !firebaseProjectId.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = strings.firebaseProjectLabel.format(firebaseProjectId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAppCheckError && !firebaseAppId.isNullOrBlank()) {
                Text(
                    text = strings.androidAppIdLabel.format(firebaseAppId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!debugTokenUuid.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = strings.deviceDebugTokenLabel.format(debugTokenUuid),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isAppCheckError && appCheckDiagnostic != null) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = if (appCheckDiagnostic.tokenVerified) {
                        strings.appCheckVerifiedRetry.format(appCheckDiagnostic.providerName)
                    } else {
                        appCheckDiagnostic.statusMessage
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (appCheckDiagnostic.tokenVerified) AquaMint else MaterialTheme.colorScheme.error
                )
            }

            if (hasRetry || isAppCheckError || !debugTokenUuid.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    if (!debugTokenUuid.isNullOrBlank()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                            onClick = {
                                com.torjanan.tjchatt.core.copySensitiveText(
                                    context, "App Check Debug Token", debugTokenUuid
                                )
                                Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(strings.copyDebugToken, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isAppCheckError) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                            onClick = onVerifyAppCheck,
                            modifier = Modifier.testTag("ai_verify_appcheck_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(strings.verifyToken, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (hasRetry) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                            onClick = onRetry,
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(strings.retry, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

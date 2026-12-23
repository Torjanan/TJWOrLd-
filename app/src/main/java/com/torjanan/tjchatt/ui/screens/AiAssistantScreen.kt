package com.torjanan.tjchatt.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.core.UploadedDocFile
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.viewmodel.AiUiState
import com.torjanan.tjchatt.ui.viewmodel.AiWorkspaceMode
import com.torjanan.tjchatt.ui.viewmodel.DocExtractionUiState
import com.torjanan.tjchatt.ui.viewmodel.ImageGenUiState
import com.torjanan.tjchatt.ui.viewmodel.LiveAiUiState
import java.io.File
import java.io.FileOutputStream

/**
 * Purple & Violet TJ AI Studio workspace featuring Chat, Live Voice (Gemini Live),
 * Docs & Files Analyzer (PDF/DOCX/XLSX/PPTX), Image Generation, Writing, Translate, Coding, and Creative modes.
 */
@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    uiState: AiUiState,
    selectedMode: AiWorkspaceMode = AiWorkspaceMode.CHAT,
    imageGenState: ImageGenUiState = ImageGenUiState.Idle,
    attachedDoc: UploadedDocFile? = null,
    docMessages: List<AiChatMessage> = emptyList(),
    docUiState: AiUiState = AiUiState.Idle,
    docExtractionState: DocExtractionUiState = DocExtractionUiState.Idle,
    liveState: LiveAiUiState = LiveAiUiState.Disconnected,
    selectedLiveVoice: String = "Puck",
    liveTranscripts: List<AiChatMessage> = emptyList(),
    appCheckDiagnostic: AppCheckDiagnostic? = null,
    onSelectMode: (AiWorkspaceMode) -> Unit = {},
    onBack: () -> Unit = {},
    onSendPrompt: (String) -> Unit,
    onGenerateImage: (String) -> Unit = onSendPrompt,
    onAttachDocumentUri: (Uri) -> Unit = {},
    onClearDocument: () -> Unit = {},
    onAskAboutDoc: (String) -> Unit = onSendPrompt,
    onExtractDocData: () -> Unit = {},
    onSelectLiveVoice: (String) -> Unit = {},
    onStartLive: () -> Unit = {},
    onStopLive: () -> Unit = {},
    onSendLiveText: (String) -> Unit = onSendPrompt,
    onClearLiveTranscripts: () -> Unit = {},
    onRetryFailed: () -> Unit,
    onRetryImageFailed: () -> Unit = {},
    onRetryDocFailed: () -> Unit = {},
    onVerifyAppCheck: () -> Unit = {},
    onCancel: () -> Unit,
    onCancelImage: () -> Unit = {},
    onCancelDoc: () -> Unit = {},
    onDismissError: () -> Unit,
    onDismissImageError: () -> Unit = {},
    onDismissDocError: () -> Unit = {},
    onDismissDocExtractionError: () -> Unit = {},
    onDismissLiveError: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.isDark
    var input by rememberSaveable { mutableStateOf("") }
    var fullScreenBitmap by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    val listState = rememberLazyListState()

    val quickPrompts = remember(selectedMode, attachedDoc) {
        when (selectedMode) {
            AiWorkspaceMode.LIVE -> emptyList()
            AiWorkspaceMode.DOCS -> if (attachedDoc != null) {
                listOf(
                    "Key Takeaways" to "List the top 5 key points from this document clearly.",
                    "Dates & Numbers" to "Extract all important numbers, amounts, percentages, and dates found in this file.",
                    "Action Items" to "What concrete next steps or action items are recommended in this document?"
                )
            } else emptyList()
            AiWorkspaceMode.IMAGE_GEN -> listOf(
                "Cyber City" to "Futuristic 3D digital city floating in deep space with glowing cyan bridges and purple nebula",
                "Cosmic Emblem" to "Sleek holographic emerald and gold crystal orb floating over neon water",
                "Neon Garden" to "Bioluminescent digital garden with glowing turquoise flowers under starry sky",
                "Space Island" to "Floating glass pavilion island in orbit with subtle aurora lights"
            )
            AiWorkspaceMode.WRITING -> listOf(
                "Social Post" to "Write a captivating short post about exploring new digital worlds with friends.",
                "Bio Upgrade" to "Write 3 modern, confident profile bio lines for a tech & social creator.",
                "Birthday" to "Write a warm birthday greeting message I can send in a chat."
            )
            AiWorkspaceMode.TRANSLATE -> listOf(
                "Multi-Lang" to "Translate 'Hello my friend, welcome to TJ CHATT!' into Urdu, Pashto, Arabic, and Spanish.",
                "To Urdu" to "Translate 'Let's jump on a video call soon!' into natural conversational Urdu.",
                "To Pashto" to "Translate 'Good morning! Have a wonderful day ahead.' into Pashto."
            )
            AiWorkspaceMode.CODING -> listOf(
                "Compose Card" to "Show a clean Jetpack Compose glassmorphism Card example with rounded corners.",
                "Kotlin Flow" to "Explain best practices for StateFlow + collectAsStateWithLifecycle in Android.",
                "Coroutines" to "Write a concise Kotlin coroutine retry helper with exponential backoff."
            )
            AiWorkspaceMode.CREATIVE -> listOf(
                "Reel Script" to "Give me a 20-second futuristic tech reel script with hook and call-to-action.",
                "Story Idea" to "Brainstorm 3 creative photo/video story themes for today.",
                "World Concept" to "Describe a futuristic digital lounge room friends could hang out in."
            )
            AiWorkspaceMode.CHAT -> listOf(
                "Ideas" to "Give me 3 creative social post ideas for today.",
                "Translate" to "Translate 'Hello my friend, how are you?' into Urdu, Pashto, and Spanish.",
                "Summarize" to "Summarize the benefits of staying connected with friends and study groups.",
                "Write" to "Write a warm birthday greeting message I can send in a chat."
            )
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (selectedMode != AiWorkspaceMode.IMAGE_GEN && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        EmeraldHeaderBar(
            title = "TJ AI Studio",
            subtitle = "Chat • Live Voice • Docs • Image Gen",
            showBack = true,
            showLogo = true,
            section = TjUniverseSection.AI,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
        ) {
            // Workspace Mode Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AiWorkspaceMode.entries) { mode ->
                    val isSelected = mode == selectedMode
                    val modeIcon = when (mode) {
                        AiWorkspaceMode.CHAT -> Icons.Filled.AutoAwesome
                        AiWorkspaceMode.LIVE -> Icons.Filled.GraphicEq
                        AiWorkspaceMode.DOCS -> Icons.Filled.Description
                        AiWorkspaceMode.IMAGE_GEN -> Icons.Filled.Image
                        AiWorkspaceMode.WRITING -> Icons.Filled.EditNote
                        AiWorkspaceMode.TRANSLATE -> Icons.Filled.Translate
                        AiWorkspaceMode.CODING -> Icons.Filled.Code
                        AiWorkspaceMode.CREATIVE -> Icons.Filled.Brush
                    }
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) RoyalPurple else if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            0.95.dp,
                            if (isSelected) VioletNeon else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = mode.label,
                                tint = if (isSelected) Color.White else VioletNeon,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Quick Prompt Pills for Current Mode
            if (quickPrompts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPrompts) { (label, promptText) ->
                        Surface(
                            onClick = {
                                when (selectedMode) {
                                    AiWorkspaceMode.IMAGE_GEN -> {
                                        input = promptText
                                        onGenerateImage(promptText)
                                    }
                                    AiWorkspaceMode.DOCS -> onAskAboutDoc(promptText)
                                    else -> onSendPrompt(promptText)
                                }
                            },
                            enabled = uiState !is AiUiState.Generating &&
                                imageGenState !is ImageGenUiState.Generating &&
                                docUiState !is AiUiState.Generating,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = label,
                                    tint = YellowHeartGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (selectedMode == AiWorkspaceMode.LIVE) {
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
            } else if (selectedMode == AiWorkspaceMode.DOCS) {
                AiDocumentWorkspace(
                    context = context,
                    attachedDoc = attachedDoc,
                    docMessages = docMessages,
                    docUiState = docUiState,
                    docExtractionState = docExtractionState,
                    appCheckDiagnostic = appCheckDiagnostic,
                    onAttachDocumentUri = onAttachDocumentUri,
                    onClearDocument = onClearDocument,
                    onAskAboutDoc = onAskAboutDoc,
                    onExtractStructuredData = onExtractDocData,
                    onVerifyAppCheck = onVerifyAppCheck,
                    onRetryDoc = onRetryDocFailed,
                    onDismissDocError = onDismissDocError,
                    onDismissExtractionError = onDismissDocExtractionError,
                    modifier = Modifier.weight(1f)
                )
            } else if (selectedMode == AiWorkspaceMode.IMAGE_GEN) {
                // Dedicated AI Image Studio Canvas
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (imageGenState) {
                        is ImageGenUiState.Error -> {
                            AiErrorBanner(
                                context = context,
                                message = imageGenState.message,
                                isAppCheckError = imageGenState.isAppCheckError,
                                debugTokenUuid = imageGenState.debugTokenUuid,
                                firebaseProjectId = imageGenState.firebaseProjectId,
                                firebaseAppId = imageGenState.firebaseAppId,
                                appCheckDiagnostic = appCheckDiagnostic,
                                hasRetry = !imageGenState.failedPrompt.isNullOrBlank(),
                                onVerifyAppCheck = onVerifyAppCheck,
                                onRetry = onRetryImageFailed,
                                onDismiss = onDismissImageError
                            )
                        }
                        is ImageGenUiState.Generating -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, VioletNeon.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = VioletNeon)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Creating artwork with TJ AI...",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = imageGenState.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        is ImageGenUiState.Success -> {
                            val bmp = remember(imageGenState.bitmap) { imageGenState.bitmap.asImageBitmap() }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(RoyalPurple, CosmicPink, SkyCyan))
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "AI generated artwork: ${imageGenState.prompt}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(310.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                fullScreenBitmap = imageGenState.bitmap to "TJ AI Artwork"
                                            }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = imageGenState.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { shareGeneratedBitmap(context, imageGenState.bitmap) },
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share Artwork")
                                        }
                                        OutlinedButton(
                                            onClick = { fullScreenBitmap = imageGenState.bitmap to "TJ AI Artwork" },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Full Screen")
                                        }
                                    }
                                }
                            }
                        }
                        is ImageGenUiState.Idle -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    0.95.dp,
                                    Brush.verticalGradient(listOf(SpecularWhiteHigh, VioletNeon.copy(alpha = 0.45f), SkyCyan.copy(alpha = 0.3f)))
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        border = BorderStroke(1.2.dp, VioletNeon.copy(alpha = 0.7f)),
                                        shadowElevation = 10.dp,
                                        modifier = Modifier.size(92.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_ai_studio_orb),
                                            contentDescription = "TJ AI Neural Orb",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "TJ AI Image Studio",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Describe any futuristic city, cosmic portrait, emblem, or concept art below to generate a real AI image.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Multi-turn Chat / Writing / Translate / Coding / Creative Thread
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(messages, key = { index, msg -> "${msg.id.ifBlank { "ai" }}_$index" }) { _, msg ->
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
                                Surface(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, VioletNeon.copy(alpha = 0.65f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ai_studio_orb),
                                        contentDescription = "TJ AI",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Surface(
                                color = when {
                                    msg.fromUser -> Color.Transparent
                                    isDark -> UniverseGlassDark
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                shape = bubbleShape,
                                border = if (msg.fromUser) null else BorderStroke(
                                    0.9.dp,
                                    Brush.verticalGradient(listOf(SpecularWhiteHigh, VioletNeon.copy(alpha = 0.35f), SpecularWhiteLow))
                                ),
                                modifier = Modifier
                                    .widthIn(max = 315.dp)
                                    .then(
                                        if (msg.fromUser) {
                                            Modifier
                                                .clip(bubbleShape)
                                                .background(Brush.linearGradient(listOf(RoyalPurple, VioletNeon)))
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    if (msg.streaming && msg.text.isBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                color = VioletNeon,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = (uiState as? AiUiState.Generating)?.statusText ?: "Thinking...",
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
                                        if (!msg.fromUser && !msg.streaming && msg.id != "welcome" && msg.text.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cm?.setPrimaryClip(ClipData.newPlainText("TJ AI", msg.text))
                                                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    color = RoyalPurple.copy(alpha = 0.12f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.ContentCopy,
                                                            contentDescription = "Copy response",
                                                            tint = VioletNeon,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Copy",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = VioletNeon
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
            }
        }

        Surface(
            color = if (isDark) Color(0xDC0B1124) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                0.9.dp,
                Brush.verticalGradient(
                    if (isDark) listOf(SpecularWhiteHigh, VioletNeon.copy(alpha = 0.30f), SpecularWhiteLow)
                    else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                )
            ),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(selectedMode.hint) },
                    maxLines = 4,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        focusedBorderColor = VioletNeon.copy(alpha = 0.85f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                val isGenerating = when (selectedMode) {
                    AiWorkspaceMode.IMAGE_GEN -> imageGenState is ImageGenUiState.Generating
                    AiWorkspaceMode.DOCS -> docUiState is AiUiState.Generating
                    AiWorkspaceMode.LIVE -> false
                    else -> uiState is AiUiState.Generating
                }
                val canSend = when (selectedMode) {
                    AiWorkspaceMode.DOCS -> input.isNotBlank() && attachedDoc != null
                    AiWorkspaceMode.LIVE -> input.isNotBlank() && liveState is LiveAiUiState.Active
                    else -> input.isNotBlank()
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isGenerating -> MaterialTheme.colorScheme.error
                                canSend -> RoyalPurple
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            if (isGenerating) {
                                when (selectedMode) {
                                    AiWorkspaceMode.IMAGE_GEN -> onCancelImage()
                                    AiWorkspaceMode.DOCS -> onCancelDoc()
                                    else -> onCancel()
                                }
                            } else if (canSend) {
                                val prompt = input
                                input = ""
                                when (selectedMode) {
                                    AiWorkspaceMode.IMAGE_GEN -> onGenerateImage(prompt)
                                    AiWorkspaceMode.DOCS -> onAskAboutDoc(prompt)
                                    AiWorkspaceMode.LIVE -> onSendLiveText(prompt)
                                    else -> onSendPrompt(prompt)
                                }
                            }
                        },
                        enabled = isGenerating || canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = if (isGenerating) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                            contentDescription = if (isGenerating) "Stop response" else "Ask TJ AI",
                            tint = if (isGenerating || canSend) Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            }
        }
    }

    fullScreenBitmap?.let { (bmp, title) ->
        FullScreenPhotoDialog(
            bitmap = bmp.asImageBitmap(),
            title = title,
            onDismiss = { fullScreenBitmap = null }
        )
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
    Surface(
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss error",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (isAppCheckError && !firebaseProjectId.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Firebase Project: $firebaseProjectId",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAppCheckError && !firebaseAppId.isNullOrBlank()) {
                Text(
                    text = "Android App ID: $firebaseAppId",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!debugTokenUuid.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Device Debug Token: $debugTokenUuid",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isAppCheckError && appCheckDiagnostic != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (appCheckDiagnostic.tokenVerified) {
                        "App Check Verified (${appCheckDiagnostic.providerName}) — tap Retry."
                    } else {
                        appCheckDiagnostic.statusMessage
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (appCheckDiagnostic.tokenVerified) EmeraldNeon else MaterialTheme.colorScheme.error
                )
            }

            if (hasRetry || isAppCheckError || !debugTokenUuid.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!debugTokenUuid.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(
                                    ClipData.newPlainText("App Check Debug Token", debugTokenUuid)
                                )
                                Toast.makeText(context, "Debug token copied", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Debug Token", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isAppCheckError) {
                        OutlinedButton(
                            onClick = onVerifyAppCheck,
                            modifier = Modifier.testTag("ai_verify_appcheck_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify Token", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (hasRetry) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private fun shareGeneratedBitmap(context: Context, bitmap: Bitmap) {
    try {
        val dir = File(context.cacheDir, "ai_images").apply { mkdirs() }
        val file = File(dir, "tj_ai_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share TJ AI Artwork"))
    } catch (_: Throwable) {
        Toast.makeText(context, "Unable to share artwork on this device", Toast.LENGTH_SHORT).show()
    }
}

package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.data.repository.AiAssistantRepository
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.EmeraldBright
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.viewmodel.LiveAiUiState
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone

@Composable
internal fun AiLiveWorkspace(
    context: Context,
    liveState: LiveAiUiState,
    selectedVoice: String,
    transcripts: List<AiChatMessage>,
    appCheckDiagnostic: AppCheckDiagnostic?,
    onSelectVoice: (String) -> Unit,
    onStartLive: () -> Unit,
    onStopLive: () -> Unit,
    onClearTranscripts: () -> Unit,
    onVerifyAppCheck: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.isDark
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartLive()
        } else {
            permissionDeniedNote = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onStopLive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopLive()
        }
    }

    val liveActive = liveState is LiveAiUiState.Active
    val liveConnecting = liveState is LiveAiUiState.Connecting
    val pulseScale = if (liveActive) {
        val transition = rememberInfiniteTransition(label = "live_orb_pulse")
        transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_scale"
        ).value
    } else {
        1.0f
    }

    LaunchedEffect(transcripts.size, (liveState as? LiveAiUiState.Active)?.liveAiTranscript) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (liveState is LiveAiUiState.Error) {
            AiErrorBanner(
                context = context,
                message = liveState.message,
                isAppCheckError = liveState.isAppCheckError,
                debugTokenUuid = liveState.debugTokenUuid,
                firebaseProjectId = liveState.firebaseProjectId,
                firebaseAppId = liveState.firebaseAppId,
                appCheckDiagnostic = appCheckDiagnostic,
                hasRetry = true,
                onVerifyAppCheck = onVerifyAppCheck,
                onRetry = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) onStartLive() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onDismiss = onDismissError
            )
        }

        if (permissionDeniedNote) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
            ) {
                Text(
                    text = "Microphone access is required for real-time TJ Live AI voice conversations. Please allow RECORD_AUDIO when prompted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(TjPremiumTokens.SpaceMd)
                )
            }
        }

        // Live Voice Control Console Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    if (liveActive) listOf(EmeraldNeon, SkyCyan, VioletNeon)
                    else listOf(SpecularWhiteHigh, VioletNeon.copy(alpha = 0.45f), SpecularWhiteLow)
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TjPremiumTokens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            liveActive -> EmeraldPrimary.copy(alpha = 0.20f)
                            liveConnecting -> SkyCyan.copy(alpha = 0.18f)
                            else -> RoyalPurple.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (liveActive) EmeraldNeon else VioletNeon.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            liveActive -> EmeraldNeon
                                            liveConnecting -> SkyCyan
                                            else -> VioletNeon
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = when (liveState) {
                                    is LiveAiUiState.Active -> if (liveState.isAiSpeaking) "LIVE • AI Speaking" else "LIVE • Listening"
                                    is LiveAiUiState.Connecting -> "Connecting Live Audio..."
                                    is LiveAiUiState.Error -> "Session Paused"
                                    LiveAiUiState.Disconnected -> "TJ Live AI Ready"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (liveActive) EmeraldNeon else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (transcripts.isNotEmpty()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onClearTranscripts) {
                            Text(strings.clear, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

                // Glowing Live Audio Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(106.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (liveActive) listOf(EmeraldNeon.copy(alpha = 0.38f), SkyCyan.copy(alpha = 0.16f), Color.Transparent)
                                    else listOf(VioletNeon.copy(alpha = 0.28f), RoyalPurple.copy(alpha = 0.10f), Color.Transparent)
                                )
                            )
                    )
                    Surface(
                        onClick = {
                            if (liveActive || liveConnecting) {
                                onStopLive()
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    permissionDeniedNote = false
                                    onStartLive()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = if (liveActive) EmeraldPrimary else RoyalPurple,
                        border = BorderStroke(1.5.dp, if (liveActive) EmeraldNeon else VioletNeon),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_live_orb_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (liveConnecting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (liveActive) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                    contentDescription = if (liveActive) "Live audio active" else "Start Live AI Voice",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

                Text(
                    text = if (liveActive) {
                        "Speak naturally — interrupt anytime or type below"
                    } else {
                        "Real-time voice conversation with live captions"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

                // Voice Picker Pills (locked cleanly while active)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceXs)
                ) {
                    items(AiAssistantRepository.LIVE_VOICE_PRESETS, key = { it.id }) { preset ->
                        val isChosen = preset.id == selectedVoice
                        Surface(
                            onClick = { if (!liveActive && !liveConnecting) onSelectVoice(preset.id) },
                            enabled = !liveActive && !liveConnecting,
                            shape = RoundedCornerShape(50),
                            color = if (isChosen) RoyalPurple else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) VioletNeon else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (isChosen) Color.White else SkyCyan,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isChosen) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

                TjGlassButton(tone = TjGlassTone.SUCCESS,
                    onClick = {
                        if (liveActive || liveConnecting) {
                            onStopLive()
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                permissionDeniedNote = false
                                onStartLive()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_live_toggle_button")
                ) {
                    Icon(
                        imageVector = if (liveActive || liveConnecting) Icons.Filled.CallEnd else Icons.Filled.Mic,
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = when {
                            liveActive -> "End Live Voice"
                            liveConnecting -> "Cancel Connection"
                            else -> "Start Live Voice ($selectedVoice)"
                        },
                        color = LocalContentColor.current,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Live Captions & Conversation Feed
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            if (transcripts.isEmpty() && liveState !is LiveAiUiState.Active) {
                item {
                    Surface(
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
                            Text(
                                text = "Live Voice Features",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                            Text(
                                text = "• Real-time low-latency Gemini Live audio conversation\n• Hands-free interruptions anytime while TJ AI speaks\n• Live input & response transcription captured right here",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            itemsIndexed(transcripts, key = { index, msg -> "${msg.id}_$index" }) { _, msg ->
                LiveTranscriptBubble(
                    text = msg.text,
                    fromUser = msg.fromUser,
                    isLiveDraft = false,
                    isDark = isDark
                )
            }

            if (liveState is LiveAiUiState.Active) {
                if (liveState.liveUserTranscript.isNotBlank()) {
                    item(key = "live_draft_user") {
                        LiveTranscriptBubble(
                            text = liveState.liveUserTranscript,
                            fromUser = true,
                            isLiveDraft = true,
                            isDark = isDark
                        )
                    }
                }
                if (liveState.liveAiTranscript.isNotBlank()) {
                    item(key = "live_draft_ai") {
                        LiveTranscriptBubble(
                            text = liveState.liveAiTranscript,
                            fromUser = false,
                            isLiveDraft = true,
                            isDark = isDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTranscriptBubble(
    text: String,
    fromUser: Boolean,
    isLiveDraft: Boolean,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
            color = when {
                fromUser -> RoyalPurple.copy(alpha = if (isLiveDraft) 0.72f else 0.92f)
                isDark -> UniverseGlassDark
                else -> MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                0.9.dp,
                if (isLiveDraft) EmeraldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)) {
                Text(
                    text = if (fromUser) {
                        if (isLiveDraft) "You (Speaking...)" else "You"
                    } else {
                        if (isLiveDraft) "TJ Live AI (Live)" else "TJ Live AI"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fromUser) Color.White.copy(alpha = 0.8f) else EmeraldBright,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

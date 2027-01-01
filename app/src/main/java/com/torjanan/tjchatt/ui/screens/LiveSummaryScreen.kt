package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.UniverseGlassCard
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjDockPanel
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.theme.GlassPink

@Composable
fun LiveSummaryScreen(
    streamId: String,
    streamState: UiState<LiveStream?>,
    currentUser: PublicProfile?,
    onLoadStream: (String) -> Unit,
    onShareReplayToFeed: (LiveStream, PublicProfile, String, (String) -> Unit) -> Unit,
    onDone: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    BackHandler { onDone() }

    LaunchedEffect(streamId) {
        onLoadStream(streamId)
    }

    val stream = (streamState as? UiState.Success)?.data
    var replayCaption by remember(stream?.id) {
        mutableStateOf(
            if (stream != null) {
                strings.liveWrappedCaption.format(stream.title, LiveModerationUtils.formatCompactCount(stream.peakViewerCount))
            } else {
                ""
            }
        )
    }
    var isSaving by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Live))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (streamState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = RoyalSapphireDeep,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(TjPremiumTokens.SpaceXl),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(streamState.message, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    TjGlassButton(tone = TjGlassTone.PRIMARY, onClick = onDone) { Text(strings.backToLive) }
                }
            }
            is UiState.Success -> {
                if (stream == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(TjPremiumTokens.SpaceXl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(strings.broadcastSummaryUnavailable)
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                        TjGlassButton(tone = TjGlassTone.PRIMARY, onClick = onDone) { Text(strings.backToLive) }
                    }
                } else {
                    val startMs = stream.createdAt?.toDate()?.time ?: 0L
                    val endMs = (stream.endedAt ?: stream.updatedAt)?.toDate()?.time ?: System.currentTimeMillis()
                    val durationMs = (endMs - startMs).coerceAtLeast(0L)
                    val isHost = currentUser?.userId == stream.hostId
                    val alreadySaved = stream.replayPostId.isNotBlank()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(TjPremiumTokens.SpaceLg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.ScreenPadding)
                    ) {
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                        UserAvatar(
                            displayName = stream.hostName,
                            avatarUrl = stream.hostAvatarUrl,
                            size = TjPremiumTokens.AvatarXl
                        )
                        Text(
                            text = strings.liveBroadcastEnded,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stream.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        // Batch 2 structure: summary stats section
                        // header ke sath glass dock mein.
                        TjSectionHeader(title = strings.liveBroadcastEnded, accent = LiveCrimson)
                        TjDockPanel(accent = LiveCrimson, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                                ) {
                                    SummaryStatTile(
                                        icon = Icons.Default.Timer,
                                        label = strings.durationLabel,
                                        value = LiveModerationUtils.formatLiveDuration(durationMs),
                                        tint = RoyalSapphire,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SummaryStatTile(
                                        icon = Icons.Default.Visibility,
                                        label = strings.peakViewers,
                                        value = LiveModerationUtils.formatCompactCount(stream.peakViewerCount),
                                        tint = LiveCrimson,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                                ) {
                                    SummaryStatTile(
                                        icon = Icons.Default.Favorite,
                                        label = strings.totalLikes,
                                        value = LiveModerationUtils.formatCompactCount(stream.likesCount),
                                        tint = GlassPink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SummaryStatTile(
                                        icon = Icons.Default.CardGiftcard,
                                        label = strings.giftsScore,
                                        value = "${stream.giftsCount} (${LiveModerationUtils.formatCompactCount(stream.giftsCoins)})",
                                        tint = LiveGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (isHost && currentUser != null) {
                            TjSectionHeader(title = strings.saveShareReplay, accent = LiveGold)
                            TjDockPanel(accent = LiveGold, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                ) {
                                    Text(
                                        text = strings.saveShareReplay,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = replayCaption,
                                        onValueChange = { if (it.length <= 2000) replayCaption = it },
                                        enabled = !alreadySaved,
                                        label = { Text(strings.highlightCaption) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    TjGlassButton(tone = TjGlassTone.DANGER,
                                        onClick = {
                                            if (isSaving || alreadySaved) return@TjGlassButton
                                            isSaving = true
                                            onShareReplayToFeed(stream, currentUser, replayCaption) {
                                                isSaving = false
                                            }
                                        },
                                        enabled = !alreadySaved && !isSaving,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("save_replay_feed_button")
                                    ) {
                                        if (isSaving) {
                                            CircularProgressIndicator(color = LocalContentColor.current, strokeWidth = 2.dp, modifier = Modifier.size(TjPremiumTokens.IconMd))
                                        } else {
                                            Icon(
                                                imageVector = if (alreadySaved) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(
                                                text = if (alreadySaved) strings.replayShared else strings.saveShareReplay,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isHost || stream.allowShare) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        strings.liveStreamedShareText.format(stream.hostName, stream.title, LiveModerationUtils.formatLiveDuration(durationMs), stream.peakViewerCount, stream.likesCount)
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, strings.shareLiveSummary))
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(strings.shareSummaryExternally, fontWeight = FontWeight.SemiBold)
                        }
                        }

                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = onDone,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("live_summary_done_button")
                        ) {
                            Text(strings.done, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(TjPremiumTokens.SpaceSm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(TjPremiumTokens.IconLg))
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

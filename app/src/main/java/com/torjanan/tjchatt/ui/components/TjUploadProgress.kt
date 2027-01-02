package com.torjanan.tjchatt.ui.components
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.ui.theme.CallDeclineRedOnLight
import com.torjanan.tjchatt.ui.theme.Cream
import com.torjanan.tjchatt.ui.theme.CreamSoft
import com.torjanan.tjchatt.ui.theme.TjSceneFF6E4A55
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.AquaMintSoft
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjUploadGlyphSize

// Batch 4 upload progress screen (approved Create): coral editor
// pehchan, aqua progress ring %, creamy surface, dark writing dono
// themes mein readable. Preview/caption/public-friends-private
// caller dialog mein isi card ke saath hain.
private val UploadInk = SunsetCoralInk
private val UploadInkSoft = TjSceneFF6E4A55

/** Whole percent for the big number, clamped so it never shows 101%. */
fun tjUploadPercent(progress: Float): Int =
    (progress.coerceIn(0f, 1f) * 100).toInt().coerceIn(0, 100)

/**
 * Easy stage wording for the card. Keeps the HD hint from the upload
 * pipeline, drops the trailing dots, and never shows a blank label.
 */
fun tjUploadEasyStage(stageLabel: String?, fallback: String): String {
    val clean = stageLabel.orEmpty().trim().trimEnd('.', '…', ' ').trim()
    return clean.ifBlank { fallback }
}

/** "12.4 MB of 40.0 MB" — blank when the total size is not known yet. */
fun tjUploadBytesLabel(bytesTransferred: Long, totalBytes: Long): String {
    if (totalBytes <= 0L) return ""
    val sent = bytesTransferred.coerceIn(0L, totalBytes)
    return "${VideoUtils.formatFileSizeMb(sent)} of ${VideoUtils.formatFileSizeMb(totalBytes)}"
}

/**
 * One premium uploading card for every upload page (chat video, video
 * post, Reel, Story): big percent, rose gradient bar, size sent, and a
 * clear Cancel while uploading / Retry after a failure. Renders nothing
 * for Idle/Success so callers can drop it in unconditionally.
 */
@Composable
fun TjUploadProgressCard(
    state: VideoUploadState,
    title: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    cancelTestTag: String? = null,
    retryTestTag: String? = null,
    progressTestTag: String? = null
) {
    val strings = LocalAppStrings.current
    val isError = state is VideoUploadState.Error
    if (state !is VideoUploadState.Preparing &&
        state !is VideoUploadState.Uploading &&
        !isError
    ) {
        return
    }
    val percent = (state as? VideoUploadState.Uploading)?.let { tjUploadPercent(it.progress) }
    val stage = when (state) {
        is VideoUploadState.Preparing -> strings.uploadPreparing
        is VideoUploadState.Uploading -> tjUploadEasyStage(state.stageLabel, title)
        is VideoUploadState.Error -> strings.uploadFailStage
        is VideoUploadState.Idle, is VideoUploadState.Success -> title
    }
    val bytesLabel = (state as? VideoUploadState.Uploading)
        ?.let { tjUploadBytesLabel(it.bytesTransferred, it.totalBytes) }
        .orEmpty()

    Surface(
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, SunsetCoral.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(TjPremiumTokens.RadiusLg), ambientColor = SunsetCoral, spotColor = SunsetCoral)
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
            .background(
                Brush.linearGradient(
                    listOf(CreamSoft, Cream, SunsetCoralSoft.copy(alpha = 0.75f), AquaMintSoft.copy(alpha = 0.65f))
                )
            )
            .semantics {
                contentDescription = when {
                    isError -> "$title failed. $stage"
                    percent != null -> "$title, $percent percent uploaded"
                    else -> "$title, preparing"
                }
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isError) {
                                    listOf(CallDeclineRedOnLight, SunsetCoralDeep)
                                } else {
                                    listOf(SunsetCoralDeep, SunsetCoral, TjGold)
                                }
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(TjPremiumTokens.IconLg)
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isError) strings.uploadFailedTitle else title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = UploadInk
                    )
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.bodySmall,
                        color = UploadInkSoft
                    )
                }
                if (percent != null) {
                    // Progress ring % (approved upload screen).
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { percent / 100f },
                            modifier = Modifier.size(58.dp),
                            color = AquaMintDeep,
                            trackColor = AquaMint.copy(alpha = 0.30f),
                            strokeWidth = 6.dp
                        )
                        Text(
                            text = "$percent%",
                            fontSize = TjUploadGlyphSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = SunsetCoralDeep
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            when (state) {
                is VideoUploadState.Preparing -> {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .then(if (progressTestTag != null) Modifier.testTag(progressTestTag) else Modifier),
                        color = AquaMintDeep,
                        trackColor = AquaMintSoft.copy(alpha = 0.8f)
                    )
                }
                is VideoUploadState.Uploading -> {
                    val animated by animateFloatAsState(
                        targetValue = state.progress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 350),
                        label = "tj_upload_progress"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.65f))
                            .then(if (progressTestTag != null) Modifier.testTag(progressTestTag) else Modifier)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animated.coerceAtLeast(0.02f))
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SunsetCoralDeep, SunsetCoral, AquaMintDeep)
                                    )
                                )
                        )
                    }
                }
                is VideoUploadState.Error -> {
                    Text(
                        text = state.message.ifBlank { strings.uploadGenericFail },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CallDeclineRedOnLight
                    )
                }
                is VideoUploadState.Idle, is VideoUploadState.Success -> Unit
            }

            if (!isError) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bytesLabel.ifBlank { strings.pleaseWait },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = UploadInk
                    )
                    Text(
                        text = strings.keepAppOpen,
                        style = MaterialTheme.typography.labelSmall,
                        color = UploadInkSoft
                    )
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
            ) {
                // Cancel: cream pill, rose outline, dark readable writing.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.72f))
                        .then(if (cancelTestTag != null) Modifier.testTag(cancelTestTag) else Modifier)
                        .clickable { onCancel() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isError) strings.close else strings.cancelUpload,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SunsetCoralDeep
                    )
                }
                if (isError && onRetry != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(SunsetCoralDeep, SunsetCoral))
                            )
                            .then(if (retryTestTag != null) Modifier.testTag(retryTestTag) else Modifier)
                            .clickable { onRetry() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.retry,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

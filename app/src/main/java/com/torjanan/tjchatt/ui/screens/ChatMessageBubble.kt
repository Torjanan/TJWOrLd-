package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.AudioNoteRecorder
import com.torjanan.tjchatt.core.RecordedAudioNote
import com.torjanan.tjchatt.core.ChatVideoPayload
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.ChatReactionLogic
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.SharedContentPreview
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjPremiumSkeletonRows
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.FullScreenPhotoUrlDialog
import com.torjanan.tjchatt.ui.components.TjDownloadPill
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.chatMessageDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CoralWarm
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.InfoBlue
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.rememberBase64Bitmap
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.ui.theme.TjSceneFF0096C7
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.TjGold

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatMessageBubble(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    showSenderName: Boolean,
    isPlayingAudio: Boolean,
    onPlayAudioClick: () -> Unit,
    onPhotoClick: (ImageBitmap) -> Unit,
    onVideoClick: (ChatVideoPayload) -> Unit,
    onLongClick: () -> Unit,
    onDownloadClick: (TjDownloadRequest) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    sharedPreview: SharedContentPreview? = null,
    onLoadSharedPreview: (String, String) -> Unit = { _, _ -> },
    onOpenSharedContent: (String, String) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    LaunchedEffect(message.sharedContentType, message.sharedContentId) {
        if (message.sharedContentType.isNotBlank() && message.sharedContentId.isNotBlank()) {
            onLoadSharedPreview(message.sharedContentType, message.sharedContentId)
        }
    }
    // Visible download for exactly the media this bubble shows.
    val downloadRequest = remember(message) { chatMessageDownloadRequest(message) }
    val photoBitmap = rememberBase64Bitmap(message.photoUrl, message.photoBase64)
    var showFullScreenUrlPhoto by remember { mutableStateOf(false) }
    val videoPayload = remember(message.text, message.messageType) {
        if (message.messageType == "text" || message.messageType.isBlank()) {
            VideoUtils.parseChatVideoText(message.text)
        } else null
    }
    // Design 16 floating bubbles, Pearl Lavender (Design 11):
    // apna bubble gehra pearl (safed writing), doosre ka creamy
    // pearl glass, gold kinari, tairti parchaai.
    val bubbleShape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = if (isMine) 24.dp else 8.dp,
        bottomEnd = if (isMine) 8.dp else 24.dp
    )
    val isDarkBubble = MaterialTheme.colorScheme.background.red < 0.2f
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isMine) Color.Transparent
            else if (isDarkBubble) UniverseGlassDark
            else CreamySoft.copy(alpha = 0.92f),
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
                .widthIn(max = 300.dp)
                .then(
                    if (isMine) {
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
                .combinedClickable(
                    // Tap does nothing by design (long-press = actions);
                    // no ripple so the bubble never looks like a dead button.
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceSm)) {
                if (showSenderName && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = PearlLavenderDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = message.senderId.isNotBlank()) {
                                onAuthorClick(message.senderId)
                            }
                            .testTag("chat_sender_name")
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                }
                if (message.photoUrl.isNotBlank() || photoBitmap != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TjPhotoImage(
                            photoUrl = message.photoUrl,
                            photoBase64 = message.photoBase64,
                            contentDescription = strings.chatImageDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .combinedClickable(
                                    onClick = {
                                        if (message.photoUrl.isNotBlank()) {
                                            showFullScreenUrlPhoto = true
                                        } else if (photoBitmap != null) {
                                            onPhotoClick(photoBitmap)
                                        }
                                    },
                                    onLongClick = onLongClick
                                )
                        )
                        if (downloadRequest?.kind == TjDownloadKind.IMAGE) {
                            TjDownloadPill(
                                onClick = { onDownloadClick(downloadRequest) },
                                testTag = "chat_photo_download_button",
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(TjPremiumTokens.SpaceSm)
                            )
                        }
                    }
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    }
                }
                if (message.sharedContentType.isNotBlank() && message.sharedContentId.isNotBlank()) {
                    val preview = sharedPreview
                    Surface(
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = if (isMine) Color.White.copy(alpha = 0.18f)
                            else PearlLavenderSoft.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth().testTag("shared_content_card")
                            .combinedClickable(
                                // Locked/loading card is not a button:
                                // only an unlocked preview opens, and the
                                // open path re-checks privacy fresh.
                                enabled = preview != null && !preview.locked,
                                onClick = {
                                    onOpenSharedContent(
                                        message.sharedContentType,
                                        message.sharedContentId
                                    )
                                },
                                onLongClick = onLongClick
                            )
                    ) {
                        Column {
                            if (preview != null && !preview.locked && preview.imageUrl.isNotBlank()) {
                                TjPhotoImage(
                                    photoUrl = preview.imageUrl,
                                    photoBase64 = "",
                                    contentDescription = strings.sharedContentDesc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(150.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceSm)) {
                                Text(
                                    text = preview?.title ?: strings.loadingSharedContent,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (!preview?.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = preview?.subtitle.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isMine) Color.White.copy(alpha = 0.85f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3
                                    )
                                }
                                if (preview != null && !preview.locked) {
                                    Text(
                                        text = strings.tapToOpen,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMine) Color.White
                                            else PearlLavenderDeep
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                when (message.messageType) {
                    "voice_note" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .combinedClickable(
                                    enabled = message.hasPlayableVoice,
                                    onClick = { onPlayAudioClick() },
                                    onLongClick = onLongClick
                                )
                                .padding(vertical = TjPremiumTokens.SpaceXs)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMine) Color.White.copy(alpha = 0.22f)
                                        else PearlLavenderSoft
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        !message.hasPlayableVoice -> Icons.Filled.Mic
                                        isPlayingAudio -> Icons.Filled.Pause
                                        else -> Icons.Filled.PlayArrow
                                    },
                                    contentDescription = if (isPlayingAudio) strings.pauseVoiceNote else strings.playVoiceNote,
                                    tint = if (isMine) Color.White else PearlLavenderDeep,
                                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                                )
                            }
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPlayingAudio) strings.playingVoiceNote else strings.voiceMessageLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "0:%02d".format(message.durationSec.coerceAtLeast(1L)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (downloadRequest?.kind == TjDownloadKind.AUDIO) {
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                TjDownloadPill(
                                    onClick = { onDownloadClick(downloadRequest) },
                                    testTag = "chat_voice_download_button"
                                )
                            }
                        }
                    }
                    "call_log" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = strings.callLogDesc,
                                tint = if (isMine) Color.White else PearlLavenderDeep,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    else -> {
                        if (videoPayload != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                        .background(PearlLavenderInk)
                                        .combinedClickable(
                                            onClick = { onVideoClick(videoPayload) },
                                            onLongClick = onLongClick
                                        )
                                ) {
                                    if (videoPayload.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = videoPayload.thumbnailUrl,
                                            contentDescription = strings.chatVideoPreviewDesc,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = strings.playChatVideoDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(TjPremiumTokens.IconLg)
                                        )
                                    }
                                    if (videoPayload.hd) {
                                        Surface(
                                            color = PearlLavenderDeep,
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(TjPremiumTokens.SpaceSm)
                                        ) {
                                            Text(
                                                text = "HD",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                                            )
                                        }
                                    }
                                    if (videoPayload.durationMs > 0L) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.68f),
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(TjPremiumTokens.SpaceSm)
                                        ) {
                                            Text(
                                                text = VideoUtils.formatVideoDuration(videoPayload.durationMs),
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                                            )
                                        }
                                    }
                                    if (downloadRequest?.kind == TjDownloadKind.VIDEO) {
                                        TjDownloadPill(
                                            onClick = { onDownloadClick(downloadRequest) },
                                            testTag = "chat_video_download_button",
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(TjPremiumTokens.SpaceSm)
                                        )
                                    }
                                }
                                if (videoPayload.caption.isNotBlank()) {
                                    Text(
                                        text = videoPayload.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) {
                        val isSeen = message.seenBy.any { it != currentUserId }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                        Icon(
                            imageVector = if (message.hasPendingWrites) Icons.Filled.Check else Icons.Filled.DoneAll,
                            contentDescription = when {
                                message.hasPendingWrites -> "Sending"
                                isSeen -> "Seen"
                                else -> "Sent/Delivered"
                            },
                            tint = when {
                                message.hasPendingWrites -> Color.White.copy(alpha = 0.65f)
                                isSeen -> AquaMint
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        if (message.messageType != "call_log") {
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(
                                text = when {
                                    message.hasPendingWrites -> "Sending"
                                    isSeen -> "Seen"
                                    else -> "Sent/Delivered"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSeen) AquaMint else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }
    }
    // Reactions pill under the bubble (Telegram pattern, TJ style).
    val reactionSummary = ChatReactionLogic.summary(message.reactions)
    if (reactionSummary.isNotEmpty()) {
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
        Surface(
            shape = RoundedCornerShape(50),
            color = PearlLavenderSoft.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
            modifier = Modifier.testTag("chat_reactions_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reactionSummary.forEach { (emoji, count) ->
                    Text(
                        text = if (count > 1) "$emoji $count" else emoji,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (message.reactions[currentUserId] == emoji) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
    if (showFullScreenUrlPhoto) {
        FullScreenPhotoUrlDialog(
            photoUrl = message.photoUrl,
            photoBase64 = message.photoBase64,
            title = strings.photoFrom.format(message.senderName),
            canDownload = true,
            onDismiss = { showFullScreenUrlPhoto = false }
        )
    }
}

package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.torjanan.tjchatt.ui.components.TjSapphireSheetTop
import com.torjanan.tjchatt.ui.components.TjThreadRail
import com.torjanan.tjchatt.ui.components.tjPearlSheetColor
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelComment
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.repository.ReelsRepository
import com.torjanan.tjchatt.ui.components.ChangePrivacyDialog
import com.torjanan.tjchatt.ui.components.PrivacyChoiceSection
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.TjDownloadMenuItem
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.FlowerReactionIcon
import com.torjanan.tjchatt.ui.components.HeartReactionButton
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import androidx.compose.material.icons.automirrored.filled.Reply
import com.torjanan.tjchatt.core.LocalAppStrings

/**
 * Full-screen vertical Reels experience powered by VerticalPager and a bounded
 * 2-instance Media3 ExoPlayer pool (active + next-reel preload).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReelCommentsBottomSheet(
    reel: ReelItem,
    currentUserId: String,
    commentsState: UiState<List<ReelComment>>,
    onDismiss: () -> Unit,
    onSendComment: (String, (Boolean) -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onLoadMoreComments: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var commentText by rememberSaveable { mutableStateOf("") }
    var deleteCandidateCommentId by remember { mutableStateOf<String?>(null) }
    var isSendingComment by remember { mutableStateOf(false) }
    val commentsListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearTopEffect(commentsListState) {
        onLoadMoreComments()
    }
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(comments.lastOrNull()?.id) {
        if (comments.isNotEmpty()) commentsListState.animateScrollToItem(comments.lastIndex)
    }

    // Comments mix 4+1: pearl glass sheet + sapphire top, threaded.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tjPearlSheetColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.92f)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = TjPremiumTokens.ScreenPadding)
                .imePadding()
                .navigationBarsPadding()
        ) {
            TjSapphireSheetTop(title = strings.reelCommentsLabel.format(reel.commentsCount))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = PearlLavenderInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = strings.closeCommentsDesc)
                }
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            color = RoyalSapphireDeep,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is UiState.Error -> {
                        Text(
                            text = commentsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is UiState.Success -> {
                        val list = commentsState.data
                        if (list.isEmpty()) {
                            Text(
                                text = strings.noCommentsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = commentsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                            ) {
                                itemsIndexed(
                                    list,
                                    key = { _, cmt -> "${cmt.id.ifBlank { "rcmt" }}" }
                                ) { _, cmt ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        TjThreadRail()
                                        Box(
                                            modifier = Modifier.clickable { onAuthorClick(cmt.authorId) }
                                        ) {
                                            UserAvatar(
                                                displayName = cmt.authorName,
                                                avatarUrl = "",
                                                size = TjPremiumTokens.AvatarSm
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Surface(
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                            color = PearlLavenderSoft.copy(alpha = 0.75f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceSm)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = cmt.authorName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable { onAuthorClick(cmt.authorId) }
                                                    )
                                                    Text(
                                                        text = formatRelativeTime(cmt.createdAt),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                                                Text(
                                                    text = cmt.text,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                        if (cmt.authorId != currentUserId && cmt.id.isNotBlank()) {
                                            com.torjanan.tjchatt.ui.components.ReportIconButton(
                                                target = com.torjanan.tjchatt.data.repository.ReportTarget(
                                                    targetType = "comment",
                                                    targetId = cmt.id,
                                                    parentType = "reel",
                                                    parentId = reel.id,
                                                    reportedUserId = cmt.authorId,
                                                    label = cmt.authorName
                                                )
                                            )
                                        }
                                        if ((cmt.authorId == currentUserId || reel.authorId == currentUserId) && cmt.id.isNotBlank()) {
                                            TjGlassIconButton(
                                                onClick = { deleteCandidateCommentId = cmt.id },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("delete_reel_comment_${cmt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = strings.deleteCommentAction,
                                                    tint = CallDeclineRed,
                                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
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

            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 500) commentText = it },
                    placeholder = { Text(strings.writeComment) },
                    singleLine = true,
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reel_comment_input")
                )
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                TjGlassIconButton(
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isNotEmpty() && !isSendingComment) {
                            isSendingComment = true
                            onSendComment(trimmed) { success ->
                                isSendingComment = false
                                if (success) {
                                    TjPush.notify(
                                        reel.authorId,
                                        PushNotifyClient.EVENT_COMMENT,
                                        trimmed
                                    )
                                    if (commentText.trim() == trimmed) commentText = ""
                                }
                            }
                        }
                    },
                    enabled = commentText.trim().isNotEmpty() && !isSendingComment,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reel_comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.postCommentDesc,
                        tint = RoyalSapphireDeep
                    )
                }
            }
        }
    }
    deleteCandidateCommentId?.let { commentId ->
        AlertDialog(
            onDismissRequest = { deleteCandidateCommentId = null },
            title = { Text(strings.deleteCommentTitle) },
            text = { Text(strings.deleteCommentBody) },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        onDeleteComment(commentId)
                        deleteCandidateCommentId = null
                    }
                ) { Text(strings.delete, color = CallDeclineRed) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { deleteCandidateCommentId = null }
                ) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
internal fun ShareReelDialog(
    reel: ReelItem,
    currentUserId: String,
    conversations: List<Conversation>,
    onDismiss: () -> Unit,
    onShareExternal: () -> Unit,
    onShareToConversation: (Conversation) -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.shareReel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val canShare = reel.authorId == currentUserId ||
                    (reel.visibility == "public" && reel.allowShare)
                if (!canShare) {
                    Text(strings.shareLockedReel)
                }
                if (canShare) TjGlassButton(tone = TjGlassTone.PRIMARY,
                    onClick = onShareExternal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_reel_external_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.shareOutside)
                }

                if ((reel.authorId == currentUserId || (reel.visibility == "public" && reel.allowShare)) && conversations.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceXs))
                    Text(
                        text = strings.sendToConversation,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        conversations.take(12).forEach { conv ->
                            val label = conv.title.ifBlank {
                                if (conv.groupChat) strings.groupChatLabel else strings.directChatLabel
                            }
                            Surface(
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onShareToConversation(conv) }
                                    .testTag("share_reel_chat_${conv.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = strings.sendReelDesc,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
internal fun UploadReelDialog(
    uploadState: VideoUploadState,
    onDismiss: () -> Unit,
    onCancelUpload: () -> Unit,
    onResetUploadState: () -> Unit,
    defaultVisibility: String = ContentVisibility.PUBLIC,
    onUpload: (Uri, String, String, String, Uri?, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedMetadata by remember { mutableStateOf<VideoMediaMetadata?>(null) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var isInspecting by remember { mutableStateOf(false) }

    var customThumbUri by remember { mutableStateOf<Uri?>(null) }
    var caption by rememberSaveable { mutableStateOf("") }
    var musicTitle by rememberSaveable { mutableStateOf("") }
    var musicArtist by rememberSaveable { mutableStateOf("") }
    var sendInHd by remember { mutableStateOf(false) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }

    val inFlight = uploadState is VideoUploadState.Preparing || uploadState is VideoUploadState.Uploading

    LaunchedEffect(uploadState) {
        if (uploadState is VideoUploadState.Success) {
            caption = ""
            musicTitle = ""
            musicArtist = ""
            onDismiss()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onResetUploadState()
            selectedVideoUri = uri
            inspectError = null
            inspectedMetadata = null
            isInspecting = true
            scope.launch {
                val res = VideoUtils.inspectReelVideo(context.applicationContext, uri)
                isInspecting = false
                res.fold(
                    onSuccess = { meta ->
                        inspectedMetadata = meta
                        if (caption.isBlank()) {
                            val base = meta.displayName.substringBeforeLast('.').replace('_', ' ').trim()
                            if (base.isNotBlank() && !base.startsWith("video", ignoreCase = true)) {
                                caption = base.take(60)
                            }
                        }
                    },
                    onFailure = { err ->
                        inspectedMetadata = null
                        inspectError = err.message ?: "Unsupported or unreadable Reel video."
                    }
                )
            }
        }
    }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customThumbUri = uri
        }
    }

    Dialog(
        onDismissRequest = { if (!inFlight) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .imePadding()
                .padding(TjPremiumTokens.ScreenPadding),
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(TjPremiumTokens.SpaceLg),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.createReelTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TjGlassIconButton(
                        onClick = onDismiss,
                        enabled = !inFlight
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeReelCreatorDesc)
                    }
                }

                // Video Preview Card (also opens video/* picker from Gallery & File Manager)
                Surface(
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !inFlight) {
                            videoPicker.launch("video/*")
                        }
                        .testTag("reel_video_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        val thumbBitmap = remember(inspectedMetadata?.thumbnailBytes) {
                            inspectedMetadata?.thumbnailBytes?.let { bytes ->
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            }
                        }
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap,
                                contentDescription = strings.selectedReelPreviewDesc,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        if (isInspecting) {
                            CircularProgressIndicator(color = RoyalSapphireDeep, modifier = Modifier.size(TjPremiumTokens.IconMd))
                            Text(strings.inspectingVideo, style = MaterialTheme.typography.bodySmall)
                        } else if (inspectedMetadata != null) {
                            val meta = inspectedMetadata
                            Text(
                                text = "${meta?.displayName.orEmpty()} • ${VideoUtils.formatVideoDuration(meta?.durationMs ?: 0L)} • ${VideoUtils.formatFileSizeMb(meta?.fileSizeBytes ?: 0L)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        } else {
                            Text(
                                text = strings.chooseReelVideo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                TjGlassButton(tone = TjGlassTone.PRIMARY,
                    onClick = { videoPicker.launch("video/*") },
                    enabled = !inFlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reel_pick_video_button")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(if (selectedVideoUri == null) strings.selectVideoLabel else strings.changeVideoLabel)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_pick_cover_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(if (customThumbUri != null) strings.changeCoverLabel else strings.optionalCoverLabel)
                    }
                    if (customThumbUri != null) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = { customThumbUri = null },
                            enabled = !inFlight
                        ) {
                            Text(strings.clear)
                        }
                    }
                }

                if (selectedVideoUri != null) {
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        enabled = !inFlight,
                        detailText = inspectedMetadata?.let {
                            VideoUtils.formatResolution(it.widthPx, it.heightPx).takeIf { r -> r.isNotBlank() }
                        },
                        testTag = "reel_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 150) caption = it },
                    label = { Text(strings.reelCaptionRequired) },
                    supportingText = { Text("${caption.trim().length}/150") },
                    maxLines = 3,
                    enabled = !inFlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reel_caption_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    OutlinedTextField(
                        value = musicTitle,
                        onValueChange = { if (it.length <= 80) musicTitle = it },
                        label = { Text(strings.musicTitleOptional) },
                        singleLine = true,
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_music_title_input")
                    )
                    OutlinedTextField(
                        value = musicArtist,
                        onValueChange = { if (it.length <= 60) musicArtist = it },
                        label = { Text(strings.artistOptional) },
                        singleLine = true,
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_music_artist_input")
                    )
                }

                inspectError?.let { err ->
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = CallDeclineRed,
                            modifier = Modifier.padding(TjPremiumTokens.SpaceSm)
                        )
                    }
                }

                if (uploadState is VideoUploadState.Preparing ||
                    uploadState is VideoUploadState.Uploading ||
                    uploadState is VideoUploadState.Error
                ) {
                    TjUploadProgressCard(
                        state = uploadState,
                        title = strings.uploadingReel,
                        onCancel = {
                            if (inFlight) onCancelUpload()
                            else {
                                onResetUploadState()
                                onDismiss()
                            }
                        },
                        onRetry = {
                            val uri = selectedVideoUri
                            if (uri != null && inspectedMetadata != null && inspectError == null &&
                                caption.trim().isNotEmpty() && !isInspecting
                            ) {
                                onUpload(
                                    uri,
                                    caption.trim(),
                                    musicTitle.trim(),
                                    musicArtist.trim(),
                                    customThumbUri,
                                    inspectedMetadata,
                                    sendInHd,
                                    visibility,
                                    allowShare
                                )
                            }
                        },
                        cancelTestTag = "reel_cancel_upload_button",
                        retryTestTag = "reel_retry_upload_button",
                        progressTestTag = "reel_upload_progress"
                    )
                }

                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (inFlight || uploadState is VideoUploadState.Error) {
                        // Cancel / Retry are on the uploading card above.
                    } else {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) {
                            Text(strings.cancel)
                        }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = {
                                val uri = selectedVideoUri ?: return@TjGlassButton
                                onUpload(
                                    uri,
                                    caption.trim(),
                                    musicTitle.trim(),
                                    musicArtist.trim(),
                                    customThumbUri,
                                    inspectedMetadata,
                                    sendInHd,
                                    visibility,
                                    allowShare
                                )
                            },
                            enabled = selectedVideoUri != null &&
                                inspectedMetadata != null &&
                                inspectError == null &&
                                caption.trim().isNotEmpty() &&
                                !isInspecting,
                            modifier = Modifier.testTag("reel_publish_button")
                        ) {
                            Text(strings.publishReel)
                        }
                    }
                }
            }
        }
    }
}


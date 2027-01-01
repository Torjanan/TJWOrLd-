package com.torjanan.tjchatt.ui.screens
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.theme.TjGoldDark
import com.torjanan.tjchatt.ui.theme.AquaMintInk
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import com.torjanan.tjchatt.ui.components.TjSapphireSheetTop
import com.torjanan.tjchatt.ui.components.TjThreadRail
import com.torjanan.tjchatt.ui.components.tjPearlSheetColor
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.components.TjOptionColors
import com.torjanan.tjchatt.ui.components.TjLengthCounter
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.ChangePrivacyDialog
import com.torjanan.tjchatt.ui.components.PrivacyChoiceSection
import com.torjanan.tjchatt.ui.components.TjDownloadMenuItem
import com.torjanan.tjchatt.ui.components.TjDownloadPill
import com.torjanan.tjchatt.ui.components.TjCreateHeartOrb
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.tjCoralGridTile
import com.torjanan.tjchatt.ui.components.tjCoralSheetColor
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.HeartReactionButton
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.tjCardPressDepth
import com.torjanan.tjchatt.core.LocalAppStrings

/**
 * Reusable Video Feed card supporting inline ExoPlayer playback, thumbnails,
 * expandable descriptions, creator navigation, likes, comments, shares, and owner deletion.
 */
@Composable
fun VideoFeedCard(
    video: VideoPost,
    isLiked: Boolean,
    currentReaction: HeartReaction? = null,
    onReact: (HeartReaction?) -> Unit = {},
    isOwnVideo: Boolean,
    isActivePlayer: Boolean,
    authorProfile: PublicProfile? = null,
    onPlayInline: () -> Unit,
    onOpenFullScreen: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAuthorClick: () -> Unit = {},
    onBlockAuthorClick: (() -> Unit)? = null,
    canDownloadMedia: Boolean = true,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    isFavourite: Boolean = false,
    onFavouriteClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val downloadMedia = rememberTjMediaDownloader()
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }

    val resolvedName = authorProfile?.displayName?.ifBlank { video.authorName } ?: video.authorName
    val resolvedHandle = authorProfile?.handle?.ifBlank { video.authorHandle } ?: video.authorHandle
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { video.authorAvatarUrl } ?: video.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()
    val isOnline = authorProfile?.isReallyOnline() == true

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            .tjCardPressDepth()
            .testTag("video_card_${video.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(TjPremiumTokens.ScreenPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick() }
                        .testTag("video_author_${video.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = TjPremiumTokens.AvatarMd,
                        isOnline = isOnline
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$resolvedHandle • ${formatRelativeTime(video.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val hasDownloadableVideo = canDownloadMedia &&
                    (isOwnVideo || video.allowShare) && video.videoUrl.isNotBlank()
                if (isOwnVideo || onBlockAuthorClick != null || hasDownloadableVideo) {
                    Box {
                        TjGlassIconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("video_options_${video.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = strings.videoOptions,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (hasDownloadableVideo) {
                                TjDownloadMenuItem(label = strings.downloadVideo) {
                                    menuExpanded = false
                                    downloadMedia(
                                        TjDownloadRequest(
                                            url = video.videoUrl,
                                            base64 = null,
                                            kind = TjDownloadKind.VIDEO,
                                            suggestedName = "TJCHATT_${resolvedName}_video",
                                            sourceCollection = "videos",
                                            sourceId = video.id,
                                            sourceOwnerId = video.authorId
                                        )
                                    )
                                }
                            }
                            if (isOwnVideo && onChangePrivacy != null) {
                                DropdownMenuItem(
                                    text = { Text(strings.privacyChange) },
                                    onClick = {
                                        menuExpanded = false
                                        showPrivacyDialog = true
                                    }
                                )
                            }
                            if (isOwnVideo) {
                                DropdownMenuItem(
                                    text = { Text(strings.deleteVideoLabel, color = CallDeclineRed) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = null,
                                            tint = CallDeclineRed
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteConfirm = true
                                    }
                                )
                            } else if (onBlockAuthorClick != null) {
                                com.torjanan.tjchatt.ui.components.ReportMenuItem(
                                    target = com.torjanan.tjchatt.data.repository.ReportTarget(
                                        targetType = "video",
                                        targetId = video.id,
                                        reportedUserId = video.authorId,
                                        label = resolvedName
                                    )
                                ) { menuExpanded = false }
                                DropdownMenuItem(
                                    text = { Text(strings.blockName.replace("%s", resolvedName)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Block,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showBlockConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (video.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = video.caption,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (video.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                val isLong = video.description.length > 110
                Text(
                    text = video.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (descriptionExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(enabled = isLong) {
                        descriptionExpanded = !descriptionExpanded
                    }
                )
                if (isLong) {
                    Text(
                        text = if (descriptionExpanded) strings.showLessLabel else strings.showMoreLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AquaMintDeep,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable { descriptionExpanded = !descriptionExpanded }
                    )
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                    .background(Color.Black)
            ) {
                if (isActivePlayer) {
                    VideoExoPlayerView(
                        videoUrl = video.videoUrl,
                        autoPlay = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = onOpenFullScreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(TjPremiumTokens.SpaceSm)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .testTag("fullscreen_video_${video.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = strings.fullScreenVideo,
                            tint = Color.White
                        )
                    }
                } else {
                    if (video.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = strings.thumbnailFor.format(video.caption),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onPlayInline() }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(AquaMintInk, TjGoldDark))
                                )
                                .clickable { onPlayInline() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = video.caption,
                                tint = AquaMint.copy(alpha = 0.35f),
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }

                    // Scrim for legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.62f)
                                    )
                                )
                            )
                    )

                    // Play button
                    Surface(
                        onClick = onPlayInline,
                        shape = CircleShape,
                        color = AquaMintDeep.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(58.dp)
                            .testTag("play_video_${video.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = strings.playVideo,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    // Full-screen button
                    IconButton(
                        onClick = onOpenFullScreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(TjPremiumTokens.SpaceSm)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .testTag("fullscreen_video_${video.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = strings.openFullScreenVideo,
                            tint = Color.White
                        )
                    }

                    // Size & duration pills
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                        ) {
                            Text(
                                text = VideoUtils.formatFileSizeMb(video.fileSizeBytes),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                            )
                        }
                        if (video.durationMs > 0L) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                            ) {
                                Text(
                                    text = VideoUtils.formatVideoDuration(video.durationMs),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeartReactionButton(
                    current = currentReaction,
                    count = video.likesCount,
                    reactionCounts = video.reactionCounts,
                    onReact = { target ->
                        onReact(target)
                        if (target != null && !isOwnVideo) {
                            TjPush.notify(
                                video.authorId,
                                PushNotifyClient.EVENT_REACTION,
                                "${target.flowerEmoji} on your video"
                            )
                        }
                    },
                    modifier = Modifier.testTag("like_video_${video.id}")
                )

                Surface(
                    onClick = onCommentClick,
                    shape = RoundedCornerShape(50),
                    color = TjOptionColors.Comment.copy(alpha = 0.22f),
                    border = BorderStroke(1.3.dp, TjOptionColors.Comment.copy(alpha = 0.75f)),
                    modifier = Modifier.testTag("comment_video_${video.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = strings.commentOnVideo,
                            tint = TjOptionColors.Comment,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = "${video.commentsCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (onFavouriteClick != null) {
                    Surface(
                        onClick = onFavouriteClick,
                        shape = RoundedCornerShape(50),
                        color = TjOptionColors.Favourite.copy(alpha = 0.22f),
                        border = BorderStroke(1.3.dp, TjOptionColors.Favourite.copy(alpha = 0.75f)),
                        modifier = Modifier.testTag("favourite_video_${video.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavourite) strings.removeFavourites else strings.addFavourites,
                                tint = YellowHeartGold,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(strings.savedPosts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isOwnVideo || video.allowShare) {
                Surface(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(50),
                    color = TjOptionColors.Share.copy(alpha = 0.22f),
                    border = BorderStroke(1.3.dp, TjOptionColors.Share.copy(alpha = 0.75f)),
                    modifier = Modifier.testTag("share_video_${video.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = strings.shareVideoAction,
                            tint = TjOptionColors.Share,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = if (video.sharesCount > 0) "${video.sharesCount}" else strings.shareLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
            }
        }
    }

    if (showPrivacyDialog && onChangePrivacy != null) {
        ChangePrivacyDialog(
            initialVisibility = video.visibility,
            initialAllowShare = video.allowShare,
            onDismiss = { showPrivacyDialog = false },
            onSave = { visibility, allowShare ->
                onChangePrivacy("videos", video.id, visibility, allowShare)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Music),
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteVideoTitle) },
            text = {
                Text(strings.deleteVideoBody.format(video.caption))
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER,
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick()
                    },
                    modifier = Modifier.testTag("confirm_delete_video_button")
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showBlockConfirm && onBlockAuthorClick != null) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Music),
            onDismissRequest = { showBlockConfirm = false },
            title = { Text(strings.blockNameQuestion.replace("%s", resolvedName)) },
            text = { Text(strings.blockConfirmBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showBlockConfirm = false
                        onBlockAuthorClick()
                    }
                ) {
                    Text(strings.block, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showBlockConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

/**
 * Media3 ExoPlayer surface wrapped safely with lifecycle pause and automatic disposal.
 */
@OptIn(UnstableApi::class)
@Composable
fun VideoExoPlayerView(
    videoUrl: String,
    autoPlay: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            playWhenReady = autoPlay
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "Unable to play this video. Check your connection and tap Retry."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = AquaMint,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        playbackError?.let { err ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(TjPremiumTokens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = strings.playbackError,
                    tint = CallDeclineRed,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = err,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                    onClick = {
                        playbackError = null
                        isBuffering = true
                        exoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = AquaMint)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                    Text(strings.retry, color = AquaMint)
                }
            }
        }
    }
}

@Composable
fun FullScreenVideoPlayerDialog(
    video: VideoPost,
    authorProfile: PublicProfile?,
    isLiked: Boolean,
    isOwnVideo: Boolean = false,
    currentReaction: HeartReaction? = null,
    onReact: (HeartReaction?) -> Unit = {},
    onDismiss: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAuthorClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val resolvedName = authorProfile?.displayName?.ifBlank { video.authorName } ?: video.authorName
    val resolvedHandle = authorProfile?.handle?.ifBlank { video.authorHandle } ?: video.authorHandle
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { video.authorAvatarUrl } ?: video.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            VideoExoPlayerView(
                videoUrl = video.videoUrl,
                autoPlay = true,
                modifier = Modifier.fillMaxSize()
            )

            // Top creator + close bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                    )
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onDismiss()
                            onAuthorClick()
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = TjPremiumTokens.AvatarSm,
                        isOnline = authorProfile?.isReallyOnline() == true
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Text(
                            text = resolvedName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resolvedHandle,
                            color = AquaMint,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.closeFullScreenPlayer,
                        tint = LocalContentColor.current
                    )
                }
            }

            // Bottom details + engagement bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 56.dp)
            ) {
                Text(
                    text = video.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (video.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                    Text(
                        text = video.description,
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceLg)
                ) {
                    HeartReactionButton(
                        current = currentReaction,
                        count = video.likesCount,
                        reactionCounts = video.reactionCounts,
                        onReact = { target ->
                            onReact(target)
                            if (target != null) {
                                TjPush.notify(
                                    video.authorId,
                                    PushNotifyClient.EVENT_REACTION,
                                    "${target.flowerEmoji} on your video"
                                )
                            }
                        },
                        darkBackdrop = true
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .clickable { onCommentClick() }
                            .padding(vertical = TjPremiumTokens.SpaceXs, horizontal = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = strings.comments,
                            tint = TjOptionColors.Comment,
                            modifier = Modifier.size(TjPremiumTokens.IconMd)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text("${video.commentsCount}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    if (isOwnVideo || video.allowShare) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .clickable { onShareClick() }
                            .padding(vertical = TjPremiumTokens.SpaceXs, horizontal = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = strings.shareLabel,
                            tint = TjOptionColors.Share,
                            modifier = Modifier.size(TjPremiumTokens.IconMd)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = if (video.sharesCount > 0) "${video.sharesCount}" else strings.shareLabel,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenMediaVideoDialog(
    videoUrl: String,
    title: String,
    subtitle: String? = null,
    isHd: Boolean = false,
    // Only media the viewer may already watch; canDownload=false hides
    // the pill entirely (blocked/private lock stays intact).
    // Fail-closed default, same as the photo dialogs.
    canDownload: Boolean = false,
    downloadName: String? = null,
    // Source doc for the fresh don't-share/privacy re-check at
    // download tap; null only where no owner lock exists (chat video).
    sourceCollection: String? = null,
    sourceId: String? = null,
    sourceOwnerId: String? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val downloadMedia = rememberTjMediaDownloader()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            VideoExoPlayerView(
                videoUrl = videoUrl,
                autoPlay = true,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                    )
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isHd) {
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Surface(
                                color = AquaMintDeep,
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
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
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (canDownload && videoUrl.isNotBlank()) {
                    TjDownloadPill(
                        onClick = {
                            downloadMedia(
                                TjDownloadRequest(
                                    url = videoUrl,
                                    base64 = null,
                                    kind = TjDownloadKind.VIDEO,
                                    suggestedName = downloadName,
                                    sourceCollection = sourceCollection,
                                    sourceId = sourceId,
                                    sourceOwnerId = sourceOwnerId
                                )
                            )
                        },
                        testTag = "fullscreen_video_download_button"
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.closeVideo,
                        tint = LocalContentColor.current
                    )
                }
            }
        }
    }
}

@Composable
fun UploadVideoDialog(
    uploadState: VideoUploadState,
    onDismiss: () -> Unit,
    onCancelUpload: () -> Unit,
    onResetUploadState: () -> Unit,
    defaultVisibility: String = ContentVisibility.PUBLIC,
    onUpload: (Uri, String, String, Uri?, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var caption by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var customThumbnailUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedMeta by remember { mutableStateOf<VideoMediaMetadata?>(null) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var sendInHd by remember { mutableStateOf(false) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }

    val isUploading = uploadState is VideoUploadState.Preparing || uploadState is VideoUploadState.Uploading

    LaunchedEffect(uploadState) {
        if (uploadState is VideoUploadState.Success) {
            caption = ""
            description = ""
            onResetUploadState()
            onDismiss()
        }
    }

    LaunchedEffect(selectedVideoUri) {
        val uri = selectedVideoUri
        if (uri == null) {
            inspectedMeta = null
            inspectError = null
            isInspecting = false
            return@LaunchedEffect
        }
        isInspecting = true
        inspectError = null
        val result = VideoUtils.inspectGalleryVideo(context.applicationContext, uri)
        isInspecting = false
        result.fold(
            onSuccess = { meta ->
                inspectedMeta = meta
                inspectError = null
                if (caption.isBlank()) {
                    val base = meta.displayName.substringBeforeLast('.').replace('_', ' ').trim()
                    if (base.isNotBlank() && !base.startsWith("video", ignoreCase = true)) {
                        caption = base.take(80)
                    }
                }
            },
            onFailure = { err ->
                inspectedMeta = null
                inspectError = err.message ?: "Unable to read selected video."
            }
        )
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            onResetUploadState()
        }
    }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customThumbnailUri = uri
        }
    }

    val autoThumbBitmap = remember(inspectedMeta?.thumbnailBytes) {
        val bytes = inspectedMeta?.thumbnailBytes ?: return@remember null
        try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isUploading) {
                onResetUploadState()
                onDismiss()
            }
        },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Batch2 layout: editor full screen, preview/caption ko
        // full jagah. Ek rang Coral.
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(containerColor = tjCoralSheetColor()),
            modifier = Modifier.fillMaxSize().imePadding()
                .padding(TjPremiumTokens.SpaceSm).tjCoralGridTile()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(TjPremiumTokens.SpaceMd)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TjCreateHeartOrb(size = 44.dp)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                        Text(
                            text = strings.uploadVideoLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (MaterialTheme.colorScheme.isDark) MaterialTheme.colorScheme.onSurface else SunsetCoralInk
                        )
                    }
                    if (!isUploading) {
                        TjGlassIconButton(
                            onClick = {
                                onResetUploadState()
                                onDismiss()
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = strings.closeUploadDialog)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

                // Gallery video selector button
                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_gallery_video_button")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        if (selectedVideoUri == null) strings.selectVideoGallery else strings.changeSelectedVideo
                    )
                }

                if (isInspecting) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(TjPremiumTokens.IconSm),
                            strokeWidth = 2.dp,
                            color = com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = strings.inspectingVideo,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                inspectError?.let { err ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = CallDeclineRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(TjPremiumTokens.SpaceSm)
                        )
                    }
                }

                // Thumbnail preview + metadata summary
                if (selectedVideoUri != null && inspectError == null && !isInspecting) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                            .background(com.torjanan.tjchatt.ui.theme.SunsetCoralInk)
                    ) {
                        when {
                            customThumbnailUri != null -> {
                                AsyncImage(
                                    model = customThumbnailUri,
                                    contentDescription = strings.customVideoThumbnail,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            autoThumbBitmap != null -> {
                                Image(
                                    bitmap = autoThumbBitmap,
                                    contentDescription = strings.autoVideoThumbnail,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = strings.videoReady,
                                        tint = com.torjanan.tjchatt.ui.theme.SunsetCoral,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        }
                        inspectedMeta?.let { meta ->
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${meta.displayName} (${VideoUtils.formatFileSizeMb(meta.fileSizeBytes)})",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 3,
                                    modifier = Modifier.weight(1f)
                                )
                                if (meta.durationMs > 0L) {
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = VideoUtils.formatVideoDuration(meta.durationMs),
                                        color = com.torjanan.tjchatt.ui.theme.SunsetCoral,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                            onClick = {
                                thumbPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUploading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_video_thumbnail_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(if (customThumbnailUri == null) strings.customThumbnailLabel else strings.changeThumbnailLabel)
                        }
                        if (customThumbnailUri != null) {
                            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                                onClick = { customThumbnailUri = null },
                                enabled = !isUploading
                            ) {
                                Text(strings.useAuto)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        enabled = !isUploading,
                        detailText = inspectedMeta?.let {
                            VideoUtils.formatResolution(it.widthPx, it.heightPx).takeIf { r -> r.isNotBlank() }
                        },
                        testTag = "video_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 120) caption = it },
                    label = { Text(strings.captionRequired) },
                    placeholder = { Text(strings.videoTitleHint) },
                    singleLine = true,
                    enabled = !isUploading,
                    supportingText = { Text("${caption.length}/120") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_caption_input")
                )

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 1000) description = it },
                    label = { Text(strings.descriptionOptional) },
                    placeholder = { Text(strings.videoDescHint) },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isUploading,
                    supportingText = { Text("${description.length}/1000") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_description_input")
                )

                // Premium creamy rose uploading card: progress, cancel,
                // retry — one shared page style for every upload.
                if (uploadState is VideoUploadState.Preparing ||
                    uploadState is VideoUploadState.Uploading ||
                    uploadState is VideoUploadState.Error
                ) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    TjUploadProgressCard(
                        state = uploadState,
                        title = strings.uploadingYourVideo,
                        onCancel = {
                            if (isUploading) onCancelUpload()
                            else {
                                onResetUploadState()
                                onDismiss()
                            }
                        },
                        onRetry = {
                            val uri = selectedVideoUri
                            if (uri != null && caption.trim().isNotEmpty() && !isInspecting && inspectError == null) {
                                onUpload(uri, caption, description, customThumbnailUri, inspectedMeta, sendInHd, visibility, allowShare)
                            }
                        },
                        cancelTestTag = "cancel_video_upload_button",
                        retryTestTag = "retry_video_upload_button",
                        progressTestTag = "video_upload_progress_bar"
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUploading || uploadState is VideoUploadState.Error) {
                        // Cancel / Retry are on the uploading card above.
                    } else {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                onResetUploadState()
                                onDismiss()
                            }
                        ) {
                            Text(strings.cancel)
                        }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        val canSubmit = selectedVideoUri != null &&
                            caption.trim().isNotEmpty() &&
                            !isInspecting &&
                            inspectError == null
                        TjGlassButton(tone = TjGlassTone.ORANGE,
                            onClick = {
                                val uri = selectedVideoUri ?: return@TjGlassButton
                                onUpload(uri, caption, description, customThumbnailUri, inspectedMeta, sendInHd, visibility, allowShare)
                            },
                            enabled = canSubmit,
                            modifier = Modifier.testTag("publish_video_button")
                        ) {
                            Text(if (uploadState is VideoUploadState.Error) strings.retryUploadLabel else strings.upload)
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCommentsBottomSheet(
    video: VideoPost,
    currentUserId: String,
    commentsState: UiState<List<VideoComment>>,
    profileById: Map<String, PublicProfile>,
    onDismiss: () -> Unit,
    onAddComment: (String, (Boolean) -> Unit) -> Unit,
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
                .fillMaxHeight(0.92f)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
        ) {
            TjSapphireSheetTop(title = strings.commentsOn.format(video.caption))
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = RoyalSapphireDeep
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
                                text = strings.noVideoCommentsYet,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = commentsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                            ) {
                                itemsIndexed(list, key = { _, cmt -> "${cmt.id.ifBlank { "vcmt" }}" }) { _, cmt ->
                                    val cmtAuthor = profileById[cmt.authorId]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = TjPremiumTokens.SpaceSm),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        TjThreadRail()
                                        Box(
                                            modifier = Modifier
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .clickable { onAuthorClick(cmt.authorId) }
                                        ) {
                                            UserAvatar(
                                                displayName = cmt.authorName,
                                                avatarUrl = cmtAuthor?.avatarUrl.orEmpty(),
                                                avatarBase64 = cmtAuthor?.avatarBase64.orEmpty(),
                                                size = TjPremiumTokens.AvatarSm
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                                .background(PearlLavenderSoft.copy(alpha = 0.75f))
                                                .padding(TjPremiumTokens.SpaceSm)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = PearlLavenderInk,
                                                    modifier = Modifier.clickable {
                                                        onAuthorClick(cmt.authorId)
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                Text(
                                                    text = formatRelativeTime(cmt.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = cmt.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (cmt.authorId != currentUserId && cmt.id.isNotBlank()) {
                                            com.torjanan.tjchatt.ui.components.ReportIconButton(
                                                target = com.torjanan.tjchatt.data.repository.ReportTarget(
                                                    targetType = "comment",
                                                    targetId = cmt.id,
                                                    parentType = "video",
                                                    parentId = video.id,
                                                    reportedUserId = cmt.authorId,
                                                    label = cmt.authorName
                                                )
                                            )
                                        }
                                        if ((cmt.authorId == currentUserId || video.authorId == currentUserId) && cmt.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { deleteCandidateCommentId = cmt.id },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = strings.deleteCommentAction,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    supportingText = { TjLengthCounter(commentText.trim().length, 500) },
                    singleLine = true,
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_comment_input")
                )
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                TjGlassIconButton(
                    onClick = {
                        val textToSend = commentText.trim()
                        if (textToSend.isNotBlank() && !isSendingComment) {
                            isSendingComment = true
                            onAddComment(textToSend) { success ->
                                isSendingComment = false
                                if (success) {
                                    TjPush.notify(
                                        video.authorId,
                                        PushNotifyClient.EVENT_COMMENT,
                                        textToSend
                                    )
                                    if (commentText.trim() == textToSend) commentText = ""
                                }
                            }
                        }
                    },
                    enabled = commentText.isNotBlank() && !isSendingComment,
                    modifier = Modifier.testTag("send_video_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.sendVideoComment,
                        tint = AquaMintDeep
                    )
                }
            }
        }
    }
    deleteCandidateCommentId?.let { commentId ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Music),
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
fun ShareVideoDialog(
    video: VideoPost,
    currentUserId: String,
    conversations: List<Conversation>,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onShareToChat: (Conversation) -> Unit,
    onExternalShareDone: () -> Unit,
    launchExternalShare: (Intent, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val canShare = video.authorId == currentUserId ||
        (video.visibility == "public" && video.allowShare)

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                Text(strings.shareVideo, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                if (!canShare) {
                    Text(strings.shareLockedVideo)
                }
                if (canShare) TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        val shareText = buildString {
                            append("${video.authorName} shared a video on TJ CHATT:\n")
                            append(video.caption)
                            if (video.description.isNotBlank()) {
                                append("\n${video.description}")
                            }
                            append("\n${video.videoUrl}")
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        onExternalShareDone()
                        launchExternalShare(shareIntent, strings.shareVideoVia)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = strings.shareOutsideApp)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.shareAnotherApp)
                }

                if (canShare && conversations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Text(strings.sendToTjChatt, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(conversations, key = { _, conv -> "${conv.id.ifBlank { "vconv" }}" }) { _, conv ->
                            val isSelf = conv.participantUids.size == 1 && conv.participantUids.first() == currentUserId
                            val partnerId = conv.participantUids.firstOrNull { it != currentUserId }
                            val partner = partnerId?.let { profileById[it] }
                            val name = when {
                                isSelf -> strings.savedMessages
                                conv.groupChat -> conv.title.ifBlank { strings.groupChatLabel }
                                partner != null -> partner.displayName
                                else -> "TJ Chat"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onShareToChat(conv)
                                        onDismiss()
                                    }
                                    .padding(vertical = TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (conv.groupChat) {
                                    Icon(Icons.Filled.Group, contentDescription = name, tint = AquaMintDeep)
                                } else {
                                    UserAvatar(
                                        displayName = name,
                                        avatarUrl = partner?.avatarUrl.orEmpty(),
                                        avatarBase64 = partner?.avatarBase64.orEmpty(),
                                        size = TjPremiumTokens.AvatarSm
                                    )
                                }
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(strings.close)
                }
            }
        }
    }
}

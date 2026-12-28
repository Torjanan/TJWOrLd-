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
import com.torjanan.tjchatt.ui.theme.VioletNeon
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
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ReelsScreen(
    currentUserId: String,
    profiles: List<PublicProfile>,
    conversations: List<Conversation>,
    reelsState: UiState<List<ReelItem>>,
    likedReelIds: Map<String, HeartReaction>,
    reelCommentsState: UiState<List<ReelComment>>,
    reelUploadState: VideoUploadState,
    initialReelId: String? = null,
    isPausedByOverlay: Boolean = false,
    onInitialReelConsumed: () -> Unit = {},
    onBack: () -> Unit,
    defaultVisibility: String = ContentVisibility.PUBLIC,
    onUploadReel: (Uri, String, String, String, Uri?, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit,
    onCancelReelUpload: () -> Unit,
    onResetReelUploadState: () -> Unit,
    onToggleReelLike: (ReelItem, HeartReaction?, HeartReaction?) -> Unit,
    onOpenReelComments: (ReelItem) -> Unit,
    onCloseReelComments: () -> Unit,
    onAddReelComment: (ReelItem, String, (Boolean) -> Unit) -> Unit,
    onDeleteReelComment: (ReelItem, String) -> Unit,
    onShareReelExternal: (ReelItem) -> Unit,
    onShareReelToChat: (ReelItem, Conversation) -> Unit,
    onDeleteReel: (ReelItem) -> Unit,
    onBlockUser: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    externalCreateTrigger: Int = 0,
    onExternalCreateConsumed: () -> Unit = {},
    onRetryReels: () -> Unit = {},
    onLoadMoreReels: () -> Unit = {},
    onLoadMoreReelComments: () -> Unit = {},
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reels = (reelsState as? UiState.Success)?.data.orEmpty()
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }

    var showUploadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(externalCreateTrigger) {
        if (externalCreateTrigger > 0) {
            onResetReelUploadState()
            showUploadDialog = true
            onExternalCreateConsumed()
        }
    }
    var activeCommentsReel by remember { mutableStateOf<ReelItem?>(null) }
    var shareTargetReel by remember { mutableStateOf<ReelItem?>(null) }
    var deleteConfirmReel by remember { mutableStateOf<ReelItem?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    var zoomToFill by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var lifecyclePaused by remember { mutableStateOf(false) }
    var showTapPlayPauseIndicator by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableLongStateOf(0L) }

    // Ensure voice note playback stops immediately upon entering Reels
    LaunchedEffect(Unit) {
        AudioNotePlayer.stop()
    }

    // Track Activity/Lifecycle ON_PAUSE and ON_RESUME so audio pauses immediately on background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> lifecyclePaused = true
                Lifecycle.Event.ON_RESUME -> lifecyclePaused = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pagerState = rememberPagerState(pageCount = { reels.size })

    // Pagination: fetch older reels before the pager runs out.
    LaunchedEffect(pagerState.currentPage, reels.size) {
        if (reels.isNotEmpty() && pagerState.currentPage >= reels.size - 3) {
            onLoadMoreReels()
        }
    }

    // Keep the viewer on the same reel when a new/focused reel is
    // prepended: remember current reel id, restore its page after the
    // list changes instead of shifting to a different reel.
    var currentReelId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pagerState.settledPage, reels) {
        reels.getOrNull(pagerState.settledPage)?.id?.let { currentReelId = it }
    }
    LaunchedEffect(reels) {
        val keepId = currentReelId ?: return@LaunchedEffect
        if (!initialReelId.isNullOrBlank()) return@LaunchedEffect
        val idx = reels.indexOfFirst { it.id == keepId }
        if (idx >= 0 && idx != pagerState.currentPage) {
            pagerState.scrollToPage(idx)
        }
    }

    // Scroll to notification-linked Reel once list is ready; consume
    // only when found, or after a short wait so a late focused fetch
    // still lands.
    LaunchedEffect(initialReelId, reels) {
        if (!initialReelId.isNullOrBlank() && reels.isNotEmpty()) {
            val targetIdx = reels.indexOfFirst { it.id == initialReelId }
            if (targetIdx >= 0) {
                pagerState.scrollToPage(targetIdx)
                onInitialReelConsumed()
            }
        }
    }
    LaunchedEffect(initialReelId) {
        if (!initialReelId.isNullOrBlank()) {
            delay(4000L)
            onInitialReelConsumed()
        }
    }

    // Reset manual pause when user swipes to a new Reel
    LaunchedEffect(pagerState.settledPage) {
        userPaused = false
        showTapPlayPauseIndicator = false
    }

    // Auto-hide center Play/Pause badge after tap
    LaunchedEffect(showTapPlayPauseIndicator, userPaused) {
        if (showTapPlayPauseIndicator) {
            delay(950L)
            showTapPlayPauseIndicator = false
        }
    }

    // Bounded 2-instance ExoPlayer pool (even/odd page parity ensures zero re-allocation on swipe)
    val reelAudioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }
    val playerSlot0 = remember(context) {
        ExoPlayer.Builder(context.applicationContext)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setAudioAttributes(reelAudioAttributes, true)
            }
    }
    val playerSlot1 = remember(context) {
        ExoPlayer.Builder(context.applicationContext)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setAudioAttributes(reelAudioAttributes, true)
            }
    }
    var slot0BoundKey by remember { mutableStateOf<String?>(null) }
    var slot1BoundKey by remember { mutableStateOf<String?>(null) }
    var slot0Buffering by remember { mutableStateOf(false) }
    var slot1Buffering by remember { mutableStateOf(false) }
    var slot0Error by remember { mutableStateOf(false) }
    var slot1Error by remember { mutableStateOf(false) }

    DisposableEffect(playerSlot0, playerSlot1) {
        val listener0 = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                slot0Buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) slot0Error = false
            }

            override fun onPlayerError(error: PlaybackException) {
                slot0Buffering = false
                slot0Error = true
            }
        }
        val listener1 = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                slot1Buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) slot1Error = false
            }

            override fun onPlayerError(error: PlaybackException) {
                slot1Buffering = false
                slot1Error = true
            }
        }
        playerSlot0.addListener(listener0)
        playerSlot1.addListener(listener1)
        onDispose {
            playerSlot0.removeListener(listener0)
            playerSlot1.removeListener(listener1)
            playerSlot0.release()
            playerSlot1.release()
        }
    }

    val shouldPlayActive = !userPaused &&
        !lifecyclePaused &&
        !isPausedByOverlay &&
        !showUploadDialog &&
        activeCommentsReel == null &&
        shareTargetReel == null &&
        deleteConfirmReel == null

    val currentPage = pagerState.currentPage.coerceIn(0, (reels.size - 1).coerceAtLeast(0))
    val settledPage = pagerState.settledPage.coerceIn(0, (reels.size - 1).coerceAtLeast(0))

    // Bind active Reel to currentPage % 2 and preload next Reel into the alternate slot
    LaunchedEffect(reels, currentPage, settledPage, shouldPlayActive, isMuted, retryNonce) {
        val volumeValue = if (isMuted) 0f else 1f
        playerSlot0.volume = volumeValue
        playerSlot1.volume = volumeValue

        if (reels.isEmpty()) {
            playerSlot0.playWhenReady = false
            playerSlot1.playWhenReady = false
            playerSlot0.stop()
            playerSlot1.stop()
            slot0BoundKey = null
            slot1BoundKey = null
            return@LaunchedEffect
        }

        val activeReel = reels.getOrNull(currentPage)
        val nextReel = reels.getOrNull(settledPage + 1)

        fun bindSlot(slotIndex: Int, reel: ReelItem?, autoPlay: Boolean) {
            val player = if (slotIndex == 0) playerSlot0 else playerSlot1
            val currentKey = if (slotIndex == 0) slot0BoundKey else slot1BoundKey
            if (reel == null || reel.videoUrl.isBlank()) {
                player.playWhenReady = false
                return
            }
            val nextKey = "${reel.id}|${reel.videoUrl}|$retryNonce"
            if (currentKey != nextKey) {
                if (slotIndex == 0) {
                    slot0BoundKey = nextKey
                    slot0Error = false
                    slot0Buffering = true
                } else {
                    slot1BoundKey = nextKey
                    slot1Error = false
                    slot1Buffering = true
                }
                player.setMediaItem(MediaItem.fromUri(reel.videoUrl))
                player.prepare()
            }
            player.playWhenReady = autoPlay
        }

        val activeSlot = currentPage % 2
        val preloadSlot = (activeSlot + 1) % 2
        bindSlot(activeSlot, activeReel, shouldPlayActive)
        if (nextReel != null && nextReel.id != activeReel?.id) {
            bindSlot(preloadSlot, nextReel, false)
        } else {
            val idlePlayer = if (preloadSlot == 0) playerSlot0 else playerSlot1
            idlePlayer.playWhenReady = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.Black)
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldNeon)
                }
            }

            is UiState.Error -> {
                ReelsEmptyOrErrorState(
                    icon = Icons.Filled.ErrorOutline,
                    title = "Could not load Reels",
                    description = reelsState.message,
                    actionLabel = "Retry",
                    onAction = onRetryReels
                )
            }

            is UiState.Success -> {
                if (reels.isEmpty()) {
                    ReelsEmptyOrErrorState(
                        icon = Icons.Filled.VideoLibrary,
                        title = "No Reels yet",
                        description = "Be the first creator on TJ CHATT Reels! Share a vertical short video with music & captions.",
                        actionLabel = "Create First Reel",
                        onAction = {
                            onResetReelUploadState()
                            showUploadDialog = true
                        }
                    )
                } else {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { index -> reels.getOrNull(index)?.id?.ifBlank { "reel_$index" } ?: "reel_$index" },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager")
                    ) { pageIndex ->
                        // List can shrink under the pager (delete/refresh): never index blind.
                        val reel = reels.getOrNull(pageIndex) ?: return@VerticalPager
                        val activeSlot = currentPage % 2
                        val preloadSlot = (activeSlot + 1) % 2
                        val preloadPageIndex = (settledPage + 1).takeIf { it < reels.size && it != currentPage }
                        val assignedSlot = when (pageIndex) {
                            currentPage -> activeSlot
                            preloadPageIndex -> preloadSlot
                            else -> null
                        }
                        val player = when (assignedSlot) {
                            0 -> playerSlot0
                            1 -> playerSlot1
                            else -> null
                        }
                        val isBuffering = when (assignedSlot) {
                            0 -> slot0Buffering
                            1 -> slot1Buffering
                            else -> false
                        }
                        val hasError = when (assignedSlot) {
                            0 -> slot0Error
                            1 -> slot1Error
                            else -> false
                        }
                        val isLiked = reel.id in likedReelIds
                        val isOwnReel = reel.authorId == currentUserId
                        val authorProfile = profileById[reel.authorId]
                        val isActivelyPlaying = pageIndex == currentPage &&
                            shouldPlayActive &&
                            !isBuffering &&
                            !hasError

                        ReelPagerPage(
                            reel = reel,
                            authorProfile = authorProfile,
                            player = player,
                            zoomToFill = zoomToFill,
                            isLiked = isLiked,
                            isOwnReel = isOwnReel,
                            isMuted = isMuted,
                            isActivelyPlaying = isActivelyPlaying,
                            isUserPaused = pageIndex == currentPage && userPaused,
                            showPlayPauseIndicator = pageIndex == currentPage && showTapPlayPauseIndicator,
                            isBuffering = pageIndex == currentPage && isBuffering && !hasError,
                            hasError = pageIndex == currentPage && hasError,
                            onTapTogglePlay = {
                                userPaused = !userPaused
                                showTapPlayPauseIndicator = true
                            },
                            onDoubleTapLike = {
                                if (!isLiked) {
                                    onToggleReelLike(reel, null, HeartReaction.RED)
                                    TjPush.notify(
                                        reel.authorId,
                                        PushNotifyClient.EVENT_REACTION,
                                        "🌸 on your reel"
                                    )
                                }
                            },
                            onRetryPlayback = {
                                retryNonce += 1L
                            },
                            currentReaction = likedReelIds[reel.id],
                            onReact = { target -> onToggleReelLike(reel, likedReelIds[reel.id], target) },
                            onCommentClick = {
                                activeCommentsReel = reel
                                onOpenReelComments(reel)
                            },
                            onShareClick = { shareTargetReel = reel },
                            onToggleMute = { isMuted = !isMuted },
                            onToggleResizeMode = { zoomToFill = !zoomToFill },
                            onDeleteClick = { deleteConfirmReel = reel },
                            onBlockCreatorClick = {
                                onBlockUser(reel.authorId)
                            },
                            onAuthorClick = { onAuthorClick(reel.authorId) },
                            onChangePrivacy = onChangePrivacy
                        )
                    }
                }
            }
        }

        // Top immersive overlay header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("reels_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back from Reels",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = "Reels",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reels.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                        ) {
                            Text(
                                text = "${currentPage + 1} / ${reels.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    if (reels.isNotEmpty()) {
                        Surface(
                            onClick = { zoomToFill = !zoomToFill },
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            modifier = Modifier.testTag("reels_fit_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = if (zoomToFill) "Fit video to screen" else "Fill video screen",
                                    tint = if (zoomToFill) YellowHeartGold else EmeraldNeon,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                Text(
                                    text = if (zoomToFill) "Fill" else "Fit",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            onResetReelUploadState()
                            showUploadDialog = true
                        },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.testTag("reels_create_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
                                .background(Brush.horizontalGradient(listOf(RoyalPurple, CosmicPink)))
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text("Create", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Reel Comments Bottom Sheet
    val commentsTarget = activeCommentsReel?.let { target ->
        reels.firstOrNull { it.id == target.id } ?: target
    }
    if (commentsTarget != null) {
        ReelCommentsBottomSheet(
            reel = commentsTarget,
            currentUserId = currentUserId,
            commentsState = reelCommentsState,
            onDismiss = {
                activeCommentsReel = null
                onCloseReelComments()
            },
            onSendComment = { text, onResult -> onAddReelComment(commentsTarget, text, onResult) },
            onDeleteComment = { commentId -> onDeleteReelComment(commentsTarget, commentId) },
            onAuthorClick = { uid ->
                activeCommentsReel = null
                onCloseReelComments()
                onAuthorClick(uid)
            },
            onLoadMoreComments = onLoadMoreReelComments
        )
    }

    // External share counts only when an app is actually chosen in
    // the chooser (cancel/failure counts nothing).
    var pendingExternalShareReel by remember { mutableStateOf<ReelItem?>(null) }
    val launchReelShareChooser = com.torjanan.tjchatt.ui.components
        .rememberExternalShareChooser {
            pendingExternalShareReel?.let { onShareReelExternal(it) }
            pendingExternalShareReel = null
        }

    // Share Reel Dialog (External chooser + TJ CHATT chats)
    shareTargetReel?.let { target ->
        ShareReelDialog(
            reel = target,
            currentUserId = currentUserId,
            conversations = conversations,
            onDismiss = { shareTargetReel = null },
            onShareExternal = {
                val musicLabel = ReelsRepository.formatMusicLabel(target)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Check out this Reel by ${target.authorName} on TJ CHATT:\n${target.caption}\n$musicLabel\n${target.videoUrl}"
                    )
                }
                pendingExternalShareReel = target
                launchReelShareChooser(shareIntent, "Share Reel")
                shareTargetReel = null
            },
            onShareToConversation = { conv ->
                onShareReelToChat(target, conv)
                shareTargetReel = null
            }
        )
    }

    // Owner Delete Confirmation Dialog
    deleteConfirmReel?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmReel = null },
            title = { Text("Delete Reel?") },
            text = { Text("This will permanently remove your Reel and its comments.") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        onDeleteReel(target)
                        deleteConfirmReel = null
                    },
                    modifier = Modifier.testTag("confirm_delete_reel_button")
                ) {
                    Text(strings.delete, color = CallDeclineRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { deleteConfirmReel = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Upload Short-Video Reel Dialog
    if (showUploadDialog) {
        UploadReelDialog(
            uploadState = reelUploadState,
            onDismiss = {
                val inFlight = reelUploadState is VideoUploadState.Preparing ||
                    reelUploadState is VideoUploadState.Uploading
                if (!inFlight) {
                    onResetReelUploadState()
                    showUploadDialog = false
                }
            },
            onCancelUpload = onCancelReelUpload,
            onResetUploadState = onResetReelUploadState,
            defaultVisibility = defaultVisibility,
            onUpload = { videoUri, caption, musicTitle, musicArtist, thumbUri, meta, hd, visibility, allowShare ->
                onUploadReel(videoUri, caption, musicTitle, musicArtist, thumbUri, meta, hd, visibility, allowShare)
            }
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ReelPagerPage(
    reel: ReelItem,
    authorProfile: PublicProfile?,
    player: ExoPlayer?,
    zoomToFill: Boolean,
    isLiked: Boolean,
    currentReaction: HeartReaction? = null,
    onReact: (HeartReaction?) -> Unit = {},
    isOwnReel: Boolean,
    isMuted: Boolean,
    isActivelyPlaying: Boolean,
    isUserPaused: Boolean,
    showPlayPauseIndicator: Boolean,
    isBuffering: Boolean,
    hasError: Boolean,
    onTapTogglePlay: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onRetryPlayback: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleResizeMode: () -> Unit,
    onDeleteClick: () -> Unit,
    onBlockCreatorClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val downloadMedia = rememberTjMediaDownloader()
    var captionExpanded by remember(reel.id) { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDoubleTapHeart by remember { mutableStateOf(false) }

    val resolvedName = authorProfile?.displayName?.ifBlank { reel.authorName } ?: reel.authorName
    val resolvedHandle = authorProfile?.handle?.ifBlank { reel.authorHandle } ?: reel.authorHandle
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { reel.authorAvatarUrl } ?: reel.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()
    val isVerified = authorProfile?.verifiedBadge == true
    val isOnline = authorProfile?.isReallyOnline() == true
    val musicLabel = remember(reel.musicTitle, reel.musicArtist, resolvedName) {
        ReelsRepository.formatMusicLabel(
            reel.copy(authorName = resolvedName)
        )
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "reel_like_scale"
    )

    val discTransition = rememberInfiniteTransition(label = "reel_music_disc")
    val discRotation by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_disc_rotation"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.Black)
            .pointerInput(reel.id) {
                detectTapGestures(
                    onTap = { onTapTogglePlay() },
                    onDoubleTap = {
                        onDoubleTapLike()
                        scope.launch {
                            showDoubleTapHeart = true
                            delay(720L)
                            showDoubleTapHeart = false
                        }
                    }
                )
            }
    ) {
        val isCompactHeight = maxHeight < 620.dp

        // Video Thumbnail backdrop for smooth transitions
        if (reel.thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = reel.thumbnailUrl,
                contentDescription = "Reel cover for ${reel.caption}",
                contentScale = if (zoomToFill) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Active / Preloaded Media3 TextureView PlayerView surface so video clips cleanly within pager & bar bounds
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_reel_player, null, false) as PlayerView
                    view.apply {
                        useController = false
                        resizeMode = if (zoomToFill) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setKeepContentOnPlayerReset(true)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== player) {
                        view.player = player
                    }
                    val desiredResize = if (zoomToFill) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    if (view.resizeMode != desiredResize) {
                        view.resizeMode = desiredResize
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                    )
                )
        )

        // Buffering spinner
        if (isBuffering) {
            CircularProgressIndicator(
                color = CosmicPink,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
            )
        }

        // Playback error overlay with Retry
        if (hasError) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(TjPremiumTokens.SpaceXl)
            ) {
                Column(
                    modifier = Modifier.padding(TjPremiumTokens.SpaceLg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "Reel playback error",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = "Unable to play this Reel",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = onRetryPlayback,
                        modifier = Modifier.testTag("reel_retry_button_${reel.id}")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.retry)
                    }
                }
            }
        }

        // Center double-tap pink flower burst animation
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = scaleIn(
                initialScale = 0.4f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 1.4f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            FlowerReactionIcon(
                reaction = HeartReaction.RED,
                modifier = Modifier.size(110.dp)
            )
        }

        // Center Play / Pause feedback icon when user taps or pauses
        AnimatedVisibility(
            visible = (isUserPaused || showPlayPauseIndicator) && !showDoubleTapHeart && !hasError,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUserPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (isUserPaused) "Paused" else "Playing",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Right-side vertical interaction rail (adaptively spaced above floating bottom dock)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .statusBarsPadding()
                // Bottom 76dp: TJ AI floating pill (44dp + margin) rail ke
                // aakhri button ko na dhake.
                .padding(top = 74.dp, end = 10.dp, bottom = 76.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp)
        ) {
            // Creator avatar button
            Box(
                modifier = Modifier
                    .clickable { onAuthorClick() }
                    .testTag("reel_avatar_button_${reel.id}"),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFFFFD9C9), CircleShape)
                        .padding(TjPremiumTokens.SpaceXs)
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = TjPremiumTokens.AvatarMd,
                        isOnline = isOnline
                    )
                }
            }

            // Heart reactions: tap = red, long-press = five hearts
            HeartReactionButton(
                current = currentReaction,
                count = reel.likesCount,
                reactionCounts = reel.reactionCounts,
                onReact = { target ->
                    onReact(target)
                    if (target != null && !isOwnReel) {
                        TjPush.notify(
                            reel.authorId,
                            PushNotifyClient.EVENT_REACTION,
                            "${target.flowerEmoji} on your reel"
                        )
                    }
                },
                darkBackdrop = true,
                compactRail = true,
                modifier = Modifier.testTag("reel_like_button_${reel.id}")
            )

            // Comment action + count
            ReelRailActionButton(
                icon = Icons.Filled.ChatBubble,
                iconTint = Color.White,
                countText = formatCompactCount(reel.commentsCount),
                contentDescription = "Comments",
                testTag = "reel_comment_button_${reel.id}",
                onClick = onCommentClick
            )

            // Share action + count (hidden when author set don't-share)
            if (isOwnReel || reel.allowShare) {
            ReelRailActionButton(
                icon = Icons.AutoMirrored.Filled.Reply,
                iconTint = Color.White,
                countText = formatCompactCount(reel.sharesCount),
                contentDescription = "Share Reel",
                testTag = "reel_share_button_${reel.id}",
                onClick = onShareClick
            )
            }

            // Mute / Unmute toggle
            ReelRailActionButton(
                icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                iconTint = if (isMuted) Color.White.copy(alpha = 0.78f) else YellowHeartGold,
                countText = if (isMuted) "Muted" else "Sound",
                contentDescription = if (isMuted) "Unmute Reel" else "Mute Reel",
                testTag = "reel_mute_button_${reel.id}",
                onClick = onToggleMute
            )

            // More options menu (Aspect Fit/Fill, Delete if owner, Block creator)
            Box {
                TjGlassIconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reel_more_button_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More Reel options",
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(TjPremiumTokens.IconLg)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if ((isOwnReel || reel.allowShare) && reel.videoUrl.isNotBlank()) {
                        TjDownloadMenuItem(label = "Download Reel") {
                            menuExpanded = false
                            downloadMedia(
                                TjDownloadRequest(
                                    url = reel.videoUrl,
                                    base64 = null,
                                    kind = TjDownloadKind.VIDEO,
                                    suggestedName = "TJCHATT_${resolvedName}_reel",
                                    sourceCollection = "reels",
                                    sourceId = reel.id,
                                    sourceOwnerId = reel.authorId
                                )
                            )
                        }
                    }
                    DropdownMenuItem(
                        text = { Text(if (zoomToFill) "Fit to Screen" else "Fill Screen") },
                        leadingIcon = {
                            Icon(Icons.Filled.AspectRatio, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleResizeMode()
                        }
                    )
                    if (isOwnReel && onChangePrivacy != null) {
                        DropdownMenuItem(
                            text = { Text("Privacy badlo") },
                            onClick = {
                                menuExpanded = false
                                showPrivacyDialog = true
                            }
                        )
                    }
                    if (isOwnReel) {
                        DropdownMenuItem(
                            text = { Text("Delete Reel", color = CallDeclineRed) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = CallDeclineRed
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Block $resolvedName") },
                            leadingIcon = {
                                Icon(Icons.Filled.Block, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                showBlockConfirm = true
                            }
                        )
                    }
                }
            }

            if (showPrivacyDialog && onChangePrivacy != null) {
                ChangePrivacyDialog(
                    initialVisibility = reel.visibility,
                    initialAllowShare = reel.allowShare,
                    onDismiss = { showPrivacyDialog = false },
                    onSave = { visibility, allowShare ->
                        onChangePrivacy("reels", reel.id, visibility, allowShare)
                    }
                )
            }

            if (showBlockConfirm) {
                AlertDialog(
                    onDismissRequest = { showBlockConfirm = false },
                    title = { Text("Block $resolvedName?") },
                    text = { Text("They will no longer be able to message or call you, and you will not see their posts. You can unblock them later in Settings.") },
                    confirmButton = {
                        TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                            onClick = {
                                showBlockConfirm = false
                                onBlockCreatorClick()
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

            // Spinning vinyl music disc indicator
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .rotate(if (isActivelyPlaying) discRotation else 0f)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(RoyalPurple, CosmicPink, Color(0xFF1A1424), GoldenAmber, RoyalPurple)
                        )
                    )
                    .border(1.5.dp, YellowHeartGold.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "Reel music disc",
                    tint = Color.White,
                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                )
            }
        }

        // Bottom scrim so caption/rail writing stays readable on
        // bright video (modern TikTok/Facebook standard).
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(240.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFF1A0812).copy(alpha = 0.72f))
                    )
                )
        )

        // Bottom-left creator info, caption, and music metadata HUD
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 520.dp)
                .padding(start = 16.dp, end = 82.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            // Creator name, verified badge, and handle
            Row(
                modifier = Modifier
                    .clickable { onAuthorClick() }
                    .testTag("reel_author_info_${reel.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = resolvedName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isVerified) {
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified creator",
                        tint = YellowHeartGold,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                Text(
                    text = "$resolvedHandle • ${formatRelativeTime(reel.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Expandable caption
            if (reel.caption.isNotBlank()) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = if (captionExpanded) 5 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable { captionExpanded = !captionExpanded }
                        .testTag("reel_caption_${reel.id}")
                )
            }

            // Music badge pill
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                modifier = Modifier.testTag("reel_music_badge_${reel.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = EmeraldNeon,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = musicLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ReelRailActionButton(
    icon: ImageVector,
    iconTint: Color,
    countText: String,
    contentDescription: String,
    testTag: String,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
    ) {
        // Modern short-video rail: 52dp frosted creamy-rose glass
        // circle, bold white glyph, readable on any video frame.
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFFFF3E4).copy(alpha = 0.30f),
                            Color(0xFF2A1020).copy(alpha = 0.55f)
                        )
                    )
                )
                .border(1.dp, Color(0xFFFFD9C9).copy(alpha = 0.65f), CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = iconModifier.size(TjPremiumTokens.IconLg)
            )
        }
        Text(
            text = countText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.38f))
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 1.dp)
        )
    }
}

@Composable
private fun ReelsEmptyOrErrorState(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = EmeraldNeon,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
            if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                TjGlassButton(tone = TjGlassTone.PRIMARY,
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_create_reel_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReelCommentsBottomSheet(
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
    var isSendingComment by remember { mutableStateOf(false) }
    val commentsListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearTopEffect(commentsListState) {
        onLoadMoreComments()
    }
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(comments.lastOrNull()?.id) {
        if (comments.isNotEmpty()) commentsListState.animateScrollToItem(comments.lastIndex)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reel Comments (${reel.commentsCount})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = reel.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close comments")
                }
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            HorizontalDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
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
                                text = "No comments yet. Start the conversation!",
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
                                            color = MaterialTheme.colorScheme.surfaceVariant,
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
                                        if ((cmt.authorId == currentUserId || reel.authorId == currentUserId) && cmt.id.isNotBlank()) {
                                            TjGlassIconButton(
                                                onClick = { onDeleteComment(cmt.id) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("delete_reel_comment_${cmt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete comment",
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
                        contentDescription = "Post comment",
                        tint = EmeraldPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareReelDialog(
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
        title = { Text("Share Reel") },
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
                    Text("🔒 Yeh reel share nahi ho sakti — owner ne privacy lock lagaya hai.")
                }
                if (canShare) TjGlassButton(tone = TjGlassTone.PRIMARY,
                    onClick = onShareExternal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_reel_external_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text("Share Outside TJ CHATT")
                }

                if ((reel.authorId == currentUserId || (reel.visibility == "public" && reel.allowShare)) && conversations.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceXs))
                    Text(
                        text = "Send to a TJ CHATT Conversation",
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
                                if (conv.groupChat) "Group Chat" else "Direct Chat"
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
                                        contentDescription = "Send Reel",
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
private fun UploadReelDialog(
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
                        text = "Create TJ Reel",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TjGlassIconButton(
                        onClick = onDismiss,
                        enabled = !inFlight
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Reel creator")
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
                                contentDescription = "Selected Reel preview",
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
                            CircularProgressIndicator(color = EmeraldPrimary, modifier = Modifier.size(TjPremiumTokens.IconMd))
                            Text("Inspecting selected video...", style = MaterialTheme.typography.bodySmall)
                        } else if (inspectedMetadata != null) {
                            val meta = inspectedMetadata
                            Text(
                                text = "${meta?.displayName.orEmpty()} • ${VideoUtils.formatVideoDuration(meta?.durationMs ?: 0L)} • ${VideoUtils.formatFileSizeMb(meta?.fileSizeBytes ?: 0L)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        } else {
                            Text(
                                text = "Choose a short video (max 3 min • 100 MB)",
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
                    Text(if (selectedVideoUri == null) "Select Video (Gallery / Files)" else "Change Selected Video")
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
                        Text(if (customThumbUri != null) "Change Cover Photo" else "Optional Custom Cover Photo")
                    }
                    if (customThumbUri != null) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = { customThumbUri = null },
                            enabled = !inFlight
                        ) {
                            Text("Clear")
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
                    label = { Text("Reel Caption (required)") },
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
                        label = { Text("Music Title (optional)") },
                        singleLine = true,
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_music_title_input")
                    )
                    OutlinedTextField(
                        value = musicArtist,
                        onValueChange = { if (it.length <= 60) musicArtist = it },
                        label = { Text("Artist (optional)") },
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
                        title = "Uploading your Reel",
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
                            Text("Publish Reel")
                        }
                    }
                }
            }
        }
    }
}

internal fun formatCompactCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", safe / 1_000_000.0)
        safe >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", safe / 1_000.0)
        else -> safe.toString()
    }
}

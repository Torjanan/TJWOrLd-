package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.TjGoldDark
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.components.tjCreamyOrbFrame
import com.torjanan.tjchatt.ui.theme.Creamy
import com.torjanan.tjchatt.ui.theme.CreamyDeep
import com.torjanan.tjchatt.ui.theme.CreamyInk
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelComment
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.repository.ReelsRepository
import com.torjanan.tjchatt.ui.components.ChangePrivacyDialog
import com.torjanan.tjchatt.ui.components.TjDownloadMenuItem
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.FlowerReactionIcon
import com.torjanan.tjchatt.ui.components.HeartReactionButton
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.TjGoldSoft
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import androidx.compose.material.icons.automirrored.filled.Reply
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.OptionShare
import com.torjanan.tjchatt.ui.theme.TjSceneFF1A0812
import com.torjanan.tjchatt.ui.theme.TjSceneFF1A1424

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
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    favouriteIds: Set<String> = emptySet(),
    onToggleFavourite: ((String) -> Unit)? = null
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
    var zoomToFill by remember { mutableStateOf(true) } // default full-screen fill, Fit toggle se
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

    // Reels 4: creamy frame orb — bahar creamy bunyad.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .then(tjCreamyBackdrop(TjScreenColours.Reels))
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TjGold)
                }
            }

            is UiState.Error -> {
                ReelsEmptyOrErrorState(
                    icon = Icons.Filled.ErrorOutline,
                    title = strings.reelsLoadError,
                    description = reelsState.message,
                    actionLabel = strings.retry,
                    onAction = onRetryReels
                )
            }

            is UiState.Success -> {
                if (reels.isEmpty()) {
                    ReelsEmptyOrErrorState(
                        icon = Icons.Filled.VideoLibrary,
                        title = strings.noReelsYet,
                        description = strings.firstReelHint,
                        actionLabel = strings.createFirstReel,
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
                            onChangePrivacy = onChangePrivacy,
                            isFavourite = "reel:${reel.id}" in favouriteIds,
                            onFavouriteClick = onToggleFavourite?.let { toggle -> { toggle("reel:${reel.id}") } }
                        )
                    }
                }
            }
        }

        // NAYA STRUCTURE Batch 1 (Reels): upar floating glass bar —
        // pehle poori chaudi gradient patti thi. Back + title + count
        // left group, Fit/Fill + Create right group, ek hi panel mein.
        Surface(
            color = Color.Black.copy(alpha = 0.42f),
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(RosePrimary.copy(alpha = 0.6f), TjGold.copy(alpha = 0.7f)))
            ),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                .testTag("reels_top_glass_bar")
        ) {
        Box(
            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs)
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CreamySoft.copy(alpha = 0.88f))
                            .testTag("reels_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backFromReels,
                            tint = CreamyInk
                        )
                    }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.openReels,
                        style = MaterialTheme.typography.titleMedium,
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
                            color = CreamySoft.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, TjGold.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            modifier = Modifier.height(40.dp).testTag("reels_fit_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = if (zoomToFill) strings.fitVideoScreen else strings.fillVideoScreen,
                                    tint = if (zoomToFill) TjGold else CreamyInk,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                Text(
                                    text = if (zoomToFill) strings.fillLabel else strings.fitLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CreamyInk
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
                                .background(Brush.horizontalGradient(listOf(CreamySoft, TjGold)))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = CreamyInk,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(strings.createLabel, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium, color = CreamyInk)
                        }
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
                launchReelShareChooser(shareIntent, strings.shareReel)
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
            containerColor = tjSheetColor(TjScreenColours.Report),
            onDismissRequest = { deleteConfirmReel = null },
            title = { Text(strings.deleteReelTitle) },
            text = { Text(strings.deleteReelBody) },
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
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    isFavourite: Boolean = false,
    onFavouriteClick: (() -> Unit)? = null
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
            .tjCreamyOrbFrame()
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
                contentDescription = strings.reelCoverFor.format(reel.caption),
                contentScale = if (zoomToFill) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Active / Preloaded Media3 TextureView PlayerView surface so video clips cleanly within pager & bar bounds
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_reel_player, FrameLayout(ctx), false) as PlayerView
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
                color = CreamySoft,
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
                        contentDescription = strings.reelPlaybackError,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.unablePlayReel,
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
                    contentDescription = if (isUserPaused) strings.pausedLabel else strings.playingLabel,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // NAYA rail structure: saare actions ek creamy-rose glass
        // panel ke andar (pehle khule mein tairte thay) — avatar upar,
        // phir like/comment/share/favourite/mute/more/disc tartib se.
        Surface(
            color = Color.Black.copy(alpha = 0.24f),
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(
                0.8.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), TjGold.copy(alpha = 0.32f)))
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .statusBarsPadding()
                .padding(top = 60.dp, end = 6.dp, bottom = TjPremiumTokens.SpaceSm)
                .testTag("reel_rail_glass_panel")
        ) {
        Column(
            modifier = Modifier
                .width(70.dp)
                .padding(vertical = 8.dp, horizontal = 2.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 7.dp)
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
                        .border(2.5.dp, Brush.linearGradient(listOf(CreamySoft, TjGold, RosePrimary)), CircleShape)
                        .padding(TjPremiumTokens.SpaceXs)
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = TjPremiumTokens.AvatarSm,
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
                iconTint = Color(0xFF2B2335),
                countText = formatCompactCount(reel.commentsCount),
                contentDescription = strings.comments,
                testTag = "reel_comment_button_${reel.id}",
                bareIcon = false,
                onClick = onCommentClick
            )

            // Share action + count (hidden when author set don't-share)
            if (isOwnReel || reel.allowShare) {
            ReelRailActionButton(
                icon = Icons.AutoMirrored.Filled.Reply,
                iconTint = OptionShare,
                countText = formatCompactCount(reel.sharesCount),
                contentDescription = strings.shareReel,
                testTag = "reel_share_button_${reel.id}",
                bareIcon = false,
                onClick = onShareClick
            )
            }

            if (onFavouriteClick != null) {
                ReelRailActionButton(
                    icon = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    iconTint = TjGoldDeep,
                    countText = if (isFavourite) "Saved" else "Save",
                    contentDescription = if (isFavourite) strings.removeFavourites else strings.addFavourites,
                    testTag = "favourite_reel_${reel.id}",
                    bareIcon = false,
                    onClick = onFavouriteClick
                )
            }

            // Mute / Unmute toggle
            ReelRailActionButton(
                icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                iconTint = if (isMuted) Color(0xFF6B7785) else AquaTeal,
                countText = if (isMuted) "Muted" else "Sound",
                contentDescription = if (isMuted) strings.unmuteReel else strings.muteReel,
                testTag = "reel_mute_button_${reel.id}",
                bareIcon = false,
                onClick = onToggleMute
            )

            // More options menu (Fit/Fill top pill par hai, duplicate nahi; Delete/Block yahan)
            Box {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        CreamySoft.copy(alpha = 0.90f),
                                        Creamy.copy(alpha = 0.80f),
                                        CreamyDeep.copy(alpha = 0.76f)
                                    )
                                )
                            )
                            .border(1.2.dp, TjGold.copy(alpha = 0.82f), CircleShape)
                            .clickable { menuExpanded = true }
                            .testTag("reel_more_button_${reel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = strings.moreReelOptions,
                            tint = TjGoldDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.moreLabel,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if ((isOwnReel || reel.allowShare) && reel.videoUrl.isNotBlank()) {
                        TjDownloadMenuItem(label = strings.downloadReelLabel) {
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
                    if (isOwnReel && onChangePrivacy != null) {
                        DropdownMenuItem(
                            text = { Text(strings.privacyChange) },
                            onClick = {
                                menuExpanded = false
                                showPrivacyDialog = true
                            }
                        )
                    }
                    if (isOwnReel) {
                        DropdownMenuItem(
                            text = { Text(strings.deleteReelLabel, color = CallDeclineRed) },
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
                        com.torjanan.tjchatt.ui.components.ReportMenuItem(
                            target = com.torjanan.tjchatt.data.repository.ReportTarget(
                                targetType = "reel",
                                targetId = reel.id,
                                reportedUserId = reel.authorId,
                                label = resolvedName
                            )
                        ) { menuExpanded = false }
                        DropdownMenuItem(
                            text = { Text(strings.blockName.replace("%s", resolvedName)) },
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
                    containerColor = tjSheetColor(TjScreenColours.Blocked),
                    onDismissRequest = { showBlockConfirm = false },
                    title = { Text(strings.blockNameQuestion.replace("%s", resolvedName)) },
                    text = { Text(strings.blockConfirmBody) },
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
                    .size(32.dp)
                    .rotate(if (isActivelyPlaying) discRotation else 0f)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(TjGoldDark, RoseDeep, TjSceneFF1A1424, GoldenAmber, TjGoldDeep)
                        )
                    )
                    .border(1.5.dp, YellowHeartGold.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = strings.reelMusicDisc,
                    tint = Color.White,
                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                )
            }
        }
        }

        // Bottom scrim so caption/rail writing stays readable on
        // bright video (modern TikTok/Facebook standard).
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, TjSceneFF1A0812.copy(alpha = 0.72f))
                    )
                )
        )

        // NAYA bottom structure: creator + caption + music ek glass
        // info card ke andar (pehle khula text tha), rail panel ke
        // sath jagah chhod kar.
        Surface(
            color = Color.Black.copy(alpha = 0.36f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                0.7.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), TjGold.copy(alpha = 0.30f)))
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 520.dp)
                .padding(start = TjPremiumTokens.SpaceSm, end = 84.dp, bottom = TjPremiumTokens.SpaceSm)
                .testTag("reel_info_glass_card")
        ) {
        Column(
            modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
        ) {
            // Creator name + verified badge on line 1; handle + time on line 2
            // so narrow/large-font screens never clip the creator's display name.
            Column(
                modifier = Modifier
                    .clickable { onAuthorClick() }
                    .testTag("reel_author_info_${reel.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.titleSmall,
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
                            contentDescription = strings.verifiedCreator,
                            tint = YellowHeartGold,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                    }
                }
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
                    style = MaterialTheme.typography.bodySmall,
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
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = TjGoldSoft,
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
}

@Composable
private fun ReelRailActionButton(
    icon: ImageVector,
    iconTint: Color,
    countText: String,
    contentDescription: String,
    testTag: String,
    iconModifier: Modifier = Modifier,
    bareIcon: Boolean = false,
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
                .size(48.dp)
                .then(
                    if (bareIcon) Modifier else Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    CreamySoft.copy(alpha = 0.94f),
                                    Creamy.copy(alpha = 0.88f),
                                    CreamyDeep.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .border(1.2.dp, TjGold.copy(alpha = 0.85f), CircleShape)
                )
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
                modifier = iconModifier.size(if (bareIcon) 26.dp else TjPremiumTokens.IconMd)
            )
        }
        Text(
            text = countText,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(horizontal = 6.dp, vertical = 1.dp)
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
                    .background(CreamySoft.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = TjGold,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CreamyInk
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamyInk.copy(alpha = 0.78f)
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

internal fun formatCompactCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", safe / 1_000_000.0)
        safe >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", safe / 1_000.0)
        else -> safe.toString()
    }
}

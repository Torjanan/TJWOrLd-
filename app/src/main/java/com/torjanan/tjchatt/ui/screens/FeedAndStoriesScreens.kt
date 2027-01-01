package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.tjStoryTrayBubble
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.components.tjSheetColor
import com.torjanan.tjchatt.ui.components.TjLengthCounter
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.ui.components.TjSapphireSheetTop
import com.torjanan.tjchatt.ui.components.TjThreadRail
import com.torjanan.tjchatt.ui.components.tjPearlSheetColor
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.Story
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.ui.components.ShimmerFeedSkeletonList
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.TjGlassPanel
import com.torjanan.tjchatt.ui.components.TjQuickActionTile
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatePill
import com.torjanan.tjchatt.ui.theme.RoseDeep
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Sensors
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.AquaMintSoft
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    currentUserId: String,
    isOffline: Boolean,
    myProfile: PublicProfile?,
    profiles: List<PublicProfile>,
    acceptedFriendIds: Set<String>,
    conversations: List<Conversation>,
    postsState: UiState<List<Post>>,
    likedPostIds: Map<String, HeartReaction>,
    storiesState: UiState<List<Story>>,
    commentsState: UiState<List<PostComment>>,
    videosState: UiState<List<VideoPost>>,
    likedVideoIds: Map<String, HeartReaction>,
    videoCommentsState: UiState<List<VideoComment>>,
    videoUploadState: VideoUploadState,
    requestedFeedTab: Int? = null,
    onFeedTabRequestConsumed: () -> Unit = {},
    onRefreshFeed: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenReels: () -> Unit = {},
    onOpenAi: () -> Unit = {},
    onOpenSearch: () -> Unit,
    // (text, pickedUri, hd, cloudinaryPhotoUrl) — photo already uploaded by the dialog.
    onCreatePost: (String, Uri?, Boolean, String?, String, Boolean) -> Unit,
    onToggleLike: (Post, HeartReaction?, HeartReaction?) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (Post, String, (Boolean) -> Unit) -> Unit,
    onShareExternal: (Post) -> Unit,
    onShareToChat: (Post, Conversation) -> Unit,
    onDeletePost: (String) -> Unit,
    onUploadVideo: (Uri, String, String, Uri?, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit,
    onCancelVideoUpload: () -> Unit,
    onResetVideoUploadState: () -> Unit,
    onToggleVideoLike: (VideoPost, HeartReaction?, HeartReaction?) -> Unit,
    onOpenVideoComments: (VideoPost) -> Unit,
    onCloseVideoComments: () -> Unit,
    onAddVideoComment: (VideoPost, String, (Boolean) -> Unit) -> Unit,
    onDeleteVideoComment: (VideoPost, String) -> Unit,
    onShareVideoExternal: (VideoPost) -> Unit,
    onShareVideoToChat: (VideoPost, Conversation) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onBlockUser: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    storyUploadState: VideoUploadState = VideoUploadState.Idle,
    // (caption, backgroundHex, pickedUri, hd, cloudinaryPhotoUrl)
    onCreateStory: (String, String, Uri?, Boolean, String?, String, Boolean) -> Unit,
    onCreateVideoStory: (Uri, String, String, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onCancelStoryUpload: () -> Unit = {},
    onResetStoryUploadState: () -> Unit = {},
    onDeleteStory: (Story) -> Unit = {},
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    onMarkStoryViewed: (String) -> Unit,
    savedPostIds: Set<String> = emptySet(),
    onToggleSavePost: ((String) -> Unit)? = null,
    onOpenNotifications: () -> Unit = {},
    onOpenCalls: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenChats: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    externalCreateTrigger: Int = 0,
    externalCreateAction: String? = null,
    onExternalCreateConsumed: () -> Unit = {},
    onRetryFeed: () -> Unit = {},
    activeLiveStreams: List<LiveStream> = emptyList(),
    onWatchLive: (String) -> Unit = {},
    onGoLive: () -> Unit = {},
    onOpenExplore: () -> Unit = {},
    onLoadMorePosts: () -> Unit = {},
    onLoadMoreVideos: () -> Unit = {},
    onLoadMoreComments: () -> Unit = {},
    onLoadMoreVideoComments: () -> Unit = {},
    onLoadMoreStories: () -> Unit = {},
    // Notification / Explore tap: scroll to this exact post/video.
    requestedPostId: String? = null,
    onRequestedPostConsumed: () -> Unit = {},
    requestedVideoId: String? = null,
    onRequestedVideoConsumed: () -> Unit = {},
    // By-id fetched copies merged in when older than loaded pages.
    focusedPost: Post? = null,
    focusedVideo: VideoPost? = null,
    savedPostsFetched: List<Post> = emptyList(),
    onDeletePostComment: (Post, String) -> Unit = { _, _ -> },
    postsLoadingMore: Boolean = false,
    postsLoadMoreFailed: Boolean = false,
    onRetryLoadMorePosts: () -> Unit = {},
    videosLoadingMore: Boolean = false,
    videosLoadMoreFailed: Boolean = false,
    onRetryLoadMoreVideos: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    // Ek hi merged home feed: doston ke posts, sab ke posts aur videos
    // ek saath, waqt ke hisaab se. Alag tabs nahi hain.
    val feedListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(feedListState) {
        onLoadMorePosts()
        onLoadMoreVideos()
    }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showCreatePostDialog by remember { mutableStateOf(false) }
    var showUploadVideoDialog by remember { mutableStateOf(false) }
    var showCreateStoryDialog by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var activeInlineVideoId by remember { mutableStateOf<String?>(null) }
    var fullScreenVideo by remember { mutableStateOf<VideoPost?>(null) }
    var activeCommentsVideo by remember { mutableStateOf<VideoPost?>(null) }
    var shareTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Triple<ImageBitmap, String, Boolean>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val activeLiveByHost = remember(activeLiveStreams) { activeLiveStreams.associateBy { it.hostId } }
    val activeDisplayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User"
    val activeHandle = myProfile?.handle?.takeIf { it.isNotBlank() } ?: "@tj_${currentUserId.take(4)}"
    val followingSet = remember(currentUserId, acceptedFriendIds) { acceptedFriendIds + currentUserId }

    LaunchedEffect(requestedFeedTab) {
        if (requestedFeedTab != null) onFeedTabRequestConsumed()
    }

    // Focused (by-id) post/video first so a notification/Explore tap
    // lands on it even when it is older than the loaded pages.
    val feedPosts = remember(postsState, focusedPost) {
        val loaded = (postsState as? UiState.Success)?.data.orEmpty()
        if (focusedPost != null && loaded.none { it.id == focusedPost.id }) {
            listOf(focusedPost) + loaded
        } else {
            loaded
        }
    }
    val feedVideos = remember(videosState, focusedVideo) {
        val loaded = (videosState as? UiState.Success)?.data.orEmpty()
        if (focusedVideo != null && loaded.none { it.id == focusedVideo.id }) {
            listOf(focusedVideo) + loaded
        } else {
            loaded
        }
    }

    val mergedFeed = remember(feedPosts, feedVideos) {
        (feedPosts.map { (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) to (it as Any) } +
            feedVideos.map { (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) to (it as Any) })
            .sortedByDescending { it.first }
            .map { it.second }
    }

    // Scroll to the requested post (4 structure items sit above feed:
    // hero panel, stories section, composer, feed section header).
    LaunchedEffect(requestedPostId, mergedFeed) {
        val targetId = requestedPostId ?: return@LaunchedEffect
        val index = mergedFeed.indexOfFirst { (it as? Post)?.id == targetId }
        if (index >= 0) {
            delay(120L)
            feedListState.animateScrollToItem(index + 4)
            onRequestedPostConsumed()
        }
    }
    // Unknown/deleted post: stop waiting after a few seconds instead
    // of leaving a stale request that jumps later.
    LaunchedEffect(requestedPostId) {
        if (requestedPostId != null) {
            delay(8_000L)
            onRequestedPostConsumed()
        }
    }
    LaunchedEffect(requestedVideoId, mergedFeed) {
        val targetId = requestedVideoId ?: return@LaunchedEffect
        val index = mergedFeed.indexOfFirst { (it as? VideoPost)?.id == targetId }
        if (index >= 0) {
            delay(120L)
            feedListState.animateScrollToItem(index + 4)
            onRequestedVideoConsumed()
        }
    }
    LaunchedEffect(requestedVideoId) {
        if (requestedVideoId != null) {
            delay(8_000L)
            onRequestedVideoConsumed()
        }
    }

    LaunchedEffect(externalCreateTrigger) {
        if (externalCreateTrigger > 0 && externalCreateAction != null) {
            when (externalCreateAction) {
                "post" -> showCreatePostDialog = true
                "story" -> {
                    onResetStoryUploadState()
                    showCreateStoryDialog = true
                }
                "video" -> {
                    onResetVideoUploadState()
                    showUploadVideoDialog = true
                }
            }
            onExternalCreateConsumed()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                activeInlineVideoId = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleStoriesState = remember(storiesState) {
        when (storiesState) {
            is UiState.Success -> {
                val dayAgoMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
                val fresh = storiesState.data.filter { story ->
                    val createdMs = story.createdAt?.toDate()?.time
                    createdMs == null || createdMs >= dayAgoMs
                }
UiState.Success(fresh)
            }
            else -> storiesState
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AquaMintSoft.copy(alpha = 0.65f),
                        Color.Transparent,
                        PearlLavenderSoft.copy(alpha = 0.35f)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = "TJ CHATT",
                subtitle = "$activeDisplayName • $activeHandle",
                showLogo = true,
                section = TjUniverseSection.HOME,
                actions = {
                    OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                    Surface(
                        onClick = onOpenFriends,
                        shape = RoundedCornerShape(50),
                        color = AquaMintDeep,
                        border = BorderStroke(1.dp, TjGold.copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("home_friends_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Group,
                                contentDescription = strings.headerFriends,
                                tint = Color.White,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(
                                text = strings.headerFriends,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    TjGlassIconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        if (unreadNotificationsCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = SunsetCoralDeep, contentColor = Color.White) {
                                        Text("${unreadNotificationsCount.coerceAtMost(99)}")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = strings.headerNotifications,
                                    tint = SunsetCoralDeep
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = strings.headerNotifications,
                                tint = SunsetCoralDeep
                            )
                        }
                    }
                    TjGlassIconButton(
                        onClick = { showHomeMenu = true },
                        modifier = Modifier.testTag("home_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = strings.menuDesc,
                            tint = PearlLavenderDeep
                        )
                    }
                }
            )

            // Refresh indicator asal load se bandha hai: jab tak
            // posts/videos Loading hain ghumta rahe (zyada se zyada
            // 15 second), jhooti 600ms wali bandish nahi.
            LaunchedEffect(isRefreshing) {
                if (isRefreshing) {
                    delay(15_000L)
                    isRefreshing = false
                }
            }
            LaunchedEffect(isRefreshing, postsState, videosState) {
                if (isRefreshing &&
                    postsState !is UiState.Loading &&
                    videosState !is UiState.Loading
                ) {
                    delay(400L)
                    isRefreshing = false
                }
            }
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    onRefreshFeed()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                LazyColumn(
                    state = feedListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 68.dp)
                ) {
                    // NAYA STRUCTURE Batch 1: hero panel sab se upar —
                    // profile pehchan + 4 quick tiles (LIVE/Reels/Story/
                    // TJ AI), phir stories section, phir composer, phir
                    // feed section. Pehle seedha stories strip tha.
                    item(key = "home_hero_panel") {
                        TjGlassPanel(
                            accent = AquaMintDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = TjPremiumTokens.SpaceMd,
                                    vertical = TjPremiumTokens.SpaceSm
                                )
                                .testTag("home_hero_panel")
                        ) {
                            Column(
                                modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onOpenProfile() }
                                            .testTag("home_hero_avatar")
                                    ) {
                                        UserAvatar(
                                            displayName = activeDisplayName,
                                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                                            size = TjPremiumTokens.AvatarMd,
                                            isOnline = true
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeDisplayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeHandle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (activeLiveStreams.isNotEmpty()) {
                                        TjStatePill(
                                            text = "${strings.liveNow} ${activeLiveStreams.size}",
                                            accent = LiveCrimson
                                        )
                                    } else {
                                        TjStatePill(
                                            text = strings.onlineNow,
                                            accent = AquaMintDeep
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    TjQuickActionTile(
                                        icon = Icons.Filled.Sensors,
                                        label = strings.goLive,
                                        accent = LiveCrimson,
                                        onClick = onGoLive,
                                        modifier = Modifier.weight(1f),
                                        testTag = "home_quick_go_live"
                                    )
                                    TjQuickActionTile(
                                        icon = Icons.Filled.SmartDisplay,
                                        label = strings.openReels,
                                        accent = PearlLavenderDeep,
                                        onClick = onOpenReels,
                                        modifier = Modifier.weight(1f),
                                        testTag = "home_quick_reels"
                                    )
                                    TjQuickActionTile(
                                        icon = Icons.Filled.Add,
                                        label = strings.createStoryLabel,
                                        accent = SunsetCoralDeep,
                                        onClick = {
                                            onResetStoryUploadState()
                                            showCreateStoryDialog = true
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "home_quick_story"
                                    )
                                    TjQuickActionTile(
                                        icon = Icons.Filled.AutoAwesome,
                                        label = strings.tabAi,
                                        accent = RoseDeep,
                                        onClick = onOpenAi,
                                        modifier = Modifier.weight(1f),
                                        testTag = "home_quick_ai"
                                    )
                                }
                            }
                        }
                    }

                    // Stories section (header + strip ek section mein)
                    item(key = "home_stories_section") {
                        Column {
                            TjSectionHeader(
                                title = strings.stories,
                                accent = AquaMintDeep,
                                count = (visibleStoriesState as? UiState.Success)?.data?.size,
                                actionLabel = strings.createStoryLabel,
                                onAction = {
                                    onResetStoryUploadState()
                                    showCreateStoryDialog = true
                                }
                            )
                        StoriesStrip(
                            myProfile = myProfile,
                            profileById = profileById,
                            storiesState = visibleStoriesState,
                            activeLiveStreams = activeLiveStreams,
                            onWatchLive = onWatchLive,
                            onAddStoryClick = {
                                onResetStoryUploadState()
                                showCreateStoryDialog = true
                            },
                            onStoryClick = { story ->
                                activeStory = story
                                onMarkStoryViewed(story.id)
                            },
                            onLoadMoreStories = onLoadMoreStories
                        )
                        }
                    }

                    // Composer section header + card
                    item {
                        // NAYA composer structure: upar avatar + mind pill,
                        // neeche divider ke baad 3 labelled action buttons
                        // (Post / Photo / Video) — pehle ek hi row thi.
                        TjGlassPanel(
                            accent = AquaMintDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                                .testTag("quick_create_post_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(
                                        displayName = activeDisplayName,
                                        avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                        avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                                        size = TjPremiumTokens.AvatarMd,
                                        isOnline = true,
                                        modifier = Modifier.clickable { onOpenProfile() }
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Surface(
                                        onClick = { showCreatePostDialog = true },
                                        shape = RoundedCornerShape(50),
                                        color = PearlLavenderSoft.copy(alpha = 0.85f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = strings.whatsOnYourMind,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(
                                                horizontal = TjPremiumTokens.ScreenPadding,
                                                vertical = TjPremiumTokens.SpaceSm
                                            )
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    TjQuickActionTile(
                                        icon = Icons.Filled.DynamicFeed,
                                        label = strings.createPostLabel,
                                        accent = AquaMintDeep,
                                        onClick = { showCreatePostDialog = true },
                                        modifier = Modifier.weight(1f),
                                        testTag = "quick_create_post_button"
                                    )
                                    TjQuickActionTile(
                                        icon = Icons.Filled.Image,
                                        label = strings.addPhotoPostDesc,
                                        accent = PearlLavenderDeep,
                                        onClick = { showCreatePostDialog = true },
                                        modifier = Modifier.weight(1f),
                                        testTag = "quick_add_photo_button"
                                    )
                                    TjQuickActionTile(
                                        icon = Icons.Filled.Videocam,
                                        label = strings.uploadVideoLabel,
                                        accent = SunsetCoralDeep,
                                        onClick = {
                                            onResetVideoUploadState()
                                            showUploadVideoDialog = true
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "quick_upload_video_button"
                                    )
                                }
                            }
                        }
                    }

                    // Feed section header (nayi tartib ka chautha hissa)
                    item(key = "home_feed_section") {
                        TjSectionHeader(
                            title = strings.tabFeed,
                            accent = RoseDeep,
                            count = mergedFeed.size,
                            actionLabel = strings.openReels,
                            onAction = onOpenReels
                        )
                    }

                    val feedLoading = postsState is UiState.Loading && videosState is UiState.Loading
                    val feedError = (postsState as? UiState.Error)?.message
                        ?: (videosState as? UiState.Error)?.message
                    if (feedLoading && mergedFeed.isEmpty()) {
                        item { ShimmerFeedSkeletonList(itemCount = 3) }
                    } else if (mergedFeed.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.DynamicFeed,
                                title = if (feedError != null) strings.feedLoadError else strings.noPostsYet,
                                description = feedError ?: strings.firstShareHint,
                                actionLabel = if (feedError != null) strings.retry else strings.createPostLabel,
                                onAction = { if (feedError != null) onRetryFeed() else showCreatePostDialog = true }
                            )
                        }
                    } else {
                        itemsIndexed(
                            mergedFeed,
                            key = { _, entry ->
                                when (entry) {
                                    is Post -> "post_${entry.id.ifBlank { "p" }}"
                                    is VideoPost -> "video_${entry.id.ifBlank { "v" }}"
                                    else -> "entry"
                                }
                            }
                        ) { _, entry ->
                            when (entry) {
                                is Post -> {
                                    val liveHostStream = activeLiveByHost[entry.authorId]
                                    PostCard(
                                        post = entry,
                                        isLiked = entry.id in likedPostIds,
                                        currentReaction = likedPostIds[entry.id],
                                        isOwnPost = entry.authorId == currentUserId,
                                        authorProfile = profileById[entry.authorId],
                                        isSaved = entry.id in savedPostIds,
                                        onSaveClick = onToggleSavePost?.let { toggle -> { toggle(entry.id) } },
                                        isAuthorLive = liveHostStream != null,
                                        onLiveBadgeClick = liveHostStream?.let { live -> { onWatchLive(live.id) } },
                                        onReact = { target -> onToggleLike(entry, likedPostIds[entry.id], target) },
                                        onCommentClick = { activeCommentsPost = entry; onOpenComments(entry) },
                                        onShareClick = { shareTargetPost = entry },
                                        onChangePrivacy = onChangePrivacy,
                                        onDeleteClick = { onDeletePost(entry.id) },
                                        onAuthorClick = { onAuthorClick(entry.authorId) },
                                        onPhotoClick = { bmp, canDownload -> fullScreenPhoto = Triple(bmp, entry.authorName, canDownload) },
                                        onBlockAuthorClick = if (entry.authorId != currentUserId) {
                                            { onBlockUser(entry.authorId) }
                                        } else null
                                    )
                                }
                                is VideoPost -> VideoFeedCard(
                                    video = entry,
                                    isLiked = entry.id in likedVideoIds,
                                    currentReaction = likedVideoIds[entry.id],
                                    isOwnVideo = entry.authorId == currentUserId,
                                    isActivePlayer = activeInlineVideoId == entry.id && fullScreenVideo == null,
                                    authorProfile = profileById[entry.authorId],
                                    onPlayInline = { activeInlineVideoId = entry.id },
                                    onOpenFullScreen = { activeInlineVideoId = null; fullScreenVideo = entry },
                                    onReact = { target -> onToggleVideoLike(entry, likedVideoIds[entry.id], target) },
                                    onCommentClick = { activeCommentsVideo = entry; onOpenVideoComments(entry) },
                                    onShareClick = { shareTargetVideo = entry },
                                    onChangePrivacy = onChangePrivacy,
                                    onDeleteClick = {
                                        if (activeInlineVideoId == entry.id) activeInlineVideoId = null
                                        onDeleteVideo(entry)
                                    },
                                    onAuthorClick = { onAuthorClick(entry.authorId) },
                                    onBlockAuthorClick = if (entry.authorId != currentUserId) {
                                        { onBlockUser(entry.authorId) }
                                    } else null,
                                    isFavourite = "video:${entry.id}" in savedPostIds,
                                    onFavouriteClick = onToggleSavePost?.let { toggle -> { toggle("video:${entry.id}") } }
                                )
                            }
                        }
                        item {
                            com.torjanan.tjchatt.ui.components.PaginationFooter(
                                isLoadingMore = postsLoadingMore || videosLoadingMore,
                                loadMoreFailed = postsLoadMoreFailed || videosLoadMoreFailed,
                                onRetryLoadMore = { onRetryLoadMorePosts(); onRetryLoadMoreVideos() }
                            )
                        }
                    }
                }
            }
        }

        // No floating + here: it sat on top of posts. Create lives in
        // the bottom dock centre button and the composer card.
    }


    if (showHomeMenu) {
        ModalBottomSheet(
            onDismissRequest = { showHomeMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                    .testTag("home_menu_sheet")
            ) {
                // Profile sab se upar
                Surface(
                    onClick = { showHomeMenu = false; onOpenProfile() },
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    color = AquaMintSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_menu_profile")
                ) {
                    Row(
                        modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            displayName = activeDisplayName,
                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                            size = TjPremiumTokens.AvatarMd
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeDisplayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(activeHandle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(strings.tabProfile, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AquaMintDeep, maxLines = 1)
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = AquaMintDeep)
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                HomeMenuRow(Icons.Filled.Group, strings.headerFriends, SunsetCoralDeep, "home_menu_friends") { showHomeMenu = false; onOpenFriends() }
                HomeMenuRow(Icons.Filled.Forum, strings.tabChats, PearlLavenderDeep, "home_menu_chats") { showHomeMenu = false; onOpenChats() }
                HomeMenuRow(Icons.Filled.Call, strings.tabCalls, RoyalSapphireDeep, "home_menu_calls") { showHomeMenu = false; onOpenCalls() }
                HomeMenuRow(
                    Icons.Filled.Notifications,
                    if (unreadNotificationsCount > 0) "${strings.headerNotifications} (${unreadNotificationsCount.coerceAtMost(99)})" else strings.headerNotifications,
                    SunsetCoralDeep,
                    "home_menu_notifications"
                ) { showHomeMenu = false; onOpenNotifications() }
                HomeMenuRow(Icons.Filled.Search, strings.headerSearch, AquaMintDeep, "home_menu_search") { showHomeMenu = false; onOpenSearch() }
                HomeMenuRow(Icons.Filled.People, strings.tabExplore, SunsetCoralDeep, "home_menu_citizens") { showHomeMenu = false; onOpenExplore() }
                HomeMenuRow(Icons.Filled.SmartDisplay, strings.openReels, TjGold, "home_menu_reels") { showHomeMenu = false; onOpenReels() }
                HomeMenuRow(Icons.Filled.GraphicEq, strings.tabAi, PearlLavenderDeep, "home_menu_ai") { showHomeMenu = false; onOpenAi() }
                HomeMenuRow(Icons.Filled.Settings, strings.headerSettings, MaterialTheme.colorScheme.onSurfaceVariant, "home_menu_settings") { showHomeMenu = false; onOpenSettings() }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
            }
        }
    }

    if (showCreatePostDialog) {
        CreatePostDialog(
            defaultVisibility = ContentVisibility.normalize(myProfile?.visibility),
            onDismiss = { showCreatePostDialog = false },
            onPublish = { text, uri, hd, photoUrl, visibility, allowShare ->
                onCreatePost(text, uri, hd, photoUrl, visibility, allowShare)
                showCreatePostDialog = false
            }
        )
    }

    if (showUploadVideoDialog) {
        UploadVideoDialog(
            uploadState = videoUploadState,
            onDismiss = { showUploadVideoDialog = false },
            onCancelUpload = onCancelVideoUpload,
            onResetUploadState = onResetVideoUploadState,
            defaultVisibility = ContentVisibility.normalize(myProfile?.visibility),
            onUpload = { videoUri, caption, description, customThumbUri, cachedMeta, hd, visibility, allowShare ->
                onUploadVideo(videoUri, caption, description, customThumbUri, cachedMeta, hd, visibility, allowShare)
            }
        )
    }

    if (showCreateStoryDialog) {
        CreateStoryDialog(
            defaultVisibility = ContentVisibility.normalize(myProfile?.visibility),
            uploadState = storyUploadState,
            onDismiss = {
                onResetStoryUploadState()
                showCreateStoryDialog = false
            },
            onCancelUpload = onCancelStoryUpload,
            onResetUploadState = onResetStoryUploadState,
            onPublishTextOrPhoto = { caption, bgHex, uri, hd, photoUrl, visibility, allowShare ->
                onCreateStory(caption, bgHex, uri, hd, photoUrl, visibility, allowShare)
                showCreateStoryDialog = false
            },
            onPublishVideo = { videoUri, caption, bgHex, cachedMeta, hd, visibility, allowShare ->
                onCreateVideoStory(videoUri, caption, bgHex, cachedMeta, hd, visibility, allowShare)
            }
        )
    }

    activeStory?.let { story ->
        StoryViewerDialog(
            story = story,
            isOwner = story.authorId == currentUserId,
            onAuthorClick = onAuthorClick,
            onDelete = {
                onDeleteStory(story)
                activeStory = null
            },
            onChangePrivacy = onChangePrivacy,
            onDismiss = { activeStory = null }
        )
    }

    activeCommentsPost?.let { post ->
        PostCommentsBottomSheet(
            post = post,
            currentUserId = currentUserId,
            commentsState = commentsState,
            profileById = profileById,
            onDismiss = {
                activeCommentsPost = null
                onCloseComments()
            },
            onAddComment = { text, onResult -> onAddComment(post, text, onResult) },
            onDeleteComment = { commentId -> onDeletePostComment(post, commentId) },
            onAuthorClick = onAuthorClick,
            onLoadMoreComments = onLoadMoreComments
        )
    }

    // External share counts only when an app is actually chosen in
    // the system chooser; cancelling counts nothing.
    var pendingExternalSharePost by remember { mutableStateOf<Post?>(null) }
    val launchPostShareChooser = com.torjanan.tjchatt.ui.components
        .rememberExternalShareChooser {
            pendingExternalSharePost?.let { onShareExternal(it) }
            pendingExternalSharePost = null
        }
    var pendingExternalShareVideo by remember { mutableStateOf<VideoPost?>(null) }
    val launchVideoShareChooser = com.torjanan.tjchatt.ui.components
        .rememberExternalShareChooser {
            pendingExternalShareVideo?.let { onShareVideoExternal(it) }
            pendingExternalShareVideo = null
        }

    shareTargetPost?.let { post ->
        SharePostDialog(
            post = post,
            currentUserId = currentUserId,
            conversations = conversations,
            profiles = profiles,
            onDismiss = { shareTargetPost = null },
            onShareToChat = { conv -> onShareToChat(post, conv) },
            onExternalShareDone = { pendingExternalSharePost = post },
            launchExternalShare = launchPostShareChooser
        )
    }

    activeCommentsVideo?.let { video ->
        val latestVideo = (videosState as? UiState.Success)?.data?.firstOrNull { it.id == video.id } ?: video
        VideoCommentsBottomSheet(
            video = latestVideo,
            currentUserId = currentUserId,
            commentsState = videoCommentsState,
            profileById = profileById,
            onDismiss = {
                activeCommentsVideo = null
                onCloseVideoComments()
            },
            onAddComment = { text, onResult -> onAddVideoComment(latestVideo, text, onResult) },
            onDeleteComment = { commentId -> onDeleteVideoComment(latestVideo, commentId) },
            onAuthorClick = onAuthorClick,
            onLoadMoreComments = onLoadMoreVideoComments
        )
    }

    shareTargetVideo?.let { video ->
        ShareVideoDialog(
            video = video,
            currentUserId = currentUserId,
            conversations = conversations,
            profiles = profiles,
            onDismiss = { shareTargetVideo = null },
            onShareToChat = { conv -> onShareVideoToChat(video, conv) },
            onExternalShareDone = { pendingExternalShareVideo = video },
            launchExternalShare = launchVideoShareChooser
        )
    }

    fullScreenVideo?.let { video ->
        val latestVideo = (videosState as? UiState.Success)?.data?.firstOrNull { it.id == video.id } ?: video
        FullScreenVideoPlayerDialog(
            video = latestVideo,
            authorProfile = profileById[latestVideo.authorId],
            isLiked = latestVideo.id in likedVideoIds,
            isOwnVideo = latestVideo.authorId == currentUserId,
            currentReaction = likedVideoIds[latestVideo.id],
            onDismiss = { fullScreenVideo = null },
            onReact = { target -> onToggleVideoLike(latestVideo, likedVideoIds[latestVideo.id], target) },
            onCommentClick = {
                activeCommentsVideo = latestVideo
                onOpenVideoComments(latestVideo)
            },
            onShareClick = { shareTargetVideo = latestVideo },
            onAuthorClick = { onAuthorClick(latestVideo.authorId) }
        )
    }

    fullScreenPhoto?.let { (bmp, owner, canDownload) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = strings.photoBy.format(owner),
            canDownload = canDownload,
            onDismiss = { fullScreenPhoto = null }
        )
    }
}


@Composable
private fun HomeMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.36f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(TjPremiumTokens.IconMd))
            }
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = tint)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsBottomSheet(
    post: Post,
    commentsState: UiState<List<PostComment>>,
    profileById: Map<String, PublicProfile>,
    onDismiss: () -> Unit,
    onAddComment: (String, (Boolean) -> Unit) -> Unit,
    onAuthorClick: (String) -> Unit,
    onLoadMoreComments: () -> Unit = {},
    currentUserId: String = "",
    onDeleteComment: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var commentText by rememberSaveable { mutableStateOf("") }
    var isSendingComment by remember { mutableStateOf(false) }
    var deleteCandidateCommentId by remember { mutableStateOf<String?>(null) }
    val commentsListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearTopEffect(commentsListState) {
        onLoadMoreComments()
    }
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    // Scroll to bottom on open / new comment only — not when older
    // comments prepend via pagination.
    LaunchedEffect(comments.lastOrNull()?.id) {
        if (comments.isNotEmpty()) commentsListState.animateScrollToItem(comments.lastIndex)
    }
    // Full-height sheet + imePadding: input sits directly above the keyboard
    // and the list shrinks instead of hiding underneath it.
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
            TjSapphireSheetTop(title = strings.commentsOnPost.format(post.authorName))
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
                                text = strings.noCommentsYet,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = commentsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                            ) {
                                itemsIndexed(list, key = { _, cmt -> "${cmt.id.ifBlank { "cmt" }}" }) { _, cmt ->
                                    val cmtAuthor = profileById[cmt.authorId]
                                    // Only avatar / name open the profile;
                                    // tapping the comment text does nothing.
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = TjPremiumTokens.SpaceSm),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        TjThreadRail()
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onAuthorClick(cmt.authorId) }
                                                .testTag("post_comment_avatar")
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
                                                    modifier = Modifier
                                                        .clickable { onAuthorClick(cmt.authorId) }
                                                        .testTag("post_comment_author_name")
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
                                                    parentType = "post",
                                                    parentId = post.id,
                                                    reportedUserId = cmt.authorId,
                                                    label = cmt.authorName
                                                )
                                            )
                                        }
                                        if ((cmt.authorId == currentUserId || post.authorId == currentUserId) && cmt.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { deleteCandidateCommentId = cmt.id },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("delete_post_comment_${cmt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = strings.deleteMyCommentDesc,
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
                        .testTag("comment_input")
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
                                        post.authorId,
                                        PushNotifyClient.EVENT_COMMENT,
                                        textToSend
                                    )
                                    if (commentText.trim() == textToSend) commentText = ""
                                }
                                // Failure: text stays in the box to retry.
                            }
                        }
                    },
                    enabled = commentText.isNotBlank() && !isSendingComment,
                    modifier = Modifier.testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.sendCommentDesc,
                        tint = RoyalSapphireDeep
                    )
                }
            }
        }
    }

    deleteCandidateCommentId?.let { commentId ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Report),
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
private fun StoriesStrip(
    myProfile: PublicProfile?,
    profileById: Map<String, PublicProfile>,
    storiesState: UiState<List<Story>>,
    activeLiveStreams: List<LiveStream> = emptyList(),
    onWatchLive: (String) -> Unit = {},
    onAddStoryClick: () -> Unit,
    onStoryClick: (Story) -> Unit,
    onLoadMoreStories: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val storyRingBrush = remember {
        Brush.linearGradient(listOf(AquaMint, TjGold, AquaMintDeep)) // Story 3: aqua bubble ring
    }
    val liveRingBrush = remember {
        Brush.linearGradient(listOf(LiveCrimson, LiveRose, YellowHeartGold))
    }
    val storiesListState = rememberLazyListState()
    // Older (still unexpired) stories page in near the end of the strip.
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(storiesListState) {
        onLoadMoreStories()
    }
    LazyRow(
        state = storiesListState,
        contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .tjStoryTrayBubble()
                    .clickable { onAddStoryClick() }
                    .padding(vertical = TjPremiumTokens.SpaceXs)
                    .testTag("add_story_button")
            ) {
                Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                CircleShape
                            )
                            .padding(TjPremiumTokens.SpaceXs)
                    ) {
                        UserAvatar(
                            displayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User",
                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                            size = TjPremiumTokens.AvatarLg
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(TjPremiumTokens.IconLg)
                            .clip(CircleShape)
                            .background(AquaMintDeep)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addStory,
                            tint = Color.White,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = strings.addStory,
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(activeLiveStreams, key = { _, stream -> "live_story_${stream.id.ifBlank { "l" }}" }) { _, stream ->
            val hostProfile = profileById[stream.hostId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .tjStoryTrayBubble()
                    .clickable { onWatchLive(stream.id) }
                    .padding(vertical = TjPremiumTokens.SpaceXs)
                    .testTag("story_live_${stream.hostId}")
            ) {
                Box(
                    modifier = Modifier.size(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .border(2.5.dp, liveRingBrush, CircleShape)
                            .padding(3.5.dp)
                    ) {
                        UserAvatar(
                            displayName = hostProfile?.displayName ?: stream.hostName,
                            avatarUrl = hostProfile?.avatarUrl?.ifBlank { stream.hostAvatarUrl } ?: stream.hostAvatarUrl,
                            avatarBase64 = hostProfile?.avatarBase64.orEmpty(),
                            size = TjPremiumTokens.AvatarLg
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LiveCrimson,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = TjPremiumTokens.TypeBadge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = stream.hostName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = LiveCrimson,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(stories, key = { _, story -> "${story.id.ifBlank { "story" }}" }) { _, story ->
            val author = profileById[story.authorId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .tjStoryTrayBubble()
                    .clickable { onStoryClick(story) }
                    .padding(vertical = TjPremiumTokens.SpaceXs)
            ) {
                Box(
                    modifier = Modifier.size(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .border(2.5.dp, storyRingBrush, CircleShape)
                            .padding(3.5.dp)
                    ) {
                        UserAvatar(
                            displayName = author?.displayName ?: story.authorName,
                            avatarUrl = author?.avatarUrl?.ifBlank { story.authorAvatarUrl } ?: story.authorAvatarUrl,
                            avatarBase64 = author?.avatarBase64.orEmpty(),
                            size = TjPremiumTokens.AvatarLg
                        )
                    }
                    if (story.videoUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(TjPremiumTokens.IconMd)
                                .clip(CircleShape)
                                .background(RoyalSapphireDeep)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = strings.videoStoryDesc,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = story.authorName.substringBefore(" "),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

package com.torjanan.tjchatt.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.core.graphics.toColorInt
import coil.compose.AsyncImage
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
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
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.PrivacyChoiceSection
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.FriendsIndigo
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.SunsetOrangeOnLight
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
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
    val scope = rememberCoroutineScope()
    // Default tab is Discover (public): stories and posts of everyone are
    // visible first; My Feed (friends-only) is one tap away, not the gate.
    var selectedFeedTab by remember { mutableIntStateOf(1) }
    val feedListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(feedListState) {
        when (selectedFeedTab) {
            0, 1 -> onLoadMorePosts()
            2 -> onLoadMoreVideos()
        }
    }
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
    var fullScreenPhoto by remember { mutableStateOf<Pair<ImageBitmap, String>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val activeLiveByHost = remember(activeLiveStreams) { activeLiveStreams.associateBy { it.hostId } }
    val activeDisplayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User"
    val activeHandle = myProfile?.handle?.takeIf { it.isNotBlank() } ?: "@tj_${currentUserId.take(4)}"
    val followingSet = remember(currentUserId, acceptedFriendIds) { acceptedFriendIds + currentUserId }

    LaunchedEffect(requestedFeedTab) {
        if (requestedFeedTab != null) {
            selectedFeedTab = requestedFeedTab.coerceIn(0, 3)
            onFeedTabRequestConsumed()
        }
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

    // Scroll to the requested post (4 header items sit above posts).
    LaunchedEffect(requestedPostId, feedPosts) {
        val targetId = requestedPostId ?: return@LaunchedEffect
        selectedFeedTab = 1
        val index = feedPosts.indexOfFirst { it.id == targetId }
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
    // Scroll to the requested video (4 headers + upload card above).
    LaunchedEffect(requestedVideoId, feedVideos) {
        val targetId = requestedVideoId ?: return@LaunchedEffect
        selectedFeedTab = 2
        val index = feedVideos.indexOfFirst { it.id == targetId }
        if (index >= 0) {
            delay(120L)
            feedListState.animateScrollToItem(index + 5)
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

    LaunchedEffect(selectedFeedTab) {
        if (selectedFeedTab != 2) {
            activeInlineVideoId = null
        }
    }

    val visibleStoriesState = remember(storiesState, selectedFeedTab, followingSet) {
        when (storiesState) {
            is UiState.Success -> {
                val dayAgoMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
                val fresh = storiesState.data.filter { story ->
                    val createdMs = story.createdAt?.toDate()?.time
                    createdMs == null || createdMs >= dayAgoMs
                }
                val filtered = if (selectedFeedTab == 0) {
                    fresh.filter { it.authorId in followingSet }
                } else {
                    fresh
                }
                UiState.Success(filtered)
            }
            else -> storiesState
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = "TJ CHATT",
                subtitle = "$activeDisplayName • $activeHandle",
                showLogo = true,
                section = TjUniverseSection.HOME,
                actions = {
                    OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        onClick = onOpenAi,
                        shape = RoundedCornerShape(50),
                        color = RoseDeep.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, RoseSoft.copy(alpha = 0.75f)),
                        modifier = Modifier.testTag("home_ai_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = strings.tabAi,
                                tint = RoseSoft,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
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
                                    Badge(containerColor = SunsetOrangeOnLight, contentColor = Color.White) {
                                        Text("${unreadNotificationsCount.coerceAtMost(99)}")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = strings.headerNotifications,
                                    tint = LocalContentColor.current
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = strings.headerNotifications,
                                tint = LocalContentColor.current
                            )
                        }
                    }
                    TjGlassIconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = LocalContentColor.current
                        )
                    }
                }
            )

            TjSegmentedTabs(
                tabs = listOf(strings.myFeed, strings.discoverFeed, strings.tabVideos, strings.savedPosts),
                selectedIndex = selectedFeedTab,
                onSelectTab = { selectedFeedTab = it },
                activeColor = EmeraldPrimary,
                testTags = listOf("feed_tab_my_feed", "feed_tab_discover", "feed_tab_videos", "feed_tab_saved")
            )

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        onRefreshFeed()
                        delay(600L)
                        isRefreshing = false
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                LazyColumn(
                    state = feedListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    // Stories Strip
                    item {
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

                    // Quick Post Composer Card
                    item {
                        val isDark = MaterialTheme.colorScheme.isDark
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clickable { showCreatePostDialog = true }
                                .testTag("quick_create_post_card"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                0.9.dp,
                                Brush.verticalGradient(
                                    if (isDark) listOf(SpecularWhiteHigh, SkyCyan.copy(alpha = 0.25f), SpecularWhiteLow)
                                    else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                )
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = activeDisplayName,
                                    avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                    avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                                    size = 42.dp,
                                    isOnline = true,
                                    modifier = Modifier.clickable { onOpenProfile() }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = strings.whatsOnYourMind,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    IconButton(
                                        onClick = { showCreatePostDialog = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(42.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Image,
                                            contentDescription = "Add photo post",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    IconButton(
                                        onClick = {
                                            onResetVideoUploadState()
                                            showUploadVideoDialog = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(42.dp)
                                            .testTag("quick_upload_video_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = "Upload video",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick Universe Hub Strip (Go LIVE, Explore, TJ AI, Friends, Calls, Profile)
                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Surface(
                                    onClick = onGoLive,
                                    shape = RoundedCornerShape(14.dp),
                                    color = LiveCrimson.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.65f)),
                                    modifier = Modifier.testTag("home_quick_go_live")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Sensors,
                                            contentDescription = "Go LIVE",
                                            tint = LiveCrimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (activeLiveStreams.isNotEmpty()) {
                                                "${strings.goLive} (${activeLiveStreams.size})"
                                            } else {
                                                strings.goLive
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = LiveCrimson,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenExplore,
                                    shape = RoundedCornerShape(14.dp),
                                    color = SkyCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("home_quick_explore")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Explore,
                                            contentDescription = strings.tabExplore,
                                            tint = SkyCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.tabExplore,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenAi,
                                    shape = RoundedCornerShape(14.dp),
                                    color = EmeraldPrimary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.55f)),
                                    modifier = Modifier.testTag("home_quick_ai")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = "TJ AI",
                                            tint = EmeraldNeon,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "TJ AI",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldNeon,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenFriends,
                                    shape = RoundedCornerShape(14.dp),
                                    color = FriendsIndigo.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, FriendsIndigo.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_quick_friends")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Group,
                                            contentDescription = strings.tabFriends,
                                            tint = FriendsIndigo,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.tabFriends,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenCalls,
                                    shape = RoundedCornerShape(14.dp),
                                    color = AquaTeal.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AquaTeal.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_quick_calls")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = strings.tabCalls,
                                            tint = AquaTeal,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.tabCalls,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenAi,
                                    shape = RoundedCornerShape(14.dp),
                                    color = RoyalPurple.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_quick_ai")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = strings.tabAi,
                                            tint = VioletNeon,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "AI Studio",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = onOpenProfile,
                                    shape = RoundedCornerShape(14.dp),
                                    color = GoldenAmber.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("home_quick_profile")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            displayName = activeDisplayName,
                                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                                            size = 16.dp
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.tabProfile,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick TJ CHATT Reels Launcher Strip (Purple, Pink & Gold Reels Identity)
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { onOpenReels() }
                                .testTag("home_reels_banner"),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, CosmicPink.copy(alpha = 0.40f)),
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(RoyalPurple, CosmicPink, GoldenAmber)
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .border(1.5.dp, YellowHeartGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircleFilled,
                                            contentDescription = strings.openReels,
                                            tint = YellowHeartGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "TJ CHATT ${strings.openReels}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Full-screen vertical reels, music & 🌸 flower likes",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    color = YellowHeartGold,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Watch",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B1200),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (selectedFeedTab == 2) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Share a Video",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Upload from gallery with captions & custom thumbnails",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                                        onClick = {
                                            onResetVideoUploadState()
                                            showUploadVideoDialog = true
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("upload_video_cta_button")
                                    ) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Upload")
                                    }
                                }
                            }
                        }

                        when (videosState) {
                            is UiState.Loading -> {
                                item {
                                    ShimmerFeedSkeletonList(itemCount = 2)
                                }
                            }

                            is UiState.Error -> {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Videocam,
                                        title = "Unable to load videos",
                                        description = videosState.message,
                                        actionLabel = "Retry",
                                        onAction = onRetryFeed
                                    )
                                }
                            }

                            is UiState.Success -> {
                                val videos = feedVideos
                                if (videos.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.Videocam,
                                            title = "No videos yet",
                                            description = "Upload the first video from your gallery to kick off the TJ CHATT Video Feed!"
                                        )
                                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                                            onClick = {
                                                onResetVideoUploadState()
                                                showUploadVideoDialog = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Icon(Icons.Filled.Videocam, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Upload First Video")
                                        }
                                    }
                                } else {
                                    itemsIndexed(
                                        videos,
                                        key = { _, video -> "${video.id.ifBlank { "vid" }}" }
                                    ) { _, video ->
                                        VideoFeedCard(
                                            video = video,
                                            isLiked = video.id in likedVideoIds,
                                            currentReaction = likedVideoIds[video.id],
                                            isOwnVideo = video.authorId == currentUserId,
                                            isActivePlayer = activeInlineVideoId == video.id && fullScreenVideo == null,
                                            authorProfile = profileById[video.authorId],
                                            onPlayInline = { activeInlineVideoId = video.id },
                                            onOpenFullScreen = {
                                                activeInlineVideoId = null
                                                fullScreenVideo = video
                                            },
                                            onReact = { target -> onToggleVideoLike(video, likedVideoIds[video.id], target) },
                                            onCommentClick = {
                                                activeCommentsVideo = video
                                                onOpenVideoComments(video)
                                            },
                                            onShareClick = { shareTargetVideo = video },
                                            onChangePrivacy = onChangePrivacy,
                                            onDeleteClick = {
                                                if (activeInlineVideoId == video.id) {
                                                    activeInlineVideoId = null
                                                }
                                                onDeleteVideo(video)
                                            },
                                            onAuthorClick = { onAuthorClick(video.authorId) },
                                            onBlockAuthorClick = if (video.authorId != currentUserId) {
                                                { onBlockUser(video.authorId) }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        when (postsState) {
                            is UiState.Loading -> {
                                item {
                                    ShimmerFeedSkeletonList(itemCount = 3)
                                }
                            }

                            is UiState.Error -> {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.DynamicFeed,
                                        title = "Unable to load feed",
                                        description = postsState.message,
                                        actionLabel = "Retry",
                                        onAction = onRetryFeed
                                    )
                                }
                            }

                            is UiState.Success -> {
                                val allPosts = feedPosts
                                val posts = when (selectedFeedTab) {
                                    0 -> {
                                        // Friends/own posts first, then newest public
                                        // posts fill in so My Feed never looks frozen
                                        // on an old post when few friends post.
                                        val friendsPosts = allPosts.filter { it.authorId in followingSet }
                                        val suggested = allPosts.filter { it.authorId !in followingSet }
                                        friendsPosts + suggested
                                    }
                                    // Saved: by-id fetched copies first
                                    // (older saved posts included), then
                                    // any loaded-page copies not fetched.
                                    3 -> (savedPostsFetched +
                                        allPosts.filter { it.id in savedPostIds })
                                        .distinctBy { it.id }
                                    else -> allPosts
                                }
                                if (posts.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = if (selectedFeedTab == 3) Icons.Filled.Bookmark else Icons.Filled.DynamicFeed,
                                            title = when (selectedFeedTab) {
                                                0 -> "Your feed is empty"
                                                3 -> "No saved posts yet"
                                                else -> "No posts yet"
                                            },
                                            description = when (selectedFeedTab) {
                                                0 -> "Only your posts and accepted friends' posts appear in ${strings.myFeed}. Share a post, add friends, or browse ${strings.discoverFeed}!"
                                                3 -> "Tap the bookmark icon on any post to keep it in your personal Saved collection."
                                                else -> "Be the first to share a thought or photo with your friends on TJ CHATT!"
                                            },
                                            accentColor = if (selectedFeedTab == 3) GoldenAmber else EmeraldPrimary,
                                            actionLabel = when (selectedFeedTab) {
                                                3 -> "Browse posts"
                                                1 -> "Create post"
                                                else -> null
                                            },
                                            onAction = {
                                                if (selectedFeedTab == 3) {
                                                    selectedFeedTab = 1
                                                } else {
                                                    showCreatePostDialog = true
                                                }
                                            }
                                        )
                                        if (selectedFeedTab == 0) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                    onClick = { selectedFeedTab = 1 },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Explore ${strings.discoverFeed}")
                                                }
                                                TjGlassButton(tone = TjGlassTone.PRIMARY,
                                                    onClick = onOpenFriends,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.tabFriends)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    itemsIndexed(posts, key = { _, post -> "${post.id.ifBlank { "post" }}" }) { _, post ->
                                        val liveHostStream = activeLiveByHost[post.authorId]
                                        PostCard(
                                            post = post,
                                            isLiked = post.id in likedPostIds,
                                            currentReaction = likedPostIds[post.id],
                                            isOwnPost = post.authorId == currentUserId,
                                            authorProfile = profileById[post.authorId],
                                            isSaved = post.id in savedPostIds,
                                            onSaveClick = onToggleSavePost?.let { toggleSave -> { toggleSave(post.id) } },
                                            isAuthorLive = liveHostStream != null,
                                            onLiveBadgeClick = liveHostStream?.let { live -> { onWatchLive(live.id) } },
                                            onReact = { target -> onToggleLike(post, likedPostIds[post.id], target) },
                                            onCommentClick = {
                                                activeCommentsPost = post
                                                onOpenComments(post)
                                            },
                                            onShareClick = { shareTargetPost = post },
                                            onChangePrivacy = onChangePrivacy,
                                            onDeleteClick = { onDeletePost(post.id) },
                                            onAuthorClick = { onAuthorClick(post.authorId) },
                                            onPhotoClick = { bmp -> fullScreenPhoto = bmp to post.authorName },
                                            onBlockAuthorClick = if (post.authorId != currentUserId) {
                                                { onBlockUser(post.authorId) }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedFeedTab != 3) {
                        item {
                            com.torjanan.tjchatt.ui.components.PaginationFooter(
                                isLoadingMore = if (selectedFeedTab == 2) {
                                    videosLoadingMore
                                } else {
                                    postsLoadingMore
                                },
                                loadMoreFailed = if (selectedFeedTab == 2) {
                                    videosLoadMoreFailed
                                } else {
                                    postsLoadMoreFailed
                                },
                                onRetryLoadMore = {
                                    if (selectedFeedTab == 2) {
                                        onRetryLoadMoreVideos()
                                    } else {
                                        onRetryLoadMorePosts()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        TjGlassIconButton(
            icon = if (selectedFeedTab == 2) Icons.Filled.Videocam else Icons.Filled.Add,
            contentDescription = if (selectedFeedTab == 2) "Upload video" else "Create post",
            onClick = {
                if (selectedFeedTab == 2) {
                    onResetVideoUploadState()
                    showUploadVideoDialog = true
                } else {
                    showCreatePostDialog = true
                }
            },
            tone = TjGlassTone.PRIMARY,
            size = 56.dp,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag(if (selectedFeedTab == 2) "upload_video_fab" else "create_post_fab")
        )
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

    fullScreenPhoto?.let { (bmp, owner) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = "Photo by $owner",
            onDismiss = { fullScreenPhoto = null }
        )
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Comments on ${post.authorName}'s post",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = RoyalPurple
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
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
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
                                                size = 32.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    modifier = Modifier
                                                        .clickable { onAuthorClick(cmt.authorId) }
                                                        .testTag("post_comment_author_name")
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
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
                                        if (cmt.authorId == currentUserId && cmt.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { deleteCandidateCommentId = cmt.id },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("delete_post_comment_${cmt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete my comment",
                                                    tint = CallDeclineRed,
                                                    modifier = Modifier.size(17.dp)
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
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Write a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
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
                        contentDescription = "Send comment",
                        tint = EmeraldPrimary
                    )
                }
            }
        }
    }

    deleteCandidateCommentId?.let { commentId ->
        AlertDialog(
            onDismissRequest = { deleteCandidateCommentId = null },
            title = { Text("Delete comment?") },
            text = { Text("Ye comment sab ke liye delete ho jayega.") },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        onDeleteComment(commentId)
                        deleteCandidateCommentId = null
                    }
                ) { Text("Delete", color = CallDeclineRed) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { deleteCandidateCommentId = null }
                ) { Text("Cancel") }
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
        Brush.linearGradient(listOf(EmeraldNeon, EmeraldPrimary, EmeraldTeal))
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onAddStoryClick() }
                    .padding(vertical = 2.dp)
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
                            .padding(3.dp)
                    ) {
                        UserAvatar(
                            displayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User",
                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                            size = 60.dp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(23.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addStory,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = strings.addStory,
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
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onWatchLive(stream.id) }
                    .padding(vertical = 2.dp)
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
                            size = 59.dp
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
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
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
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onStoryClick(story) }
                    .padding(vertical = 2.dp)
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
                            size = 59.dp
                        )
                    }
                    if (story.videoUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video story",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = story.authorName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CreatePostDialog(
    defaultVisibility: String = ContentVisibility.PUBLIC,
    onDismiss: () -> Unit,
    onPublish: (String, Uri?, Boolean, String?, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var content by rememberSaveable { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var sendInHd by remember { mutableStateOf(false) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoUploadError by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text(
                    text = "Create Post",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Share an update with friends...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_post_input")
                )
                selectedUri?.let { uri ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Selected post photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        IconButton(
                            onClick = { selectedUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove photo",
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        testTag = "post_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                photoUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Pick photo")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo")
                    }
                    Row {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(6.dp))
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = {
                                val uri = selectedUri
                                if (uri == null) {
                                    onPublish(content, null, sendInHd, null, visibility, allowShare)
                                    content = ""
                                } else if (!isUploadingPhoto) {
                                    // Cloudinary first; honest error + retry, no base64 fallback.
                                    isUploadingPhoto = true
                                    photoUploadError = null
                                    scope.launch {
                                        tjUploadPhoto(context, uri, hd = sendInHd).fold(
                                            onSuccess = { photoUrl ->
                                                isUploadingPhoto = false
                                                onPublish(content, uri, sendInHd, photoUrl, visibility, allowShare)
                                                content = ""
                                            },
                                            onFailure = { err ->
                                                isUploadingPhoto = false
                                                photoUploadError =
                                                    (err.localizedMessage ?: "Photo upload failed.") +
                                                        " Tap Post to retry."
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = (content.isNotBlank() || selectedUri != null) && !isUploadingPhoto,
                            loading = isUploadingPhoto,
                            modifier = Modifier.testTag("publish_post_button")
                        ) {
                            Text(if (isUploadingPhoto) "Uploading photo..." else "Post")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateStoryDialog(
    defaultVisibility: String = ContentVisibility.PUBLIC,
    uploadState: VideoUploadState,
    onDismiss: () -> Unit,
    onCancelUpload: () -> Unit,
    onResetUploadState: () -> Unit,
    onPublishTextOrPhoto: (String, String, Uri?, Boolean, String?, String, Boolean) -> Unit,
    onPublishVideo: (Uri, String, String, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = listOf("#0E9F4C", "#073A1E", "#1D4ED8", "#9333EA", "#BE123C")
    var caption by rememberSaveable { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(palette.first()) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedVideoMeta by remember { mutableStateOf<VideoMediaMetadata?>(null) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var sendInHd by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoUploadError by remember { mutableStateOf<String?>(null) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }

    val inFlight = uploadState is VideoUploadState.Preparing || uploadState is VideoUploadState.Uploading

    LaunchedEffect(uploadState) {
        if (uploadState is VideoUploadState.Success) {
            onDismiss()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onResetUploadState()
            selectedPhotoUri = uri
            selectedVideoUri = null
            inspectedVideoMeta = null
            inspectError = null
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onResetUploadState()
            selectedPhotoUri = null
            selectedVideoUri = uri
            inspectedVideoMeta = null
            inspectError = null
            isInspecting = true
            scope.launch {
                val res = VideoUtils.inspectStoryVideo(context.applicationContext, uri)
                isInspecting = false
                res.fold(
                    onSuccess = { meta -> inspectedVideoMeta = meta },
                    onFailure = { err ->
                        inspectedVideoMeta = null
                        inspectError = err.message ?: "Unsupported or unreadable Story video."
                    }
                )
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!inFlight) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Add Status Story", style = MaterialTheme.typography.titleLarge)
                    TjGlassIconButton(
                        onClick = onDismiss,
                        enabled = !inFlight
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close story dialog")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 300) caption = it },
                    placeholder = { Text("Good vibes today...") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !inFlight,
                    supportingText = { Text("${caption.trim().length}/300") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_caption_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val color = Color(hex.toColorInt())
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedHex == hex) 3.dp else 1.dp,
                                    color = if (selectedHex == hex) EmeraldNeon else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable(enabled = !inFlight) { selectedHex = hex }
                        )
                    }
                }

                selectedPhotoUri?.let { uri ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Story photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        IconButton(
                            onClick = { selectedPhotoUri = null },
                            enabled = !inFlight,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove photo",
                                tint = Color.White
                            )
                        }
                    }
                }

                if (selectedVideoUri != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val thumbBitmap = remember(inspectedVideoMeta?.thumbnailBytes) {
                                    inspectedVideoMeta?.thumbnailBytes?.let { bytes ->
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    }
                                }
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap,
                                        contentDescription = "Selected Story video preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.VideoLibrary,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                if (isInspecting) {
                                    CircularProgressIndicator(
                                        color = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text("Inspecting video...", style = MaterialTheme.typography.bodySmall)
                                } else if (inspectedVideoMeta != null) {
                                    val meta = inspectedVideoMeta!!
                                    Text(
                                        text = "${meta.displayName} • ${VideoUtils.formatVideoDuration(meta.durationMs)} • ${VideoUtils.formatFileSizeMb(meta.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                            if (!inFlight) {
                                IconButton(
                                    onClick = {
                                        selectedVideoUri = null
                                        inspectedVideoMeta = null
                                        inspectError = null
                                        onResetUploadState()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove video",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                val errorToShow = inspectError ?: (uploadState as? VideoUploadState.Error)?.message
                if (!errorToShow.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorToShow,
                            style = MaterialTheme.typography.bodySmall,
                            color = CallDeclineRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (uploadState is VideoUploadState.Preparing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = EmeraldPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Preparing Story video...", style = MaterialTheme.typography.labelMedium)
                } else if (uploadState is VideoUploadState.Uploading) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { uploadState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uploadState.stageLabel, style = MaterialTheme.typography.labelMedium)
                        Text("${(uploadState.progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_pick_photo_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Pick story photo", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo")
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_pick_video_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = "Pick story video", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Video")
                    }
                }
                Text(
                    text = "Video stories support up to 3 min • 100 MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )

                if (selectedPhotoUri != null || selectedVideoUri != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        enabled = !inFlight,
                        detailText = inspectedVideoMeta?.let {
                            VideoUtils.formatResolution(it.widthPx, it.heightPx).takeIf { r -> r.isNotBlank() }
                        },
                        testTag = "story_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                photoUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (inFlight) {
                        TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                            onClick = onCancelUpload,
                            modifier = Modifier.testTag("story_cancel_upload_button")
                        ) {
                            Text("Cancel Upload", color = CallDeclineRed)
                        }
                    } else {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        val canShare = if (selectedVideoUri != null) {
                            inspectedVideoMeta != null && inspectError == null && !isInspecting
                        } else {
                            caption.trim().isNotEmpty() || selectedPhotoUri != null
                        }
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = {
                                val videoUri = selectedVideoUri
                                val photoUri = selectedPhotoUri
                                when {
                                    videoUri != null -> onPublishVideo(
                                        videoUri, caption.trim(), selectedHex, inspectedVideoMeta, sendInHd,
                                        visibility, allowShare
                                    )
                                    photoUri == null -> onPublishTextOrPhoto(
                                        caption.trim(), selectedHex, null, sendInHd, null,
                                        visibility, allowShare
                                    )
                                    !isUploadingPhoto -> {
                                        // Cloudinary first; honest error + retry, no base64 fallback.
                                        isUploadingPhoto = true
                                        photoUploadError = null
                                        scope.launch {
                                            tjUploadPhoto(context, photoUri, hd = sendInHd).fold(
                                                onSuccess = { photoUrl ->
                                                    isUploadingPhoto = false
                                                    onPublishTextOrPhoto(
                                                        caption.trim(), selectedHex, photoUri, sendInHd, photoUrl,
                                                        visibility, allowShare
                                                    )
                                                },
                                                onFailure = { err ->
                                                    isUploadingPhoto = false
                                                    photoUploadError =
                                                        (err.localizedMessage ?: "Photo upload failed.") +
                                                            " Tap Share to retry."
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            enabled = canShare && !isUploadingPhoto,
                            loading = isUploadingPhoto,
                            modifier = Modifier.testTag("story_share_button")
                        ) {
                            Text(
                                when {
                                    isUploadingPhoto -> "Uploading photo..."
                                    selectedVideoUri != null -> "Upload & Share"
                                    else -> "Share"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun StoryViewerDialog(
    story: Story,
    isOwner: Boolean,
    onAuthorClick: (String) -> Unit = {},
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val downloadMedia = rememberTjMediaDownloader()
    val isVideoStory = story.videoUrl.isNotBlank()

    val bgColor = remember(story.backgroundHex) {
        try {
            Color(story.backgroundHex.toColorInt())
        } catch (_: Exception) {
            EmeraldDark
        }
    }

    var isMuted by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var showTapFeedback by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(story.id) {
        if (isVideoStory) {
            AudioNotePlayer.stop()
        }
    }

    LaunchedEffect(showTapFeedback, userPaused) {
        if (showTapFeedback) {
            delay(850L)
            showTapFeedback = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isVideoStory) {
                        Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(listOf(bgColor, Color.Black))
                    }
                )
        ) {
            if (isVideoStory) {
                var isBuffering by remember(story.videoUrl) { mutableStateOf(true) }
                var hasRenderedFirstFrame by remember(story.videoUrl) { mutableStateOf(false) }
                var playbackError by remember(story.videoUrl) { mutableStateOf<String?>(null) }
                var retryNonce by remember { mutableLongStateOf(0L) }

                val exoPlayer = remember(story.videoUrl, retryNonce) {
                    ExoPlayer.Builder(context).build().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(C.USAGE_MEDIA)
                                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                                .build(),
                            true
                        )
                        setHandleAudioBecomingNoisy(true)
                        repeatMode = Player.REPEAT_MODE_ONE
                        setMediaItem(MediaItem.fromUri(story.videoUrl))
                        playWhenReady = true
                        prepare()
                    }
                }

                LaunchedEffect(exoPlayer, isMuted) {
                    exoPlayer.volume = if (isMuted) 0f else 1f
                }

                LaunchedEffect(exoPlayer, userPaused, showDeleteConfirm) {
                    val shouldPlay = !userPaused && !showDeleteConfirm
                    exoPlayer.playWhenReady = shouldPlay
                    if (shouldPlay && exoPlayer.playbackState == Player.STATE_READY) {
                        exoPlayer.play()
                    } else if (!shouldPlay) {
                        exoPlayer.pause()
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

                        override fun onRenderedFirstFrame() {
                            hasRenderedFirstFrame = true
                            isBuffering = false
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            isBuffering = false
                            playbackError = error.localizedMessage ?: "Unable to play story video."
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
                        when (event) {
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                            Lifecycle.Event.ON_RESUME -> if (!userPaused && !showDeleteConfirm) {
                                exoPlayer.play()
                            }
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val view = LayoutInflater.from(ctx)
                            .inflate(R.layout.view_reel_player, FrameLayout(ctx), false) as PlayerView
                        view.apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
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
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(exoPlayer) {
                            detectTapGestures(
                                onTap = {
                                    userPaused = !userPaused
                                    showTapFeedback = true
                                }
                            )
                        }
                )

                if (!hasRenderedFirstFrame && story.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = story.thumbnailUrl,
                        contentDescription = "Story video thumbnail",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isBuffering && playbackError == null) {
                    CircularProgressIndicator(
                        color = EmeraldNeon,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                if (showTapFeedback && playbackError == null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (userPaused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (userPaused) "Paused" else "Playing",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                playbackError?.let { err ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Playback error",
                            tint = CallDeclineRed,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                playbackError = null
                                isBuffering = true
                                hasRenderedFirstFrame = false
                                retryNonce += 1L
                            }
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = EmeraldNeon)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", color = EmeraldNeon)
                        }
                    }
                }
            } else if (story.photoUrl.isNotBlank() || story.photoBase64.isNotBlank()) {
                TjPhotoImage(
                    photoUrl = story.photoUrl,
                    photoBase64 = story.photoBase64,
                    contentDescription = "Story image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = story.authorId.isNotBlank()) {
                            onDismiss()
                            onAuthorClick(story.authorId)
                        }
                        .testTag("story_author_profile")
                ) {
                    UserAvatar(
                        displayName = story.authorName,
                        avatarUrl = story.authorAvatarUrl,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = story.authorName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatRelativeTime(story.createdAt),
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (isVideoStory) {
                    TjGlassIconButton(onClick = { isMuted = !isMuted }) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (isMuted) "Unmute story" else "Mute story",
                            tint = LocalContentColor.current
                        )
                    }
                }
                if ((isOwner || story.allowShare) &&
                    (isVideoStory || story.photoUrl.isNotBlank() ||
                        story.photoBase64.isNotBlank())
                ) {
                    TjGlassIconButton(
                        onClick = {
                            downloadMedia(
                                if (isVideoStory) {
                                    TjDownloadRequest(
                                        url = story.videoUrl,
                                        base64 = null,
                                        kind = TjDownloadKind.VIDEO,
                                        suggestedName = "TJCHATT_${story.authorName}_story"
                                    )
                                } else {
                                    TjDownloadRequest(
                                        url = story.photoUrl,
                                        base64 = story.photoBase64,
                                        kind = TjDownloadKind.IMAGE,
                                        suggestedName = "TJCHATT_${story.authorName}_story"
                                    )
                                }
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download story",
                            tint = Color.White
                        )
                    }
                }
                if (isOwner && onChangePrivacy != null) {
                    TjGlassIconButton(onClick = { showPrivacyDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Privacy badlo",
                            tint = LocalContentColor.current
                        )
                    }
                }
                if (isOwner) {
                    TjGlassIconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete story",
                            tint = LocalContentColor.current
                        )
                    }
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close story",
                        tint = LocalContentColor.current
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                if (story.caption.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = story.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = "Viewers",
                        tint = EmeraldNeon,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Viewers: ${story.viewersCount}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    if (showPrivacyDialog && onChangePrivacy != null) {
        com.torjanan.tjchatt.ui.components.ChangePrivacyDialog(
            initialVisibility = story.visibility,
            initialAllowShare = story.allowShare,
            onDismiss = { showPrivacyDialog = false },
            onSave = { visibility, allowShare ->
                onChangePrivacy("stories", story.id, visibility, allowShare)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Story?") },
            text = { Text("This story will be permanently removed for all viewers.") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

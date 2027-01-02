package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjOptionColors
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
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
import com.torjanan.tjchatt.ui.components.PearlDesign16OrbAction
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
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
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
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import kotlinx.coroutines.delay
import com.torjanan.tjchatt.ui.components.HomePearlHeaderBar
import com.torjanan.tjchatt.ui.components.PearlPostCard
import com.torjanan.tjchatt.ui.components.RoyalCrownMark
import com.torjanan.tjchatt.ui.components.TjAiRoseOrbFab
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.ui.theme.AquaLinkTeal
import com.torjanan.tjchatt.ui.theme.OutfitFontFamily
import com.torjanan.tjchatt.ui.theme.PearlAquaMint
import com.torjanan.tjchatt.ui.theme.PearlBlushPink
import com.torjanan.tjchatt.ui.theme.PlusJakartaFontFamily
import com.torjanan.tjchatt.ui.theme.RoyalGold
import com.torjanan.tjchatt.ui.theme.RoyalGoldDeep
import com.torjanan.tjchatt.ui.theme.RoyalGoldLight
import com.torjanan.tjchatt.ui.theme.RoyalNavyDeep
import com.torjanan.tjchatt.ui.theme.RoyalNavySapphire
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

    // Scroll to the requested post (item 0 = stories, item 1 = hero card, item 2 = More from Citizens, item 3 = composer, item 4+ = rest).
    LaunchedEffect(requestedPostId, mergedFeed) {
        val targetId = requestedPostId ?: return@LaunchedEffect
        val index = mergedFeed.indexOfFirst { (it as? Post)?.id == targetId }
        if (index >= 0) {
            delay(120L)
            val listIndex = if (index == 0) 1 else index + 3
            feedListState.animateScrollToItem(listIndex)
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
            val listIndex = if (index == 0) 1 else index + 3
            feedListState.animateScrollToItem(listIndex)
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

    val isDarkTheme = MaterialTheme.colorScheme.isDark
    val likedAvatarPool = remember(profiles, currentUserId) {
        profiles.filter { it.userId != currentUserId && it.displayName.isNotBlank() }.take(3)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomePearlHeaderBar(
                displayName = activeDisplayName,
                avatarUrl = myProfile?.avatarUrl.orEmpty(),
                avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                unreadNotificationsCount = unreadNotificationsCount,
                isDark = isDarkTheme,
                onProfileClick = { showHomeMenu = true },
                onSearchClick = onOpenSearch,
                onNotificationsClick = onOpenNotifications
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
                    contentPadding = PaddingValues(bottom = 122.dp)
                ) {
                    // Stories Strip with pastel/gold glowing rings & quick portals
                    item(key = "home_stories_strip") {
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
                            onLoadMoreStories = onLoadMoreStories,
                            onOpenCitizens = onOpenExplore,
                            onOpenReels = onOpenReels,
                            onOpenOfficial = onOpenSearch
                        )
                    }

                    val feedLoading = postsState is UiState.Loading && videosState is UiState.Loading
                    val feedError = (postsState as? UiState.Error)?.message
                        ?: (videosState as? UiState.Error)?.message

                    if (feedLoading && mergedFeed.isEmpty()) {
                        item(key = "home_feed_shimmer") { ShimmerFeedSkeletonList(itemCount = 3) }
                    } else if (mergedFeed.isEmpty()) {
                        item(key = "home_feed_empty") {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                EmptyStateCard(
                                    icon = Icons.Filled.DynamicFeed,
                                    title = if (feedError != null) "Unable to load feed" else "No posts yet",
                                    description = feedError ?: "Be the first to share a thought, photo or video on TJ CHATT!",
                                    actionLabel = if (feedError != null) "Retry" else "Create post",
                                    onAction = { if (feedError != null) onRetryFeed() else showCreatePostDialog = true }
                                )
                                TjAiRoseOrbFab(
                                    onClick = onOpenAi,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 6.dp)
                                        .offset(y = 26.dp)
                                )
                            }
                        }
                    } else {
                        val heroEntry = mergedFeed.first()
                        val remainingFeed = mergedFeed.drop(1)

                        // Hero glass-effect post card (no overlapping orb on Share/Bookmark buttons)
                        item(key = "home_hero_card") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                when (heroEntry) {
                                    is Post -> {
                                        val liveHostStream = activeLiveByHost[heroEntry.authorId]
                                        PearlPostCard(
                                            post = heroEntry,
                                            isFeatured = true,
                                            isLiked = heroEntry.id in likedPostIds,
                                            currentReaction = likedPostIds[heroEntry.id],
                                            isOwnPost = heroEntry.authorId == currentUserId,
                                            authorProfile = profileById[heroEntry.authorId],
                                            likedPreviewProfiles = likedAvatarPool,
                                            isSaved = heroEntry.id in savedPostIds,
                                            onSaveClick = onToggleSavePost?.let { toggle -> { toggle(heroEntry.id) } },
                                            isAuthorLive = liveHostStream != null,
                                            onLiveBadgeClick = liveHostStream?.let { live -> { onWatchLive(live.id) } },
                                            onReact = { target -> onToggleLike(heroEntry, likedPostIds[heroEntry.id], target) },
                                            onCommentClick = { activeCommentsPost = heroEntry; onOpenComments(heroEntry) },
                                            onShareClick = { shareTargetPost = heroEntry },
                                            onChangePrivacy = onChangePrivacy,
                                            onDeleteClick = { onDeletePost(heroEntry.id) },
                                            onAuthorClick = { onAuthorClick(heroEntry.authorId) },
                                            onBlockAuthorClick = if (heroEntry.authorId != currentUserId) {
                                                { onBlockUser(heroEntry.authorId) }
                                            } else null
                                        )
                                    }
                                    is VideoPost -> VideoFeedCard(
                                        video = heroEntry,
                                        isLiked = heroEntry.id in likedVideoIds,
                                        currentReaction = likedVideoIds[heroEntry.id],
                                        isOwnVideo = heroEntry.authorId == currentUserId,
                                        isActivePlayer = activeInlineVideoId == heroEntry.id && fullScreenVideo == null,
                                        authorProfile = profileById[heroEntry.authorId],
                                        onPlayInline = { activeInlineVideoId = heroEntry.id },
                                        onOpenFullScreen = { activeInlineVideoId = null; fullScreenVideo = heroEntry },
                                        onReact = { target -> onToggleVideoLike(heroEntry, likedVideoIds[heroEntry.id], target) },
                                        onCommentClick = { activeCommentsVideo = heroEntry; onOpenVideoComments(heroEntry) },
                                        onShareClick = { shareTargetVideo = heroEntry },
                                        onChangePrivacy = onChangePrivacy,
                                        onDeleteClick = {
                                            if (activeInlineVideoId == heroEntry.id) activeInlineVideoId = null
                                            onDeleteVideo(heroEntry)
                                        },
                                        onAuthorClick = { onAuthorClick(heroEntry.authorId) },
                                        onBlockAuthorClick = if (heroEntry.authorId != currentUserId) {
                                            { onBlockUser(heroEntry.authorId) }
                                        } else null,
                                        isFavourite = "video:${heroEntry.id}" in savedPostIds,
                                        onFavouriteClick = onToggleSavePost?.let { toggle -> { toggle("video:${heroEntry.id}") } }
                                    )
                                }
                            }
                        }

                        // "More from Citizens" + "See all" row with floating TJ AI rose orb in clean open corner (never overlaps card actions)
                        item(key = "home_more_citizens_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Text(
                                    text = "More from Citizens",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp,
                                    color = if (isDarkTheme) Color(0xFFF6EFE6) else RoyalNavyDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(onClick = onOpenExplore)
                                        .padding(horizontal = 8.dp)
                                        .testTag("home_see_all_citizens")
                                ) {
                                    Text(
                                        text = "See all",
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = if (isDarkTheme) Color(0xFF7BE8DE) else AquaLinkTeal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                TjAiRoseOrbFab(onClick = onOpenAi)
                            }
                        }

                        // Quick Post / Video Composer sitting lightly on the Pearl backdrop with Design 16 orb buttons
                        item(key = "home_quick_composer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(
                                        if (isDarkTheme) Color(0x4D272133) else Color(0x5CFFFFFF)
                                    )
                                    .border(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.85f),
                                                RoyalGoldLight.copy(alpha = 0.78f),
                                                RoyalGold.copy(alpha = 0.45f)
                                            )
                                        ),
                                        RoundedCornerShape(26.dp)
                                    )
                                    .clickable { showCreatePostDialog = true }
                                    .testTag("quick_create_post_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        displayName = activeDisplayName,
                                        avatarUrl = myProfile?.avatarUrl.orEmpty(),
                                        avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                                        size = 38.dp,
                                        isOnline = true,
                                        modifier = Modifier.clickable { onOpenProfile() }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isDarkTheme) Color(0x38FFFFFF) else Color(0x66FFFDF9),
                                        border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.35f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = strings.whatsOnYourMind,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isDarkTheme) Color(0xFFDCD3C8) else RoyalNavyDeep.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    PearlDesign16OrbAction(
                                        onClick = { showCreatePostDialog = true },
                                        contentDescription = "Add photo post",
                                        tint = AquaLinkTeal,
                                        isDark = isDarkTheme
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Image,
                                            contentDescription = null,
                                            tint = if (isDarkTheme) Color(0xFF7BE8DE) else AquaLinkTeal,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    PearlDesign16OrbAction(
                                        onClick = {
                                            onResetVideoUploadState()
                                            showUploadVideoDialog = true
                                        },
                                        contentDescription = "Upload video",
                                        tint = RoyalGold,
                                        isDark = isDarkTheme,
                                        modifier = Modifier.testTag("quick_upload_video_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = null,
                                            tint = if (isDarkTheme) RoyalGoldLight else RoyalNavyDeep,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            remainingFeed,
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
                                    PearlPostCard(
                                        post = entry,
                                        isFeatured = false,
                                        isLiked = entry.id in likedPostIds,
                                        currentReaction = likedPostIds[entry.id],
                                        isOwnPost = entry.authorId == currentUserId,
                                        authorProfile = profileById[entry.authorId],
                                        likedPreviewProfiles = likedAvatarPool,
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

                        item(key = "home_pagination_footer") {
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
                    color = RoseDeep.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, RoseDeep.copy(alpha = 0.30f)),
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
                        Text(strings.tabProfile, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RoseDeep, maxLines = 1)
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = RoseDeep)
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                HomeMenuRow(Icons.Filled.AddCircleOutline, "Create Post", RoyalGoldDeep, "home_menu_create_post") { showHomeMenu = false; showCreatePostDialog = true }
                HomeMenuRow(Icons.Filled.Videocam, "Upload Video", AquaLinkTeal, "home_menu_upload_video") { showHomeMenu = false; onResetVideoUploadState(); showUploadVideoDialog = true }
                HomeMenuRow(Icons.Filled.LiveTv, "Go LIVE", LiveCrimson, "home_menu_go_live") { showHomeMenu = false; onGoLive() }
                HomeMenuRow(Icons.Filled.Group, strings.headerFriends, RoseDeep, "home_menu_friends") { showHomeMenu = false; onOpenFriends() }
                HomeMenuRow(Icons.Filled.Forum, strings.tabChats, AquaLinkTeal, "home_menu_chats") { showHomeMenu = false; onOpenChats() }
                HomeMenuRow(Icons.Filled.Call, strings.tabCalls, AquaTeal, "home_menu_calls") { showHomeMenu = false; onOpenCalls() }
                HomeMenuRow(
                    Icons.Filled.Notifications,
                    if (unreadNotificationsCount > 0) "${strings.headerNotifications} (${unreadNotificationsCount.coerceAtMost(99)})" else strings.headerNotifications,
                    SunsetOrangeOnLight,
                    "home_menu_notifications"
                ) { showHomeMenu = false; onOpenNotifications() }
                HomeMenuRow(Icons.Filled.Search, strings.headerSearch, SkyCyan, "home_menu_search") { showHomeMenu = false; onOpenSearch() }
                HomeMenuRow(Icons.Filled.People, strings.tabExplore, RoyalGold, "home_menu_citizens") { showHomeMenu = false; onOpenExplore() }
                HomeMenuRow(Icons.Filled.SmartDisplay, strings.openReels, RoseDeep, "home_menu_reels") { showHomeMenu = false; onOpenReels() }
                HomeMenuRow(Icons.Filled.GraphicEq, strings.tabAi, EmeraldPrimary, "home_menu_ai") { showHomeMenu = false; onOpenAi() }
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
            title = "Photo by $owner",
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
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
        ) {
            Text(
                text = "Comments on ${post.authorName}'s post",
                style = MaterialTheme.typography.titleMedium
            )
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
                                            .padding(vertical = TjPremiumTokens.SpaceSm),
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
                                                size = TjPremiumTokens.AvatarSm
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.titleSmall,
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
                                                    contentDescription = "Delete my comment",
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
                    onValueChange = { commentText = it },
                    placeholder = { Text(strings.writeComment) },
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
    onLoadMoreStories: () -> Unit = {},
    onOpenCitizens: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenOfficial: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.isDark
    val labelColor = if (isDark) Color(0xFFEDE6DC) else RoyalNavyDeep
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val ringPalette = remember {
        listOf(
            Brush.linearGradient(listOf(RoyalGold, Color(0xFFEFA5B5), PearlAquaMint)),
            Brush.linearGradient(listOf(Color(0xFFF1A3B4), Color(0xFFD5A94E))),
            Brush.linearGradient(listOf(PearlAquaMint, Color(0xFF7BC8BC), RoyalGoldLight)),
            Brush.linearGradient(listOf(RoyalGoldLight, Color(0xFFEF9CA8), Color(0xFF9AD9CE)))
        )
    }
    val liveRingBrush = remember {
        Brush.linearGradient(listOf(LiveCrimson, LiveRose, RoyalGoldLight))
    }
    val storiesListState = rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(storiesListState) {
        onLoadMoreStories()
    }
    LazyRow(
        state = storiesListState,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Your Story with golden/blush border & circular white "+" badge
        item(key = "story_add_self") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAddStoryClick() }
                    .padding(vertical = 2.dp)
                    .testTag("add_story_button")
            ) {
                Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .border(2.dp, ringPalette[0], CircleShape)
                            .padding(2.5.dp)
                            .background(Color.White.copy(alpha = 0.92f), CircleShape)
                            .padding(2.dp)
                    ) {
                        UserAvatar(
                            displayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User",
                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                            size = 51.dp,
                            ringColors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.2.dp, RoyalGold.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addStory,
                            tint = RoyalGoldDeep,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your Story",
                    color = labelColor,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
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
                    .width(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onWatchLive(stream.id) }
                    .padding(vertical = 2.dp)
                    .testTag("story_live_${stream.hostId}")
            ) {
                Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .border(2.2.dp, liveRingBrush, CircleShape)
                            .padding(2.5.dp)
                            .background(Color.White.copy(alpha = 0.92f), CircleShape)
                            .padding(2.dp)
                    ) {
                        UserAvatar(
                            displayName = hostProfile?.displayName ?: stream.hostName,
                            avatarUrl = hostProfile?.avatarUrl?.ifBlank { stream.hostAvatarUrl } ?: stream.hostAvatarUrl,
                            avatarBase64 = hostProfile?.avatarBase64.orEmpty(),
                            size = 51.dp,
                            ringColors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LiveCrimson,
                        border = BorderStroke(1.2.dp, Color.White),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stream.hostName.substringBefore(" "),
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = LiveCrimson,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(stories, key = { _, story -> "${story.id.ifBlank { "story" }}" }) { idx, story ->
            val author = profileById[story.authorId]
            val ring = ringPalette[(idx + 1) % ringPalette.size]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onStoryClick(story) }
                    .padding(vertical = 2.dp)
            ) {
                Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .border(2.dp, ring, CircleShape)
                            .padding(2.5.dp)
                            .background(Color.White.copy(alpha = 0.92f), CircleShape)
                            .padding(2.dp)
                    ) {
                        UserAvatar(
                            displayName = author?.displayName ?: story.authorName,
                            avatarUrl = author?.avatarUrl?.ifBlank { story.authorAvatarUrl } ?: story.authorAvatarUrl,
                            avatarBase64 = author?.avatarBase64.orEmpty(),
                            size = 51.dp,
                            ringColors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                    if (story.videoUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(RoyalNavyDeep)
                                .border(1.4.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video story",
                                tint = RoyalGoldLight,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.authorName.substringBefore(" "),
                    color = labelColor,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Quick-access portal circles matching the reference strip (Citizens, Reels, TJ Official)
        item(key = "portal_citizens") {
            PearlPortalCircle(
                label = "Citizens",
                ringBrush = ringPalette[2],
                labelColor = labelColor,
                fillBrush = Brush.linearGradient(listOf(Color(0xFF8AB5C8), Color(0xFF537B9B), Color(0xFFD5E2E6))),
                onClick = onOpenCitizens
            ) {
                Icon(
                    imageVector = Icons.Filled.People,
                    contentDescription = "Citizens",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        item(key = "portal_reels") {
            PearlPortalCircle(
                label = "Reels",
                ringBrush = ringPalette[1],
                labelColor = labelColor,
                fillBrush = Brush.linearGradient(listOf(Color(0xFFD42A78), Color(0xFF6B1E6E), Color(0xFF281038))),
                onClick = onOpenReels
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Reels",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        item(key = "portal_tj_official") {
            PearlPortalCircle(
                label = "TJ Official",
                ringBrush = Brush.linearGradient(listOf(RoyalGoldLight, RoyalGold, RoyalGoldDeep)),
                labelColor = labelColor,
                fillBrush = Brush.radialGradient(listOf(Color(0xFF1F2D54), RoyalNavySapphire, Color(0xFF0A1128))),
                onClick = onOpenOfficial
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RoyalCrownMark(modifier = Modifier.size(width = 16.dp, height = 9.dp))
                    Text(
                        text = "TJ",
                        fontFamily = com.torjanan.tjchatt.ui.theme.CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = (-1).sp,
                        color = RoyalGoldLight
                    )
                }
            }
        }
    }
}

@Composable
private fun PearlPortalCircle(
    label: String,
    ringBrush: Brush,
    labelColor: Color,
    fillBrush: Brush,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .border(2.dp, ringBrush, CircleShape)
                .padding(2.5.dp)
                .background(Color.White.copy(alpha = 0.92f), CircleShape)
                .padding(2.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(51.dp)
                    .clip(CircleShape)
                    .background(fillBrush)
            ) {
                content()
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = labelColor,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.ImageUtils
import com.example.core.LocalAppStrings
import com.example.core.UiState
import com.example.core.VideoMediaMetadata
import com.example.core.VideoUploadState
import com.example.data.model.Conversation
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.Story
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.ui.components.EmeraldHeaderBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullScreenPhotoDialog
import com.example.ui.components.OnlineSyncPill
import com.example.ui.components.PostCard
import com.example.ui.components.SharePostDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    likedPostIds: Set<String>,
    storiesState: UiState<List<Story>>,
    commentsState: UiState<List<PostComment>>,
    videosState: UiState<List<VideoPost>>,
    likedVideoIds: Set<String>,
    videoCommentsState: UiState<List<VideoComment>>,
    videoUploadState: VideoUploadState,
    requestedFeedTab: Int? = null,
    onFeedTabRequestConsumed: () -> Unit = {},
    unreadNotificationCount: Int,
    onRefreshFeed: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenReels: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCreatePost: (String, Uri?) -> Unit,
    onToggleLike: (Post, Boolean) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (Post, String) -> Unit,
    onShareExternal: (Post) -> Unit,
    onShareToChat: (Post, Conversation) -> Unit,
    onDeletePost: (String) -> Unit,
    onUploadVideo: (Uri, String, String, Uri?, VideoMediaMetadata?) -> Unit,
    onCancelVideoUpload: () -> Unit,
    onResetVideoUploadState: () -> Unit,
    onToggleVideoLike: (VideoPost, Boolean) -> Unit,
    onOpenVideoComments: (VideoPost) -> Unit,
    onCloseVideoComments: () -> Unit,
    onAddVideoComment: (VideoPost, String) -> Unit,
    onDeleteVideoComment: (VideoPost, String) -> Unit,
    onShareVideoExternal: (VideoPost) -> Unit,
    onShareVideoToChat: (VideoPost, Conversation) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onBlockUser: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onCreateStory: (String, String, Uri?) -> Unit,
    onMarkStoryViewed: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedFeedTab by remember { mutableIntStateOf(0) }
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
    val activeDisplayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User"
    val activeHandle = myProfile?.handle?.takeIf { it.isNotBlank() } ?: "@tj_${currentUserId.take(4)}"
    val followingSet = remember(currentUserId, acceptedFriendIds) { acceptedFriendIds + currentUserId }

    LaunchedEffect(requestedFeedTab) {
        if (requestedFeedTab != null) {
            selectedFeedTab = requestedFeedTab.coerceIn(0, 2)
            onFeedTabRequestConsumed()
        }
    }

    LaunchedEffect(selectedFeedTab) {
        if (selectedFeedTab != 2) {
            activeInlineVideoId = null
        }
    }

    val visibleStoriesState = remember(storiesState, selectedFeedTab, followingSet) {
        when (storiesState) {
            is UiState.Success -> {
                val filtered = if (selectedFeedTab == 0) {
                    storiesState.data.filter { it.authorId in followingSet }
                } else {
                    storiesState.data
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
                actions = {
                    OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    Spacer(modifier = Modifier.width(2.dp))
                    IconButton(
                        onClick = onOpenReels,
                        modifier = Modifier.testTag("home_reels_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = strings.openReels,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge {
                                        Text("$unreadNotificationCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = strings.headerNotifications,
                                tint = Color.White
                            )
                        }
                    }
                }
            )

            TabRow(selectedTabIndex = selectedFeedTab) {
                Tab(
                    selected = selectedFeedTab == 0,
                    onClick = { selectedFeedTab = 0 },
                    text = { Text(strings.myFeed) },
                    modifier = Modifier.testTag("feed_tab_my_feed")
                )
                Tab(
                    selected = selectedFeedTab == 1,
                    onClick = { selectedFeedTab = 1 },
                    text = { Text(strings.discoverFeed) },
                    modifier = Modifier.testTag("feed_tab_discover")
                )
                Tab(
                    selected = selectedFeedTab == 2,
                    onClick = { selectedFeedTab = 2 },
                    text = { Text(strings.tabVideos) },
                    modifier = Modifier.testTag("feed_tab_videos")
                )
            }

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
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    // Stories Strip
                    item {
                        StoriesStrip(
                            myProfile = myProfile,
                            profileById = profileById,
                            storiesState = visibleStoriesState,
                            onAddStoryClick = { showCreateStoryDialog = true },
                            onStoryClick = { story ->
                                activeStory = story
                                onMarkStoryViewed(story.id)
                            }
                        )
                    }

                    // Quick Post Composer Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clickable { showCreatePostDialog = true }
                                .testTag("quick_create_post_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp)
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
                                    size = 40.dp,
                                    isOnline = true
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = strings.whatsOnYourMind,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(onClick = { showCreatePostDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.Image,
                                        contentDescription = "Add photo post",
                                        tint = EmeraldPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onResetVideoUploadState()
                                        showUploadVideoDialog = true
                                    },
                                    modifier = Modifier.testTag("quick_upload_video_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "Upload video",
                                        tint = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Quick TJ CHATT Reels Launcher Strip
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { onOpenReels() }
                                .testTag("home_reels_banner"),
                            colors = CardDefaults.cardColors(
                                containerColor = EmeraldDark
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldNeon.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircleFilled,
                                            contentDescription = strings.openReels,
                                            tint = EmeraldNeon,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "TJ CHATT ${strings.openReels}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Swipe full-screen short videos with music & likes",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.80f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = EmeraldNeon,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = "Watch",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDark,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(18.dp)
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
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Upload from gallery with captions & custom thumbnails",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = {
                                            onResetVideoUploadState()
                                            showUploadVideoDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = EmeraldPrimary)
                                    }
                                }
                            }

                            is UiState.Error -> {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Videocam,
                                        title = "Unable to load videos",
                                        description = videosState.message
                                    )
                                }
                            }

                            is UiState.Success -> {
                                val videos = videosState.data
                                if (videos.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.Videocam,
                                            title = "No videos yet",
                                            description = "Upload the first video from your gallery to kick off the TJ CHATT Video Feed!"
                                        )
                                        Button(
                                            onClick = {
                                                onResetVideoUploadState()
                                                showUploadVideoDialog = true
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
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
                                        key = { index, video -> "${video.id.ifBlank { "vid" }}_$index" }
                                    ) { _, video ->
                                        VideoFeedCard(
                                            video = video,
                                            isLiked = video.id in likedVideoIds,
                                            isOwnVideo = video.authorId == currentUserId,
                                            isActivePlayer = activeInlineVideoId == video.id && fullScreenVideo == null,
                                            authorProfile = profileById[video.authorId],
                                            onPlayInline = { activeInlineVideoId = video.id },
                                            onOpenFullScreen = {
                                                activeInlineVideoId = null
                                                fullScreenVideo = video
                                            },
                                            onLikeClick = { onToggleVideoLike(video, video.id in likedVideoIds) },
                                            onCommentClick = {
                                                activeCommentsVideo = video
                                                onOpenVideoComments(video)
                                            },
                                            onShareClick = { shareTargetVideo = video },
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = EmeraldPrimary)
                                    }
                                }
                            }

                            is UiState.Error -> {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.DynamicFeed,
                                        title = "Unable to load feed",
                                        description = postsState.message
                                    )
                                }
                            }

                            is UiState.Success -> {
                                val allPosts = postsState.data
                                val posts = if (selectedFeedTab == 0) {
                                    allPosts.filter { it.authorId in followingSet }
                                } else {
                                    allPosts
                                }
                                if (posts.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.DynamicFeed,
                                            title = if (selectedFeedTab == 0) "Your feed is empty" else "No posts yet",
                                            description = if (selectedFeedTab == 0) {
                                                "Only your posts and accepted friends' posts appear in ${strings.myFeed}. Share a post, add friends, or browse ${strings.discoverFeed}!"
                                            } else {
                                                "Be the first to share a thought or photo with your friends on TJ CHATT!"
                                            }
                                        )
                                        if (selectedFeedTab == 0) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { selectedFeedTab = 1 },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Explore ${strings.discoverFeed}")
                                                }
                                                Button(
                                                    onClick = onOpenFriends,
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.tabFriends)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    itemsIndexed(posts, key = { index, post -> "${post.id.ifBlank { "post" }}_$index" }) { _, post ->
                                        PostCard(
                                            post = post,
                                            isLiked = post.id in likedPostIds,
                                            isOwnPost = post.authorId == currentUserId,
                                            authorProfile = profileById[post.authorId],
                                            onLikeClick = { onToggleLike(post, post.id in likedPostIds) },
                                            onCommentClick = {
                                                activeCommentsPost = post
                                                onOpenComments(post)
                                            },
                                            onShareClick = { shareTargetPost = post },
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
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (selectedFeedTab == 2) {
                    onResetVideoUploadState()
                    showUploadVideoDialog = true
                } else {
                    showCreatePostDialog = true
                }
            },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag(if (selectedFeedTab == 2) "upload_video_fab" else "create_post_fab")
        ) {
            Icon(
                imageVector = if (selectedFeedTab == 2) Icons.Filled.Videocam else Icons.Filled.Add,
                contentDescription = if (selectedFeedTab == 2) "Upload video" else "Create post"
            )
        }
    }

    if (showCreatePostDialog) {
        CreatePostDialog(
            onDismiss = { showCreatePostDialog = false },
            onPublish = { text, uri ->
                onCreatePost(text, uri)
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
            onUpload = { videoUri, caption, description, customThumbUri, cachedMeta ->
                onUploadVideo(videoUri, caption, description, customThumbUri, cachedMeta)
            }
        )
    }

    if (showCreateStoryDialog) {
        CreateStoryDialog(
            onDismiss = { showCreateStoryDialog = false },
            onPublish = { caption, bgHex, uri ->
                onCreateStory(caption, bgHex, uri)
                showCreateStoryDialog = false
            }
        )
    }

    activeStory?.let { story ->
        StoryViewerDialog(
            story = story,
            onDismiss = { activeStory = null }
        )
    }

    activeCommentsPost?.let { post ->
        PostCommentsBottomSheet(
            post = post,
            commentsState = commentsState,
            profileById = profileById,
            onDismiss = {
                activeCommentsPost = null
                onCloseComments()
            },
            onAddComment = { text -> onAddComment(post, text) },
            onAuthorClick = onAuthorClick
        )
    }

    shareTargetPost?.let { post ->
        SharePostDialog(
            post = post,
            currentUserId = currentUserId,
            conversations = conversations,
            profiles = profiles,
            onDismiss = { shareTargetPost = null },
            onShareToChat = { conv -> onShareToChat(post, conv) },
            onExternalShareDone = { onShareExternal(post) }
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
            onAddComment = { text -> onAddVideoComment(latestVideo, text) },
            onDeleteComment = { commentId -> onDeleteVideoComment(latestVideo, commentId) },
            onAuthorClick = onAuthorClick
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
            onExternalShareDone = { onShareVideoExternal(video) }
        )
    }

    fullScreenVideo?.let { video ->
        val latestVideo = (videosState as? UiState.Success)?.data?.firstOrNull { it.id == video.id } ?: video
        FullScreenVideoPlayerDialog(
            video = latestVideo,
            authorProfile = profileById[latestVideo.authorId],
            isLiked = latestVideo.id in likedVideoIds,
            onDismiss = { fullScreenVideo = null },
            onLikeClick = { onToggleVideoLike(latestVideo, latestVideo.id in likedVideoIds) },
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
    onAddComment: (String) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    .height(260.dp)
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = EmeraldPrimary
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
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                itemsIndexed(list, key = { index, cmt -> "${cmt.id.ifBlank { "cmt" }}_$index" }) { _, cmt ->
                                    val cmtAuthor = profileById[cmt.authorId]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onAuthorClick(cmt.authorId) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        UserAvatar(
                                            displayName = cmt.authorName,
                                            avatarUrl = cmtAuthor?.avatarUrl.orEmpty(),
                                            avatarBase64 = cmtAuthor?.avatarBase64.orEmpty(),
                                            size = 32.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.titleSmall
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
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onAddComment(commentText)
                            commentText = ""
                        }
                    },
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
}

@Composable
private fun StoriesStrip(
    myProfile: PublicProfile?,
    profileById: Map<String, PublicProfile>,
    storiesState: UiState<List<Story>>,
    onAddStoryClick: () -> Unit,
    onStoryClick: (Story) -> Unit
) {
    val strings = LocalAppStrings.current
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onAddStoryClick() }
                    .testTag("add_story_button")
            ) {
                Box(modifier = Modifier.size(62.dp)) {
                    UserAvatar(
                        displayName = myProfile?.displayName?.takeIf { it.isNotBlank() } ?: "TJ User",
                        avatarUrl = myProfile?.avatarUrl.orEmpty(),
                        avatarBase64 = myProfile?.avatarBase64.orEmpty(),
                        size = 62.dp
                    )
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
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addStory,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.addStory,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(stories, key = { index, story -> "${story.id.ifBlank { "story" }}_$index" }) { _, story ->
            val author = profileById[story.authorId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onStoryClick(story) }
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .border(2.5.dp, EmeraldNeon, CircleShape)
                        .padding(3.dp)
                ) {
                    UserAvatar(
                        displayName = author?.displayName ?: story.authorName,
                        avatarUrl = author?.avatarUrl?.ifBlank { story.authorAvatarUrl } ?: story.authorAvatarUrl,
                        avatarBase64 = author?.avatarBase64.orEmpty(),
                        size = 56.dp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.authorName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CreatePostDialog(
    onDismiss: () -> Unit,
    onPublish: (String, Uri?) -> Unit
) {
    var content by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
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
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onPublish(content, selectedUri) },
                            enabled = content.isNotBlank() || selectedUri != null,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.testTag("publish_post_button")
                        ) {
                            Text("Post")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, Uri?) -> Unit
) {
    val palette = listOf("#0E9F4C", "#073A1E", "#1D4ED8", "#9333EA", "#BE123C")
    var caption by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(palette.first()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Add Status Story", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Good vibes today...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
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
                                .clickable { selectedHex = hex }
                        )
                    }
                }
                selectedUri?.let { uri ->
                    Spacer(modifier = Modifier.height(10.dp))
                    AsyncImage(
                        model = uri,
                        contentDescription = "Story preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Pick story photo")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo")
                    }
                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Button(
                            onClick = { onPublish(caption, selectedHex, selectedUri) },
                            enabled = caption.isNotBlank() || selectedUri != null,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryViewerDialog(
    story: Story,
    onDismiss: () -> Unit
) {
    val bgColor = remember(story.backgroundHex) {
        try {
            Color(android.graphics.Color.parseColor(story.backgroundHex))
        } catch (_: Exception) {
            EmeraldDark
        }
    }
    val photoBitmap = remember(story.photoBase64) {
        ImageUtils.decodeBase64ToBitmap(story.photoBase64)?.asImageBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(bgColor, Color.Black))
                )
                .padding(20.dp)
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Story image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    displayName = story.authorName,
                    avatarUrl = story.authorAvatarUrl,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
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
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close story",
                        tint = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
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
}

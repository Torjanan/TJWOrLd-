package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.ProfileContentLogic
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.VisibilityPicker
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.ProfileIndigo
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.rememberBase64Bitmap
import com.torjanan.tjchatt.ui.components.FullScreenPhotoUrlDialog
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentUserId: String,
    userEmail: String?,
    isOffline: Boolean,
    profile: PublicProfile?,
    allProfiles: List<PublicProfile>,
    conversations: List<Conversation>,
    myPosts: List<Post>,
    likedPostIds: Map<String, HeartReaction>,
    commentsState: UiState<List<PostComment>>,
    myVideos: List<VideoPost>,
    likedVideoIds: Map<String, HeartReaction>,
    videoCommentsState: UiState<List<VideoComment>>,
    friendsCount: Int,
    storiesCount: Int,
    onOpenSettings: () -> Unit,
    // (name, handle, bio, pickedUri, cloudinaryAvatarUrl) — avatar already uploaded.
    onUpdateProfile: (String, String, String, Uri?, String?) -> Unit,
    onUseCreatorPhoto: (String, String, String) -> Unit,
    onToggleLike: (Post, HeartReaction?, HeartReaction?) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (Post, String, (Boolean) -> Unit) -> Unit,
    onShareExternal: (Post) -> Unit,
    onShareToChat: (Post, Conversation) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleVideoLike: (VideoPost, HeartReaction?, HeartReaction?) -> Unit,
    onOpenVideoComments: (VideoPost) -> Unit,
    onCloseVideoComments: () -> Unit,
    onAddVideoComment: (VideoPost, String, (Boolean) -> Unit) -> Unit,
    onDeleteVideoComment: (VideoPost, String) -> Unit,
    onDeletePostComment: (Post, String) -> Unit = { _, _ -> },
    onShareVideoExternal: (VideoPost) -> Unit,
    onShareVideoToChat: (VideoPost, Conversation) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onAuthorClick: (String) -> Unit,
    myReels: List<ReelItem> = emptyList(),
    savedPosts: List<Post> = emptyList(),
    savedPostIds: Set<String> = emptySet(),
    onToggleSavePost: ((String) -> Unit)? = null,
    onOpenReels: () -> Unit = {},
    onOpenReel: (String) -> Unit = { onOpenReels() },
    onRefresh: () -> Unit = {},
    activeLiveStream: LiveStream? = null,
    onWatchLive: (String) -> Unit = {},
    onGoLive: () -> Unit = {},
    onLoadMoreComments: () -> Unit = {},
    onLoadMoreVideoComments: () -> Unit = {},
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    profileHasMore: Boolean = false,
    profileLoadingMore: Boolean = false,
    onLoadMoreProfileContent: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var activeInlineVideoId by remember { mutableStateOf<String?>(null) }
    var fullScreenVideo by remember { mutableStateOf<VideoPost?>(null) }
    var activeCommentsVideo by remember { mutableStateOf<VideoPost?>(null) }
    var shareTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Triple<ImageBitmap, String, Boolean>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: userEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "TJ User"
    val handle = profile?.handle?.takeIf { it.isNotBlank() }
        ?: com.torjanan.tjchatt.data.repository.SocialRepository.buildDefaultProfile(
            uid = currentUserId,
            displayName = displayName,
            email = userEmail,
            photoUrl = null
        ).handle
    val bio = profile?.bio ?: "Connect • Chat • Share on TJ CHATT"
    // TikTok-style tabs use visibility-filtered lists: non-public
    // content only ever renders for its own author (see
    // ProfileContentLogic), whatever a merged feed copy contained.
    val tabPosts = remember(myPosts, currentUserId) {
        ProfileContentLogic.visiblePosts(myPosts, currentUserId)
    }
    val tabVideos = remember(myVideos, currentUserId) {
        ProfileContentLogic.visibleVideos(myVideos, currentUserId)
    }
    val tabReels = remember(myReels, currentUserId) {
        ProfileContentLogic.visibleReels(myReels, currentUserId)
    }
    val photoPosts = remember(tabPosts) { ProfileContentLogic.photoPosts(tabPosts) }
    val repostEntries = remember(tabPosts, tabVideos, tabReels) {
        ProfileContentLogic.repostEntries(tabPosts, tabVideos, tabReels)
    }
    val totalShares = remember(tabPosts, tabVideos, tabReels) {
        ProfileContentLogic.totalShares(tabPosts, tabVideos, tabReels)
    }
    var fullScreenPhotoUrl by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    // Post id to author id for the fullscreen download re-check.
    var fullScreenPhotoSource by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAvatarPhoto by remember { mutableStateOf(false) }
    val avatarBitmap = rememberBase64Bitmap(
        profile?.avatarUrl.orEmpty(),
        profile?.avatarBase64.orEmpty()
    )

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = strings.headerProfile,
            subtitle = "Creator Identity & Digital Passport",
            showLogo = true,
            section = TjUniverseSection.PROFILE,
            actions = {
                OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                TjGlassIconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = strings.headerSettings,
                        tint = LocalContentColor.current
                    )
                }
            }
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    delay(450L)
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
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                        border = BorderStroke(
                            0.95.dp,
                            Brush.verticalGradient(
                                if (isDark) listOf(SpecularWhiteHigh, SkyCyan.copy(alpha = 0.28f), SpecularWhiteLow)
                                else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            )
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(114.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_profile_nebula_banner),
                                    contentDescription = "Profile hero nebula banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = 0.14f),
                                                    (if (isDark) Color(0xFF0E1428) else MaterialTheme.colorScheme.surface).copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 42.dp, start = 20.dp, end = 20.dp, bottom = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(94.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable(
                                            enabled = !profile?.avatarUrl.isNullOrBlank() ||
                                                !profile?.avatarBase64.isNullOrBlank()
                                        ) { showAvatarPhoto = true }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    UserAvatar(
                                        displayName = displayName,
                                        avatarUrl = profile?.avatarUrl.orEmpty(),
                                        avatarBase64 = profile?.avatarBase64.orEmpty(),
                                        size = TjPremiumTokens.AvatarXl,
                                        isOnline = true,
                                        showVerifiedBadge = profile?.verifiedBadge == true,
                                        ringColors = if (activeLiveStream != null) {
                                            listOf(LiveCrimson, LiveRose, GoldenAmber)
                                        } else {
                                            listOf(EmeraldPrimary, SkyCyan, RoyalPurple)
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active member",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                }
                                Text(
                                    text = handle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = "$userEmail • ID ${currentUserId.take(6)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProfileStatColumn(label = strings.tabFriends, value = ProfileContentLogic.formatCount(friendsCount.toLong()), modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.posts, value = if (myPosts.size >= 50 && profileHasMore) "${myPosts.size}+" else "${myPosts.size}", modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.openReels, value = if (myReels.size >= 50 && profileHasMore) "${myReels.size}+" else "${myReels.size}", modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.tabVideos, value = if (myVideos.size >= 50 && profileHasMore) "${myVideos.size}+" else "${myVideos.size}", modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.stories, value = "$storiesCount", modifier = Modifier.weight(1f))
                                }
                                // Engagement stats from visible content only.
                                val ownStats = remember(tabPosts, tabVideos, tabReels) {
                                    ProfileContentLogic.stats(tabPosts, tabVideos, tabReels)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().testTag("profile_engagement_stats"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProfileStatColumn(label = strings.totalLikes, value = ProfileContentLogic.formatCount(ownStats.totalLikes), modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.totalShares, value = ProfileContentLogic.formatCount(ownStats.totalShares), modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = "Comments", value = ProfileContentLogic.formatCount(ownStats.totalComments), modifier = Modifier.weight(1f))
                                }
                                if (activeLiveStream != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        onClick = { onWatchLive(activeLiveStream.id) },
                                        shape = RoundedCornerShape(50),
                                        color = LiveCrimson,
                                        modifier = Modifier.testTag("profile_live_now_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "LIVE now • Tap to Return",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                        onClick = { showEditDialog = true },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("edit_profile_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = strings.editProfile, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.editProfile)
                                    }
                                    TjGlassButton(tone = TjGlassTone.DANGER,
                                        onClick = {
                                            if (activeLiveStream != null) onWatchLive(activeLiveStream.id) else onGoLive()
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("profile_go_live_button")
                                    ) {
                                        Icon(Icons.Filled.Sensors, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (activeLiveStream != null) "LIVE" else strings.goLive, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    TjSegmentedTabs(
                        tabs = ProfileContentLogic.OWN_PROFILE_TABS,
                        selectedIndex = selectedTab,
                        onSelectTab = { idx ->
                            if (ProfileContentLogic.OWN_PROFILE_TABS[idx] != "Videos") {
                                activeInlineVideoId = null
                            }
                            selectedTab = idx
                        },
                        activeColor = ProfileIndigo,
                        testTags = listOf(
                            "profile_tab_videos", "profile_tab_reels",
                            "profile_tab_reposts", "profile_tab_photos",
                            "profile_tab_posts", "profile_tab_saved"
                        )
                    )
                }

                if (profileHasMore && (myPosts.size >= 50 || myVideos.size >= 50 || myReels.size >= 50)) {
                    item {
                        TjGlassButton(
                            tone = TjGlassTone.NEUTRAL,
                            onClick = onLoadMoreProfileContent,
                            modifier = Modifier.fillMaxWidth().testTag("profile_load_more_button")
                        ) {
                            Text(if (profileLoadingMore) "Loading…" else "Purani posts/videos load karo")
                        }
                    }
                }

                when (ProfileContentLogic.OWN_PROFILE_TABS[selectedTab]) {
                    "Posts" -> {
                        if (tabPosts.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Person,
                                    title = "No posts yet",
                                    description = "Your posts from the newsfeed appear here.",
                                    accentColor = ProfileIndigo
                                )
                            }
                        } else {
                            itemsIndexed(tabPosts, key = { _, post -> "${post.id.ifBlank { "mp" }}" }) { _, post ->
                                PostCard(
                                    post = post,
                                    isLiked = post.id in likedPostIds,
                                    currentReaction = likedPostIds[post.id],
                                    isOwnPost = post.authorId == currentUserId,
                                    authorProfile = profileById[post.authorId] ?: profile,
                                    isSaved = post.id in savedPostIds,
                                    onSaveClick = onToggleSavePost?.let { cb -> { cb(post.id) } },
                                    onReact = { target -> onToggleLike(post, likedPostIds[post.id], target) },
                                    onCommentClick = {
                                        activeCommentsPost = post
                                        onOpenComments(post)
                                    },
                                    onShareClick = { shareTargetPost = post },
                                    onDeleteClick = { onDeletePost(post.id) },
                                    onChangePrivacy = onChangePrivacy,
                                    onAuthorClick = { onAuthorClick(post.authorId) },
                                    onPhotoClick = { bmp, canDownload -> fullScreenPhotoSource = null; fullScreenPhoto = Triple(bmp, displayName, canDownload) }
                                )
                            }
                        }
                    }
                    "Reels" -> {
                        if (tabReels.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Movie,
                                    title = "No Reels yet",
                                    description = "Short vertical Reels you publish appear here.",
                                    accentColor = CosmicPink
                                )
                            }
                        } else {
                            itemsIndexed(tabReels, key = { _, reel -> "pr_${reel.id.ifBlank { "r" }}" }) { _, reel ->
                                ProfileReelCard(reel = reel, onOpenReels = { onOpenReel(reel.id) })
                            }
                        }
                    }
                    "Photos" -> {
                        if (photoPosts.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Photo,
                                    title = "No photos yet",
                                    description = "Photos you share in posts appear here.",
                                    accentColor = ProfileIndigo
                                )
                            }
                        } else {
                            itemsIndexed(photoPosts, key = { _, post -> "${post.id.ifBlank { "pp" }}" }) { _, post ->
                                val bmp = rememberBase64Bitmap(post.photoUrl, post.photoBase64)
                                TjPhotoImage(
                                    photoUrl = post.photoUrl,
                                    photoBase64 = post.photoBase64,
                                    contentDescription = "Shared photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                        .clickable {
                                            val canDownloadPhoto =
                                                post.authorId == currentUserId || post.allowShare
                                            fullScreenPhotoSource = post.id to post.authorId
                                            if (post.photoUrl.isNotBlank()) {
                                                fullScreenPhotoUrl = post.photoUrl to canDownloadPhoto
                                            } else if (bmp != null) {
                                                fullScreenPhoto = Triple(bmp, displayName, canDownloadPhoto)
                                            }
                                        }
                                )
                            }
                        }
                    }
                    "Videos" -> {
                        if (tabVideos.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Videocam,
                                    title = "No videos yet",
                                    description = "Videos you upload in the Feed appear here.",
                                    accentColor = ProfileIndigo
                                )
                            }
                        } else {
                            itemsIndexed(tabVideos, key = { _, video -> "${video.id.ifBlank { "mv" }}" }) { _, video ->
                                VideoFeedCard(
                                    video = video,
                                    isLiked = video.id in likedVideoIds,
                                    currentReaction = likedVideoIds[video.id],
                                    isOwnVideo = video.authorId == currentUserId,
                                    isActivePlayer = activeInlineVideoId == video.id && fullScreenVideo == null,
                                    authorProfile = profileById[video.authorId] ?: profile,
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
                                    onDeleteClick = {
                                        if (activeInlineVideoId == video.id) {
                                            activeInlineVideoId = null
                                        }
                                        onDeleteVideo(video)
                                    },
                                    onChangePrivacy = onChangePrivacy,
                                    onAuthorClick = { onAuthorClick(video.authorId) }
                                )
                            }
                        }
                    }
                    "Most Shared" -> {
                        profileRepostItems(
                            entries = repostEntries,
                            totalShares = totalShares,
                            ownerName = displayName,
                            onOpenReels = onOpenReel
                        )
                    }
                    else -> {
                        if (savedPosts.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Bookmark,
                                    title = "No saved posts yet",
                                    description = "Tap the bookmark icon on any post in the feed to save it here.",
                                    accentColor = GoldenAmber
                                )
                            }
                        } else {
                            itemsIndexed(savedPosts, key = { _, post -> "sp_${post.id.ifBlank { "s" }}" }) { _, post ->
                                PostCard(
                                    post = post,
                                    isLiked = post.id in likedPostIds,
                                    currentReaction = likedPostIds[post.id],
                                    isOwnPost = post.authorId == currentUserId,
                                    authorProfile = profileById[post.authorId],
                                    isSaved = post.id in savedPostIds,
                                    onSaveClick = onToggleSavePost?.let { cb -> { cb(post.id) } },
                                    onReact = { target -> onToggleLike(post, likedPostIds[post.id], target) },
                                    onCommentClick = {
                                        activeCommentsPost = post
                                        onOpenComments(post)
                                    },
                                    onShareClick = { shareTargetPost = post },
                                    onDeleteClick = { onDeletePost(post.id) },
                                    onChangePrivacy = onChangePrivacy,
                                    onAuthorClick = { onAuthorClick(post.authorId) },
                                    onPhotoClick = { bmp, canDownload -> fullScreenPhotoSource = null; fullScreenPhoto = Triple(bmp, post.authorName, canDownload) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fullScreenPhotoUrl?.let { (url, canDownload) ->
        FullScreenPhotoUrlDialog(
            photoUrl = url,
            title = "Photo by $displayName",
            canDownload = canDownload,
            sourceCollection = "posts",
            sourceId = fullScreenPhotoSource?.first,
            sourceOwnerId = fullScreenPhotoSource?.second,
            onDismiss = { fullScreenPhotoUrl = null; fullScreenPhotoSource = null }
        )
    }

    if (showAvatarPhoto) {
        val ownAvatarUrl = profile?.avatarUrl.orEmpty()
        val ownAvatarBase64 = profile?.avatarBase64.orEmpty()
        if (ownAvatarUrl.isBlank() && avatarBitmap != null) {
            FullScreenPhotoDialog(
                bitmap = avatarBitmap,
                title = displayName,
                downloadBase64 = ownAvatarBase64,
                canDownload = true,
                onDismiss = { showAvatarPhoto = false }
            )
        } else if (ownAvatarUrl.isNotBlank() || ownAvatarBase64.isNotBlank()) {
            FullScreenPhotoUrlDialog(
                photoUrl = ownAvatarUrl,
                photoBase64 = ownAvatarBase64,
                title = displayName,
                canDownload = true,
                onDismiss = { showAvatarPhoto = false }
            )
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = displayName,
            initialHandle = handle,
            initialBio = bio,
            onDismiss = { showEditDialog = false },
            onUseCreatorPhoto = { newName, newHandle, newBio ->
                showEditDialog = false
                onUseCreatorPhoto(newName, newHandle, newBio)
            },
            onSave = { newName, newHandle, newBio, uri, avatarUrl ->
                showEditDialog = false
                onUpdateProfile(newName, newHandle, newBio, uri, avatarUrl)
            }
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
            profiles = allProfiles,
            onDismiss = { shareTargetPost = null },
            onShareToChat = { conv -> onShareToChat(post, conv) },
            onExternalShareDone = { pendingExternalSharePost = post },
            launchExternalShare = launchPostShareChooser
        )
    }

    activeCommentsVideo?.let { video ->
        val latest = myVideos.firstOrNull { it.id == video.id } ?: video
        VideoCommentsBottomSheet(
            video = latest,
            currentUserId = currentUserId,
            commentsState = videoCommentsState,
            profileById = profileById,
            onDismiss = {
                activeCommentsVideo = null
                onCloseVideoComments()
            },
            onAddComment = { text, onResult -> onAddVideoComment(latest, text, onResult) },
            onDeleteComment = { commentId -> onDeleteVideoComment(latest, commentId) },
            onAuthorClick = onAuthorClick,
            onLoadMoreComments = onLoadMoreVideoComments
        )
    }

    shareTargetVideo?.let { video ->
        ShareVideoDialog(
            video = video,
            currentUserId = currentUserId,
            conversations = conversations,
            profiles = allProfiles,
            onDismiss = { shareTargetVideo = null },
            onShareToChat = { conv -> onShareVideoToChat(video, conv) },
            onExternalShareDone = { pendingExternalShareVideo = video },
            launchExternalShare = launchVideoShareChooser
        )
    }

    fullScreenVideo?.let { video ->
        val latest = myVideos.firstOrNull { it.id == video.id } ?: video
        FullScreenVideoPlayerDialog(
            video = latest,
            authorProfile = profileById[latest.authorId] ?: profile,
            isLiked = latest.id in likedVideoIds,
            isOwnVideo = latest.authorId == currentUserId,
            currentReaction = likedVideoIds[latest.id],
            onDismiss = { fullScreenVideo = null },
            onReact = { target -> onToggleVideoLike(latest, likedVideoIds[latest.id], target) },
            onCommentClick = {
                activeCommentsVideo = latest
                onOpenVideoComments(latest)
            },
            onShareClick = { shareTargetVideo = latest },
            onAuthorClick = { onAuthorClick(latest.authorId) }
        )
    }

    fullScreenPhoto?.let { (bmp, owner, canDownload) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = "Photo by $owner",
            canDownload = canDownload,
            sourceCollection = "posts",
            sourceId = fullScreenPhotoSource?.first,
            sourceOwnerId = fullScreenPhotoSource?.second,
            onDismiss = { fullScreenPhoto = null; fullScreenPhotoSource = null }
        )
    }
}

@Composable
fun UserProfileScreen(
    currentUserId: String,
    targetUserId: String,
    targetProfile: PublicProfile?,
    allProfiles: List<PublicProfile>,
    userPosts: List<Post>,
    userVideos: List<VideoPost>,
    conversations: List<Conversation>,
    friendship: Friendship?,
    likedPostIds: Map<String, HeartReaction>,
    commentsState: UiState<List<PostComment>>,
    likedVideoIds: Map<String, HeartReaction>,
    videoCommentsState: UiState<List<VideoComment>>,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onMessageUser: (PublicProfile) -> Unit,
    onVoiceCall: (PublicProfile) -> Unit,
    onVideoCall: (PublicProfile) -> Unit,
    onSendFriendRequest: (PublicProfile) -> Unit,
    onAcceptRequest: (Friendship) -> Unit,
    onRemoveFriendship: (String) -> Unit,
    onToggleBlock: () -> Unit,
    onToggleLike: (Post, HeartReaction?, HeartReaction?) -> Unit,
    onOpenComments: (Post) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (Post, String, (Boolean) -> Unit) -> Unit,
    onShareExternal: (Post) -> Unit,
    onShareToChat: (Post, Conversation) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleVideoLike: (VideoPost, HeartReaction?, HeartReaction?) -> Unit,
    onOpenVideoComments: (VideoPost) -> Unit,
    onCloseVideoComments: () -> Unit,
    onAddVideoComment: (VideoPost, String, (Boolean) -> Unit) -> Unit,
    onDeleteVideoComment: (VideoPost, String) -> Unit,
    onDeletePostComment: (Post, String) -> Unit = { _, _ -> },
    onShareVideoExternal: (VideoPost) -> Unit,
    onShareVideoToChat: (VideoPost, Conversation) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onAuthorClick: (String) -> Unit,
    activeLiveStream: LiveStream? = null,
    isFollowing: Boolean = false,
    onToggleFollow: (() -> Unit)? = null,
    onWatchLive: (String) -> Unit = {},
    onLoadMoreComments: () -> Unit = {},
    onLoadMoreVideoComments: () -> Unit = {},
    userReels: List<ReelItem> = emptyList(),
    onOpenReels: () -> Unit = {},
    onOpenReel: (String) -> Unit = { onOpenReels() },
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    profileHasMore: Boolean = false,
    profileLoadingMore: Boolean = false,
    onLoadMoreProfileContent: () -> Unit = {},
    knownAuthorName: String = "",
    knownAuthorHandle: String = ""
) {
    val strings = LocalAppStrings.current
    if (isBlocked) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = "Blocked",
                subtitle = "🚫 Yeh user blocked hai",
                showBack = true,
                onBack = onBack,
                section = TjUniverseSection.PROFILE
            )
            EmptyStateCard(
                icon = Icons.Filled.Lock,
                title = "User blocked hai",
                description = "Blocked user ki posts, videos, reels aur photos nahi dikhengi. Unblock karna hai to neeche tap karo.",
                accentColor = CosmicPink
            )
            TjGlassButton(
                tone = TjGlassTone.PRIMARY,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onToggleBlock
            ) { Text("Unblock karo") }
        }
        return
    }
    if (targetProfile == null) {
        // Private/friends-only profile (or still loading): never invent a
        // fake "TJ Member" identity with working buttons. Show a locked
        // state; only a friend request / accept stays available.
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = "Private Profile",
                subtitle = "🔒 Yeh profile private hai",
                showBack = true,
                onBack = onBack,
                section = TjUniverseSection.PROFILE
            )
            EmptyStateCard(
                icon = Icons.Filled.Lock,
                title = "Yeh profile private hai",
                description = "Dost banne ke baad hi is member ki profile, posts aur reels dikhengi.",
                accentColor = CosmicPink
            )
            when {
                friendship == null && knownAuthorName.isNotBlank() &&
                    knownAuthorHandle.isNotBlank() -> TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = {
                        onSendFriendRequest(
                            PublicProfile(
                                userId = targetUserId,
                                displayName = knownAuthorName,
                                handle = knownAuthorHandle
                            )
                        )
                    }
                ) { Text("Friend request bhejo") }
                friendship == null -> Text(
                    "Is member ka naam/handle abhi load nahi hua, ya account bilkul private hai — friend request nahi bheji ja sakti.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                friendship.status == "pending" &&
                    friendship.requesterId != currentUserId -> TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = { onAcceptRequest(friendship) }
                ) { Text("Request accept karo") }
                friendship.status == "pending" -> Text(
                    "Request bheji hui hai — jawab ka intezaar hai.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
        return
    }
    val profile = targetProfile
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showRemoveFriendConfirm by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var activeInlineVideoId by remember { mutableStateOf<String?>(null) }
    var fullScreenVideo by remember { mutableStateOf<VideoPost?>(null) }
    var activeCommentsVideo by remember { mutableStateOf<VideoPost?>(null) }
    var shareTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Triple<ImageBitmap, String, Boolean>?>(null) }
    var fullScreenPhotoUrl by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    // Post id to author id for the fullscreen download re-check.
    var fullScreenPhotoSource by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAvatarPhoto by remember { mutableStateOf(false) }
    val avatarBitmap = rememberBase64Bitmap(profile.avatarUrl, profile.avatarBase64)
    // TikTok-style tabs, visibility-filtered like the rules: public
    // for everyone, friends only for an accepted friend, private
    // only for the author (see ProfileContentLogic).
    val isAcceptedFriend = friendship?.status == "accepted" &&
        currentUserId in (friendship?.participantUids ?: emptyList()) &&
        targetUserId in (friendship?.participantUids ?: emptyList())
    val tabPosts = remember(userPosts, currentUserId, isAcceptedFriend) {
        ProfileContentLogic.visiblePosts(userPosts, currentUserId, isAcceptedFriend)
    }
    val tabVideos = remember(userVideos, currentUserId, isAcceptedFriend) {
        ProfileContentLogic.visibleVideos(userVideos, currentUserId, isAcceptedFriend)
    }
    val tabReels = remember(userReels, currentUserId, isAcceptedFriend) {
        ProfileContentLogic.visibleReels(userReels, currentUserId, isAcceptedFriend)
    }
    val photoPosts = remember(tabPosts) { ProfileContentLogic.photoPosts(tabPosts) }
    val repostEntries = remember(tabPosts, tabVideos, tabReels) {
        ProfileContentLogic.repostEntries(tabPosts, tabVideos, tabReels)
    }
    val totalShares = remember(tabPosts, tabVideos, tabReels) {
        ProfileContentLogic.totalShares(tabPosts, tabVideos, tabReels)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = profile.displayName,
            subtitle = if (profile.isReallyOnline()) "Online now" else profile.handle,
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.PROFILE
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        0.95.dp,
                        Brush.verticalGradient(
                            if (isDark) listOf(SpecularWhiteHigh, SkyCyan.copy(alpha = 0.28f), SpecularWhiteLow)
                            else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        )
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_profile_nebula_banner),
                                contentDescription = "Member banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.14f),
                                                (if (isDark) Color(0xFF0E1428) else MaterialTheme.colorScheme.surface).copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 42.dp, start = 20.dp, end = 20.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(94.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    // Blocked user: profile photo is not
                                    // opened/downloaded from here.
                                    .clickable(
                                        enabled = !isBlocked &&
                                            (profile.avatarUrl.isNotBlank() ||
                                                profile.avatarBase64.isNotBlank())
                                    ) { showAvatarPhoto = true }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                UserAvatar(
                                    displayName = profile.displayName,
                                    avatarUrl = profile.avatarUrl,
                                    avatarBase64 = profile.avatarBase64,
                                    size = TjPremiumTokens.AvatarXl,
                                    isOnline = profile.isReallyOnline(),
                                    showVerifiedBadge = profile.verifiedBadge,
                                    ringColors = if (activeLiveStream != null) {
                                        listOf(LiveCrimson, LiveRose, GoldenAmber)
                                    } else {
                                        listOf(EmeraldPrimary, SkyCyan, RoyalPurple)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = profile.handle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (profile.bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (activeLiveStream != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    onClick = { onWatchLive(activeLiveStream.id) },
                                    shape = RoundedCornerShape(50),
                                    color = LiveCrimson,
                                    modifier = Modifier.testTag("user_profile_live_now_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "LIVE now • Tap to Watch",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileStatColumn(label = strings.tabFriends, value = ProfileContentLogic.formatCount(profile.friendsCount), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.posts, value = if (tabPosts.size >= 50 && profileHasMore) "${tabPosts.size}+" else "${tabPosts.size}", modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.tabVideos, value = if (tabVideos.size >= 50 && profileHasMore) "${tabVideos.size}+" else "${tabVideos.size}", modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.openReels, value = if (tabReels.size >= 50 && profileHasMore) "${tabReels.size}+" else "${tabReels.size}", modifier = Modifier.weight(1f))
                            }
                            val userStats = remember(tabPosts, tabVideos, tabReels) {
                                ProfileContentLogic.stats(tabPosts, tabVideos, tabReels)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("user_profile_engagement_stats"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileStatColumn(label = strings.totalLikes, value = ProfileContentLogic.formatCount(userStats.totalLikes), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.totalShares, value = ProfileContentLogic.formatCount(userStats.totalShares), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = "Comments", value = ProfileContentLogic.formatCount(userStats.totalComments), modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            if (targetUserId != currentUserId) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                                        onClick = { onMessageUser(profile) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Message")
                                    }
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                        onClick = {
                                            onVoiceCall(profile)
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Call")
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        TjGlassIconButton(onClick = {
                                            onVideoCall(profile)
                                        }) {
                                            Icon(Icons.Filled.Videocam, contentDescription = "Video call", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    when (friendship?.status) {
                                        "accepted" -> {
                                            TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                onClick = { showRemoveFriendConfirm = true },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Friends (Remove)")
                                            }
                                        }
                                        "pending" -> {
                                            if (friendship.recipientId == currentUserId) {
                                                TjGlassButton(tone = TjGlassTone.PRIMARY,
                                                    onClick = { onAcceptRequest(friendship) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Accept Request")
                                                }
                                            } else {
                                                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                    onClick = { onRemoveFriendship(friendship.id) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Cancel Request")
                                                }
                                            }
                                        }
                                        else -> {
                                            TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                onClick = { onSendFriendRequest(profile) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Add Friend")
                                            }
                                        }
                                    }
                                    TjGlassButton(tone = TjGlassTone.DANGER,
                                        onClick = { if (isBlocked) onToggleBlock() else showBlockConfirm = true },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isBlocked) "Unblock" else "Block")
                                    }
                                }
                                if (onToggleFollow != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TjGlassButton(tone = if (isFollowing) TjGlassTone.NEUTRAL else TjGlassTone.DANGER,
                                        onClick = onToggleFollow,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Text(if (isFollowing) "Following" else "Follow", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                if (showBlockConfirm) {
                    AlertDialog(
                        onDismissRequest = { showBlockConfirm = false },
                        title = { Text("Block ${profile.displayName}?") },
                        text = { Text("They will no longer be able to message or call you, and you will not see their posts. You can unblock them later in Settings.") },
                        confirmButton = {
                            TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                                onClick = {
                                    showBlockConfirm = false
                                    onToggleBlock()
                                }
                            ) {
                                Text("Block", color = CallDeclineRed)
                            }
                        },
                        dismissButton = {
                            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showBlockConfirm = false }) { Text("Cancel") }
                        }
                    )
                }
                if (showRemoveFriendConfirm && friendship != null) {
                    AlertDialog(
                        onDismissRequest = { showRemoveFriendConfirm = false },
                        title = { Text("Remove ${profile.displayName}?") },
                        text = { Text("They will be removed from your friends. You can send a new friend request later.") },
                        confirmButton = {
                            TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                                onClick = {
                                    showRemoveFriendConfirm = false
                                    onRemoveFriendship(friendship.id)
                                }
                            ) {
                                Text("Remove", color = CallDeclineRed)
                            }
                        },
                        dismissButton = {
                            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showRemoveFriendConfirm = false }) { Text("Cancel") }
                        }
                    )
                }
                TjSegmentedTabs(
                    tabs = ProfileContentLogic.USER_PROFILE_TABS,
                    selectedIndex = selectedTab,
                    onSelectTab = { idx ->
                        if (ProfileContentLogic.USER_PROFILE_TABS[idx] != "Videos") {
                            activeInlineVideoId = null
                        }
                        selectedTab = idx
                    },
                    testTags = listOf(
                        "user_profile_tab_videos", "user_profile_tab_reels",
                        "user_profile_tab_reposts", "user_profile_tab_photos",
                        "user_profile_tab_posts"
                    )
                )
            }

            if (profileHasMore && (userPosts.size >= 50 || userVideos.size >= 50 || userReels.size >= 50)) {
                item {
                    TjGlassButton(
                        tone = TjGlassTone.NEUTRAL,
                        onClick = onLoadMoreProfileContent,
                        modifier = Modifier.fillMaxWidth().testTag("user_profile_load_more_button")
                    ) {
                        Text(if (profileLoadingMore) "Loading…" else "Purani posts/videos load karo")
                    }
                }
            }

            when (ProfileContentLogic.USER_PROFILE_TABS[selectedTab]) {
                "Posts" -> {
                if (tabPosts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Person,
                            title = "No posts yet",
                            description = "${profile.displayName} hasn't shared any posts yet."
                        )
                    }
                } else {
                    itemsIndexed(tabPosts, key = { _, post -> "${post.id.ifBlank { "up" }}" }) { _, post ->
                        PostCard(
                            post = post,
                            isLiked = post.id in likedPostIds,
                            currentReaction = likedPostIds[post.id],
                            isOwnPost = post.authorId == currentUserId,
                            authorProfile = profile,
                            onReact = { target -> onToggleLike(post, likedPostIds[post.id], target) },
                            onCommentClick = {
                                activeCommentsPost = post
                                onOpenComments(post)
                            },
                            onShareClick = { shareTargetPost = post },
                            onDeleteClick = { onDeletePost(post.id) },
                            onChangePrivacy = onChangePrivacy,
                            onAuthorClick = { onAuthorClick(post.authorId) },
                            onPhotoClick = { bmp, canDownload -> fullScreenPhotoSource = null; fullScreenPhoto = Triple(bmp, profile.displayName, canDownload) },
                            canDownloadMedia = !isBlocked
                        )
                    }
                }
                }
                "Videos" -> {
                if (tabVideos.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Videocam,
                            title = "No videos yet",
                            description = "${profile.displayName} hasn't uploaded any videos yet."
                        )
                    }
                } else {
                    itemsIndexed(tabVideos, key = { _, video -> "${video.id.ifBlank { "uv" }}" }) { _, video ->
                        VideoFeedCard(
                            video = video,
                            isLiked = video.id in likedVideoIds,
                            currentReaction = likedVideoIds[video.id],
                            isOwnVideo = video.authorId == currentUserId,
                            isActivePlayer = activeInlineVideoId == video.id && fullScreenVideo == null,
                            authorProfile = profile,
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
                            onDeleteClick = {
                                if (activeInlineVideoId == video.id) {
                                    activeInlineVideoId = null
                                }
                                onDeleteVideo(video)
                            },
                            onChangePrivacy = onChangePrivacy,
                            onAuthorClick = { onAuthorClick(video.authorId) },
                            canDownloadMedia = !isBlocked
                        )
                    }
                }
                }
                "Reels" -> {
                    if (tabReels.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Movie,
                                title = "No Reels yet",
                                description = "${profile.displayName} hasn't published any Reels yet.",
                                accentColor = CosmicPink
                            )
                        }
                    } else {
                        itemsIndexed(tabReels, key = { _, reel -> "ur_${reel.id.ifBlank { "r" }}" }) { _, reel ->
                            ProfileReelCard(reel = reel, onOpenReels = { onOpenReel(reel.id) })
                        }
                    }
                }
                "Most Shared" -> {
                    profileRepostItems(
                        entries = repostEntries,
                        totalShares = totalShares,
                        ownerName = profile.displayName,
                        onOpenReels = onOpenReel
                    )
                }
                "Photos" -> {
                    if (photoPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Photo,
                                title = "No photos yet",
                                description = "${profile.displayName} hasn't shared any photos yet.",
                                accentColor = ProfileIndigo
                            )
                        }
                    } else {
                        itemsIndexed(photoPosts, key = { _, post -> "up_${post.id.ifBlank { "p" }}" }) { _, post ->
                            val bmp = rememberBase64Bitmap(post.photoUrl, post.photoBase64)
                            TjPhotoImage(
                                photoUrl = post.photoUrl,
                                photoBase64 = post.photoBase64,
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                    .clickable {
                                        val canDownloadPhoto = !isBlocked &&
                                            (post.authorId == currentUserId || post.allowShare)
                                        fullScreenPhotoSource = post.id to post.authorId
                                        if (post.photoUrl.isNotBlank()) {
                                            fullScreenPhotoUrl = post.photoUrl to canDownloadPhoto
                                        } else if (bmp != null) {
                                            fullScreenPhoto =
                                                Triple(bmp, profile.displayName, canDownloadPhoto)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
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
            profiles = allProfiles,
            onDismiss = { shareTargetPost = null },
            onShareToChat = { conv -> onShareToChat(post, conv) },
            onExternalShareDone = { pendingExternalSharePost = post },
            launchExternalShare = launchPostShareChooser
        )
    }

    activeCommentsVideo?.let { video ->
        val latest = userVideos.firstOrNull { it.id == video.id } ?: video
        VideoCommentsBottomSheet(
            video = latest,
            currentUserId = currentUserId,
            commentsState = videoCommentsState,
            profileById = profileById,
            onDismiss = {
                activeCommentsVideo = null
                onCloseVideoComments()
            },
            onAddComment = { text, onResult -> onAddVideoComment(latest, text, onResult) },
            onDeleteComment = { commentId -> onDeleteVideoComment(latest, commentId) },
            onAuthorClick = onAuthorClick,
            onLoadMoreComments = onLoadMoreVideoComments
        )
    }

    shareTargetVideo?.let { video ->
        ShareVideoDialog(
            video = video,
            currentUserId = currentUserId,
            conversations = conversations,
            profiles = allProfiles,
            onDismiss = { shareTargetVideo = null },
            onShareToChat = { conv -> onShareVideoToChat(video, conv) },
            onExternalShareDone = { pendingExternalShareVideo = video },
            launchExternalShare = launchVideoShareChooser
        )
    }

    fullScreenVideo?.let { video ->
        val latest = userVideos.firstOrNull { it.id == video.id } ?: video
        FullScreenVideoPlayerDialog(
            video = latest,
            authorProfile = profile,
            isLiked = latest.id in likedVideoIds,
            isOwnVideo = latest.authorId == currentUserId,
            currentReaction = likedVideoIds[latest.id],
            onDismiss = { fullScreenVideo = null },
            onReact = { target -> onToggleVideoLike(latest, likedVideoIds[latest.id], target) },
            onCommentClick = {
                activeCommentsVideo = latest
                onOpenVideoComments(latest)
            },
            onShareClick = { shareTargetVideo = latest },
            onAuthorClick = { onAuthorClick(latest.authorId) }
        )
    }

    fullScreenPhoto?.let { (bmp, owner, canDownload) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = "Photo by $owner",
            canDownload = canDownload && !isBlocked,
            sourceCollection = "posts",
            sourceId = fullScreenPhotoSource?.first,
            sourceOwnerId = fullScreenPhotoSource?.second,
            onDismiss = { fullScreenPhoto = null; fullScreenPhotoSource = null }
        )
    }

    fullScreenPhotoUrl?.let { (url, canDownload) ->
        FullScreenPhotoUrlDialog(
            photoUrl = url,
            title = "Photo by ${profile.displayName}",
            canDownload = canDownload && !isBlocked,
            sourceCollection = "posts",
            sourceId = fullScreenPhotoSource?.first,
            sourceOwnerId = fullScreenPhotoSource?.second,
            onDismiss = { fullScreenPhotoUrl = null; fullScreenPhotoSource = null }
        )
    }

    if (showAvatarPhoto && !isBlocked) {
        if (profile.avatarUrl.isBlank() && avatarBitmap != null) {
            FullScreenPhotoDialog(
                bitmap = avatarBitmap,
                title = profile.displayName,
                downloadBase64 = profile.avatarBase64,
                canDownload = !isBlocked,
                onDismiss = { showAvatarPhoto = false }
            )
        } else if (profile.avatarUrl.isNotBlank() || profile.avatarBase64.isNotBlank()) {
            FullScreenPhotoUrlDialog(
                photoUrl = profile.avatarUrl,
                photoBase64 = profile.avatarBase64,
                title = profile.displayName,
                canDownload = !isBlocked,
                onDismiss = { showAvatarPhoto = false }
            )
        }
    }
}

/** One reel row on a profile's Reels tab (own + other member). */
@Composable
private fun ProfileReelCard(reel: ReelItem, onOpenReels: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable { onOpenReels() },
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        border = BorderStroke(1.dp, CosmicPink.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                    .background(Brush.linearGradient(listOf(RoyalPurple, CosmicPink))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = YellowHeartGold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reel.caption.ifBlank { "TJ CHATT Reel" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "🌸 ${reel.likesCount} • 💬 ${reel.commentsCount} • 🔁 ${reel.sharesCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onOpenReels) {
                Text("Watch", color = CosmicPink)
            }
        }
    }
}

/**
 * "Most Shared" tab rows. No repost model exists (share markers are
 * private per-user docs), so this lists the author's most-shared
 * content by the public sharesCount — named honestly, never faked
 * as reposts the author made of other people.
 */
private fun LazyListScope.profileRepostItems(
    entries: List<ProfileContentLogic.RepostEntry>,
    totalShares: Long,
    ownerName: String,
    onOpenReels: (String) -> Unit
) {
    item {
        Text(
            text = "🔁 $totalShares shares • $ownerName ki sab se zyada share hui posts/videos/reels",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
    if (entries.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Filled.Repeat,
                title = "Nothing shared yet",
                description = "Jab log $ownerName ki posts, videos ya reels share karenge, woh yahan dikhengi.",
                accentColor = CosmicPink
            )
        }
    } else {
        itemsIndexed(
            entries,
            key = { _, entry -> "repost_${entry.kind}_${entry.id.ifBlank { "x" }}" }
        ) { _, entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .then(
                        if (entry.kind == ProfileContentLogic.RepostKind.REEL) {
                            Modifier.clickable { onOpenReels(entry.id) }
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                border = BorderStroke(1.dp, CosmicPink.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .background(Brush.linearGradient(listOf(RoyalPurple, CosmicPink))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (entry.kind) {
                                ProfileContentLogic.RepostKind.REEL -> Icons.Filled.Movie
                                ProfileContentLogic.RepostKind.VIDEO -> Icons.Filled.Videocam
                                ProfileContentLogic.RepostKind.POST -> Icons.Filled.Repeat
                            },
                            contentDescription = null,
                            tint = YellowHeartGold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                        Text(
                            text = "🔁 ${entry.sharesCount} • 🌸 ${entry.likesCount} • 💬 ${entry.commentsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        color = if (isDark) Color(0x90101730) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            0.85.dp,
            if (isDark) SpecularWhiteLow else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onUseCreatorPhoto: (String, String, String) -> Unit,
    onSave: (String, String, String, Uri?, String?) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialName) }
    var handle by remember { mutableStateOf(initialHandle) }
    var bio by remember { mutableStateOf(initialBio) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var avatarUploadError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) avatarUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Photo, contentDescription = "Pick avatar")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (avatarUri != null) "New Photo Selected" else "Change Profile Photo")
                }
                Spacer(modifier = Modifier.height(6.dp))
                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = { onUseCreatorPhoto(name, handle, bio) },
                    enabled = name.isNotBlank() && handle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    com.torjanan.tjchatt.ui.components.TjBrandOrb(size = 24.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use TJ Creator Photo")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Handle (@username)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                avatarUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = {
                            val uri = avatarUri
                            if (uri == null) {
                                onSave(name, handle, bio, null, null)
                            } else if (!isUploadingAvatar) {
                                // Cloudinary first; honest error + retry, no base64 fallback.
                                isUploadingAvatar = true
                                avatarUploadError = null
                                scope.launch {
                                    tjUploadPhoto(context, uri).fold(
                                        onSuccess = { avatarUrl ->
                                            isUploadingAvatar = false
                                            onSave(name, handle, bio, uri, avatarUrl)
                                        },
                                        onFailure = { err ->
                                            isUploadingAvatar = false
                                            avatarUploadError =
                                                (err.localizedMessage ?: "Photo upload failed.") +
                                                    " Tap Save to retry."
                                        }
                                    )
                                }
                            }
                        },
                        enabled = name.isNotBlank() && handle.isNotBlank() && !isUploadingAvatar,
                        loading = isUploadingAvatar
                    ) {
                        Text(if (isUploadingAvatar) "Uploading photo..." else "Save")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    email: String?,
    localPrefs: LocalAppPreferences,
    privateAccount: PrivateAccount?,
    allProfiles: List<PublicProfile>,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleTurnRelayOnly: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleBlockUser: (String, List<String>) -> Unit,
    onLogout: () -> Unit,
    accountVisibility: String = ContentVisibility.PUBLIC,
    onAccountVisibilityChange: (String) -> Unit = {},
    onToggleUniverseLiteMode: (Boolean) -> Unit = {},
    onToggleHideLockscreen: (Boolean) -> Unit = {},
    onToggleHideOnline: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var appCheckDiag by remember { mutableStateOf<com.torjanan.tjchatt.core.AppCheckDiagnostic?>(null) }
    var lastCrashReport by remember {
        mutableStateOf(com.torjanan.tjchatt.core.CrashReporter.getLastCrashReport(context))
    }
    var osNotificationsAllowed by remember {
        mutableStateOf(com.torjanan.tjchatt.core.TjNotificationHelper.canPostNotifications(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                osNotificationsAllowed = com.torjanan.tjchatt.core.TjNotificationHelper.canPostNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = strings.headerSettings,
            subtitle = "Account, Theme & Digital Universe",
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.SETTINGS
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                Card(
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        0.9.dp,
                        Brush.verticalGradient(
                            if (isDark) listOf(SpecularWhiteHigh, SpecularWhiteLow)
                            else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        )
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Filled.Person,
                            title = "Account",
                            subtitle = email ?: "Signed in with Google",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = "Privacy & Security",
                            subtitle = "Zero-trust rules & offline persistence active",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Notifications,
                            title = strings.headerNotifications,
                            subtitle = "Calls, messages & friend requests (in-app + background)",
                            checked = localPrefs.notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = "Online status chhupao",
                            subtitle = "Doosron ko online/last-active nahi dikhega",
                            checked = localPrefs.hideOnlineStatus,
                            onCheckedChange = onToggleHideOnline,
                            testTag = "hide_online_switch"
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = "Hide on lock screen",
                            subtitle = "Message name/preview lock screen par nahi dikhega",
                            checked = localPrefs.hideLockscreenPreview,
                            onCheckedChange = onToggleHideLockscreen,
                            testTag = "hide_lockscreen_switch"
                        )
                        if (!osNotificationsAllowed) {
                            HorizontalDivider()
                            SettingsActionRow(
                                icon = Icons.Filled.Notifications,
                                title = "OS Notifications Blocked",
                                subtitle = "Tap to allow TJ CHATT notifications in Android Settings",
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    } else {
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                }
                            )
                        }
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.DarkMode,
                            title = "Appearance (Dark Mode)",
                            subtitle = if (localPrefs.darkMode) "Warm Plum active" else "Creamy Light active",
                            checked = localPrefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            testTag = "dark_mode_switch"
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Explore,
                            title = "3D Universe Eco Mode (2D)",
                            subtitle = if (localPrefs.universeLiteMode) "Lightweight 2D battery saver enabled" else "Interactive 3D orbital canvas active",
                            checked = localPrefs.universeLiteMode,
                            onCheckedChange = onToggleUniverseLiteMode,
                            testTag = "universe_eco_mode_switch"
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Language,
                            title = strings.language,
                            subtitle = localPrefs.language,
                            onClick = { showLanguageDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Block,
                            title = "Blocked Users",
                            subtitle = "${privateAccount?.blockedUserIds?.size ?: 0} blocked",
                            onClick = { showBlockedDialog = true }
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.WifiTethering,
                            title = "TURN Relay-Only Test Mode",
                            subtitle = if (com.torjanan.tjchatt.call.TurnCredentialProvider.isTurnEndpointConfigured()) {
                                "Force WebRTC calls through TURN relay only"
                            } else {
                                "TURN endpoint not configured yet (STUN active)"
                            },
                            checked = localPrefs.turnRelayOnlyTest,
                            onCheckedChange = onToggleTurnRelayOnly,
                            testTag = "turn_relay_only_switch"
                        )
                        if (com.torjanan.tjchatt.BuildConfig.DEBUG) {
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.BugReport,
                            title = "App Check & Call Diagnostics",
                            subtitle = if (lastCrashReport.isNullOrBlank()) {
                                "Verify TURN, App Check & device crash logs"
                            } else {
                                "Previous crash log saved • Tap to view or copy"
                            },
                            onClick = {
                                lastCrashReport = com.torjanan.tjchatt.core.CrashReporter.getLastCrashReport(context)
                                showDiagnosticsDialog = true
                                scope.launch {
                                    appCheckDiag = com.torjanan.tjchatt.core.diagnoseAppCheck(context, forceRefresh = false)
                                }
                            }
                        )
                        }
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = strings.privacyPolicy,
                            subtitle = strings.termsOfUse,
                            onClick = { showPolicyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = "Help & Sync",
                            subtitle = "Multi-device cloud sync & offline queue",
                            onClick = { showAboutDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Info,
                            title = "About TJ CHATT",
                            subtitle = "Version ${com.torjanan.tjchatt.BuildConfig.VERSION_NAME} • By TOR JANAN",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                TjGlassButton(tone = TjGlassTone.DANGER,
                    onClick = { showLogoutConfirm = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.logout, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logout) },
            text = { Text("You will need to sign in again to use TJ CHATT on this device.") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text(strings.logout, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showLogoutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "Urdu", "Pashto", "Arabic", "Spanish")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.selectLanguage) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = localPrefs.language == lang,
                                onClick = {
                                    onChangeLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang)
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showBlockedDialog) {
        val blockedIds = privateAccount?.blockedUserIds.orEmpty()
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text("Blocked Users") },
            text = {
                if (blockedIds.isEmpty()) {
                    Text("You haven't blocked anyone. You can block someone from their profile or post menu.")
                } else {
                    Column {
                        blockedIds.forEach { uid ->
                            val user = allProfiles.firstOrNull { it.userId == uid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(user?.displayName ?: uid)
                                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { onToggleBlockUser(uid, blockedIds) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showBlockedDialog = false }) { Text("Done") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Security") },
            text = {
                Column {
                    VisibilityPicker(
                        visibility = ContentVisibility.normalize(accountVisibility),
                        onVisibilityChange = onAccountVisibilityChange,
                        label = "Account privacy"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Ye setting tumhari profile aur nayi post / photo / video / reel / story / LIVE ka default hai. " +
                            "Purani content ki privacy is se nahi badlegi. Private account search mein nahi ayega aur nayi friend request bhi nahi le sakega. " +
                            "Your account is secured via Google Sign-In and Firebase App Check."
                    )
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "TJ CHATT tumhara data sirf app chalane ke liye istemal karta hai: " +
                            "Google sign-in, profile, posts, chat, calls, LIVE aur notifications. " +
                            "Private/friends content sirf unhi logon ko dikhta hai jin ko tum ijazat do. " +
                            "Don't-share lock wali cheez doosre download/share nahi kar sakte. " +
                            "TJ AI ko bheja gaya text/image jawab banane ke liye AI service ko jata hai; " +
                            "password, CNIC ya bank detail TJ AI ko mat bhejo. " +
                            "Coins/gifts sirf app ke andar score hain, cash ka koi promise nahi.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(strings.termsOfUse, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Doosron ko tang karna, fake account, spam, ghalat/abusive content aur " +
                            "kisi ki private cheez baghair ijazat share karna mana hai. " +
                            "Aisa content report/block/delete ho sakta hai. " +
                            "Apna account aur phone apni zimmedari hai; password kisi ko mat do.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Sawal ya masla ho to app ke andar Feedback se bhejo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showPolicyDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showDiagnosticsDialog && com.torjanan.tjchatt.BuildConfig.DEBUG) {
        val turnConfigured = com.torjanan.tjchatt.call.TurnCredentialProvider.isTurnEndpointConfigured()
        val diag = appCheckDiag
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Network & Crash Diagnostics") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (turnConfigured) {
                            "• WebRTC TURN Broker: Configured"
                        } else {
                            "• WebRTC TURN Broker: NOT CONFIGURED (using STUN only). Deploy backend/turn-token-service and set TURN_CREDENTIALS_ENDPOINT in Secrets/.env."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• TURN Relay-Only Test Mode: ${if (localPrefs.turnRelayOnlyTest) "ENABLED (RELAY)" else "OFF (ALL)"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (diag == null) {
                            "• Firebase App Check: Checking..."
                        } else {
                            "• Firebase App Check (${diag.providerName}): ${diag.statusMessage}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (diag != null) {
                        Text(
                            text = "• Firebase Project: ${diag.firebaseProjectId}\n• Android App ID: ${diag.firebaseAppId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!diag?.debugTokenUuid.isNullOrBlank()) {
                        Text(
                            text = "Debug Token UUID: ${diag?.debugTokenUuid}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "• Last Recorded Crash:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = lastCrashReport ?: "No crashes recorded on this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lastCrashReport == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = {
                            scope.launch {
                                appCheckDiag = com.torjanan.tjchatt.core.diagnoseAppCheck(context, forceRefresh = true)
                            }
                        }
                    ) { Text("Verify") }
                    if (!lastCrashReport.isNullOrBlank()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                try {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("TJ CHATT Crash Log", lastCrashReport)
                                    )
                                    android.widget.Toast.makeText(context, "Crash log copied", android.widget.Toast.LENGTH_SHORT).show()
                                } catch (_: Throwable) {
                                }
                            }
                        ) { Text("Copy Crash") }
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                com.torjanan.tjchatt.core.CrashReporter.clearLastCrashReport(context)
                                lastCrashReport = null
                            }
                        ) { Text("Clear Log") }
                    } else if (!diag?.debugTokenUuid.isNullOrBlank()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                try {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("App Check Debug Token", diag?.debugTokenUuid)
                                    )
                                    android.widget.Toast.makeText(context, "Debug token copied", android.widget.Toast.LENGTH_SHORT).show()
                                } catch (_: Throwable) {
                                }
                            }
                        ) { Text("Copy Token") }
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDiagnosticsDialog = false }) { Text("Close") }
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("TJ CHATT by TOR JANAN") },
            text = {
                Text(
                    "Connect • Chat • Share\n\n" +
                        "• Offline-first persistent Firestore cache queues messages and posts even without internet.\n" +
                        "• Real-time multi-device sync for chats, group conversations, voice notes, calls, newsfeed, and stories.\n" +
                        "• Built-in TJ AI Assistant powered by Gemini."
                )
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(TjPremiumTokens.IconMd)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(TjPremiumTokens.IconMd)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

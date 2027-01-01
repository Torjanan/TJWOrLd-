package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjLengthCounter
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.data.model.ProfileSearchKeys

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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.key
import com.torjanan.tjchatt.ui.components.tjCoralGridTile
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.AppStrings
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
import com.torjanan.tjchatt.ui.theme.TjScene90101730
import com.torjanan.tjchatt.ui.theme.TjSceneFF0E1428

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
    favouriteVideos: List<VideoPost> = emptyList(),
    favouriteReels: List<ReelItem> = emptyList(),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Profile))
    ) {
        EmeraldHeaderBar(
            title = strings.headerProfile,
            subtitle = strings.profileSubtitle,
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
                            .padding(TjPremiumTokens.SpaceMd),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                        border = BorderStroke(
                            0.95.dp,
                            Brush.verticalGradient(
                                if (isDark) listOf(SpecularWhiteHigh, SunsetCoral.copy(alpha = 0.45f), TjGold.copy(alpha = 0.30f), SpecularWhiteLow)
                                else listOf(SunsetCoral.copy(alpha = 0.65f), TjGold.copy(alpha = 0.45f), SunsetCoralSoft)
                            )
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) UniverseGlassDark else SunsetCoralSoft.copy(alpha = 0.55f)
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
                                    contentDescription = strings.profileBannerDesc,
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
                                                    (if (isDark) TjSceneFF0E1428 else SunsetCoralSoft).copy(alpha = 0.88f)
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
                                        .padding(TjPremiumTokens.SpaceXs),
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
                                            listOf(SunsetCoral, TjGold, SunsetCoralDeep)
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = strings.activeMemberDesc,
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
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = "$userEmail • ID ${currentUserId.take(6)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                                        )
                                    }
                                }
                                if (bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(TjPremiumTokens.ScreenPadding))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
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
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Row(
                                    modifier = Modifier.fillMaxWidth().testTag("profile_engagement_stats"),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                ) {
                                    ProfileStatColumn(label = strings.totalLikes, value = ProfileContentLogic.formatCount(ownStats.totalLikes), modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.totalShares, value = ProfileContentLogic.formatCount(ownStats.totalShares), modifier = Modifier.weight(1f))
                                    ProfileStatColumn(label = strings.comments, value = ProfileContentLogic.formatCount(ownStats.totalComments), modifier = Modifier.weight(1f))
                                }
                                if (activeLiveStream != null) {
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                    Surface(
                                        onClick = { onWatchLive(activeLiveStream.id) },
                                        shape = RoundedCornerShape(50),
                                        color = LiveCrimson,
                                        modifier = Modifier.testTag("profile_live_now_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                            Text(
                                                text = strings.liveTapReturn,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(TjPremiumTokens.ScreenPadding))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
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
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                        activeColor = SunsetCoralDeep,
                        testTags = listOf(
                            "profile_tab_videos", "profile_tab_reels",
                            "profile_tab_reposts", "profile_tab_photos",
                            "profile_tab_posts", "profile_tab_favourites"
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
                            Text(if (profileLoadingMore) strings.loadingLabel else strings.loadOlder)
                        }
                    }
                }

                when (ProfileContentLogic.OWN_PROFILE_TABS[selectedTab]) {
                    "Posts" -> {
                        if (tabPosts.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Person,
                                    title = strings.noPostsYet,
                                    description = strings.ownPostsAppearHere,
                                    accentColor = SunsetCoralDeep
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
                                    onPhotoClick = { bmp, canDownload -> fullScreenPhotoSource = null; fullScreenPhoto = Triple(bmp, displayName, canDownload) },
                                    colour = TjScreenColours.Post
                                )
                            }
                        }
                    }
                    "Reels" -> {
                        if (tabReels.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Movie,
                                    title = strings.noReelsYet,
                                    description = strings.ownReelsAppearHere,
                                    accentColor = SunsetCoralDeep
                                )
                            }
                        } else {
                            items(tabReels.chunked(2), key = { row -> "pr_row_" + row.first().id }) { rowReels ->
                                Row(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm)) {
                                    rowReels.forEach { reel ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            ProfileReelCard(reel = reel, onOpenReels = { onOpenReel(reel.id) })
                                        }
                                    }
                                    if (rowReels.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    "Photos" -> {
                        if (photoPosts.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Photo,
                                    title = strings.noPhotosYet,
                                    description = strings.ownPhotosAppearHere,
                                    accentColor = SunsetCoralDeep
                                )
                            }
                        } else {
                            items(photoPosts.chunked(3), key = { row -> "pp_row_" + row.first().id }) { rowPosts ->
                                // Design 15 grid: 3-col sunset coral photo tiles.
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = TjPremiumTokens.SpaceMd,
                                        vertical = TjPremiumTokens.SpaceXs
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
                                ) {
                                    rowPosts.forEach { post ->
                                        key(post.id) {
                                            val bmp = rememberBase64Bitmap(post.photoUrl, post.photoBase64)
                                            TjPhotoImage(
                                                photoUrl = post.photoUrl,
                                                photoBase64 = post.photoBase64,
                                                contentDescription = strings.sharedPhotoDesc,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                                    .tjCoralGridTile()
                                                    .clickable {
                                                        val canDownloadPhoto = post.authorId == currentUserId || post.allowShare
                                                        fullScreenPhotoSource = post.id to post.authorId
                                                        if (post.photoUrl.isNotBlank()) {
                                                            fullScreenPhotoUrl = post.photoUrl to canDownloadPhoto
                                                        } else if (bmp != null) {
                                                            fullScreenPhoto =
                                                                Triple(bmp, displayName, canDownloadPhoto)
                                                        }
                                                    }
                                            )
                                        }
                                    }
                                    repeat(3 - rowPosts.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    "Videos" -> {
                        if (tabVideos.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Videocam,
                                    title = strings.noVideosYet,
                                    description = strings.ownVideosAppearHere,
                                    accentColor = SunsetCoralDeep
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
                                    onAuthorClick = { onAuthorClick(video.authorId) },
                                    isFavourite = "video:${video.id}" in savedPostIds,
                                    onFavouriteClick = onToggleSavePost?.let { cb -> { cb("video:${video.id}") } }
                                )
                            }
                        }
                    }
                    "Most Shared" -> {
                        profileRepostItems(
                            entries = repostEntries,
                            totalShares = totalShares,
                            ownerName = displayName,
                            onOpenReels = onOpenReel,
                            nothingSharedTitle = strings.nothingSharedYet,
                            strings = strings
                        )
                    }
                    else -> {
                        if (savedPosts.isEmpty() && favouriteVideos.isEmpty() && favouriteReels.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Star,
                                    title = strings.noFavouritesYet,
                                    description = strings.favouritesHint,
                                    accentColor = GoldenAmber
                                )
                            }
                        }
                        itemsIndexed(favouriteReels, key = { _, reel -> "fr_${reel.id}" }) { _, reel ->
                            ProfileReelCard(reel = reel, onOpenReels = { onOpenReel(reel.id) })
                        }
                        itemsIndexed(favouriteVideos, key = { _, video -> "fv_${video.id}" }) { _, video ->
                            VideoFeedCard(
                                video = video,
                                isLiked = video.id in likedVideoIds,
                                currentReaction = likedVideoIds[video.id],
                                isOwnVideo = video.authorId == currentUserId,
                                isActivePlayer = activeInlineVideoId == video.id && fullScreenVideo == null,
                                authorProfile = profileById[video.authorId],
                                onPlayInline = { activeInlineVideoId = video.id },
                                onOpenFullScreen = { activeInlineVideoId = null; fullScreenVideo = video },
                                onReact = { target -> onToggleVideoLike(video, likedVideoIds[video.id], target) },
                                onCommentClick = { activeCommentsVideo = video; onOpenVideoComments(video) },
                                onShareClick = { shareTargetVideo = video },
                                onDeleteClick = { onDeleteVideo(video) },
                                onChangePrivacy = onChangePrivacy,
                                onAuthorClick = { onAuthorClick(video.authorId) },
                                isFavourite = true,
                                onFavouriteClick = onToggleSavePost?.let { cb -> { cb("video:${video.id}") } }
                            )
                        }
                        if (savedPosts.isNotEmpty()) {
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
                                    onPhotoClick = { bmp, canDownload -> fullScreenPhotoSource = null; fullScreenPhoto = Triple(bmp, post.authorName, canDownload) },
                                    colour = TjScreenColours.Post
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
            title = strings.photoBy.format(displayName),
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
            title = strings.photoBy.format(owner),
            canDownload = canDownload,
            sourceCollection = "posts",
            sourceId = fullScreenPhotoSource?.first,
            sourceOwnerId = fullScreenPhotoSource?.second,
            onDismiss = { fullScreenPhoto = null; fullScreenPhotoSource = null }
        )
    }
}

/** One reel row on a profile's Reels tab (own + other member). */
@Composable
internal fun ProfileReelCard(reel: ReelItem, onOpenReels: () -> Unit) {
    val strings = LocalAppStrings.current
    // Design 15 grid tile: sunset coral glass, gold kinari.
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs)
            .tjCoralGridTile()
            .clickable { onOpenReels() },
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        colors = CardDefaults.cardColors(
            containerColor = SunsetCoralSoft.copy(alpha = 0.65f)
        )
    ) {
        Column(modifier = Modifier.padding(TjPremiumTokens.SpaceSm)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                    .background(
                        Brush.linearGradient(
                            listOf(SunsetCoral, SunsetCoralDeep, TjGold)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
            Text(
                text = reel.caption.ifBlank { strings.tjChattReelFallback },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SunsetCoralInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "🌸 ${reel.likesCount} • 💬 ${reel.commentsCount} • 🔁 ${reel.sharesCount}",
                style = MaterialTheme.typography.labelSmall,
                color = SunsetCoralDeep,
                maxLines = 1
            )
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onOpenReels) {
                Text(strings.watch, color = SunsetCoralDeep)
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
internal fun LazyListScope.profileRepostItems(
    entries: List<ProfileContentLogic.RepostEntry>,
    totalShares: Long,
    ownerName: String,
    onOpenReels: (String) -> Unit,
    nothingSharedTitle: String,
    strings: AppStrings
) {
    item {
        Text(
            text = strings.mostSharedSubtitle.format(totalShares, ownerName),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
        )
    }
    if (entries.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Filled.Repeat,
                title = nothingSharedTitle,
                description = strings.mostSharedEmptyDesc.format(ownerName),
                accentColor = SunsetCoralDeep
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
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                    .then(
                        if (entry.kind == ProfileContentLogic.RepostKind.REEL) {
                            Modifier.clickable { onOpenReels(entry.id) }
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                border = BorderStroke(1.dp, SunsetCoral.copy(alpha = 0.55f)),
                colors = CardDefaults.cardColors(
                    containerColor = SunsetCoralSoft.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .background(Brush.linearGradient(listOf(SunsetCoral, SunsetCoralDeep))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (entry.kind) {
                                ProfileContentLogic.RepostKind.REEL -> Icons.Filled.Movie
                                ProfileContentLogic.RepostKind.VIDEO -> Icons.Filled.Videocam
                                ProfileContentLogic.RepostKind.POST -> Icons.Filled.Repeat
                            },
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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
internal fun ProfileStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        color = if (isDark) TjScene90101730 else SunsetCoralSoft.copy(alpha = 0.75f),
        border = BorderStroke(
            0.85.dp,
            if (isDark) SunsetCoral.copy(alpha = 0.45f) else SunsetCoral.copy(alpha = 0.55f)
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDark) SunsetCoralSoft else SunsetCoralInk
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) SunsetCoralSoft.copy(alpha = 0.8f) else SunsetCoralDeep
            )
        }
    }
}

@Composable
internal fun EditProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onUseCreatorPhoto: (String, String, String) -> Unit,
    onSave: (String, String, String, Uri?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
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
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
        ) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                // VVIP branding: signature rose-gold accent + TJ line.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusPill))
                        .background(Brush.horizontalGradient(listOf(SunsetCoral, SunsetCoralDeep)))
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Text(strings.editProfileLabel, style = MaterialTheme.typography.titleLarge)
                Text(
                    "TJ CHATT 🌸 apni pehchan, apna style",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Photo, contentDescription = strings.pickAvatarDesc)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(if (avatarUri != null) strings.newPhotoSelected else strings.changeProfilePhoto)
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                // Orphan-photo lock: naam 1-60, handle @+1-31 (kul 32),
                // bio <=220 (rules/repo) — pehle check, photo baad mein.
                val profileValid = name.trim().length in 1..60 &&
                    ProfileSearchKeys.normalizeHandle(handle) != null &&
                    bio.trim().length <= 220
                // Reserved official/support identity bhi photo upload
                // se pehle rukti hai; unchanged identity kabhi flag nahi.
                val reservedIdentity =
                    (name.trim() != initialName.trim() &&
                        ProfileSearchKeys.isReservedDisplayName(name)) ||
                        (handle.trim().lowercase() != initialHandle.trim().lowercase() &&
                            ProfileSearchKeys.isReservedHandle(handle))
                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = { if (profileValid && !reservedIdentity) onUseCreatorPhoto(name, handle, bio) },
                    enabled = profileValid && !reservedIdentity,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    com.torjanan.tjchatt.ui.components.TjBrandOrb(size = 24.dp)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.useCreatorPhoto)
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.displayNameLabel) },
                    isError = name.trim().length !in 1..60,
                    supportingText = { TjLengthCounter(name.trim().length, 60) },
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text(strings.authHandle) },
                    isError = ProfileSearchKeys.normalizeHandle(handle) == null,
                    supportingText = { TjLengthCounter(handle.trim().length, 32) },
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                if (reservedIdentity) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.reservedNameWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(strings.bioLabel) },
                    isError = bio.trim().length > 220,
                    supportingText = { TjLengthCounter(bio.trim().length, 220) },
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                avatarUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = {
                            if (!profileValid || reservedIdentity) return@TjGlassButton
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
                        enabled = profileValid && !isUploadingAvatar && !reservedIdentity,
                        loading = isUploadingAvatar
                    ) {
                        Text(if (isUploadingAvatar) strings.uploadingPhoto else strings.save)
                    }
                }
            }
        }
    }
}


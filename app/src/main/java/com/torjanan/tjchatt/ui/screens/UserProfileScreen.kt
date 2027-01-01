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
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Flag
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
import com.torjanan.tjchatt.ui.theme.TjSceneFF0E1428

@OptIn(ExperimentalMaterial3Api::class)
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
    savedPostIds: Set<String> = emptySet(),
    onToggleSavePost: ((String) -> Unit)? = null,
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
    BackHandler { onBack() }
    if (isBlocked) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = strings.profileBlockedTitle,
                subtitle = strings.headerProfile,
                showBack = true,
                onBack = onBack,
                section = TjUniverseSection.PROFILE
            )
            EmptyStateCard(
                icon = Icons.Filled.Lock,
                title = strings.profileBlockedTitle,
                description = strings.profileBlockedBody,
                accentColor = SunsetCoralDeep
            )
            TjGlassButton(
                tone = TjGlassTone.PRIMARY,
                modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding),
                onClick = onToggleBlock
            ) { Text(strings.unblock) }
        }
        return
    }
    if (targetProfile == null) {
        // Private/friends-only profile (or still loading): never invent a
        // fake "TJ Member" identity with working buttons. Show a locked
        // state; only a friend request / accept stays available.
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = strings.privateProfileTitle,
                subtitle = strings.headerProfile,
                showBack = true,
                onBack = onBack,
                section = TjUniverseSection.PROFILE
            )
            EmptyStateCard(
                icon = Icons.Filled.Lock,
                title = strings.privateProfileTitle,
                description = strings.privateProfileBody,
                accentColor = SunsetCoralDeep
            )
            when {
                friendship == null && knownAuthorName.isNotBlank() &&
                    knownAuthorHandle.isNotBlank() -> TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding),
                    onClick = {
                        onSendFriendRequest(
                            PublicProfile(
                                userId = targetUserId,
                                displayName = knownAuthorName,
                                handle = knownAuthorHandle
                            )
                        )
                    }
                ) { Text(strings.sendFriendRequest) }
                friendship == null -> Text(
                    "Is member ka naam/handle abhi load nahi hua, ya account bilkul private hai — friend request nahi bheji ja sakti.",
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding)
                )
                friendship.status == "pending" &&
                    friendship.requesterId != currentUserId -> TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding),
                    onClick = { onAcceptRequest(friendship) }
                ) { Text(strings.acceptRequestLabel) }
                friendship.status == "pending" -> Text(
                    strings.requestPendingBody,
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Profile))
    ) {
        EmeraldHeaderBar(
            title = profile.displayName,
            subtitle = if (profile.isReallyOnline()) strings.onlineNow else profile.handle,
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
                                .height(106.dp)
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
                                    // Blocked user: profile photo is not
                                    // opened/downloaded from here.
                                    .clickable(
                                        enabled = !isBlocked &&
                                            (profile.avatarUrl.isNotBlank() ||
                                                profile.avatarBase64.isNotBlank())
                                    ) { showAvatarPhoto = true }
                                    .padding(TjPremiumTokens.SpaceXs),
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
                                        listOf(SunsetCoral, TjGold, SunsetCoralDeep)
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = profile.handle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (profile.bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (activeLiveStream != null) {
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Surface(
                                    onClick = { onWatchLive(activeLiveStream.id) },
                                    shape = RoundedCornerShape(50),
                                    color = LiveCrimson,
                                    modifier = Modifier.testTag("user_profile_live_now_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(
                                            text = strings.liveTapWatch,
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
                                ProfileStatColumn(label = strings.tabFriends, value = ProfileContentLogic.formatCount(profile.friendsCount), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.posts, value = if (tabPosts.size >= 50 && profileHasMore) "${tabPosts.size}+" else "${tabPosts.size}", modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.tabVideos, value = if (tabVideos.size >= 50 && profileHasMore) "${tabVideos.size}+" else "${tabVideos.size}", modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.openReels, value = if (tabReels.size >= 50 && profileHasMore) "${tabReels.size}+" else "${tabReels.size}", modifier = Modifier.weight(1f))
                            }
                            val userStats = remember(tabPosts, tabVideos, tabReels) {
                                ProfileContentLogic.stats(tabPosts, tabVideos, tabReels)
                            }
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("user_profile_engagement_stats"),
                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                            ) {
                                ProfileStatColumn(label = strings.totalLikes, value = ProfileContentLogic.formatCount(userStats.totalLikes), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.totalShares, value = ProfileContentLogic.formatCount(userStats.totalShares), modifier = Modifier.weight(1f))
                                ProfileStatColumn(label = strings.comments, value = ProfileContentLogic.formatCount(userStats.totalComments), modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(TjPremiumTokens.ScreenPadding))
                            if (targetUserId != currentUserId) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                ) {
                                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                                        onClick = { onMessageUser(profile) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Text(strings.message)
                                    }
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                        onClick = {
                                            onVoiceCall(profile)
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Text(strings.tabCalls)
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        TjGlassIconButton(onClick = {
                                            onVideoCall(profile)
                                        }) {
                                            Icon(Icons.Filled.Videocam, contentDescription = strings.videoCall, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                ) {
                                    when (friendship?.status) {
                                        "accepted" -> {
                                            TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                onClick = { showRemoveFriendConfirm = true },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                Text(strings.friendsRemoveLabel)
                                            }
                                        }
                                        "pending" -> {
                                            if (friendship.recipientId == currentUserId) {
                                                TjGlassButton(tone = TjGlassTone.PRIMARY,
                                                    onClick = { onAcceptRequest(friendship) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.acceptRequestLabel)
                                                }
                                            } else {
                                                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                    onClick = { onRemoveFriendship(friendship.id) },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.cancelRequestLabel)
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
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                Text(strings.addFriend)
                                            }
                                        }
                                    }
                                    TjGlassButton(tone = TjGlassTone.DANGER,
                                        onClick = { if (isBlocked) onToggleBlock() else showBlockConfirm = true },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(if (isBlocked) strings.unblock else strings.block)
                                    }
                                    TjGlassButton(tone = TjGlassTone.ORANGE,
                                        onClick = {
                                            com.torjanan.tjchatt.ui.components.ReportLauncher.request(
                                                com.torjanan.tjchatt.data.repository.ReportTarget(
                                                    targetType = "user",
                                                    targetId = profile.userId,
                                                    reportedUserId = profile.userId,
                                                    label = profile.displayName
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("user_profile_report_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Flag,
                                            contentDescription = null,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(strings.report)
                                    }
                                }
                                if (onToggleFollow != null) {
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                    TjGlassButton(tone = if (isFollowing) TjGlassTone.NEUTRAL else TjGlassTone.DANGER,
                                        onClick = onToggleFollow,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Text(if (isFollowing) strings.followingLabel else strings.followLabel, fontWeight = FontWeight.Bold)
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
                        title = { Text(strings.blockNameQuestion.replace("%s", profile.displayName)) },
                        text = { Text(strings.blockConfirmBody) },
                        confirmButton = {
                            TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                                onClick = {
                                    showBlockConfirm = false
                                    onToggleBlock()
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
                if (showRemoveFriendConfirm && friendship != null) {
                    AlertDialog(
                        onDismissRequest = { showRemoveFriendConfirm = false },
                        title = { Text(strings.removeNameQuestion.replace("%s", profile.displayName)) },
                        text = { Text(strings.removeFriendBody) },
                        confirmButton = {
                            TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                                onClick = {
                                    showRemoveFriendConfirm = false
                                    onRemoveFriendship(friendship.id)
                                }
                            ) {
                                Text(strings.remove, color = CallDeclineRed)
                            }
                        },
                        dismissButton = {
                            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showRemoveFriendConfirm = false }) { Text(strings.cancel) }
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
                        Text(if (profileLoadingMore) strings.loadingLabel else strings.loadOlder)
                    }
                }
            }

            when (ProfileContentLogic.USER_PROFILE_TABS[selectedTab]) {
                "Posts" -> {
                if (tabPosts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Person,
                            title = strings.noPostsYet,
                            description = strings.userNoPostsDesc.format(profile.displayName)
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
                            canDownloadMedia = !isBlocked,
                            isSaved = post.id in savedPostIds,
                            onSaveClick = onToggleSavePost?.let { toggle -> { toggle(post.id) } },
                            colour = TjScreenColours.Post
                        )
                    }
                }
                }
                "Videos" -> {
                if (tabVideos.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Videocam,
                            title = strings.noVideosYet,
                            description = strings.userNoVideosDesc.format(profile.displayName)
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
                            canDownloadMedia = !isBlocked,
                            isFavourite = "video:${video.id}" in savedPostIds,
                            onFavouriteClick = onToggleSavePost?.let { toggle -> { toggle("video:${video.id}") } }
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
                                description = strings.userNoReelsDesc.format(profile.displayName),
                                accentColor = SunsetCoralDeep
                            )
                        }
                    } else {
                        items(tabReels.chunked(2), key = { row -> "ur_row_" + row.first().id }) { rowReels ->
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
                "Most Shared" -> {
                    profileRepostItems(
                        entries = repostEntries,
                        totalShares = totalShares,
                        ownerName = profile.displayName,
                        onOpenReels = onOpenReel,
                        nothingSharedTitle = strings.nothingSharedYet,
                        strings = strings
                    )
                }
                "Photos" -> {
                    if (photoPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Photo,
                                title = strings.noPhotosYet,
                                description = strings.userNoPhotosDesc.format(profile.displayName),
                                accentColor = SunsetCoralDeep
                            )
                        }
                    } else {
                        items(photoPosts.chunked(3), key = { row -> "up_row_" + row.first().id }) { rowPosts ->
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
                                                    val canDownloadPhoto = !isBlocked && (post.authorId == currentUserId || post.allowShare)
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
                                repeat(3 - rowPosts.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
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
            title = strings.photoBy.format(owner),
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
            title = strings.photoBy.format(profile.displayName),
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


package com.torjanan.tjchatt.ui.screens
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.ContentSearchTokens
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjAccentBar
import com.torjanan.tjchatt.ui.components.TjFloatingPanel
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatBand

private fun matchesPersonQuery(profile: PublicProfile, rawQuery: String): Boolean {
    val clean = rawQuery.trim().lowercase().removePrefix("@")
    if (clean.isEmpty()) return true
    val normalized = if ("@" in clean) clean.substringBefore("@") else clean
    val tokens = normalized.split(Regex("\\s+")).filter { it.isNotBlank() }
    val haystack = listOf(
        profile.displayName,
        profile.handle,
        profile.handle.removePrefix("@"),
        profile.bio,
        profile.userId
    ).joinToString(" ").lowercase()
    return tokens.all { token -> haystack.contains(token) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    currentUserId: String,
    myProfile: PublicProfile?,
    profilesState: UiState<List<PublicProfile>>,
    profiles: List<PublicProfile>,
    posts: List<Post>,
    videos: List<VideoPost>,
    conversations: List<Conversation>,
    friendships: List<Friendship>,
    likedPostIds: Map<String, HeartReaction>,
    commentsState: UiState<List<PostComment>>,
    likedVideoIds: Map<String, HeartReaction>,
    videoCommentsState: UiState<List<VideoComment>>,
    isRefreshingDirectory: Boolean,
    onRefreshDirectory: () -> Unit,
    onBack: () -> Unit,
    onAddFriend: (PublicProfile) -> Unit,
    onAcceptRequest: (Friendship) -> Unit,
    onRemoveFriendship: (String) -> Unit,
    onMessageUser: (PublicProfile) -> Unit,
    onOpenGroup: (String) -> Unit,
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
    onBlockUser: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    savedPostIds: Set<String> = emptySet(),
    onToggleSavePost: ((String) -> Unit)? = null,
    onQueryChange: (String) -> Unit = {},
    onLoadMoreComments: () -> Unit = {},
    onLoadMoreVideoComments: () -> Unit = {},
    onLoadMoreProfiles: () -> Unit = {},
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    reels: List<com.torjanan.tjchatt.data.model.ReelItem> = emptyList(),
    onOpenReel: (String) -> Unit = {},
    // Server-side public search hits (old content beyond loaded
    // pages); merged with local matches below, de-duplicated.
    serverPosts: List<Post> = emptyList(),
    serverVideos: List<VideoPost> = emptyList(),
    serverReels: List<com.torjanan.tjchatt.data.model.ReelItem> = emptyList()
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var activeInlineVideoId by remember { mutableStateOf<String?>(null) }
    var fullScreenVideo by remember { mutableStateOf<VideoPost?>(null) }
    var activeCommentsVideo by remember { mutableStateOf<VideoPost?>(null) }
    var shareTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Triple<ImageBitmap, String, Boolean>?>(null) }
    val tabs = listOf("Users", "Posts", "Videos", "Reels", "Groups")
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val searchListState = rememberLazyListState()
    // Older directory profiles page in near the end of the Users tab.
    // Not while searching: server prefix search covers people beyond
    // the directory, and a short filtered list would chain-load pages.
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(searchListState) {
        if (selectedTab == 0 && query.isBlank()) onLoadMoreProfiles()
    }

    LaunchedEffect(Unit) {
        onRefreshDirectory()
    }

    // Server-side prefix search (beyond the loaded directory) as they type.
    LaunchedEffect(query) {
        onQueryChange(query)
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab != 2) {
            activeInlineVideoId = null
        }
    }

    val filteredUsers = remember(profiles, query, currentUserId) {
        profiles.filter {
            it.userId != currentUserId && matchesPersonQuery(it, query)
        }
    }
    val lower = query.trim().lowercase()
    // Local matches (any visibility the viewer may already see,
    // incl. own/friends content in the loaded pages) merged with
    // server PUBLIC hits so old public content is found too.
    // Server hits are re-checked against the typed query here as
    // well, so a stale response for a previous query never shows.
    val filteredPosts = remember(posts, serverPosts, query) {
        val local = posts.filter {
            ContentSearchTokens.matchesQuery(query, it.authorName, it.authorHandle, it.content)
        }
        val server = if (query.isBlank()) emptyList() else serverPosts.filter {
            ContentSearchTokens.matchesQuery(query, it.authorName, it.authorHandle, it.content)
        }
        ContentSearchTokens.mergeResults(local, server, idOf = { it.id }, createdAtOf = { it.createdAt })
    }
    val filteredVideos = remember(videos, serverVideos, query) {
        val local = videos.filter {
            ContentSearchTokens.matchesQuery(
                query, it.authorName, it.authorHandle, it.caption, it.description
            )
        }
        val server = if (query.isBlank()) emptyList() else serverVideos.filter {
            ContentSearchTokens.matchesQuery(
                query, it.authorName, it.authorHandle, it.caption, it.description
            )
        }
        ContentSearchTokens.mergeResults(local, server, idOf = { it.id }, createdAtOf = { it.createdAt })
    }
    val filteredReels = remember(reels, serverReels, query) {
        val local = reels.filter {
            ContentSearchTokens.matchesQuery(
                query, it.authorName, it.authorHandle, it.caption, it.musicTitle, it.musicArtist
            )
        }
        val server = if (query.isBlank()) emptyList() else serverReels.filter {
            ContentSearchTokens.matchesQuery(
                query, it.authorName, it.authorHandle, it.caption, it.musicTitle, it.musicArtist
            )
        }
        ContentSearchTokens.mergeResults(local, server, idOf = { it.id }, createdAtOf = { it.createdAt })
    }
    val filteredGroups = remember(conversations, lower) {
        conversations.filter {
            it.groupChat && (lower.isEmpty() || it.title.lowercase().contains(lower))
        }
    }

    val shareInvite = {
        val myHandle = myProfile?.handle ?: "@tj_user"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Join me on TJ CHATT (By TOR JANAN)! Find me using $myHandle"
            )
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, strings.inviteFriendTitle))
        } catch (_: Throwable) {
        }
    }

    // Batch 4 Search approved: aqua mint, creamy bunyad.
    Column(modifier = Modifier.fillMaxSize().then(tjCreamyBackdrop(TjScreenColour.AQUA_MINT))) {
        EmeraldHeaderBar(
            title = strings.headerSearch,
            subtitle = strings.searchSubtitle,
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.EXPLORE,
            colour = TjScreenColour.AQUA_MINT,
            actions = {
                TjGlassIconButton(onClick = onRefreshDirectory) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.syncDirectory,
                        tint = LocalContentColor.current
                    )
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Batch 3 Search: hero floating panel (search field
            // andar) -> summary stat band -> tabs -> section list.
            TjFloatingPanel(
                accent = AquaMintDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                placeholder = { Text(strings.findAnyoneHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.headerSearch) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.clearSearch)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = AquaMintDeep.copy(alpha = 0.85f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                    .testTag("search_input")
            )
            }
            // Paanchon tabs ke counts band mein (Groups samet) —
            // jo tab hai us ka count upar bhi dikhe, warna lagega
            // Groups result hai hi nahi. 5 stats par band khud
            // compact ho jati hai, alfaaz nahi katte.
            TjStatBand(
                stats = listOf(
                    Triple(filteredUsers.size.toString(), tabs[0], AquaMintDeep),
                    Triple(filteredPosts.size.toString(), tabs[1], RoseDeep),
                    Triple(filteredVideos.size.toString(), tabs[2], TjGoldDeep),
                    Triple(filteredReels.size.toString(), tabs[3], SunsetCoralDeep),
                    Triple(filteredGroups.size.toString(), tabs[4], PearlLavenderDeep)
                ),
                accent = AquaMintDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
            )

            TjSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                activeColor = AquaMintDeep,
                colours = List(tabs.size) { TjScreenColour.AQUA_MINT }
            )

            PullToRefreshBox(
                isRefreshing = isRefreshingDirectory,
                onRefresh = onRefreshDirectory,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = searchListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceMd)
                ) {
                    item {
                        TjSectionHeader(
                            title = tabs[selectedTab],
                            accent = AquaMintDeep,
                            count = when (selectedTab) {
                                0 -> filteredUsers.size
                                1 -> filteredPosts.size
                                2 -> filteredVideos.size
                                3 -> filteredReels.size
                                else -> filteredGroups.size
                            }
                        )
                    }
                    when (selectedTab) {
                        0 -> {
                            when (profilesState) {
                                is UiState.Loading -> {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = AquaMintDeep)
                                        }
                                    }
                                }
                                is UiState.Error -> {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.Search,
                                            title = strings.directoryLoadError,
                                            description = profilesState.message
                                        )
                                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                                            onClick = onRefreshDirectory,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = TjPremiumTokens.ScreenPadding)
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null)
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.retrySync)
                                        }
                                    }
                                }
                                is UiState.Success -> {
                                    if (filteredUsers.isEmpty()) {
                                        val otherCount = profiles.count { it.userId != currentUserId }
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Filled.PersonAdd,
                                                title = if (otherCount == 0) {
                                                    strings.noOtherMembers
                                                } else {
                                                    strings.noMatchingUsers.format(query)
                                                },
                                                description = if (otherCount == 0) {
                                                    "Your profile (${myProfile?.handle ?: "@tj_user"}) is live. " +
                                                        "Invite a friend or sign in with another Google account on a second device, then tap Refresh."
                                                } else {
                                                    strings.tryAnotherName
                                                }
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = TjPremiumTokens.ScreenPadding),
                                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                            ) {
                                                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                                    onClick = onRefreshDirectory,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                    Text(strings.refresh)
                                                }
                                                TjGlassButton(tone = TjGlassTone.PRIMARY,
                                                    onClick = shareInvite,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                    Text(strings.inviteFriend)
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(filteredUsers, key = { _, user -> "${user.userId.ifBlank { "user" }}" }) { _, user ->
                                            val rel = friendships.firstOrNull { user.userId in it.participantUids }
                                            PersonActionRow(
                                                currentUserId = currentUserId,
                                                profile = user,
                                                friendship = rel,
                                                onAddFriend = {
                                                    TjPush.notify(user.userId, PushNotifyClient.EVENT_FRIEND_REQUEST, "Friend request")
                                                    onAddFriend(user)
                                                },
                                                onAcceptRequest = { rel?.let { onAcceptRequest(it) } },
                                                onCancelOrRemove = { rel?.let { onRemoveFriendship(it.id) } },
                                                onMessage = { onMessageUser(user) },
                                                onOpenProfile = { onAuthorClick(user.userId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            if (filteredPosts.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Search,
                                        title = strings.noMatchingPosts,
                                        description = strings.tryAnotherKeyword
                                    )
                                }
                            } else {
                                itemsIndexed(filteredPosts, key = { _, post -> "${post.id.ifBlank { "post" }}" }) { _, post ->
                                    PostCard(
                                        post = post,
                                        isLiked = post.id in likedPostIds,
                                        currentReaction = likedPostIds[post.id],
                                        isOwnPost = post.authorId == currentUserId,
                                        authorProfile = profileById[post.authorId],
                                        onReact = { target -> onToggleLike(post, likedPostIds[post.id], target) },
                                        onCommentClick = {
                                            activeCommentsPost = post
                                            onOpenComments(post)
                                        },
                                        onShareClick = { shareTargetPost = post },
                                        onDeleteClick = { onDeletePost(post.id) },
                                        onChangePrivacy = onChangePrivacy,
                                        onAuthorClick = { onAuthorClick(post.authorId) },
                                        onPhotoClick = { bmp, canDownload -> fullScreenPhoto = Triple(bmp, post.authorName, canDownload) },
                                        onBlockAuthorClick = if (post.authorId != currentUserId) {
                                            { onBlockUser(post.authorId) }
                                        } else null,
                                        isSaved = post.id in savedPostIds,
                                        onSaveClick = onToggleSavePost?.let { toggle -> { toggle(post.id) } }
                                    )
                                }
                            }
                        }
                        2 -> {
                            if (filteredVideos.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Videocam,
                                        title = strings.noMatchingVideos,
                                        description = strings.tryAnotherCaption
                                    )
                                }
                            } else {
                                itemsIndexed(filteredVideos, key = { _, video -> "${video.id.ifBlank { "svid" }}" }) { _, video ->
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
                                        onDeleteClick = {
                                            if (activeInlineVideoId == video.id) {
                                                activeInlineVideoId = null
                                            }
                                            onDeleteVideo(video)
                                        },
                                        onChangePrivacy = onChangePrivacy,
                                        onAuthorClick = { onAuthorClick(video.authorId) },
                                        onBlockAuthorClick = if (video.authorId != currentUserId) {
                                            { onBlockUser(video.authorId) }
                                        } else null,
                                        isFavourite = "video:${video.id}" in savedPostIds,
                                        onFavouriteClick = onToggleSavePost?.let { toggle -> { toggle("video:${video.id}") } }
                                    )
                                }
                            }
                        }
                        3 -> {
                            if (filteredReels.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Search,
                                        title = strings.noMatchingReels,
                                        description = strings.tryAnotherKeyword
                                    )
                                }
                            } else {
                                itemsIndexed(filteredReels, key = { _, reel -> "${reel.id.ifBlank { "sreel" }}" }) { _, reel ->
                                    TjGlassBubbleCard(
                                        colour = TjScreenColour.AQUA_MINT,
                                        onClick = { onOpenReel(reel.id) },
                                        modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceXs)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Videocam,
                                                contentDescription = reel.caption,
                                                tint = AquaMintDeep,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                            Column {
                                                Text(
                                                    reel.caption.ifBlank { "Reel" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 2
                                                )
                                                Text(
                                                    "${reel.authorName} ${reel.authorHandle}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        4 -> {
                            if (filteredGroups.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Group,
                                        title = strings.noMatchingGroups,
                                        description = strings.createGroupFromChats
                                    )
                                }
                            } else {
                                itemsIndexed(filteredGroups, key = { _, group -> "${group.id.ifBlank { "grp" }}" }) { _, group ->
                                    TjGlassBubbleCard(
                                        colour = TjScreenColour.AQUA_MINT,
                                        onClick = { onOpenGroup(group.id) },
                                        modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceXs)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Group,
                                                contentDescription = group.title,
                                                tint = AquaMintDeep,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                            Column {
                                                Text(group.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    strings.membersCount.format(group.participantUids.size),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            profiles = profiles,
            onDismiss = { shareTargetPost = null },
            onShareToChat = { conv -> onShareToChat(post, conv) },
            onExternalShareDone = { pendingExternalSharePost = post },
            launchExternalShare = launchPostShareChooser
        )
    }

    activeCommentsVideo?.let { video ->
        val latest = videos.firstOrNull { it.id == video.id } ?: video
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
            profiles = profiles,
            onDismiss = { shareTargetVideo = null },
            onShareToChat = { conv -> onShareVideoToChat(video, conv) },
            onExternalShareDone = { pendingExternalShareVideo = video },
            launchExternalShare = launchVideoShareChooser
        )
    }

    fullScreenVideo?.let { video ->
        val latest = videos.firstOrNull { it.id == video.id } ?: video
        FullScreenVideoPlayerDialog(
            video = latest,
            authorProfile = profileById[latest.authorId],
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
            onDismiss = { fullScreenPhoto = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    currentUserId: String,
    myProfile: PublicProfile?,
    isOffline: Boolean,
    isRefreshingDirectory: Boolean,
    profilesState: UiState<List<PublicProfile>>,
    friendshipsState: UiState<List<Friendship>>,
    onRefreshDirectory: () -> Unit,
    onOpenSearch: () -> Unit,
    onSendRequest: (PublicProfile) -> Unit,
    onAcceptRequest: (Friendship) -> Unit,
    onRemoveFriendship: (String) -> Unit,
    onMessageFriend: (PublicProfile) -> Unit,
    onVoiceCall: (PublicProfile) -> Unit,
    onVideoCall: (PublicProfile) -> Unit,
    onAuthorClick: (String) -> Unit,
    onBlockUser: (String) -> Unit,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    onLoadMoreFriendships: () -> Unit = {},
    onLoadMoreProfiles: () -> Unit = {},
    onRetry: () -> Unit = onRefreshDirectory,
    isLoadingMore: Boolean = false,
    loadMoreFailed: Boolean = false,
    onRetryLoadMore: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var onlineOnly by remember { mutableStateOf(false) }
    val tabs = listOf(strings.myFriends, strings.requests, strings.suggestions)
    val friendsListState = rememberLazyListState()
    // Older friendships (friends/requests tabs) or directory profiles
    // (suggestions tab) page in near the end. Not while filtering: a
    // short filtered list would chain-load every page.
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(friendsListState) {
        if (filterQuery.isBlank()) {
            if (selectedTab == 2) onLoadMoreProfiles() else onLoadMoreFriendships()
        }
    }

    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }

    val accepted = remember(friendships, filterQuery, profileById, onlineOnly) {
        friendships.filter { f ->
            if (f.status != "accepted") return@filter false
            val partnerId = f.participantUids.firstOrNull { it != currentUserId }.orEmpty()
            val partner = profileById[partnerId] ?: PublicProfile(
                userId = partnerId,
                displayName = if (f.requesterId == partnerId) f.requesterName else f.recipientName,
                handle = if (f.requesterId == partnerId) f.requesterHandle else f.recipientHandle
            )
            val matchesOnline = !onlineOnly || partner.isReallyOnline()
            matchesOnline && matchesPersonQuery(partner, filterQuery)
        }
    }
    val onlineFriendsCount = remember(friendships, profileById, currentUserId) {
        friendships.count { f ->
            if (f.status != "accepted") false
            else {
                val partnerId = f.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                profileById[partnerId]?.isReallyOnline() == true
            }
        }
    }
    val incomingRequests = remember(friendships, currentUserId, filterQuery, profileById) {
        friendships.filter { req ->
            if (req.status != "pending" || req.recipientId != currentUserId) return@filter false
            val requester = profileById[req.requesterId] ?: PublicProfile(
                userId = req.requesterId,
                displayName = req.requesterName,
                handle = req.requesterHandle
            )
            matchesPersonQuery(requester, filterQuery)
        }
    }
    val outgoingRequests = remember(friendships, currentUserId, filterQuery, profileById) {
        friendships.filter { req ->
            if (req.status != "pending" || req.requesterId != currentUserId) return@filter false
            val recipient = profileById[req.recipientId] ?: PublicProfile(
                userId = req.recipientId,
                displayName = req.recipientName,
                handle = req.recipientHandle
            )
            matchesPersonQuery(recipient, filterQuery)
        }
    }
    val connectedUids = remember(friendships, currentUserId) {
        friendships.flatMap { it.participantUids }.toSet() + currentUserId
    }
    val suggestions = remember(allProfiles, connectedUids, filterQuery, onlineOnly) {
        allProfiles.filter {
            it.userId !in connectedUids &&
                (!onlineOnly || it.isReallyOnline()) &&
                matchesPersonQuery(it, filterQuery)
        }
    }

    val shareInvite = {
        val myHandle = myProfile?.handle ?: "@tj_user"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Join me on TJ CHATT (By TOR JANAN)! Find me using $myHandle"
            )
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, strings.inviteFriendTitle))
        } catch (_: Throwable) {
        }
    }

    // Batch 4 Friends approved: sunset coral, creamy bunyad.
    Column(modifier = Modifier.fillMaxSize().then(tjCreamyBackdrop(TjScreenColour.SUNSET_CORAL))) {
        EmeraldHeaderBar(
            title = strings.headerFriends,
            subtitle = strings.friendsOnlineFindConnect.format(onlineFriendsCount),
            showBack = showBack,
            showLogo = true,
            onBack = onBack,
            section = TjUniverseSection.FRIENDS,
            actions = {
                OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshingDirectory)
                TjGlassIconButton(onClick = onOpenSearch, modifier = Modifier.testTag("friends_search_button")) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = strings.headerSearch,
                        tint = LocalContentColor.current
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Batch 3 Friends: summary stat band -> floating
            // search panel -> tabs -> section list.
            TjStatBand(
                stats = listOf(
                    Triple(accepted.size.toString(), strings.myFriends, SunsetCoralDeep),
                    Triple(
                        (incomingRequests.size + outgoingRequests.size).toString(),
                        strings.requests,
                        RoseDeep
                    ),
                    Triple(onlineFriendsCount.toString(), strings.onlineLabel, AquaMintDeep)
                ),
                accent = SunsetCoralDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            )
            TjFloatingPanel(
                accent = SunsetCoralDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
            ) {
                OutlinedTextField(
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                    value = filterQuery,
                    onValueChange = {
                        filterQuery = it
                        if (it.isNotBlank() && accepted.isEmpty() && selectedTab == 0 && suggestions.isNotEmpty()) {
                            selectedTab = 2
                        }
                    },
                    placeholder = { Text(strings.searchFriendsHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.headerSearch) },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.clearLabel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = SunsetCoralDeep.copy(alpha = 0.85f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                TjGlassButton(
                    tone = if (onlineOnly) TjGlassTone.SUCCESS else TjGlassTone.NEUTRAL,
                    compact = true,
                    selected = onlineOnly,
                    onClick = { onlineOnly = !onlineOnly }
                ) {
                    Text(strings.onlineCount.replace("%s", onlineFriendsCount.toString()))
                }
            }

            }
            TjSegmentedTabs(
                tabs = tabs.mapIndexed { idx, label ->
                    val count = when (idx) {
                        0 -> accepted.size
                        1 -> incomingRequests.size + outgoingRequests.size
                        else -> suggestions.size
                    }
                    if (count > 0) "$label ($count)" else label
                },
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                activeColor = SunsetCoralDeep,
                colours = List(tabs.size) { TjScreenColour.SUNSET_CORAL }
            )

            PullToRefreshBox(
                isRefreshing = isRefreshingDirectory,
                onRefresh = onRefreshDirectory,
                modifier = Modifier.fillMaxSize()
            ) {
                // Honest states: while friends/directory load (or fail)
                // never show a misleading "no friends" empty card.
                val friendsLoading = (friendshipsState is UiState.Loading ||
                    profilesState is UiState.Loading) &&
                    friendships.isEmpty() && allProfiles.isEmpty()
                val friendsError = ((friendshipsState as? UiState.Error)?.message
                    ?: (profilesState as? UiState.Error)?.message)
                    ?.takeIf { friendships.isEmpty() && allProfiles.isEmpty() }
                LazyColumn(
                    state = friendsListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    if (friendsLoading) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                            ) {
                                CircularProgressIndicator(color = SunsetCoralDeep)
                                Text(
                                    text = strings.friendsLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (friendsError != null) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.PersonAdd,
                                title = strings.friendsLoadError,
                                description = friendsError,
                                actionLabel = strings.retry,
                                onAction = onRetry
                            )
                        }
                    } else when (selectedTab) {
                        0 -> {
                            if (accepted.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.PersonAdd,
                                        title = if (filterQuery.isBlank()) strings.noFriendsYet else strings.noMatchingFriends,
                                        description = strings.friendsHint
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = TjPremiumTokens.ScreenPadding),
                                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                    ) {
                                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                            onClick = onOpenSearch,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.findAnyone)
                                        }
                                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                                            onClick = shareInvite,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.invite)
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(accepted, key = { _, f -> "${f.id.ifBlank { "fr" }}" }) { _, f ->
                                    val partnerId = f.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                                    val partner = profileById[partnerId] ?: PublicProfile(
                                        userId = partnerId,
                                        displayName = if (f.requesterId == partnerId) f.requesterName else f.recipientName,
                                        handle = if (f.requesterId == partnerId) f.requesterHandle else f.recipientHandle
                                    )
                                    FriendCard(
                                        profile = partner,
                                        onOpenProfile = { onAuthorClick(partner.userId) },
                                        onMessage = { onMessageFriend(partner) },
                                        onVoiceCall = {
                                            onVoiceCall(partner)
                                        },
                                        onVideoCall = {
                                            onVideoCall(partner)
                                        },
                                        onUnfriend = { onRemoveFriendship(f.id) },
                                        onBlock = { onBlockUser(partner.userId) }
                                    )
                                }
                            }
                        }
                        1 -> {
                            if (incomingRequests.isEmpty() && outgoingRequests.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.PersonAdd,
                                        title = strings.noPendingRequests,
                                        description = strings.pendingRequestsHint,
                                        actionLabel = strings.findAnyone,
                                        onAction = { selectedTab = 2 }
                                    )
                                }
                            } else {
                                if (incomingRequests.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = strings.incomingRequests,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SunsetCoralDeep,
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs)
                                        )
                                    }
                                    itemsIndexed(incomingRequests, key = { _, req -> "${req.id.ifBlank { "in" }}" }) { _, req ->
                                        val requester = profileById[req.requesterId] ?: PublicProfile(
                                            userId = req.requesterId,
                                            displayName = req.requesterName,
                                            handle = req.requesterHandle
                                        )
                                        TjGlassBubbleCard(
                                            colour = TjScreenColour.SUNSET_CORAL,
                                            onClick = { onAuthorClick(requester.userId) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                UserAvatar(
                                                    displayName = requester.displayName,
                                                    avatarUrl = requester.avatarUrl,
                                                    avatarBase64 = requester.avatarBase64,
                                                    size = TjPremiumTokens.AvatarMd,
                                                    isOnline = requester.isReallyOnline()
                                                )
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(requester.displayName, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        requester.handle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TjGlassButton(tone = TjGlassTone.PRIMARY,
                                                    onClick = { onAcceptRequest(req) },
                                                    contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd)
                                                ) {
                                                    Icon(Icons.Filled.Check, contentDescription = strings.acceptLabel, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                                    Text(strings.accept)
                                                }
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                TjGlassIconButton(onClick = { onRemoveFriendship(req.id) }) {
                                                    Icon(Icons.Filled.Close, contentDescription = strings.declineLabel)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (outgoingRequests.isNotEmpty()) {
                                    item {
                                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                        Text(
                                            text = strings.sentRequests,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs)
                                        )
                                    }
                                    itemsIndexed(outgoingRequests, key = { _, req -> "${req.id.ifBlank { "out" }}" }) { _, req ->
                                        val recipient = profileById[req.recipientId] ?: PublicProfile(
                                            userId = req.recipientId,
                                            displayName = req.recipientName,
                                            handle = req.recipientHandle
                                        )
                                        TjGlassBubbleCard(
                                            colour = TjScreenColour.SUNSET_CORAL,
                                            onClick = { onAuthorClick(recipient.userId) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                UserAvatar(
                                                    displayName = recipient.displayName,
                                                    avatarUrl = recipient.avatarUrl,
                                                    avatarBase64 = recipient.avatarBase64,
                                                    size = TjPremiumTokens.AvatarMd
                                                )
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(recipient.displayName, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        "Pending • ${recipient.handle}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TjGlassButton(tone = TjGlassTone.NEUTRAL, onClick = { onRemoveFriendship(req.id) }) {
                                                    Text(strings.cancel)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            if (suggestions.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.PersonAdd,
                                        title = strings.noSuggestions,
                                        description = strings.noSuggestionsDesc.format(myProfile?.handle ?: "@tj_user")
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = TjPremiumTokens.ScreenPadding),
                                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                    ) {
                                        TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                            onClick = onRefreshDirectory,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.refresh)
                                        }
                                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                                            onClick = shareInvite,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.inviteFriend)
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(suggestions, key = { _, person -> "${person.userId.ifBlank { "sug" }}" }) { _, person ->
                                    PersonActionRow(
                                        currentUserId = currentUserId,
                                        profile = person,
                                        friendship = null,
                                        colour = TjScreenColour.SUNSET_CORAL,
                                        onAddFriend = {
                                            TjPush.notify(person.userId, PushNotifyClient.EVENT_FRIEND_REQUEST, "Friend request")
                                            onSendRequest(person)
                                        },
                                        onAcceptRequest = {},
                                        onCancelOrRemove = {},
                                        onMessage = { onMessageFriend(person) },
                                        onOpenProfile = { onAuthorClick(person.userId) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        com.torjanan.tjchatt.ui.components.PaginationFooter(
                            isLoadingMore = isLoadingMore,
                            loadMoreFailed = loadMoreFailed,
                            onRetryLoadMore = onRetryLoadMore
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonActionRow(
    currentUserId: String,
    profile: PublicProfile,
    friendship: Friendship?,
    // Search = aqua, Friends suggestions = coral (approved designs).
    colour: TjScreenColour = TjScreenColour.AQUA_MINT,
    onAddFriend: () -> Unit,
    onAcceptRequest: () -> Unit,
    onCancelOrRemove: () -> Unit,
    onMessage: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val strings = LocalAppStrings.current
    TjGlassBubbleCard(
        colour = colour,
        onClick = onOpenProfile,
        modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceXs)
    ) {
        Row(
            modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TjAccentBar(accent = AquaMintDeep, highlighted = profile.isReallyOnline())
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            UserAvatar(
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl,
                avatarBase64 = profile.avatarBase64,
                size = TjPremiumTokens.AvatarMd,
                isOnline = profile.isReallyOnline()
            )
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    profile.handle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (friendship?.status) {
                "accepted" -> {
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = onMessage,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(strings.message)
                    }
                }
                "pending" -> {
                    if (friendship.recipientId == currentUserId) {
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = onAcceptRequest,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(strings.accept)
                        }
                    } else {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, onClick = onCancelOrRemove, shape = RoundedCornerShape(50)) {
                            Text(strings.cancel)
                        }
                    }
                }
                else -> {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, onClick = onAddFriend, shape = RoundedCornerShape(50)) {
                        Text(strings.addFriend)
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendCard(
    profile: PublicProfile,
    onOpenProfile: () -> Unit,
    onMessage: () -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit,
    onUnfriend: () -> Unit,
    onBlock: () -> Unit
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showUnfriendConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }

    TjGlassBubbleCard(
        colour = TjScreenColour.SUNSET_CORAL,
        onClick = onOpenProfile
    ) {
        Row(
            modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TjAccentBar(accent = SunsetCoralDeep, highlighted = profile.isReallyOnline())
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            UserAvatar(
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl,
                avatarBase64 = profile.avatarBase64,
                size = TjPremiumTokens.AvatarMd,
                isOnline = profile.isReallyOnline()
            )
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (profile.isReallyOnline()) "${strings.onlineLabel} • ${profile.handle}" else profile.handle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (profile.isReallyOnline()) SunsetCoralDeep else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TjGlassIconButton(onClick = onVoiceCall) {
                Icon(Icons.Filled.Call, contentDescription = strings.voiceCallName.format(profile.displayName), tint = SunsetCoralDeep)
            }
            TjGlassIconButton(onClick = onVideoCall) {
                Icon(Icons.Filled.Videocam, contentDescription = strings.videoCallName.format(profile.displayName), tint = SunsetCoralDeep)
            }
            TjGlassButton(tone = TjGlassTone.PRIMARY,
                onClick = onMessage,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd)
            ) {
                Text(strings.chat)
            }
            Box {
                TjGlassIconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = strings.moreOptions)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.viewProfile) },
                        onClick = {
                            menuExpanded = false
                            onOpenProfile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.unfriend) },
                        onClick = {
                            menuExpanded = false
                            showUnfriendConfirm = true
                        }
                    )
                    com.torjanan.tjchatt.ui.components.ReportMenuItem(
                        target = com.torjanan.tjchatt.data.repository.ReportTarget(
                            targetType = "user",
                            targetId = profile.userId,
                            reportedUserId = profile.userId,
                            label = profile.displayName
                        )
                    ) { menuExpanded = false }
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null, tint = CallDeclineRed) },
                        text = { Text(strings.block, color = CallDeclineRed) },
                        onClick = {
                            menuExpanded = false
                            showBlockConfirm = true
                        }
                    )
                }
            }
        }
    }

    if (showUnfriendConfirm) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.FollowRequests),
            onDismissRequest = { showUnfriendConfirm = false },
            title = { Text(strings.removeNameQuestion.replace("%s", profile.displayName)) },
            text = { Text(strings.removeFriendBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showUnfriendConfirm = false
                        onUnfriend()
                    }
                ) {
                    Text(strings.remove, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showUnfriendConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showBlockConfirm) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.FollowRequests),
            onDismissRequest = { showBlockConfirm = false },
            title = { Text(strings.blockNameQuestion.replace("%s", profile.displayName)) },
            text = { Text(strings.blockConfirmBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showBlockConfirm = false
                        onBlock()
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

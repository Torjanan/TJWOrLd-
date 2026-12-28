package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.AudioNoteRecorder
import com.torjanan.tjchatt.core.RecordedAudioNote
import com.torjanan.tjchatt.core.ChatVideoPayload
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.ChatReactionLogic
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.SharedContentPreview
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjPremiumSkeletonRows
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.FullScreenPhotoUrlDialog
import com.torjanan.tjchatt.ui.components.TjDownloadPill
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.chatMessageDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CoralWarm
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.ElectricBlueDeep
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.InfoBlue
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.rememberBase64Bitmap
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush

/**
 * TikTok-style unified Inbox merging Messages, Groups, and Activity Notifications.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    currentUserId: String,
    isOffline: Boolean,
    conversationsState: UiState<List<Conversation>>,
    notificationsState: UiState<List<AppNotification>>,
    profiles: List<PublicProfile>,
    requestedTab: Int? = null,
    onTabRequestConsumed: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onStartDirectChat: (String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onMarkAllNotificationsRead: (List<AppNotification>) -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    // Avatar / name tap opens that member's profile (conversation and
    // notification rows keep their existing destinations elsewhere).
    onAuthorClick: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMoreConversations: () -> Unit = {},
    isLoadingMoreConversations: Boolean = false,
    loadMoreConversationsFailed: Boolean = false,
    onRetryLoadMoreConversations: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var chatFilterQuery by rememberSaveable { mutableStateOf("") }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val otherUsers = remember(profiles, currentUserId) {
        profiles.filter { it.userId != currentUserId }
    }
    val notificationsList = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = remember(notificationsList) { notificationsList.count { !it.read } }
    // Per-chat unread count from unread message notifications.
    val unreadByConversation = remember(notificationsList) {
        notificationsList
            .filter { !it.read && it.type == "message" && it.targetId.isNotBlank() }
            .groupingBy { it.targetId }
            .eachCount()
    }
    val activityTabLabel = if (unreadNotifCount > 0) {
        "${strings.headerNotifications} ($unreadNotifCount)"
    } else {
        strings.headerNotifications
    }
    val activeSection = if (selectedTab == 2) TjUniverseSection.NOTIFICATIONS else TjUniverseSection.CHATS
    val activeAccent = if (selectedTab == 2) SunsetOrange else ElectricBlue
    val conversationsListState = rememberLazyListState()
    // Older chats page in near the end of the inbox list. Not while
    // filtering: a short filtered list would chain-load every page.
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(conversationsListState) {
        if (selectedTab != 2 && chatFilterQuery.isBlank()) onLoadMoreConversations()
    }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedTab = requestedTab.coerceIn(0, 2)
            onTabRequestConsumed()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = strings.tabInbox,
                subtitle = if (selectedTab == 2) "Likes, comments, requests & calls" else "Chats & Groups",
                showLogo = true,
                section = activeSection,
                actions = {
                    if (selectedTab == 2 && notificationsList.any { !it.read }) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { onMarkAllNotificationsRead(notificationsList) }) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Mark all as read",
                                tint = CoralWarm,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark all read", color = LocalContentColor.current)
                        }
                    } else {
                        OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    }
                    TjGlassIconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = LocalContentColor.current
                        )
                    }
                    TjGlassIconButton(
                        onClick = { showCreateGroupDialog = true },
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = "Create Group",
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
                TjSegmentedTabs(
                    tabs = listOf(strings.allChats, strings.groups, activityTabLabel),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    activeColor = activeAccent,
                    testTags = listOf("inbox_tab_messages", "inbox_tab_groups", "inbox_tab_activity")
                )

                if (selectedTab != 2) {
                    OutlinedTextField(
                        value = chatFilterQuery,
                        onValueChange = { chatFilterQuery = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                        placeholder = { Text("Search chats or groups...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Filter chats",
                                tint = ElectricBlue
                            )
                        },
                        trailingIcon = {
                            if (chatFilterQuery.isNotBlank()) {
                                IconButton(onClick = { chatFilterQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("inbox_search_filter")
                    )
                }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        scope.launch {
                            isRefreshing = true
                            onRefresh()
                            delay(450L)
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (selectedTab == 2) {
                        when (notificationsState) {
                            is UiState.Loading -> {
                                TjPremiumSkeletonRows(rows = 6)
                            }
                            is UiState.Error -> {
                                EmptyStateCard(
                                    icon = Icons.Filled.NotificationsNone,
                                    title = "Could not load notifications",
                                    description = notificationsState.message
                                )
                            }
                            is UiState.Success -> {
                                if (notificationsList.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Filled.NotificationsNone,
                                        title = "All caught up!",
                                        description = "Friend requests, likes, comments, messages, and calls appear here."
                                    )
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(
                                            notificationsList,
                                            key = { _, notif -> "${notif.id.ifBlank { "notif" }}" }
                                        ) { _, notif ->
                                            val (icon, tint) = when (notif.type) {
                                                "friend_request" -> Icons.Filled.PersonAdd to SunsetOrange
                                                "friend_accepted" -> Icons.Filled.CheckCircle to EmeraldPrimary
                                                "like", "video_like", "reel_like" -> Icons.Filled.Favorite to YellowHeartGold
                                                "comment", "video_comment", "reel_comment" -> Icons.Filled.ChatBubble to ElectricBlue
                                                "call" -> Icons.Filled.Call to AquaTeal
                                                else -> Icons.Filled.Forum to CoralWarm
                                            }
                                            val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onNotificationClick(notif) },
                                                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                                                border = BorderStroke(
                                                    0.9.dp,
                                                    if (notif.read) {
                                                        if (isDark) SpecularWhiteLow else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                    } else {
                                                        SunsetOrange.copy(alpha = 0.50f)
                                                    }
                                                ),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (notif.read) {
                                                        if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                                                    } else {
                                                        SunsetOrange.copy(alpha = 0.14f)
                                                    }
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val senderProfile = profileById[notif.senderId]
                                                    Box(
                                                        modifier = Modifier
                                                            .size(46.dp)
                                                            .clip(CircleShape)
                                                            .background(tint.copy(alpha = 0.16f))
                                                            .clickable(enabled = notif.senderId.isNotBlank()) {
                                                                onAuthorClick(notif.senderId)
                                                            }
                                                            .testTag("inbox_notification_sender_avatar"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (senderProfile != null) {
                                                            UserAvatar(
                                                                displayName = senderProfile.displayName
                                                                    .ifBlank { notif.senderName },
                                                                avatarUrl = senderProfile.avatarUrl,
                                                                avatarBase64 = senderProfile.avatarBase64,
                                                                size = TjPremiumTokens.AvatarMd
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = icon,
                                                                contentDescription = notif.title,
                                                                tint = tint,
                                                                modifier = Modifier.size(TjPremiumTokens.IconMd)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        if (notif.senderName.isNotBlank() &&
                                                            notif.senderId.isNotBlank()
                                                        ) {
                                                            Text(
                                                                text = notif.senderName,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = tint,
                                                                modifier = Modifier
                                                                    .clickable {
                                                                        onAuthorClick(notif.senderId)
                                                                    }
                                                                    .testTag("inbox_notification_sender_name")
                                                            )
                                                        }
                                                        Text(
                                                            text = notif.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            notif.body,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            formatRelativeTime(notif.createdAt),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (!notif.read) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(SunsetOrange)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                    when (conversationsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricBlue)
                            }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                title = "Unable to load messages",
                                description = conversationsState.message,
                                accentColor = ElectricBlue
                            )
                        }
                        is UiState.Success -> {
                            val list = conversationsState.data.let { all ->
                                val tabFiltered = if (selectedTab == 1) all.filter { it.groupChat } else all
                                val q = chatFilterQuery.trim()
                                if (q.isBlank()) {
                                    tabFiltered
                                } else {
                                    tabFiltered.filter { conv ->
                                        val pId = conv.participantUids.firstOrNull { it != currentUserId }
                                        val pName = pId?.let { profileById[it]?.displayName }.orEmpty()
                                        conv.title.contains(q, ignoreCase = true) ||
                                            pName.contains(q, ignoreCase = true) ||
                                            conv.lastMessageText.contains(q, ignoreCase = true)
                                    }
                                }
                            }
                            val hasSavedThread = list.any {
                                !it.groupChat && it.participantUids.size == 1 && it.participantUids.first() == currentUserId
                            }
                            LazyColumn(
                                state = conversationsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedTab == 0 && unreadNotifCount > 0 && chatFilterQuery.isBlank()) {
                                    val latestNotif = notificationsList.firstOrNull { !it.read }
                                    item(key = "inbox_activity_banner") {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedTab = 2 }
                                                .testTag("inbox_activity_banner"),
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                            border = BorderStroke(1.dp, SunsetOrange.copy(alpha = 0.42f)),
                                            colors = CardDefaults.cardColors(
                                                containerColor = SunsetOrange.copy(alpha = 0.12f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(46.dp)
                                                        .clip(CircleShape)
                                                        .background(Brush.linearGradient(listOf(SunsetOrange, CoralWarm))),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Notifications,
                                                        contentDescription = strings.headerNotifications,
                                                        tint = Color.White
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${strings.headerNotifications} • $unreadNotifCount new",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (latestNotif != null) {
                                                        Text(
                                                            text = "${latestNotif.title}: ${latestNotif.body}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    color = SunsetOrange,
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = "$unreadNotifCount",
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedTab == 0 && !hasSavedThread) {
                                    item(key = "saved_messages_shortcut") {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenSavedMessages() },
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            ),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(listOf(EmeraldPrimary, EmeraldTeal))
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Bookmark,
                                                        contentDescription = strings.savedMessages,
                                                        tint = Color.White
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(strings.savedMessages, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        "Personal cloud notes, photos & voice memos synced across devices",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (list.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = if (selectedTab == 1) Icons.Filled.Group else Icons.AutoMirrored.Filled.Chat,
                                            title = if (selectedTab == 1) "No group chats yet" else "No conversations yet",
                                            description = if (selectedTab == 1) {
                                                "Apna pehla group banao aur doston ko add karo."
                                            } else {
                                                "Kisi dost ko pehla message bhejo."
                                            },
                                            actionLabel = if (selectedTab == 1) {
                                                "Create group"
                                            } else {
                                                "Start new chat"
                                            },
                                            onAction = {
                                                if (selectedTab == 1) {
                                                    showCreateGroupDialog = true
                                                } else {
                                                    showNewChatDialog = true
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    itemsIndexed(list, key = { _, conv -> "${conv.id.ifBlank { "conv" }}" }) { _, conv ->
                                        val isSavedMessages = !conv.groupChat &&
                                            conv.participantUids.size == 1 &&
                                            conv.participantUids.first() == currentUserId
                                        val partnerId = conv.participantUids.firstOrNull { it != currentUserId }
                                        val partner = partnerId?.let { profileById[it] }
                                        val otherTyping = conv.typingUids.any { it != currentUserId }
                                        val unreadCount = unreadByConversation[conv.id] ?: 0
                                        val displayTitle = when {
                                            isSavedMessages -> strings.savedMessages
                                            conv.groupChat -> conv.title.ifBlank { "Group Chat" }
                                            partner != null -> partner.displayName
                                            else -> "TJ Friend"
                                        }
                                        val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenConversation(conv.id) },
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                                            border = BorderStroke(
                                                0.9.dp,
                                                Brush.verticalGradient(
                                                    if (isDark) listOf(SpecularWhiteHigh, RoseSoft.copy(alpha = 0.30f), SpecularWhiteLow)
                                                    else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                                )
                                            ),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                when {
                                                    isSavedMessages -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(50.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    Brush.linearGradient(listOf(EmeraldPrimary, EmeraldTeal))
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Bookmark,
                                                                contentDescription = displayTitle,
                                                                tint = Color.White
                                                            )
                                                        }
                                                    }
                                                    conv.groupChat -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(50.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Group,
                                                                contentDescription = displayTitle,
                                                                tint = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                    else -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .clickable(enabled = partnerId != null) {
                                                                    partnerId?.let { onAuthorClick(it) }
                                                                }
                                                                .testTag("inbox_partner_avatar")
                                                        ) {
                                                            UserAvatar(
                                                                displayName = displayTitle,
                                                                avatarUrl = partner?.avatarUrl.orEmpty(),
                                                                avatarBase64 = partner?.avatarBase64.orEmpty(),
                                                                size = TjPremiumTokens.AvatarMd,
                                                                isOnline = partner?.isReallyOnline() == true
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = displayTitle,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = if (unreadCount > 0) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.SemiBold
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (unreadCount > 0) {
                                                            Surface(
                                                                color = SunsetOrange,
                                                                shape = RoundedCornerShape(50),
                                                                modifier = Modifier
                                                                    .padding(end = 8.dp)
                                                                    .testTag("inbox_unread_badge_${conv.id}")
                                                            ) {
                                                                Text(
                                                                    text = if (unreadCount > 99) {
                                                                        "99+"
                                                                    } else {
                                                                        "$unreadCount"
                                                                    },
                                                                    color = Color.White,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.padding(
                                                                        horizontal = 8.dp,
                                                                        vertical = 3.dp
                                                                    )
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = formatRelativeTime(conv.lastMessageAt ?: conv.updatedAt),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = when {
                                                            otherTyping -> "typing..."
                                                            conv.groupChat -> "${conv.participantUids.size} members • ${conv.lastMessageText}"
                                                            else -> conv.lastMessageText.ifBlank { "Tap to start chatting" }
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = if (otherTyping || unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (otherTyping) MaterialTheme.colorScheme.primary else if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    com.torjanan.tjchatt.ui.components.PaginationFooter(
                                        isLoadingMore = isLoadingMoreConversations,
                                        loadMoreFailed = loadMoreConversationsFailed,
                                        onRetryLoadMore = onRetryLoadMoreConversations
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        if (selectedTab != 2) {
            TjGlassIconButton(
                icon = Icons.Filled.Add,
                contentDescription = "Start new chat",
                onClick = { showNewChatDialog = true },
                tone = TjGlassTone.PRIMARY,
                size = TjPremiumTokens.AvatarLg,
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("new_chat_fab")
            )
        }
    }

    if (showNewChatDialog) {
        Dialog(onDismissRequest = { showNewChatDialog = false }) {
            Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Start New Chat", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            showNewChatDialog = false
                            onOpenSavedMessages()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.savedMessages)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (otherUsers.isEmpty()) {
                        Text(
                            text = "No other users have signed in yet. Sign in on another device with another Google account to chat live!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            itemsIndexed(otherUsers, key = { _, user -> "${user.userId.ifBlank { "user" }}" }) { _, user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showNewChatDialog = false
                                            onStartDirectChat(user.userId)
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        displayName = user.displayName,
                                        avatarUrl = user.avatarUrl,
                                        avatarBase64 = user.avatarBase64,
                                        size = TjPremiumTokens.AvatarMd,
                                        isOnline = user.isReallyOnline()
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            user.handle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = { showNewChatDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            otherUsers = otherUsers,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { title, selectedIds ->
                showCreateGroupDialog = false
                onCreateGroup(title, selectedIds)
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    otherUsers: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Create Group", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Group Name (e.g. Friends Group)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Select Members (zyada se zyada 5, aap samait total 6)", style = MaterialTheme.typography.labelLarge)
                if (otherUsers.isEmpty()) {
                    Text(
                        text = "You can create a group now and add members later when friends join.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(otherUsers, key = { _, user -> "${user.userId.ifBlank { "user" }}" }) { _, user ->
                            val checked = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedUids.remove(user.userId)
                                        else if (selectedUids.size < 5) selectedUids.add(user.userId)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = checked || selectedUids.size < 5,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (selectedUids.size < 5) selectedUids.add(user.userId)
                                        } else selectedUids.remove(user.userId)
                                    }
                                )
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(6.dp))
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = { onCreate(title, selectedUids.toList()) },
                        enabled = title.isNotBlank()
                    ) {
                        Text("Create Group")
                    }
                }
            }
        }
    }
}

@Composable
fun ChatDetailScreen(
    currentUserId: String,
    conversation: Conversation?,
    partner: PublicProfile?,
    allProfiles: List<PublicProfile>,
    messagesState: UiState<List<ChatMessage>>,
    chatVideoUploadState: VideoUploadState = VideoUploadState.Idle,
    allConversations: List<Conversation> = emptyList(),
    onForwardMessage: (ChatMessage, Conversation) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    // (text, pickedUri, hd, cloudinaryPhotoUrl, onResult) — photo
    // already uploaded by this screen; text clears only on success.
    onSendMessage: (String, Uri?, Boolean, String?, (Boolean) -> Unit) -> Unit,
    onSendVideoMessage: (Uri, String, Boolean, VideoMediaMetadata?) -> Unit = { _, _, _, _ -> },
    onCancelVideoUpload: () -> Unit = {},
    onResetVideoUploadState: () -> Unit = {},
    onSendVoiceNote: (RecordedAudioNote) -> Unit,
    pendingVoiceDurations: List<Long> = emptyList(),
    onTypingChanged: (Boolean) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onPinMessage: (String) -> Unit = {},
    onReactMessage: (String, String) -> Unit = { _, _ -> },
    onMarkMessagesSeen: (List<ChatMessage>) -> Unit,
    onAddGroupMembers: (Conversation, List<String>) -> Unit,
    onAuthorClick: (String) -> Unit,
    onVoiceCall: (PublicProfile) -> Unit,
    onVideoCall: (PublicProfile) -> Unit,
    onLoadMoreMessages: () -> Unit = {},
    // Route id: draft survives while the conversation doc loads.
    conversationId: String = "",
    onLeaveGroup: (Conversation, () -> Unit) -> Unit = { _, _ -> },
    isLoadingMoreMessages: Boolean = false,
    loadMoreMessagesFailed: Boolean = false,
    onRetryLoadMoreMessages: () -> Unit = {},
    onRetryMessages: () -> Unit = {},
    sharedPreviews: Map<String, SharedContentPreview> = emptyMap(),
    onLoadSharedPreview: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val effectiveConversationId = conversationId.ifBlank { conversation?.id.orEmpty() }
    var messageInput by rememberSaveable(effectiveConversationId) { mutableStateOf("") }
    var isSendingMessage by remember { mutableStateOf(false) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoMeta by remember { mutableStateOf<VideoMediaMetadata?>(null) }
    var isInspectingVideo by remember { mutableStateOf(false) }
    var videoInspectError by remember { mutableStateOf<String?>(null) }
    var sendInHd by remember { mutableStateOf(false) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Pair<ImageBitmap, ChatMessage>?>(null) }
    var fullScreenVideoPayload by remember { mutableStateOf<Pair<ChatVideoPayload, String>?>(null) }
    var actionTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val downloadMedia = rememberTjMediaDownloader()
    var replyingToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardCandidateMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var deleteCandidateMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var messageSearchQuery by rememberSaveable { mutableStateOf("") }
    var showGroupInfoDialog by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoUploadJob by remember { mutableStateOf<Job?>(null) }
    var photoUploadCall by remember { mutableStateOf<okhttp3.Call?>(null) }

    // Fire-and-forget push to every other participant (silent if unconfigured).
    fun notifyMessagePush(preview: String) {
        conversation?.participantUids
            ?.filter { it.isNotBlank() && it != currentUserId }
            ?.forEach { recipient ->
                TjPush.notify(recipient, PushNotifyClient.EVENT_MESSAGE, preview, conversationId = conversation?.id)
            }
    }

    val audioRecorder = remember(context) { AudioNoteRecorder(context) }
    val listState = rememberLazyListState()
    val isUploadingVideo = chatVideoUploadState is VideoUploadState.Preparing ||
        chatVideoUploadState is VideoUploadState.Uploading

    LaunchedEffect(chatVideoUploadState) {
        if (chatVideoUploadState is VideoUploadState.Success) {
            pendingVideoUri = null
            pendingVideoMeta = null
            videoInspectError = null
            messageInput = ""
            onResetVideoUploadState()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = uri
            pendingVideoUri = null
            pendingVideoMeta = null
            videoInspectError = null
            onResetVideoUploadState()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = null
            pendingVideoUri = uri
            pendingVideoMeta = null
            videoInspectError = null
            onResetVideoUploadState()
            isInspectingVideo = true
            scope.launch {
                val res = VideoUtils.inspectGalleryVideo(context.applicationContext, uri)
                isInspectingVideo = false
                res.fold(
                    onSuccess = { meta -> pendingVideoMeta = meta },
                    onFailure = { err ->
                        pendingVideoMeta = null
                        videoInspectError = err.message ?: "Unable to read selected video."
                    }
                )
            }
        }
    }

    val beginVoiceRecording = {
        val started = audioRecorder.startRecording()
        if (started) {
            recordingSeconds = 0
            isRecordingAudio = true
            micNotice = null
        } else {
            micNotice = "Microphone unavailable on this device."
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceRecording()
        } else {
            micNotice = "Microphone permission is required to record voice messages."
        }
    }

    val latestOnTypingChanged by rememberUpdatedState(onTypingChanged)

    DisposableEffect(Unit) {
        onDispose {
            audioRecorder.cancelRecording()
            AudioNotePlayer.stop()
        }
    }

    DisposableEffect(conversation?.id) {
        onDispose {
            latestOnTypingChanged(false)
        }
    }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            while (isRecordingAudio && recordingSeconds < 24) {
                delay(1000L)
                recordingSeconds++
            }
            if (isRecordingAudio && recordingSeconds >= 24) {
                val note = audioRecorder.stopRecording()
                isRecordingAudio = false
                if (note != null) {
                    onSendVoiceNote(note)
                }
            }
        }
    }

    LaunchedEffect(messageInput, conversation?.id) {
        if (conversation == null || conversation.participantUids.size <= 1) return@LaunchedEffect
        if (messageInput.isNotBlank()) {
            onTypingChanged(true)
            delay(2500L)
            onTypingChanged(false)
        } else {
            onTypingChanged(false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    // Background / incoming-call overlay: never keep recording and
    // never auto-send a voice note the user did not finish.
    LaunchedEffect(isResumed) {
        if (!isResumed && isRecordingAudio) {
            audioRecorder.cancelRecording()
            isRecordingAudio = false
            recordingSeconds = 0
            micNotice = "Recording rok di gayi (app background mein gaya)."
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    com.torjanan.tjchatt.ui.components.LoadMoreNearTopEffect(listState) {
        onLoadMoreMessages()
    }
    // Scroll to bottom on open / new message only — not when older
    // messages prepend via pagination.
    LaunchedEffect(messages.lastOrNull()?.id, pendingVoiceDurations.size) {
        if (messages.isNotEmpty()) {
            // +1 for the pagination header item at the top.
            listState.animateScrollToItem(messages.lastIndex + 1 + pendingVoiceDurations.size)
        }
    }
    LaunchedEffect(conversation?.id, messages, isResumed) {
        if (
            isResumed &&
            conversation != null &&
            messages.any { it.senderId != currentUserId && currentUserId !in it.seenBy && !it.hasPendingWrites }
        ) {
            onMarkMessagesSeen(messages)
        }
    }

    val isSavedMessages = conversation != null &&
        !conversation.groupChat &&
        conversation.participantUids.size == 1 &&
        conversation.participantUids.first() == currentUserId

    val otherTyping = conversation?.typingUids?.any { it != currentUserId } == true

    val title = when {
        conversation == null -> "Chat"
        isSavedMessages -> strings.savedMessages
        conversation.groupChat -> conversation.title.ifBlank { "Group Chat" }
        partner != null -> partner.displayName
        else -> "TJ Friend"
    }
    val subtitle = when {
        otherTyping -> "typing..."
        isSavedMessages -> "Cloud notes & voice memos"
        conversation?.groupChat == true -> "${conversation.participantUids.size} members • Tap for members"
        partner?.isReallyOnline() == true -> "Online"
        else -> "Offline"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(ElectricBlueDeep, Color(0xFF0A2A66), ElectricBlue))
                )
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.11f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(TjPremiumTokens.IconMd)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        .clickable {
                            when {
                                conversation?.groupChat == true -> showGroupInfoDialog = true
                                partner != null -> onAuthorClick(partner.userId)
                            }
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        isSavedMessages -> {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ElectricBlue, NeonCyan))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Bookmark, contentDescription = title, tint = Color.White)
                            }
                        }
                        conversation?.groupChat == true -> {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ElectricBlue, NeonCyan))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Group, contentDescription = title, tint = Color.White)
                            }
                        }
                        else -> {
                            UserAvatar(
                                displayName = title,
                                avatarUrl = partner?.avatarUrl.orEmpty(),
                                avatarBase64 = partner?.avatarBase64.orEmpty(),
                                size = TjPremiumTokens.AvatarMd,
                                isOnline = partner?.isReallyOnline() == true
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan
                        )
                    }
                }
                TjGlassIconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) messageSearchQuery = ""
                    },
                    modifier = Modifier.testTag("chat_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = "Search messages",
                        tint = LocalContentColor.current
                    )
                }
                if (conversation?.groupChat == true) {
                    TjGlassIconButton(onClick = { showGroupInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = "Manage group",
                            tint = LocalContentColor.current
                        )
                    }
                } else if (partner != null && !isSavedMessages) {
                    TjGlassIconButton(
                        onClick = {
                            onVideoCall(partner)
                        },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Video call",
                            tint = LocalContentColor.current
                        )
                    }
                    TjGlassIconButton(
                        onClick = {
                            onVoiceCall(partner)
                        },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Voice call",
                            tint = LocalContentColor.current
                        )
                    }
                }
            }
            if (showSearchBar) {
                OutlinedTextField(
                    value = messageSearchQuery,
                    onValueChange = { messageSearchQuery = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                    placeholder = { Text("Search in conversation...", color = Color.White.copy(alpha = 0.72f)) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = SkyCyan)
                    },
                    trailingIcon = {
                        if (messageSearchQuery.isNotBlank()) {
                            IconButton(onClick = { messageSearchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.White)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        focusedContainerColor = Color.Black.copy(alpha = 0.2f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, NeonCyan.copy(alpha = 0.45f), Color.Transparent)
                        )
                    )
            )
        }

        // Pinned message banner (one per chat, WhatsApp/Telegram pattern,
        // TJ creamy-rose style). Text comes from the loaded real message;
        // if it is older than the loaded page, tap loads older messages.
        val pinnedId = conversation?.pinnedMessageId.orEmpty()
        if (pinnedId.isNotBlank()) {
            val pinnedMsg = messages.firstOrNull { it.id == pinnedId }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().testTag("pinned_message_banner")
            ) {
                Row(
                    modifier = Modifier
                        .clickable {
                            val idx = messages.indexOfFirst { it.id == pinnedId }
                            if (idx >= 0) {
                                scope.launch { listState.animateScrollToItem(idx + 1) }
                            } else {
                                onLoadMoreMessages()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = strings.pinnedMessage,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pinnedMessage,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = pinnedMsg?.let {
                                it.text.ifBlank {
                                    when (it.messageType) {
                                        "voice_note" -> "🎤 Voice message"
                                        "image" -> "📷 Photo"
                                        else -> "Attachment"
                                    }
                                }
                            } ?: "Purana message — tap karke load karo",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onPinMessage("") },
                        modifier = Modifier.size(TjPremiumTokens.IconLg).testTag("unpin_message_button")
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = strings.unpinMessage,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Transparent)
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = ElectricBlue,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                        TjGlassButton(
                            tone = TjGlassTone.PRIMARY,
                            compact = true,
                            onClick = onRetryMessages
                        ) { Text("Retry") }
                    }
                }
                is UiState.Success -> {
                    val displayedMessages = remember(messages, messageSearchQuery) {
                        val q = messageSearchQuery.trim()
                        if (q.isBlank()) messages
                        else messages.filter {
                            it.text.contains(q, ignoreCase = true) ||
                                it.senderName.contains(q, ignoreCase = true)
                        }
                    }
                    if (displayedMessages.isEmpty() && pendingVoiceDurations.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = if (messageSearchQuery.isNotBlank()) "No matching messages" else if (isSavedMessages) strings.savedMessages else "Say hello!",
                            description = if (messageSearchQuery.isNotBlank()) "Try another keyword." else "Messages, photos, videos, and voice notes sync across devices in real time.",
                            accentColor = ElectricBlue,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 700.dp)
                                .align(Alignment.Center),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Older messages load at the top.
                            item(key = "messages_pagination_header") {
                                com.torjanan.tjchatt.ui.components.PaginationFooter(
                                    isLoadingMore = isLoadingMoreMessages,
                                    loadMoreFailed = loadMoreMessagesFailed,
                                    onRetryLoadMore = onRetryLoadMoreMessages
                                )
                            }
                            itemsIndexed(displayedMessages, key = { _, msg -> "${msg.id.ifBlank { "msg" }}" }) { _, msg ->
                                ChatMessageBubble(
                                    message = msg,
                                    currentUserId = currentUserId,
                                    isMine = msg.senderId == currentUserId,
                                    showSenderName = conversation?.groupChat == true,
                                    isPlayingAudio = playingMessageId == msg.id,
                                    onPlayAudioClick = {
                                        AudioNotePlayer.togglePlay(
                                            context = context,
                                            messageId = msg.id,
                                            audioUrl = msg.audioUrl,
                                            audioBase64 = msg.audioBase64
                                        ) { activeId ->
                                            playingMessageId = activeId
                                        }
                                    },
                                    onPhotoClick = { bmp -> fullScreenPhoto = bmp to msg },
                                    onVideoClick = { payload -> fullScreenVideoPayload = payload to msg.senderName },
                                    onLongClick = { actionTargetMessage = msg },
                                    onDownloadClick = { request -> downloadMedia(request) },
                                    onAuthorClick = onAuthorClick,
                                    sharedPreview = sharedPreviews["${msg.sharedContentType}:${msg.sharedContentId}"],
                                    onLoadSharedPreview = onLoadSharedPreview
                                )
                            }
                            itemsIndexed(pendingVoiceDurations, key = { i, d -> "pending_voice_${i}_$d" }) { _, duration ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Surface(shape = RoundedCornerShape(TjPremiumTokens.RadiusMd), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(TjPremiumTokens.IconSm), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("🎤 Voice note bhej raha hai... 0:%02d".format(duration), style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        micNotice?.let { notice ->
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { micNotice = null }, modifier = Modifier.size(TjPremiumTokens.IconLg)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(TjPremiumTokens.IconSm))
                    }
                }
            }
        }

        if (pendingImageUri != null || pendingVideoUri != null) {
            val videoThumbBitmap = remember(pendingVideoMeta?.thumbnailBytes) {
                pendingVideoMeta?.thumbnailBytes?.let { bytes ->
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pendingImageUri != null) {
                        AsyncImage(
                            model = pendingImageUri,
                            contentDescription = "Pending photo attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Photo attached",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .background(EmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            if (videoThumbBitmap != null) {
                                Image(
                                    bitmap = videoThumbBitmap,
                                    contentDescription = "Pending video attachment",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Pending video",
                                    tint = EmeraldNeon
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val meta = pendingVideoMeta
                            Text(
                                text = meta?.displayName?.ifBlank { "Video attached" } ?: "Video attached",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isInspectingVideo) {
                                Text(
                                    text = "Inspecting video...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            } else if (meta != null) {
                                Text(
                                    text = "${VideoUtils.formatVideoDuration(meta.durationMs)} • ${VideoUtils.formatFileSizeMb(meta.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (!isUploadingVideo) {
                        TjGlassIconButton(
                            onClick = {
                                pendingImageUri = null
                                pendingVideoUri = null
                                pendingVideoMeta = null
                                videoInspectError = null
                                onResetVideoUploadState()
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove attachment")
                        }
                    }
                }

                HdQualityToggleChip(
                    hdEnabled = sendInHd,
                    onToggle = { sendInHd = it },
                    enabled = !isUploadingVideo,
                    detailText = pendingVideoMeta?.let {
                        VideoUtils.formatResolution(it.widthPx, it.heightPx).takeIf { r -> r.isNotBlank() }
                    },
                    testTag = "chat_hd_toggle",
                    modifier = Modifier.fillMaxWidth()
                )

                val chatUploadErr = videoInspectError
                if (!chatUploadErr.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Upload error",
                            tint = CallDeclineRed,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = chatUploadErr,
                            style = MaterialTheme.typography.labelSmall,
                            color = CallDeclineRed
                        )
                    }
                }

                if (chatVideoUploadState is VideoUploadState.Preparing ||
                    chatVideoUploadState is VideoUploadState.Uploading ||
                    chatVideoUploadState is VideoUploadState.Error
                ) {
                    TjUploadProgressCard(
                        state = chatVideoUploadState,
                        title = "Sending your video",
                        onCancel = onCancelVideoUpload,
                        onRetry = {
                            val uri = pendingVideoUri
                            if (uri != null && pendingVideoMeta != null && videoInspectError == null) {
                                onSendVideoMessage(uri, messageInput, sendInHd, pendingVideoMeta)
                            }
                        },
                        cancelTestTag = "chat_cancel_video_upload_button",
                        retryTestTag = "chat_retry_video_upload_button",
                        progressTestTag = "chat_video_upload_progress"
                    )
                }
                if (isUploadingPhoto) {
                    TjUploadProgressCard(
                        state = VideoUploadState.Preparing,
                        title = "Sending your photo",
                        onCancel = {
                            // Cancel the real network call too, not just
                            // the coroutine, or the photo still uploads.
                            photoUploadCall?.cancel()
                            photoUploadCall = null
                            photoUploadJob?.cancel()
                            photoUploadJob = null
                            isUploadingPhoto = false
                        },
                        progressTestTag = "chat_photo_upload_progress"
                    )
                }
            }
        }

        replyingToMessage?.let { replyTarget ->
            Surface(
                color = ElectricBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Replying",
                        tint = NeonCyan,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replying to ${replyTarget.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = replyTarget.text.ifBlank {
                                if (replyTarget.messageType == "voice_note") "🎤 Voice message" else "📷 Attachment"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { replyingToMessage = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(TjPremiumTokens.IconSm))
                    }
                }
            }
        }

        val isDark = MaterialTheme.colorScheme.background.red < 0.2f
        Surface(
            color = if (isDark) Color(0xDC0B1124) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                0.9.dp,
                Brush.verticalGradient(
                    if (isDark) listOf(SpecularWhiteHigh, ElectricBlue.copy(alpha = 0.28f), SpecularWhiteLow)
                    else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                )
            ),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
            if (isRecordingAudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassIconButton(
                        onClick = {
                            audioRecorder.cancelRecording()
                            isRecordingAudio = false
                        }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = CallDeclineRed)
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recording voice note • 0:%02d".format(recordingSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val recorded = audioRecorder.stopRecording()
                            isRecordingAudio = false
                            if (recorded != null && conversation != null) {
                                onSendVoiceNote(recorded)
                            } else {
                                micNotice = "Voice note was too short or failed to save."
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send voice note",
                            tint = Color.White
                        )
                    }
                }
            } else {
                // Typing is never blocked while an old chat loads;
                // only sending waits for the conversation document.
                val canCompose = !isUploadingVideo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassIconButton(
                        enabled = canCompose,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("attach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Attach photo",
                            tint = if (canCompose) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TjGlassIconButton(
                        enabled = canCompose,
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier.testTag("attach_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoLibrary,
                            contentDescription = "Attach video",
                            tint = if (canCompose) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        enabled = canCompose,
                        placeholder = {
                            Text(
                                when {
                                    conversation == null -> "Loading chat..."
                                    pendingVideoUri != null -> "Add video caption..."
                                    else -> strings.typeMessage
                                }
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            focusedBorderColor = ElectricBlue.copy(alpha = 0.8f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (messageInput.isBlank() && pendingImageUri == null && pendingVideoUri == null) {
                        IconButton(
                            enabled = canCompose && conversation != null,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginVoiceRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Record voice note",
                                tint = ElectricBlue
                            )
                        }
                    } else {
                        val sendReady = if (pendingVideoUri != null) {
                            conversation != null && canCompose && !isInspectingVideo && videoInspectError == null && pendingVideoMeta != null
                        } else {
                            conversation != null && canCompose && !isUploadingPhoto && !isSendingMessage
                        }
                        IconButton(
                            enabled = sendReady,
                            onClick = {
                                val videoUri = pendingVideoUri
                                val replyPrefix = replyingToMessage?.let { r ->
                                    val snippet = r.text.ifBlank { "Media attachment" }.take(64).replace("\n", " ")
                                    "↩ ${r.senderName}: \"$snippet\"\n"
                                }.orEmpty()
                                val finalMessageText = if (messageInput.isNotBlank() && replyPrefix.isNotBlank()) {
                                    "$replyPrefix${messageInput.trim()}"
                                } else {
                                    messageInput
                                }
                                val photoUri = pendingImageUri
                                if (videoUri != null && sendReady) {
                                    onSendVideoMessage(videoUri, finalMessageText, sendInHd, pendingVideoMeta)
                                    // Push fires on upload success in the
                                    // ViewModel, not at upload start.
                                    replyingToMessage = null
                                } else if (canCompose && photoUri == null) {
                                    // Instant send: clear + push at tap time,
                                    // no send lock. Firestore's local listener
                                    // shows the pending bubble immediately and
                                    // the Worker verifies the real message
                                    // before pushing. On failure restore the
                                    // text if the composer is still empty.
                                    val sentText = finalMessageText
                                    messageInput = ""
                                    replyingToMessage = null
                                    notifyMessagePush(sentText)
                                    onSendMessage(sentText, null, sendInHd, null) { success ->
                                        if (!success && messageInput.isBlank()) {
                                            messageInput = sentText
                                        }
                                    }
                                } else if (canCompose && photoUri != null && !isUploadingPhoto) {
                                    // Cloudinary first; honest error + retry keeps the
                                    // composer intact, no silent base64 fallback.
                                    isUploadingPhoto = true
                                    micNotice = null
                                    photoUploadJob = scope.launch {
                                        tjUploadPhoto(
                                            context, photoUri, hd = sendInHd,
                                            onCallCreated = { photoUploadCall = it }
                                        ).fold(
                                            onSuccess = { photoUrl ->
                                                isUploadingPhoto = false
                                                isSendingMessage = true
                                                onSendMessage(
                                                    finalMessageText, photoUri, sendInHd, photoUrl
                                                ) { success ->
                                                    isSendingMessage = false
                                                    if (success) {
                                                        notifyMessagePush(
                                                            finalMessageText.ifBlank { "📷 Photo" }
                                                        )
                                                        messageInput = ""
                                                        pendingImageUri = null
                                                        replyingToMessage = null
                                                    } else {
                                                        micNotice =
                                                            "Photo message nahi gaya. Dobara send tap karo."
                                                    }
                                                }
                                            },
                                            onFailure = { err ->
                                                isUploadingPhoto = false
                                                micNotice =
                                                    (err.localizedMessage ?: "Photo upload failed.") +
                                                        " Tap send to retry."
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (sendReady) ElectricBlue else MaterialTheme.colorScheme.outline)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
            }
        }
    }

    fullScreenPhoto?.let { (bmp, photoMsg) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = "Photo from ${photoMsg.senderName}",
            downloadUrl = photoMsg.photoUrl,
            downloadBase64 = photoMsg.photoBase64,
            canDownload = true,
            onDismiss = { fullScreenPhoto = null }
        )
    }

    fullScreenVideoPayload?.let { (payload, owner) ->
        FullScreenMediaVideoDialog(
            videoUrl = payload.videoUrl,
            title = "Video from $owner",
            subtitle = payload.caption.takeIf { it.isNotBlank() },
            isHd = payload.hd,
            canDownload = true,
            onDismiss = { fullScreenVideoPayload = null }
        )
    }

    actionTargetMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { actionTargetMessage = null },
            title = { Text("Message Options") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Reactions pill picker: tap same emoji again to remove.
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("chat_reaction_picker"),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ChatReactionLogic.ALLOWED.forEach { emoji ->
                            val mine = msg.reactions[currentUserId] == emoji
                            Surface(
                                shape = CircleShape,
                                color = if (mine) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable {
                                        onReactMessage(msg.id, emoji)
                                        actionTargetMessage = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .clickable {
                                onPinMessage(
                                    if (conversation?.pinnedMessageId == msg.id) "" else msg.id
                                )
                                actionTargetMessage = null
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                            .testTag("pin_message_option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            if (conversation?.pinnedMessageId == msg.id) strings.unpinMessage else strings.pinMessage,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .clickable {
                                replyingToMessage = msg
                                actionTargetMessage = null
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply", tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Reply", style = MaterialTheme.typography.titleSmall)
                    }
                    // Download: only media this chat already shows the
                    // user (photo / chat video / voice note). The same
                    // option is also a visible pill on the media itself.
                    val downloadRequest = chatMessageDownloadRequest(msg)
                    if (downloadRequest != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .clickable {
                                    downloadMedia(downloadRequest)
                                    actionTargetMessage = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = null,
                                tint = EmeraldPrimary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Download to Gallery", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Saved in the TJ CHATT album",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (allConversations.isNotEmpty() && msg.messageType != "voice_note") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .clickable {
                                    forwardCandidateMessage = msg
                                    actionTargetMessage = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Forward to Chat", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (msg.text.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .clickable {
                                    try {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Message", msg.text))
                                        android.widget.Toast.makeText(context, "Copied", android.widget.Toast.LENGTH_SHORT).show()
                                    } catch (_: Throwable) {
                                    }
                                    actionTargetMessage = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy text", tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Copy Text", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (msg.senderId == currentUserId) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .clickable {
                                    deleteCandidateMessage = msg
                                    actionTargetMessage = null
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete message", tint = CallDeclineRed)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Delete for Everyone", style = MaterialTheme.typography.titleSmall, color = CallDeclineRed)
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { actionTargetMessage = null }) { Text("Close") }
            }
        )
    }

    forwardCandidateMessage?.let { msg ->
        val profileMap = remember(allProfiles) { allProfiles.associateBy { it.userId } }
        Dialog(onDismissRequest = { forwardCandidateMessage = null }) {
            Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Forward Message", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg.text.ifBlank { "📷 Attachment" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        itemsIndexed(allConversations, key = { _, c -> "fwd_${c.id}" }) { _, conv ->
                            val isSaved = !conv.groupChat && conv.participantUids.size == 1 && conv.participantUids.first() == currentUserId
                            val pId = conv.participantUids.firstOrNull { it != currentUserId }
                            val label = when {
                                isSaved -> strings.savedMessages
                                conv.groupChat -> conv.title.ifBlank { "Group Chat" }
                                pId != null -> profileMap[pId]?.displayName ?: "TJ Friend"
                                else -> "Chat"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                    .clickable {
                                        onForwardMessage(msg, conv)
                                        forwardCandidateMessage = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (conv.groupChat) Icons.Filled.Group else Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(label, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = { forwardCandidateMessage = null },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Cancel") }
                }
            }
        }
    }

    deleteCandidateMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { deleteCandidateMessage = null },
            title = { Text("Delete Message") },
            text = { Text("Remove this message for everyone in the chat?") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        onDeleteMessage(msg.id)
                        deleteCandidateMessage = null
                    }
                ) {
                    Text("Delete", color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { deleteCandidateMessage = null }) { Text("Cancel") }
            }
        )
    }

    if (showGroupInfoDialog && conversation != null && conversation.groupChat) {
        GroupInfoDialog(
            conversation = conversation,
            currentUserId = currentUserId,
            allProfiles = allProfiles,
            onAuthorClick = onAuthorClick,
            onLeaveGroup = {
                showGroupInfoDialog = false
                onLeaveGroup(conversation) { onBack() }
            },
            onDismiss = { showGroupInfoDialog = false },
            onAddMembers = { selectedIds ->
                onAddGroupMembers(conversation, selectedIds)
                showGroupInfoDialog = false
            }
        )
    }
}

@Composable
private fun GroupInfoDialog(
    conversation: Conversation,
    currentUserId: String,
    allProfiles: List<PublicProfile>,
    onAuthorClick: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onAddMembers: (List<String>) -> Unit,
    onLeaveGroup: () -> Unit = {}
) {
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    val candidates = remember(allProfiles, conversation.participantUids) {
        allProfiles.filter { it.userId != currentUserId && it.userId !in conversation.participantUids }
    }
    val selectedNew = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(conversation.title.ifBlank { "Group Chat" }, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Members (${conversation.participantUids.size}) — tap a name to see profile",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.height(140.dp)) {
                    itemsIndexed(conversation.participantUids.distinct(), key = { _, uid -> "${uid.ifBlank { "uid" }}" }) { _, uid ->
                        val p = profileById[uid]
                        val name = when {
                            uid == currentUserId -> "You"
                            p != null -> p.displayName
                            else -> uid
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onAuthorClick(uid)
                                }
                                .padding(vertical = 3.dp)
                                .testTag("group_member_profile")
                        ) {
                            UserAvatar(
                                displayName = name,
                                avatarUrl = p?.avatarUrl.orEmpty(),
                                avatarBase64 = p?.avatarBase64.orEmpty(),
                                size = TjPremiumTokens.AvatarSm
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                if (candidates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Add Members (group full: ${conversation.participantUids.size}/6)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        itemsIndexed(candidates, key = { _, user -> "${user.userId.ifBlank { "cand" }}" }) { _, user ->
                            val checked = user.userId in selectedNew
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedNew.remove(user.userId)
                                        else if (conversation.participantUids.size + selectedNew.size < 6) {
                                            selectedNew.add(user.userId)
                                        }
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    enabled = checked ||
                                        conversation.participantUids.size + selectedNew.size < 6,
                                    onCheckedChange = { c ->
                                        if (c) {
                                            if (conversation.participantUids.size + selectedNew.size < 6) {
                                                selectedNew.add(user.userId)
                                            }
                                        } else selectedNew.remove(user.userId)
                                    }
                                )
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    onClick = { showLeaveConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_group_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = CallDeclineRed,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leave group", color = CallDeclineRed)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text("Close") }
                    if (selectedNew.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = { onAddMembers(selectedNew.toList()) }
                        ) {
                            Text("Add (${selectedNew.size})")
                        }
                    }
                }
            }
        }
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text("Leave this group?") },
            text = {
                Text(
                    "Group chhorne ke baad naye messages nahi milenge. " +
                        "Dobara join karne ke liye kisi member ko add karna hoga."
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        showLeaveConfirm = false
                        onLeaveGroup()
                    }
                ) { Text("Leave group", color = CallDeclineRed) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { showLeaveConfirm = false }
                ) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    showSenderName: Boolean,
    isPlayingAudio: Boolean,
    onPlayAudioClick: () -> Unit,
    onPhotoClick: (ImageBitmap) -> Unit,
    onVideoClick: (ChatVideoPayload) -> Unit,
    onLongClick: () -> Unit,
    onDownloadClick: (TjDownloadRequest) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    sharedPreview: SharedContentPreview? = null,
    onLoadSharedPreview: (String, String) -> Unit = { _, _ -> }
) {
    LaunchedEffect(message.sharedContentType, message.sharedContentId) {
        if (message.sharedContentType.isNotBlank() && message.sharedContentId.isNotBlank()) {
            onLoadSharedPreview(message.sharedContentType, message.sharedContentId)
        }
    }
    // Visible download for exactly the media this bubble shows.
    val downloadRequest = remember(message) { chatMessageDownloadRequest(message) }
    val photoBitmap = rememberBase64Bitmap(message.photoUrl, message.photoBase64)
    var showFullScreenUrlPhoto by remember { mutableStateOf(false) }
    val videoPayload = remember(message.text, message.messageType) {
        if (message.messageType == "text" || message.messageType.isBlank()) {
            VideoUtils.parseChatVideoText(message.text)
        } else null
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isMine) Color.Transparent else MaterialTheme.colorScheme.surface,
            shape = bubbleShape,
            border = if (isMine) null else BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .then(
                    if (isMine) {
                        Modifier
                            .clip(bubbleShape)
                            .background(Brush.linearGradient(listOf(ElectricBlue, Color(0xFF0096C7))))
                    } else {
                        Modifier
                    }
                )
                .combinedClickable(
                    // Tap does nothing by design (long-press = actions);
                    // no ripple so the bubble never looks like a dead button.
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.padding(11.dp)) {
                if (showSenderName && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = message.senderId.isNotBlank()) {
                                onAuthorClick(message.senderId)
                            }
                            .testTag("chat_sender_name")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                if (message.photoUrl.isNotBlank() || photoBitmap != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TjPhotoImage(
                            photoUrl = message.photoUrl,
                            photoBase64 = message.photoBase64,
                            contentDescription = "Chat image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .combinedClickable(
                                    onClick = {
                                        if (message.photoUrl.isNotBlank()) {
                                            showFullScreenUrlPhoto = true
                                        } else if (photoBitmap != null) {
                                            onPhotoClick(photoBitmap)
                                        }
                                    },
                                    onLongClick = onLongClick
                                )
                        )
                        if (downloadRequest?.kind == TjDownloadKind.IMAGE) {
                            TjDownloadPill(
                                onClick = { onDownloadClick(downloadRequest) },
                                testTag = "chat_photo_download_button",
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            )
                        }
                    }
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
                if (message.sharedContentType.isNotBlank() && message.sharedContentId.isNotBlank()) {
                    val preview = sharedPreview
                    Surface(
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = if (isMine) Color.White.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().testTag("shared_content_card")
                    ) {
                        Column {
                            if (preview != null && !preview.locked && preview.imageUrl.isNotBlank()) {
                                TjPhotoImage(
                                    photoUrl = preview.imageUrl,
                                    photoBase64 = "",
                                    contentDescription = "Shared content",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(150.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = preview?.title ?: "Loading shared content…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (!preview?.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = preview?.subtitle.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isMine) Color.White.copy(alpha = 0.85f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                when (message.messageType) {
                    "voice_note" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .combinedClickable(
                                    enabled = message.hasPlayableVoice,
                                    onClick = { onPlayAudioClick() },
                                    onLongClick = onLongClick
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMine) Color.White.copy(alpha = 0.22f)
                                        else EmeraldPrimary.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        !message.hasPlayableVoice -> Icons.Filled.Mic
                                        isPlayingAudio -> Icons.Filled.Pause
                                        else -> Icons.Filled.PlayArrow
                                    },
                                    contentDescription = if (isPlayingAudio) "Pause voice note" else "Play voice note",
                                    tint = if (isMine) Color.White else EmeraldPrimary,
                                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPlayingAudio) "Playing voice note..." else "Voice Message",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "0:%02d".format(message.durationSec.coerceAtLeast(1L)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (downloadRequest?.kind == TjDownloadKind.AUDIO) {
                                Spacer(modifier = Modifier.width(8.dp))
                                TjDownloadPill(
                                    onClick = { onDownloadClick(downloadRequest) },
                                    testTag = "chat_voice_download_button"
                                )
                            }
                        }
                    }
                    "call_log" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Call log",
                                tint = if (isMine) Color.White else EmeraldPrimary,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    else -> {
                        if (videoPayload != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                        .background(EmeraldDeep)
                                        .combinedClickable(
                                            onClick = { onVideoClick(videoPayload) },
                                            onLongClick = onLongClick
                                        )
                                ) {
                                    if (videoPayload.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = videoPayload.thumbnailUrl,
                                            contentDescription = "Chat video preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play chat video",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    if (videoPayload.hd) {
                                        Surface(
                                            color = EmeraldPrimary,
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "HD",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (videoPayload.durationMs > 0L) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.68f),
                                            shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = VideoUtils.formatVideoDuration(videoPayload.durationMs),
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (downloadRequest?.kind == TjDownloadKind.VIDEO) {
                                        TjDownloadPill(
                                            onClick = { onDownloadClick(downloadRequest) },
                                            testTag = "chat_video_download_button",
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                        )
                                    }
                                }
                                if (videoPayload.caption.isNotBlank()) {
                                    Text(
                                        text = videoPayload.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) {
                        val isSeen = message.seenBy.any { it != currentUserId }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (message.hasPendingWrites) Icons.Filled.Check else Icons.Filled.DoneAll,
                            contentDescription = when {
                                message.hasPendingWrites -> "Sending"
                                isSeen -> "Seen"
                                else -> "Sent/Delivered"
                            },
                            tint = when {
                                message.hasPendingWrites -> Color.White.copy(alpha = 0.65f)
                                isSeen -> EmeraldNeon
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        if (message.messageType != "call_log") {
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = when {
                                    message.hasPendingWrites -> "Sending"
                                    isSeen -> "Seen"
                                    else -> "Sent/Delivered"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSeen) EmeraldNeon else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }
    }
    // Reactions pill under the bubble (Telegram pattern, TJ style).
    val reactionSummary = ChatReactionLogic.summary(message.reactions)
    if (reactionSummary.isNotEmpty()) {
        Spacer(modifier = Modifier.height(2.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.testTag("chat_reactions_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reactionSummary.forEach { (emoji, count) ->
                    Text(
                        text = if (count > 1) "$emoji $count" else emoji,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (message.reactions[currentUserId] == emoji) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
    if (showFullScreenUrlPhoto) {
        FullScreenPhotoUrlDialog(
            photoUrl = message.photoUrl,
            photoBase64 = message.photoBase64,
            title = "Photo from ${message.senderName}",
            canDownload = true,
            onDismiss = { showFullScreenUrlPhoto = false }
        )
    }
}

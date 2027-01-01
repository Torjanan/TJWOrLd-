package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjLengthCounter
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.components.tjInnerBubbleBorder
import com.torjanan.tjchatt.ui.components.tjSheetColor
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.text.font.FontStyle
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
import com.torjanan.tjchatt.core.AppStrings
import com.torjanan.tjchatt.core.localizedCallLogText
import com.torjanan.tjchatt.core.ChatVideoPayload
import com.torjanan.tjchatt.core.LocalAppStrings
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
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.chatMessageDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.TjGlassPanel
import com.torjanan.tjchatt.ui.components.TjQuickActionTile
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjSummaryStat
import com.torjanan.tjchatt.ui.components.TjGroupMark
import com.torjanan.tjchatt.ui.components.TjRadialOrbItem
import com.torjanan.tjchatt.ui.components.TjRadialOrbMenu
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.ui.theme.TjSceneDC0B1124
import com.torjanan.tjchatt.ui.theme.RoseDeep

/**
 * Stored chat-list preview canonical English mein hota hai (sender jo bhi ho);
 * receiver ko us ki apni zuban mein dikhao, asal message text waisa hi.
 */
private fun localizedChatPreview(raw: String, strings: AppStrings): String {
    val callLog = localizedCallLogText(raw, strings)
    if (callLog != raw) return callLog
    val voice = Regex("""^🎤 Voice Note \((\d+)s\)$""").matchEntire(raw)
    if (voice != null) {
        return strings.voiceNotePreview.format(voice.groupValues[1].toLongOrNull() ?: 0L)
    }
    return when (raw) {
        "Message deleted" -> strings.messageDeletedPreview
        "Group created" -> strings.groupCreatedPreview
        "Start chatting on TJ CHATT" -> strings.startChattingPreview
        "Personal cloud notes & voice memos" -> strings.personalNotesPreview
        "📷 Photo" -> strings.photoPreviewLabel
        "🎥 Video" -> strings.videoPreviewLabel
        "🎥 [HD] Video" -> strings.videoHdPreviewLabel
        else -> raw
    }
}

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
    // Conversation rows keep the partner's real name/photo even when
    // blocked (old chat stays recognisable); Calls/New Chat keep using
    // the blocked-filtered [profiles] list.
    conversationProfiles: List<PublicProfile> = profiles,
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
    onRetryLoadMoreConversations: () -> Unit = {},
    acceptedFriendIds: Set<String> = emptySet(),
    onVoiceCall: (PublicProfile) -> Unit = {},
    onVideoCall: (PublicProfile) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }
    var chatFilterQuery by rememberSaveable { mutableStateOf("") }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val profileById = remember(conversationProfiles) { conversationProfiles.associateBy { it.userId } }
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
    val activeSection = if (selectedTab == 2) TjUniverseSection.CALLS else TjUniverseSection.CHATS
    val activeAccent = if (selectedTab == 2) RoyalSapphireDeep else PearlLavenderDeep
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CreamySoft.copy(alpha = 0.85f),
                        PearlLavenderSoft.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = strings.tabInbox,
                subtitle = if (selectedTab == 2) strings.voiceVideoCallsSubtitle else strings.chatsGroupsSubtitle,
                showLogo = true,
                section = activeSection,
                // Mix 1: sapphire top, pearl bubbles neeche.
                colour = TjScreenColour.ROYAL_SAPPHIRE,
                actions = {
                    OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    TjGlassIconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = RoyalSapphireDeep
                        )
                    }
                    TjGlassIconButton(
                        onClick = { showCreateGroupDialog = true },
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = strings.createGroup,
                            tint = RoyalSapphireDeep
                        )
                    }
                }
            )

            // NAYA STRUCTURE Batch 1 (Chats): header ke neeche summary
            // + quick-action panel, phir tabs, phir search, phir
            // section-header wali list. Pehle header ke foran baad
            // tabs/search thay, koi summary/action hissa nahi tha.
            val allConversations = (conversationsState as? UiState.Success)?.data.orEmpty()
            TjGlassPanel(
                accent = RoyalSapphireDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                    .testTag("inbox_summary_panel")
            ) {
                Column(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        TjSummaryStat(
                            value = allConversations.size.toString(),
                            label = strings.allChats,
                            accent = RoyalSapphireDeep,
                            modifier = Modifier.weight(1f)
                        )
                        TjSummaryStat(
                            value = unreadByConversation.values.sum().toString(),
                            label = strings.headerNotifications,
                            accent = RoseDeep,
                            modifier = Modifier.weight(1f)
                        )
                        TjSummaryStat(
                            value = allConversations.count { it.groupChat }.toString(),
                            label = strings.groups,
                            accent = AquaMintDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TjQuickActionTile(
                            icon = Icons.Filled.ChatBubble,
                            label = strings.newChatLabel,
                            accent = RoseDeep,
                            onClick = { showNewChatDialog = true },
                            modifier = Modifier.weight(1f),
                            testTag = "inbox_quick_new_chat"
                        )
                        TjQuickActionTile(
                            icon = Icons.Filled.GroupAdd,
                            label = strings.createGroup,
                            accent = RoyalSapphireDeep,
                            onClick = { showCreateGroupDialog = true },
                            modifier = Modifier.weight(1f),
                            testTag = "inbox_quick_create_group"
                        )
                        TjQuickActionTile(
                            icon = Icons.Filled.Bookmark,
                            label = strings.savedMessages,
                            accent = AquaMintDeep,
                            onClick = onOpenSavedMessages,
                            modifier = Modifier.weight(1f),
                            testTag = "inbox_quick_saved"
                        )
                        TjQuickActionTile(
                            icon = Icons.Filled.Call,
                            label = strings.tabCalls,
                            accent = PearlLavenderDeep,
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.weight(1f),
                            testTag = "inbox_quick_calls"
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                TjSegmentedTabs(
                    tabs = listOf(strings.allChats, strings.groups, strings.tabCalls),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    activeColor = activeAccent,
                    colours = listOf(
                        TjScreenColours.Chats,
                        TjScreenColour.AQUA_MINT,
                        TjScreenColour.ROYAL_SAPPHIRE
                    ),
                    testTags = listOf("inbox_tab_messages", "inbox_tab_groups", "inbox_tab_calls")
                )

                if (selectedTab != 2) {
                    OutlinedTextField(
                        value = chatFilterQuery,
                        onValueChange = { chatFilterQuery = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Search),
                        placeholder = { Text(strings.searchChats) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = strings.filterChats,
                                tint = RoyalSapphireDeep
                            )
                        },
                        trailingIcon = {
                            if (chatFilterQuery.isNotBlank()) {
                                IconButton(onClick = { chatFilterQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.clearFilter)
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalSapphireDeep,
                            unfocusedBorderColor = PearlLavenderDeep.copy(alpha = 0.35f),
                            focusedContainerColor = CreamySoft.copy(alpha = 0.9f),
                            unfocusedContainerColor = CreamySoft.copy(alpha = 0.75f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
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
                        // Calls tab (Notifications home feed par hai, yahan nahi)
                        CallsHubScreen(
                            currentUserId = currentUserId,
                            isOffline = isOffline,
                            profiles = profiles,
                            acceptedFriendIds = acceptedFriendIds,
                            notificationsState = notificationsState,
                            onBack = {},
                            onVoiceCall = onVoiceCall,
                            onVideoCall = onVideoCall,
                            onAuthorClick = onAuthorClick,
                            showHeader = false
                        )
                    } else {
                    when (conversationsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = PearlLavenderDeep)
                            }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                title = strings.messagesLoadError,
                                description = conversationsState.message,
                                accentColor = PearlLavenderDeep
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
                                    bottom = 68.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                            ) {
                                if (selectedTab == 0 && !hasSavedThread) {
                                    item(key = "saved_messages_shortcut") {
                                        TjGlassBubbleCard(
                                            colour = TjScreenColour.AQUA_MINT,
                                            onClick = { onOpenSavedMessages() }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(listOf(AquaMintDeep, RoyalSapphireDeep))
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Bookmark,
                                                        contentDescription = strings.savedMessages,
                                                        tint = Color.White
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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

                                item(key = "inbox_list_section") {
                                    TjSectionHeader(
                                        title = if (selectedTab == 1) strings.groups else strings.allChats,
                                        accent = PearlLavenderDeep,
                                        count = list.size
                                    )
                                }
                                if (list.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = if (selectedTab == 1) Icons.Filled.Group else Icons.AutoMirrored.Filled.Chat,
                                            title = if (selectedTab == 1) strings.noGroupChatsYet else strings.noConversationsYet,
                                            description = if (selectedTab == 1) {
                                                strings.firstGroupHint
                                            } else {
                                                strings.firstMessageHint
                                            },
                                            actionLabel = if (selectedTab == 1) {
                                                strings.createGroup
                                            } else {
                                                strings.newChatLabel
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
                                            conv.groupChat -> conv.title.ifBlank { strings.groupChatLabel }
                                            partner != null -> partner.displayName
                                            else -> strings.tjFriend
                                        }
                                        TjGlassBubbleCard(
                                            colour = TjScreenColours.Chats,
                                            onClick = { onOpenConversation(conv.id) }
                                        ) {
                                            // NAYA card structure: left rose-gold
                                            // accent bar (unread par rose, warna
                                            // halki), avatar, phir title+time-pill
                                            // aur preview+unread-badge ki do rows.
                                            Row(
                                                modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .height(52.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(
                                                            Brush.verticalGradient(
                                                                if (unreadCount > 0) {
                                                                    listOf(RosePrimary, TjGold)
                                                                } else {
                                                                    listOf(
                                                                        PearlLavenderDeep.copy(alpha = 0.35f),
                                                                        AquaMintDeep.copy(alpha = 0.35f)
                                                                    )
                                                                }
                                                            )
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                when {
                                                    isSavedMessages -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(50.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    Brush.linearGradient(listOf(AquaMintDeep, RoyalSapphireDeep))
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
                                                        TjGroupMark(
                                                            size = 50.dp,
                                                            contentDescription = displayTitle
                                                        )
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
                                                                isOnline = partnerId != null && profiles.any { it.userId == partnerId } && partner?.isReallyOnline() == true
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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
                                                        Surface(
                                                            color = if (unreadCount > 0) RoseDeep else PearlLavenderDeep.copy(alpha = 0.14f),
                                                            shape = RoundedCornerShape(50)
                                                        ) {
                                                            Text(
                                                                text = formatRelativeTime(conv.lastMessageAt ?: conv.updatedAt),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (unreadCount > 0) Color.White else PearlLavenderDeep,
                                                                modifier = Modifier.padding(
                                                                    horizontal = TjPremiumTokens.SpaceSm,
                                                                    vertical = 2.dp
                                                                )
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        modifier = Modifier.weight(1f),
                                                        text = when {
                                                            otherTyping -> strings.typingLabel
                                                            conv.groupChat -> strings.membersCount.format(conv.participantUids.size.toString()) + " • " + localizedChatPreview(conv.lastMessageText, strings)
                                                            else -> if (conv.lastMessageText.isBlank()) strings.tapStartChatting else localizedChatPreview(conv.lastMessageText, strings)
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        // Deleted preview naram italic —
                                                        // asal message se alag nazar aye.
                                                        fontStyle = if (!otherTyping && conv.lastMessageText == "Message deleted") {
                                                            FontStyle.Italic
                                                        } else {
                                                            FontStyle.Normal
                                                        },
                                                        fontWeight = if (otherTyping || unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (otherTyping) PearlLavenderDeep else if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (unreadCount > 0) {
                                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                                        Surface(
                                                            color = TjGoldDeep,
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.testTag("inbox_unread_badge_${conv.id}")
                                                        ) {
                                                            Text(
                                                                text = if (unreadCount > 99) "99+" else "$unreadCount",
                                                                color = Color.White,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(
                                                                    horizontal = TjPremiumTokens.SpaceSm,
                                                                    vertical = TjPremiumTokens.SpaceXs
                                                                )
                                                            )
                                                        }
                                                    }
                                                    }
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
            // Chatting floating icon (Abdul 2026-12-31 sahi karo): VVIP
            // rose-glass pill, dock ke upar safe margin, tap = New Chat.
            Surface(
                color = AquaMintDeep,
                shape = RoundedCornerShape(50),
                shadowElevation = 16.dp,
                border = BorderStroke(1.2.dp, TjGold.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = TjPremiumTokens.SpaceMd, bottom = 10.dp)
                    .clickable { showNewChatDialog = true }
                    .testTag("new_chat_fab")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubble,
                        contentDescription = strings.startNewChat,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.newChatLabel,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (showNewChatDialog) {
        Dialog(onDismissRequest = { showNewChatDialog = false }) {
            Card(
                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                colors = CardDefaults.cardColors(containerColor = tjSheetColor(TjScreenColours.NewChat)),
                modifier = Modifier.tjInnerBubbleBorder(TjScreenColours.NewChat)
            ) {
                Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                    Text(strings.startNewChat, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            showNewChatDialog = false
                            onOpenSavedMessages()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = AquaMintDeep)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.savedMessages)
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    if (otherUsers.isEmpty()) {
                        Text(
                            text = strings.noOtherUsersYet,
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
                                        .padding(vertical = TjPremiumTokens.SpaceSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        displayName = user.displayName,
                                        avatarUrl = user.avatarUrl,
                                        avatarBase64 = user.avatarBase64,
                                        size = TjPremiumTokens.AvatarMd,
                                        isOnline = user.isReallyOnline()
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = { showNewChatDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(strings.close)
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
    onDeleteGroup: (Conversation, () -> Unit) -> Unit = { _, _ -> },
    blockedUserIds: Set<String> = emptySet(),
    isLoadingMoreMessages: Boolean = false,
    loadMoreMessagesFailed: Boolean = false,
    onRetryLoadMoreMessages: () -> Unit = {},
    onRetryMessages: () -> Unit = {},
    sharedPreviews: Map<String, SharedContentPreview> = emptyMap(),
    onLoadSharedPreview: (String, String) -> Unit = { _, _ -> },
    onOpenSharedContent: (String, String) -> Unit = { _, _ -> }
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
    BackHandler { if (showSearchBar) showSearchBar = false else onBack() }
    var messageSearchQuery by rememberSaveable { mutableStateOf("") }
    var showGroupInfoDialog by remember { mutableStateOf(false) }
    var showAttachOrbs by remember { mutableStateOf(false) }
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

    // Typing write sirf state badalne par: har harf par Firestore write
    // free quota kha jata tha (100 harf = ~100 writes). True aik dafa,
    // phir 2.5s khamoshi par false.
    var typingSent by remember(conversation?.id) { mutableStateOf(false) }
    LaunchedEffect(messageInput, conversation?.id) {
        if (conversation == null || conversation.participantUids.size <= 1) return@LaunchedEffect
        if (messageInput.isNotBlank()) {
            if (!typingSent) {
                typingSent = true
                onTypingChanged(true)
            }
            delay(2500L)
            typingSent = false
            onTypingChanged(false)
        } else if (typingSent) {
            typingSent = false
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
    // Search filter lives here (not inside the list branch) so the
    // pinned banner and auto-scroll index the SAME list the
    // LazyColumn shows — indexing the full list while searching
    // scrolled to the wrong message.
    val displayedMessages = remember(messages, messageSearchQuery) {
        val q = messageSearchQuery.trim()
        if (q.isBlank()) messages
        else messages.filter {
            it.text.contains(q, ignoreCase = true) ||
                it.senderName.contains(q, ignoreCase = true)
        }
    }
    val searchActive = messageSearchQuery.isNotBlank()
    com.torjanan.tjchatt.ui.components.LoadMoreNearTopEffect(listState) {
        onLoadMoreMessages()
    }
    // Scroll to bottom on open / new message only — not when older
    // messages prepend via pagination, and never while searching
    // (the user is reading matches, a new message must not yank
    // the list away). Index comes from the displayed list.
    LaunchedEffect(messages.lastOrNull()?.id, pendingVoiceDurations.size) {
        if (!searchActive && displayedMessages.isNotEmpty()) {
            // +1 for the pagination header item at the top.
            listState.animateScrollToItem(
                displayedMessages.lastIndex + 1 + pendingVoiceDurations.size
            )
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
        conversation == null -> strings.chatTitle
        isSavedMessages -> strings.savedMessages
        conversation.groupChat -> conversation.title.ifBlank { strings.groupChatLabel }
        partner != null -> partner.displayName
        else -> "TJ Friend"
    }
    val subtitle = when {
        otherTyping -> "typing..."
        isSavedMessages -> strings.cloudNotes
        conversation?.groupChat == true -> strings.membersTapHint.format(conversation.participantUids.size)
        partner?.isReallyOnline() == true -> strings.onlineLabel
        else -> strings.offlineLabel
    }

    val chatDark = MaterialTheme.colorScheme.isDark
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.ChatDetail))
            .imePadding()
    ) {
        // Batch 3: chat header ab kinaron se hata floating
        // creamy-rose glass panel hai, poori chaudi patti nahi.
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
                .border(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            RosePrimary.copy(alpha = 0.55f),
                            TjGold.copy(alpha = 0.7f),
                            PearlLavender.copy(alpha = 0.5f)
                        )
                    ),
                    RoundedCornerShape(TjPremiumTokens.RadiusLg)
                )
                .background(
                    Brush.verticalGradient(
                        if (chatDark) {
                            listOf(
                                PearlLavenderInk.copy(alpha = 0.92f),
                                PearlLavenderDeep.copy(alpha = 0.85f)
                            )
                        } else {
                            listOf(
                                PearlLavenderSoft.copy(alpha = 0.97f),
                                CreamySoft.copy(alpha = 0.97f),
                                PearlLavenderSoft.copy(alpha = 0.9f)
                            )
                        }
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = if (chatDark) Color.White.copy(alpha = 0.14f)
                    else CreamySoft.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, TjGold.copy(alpha = 0.6f)),
                    shadowElevation = 5.dp,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = if (chatDark) CreamySoft else PearlLavenderInk,
                            modifier = Modifier.size(TjPremiumTokens.IconMd)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                        .padding(vertical = TjPremiumTokens.SpaceXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        isSavedMessages -> {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(CreamySoft, AquaMint.copy(alpha = 0.65f))
                                        )
                                    )
                                    .border(1.2.dp, TjGold.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Bookmark,
                                    contentDescription = title,
                                    tint = AquaMintDeep
                                )
                            }
                        }
                        conversation?.groupChat == true -> {
                            TjGroupMark(size = 42.dp, contentDescription = title)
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
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (chatDark) CreamySoft else PearlLavenderInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (otherTyping) {
                                TjGoldDeep
                            } else if (chatDark) {
                                PearlLavenderSoft
                            } else {
                                PearlLavenderDeep
                            },
                            fontWeight = if (otherTyping) FontWeight.Bold else FontWeight.Normal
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
                        contentDescription = strings.searchMessages,
                        tint = LocalContentColor.current
                    )
                }
                if (conversation?.groupChat == true) {
                    TjGlassIconButton(onClick = { showGroupInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = strings.manageGroup,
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
                            contentDescription = strings.videoCall,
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
                            contentDescription = strings.voiceCall,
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
                    placeholder = { Text(strings.headerSearch, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = PearlLavenderDeep)
                    },
                    trailingIcon = {
                        if (messageSearchQuery.isNotBlank()) {
                            IconButton(onClick = { messageSearchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.clearLabel, tint = PearlLavenderDeep)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PearlLavenderDeep,
                        unfocusedBorderColor = PearlLavender.copy(alpha = 0.7f),
                        focusedContainerColor = CreamySoft.copy(alpha = 0.9f),
                        unfocusedContainerColor = CreamySoft.copy(alpha = 0.75f)
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                PearlLavender.copy(alpha = 0.7f),
                                TjGold.copy(alpha = 0.8f),
                                PearlLavender.copy(alpha = 0.7f),
                                Color.Transparent
                            )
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
                color = PearlLavenderSoft.copy(alpha = 0.85f),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.6f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                    .testTag("pinned_message_banner")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    TjGold.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .clickable {
                            val displayedIdx =
                                displayedMessages.indexOfFirst { it.id == pinnedId }
                            val fullIdx = messages.indexOfFirst { it.id == pinnedId }
                            when {
                                displayedIdx >= 0 -> scope.launch {
                                    listState.animateScrollToItem(displayedIdx + 1)
                                }
                                // Pinned message search filter mein
                                // chhupa hai: search saaf karo, phir
                                // poori list ke index par scroll karo.
                                fullIdx >= 0 -> scope.launch {
                                    messageSearchQuery = ""
                                    showSearchBar = false
                                    delay(60L)
                                    listState.animateScrollToItem(fullIdx + 1)
                                }
                                else -> onLoadMoreMessages()
                            }
                        }
                        .padding(
                            horizontal = TjPremiumTokens.ScreenPadding,
                            vertical = TjPremiumTokens.SpaceSm
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = strings.pinnedMessage,
                        tint = TjGoldDeep,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pinnedMessage,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PearlLavenderDeep
                        )
                        Text(
                            text = pinnedMsg?.let {
                                when (it.messageType) {
                                    "voice_note" -> strings.voiceMessageWithDuration.format(it.durationSec.coerceAtLeast(1L))
                                    "image" -> it.text.ifBlank { strings.photoPreviewLabel }
                                    else -> it.text.ifBlank { strings.attachmentLabel }
                                }
                            } ?: strings.pinnedOldMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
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
                        color = PearlLavenderDeep,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(TjPremiumTokens.ScreenPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                        TjGlassButton(
                            tone = TjGlassTone.PRIMARY,
                            compact = true,
                            onClick = onRetryMessages
                        ) { Text(strings.retry) }
                    }
                }
                is UiState.Success -> {
                    if (displayedMessages.isEmpty() && pendingVoiceDurations.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = if (messageSearchQuery.isNotBlank()) strings.noMatchingMessages else if (isSavedMessages) strings.savedMessages else strings.sayHelloLabel,
                            description = if (messageSearchQuery.isNotBlank()) strings.tryAnotherKeyword else strings.messagesSyncDesc,
                            accentColor = PearlLavenderDeep,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 700.dp)
                                .align(Alignment.Center),
                            contentPadding = PaddingValues(TjPremiumTokens.SpaceMd),
                            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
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
                                    onLoadSharedPreview = onLoadSharedPreview,
                                    onOpenSharedContent = onOpenSharedContent
                                )
                            }
                            itemsIndexed(pendingVoiceDurations, key = { i, d -> "pending_voice_${i}_$d" }) { _, duration ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Surface(shape = RoundedCornerShape(24.dp), color = PearlLavenderSoft, border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f)), shadowElevation = 5.dp) {
                                        Row(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm), verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(TjPremiumTokens.IconSm), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(strings.sendingVoiceNote.format(duration), style = MaterialTheme.typography.bodyMedium)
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
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { micNotice = null }, modifier = Modifier.size(TjPremiumTokens.IconLg)) {
                        Icon(Icons.Filled.Close, contentDescription = strings.dismissLabel, modifier = Modifier.size(TjPremiumTokens.IconSm))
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
                    .background(PearlLavenderSoft.copy(alpha = 0.65f))
                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pendingImageUri != null) {
                        AsyncImage(
                            model = pendingImageUri,
                            contentDescription = strings.pendingPhotoAttachment,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = strings.photoAttached,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .background(PearlLavenderInk),
                            contentAlignment = Alignment.Center
                        ) {
                            if (videoThumbBitmap != null) {
                                Image(
                                    bitmap = videoThumbBitmap,
                                    contentDescription = strings.pendingVideoAttachment,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = strings.pendingVideo,
                                    tint = PearlLavenderSoft
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Column(modifier = Modifier.weight(1f)) {
                            val meta = pendingVideoMeta
                            Text(
                                text = meta?.displayName?.ifBlank { strings.videoAttachedLabel } ?: strings.videoAttachedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isInspectingVideo) {
                                Text(
                                    text = strings.inspectingVideo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PearlLavenderDeep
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
                            Icon(Icons.Filled.Close, contentDescription = strings.removeAttachment)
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
                            contentDescription = strings.uploadError,
                            tint = CallDeclineRed,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                        title = strings.sendingYourVideo,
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
                        title = strings.sendingYourPhoto,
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
                color = PearlLavenderSoft.copy(alpha = 0.88f),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.6f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = strings.replyingLabel,
                        tint = PearlLavenderDeep,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.replyingTo.format(replyTarget.senderName),
                            style = MaterialTheme.typography.labelSmall,
                            color = PearlLavenderDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (replyTarget.messageType == "voice_note") {
                                strings.voiceMessageWithDuration.format(replyTarget.durationSec.coerceAtLeast(1L))
                            } else {
                                replyTarget.text.ifBlank { strings.attachmentLabel }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { replyingToMessage = null },
                        modifier = Modifier.size(TjPremiumTokens.TouchTarget)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancelReply, modifier = Modifier.size(TjPremiumTokens.IconSm))
                    }
                }
            }
        }

        val isDark = MaterialTheme.colorScheme.background.red < 0.2f
        Surface(
            color = if (isDark) TjSceneDC0B1124 else CreamySoft.copy(alpha = 0.97f),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    if (isDark) listOf(SpecularWhiteHigh, PearlLavender.copy(alpha = 0.4f), SpecularWhiteLow)
                    else listOf(PearlLavender.copy(alpha = 0.65f), TjGold.copy(alpha = 0.5f))
                )
            ),
            // Batch 3: composer ab floating dock hai — chaaron
            // kinaron se hata, gol glass panel.
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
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
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassIconButton(
                        onClick = {
                            audioRecorder.cancelRecording()
                            isRecordingAudio = false
                        }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.cancelRecording, tint = CallDeclineRed)
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.recordingVoiceNote.format(recordingSeconds),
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
                            .background(Brush.linearGradient(listOf(PearlLavenderDeep, PearlLavenderInk)))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.sendVoiceNote,
                            tint = Color.White
                        )
                    }
                }
            } else {
                // Typing is never blocked while an old chat loads;
                // only sending waits for the conversation document.
                val canCompose = !isUploadingVideo
                AnimatedVisibility(
                    visible = showAttachOrbs,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    TjRadialOrbMenu(
                        items = listOf(
                            TjRadialOrbItem(
                                label = strings.attachPhoto,
                                icon = Icons.Filled.Image,
                                colour = TjScreenColour.PEARL_LAVENDER,
                                testTag = "attach_photo_button",
                                enabled = canCompose
                            ) {
                                showAttachOrbs = false
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            TjRadialOrbItem(
                                label = strings.attachVideo,
                                icon = Icons.Filled.VideoLibrary,
                                colour = TjScreenColour.ROYAL_SAPPHIRE,
                                testTag = "attach_video_button",
                                enabled = canCompose
                            ) {
                                showAttachOrbs = false
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            TjRadialOrbItem(
                                label = strings.recordVoiceNote,
                                icon = Icons.Filled.Mic,
                                colour = TjScreenColour.SUNSET_CORAL,
                                testTag = "attach_voice_button",
                                enabled = canCompose && conversation != null
                            ) {
                                showAttachOrbs = false
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginVoiceRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gold + orb: radial attachment menu kholta/band karta hai.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(CreamySoft, PearlLavenderSoft, TjGold.copy(alpha = 0.55f))
                                )
                            )
                            .border(1.3.dp, TjGold.copy(alpha = 0.85f), CircleShape)
                            .clickable(enabled = canCompose) { showAttachOrbs = !showAttachOrbs }
                            .testTag("attach_orb_button")
                    ) {
                        Icon(
                            imageVector = if (showAttachOrbs) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = strings.attachLabel,
                            tint = if (canCompose) TjGoldDeep
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                    OutlinedTextField(
                        value = messageInput,
                        // Rules had 2000: input wahi rukta hai, counter
                        // creamy-rose pill mein hamesha dikhta hai.
                        onValueChange = { if (it.length <= 2000) messageInput = it },
                        supportingText = {
                            if (messageInput.isNotEmpty()) {
                                TjLengthCounter(messageInput.trim().length, 2000)
                            }
                        },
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
                            focusedContainerColor = PearlLavenderSoft.copy(alpha = 0.55f),
                            unfocusedContainerColor = PearlLavenderSoft.copy(alpha = 0.4f),
                            focusedBorderColor = PearlLavenderDeep,
                            unfocusedBorderColor = PearlLavender.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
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
                                .background(Brush.radialGradient(listOf(CreamySoft, PearlLavenderSoft)))
                                .border(1.2.dp, TjGold.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = strings.recordVoiceNote,
                                tint = SunsetCoralDeep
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
                                    val snippet = r.text.ifBlank { strings.mediaAttachmentLabel }.take(64).replace("\n", " ")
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
                                .background(
                                    if (sendReady) {
                                        Brush.linearGradient(
                                            listOf(PearlLavenderDeep, PearlLavenderInk)
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.outline,
                                                MaterialTheme.colorScheme.outline
                                            )
                                        )
                                    }
                                )
                                .border(1.2.dp, TjGold.copy(alpha = 0.75f), CircleShape)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = strings.sendMessageLabel,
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
            title = strings.photoFrom.format(photoMsg.senderName),
            downloadUrl = photoMsg.photoUrl,
            downloadBase64 = photoMsg.photoBase64,
            canDownload = true,
            onDismiss = { fullScreenPhoto = null }
        )
    }

    fullScreenVideoPayload?.let { (payload, owner) ->
        FullScreenMediaVideoDialog(
            videoUrl = payload.videoUrl,
            title = strings.videoFrom.format(owner),
            subtitle = payload.caption.takeIf { it.isNotBlank() },
            isHd = payload.hd,
            canDownload = true,
            onDismiss = { fullScreenVideoPayload = null }
        )
    }

    actionTargetMessage?.let { msg ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.NewChat),
            onDismissRequest = { actionTargetMessage = null },
            title = { Text(strings.messageOptions) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                    // Reactions pill picker: tap same emoji again to remove.
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("chat_reaction_picker"),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ChatReactionLogic.ALLOWED.forEach { emoji ->
                            val mine = msg.reactions[currentUserId] == emoji
                            Surface(
                                shape = CircleShape,
                                color = if (mine) PearlLavenderSoft
                                    else CreamySoft,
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
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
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
                            .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm)
                            .testTag("pin_message_option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = TjGoldDeep)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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
                            .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = strings.reply, tint = PearlLavenderDeep)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                        Text(strings.reply, style = MaterialTheme.typography.titleSmall)
                    }
                    if (msg.senderId != currentUserId && effectiveConversationId.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                .clickable {
                                    com.torjanan.tjchatt.ui.components.ReportLauncher.request(
                                        com.torjanan.tjchatt.data.repository.ReportTarget(
                                            targetType = "message",
                                            targetId = msg.id,
                                            parentType = "conversation",
                                            parentId = effectiveConversationId,
                                            reportedUserId = msg.senderId,
                                            label = msg.senderName
                                        )
                                    )
                                    actionTargetMessage = null
                                }
                                .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm)
                                .testTag("report_message_option"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Flag,
                                contentDescription = null,
                                tint = com.torjanan.tjchatt.ui.components.TjReportOrange
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Text(
                                strings.report,
                                style = MaterialTheme.typography.titleSmall,
                                color = com.torjanan.tjchatt.ui.components.TjReportOrange
                            )
                        }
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
                                .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = null,
                                tint = AquaMintDeep
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Column {
                                Text(strings.downloadToGallery, style = MaterialTheme.typography.titleSmall)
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
                                .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null, tint = PearlLavenderDeep)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Text(strings.forwardToChat, style = MaterialTheme.typography.titleSmall)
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
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText(strings.message, msg.text))
                                        android.widget.Toast.makeText(context, strings.copied, android.widget.Toast.LENGTH_SHORT).show()
                                    } catch (_: Throwable) {
                                    }
                                    actionTargetMessage = null
                                }
                                .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = strings.copyText, tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Text(strings.copyText, style = MaterialTheme.typography.titleSmall)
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
                                .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = strings.deleteMessageLabel, tint = CallDeclineRed)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Text(strings.deleteForEveryone, style = MaterialTheme.typography.titleSmall, color = CallDeclineRed)
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { actionTargetMessage = null }) { Text(strings.close) }
            }
        )
    }

    forwardCandidateMessage?.let { msg ->
        val profileMap = remember(allProfiles) { allProfiles.associateBy { it.userId } }
        Dialog(onDismissRequest = { forwardCandidateMessage = null }) {
            Card(
                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                colors = CardDefaults.cardColors(containerColor = CreamySoft),
                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                    Text(strings.forwardMessageLabel, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = msg.text.ifBlank { strings.attachmentLabel },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        itemsIndexed(allConversations, key = { _, c -> "fwd_${c.id}" }) { _, conv ->
                            val isSaved = !conv.groupChat && conv.participantUids.size == 1 && conv.participantUids.first() == currentUserId
                            val pId = conv.participantUids.firstOrNull { it != currentUserId }
                            val label = when {
                                isSaved -> strings.savedMessages
                                conv.groupChat -> conv.title.ifBlank { strings.groupChatLabel }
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
                                    .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (conv.groupChat) {
                                    TjGroupMark(size = 36.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = PearlLavenderDeep,
                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                    )
                                }
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(label, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = { forwardCandidateMessage = null },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text(strings.cancel) }
                }
            }
        }
    }

    deleteCandidateMessage?.let { msg ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.NewChat),
            onDismissRequest = { deleteCandidateMessage = null },
            title = { Text(strings.deleteMessageTitle) },
            text = { Text(strings.deleteMessageBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        onDeleteMessage(msg.id)
                        deleteCandidateMessage = null
                    }
                ) {
                    Text(strings.delete, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { deleteCandidateMessage = null }) { Text(strings.cancel) }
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
            blockedUserIds = blockedUserIds,
            onDeleteGroup = {
                showGroupInfoDialog = false
                onDeleteGroup(conversation) { onBack() }
            },
            onDismiss = { showGroupInfoDialog = false },
            onAddMembers = { selectedIds ->
                onAddGroupMembers(conversation, selectedIds)
                showGroupInfoDialog = false
            }
        )
    }
}


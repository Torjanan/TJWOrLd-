package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.TjPremiumSkeletonRows
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.TjAccentBar
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatBand
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColours

/**
 * Sunset Orange & Coral Notifications screen with Yellow Heart likes,
 * call/message/friend alerts, and quick All / Unread / Calls filtering.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onMarkAllRead: (List<AppNotification>) -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    // Avatar / sender-name tap opens that member's profile; the rest
    // of the card keeps its existing destination.
    onAuthorClick: (String) -> Unit = {},
    profiles: List<PublicProfile> = emptyList(),
    onRefresh: () -> Unit = {},
    onLoadMoreNotifications: () -> Unit = {},
    isLoadingMore: Boolean = false,
    loadMoreFailed: Boolean = false,
    onRetryLoadMore: () -> Unit = {},
    onRetry: () -> Unit = onRefresh
) {
    val notificationsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(notificationsListState) {
        onLoadMoreNotifications()
    }
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var filterTab by remember { mutableIntStateOf(0) }
    val allList = (notificationsState as? UiState.Success)?.data.orEmpty()
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }

    // Opening this screen does NOT mark anything read: Unread stays
    // honest until the user taps a notification or "Mark all read".

    val filteredList = remember(allList, filterTab) {
        when (filterTab) {
            1 -> allList.filter { !it.read }
            2 -> allList.filter { it.type in setOf("call", "message", "friend_request", "friend_accepted", "follow", "live_started", "live_cohost") }
            else -> allList
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Notifications))
    ) {
        EmeraldHeaderBar(
            title = strings.headerNotifications,
            subtitle = strings.notifSubtitle,
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.NOTIFICATIONS,
            actions = {
                if (allList.any { !it.read }) {
                    // Batch2: sirf icon orb — lamba label title ko
                    // daba raha tha; naam semantics mein hai.
                    com.torjanan.tjchatt.ui.components.TjGlassIconButton(
                        onClick = { onMarkAllRead(allList) },
                        tone = TjGlassTone.ORANGE,
                        contentDescription = strings.markAllRead
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = strings.markAllReadDesc,
                            tint = SunsetCoralDeep
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Batch2 distill: stat band + section header hata —
            // counts tabs mein hi hain, list ko full jagah.
            TjSegmentedTabs(
                tabs = listOf(
                    strings.allLabel,
                    strings.unreadLabel.format(allList.count { !it.read }),
                    strings.socialCalls
                ),
                selectedIndex = filterTab,
                onSelectTab = { filterTab = it },
                activeColor = SunsetCoralDeep,
                colours = listOf(
                    com.torjanan.tjchatt.ui.theme.TjScreenColour.SUNSET_CORAL,
                    com.torjanan.tjchatt.ui.theme.TjScreenColour.SUNSET_CORAL,
                    com.torjanan.tjchatt.ui.theme.TjScreenColour.SUNSET_CORAL
                )
            )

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
                when (notificationsState) {
                    is UiState.Loading -> {
                        // Skeleton rows shaped like real notifications:
                        // no layout jump when the list lands.
                        TjPremiumSkeletonRows(rows = 6)
                    }
                    is UiState.Error -> {
                        EmptyStateCard(
                            icon = Icons.Filled.NotificationsNone,
                            title = strings.notifLoadError,
                            description = notificationsState.message,
                            accentColor = SunsetCoralDeep,
                            actionLabel = strings.retrySync,
                            onAction = onRetry
                        )
                    }
                    is UiState.Success -> {
                        if (filteredList.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Filled.NotificationsNone,
                                title = if (filterTab == 1) strings.noUnread else strings.allCaughtUp,
                                description = if (filterTab == 1) {
                                    strings.notifEmptyUnreadDesc
                                } else {
                                    strings.notifEmptyAllDesc
                                },
                                accentColor = SunsetCoralDeep,
                                actionLabel = if (filterTab == 1) strings.showAll else null,
                                onAction = { filterTab = 0 }
                            )
                        } else {
                            LazyColumn(
                                state = notificationsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                            ) {
                                itemsIndexed(filteredList, key = { _, notif -> "${notif.id.ifBlank { "notif" }}" }) { _, notif ->
                                    // Batch2: ek rang Sunset Coral — icon
                                    // shakl se pehchan, rang se nahi.
                                    val icon = when (notif.type) {
                                        "friend_request" -> Icons.Filled.PersonAdd
                                        "friend_accepted" -> Icons.Filled.CheckCircle
                                        "follow" -> Icons.Filled.PersonAdd
                                        "like", "video_like", "reel_like" -> Icons.Filled.Favorite
                                        "comment", "video_comment", "reel_comment" -> Icons.Filled.ChatBubble
                                        "call" -> Icons.Filled.Call
                                        "live_started", "live_cohost" -> Icons.Filled.Sensors
                                        else -> Icons.Filled.Forum
                                    }
                                    val tint = SunsetCoralDeep
                                    // Receiver-language title/body by type; stored
                                    // English text is only a fallback for unknown types.
                                    val sender = notif.senderName.ifBlank { "TJ User" }
                                    val displayTitle = when (notif.type) {
                                        "like" -> strings.notifTitleLike
                                        "comment" -> strings.notifTitleComment
                                        "reel_like" -> strings.notifTitleReelLiked
                                        "reel_comment" -> strings.notifTitleReelComment
                                        "video_like" -> strings.notifTitleVideoLiked
                                        "video_comment" -> strings.notifTitleVideoComment
                                        "friend_request" -> strings.notifTitleFriendRequest
                                        "friend_accepted" -> strings.notifTitleRequestAccepted
                                        "follow" -> strings.notifTitleNewFollower
                                        "live_started" -> strings.notifTitleLiveNow.format(sender)
                                        "live_cohost" -> strings.notifTitleCoHosting
                                        "message" -> strings.notifTitleNewMessage
                                        "call" -> if (notif.title.contains("Video")) {
                                            strings.incomingVideoCall
                                        } else {
                                            strings.incomingVoiceCall
                                        }
                                        else -> notif.title
                                    }
                                    val displayBody = when (notif.type) {
                                        "like" -> strings.notifBodyReactedPost.format(sender)
                                        "comment" -> strings.notifBodyCommentedPost.format(sender)
                                        "reel_like" -> strings.notifBodyReactedReel.format(sender)
                                        "reel_comment" -> strings.notifBodyCommentedReel.format(sender)
                                        "video_like" -> strings.notifBodyReactedVideo.format(sender)
                                        "video_comment" -> strings.notifBodyCommentedVideo.format(sender)
                                        "friend_request" -> strings.notifBodySentFriendRequest.format(sender)
                                        "friend_accepted" -> strings.notifBodyAcceptedFriendRequest.format(sender)
                                        "follow" -> strings.notifBodyStartedFollowing.format(sender)
                                        "live_cohost" -> strings.notifBodyAcceptedGuest.format(sender)
                                        "call" -> strings.notifBodyCallingYou.format(sender)
                                        else -> notif.body
                                    }
                                    TjGlassBubbleCard(
                                        colour = TjScreenColours.Notifications,
                                        onClick = { onNotificationClick(notif) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TjAccentBar(
                                                accent = tint,
                                                highlighted = !notif.read
                                            )
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            val senderProfile = profileById[notif.senderId]
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(SunsetCoralSoft.copy(alpha = 0.9f))
                                                    .border(1.2.dp, TjGold.copy(alpha = 0.65f), CircleShape)
                                                    .clickable(enabled = notif.senderId.isNotBlank()) {
                                                        onAuthorClick(notif.senderId)
                                                    }
                                                    .testTag("notification_sender_avatar"),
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
                                                        contentDescription = displayTitle,
                                                        tint = tint,
                                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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
                                                            .padding(vertical = TjPremiumTokens.SpaceSm)
                                                            .testTag("notification_sender_name")
                                                    )
                                                }
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.SemiBold
                                                )
                                                Text(
                                                    displayBody,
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
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(TjGold)
                                                        .border(1.5.dp, SunsetCoral, CircleShape)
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
        }
    }
}

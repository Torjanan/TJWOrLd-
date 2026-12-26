package com.torjanan.tjchatt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.CoralWarm
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.FriendsIndigo
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone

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
    onRefresh: () -> Unit = {},
    onLoadMoreNotifications: () -> Unit = {}
) {
    val notificationsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.torjanan.tjchatt.ui.components.LoadMoreNearEndEffect(notificationsListState) {
        onLoadMoreNotifications()
    }
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var filterTab by remember { mutableIntStateOf(0) }
    val allList = (notificationsState as? UiState.Success)?.data.orEmpty()

    // Opening notifications clears the badge; no manual "Mark all" needed.
    LaunchedEffect(allList) {
        if (allList.any { !it.read }) onMarkAllRead(allList)
    }

    val filteredList = remember(allList, filterTab) {
        when (filterTab) {
            1 -> allList.filter { !it.read }
            2 -> allList.filter { it.type in setOf("call", "message", "friend_request", "friend_accepted", "live_started", "live_cohost") }
            else -> allList
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = strings.headerNotifications,
            subtitle = "Likes • Comments • Friends • Calls",
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.NOTIFICATIONS,
            actions = {
                if (allList.any { !it.read }) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { onMarkAllRead(allList) }) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Mark all as read",
                            tint = CoralWarm,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark all", color = LocalContentColor.current)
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
            TjSegmentedTabs(
                tabs = listOf(
                    "All",
                    "Unread (${allList.count { !it.read }})",
                    "Social & Calls"
                ),
                selectedIndex = filterTab,
                onSelectTab = { filterTab = it },
                activeColor = SunsetOrange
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
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SunsetOrange)
                        }
                    }
                    is UiState.Error -> {
                        EmptyStateCard(
                            icon = Icons.Filled.NotificationsNone,
                            title = "Could not load notifications",
                            description = notificationsState.message,
                            accentColor = SunsetOrange
                        )
                    }
                    is UiState.Success -> {
                        if (filteredList.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Filled.NotificationsNone,
                                title = if (filterTab == 1) "No unread alerts" else "All caught up!",
                                description = "Friend requests, yellow heart likes, comments, messages, and calls appear here.",
                                accentColor = SunsetOrange
                            )
                        } else {
                            LazyColumn(
                                state = notificationsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(filteredList, key = { _, notif -> "${notif.id.ifBlank { "notif" }}" }) { _, notif ->
                                    val (icon, tint) = when (notif.type) {
                                        "friend_request" -> Icons.Filled.PersonAdd to FriendsIndigo
                                        "friend_accepted" -> Icons.Filled.CheckCircle to EmeraldPrimary
                                        "like", "video_like", "reel_like" -> Icons.Filled.Favorite to YellowHeartGold
                                        "comment", "video_comment", "reel_comment" -> Icons.Filled.ChatBubble to SkyCyan
                                        "call" -> Icons.Filled.Call to AquaTeal
                                        "live_started", "live_cohost" -> Icons.Filled.Sensors to LiveCrimson
                                        else -> Icons.Filled.Forum to SunsetOrange
                                    }
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNotificationClick(notif) },
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (notif.read) {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                            } else {
                                                SunsetOrange.copy(alpha = 0.55f)
                                            }
                                        ),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (notif.read) {
                                                MaterialTheme.colorScheme.surface
                                            } else {
                                                SunsetOrange.copy(alpha = 0.12f)
                                            }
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
                                                    .background(tint.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = notif.title,
                                                    tint = tint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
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
            }
        }
    }
}

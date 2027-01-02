package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireInk
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.LIVE_CATEGORIES
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.TjDockPanel
import com.torjanan.tjchatt.ui.components.TjQuickActionTile
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatBand
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjPremiumBadge
import com.torjanan.tjchatt.ui.components.TjPremiumBadgeKind
import com.torjanan.tjchatt.ui.components.ShimmerFeedSkeletonList
import com.torjanan.tjchatt.ui.components.UniverseGlassCard
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.theme.TjSceneFF33061F

@Composable
fun LiveFeedScreen(
    liveStreamsState: UiState<List<LiveStream>>,
    followingIds: Set<String>,
    onGoLive: () -> Unit,
    onWatchLive: (String) -> Unit,
    onViewSummary: (String) -> Unit,
    // Host avatar/name tap opens the host profile; the rest of the
    // card still opens the LIVE room / summary.
    onAuthorClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf("All") }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Live))
    ) {
        EmeraldHeaderBar(
            title = strings.tabLive,
            subtitle = strings.liveFeedSubtitle,
            section = TjUniverseSection.LIVE,
            colour = TjScreenColours.Live,
            actions = {
                TjGlassIconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.testTag("live_search_toggle_button")
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = strings.searchLiveStreams,
                        tint = LocalContentColor.current
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                Surface(
                    onClick = onGoLive,
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    modifier = Modifier.testTag("go_live_button")
                ) {
                    Row(
                        modifier = Modifier
                            .background(Brush.horizontalGradient(listOf(RoyalSapphireDeep, RoyalSapphire)))
                            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = strings.goLive,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        )

        AnimatedVisibility(visible = searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHostsHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LiveCrimson,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
                    .testTag("live_search_input")
            )
        }

        // Batch 2 structure: categories apne section mein.
        TjSectionHeader(title = strings.tabLive, accent = LiveCrimson)
        LazyRow(
            contentPadding = PaddingValues(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm),
            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            items(LIVE_CATEGORIES) { category ->
                val selected = selectedCategory == category
                TjGlassButton(
                    tone = if (selected) TjGlassTone.DANGER else TjGlassTone.NEUTRAL,
                    compact = true,
                    selected = selected,
                    onClick = { selectedCategory = category },
                    modifier = Modifier.testTag("live_category_${category.lowercase()}")
                ) {
                    Text(
                            text = category,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                }
            }
        }

        when (liveStreamsState) {
            is UiState.Loading -> {
                ShimmerFeedSkeletonList(itemCount = 3)
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(TjPremiumTokens.SpaceXl),
                    contentAlignment = Alignment.Center
                ) {
                    UniverseGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(TjPremiumTokens.SpaceXl),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = null,
                                tint = LiveCrimson,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.unableLoadLiveRooms,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Text(
                                text = liveStreamsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            is UiState.Success -> {
                val query = searchQuery.trim().lowercase()
                val allStreams = liveStreamsState.data.filter { stream ->
                    val matchesCategory = when (selectedCategory) {
                        "All" -> true
                        "Following" -> stream.hostId in followingIds
                        else -> stream.category.equals(selectedCategory, ignoreCase = true)
                    }
                    val matchesQuery = query.isEmpty() ||
                        stream.title.lowercase().contains(query) ||
                        stream.hostName.lowercase().contains(query) ||
                        stream.hostHandle.lowercase().contains(query)
                    matchesCategory && matchesQuery
                }
                val activeStreams = allStreams.filter { it.status == "live" }
                val endedReplays = allStreams.filter { it.status == "ended" }.take(8)

                if (activeStreams.isEmpty() && endedReplays.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(TjPremiumTokens.SpaceXl),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyStateCard(
                                icon = Icons.Default.LiveTv,
                                title = if (selectedCategory == "Following") strings.noFollowedLive else strings.noLiveRoomsNow,
                                description = strings.startLiveRoomHint
                            )
                            Spacer(modifier = Modifier.height(TjPremiumTokens.ScreenPadding))
                            TjGlassButton(tone = TjGlassTone.DANGER,
                                onClick = onGoLive,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("empty_go_live_button")
                            ) {
                                Icon(Icons.Default.Sensors, contentDescription = null)
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(strings.goLive, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                    ) {
                        // Batch 2 structure: upar hero summary band —
                        // live count, viewers, Go LIVE tile ek jagah.
                        item(key = "live_hero_band") {
                            TjDockPanel(accent = LiveCrimson, modifier = Modifier.fillMaxWidth()) {
                                TjStatBand(
                                    stats = listOf(
                                        Triple(activeStreams.size.toString(), strings.liveNow, LiveCrimson),
                                        Triple(
                                            activeStreams.sumOf { it.viewerCount }.toString(),
                                            strings.viewersDesc,
                                            RoseDeep
                                        ),
                                        Triple(endedReplays.size.toString(), strings.recentLiveSummaries, TjGold)
                                    ),
                                    accent = LiveCrimson,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TjQuickActionTile(
                                    icon = Icons.Default.Sensors,
                                    label = strings.goLive,
                                    accent = LiveCrimson,
                                    onClick = onGoLive,
                                    modifier = Modifier.fillMaxWidth().testTag("live_hero_go_live_tile")
                                )
                            }
                        }
                        if (activeStreams.isNotEmpty()) {
                            item(key = "live_now_header") {
                                TjSectionHeader(
                                    title = strings.liveNow,
                                    accent = LiveCrimson,
                                    count = activeStreams.size
                                )
                            }
                            val featured = activeStreams.first()
                            item(key = "featured_${featured.id}") {
                                FeaturedLiveCard(
                                    stream = featured,
                                    onClick = { onWatchLive(featured.id) },
                                    onAuthorClick = { onAuthorClick(featured.hostId) }
                                )
                            }

                            val gridStreams = activeStreams.drop(1).chunked(2)
                            items(gridStreams, key = { row -> row.joinToString("_") { it.id } }) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                                ) {
                                    row.forEach { stream ->
                                        LiveGridCard(
                                            stream = stream,
                                            onClick = { onWatchLive(stream.id) },
                                            onAuthorClick = { onAuthorClick(stream.hostId) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (row.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (endedReplays.isNotEmpty()) {
                            item(key = "replays_header") {
                                TjSectionHeader(
                                    title = strings.recentLiveSummaries,
                                    accent = RoseDeep,
                                    count = endedReplays.size
                                )
                            }
                            items(endedReplays, key = { "ended_${it.id}" }) { replay ->
                                LiveReplaySummaryRow(
                                    stream = replay,
                                    onClick = { onViewSummary(replay.id) },
                                    onAuthorClick = { onAuthorClick(replay.hostId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PulsingLiveBadge(
    label: String = "LIVE",
    modifier: Modifier = Modifier
) {
    // One badge implementation app-wide (TjPremiumBadge); this wrapper
    // keeps existing LIVE call sites unchanged.
    TjPremiumBadge(label = label, kind = TjPremiumBadgeKind.LIVE, modifier = modifier)
}

@Composable
private fun FeaturedLiveCard(
    stream: LiveStream,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val filterLabel = LiveFilterPreset.fromId(stream.filterPreset).label
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(RoyalSapphireDeep, TjGold, RoyalSapphire))),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .testTag("featured_live_card_${stream.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (stream.coverUrl.isNotBlank() || stream.coverBase64.isNotBlank()) {
                TjPhotoImage(
                    photoUrl = stream.coverUrl,
                    photoBase64 = stream.coverBase64,
                    contentDescription = stream.title,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(TjSceneFF33061F, RoyalSapphireDeep, RoseDeep.copy(alpha = 0.8f))
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TjPremiumTokens.SpaceMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulsingLiveBadge()
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.56f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = strings.viewersLabel.format(stream.viewerCount),
                                tint = Color.White,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(
                                text = LiveModerationUtils.formatCompactCount(stream.viewerCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${stream.category} • $filterLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(TjPremiumTokens.ScreenPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onAuthorClick() }
                        .testTag("featured_live_host_avatar")
                ) {
                    UserAvatar(
                        displayName = stream.hostName,
                        avatarUrl = stream.hostAvatarUrl,
                        size = TjPremiumTokens.AvatarMd
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stream.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stream.hostName} • ${stream.hostHandle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable { onAuthorClick() }
                            .testTag("featured_live_host_name")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LiveCrimson
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = strings.watch,
                            tint = Color.White,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                        Text(
                            text = strings.watch,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveGridCard(
    stream: LiveStream,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .aspectRatio(0.78f)
            .testTag("live_grid_card_${stream.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (stream.coverUrl.isNotBlank() || stream.coverBase64.isNotBlank()) {
                TjPhotoImage(
                    photoUrl = stream.coverUrl,
                    photoBase64 = stream.coverBase64,
                    contentDescription = stream.title,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(RoyalSapphireInk, RoyalSapphireDeep)))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TjPremiumTokens.SpaceSm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PulsingLiveBadge()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                        Text(
                            text = LiveModerationUtils.formatCompactCount(stream.viewerCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(TjPremiumTokens.SpaceMd)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onAuthorClick() }
                        .testTag("live_grid_host")
                ) {
                    UserAvatar(
                        displayName = stream.hostName,
                        avatarUrl = stream.hostAvatarUrl,
                        size = TjPremiumTokens.AvatarSm
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = stream.hostName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = stream.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveReplaySummaryRow(
    stream: LiveStream,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    UniverseGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("live_replay_row_${stream.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TjPremiumTokens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onAuthorClick() }
                    .testTag("live_replay_host_avatar")
            ) {
                UserAvatar(
                    displayName = stream.hostName,
                    avatarUrl = stream.hostAvatarUrl,
                    size = TjPremiumTokens.AvatarMd
                )
            }
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stream.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.peakLikesLine.format(stream.hostName, LiveModerationUtils.formatCompactCount(stream.peakViewerCount), LiveModerationUtils.formatCompactCount(stream.likesCount)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable { onAuthorClick() }
                        .testTag("live_replay_host_name")
                )
            }
            if (stream.replayPostId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = strings.replaySaved,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = strings.viewSummary,
                    tint = LiveGold,
                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                )
            }
        }
    }
}

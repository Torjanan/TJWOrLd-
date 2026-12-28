package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.EmeraldBright
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.FriendsIndigo
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.UniverseMidnight
import com.torjanan.tjchatt.ui.theme.UniverseVoid
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlin.math.cos
import kotlin.math.sin
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone

private data class UniversePortal(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<Color>,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Interactive, battery-friendly 3D Digital Universe & Discovery Hub for TJ CHATT.
 * Features a touch-tiltable floating cyber-city, orbital rings, planets, digital garden nodes,
 * interactive 3D glass portals, and a persistent 2D Eco/Lite toggle for low-end devices.
 */
@Composable
fun ExploreUniverseScreen(
    currentUserId: String,
    profiles: List<PublicProfile>,
    conversations: List<Conversation>,
    posts: List<Post>,
    reels: List<ReelItem>,
    isLiteMode: Boolean,
    onToggleLiteMode: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onVoiceCall: (PublicProfile) -> Unit = { onOpenCalls() },
    onVideoCall: (PublicProfile) -> Unit = { onOpenCalls() },
    liveCount: Int = 0,
    onOpenLive: () -> Unit = {},
    // Card tap opens that exact reel/post (not just the tab).
    onOpenReel: (String) -> Unit = { onOpenReels() },
    onOpenPost: (String) -> Unit = { onOpenVideos() }
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleActive by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleActive = when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> true
                else -> isLifecycleActive
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val animateScene = !isLiteMode && isLifecycleActive
    val orbitPhase = if (animateScene) {
        val transition = rememberInfiniteTransition(label = "universe_world")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "world_phase"
        ).value
    } else {
        32f
    }

    val portals = remember(
        onOpenSearch, onOpenFriends, onOpenGroups, onOpenAi,
        onOpenCalls, onOpenReels, onOpenVideos, onOpenNotifications, onOpenLive, liveCount
    ) {
        listOf(
            UniversePortal(
                id = "live",
                title = "LIVE",
                subtitle = if (liveCount > 0) "$liveCount Live Now • Watch" else "LIVE chat rooms",
                icon = Icons.Filled.Sensors,
                colors = listOf(LiveCrimson, LiveRose),
                testTag = "portal_live",
                onClick = onOpenLive
            ),
            UniversePortal(
                id = "ai",
                title = "TJ AI",
                subtitle = "Ek hi chat — sab kaam yahin",
                icon = Icons.Filled.AutoAwesome,
                colors = listOf(RoyalPurple, VioletNeon),
                testTag = "portal_ai",
                onClick = onOpenAi
            ),
            UniversePortal(
                id = "reels",
                title = "Reels",
                subtitle = "Short videos dekho",
                icon = Icons.Filled.SmartDisplay,
                colors = listOf(CosmicPink, YellowHeartGold),
                testTag = "portal_reels",
                onClick = onOpenReels
            ),
            UniversePortal(
                id = "people",
                title = "Find People",
                subtitle = "Log dhoondho, dost banao",
                icon = Icons.Filled.Search,
                colors = listOf(ElectricBlue, SkyCyan),
                testTag = "portal_search",
                onClick = onOpenSearch
            ),
            UniversePortal(
                id = "friends",
                title = "Friends",
                subtitle = "Dost aur requests",
                icon = Icons.Filled.People,
                colors = listOf(FriendsIndigo, AquaTeal),
                testTag = "portal_friends",
                onClick = onOpenFriends
            ),
            UniversePortal(
                id = "calls",
                title = "Calls",
                subtitle = "Voice aur video call",
                icon = Icons.Filled.Call,
                colors = listOf(EmeraldPrimary, AquaTeal),
                testTag = "portal_calls",
                onClick = onOpenCalls
            ),
            UniversePortal(
                id = "groups",
                title = "Groups",
                subtitle = "Group chats kholo",
                icon = Icons.Filled.Group,
                colors = listOf(NeonCyan, ElectricBlue),
                testTag = "portal_groups",
                onClick = onOpenGroups
            ),
            UniversePortal(
                id = "videos",
                title = "Videos",
                subtitle = "Lambi videos dekho",
                icon = Icons.Filled.VideoLibrary,
                colors = listOf(EmeraldBright, SkyCyan),
                testTag = "portal_videos",
                onClick = onOpenVideos
            ),
            UniversePortal(
                id = "alerts",
                title = "Notifications",
                subtitle = "Likes, comments, requests",
                icon = Icons.Filled.Notifications,
                colors = listOf(SunsetOrange, CosmicPink),
                testTag = "portal_notifications",
                onClick = onOpenNotifications
            )
        )
    }

    val discoverPeople = remember(profiles, currentUserId) {
        profiles.filter { it.userId != currentUserId }
            .sortedByDescending { it.isReallyOnline() }
            .take(12)
    }
    val communityGroups = remember(conversations) {
        conversations.filter { it.groupChat }.take(8)
    }
    // Trending = most liked first (likes, then comments as tiebreak).
    val trendingPosts = remember(posts) {
        posts.sortedWith(
            compareByDescending<com.torjanan.tjchatt.data.model.Post> { it.likesCount }
                .thenByDescending { it.commentsCount }
        ).take(4)
    }
    val trendingReels = remember(reels) {
        reels.sortedWith(
            compareByDescending<com.torjanan.tjchatt.data.model.ReelItem> { it.likesCount }
                .thenByDescending { it.commentsCount }
        ).take(8)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = "Explore",
            subtitle = "Sab kuch ek jagah — tap karo, seedha khulega",
            section = TjUniverseSection.EXPLORE,
            actions = {
                TjGlassIconButton(onClick = onOpenSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "Discover People", tint = LocalContentColor.current)
                }
                TjGlassIconButton(onClick = onOpenAi) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Open TJ AI", tint = VioletNeon)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Interactive 3D Floating Cyber-City & Orbital Universe Viewport
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(SkyCyan.copy(alpha = 0.6f), RoyalPurple.copy(alpha = 0.6f), CosmicPink.copy(alpha = 0.5f))
                        )
                    ),
                    colors = CardDefaults.cardColors(containerColor = UniverseVoid)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(264.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    tiltX = (tiltX + dragAmount.x * 0.25f).coerceIn(-36f, 36f)
                                    tiltY = (tiltY + dragAmount.y * 0.20f).coerceIn(-22f, 22f)
                                }
                            }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_universe_portal_bg),
                            contentDescription = "TJ CHATT 3D Digital Citadel",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                    translationX = tiltX * 1.4f
                                    translationY = tiltY * 1.0f
                                }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            UniverseVoid.copy(alpha = 0.42f),
                                            Color.Transparent,
                                            UniverseVoid.copy(alpha = 0.80f)
                                        )
                                    )
                                )
                        )
                        DigitalUniverseSceneCanvas(
                            orbitPhase = orbitPhase,
                            tiltX = tiltX,
                            tiltY = tiltY,
                            isLiteMode = isLiteMode,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top overlay controls: Universe badge & 3D/2D Eco Mode toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceMd)
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        tint = SkyCyan,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = if (isLiteMode) "2D Eco View" else "3D Interactive • Drag to Orbit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }

                            TjGlassButton(
                                tone = if (isLiteMode) TjGlassTone.SUCCESS else TjGlassTone.NEUTRAL,
                                compact = true,
                                selected = isLiteMode,
                                onClick = { onToggleLiteMode(!isLiteMode) },
                                modifier = Modifier.testTag("universe_lite_toggle")
                            ) {
                                Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = "Toggle 2D Eco mode",
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                Text(
                                        text = if (isLiteMode) "Eco 2D" else "3D ON",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                            }
                        }

                        // Bottom Holographic HUD bar inside 3D Viewport
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(TjPremiumTokens.SpaceMd)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "TJ CHATT DIGITAL UNIVERSE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${discoverPeople.size + 1} Citizens • ${reels.size} Reels • ${communityGroups.size} Communities",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SkyCyan
                                    )
                                }
                                Surface(
                                    onClick = onOpenAi,
                                    shape = RoundedCornerShape(50),
                                    color = RoyalPurple
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Launch AI",
                                            tint = YellowHeartGold,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(
                                            text = "TJ AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TJ AI: one single chat section for everything
            item {
                val isDark = MaterialTheme.colorScheme.isDark
                val onlineFriends = remember(discoverPeople) {
                    discoverPeople.filter { it.isReallyOnline() }
                }
                SectionHeaderRow(
                    title = "TJ AI",
                    subtitle = "Ek hi chat — image, document, voice sab yahin"
                )
                Surface(
                    onClick = onOpenAi,
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.1.dp,
                        Brush.linearGradient(listOf(RoyalPurple, VioletNeon))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd)
                        .testTag("universe_ai_card")
                ) {
                    Row(
                        modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                .background(Brush.linearGradient(listOf(RoyalPurple, VioletNeon))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "TJ AI", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                        Column {
                            Text(
                                text = "TJ AI se baat karo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chat, image, document aur Live Voice — sab ek hi jagah",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (onlineFriends.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd),
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        items(onlineFriends, key = { "live_${it.userId}" }) { friend ->
                            Surface(
                                onClick = { onOpenProfile(friend.userId) },
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.55f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        displayName = friend.displayName,
                                        avatarUrl = friend.avatarUrl,
                                        avatarBase64 = friend.avatarBase64,
                                        size = TjPremiumTokens.AvatarMd,
                                        isOnline = true
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = friend.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Live Online",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldNeon,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onVoiceCall(friend)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Voice call ${friend.displayName}",
                                            tint = EmeraldBright,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onVideoCall(friend)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = "Video call ${friend.displayName}",
                                            tint = SkyCyan,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Title: Interactive Holographic Portals

            // Section Title: Interactive Holographic Portals
            item {
                SectionHeaderRow(
                    title = "Quick Open",
                    subtitle = "Ek tap mein seedha wahan jao"
                )
            }

            // 2-Column Glass Portal Grid
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    portals.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            pair.forEach { portal ->
                                UniversePortalCard(
                                    portal = portal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Citizens in the Universe (Real Firestore PublicProfiles)
            if (discoverPeople.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "People",
                        subtitle = "Profile tap karo — chat ya call karo",
                        actionLabel = "See All",
                        onActionClick = onOpenSearch
                    )
                    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd),
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        items(discoverPeople, key = { it.userId }) { profile ->
                            Surface(
                                onClick = { onOpenProfile(profile.userId) },
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                                color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    0.9.dp,
                                    Brush.verticalGradient(
                                        if (profile.isReallyOnline()) {
                                            listOf(EmeraldBright.copy(alpha = 0.65f), SkyCyan.copy(alpha = 0.25f))
                                        } else if (isDark) {
                                            listOf(SpecularWhiteHigh, SpecularWhiteLow)
                                        } else {
                                            listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        }
                                    )
                                ),
                                modifier = Modifier.width(142.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    UserAvatar(
                                        displayName = profile.displayName,
                                        avatarUrl = profile.avatarUrl,
                                        avatarBase64 = profile.avatarBase64,
                                        size = TjPremiumTokens.AvatarLg,
                                        isOnline = profile.isReallyOnline()
                                    )
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (profile.isReallyOnline()) "Online Now" else profile.handle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (profile.isReallyOnline()) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Communities & Group Rooms (Real Firestore Group Conversations)
            if (communityGroups.isNotEmpty()) {
                item {
                    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                    SectionHeaderRow(
                        title = "Your Groups",
                        subtitle = "Tap karo, group chat khulegi",
                        actionLabel = "Open Groups",
                        onActionClick = onOpenGroups
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TjPremiumTokens.SpaceMd),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        communityGroups.forEach { group ->
                            Surface(
                                onClick = { onOpenConversation(group) },
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    0.9.dp,
                                    Brush.verticalGradient(listOf(NeonCyan.copy(alpha = 0.45f), SpecularWhiteLow))
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(ElectricBlue, NeonCyan))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Group, contentDescription = null, tint = Color.White)
                                    }
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.title.ifBlank { "Community Room" },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = group.lastMessageText.ifBlank { "${group.participantUids.size} members active" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trending Highlights (Reels + Posts)
            if (trendingReels.isNotEmpty() || trendingPosts.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Trending",
                        subtitle = "Sab se zyada pasand ki gayi reels aur posts — tap karo, wahi khulegi",
                        actionLabel = "All Reels",
                        onActionClick = onOpenReels
                    )
                    if (trendingReels.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            items(trendingReels, key = { it.id }) { reel ->
                                Surface(
                                    onClick = { onOpenReel(reel.id) },
                                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, CosmicPink.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .width(168.dp)
                                        .height(114.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(UniverseMidnight, RoyalPurple.copy(alpha = 0.55f), CosmicPink.copy(alpha = 0.35f))
                                                )
                                            )
                                            .padding(TjPremiumTokens.SpaceMd)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircle,
                                            contentDescription = "Play reel",
                                            tint = YellowHeartGold,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(TjPremiumTokens.IconLg)
                                        )
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Text(
                                                text = reel.authorName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = reel.caption.ifBlank { "Trending Reel • 🌼 ${reel.likesCount}" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    }
                    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                    trendingPosts.forEach { post ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                                .clickable { onOpenPost(post.id) },
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                0.9.dp,
                                Brush.verticalGradient(
                                    if (isDark) listOf(SpecularWhiteHigh, SpecularWhiteLow)
                                    else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = post.authorName,
                                    avatarUrl = post.authorAvatarUrl,
                                    size = TjPremiumTokens.AvatarMd
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = post.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = post.content.ifBlank { "Shared a photo post" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = "🌸 ${post.likesCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YellowHeartGold,
                                    fontWeight = FontWeight.Bold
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
private fun DigitalUniverseSceneCanvas(
    orbitPhase: Float,
    tiltX: Float,
    tiltY: Float,
    isLiteMode: Boolean,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        listOf(
            0.08f to 0.14f, 0.18f to 0.28f, 0.27f to 0.12f, 0.41f to 0.19f,
            0.55f to 0.10f, 0.69f to 0.23f, 0.82f to 0.15f, 0.92f to 0.30f,
            0.12f to 0.48f, 0.35f to 0.40f, 0.62f to 0.37f, 0.88f to 0.52f
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rad = Math.toRadians(orbitPhase.toDouble())
        val cx = w * 0.5f + tiltX * 1.1f
        val cy = h * 0.48f + tiltY * 0.9f

        // Subtle atmospheric highlight aura blending with 3D citadel image
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    SkyCyan.copy(alpha = 0.16f),
                    RoyalPurple.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy * 0.85f),
                radius = w * 0.48f
            ),
            center = Offset(cx, cy * 0.85f),
            radius = w * 0.48f
        )

        // Subtle twinkling parallax stars
        stars.forEachIndexed { idx, (sx, sy) ->
            val twinkle = if (isLiteMode) 0.55f else (0.28f + 0.52f * ((sin(rad + idx).toFloat() + 1f) / 2f))
            drawCircle(
                color = if (idx % 3 == 0) SkyCyan.copy(alpha = twinkle) else Color.White.copy(alpha = twinkle),
                radius = if (idx % 4 == 0) 2.6f else 1.5f,
                center = Offset(w * sx + tiltX * 0.35f, h * sy + tiltY * 0.25f)
            )
        }

        // Translucent holographic orbital rings over the 3D floating city
        rotate(degrees = if (isLiteMode) -10f else (-10f + sin(rad).toFloat() * 4f), pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.72f), RoyalPurple.copy(alpha = 0.72f), CosmicPink.copy(alpha = 0.72f))),
                topLeft = Offset(cx - w * 0.42f, cy - h * 0.22f),
                size = Size(w * 0.84f, h * 0.44f),
                style = Stroke(width = 2.0f)
            )
        }
        rotate(degrees = 14f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(listOf(EmeraldNeon.copy(alpha = 0.58f), SkyCyan.copy(alpha = 0.58f))),
                topLeft = Offset(cx - w * 0.34f, cy - h * 0.15f),
                size = Size(w * 0.68f, h * 0.30f),
                style = Stroke(width = 1.5f)
            )
        }

        // Orbiting Satellite Beacon
        val satX = cx + (w * 0.41f * cos(rad)).toFloat()
        val satY = cy + (h * 0.21f * sin(rad)).toFloat()
        drawCircle(color = YellowHeartGold.copy(alpha = 0.90f), radius = 5.0f, center = Offset(satX, satY))
    }
}

@Composable
private fun UniversePortalCard(
    portal: UniversePortal,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Surface(
        onClick = portal.onClick,
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 0.95.dp,
            brush = Brush.verticalGradient(
                listOf(
                    SpecularWhiteHigh,
                    portal.colors.first().copy(alpha = 0.52f),
                    portal.colors.last().copy(alpha = 0.32f)
                )
            )
        ),
        modifier = modifier.testTag(portal.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TjPremiumTokens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                    .background(Brush.linearGradient(portal.colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = portal.icon,
                    contentDescription = portal.title,
                    tint = Color.White,
                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                )
            }
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = portal.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = portal.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(50),
                color = SkyCyan.copy(alpha = 0.14f)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                )
            }
        }
    }
}

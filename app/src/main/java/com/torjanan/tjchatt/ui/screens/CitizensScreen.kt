package com.torjanan.tjchatt.ui.screens

import androidx.compose.animation.core.LinearEasing
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.accent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import com.torjanan.tjchatt.ui.components.tjCoralGridTile
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.TjGlassPanel
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatePill
import com.torjanan.tjchatt.ui.components.TjSummaryStat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.EmeraldBright
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.GoldWarm
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseVoid
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlin.math.cos
import kotlin.math.sin
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.OptionSearch
import com.torjanan.tjchatt.ui.theme.OptionShare
import com.torjanan.tjchatt.ui.theme.TjSceneFF34D399
import com.torjanan.tjchatt.ui.theme.TjSceneFFF472B6
import com.torjanan.tjchatt.ui.theme.TjSceneFFFB923C
import com.torjanan.tjchatt.ui.theme.TjSceneFFFBBF24

// Design 15/9: har citizen tile ek hi rang family — Sunset Coral.
private val CitizenCardColours = listOf(
    SunsetCoral, SunsetCoralDeep, TjGold, SunsetCoral
)

/**
 * Citizens: purana 3D Universe interface wapas — upar drag-orbit 3D
 * citadel, neeche tamam log search ke sath. Eco (2D) toggle Settings
 * wale switch se bhi chalta hai.
 */
@Composable
fun CitizensScreen(
    currentUserId: String,
    profiles: List<PublicProfile>,
    isLiteMode: Boolean = false,
    onToggleLiteMode: (Boolean) -> Unit = {},
    onOpenProfile: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val orbitPhase = if (!isLiteMode) {
        rememberInfiniteTransition(label = "citizens_world").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "citizens_phase"
        ).value
    } else {
        32f
    }
    val citizens = remember(profiles, currentUserId, query) {
        val q = query.trim().lowercase()
        profiles
            .filter { it.userId != currentUserId && it.userId.isNotBlank() }
            .filter {
                q.isEmpty() || it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<PublicProfile> { it.isReallyOnline() }
                    .thenBy { it.displayName.lowercase() }
            )
    }

    // NAYA STRUCTURE Batch 1 (Citizens): hero ke baad summary stats,
    // online-now strip, featured citizen wide card, phir section
    // header ke neeche grid. Pehle hero -> search -> seedha grid tha.
    val onlineCitizens = citizens.filter { it.isReallyOnline() }
    val featuredCitizen = if (query.isBlank()) citizens.firstOrNull() else null
    val gridCitizens = if (featuredCitizen != null) citizens.drop(1) else citizens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Citizens))
    ) {
        EmeraldHeaderBar(
            title = strings.tabExplore,
            subtitle = strings.citizensTapProfile.format(citizens.size),
            section = TjUniverseSection.EXPLORE
        )
        // Design 15 grid: citizens 2-column sunset coral tiles.
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 68.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(SunsetCoral.copy(alpha = 0.75f), TjGold.copy(alpha = 0.65f), SunsetCoralSoft)
                        )
                    ),
                    colors = CardDefaults.cardColors(containerColor = SunsetCoralSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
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
                                            SunsetCoralDeep.copy(alpha = 0.35f),
                                            Color.Transparent,
                                            SunsetCoralInk.copy(alpha = 0.78f)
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, GoldSoft.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        tint = GoldSoft,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = if (isLiteMode) strings.citizensEcoView else strings.citizens3dDrag,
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
                                    contentDescription = strings.toggleEcoDesc,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Text(
                                    text = if (isLiteMode) strings.citizensEco2d else strings.citizens3dOn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(TjPremiumTokens.SpaceSm)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                            ) {
                                Text(
                                    text = strings.splashDigitalUniverse,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.citizensOnlineNow.format(citizens.size + 1, citizens.count { it.isReallyOnline() }),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldSoft
                                )
                            }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.headerSearch) },
                    placeholder = { Text(strings.headerSearch) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                        .testTag("citizens_search")
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                TjGlassPanel(
                    accent = SunsetCoralDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                        .testTag("citizens_summary_panel")
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        TjSummaryStat(
                            value = citizens.size.toString(),
                            label = strings.tabExplore,
                            accent = SunsetCoralDeep,
                            modifier = Modifier.weight(1f)
                        )
                        TjSummaryStat(
                            value = onlineCitizens.size.toString(),
                            label = strings.onlineNow,
                            accent = RoseDeep,
                            modifier = Modifier.weight(1f)
                        )
                        TjSummaryStat(
                            value = citizens.count { it.verifiedBadge }.toString(),
                            label = strings.verifiedCreator,
                            accent = TjGoldDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (onlineCitizens.isNotEmpty() && query.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        TjSectionHeader(
                            title = strings.onlineNow,
                            accent = RoseDeep,
                            count = onlineCitizens.size
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TjPremiumTokens.SpaceMd),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                        ) {
                            lazyItems(onlineCitizens, key = { it.userId }) { profile ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(60.dp)
                                        .clickable { onOpenProfile(profile.userId) }
                                        .testTag("citizen_online_${profile.userId}")
                                ) {
                                    UserAvatar(
                                        displayName = profile.displayName,
                                        avatarUrl = profile.avatarUrl,
                                        avatarBase64 = profile.avatarBase64,
                                        size = TjPremiumTokens.AvatarLg,
                                        isOnline = true,
                                        showVerifiedBadge = profile.verifiedBadge
                                    )
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                                    Text(
                                        text = profile.displayName.ifBlank { strings.tjUserFallback },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SunsetCoralInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (featuredCitizen != null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "citizen_featured") {
                    Column {
                        TjSectionHeader(
                            title = strings.tabExplore,
                            accent = SunsetCoralDeep,
                            count = citizens.size
                        )
                        TjGlassPanel(
                            accent = SunsetCoralDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                                .clickable { onOpenProfile(featuredCitizen.userId) }
                                .testTag("citizen_featured_${featuredCitizen.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = featuredCitizen.displayName,
                                    avatarUrl = featuredCitizen.avatarUrl,
                                    avatarBase64 = featuredCitizen.avatarBase64,
                                    size = TjPremiumTokens.AvatarLg,
                                    isOnline = featuredCitizen.isReallyOnline(),
                                    showVerifiedBadge = featuredCitizen.verifiedBadge
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = featuredCitizen.displayName.ifBlank { strings.tjUserFallback },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SunsetCoralInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = featuredCitizen.handle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                                    if (featuredCitizen.isReallyOnline()) {
                                        TjStatePill(text = strings.onlineNow, accent = RoseDeep)
                                    }
                                }
                                Icon(
                                    Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = SunsetCoralDeep
                                )
                            }
                        }
                    }
                }
            }
            if (citizens.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = strings.noCitizensYet,
                        description = strings.citizensHint
                    )
                }
            } else {
                gridItemsIndexed(gridCitizens, key = { _, profile -> profile.userId }) { index, profile ->
                    val accent = CitizenCardColours[index % CitizenCardColours.size]
                    Surface(
                        onClick = { onOpenProfile(profile.userId) },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = SunsetCoralSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TjPremiumTokens.SpaceXs)
                            .tjCoralGridTile()
                            .testTag("citizen_${profile.userId}")
                    ) {
                        // NAYA grid card: upar accent band, beech mein
                        // bara avatar, naam, handle, neeche online pill
                        // ya chevron row.
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(accent, TjGold, RosePrimary)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = TjPremiumTokens.SpaceSm,
                                    vertical = TjPremiumTokens.SpaceMd
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                UserAvatar(
                                    displayName = profile.displayName,
                                    avatarUrl = profile.avatarUrl,
                                    avatarBase64 = profile.avatarBase64,
                                    size = TjPremiumTokens.AvatarLg,
                                    isOnline = profile.isReallyOnline(),
                                    showVerifiedBadge = profile.verifiedBadge
                                )
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = profile.displayName.ifBlank { strings.tjUserFallback },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SunsetCoralInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.handle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                if (profile.isReallyOnline()) {
                                    TjStatePill(text = strings.onlineNow, accent = RoseDeep)
                                } else {
                                    Icon(
                                        Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.width(TjPremiumTokens.IconSm)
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
                    GoldSoft.copy(alpha = 0.16f),
                    SunsetCoral.copy(alpha = 0.12f),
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
                color = if (idx % 3 == 0) GoldSoft.copy(alpha = twinkle) else Color.White.copy(alpha = twinkle),
                radius = if (idx % 4 == 0) 2.6f else 1.5f,
                center = Offset(w * sx + tiltX * 0.35f, h * sy + tiltY * 0.25f)
            )
        }

        // Translucent holographic orbital rings over the 3D floating city
        rotate(degrees = if (isLiteMode) -10f else (-10f + sin(rad).toFloat() * 4f), pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(listOf(TjGold.copy(alpha = 0.72f), SunsetCoralDeep.copy(alpha = 0.72f), SunsetCoral.copy(alpha = 0.72f))),
                topLeft = Offset(cx - w * 0.42f, cy - h * 0.22f),
                size = Size(w * 0.84f, h * 0.44f),
                style = Stroke(width = 2.0f)
            )
        }
        rotate(degrees = 14f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(listOf(SunsetCoralSoft.copy(alpha = 0.65f), GoldSoft.copy(alpha = 0.58f))),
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

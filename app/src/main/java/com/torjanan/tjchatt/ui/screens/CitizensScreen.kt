package com.torjanan.tjchatt.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.tjCoralGridTile
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.RoyalGold
import com.torjanan.tjchatt.ui.theme.RoyalGoldLight
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseVoid
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import kotlin.math.cos
import kotlin.math.sin

private val CitizenCardColours = listOf(
    Color(0xFFFF4D8D), Color(0xFF38BDF8), Color(0xFF2DD4BF),
    Color(0xFFA78BFA), Color(0xFFFBBF24), Color(0xFFFB923C),
    Color(0xFF34D399), Color(0xFFF472B6)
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

    val isDark = MaterialTheme.colorScheme.isDark
    val citizenRows = remember(citizens) { citizens.chunked(2) }

    // Design 15 (2-column Sunset Coral grid) with compact 132dp hero.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(tjCreamyBackdrop(TjScreenColours.Profile))
    ) {
        EmeraldHeaderBar(
            title = strings.tabExplore,
            subtitle = "${citizens.size} Citizens",
            section = TjUniverseSection.EXPLORE,
            colour = TjScreenColour.SUNSET_CORAL
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs),
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(SunsetCoral, RoyalGoldLight, RoyalGold, SunsetCoralDeep)
                        )
                    ),
                    colors = CardDefaults.cardColors(containerColor = SunsetCoralDeep)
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
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f, fill = false).padding(end = TjPremiumTokens.SpaceXs)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        tint = RoyalGoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                    Text(
                                        text = if (isLiteMode) "2D Eco View" else "3D • Drag to Orbit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(TjPremiumTokens.SpaceMd)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                            ) {
                                Text(
                                    text = "TJ CHATT DIGITAL UNIVERSE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${citizens.size + 1} Citizens • ${citizens.count { it.isReallyOnline() }} Online Now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyCyan
                                )
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = SunsetCoralDeep
                        )
                    },
                    placeholder = { Text(strings.headerSearch) },
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (isDark) MaterialTheme.colorScheme.surface else CreamySoft,
                        unfocusedContainerColor = if (isDark) MaterialTheme.colorScheme.surface else CreamySoft.copy(alpha = 0.92f),
                        focusedBorderColor = SunsetCoralDeep,
                        unfocusedBorderColor = SunsetCoral.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                        .testTag("citizens_search")
                )
            }
            if (citizens.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = "No citizens yet",
                        description = "Log yahan nazar ayenge jab woh TJ CHATT join karenge.",
                        accentColor = SunsetCoralDeep
                    )
                }
            } else {
                itemsIndexed(
                    items = citizenRows,
                    key = { _, pair -> pair.joinToString("_") { it.userId } }
                ) { _, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TjPremiumTokens.SpaceMd),
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        pair.forEach { profile ->
                            Surface(
                                onClick = { onOpenProfile(profile.userId) },
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else SunsetCoralSoft.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .weight(1f)
                                    .tjCoralGridTile()
                                    .testTag("citizen_${profile.userId}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceMd),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    UserAvatar(
                                        displayName = profile.displayName,
                                        avatarUrl = profile.avatarUrl,
                                        avatarBase64 = profile.avatarBase64,
                                        size = TjPremiumTokens.AvatarMd,
                                        isOnline = profile.isReallyOnline(),
                                        showVerifiedBadge = profile.verifiedBadge
                                    )
                                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = profile.displayName.ifBlank { "TJ User" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) MaterialTheme.colorScheme.onSurface else SunsetCoralInk,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (profile.isReallyOnline()) "Online Now" else profile.handle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (profile.isReallyOnline()) AquaMintDeep else SunsetCoralDeep,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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

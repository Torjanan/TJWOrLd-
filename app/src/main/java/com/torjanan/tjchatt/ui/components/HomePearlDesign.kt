package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.ui.theme.AquaLinkTeal
import com.torjanan.tjchatt.ui.theme.BadgeRose
import com.torjanan.tjchatt.ui.theme.CinzelFontFamily
import com.torjanan.tjchatt.ui.theme.OutfitFontFamily
import com.torjanan.tjchatt.ui.theme.PearlAquaMint
import com.torjanan.tjchatt.ui.theme.PearlAquaMintDeep
import com.torjanan.tjchatt.ui.theme.PearlBlushPink
import com.torjanan.tjchatt.ui.theme.PearlBlushSoft
import com.torjanan.tjchatt.ui.theme.PearlCream
import com.torjanan.tjchatt.ui.theme.PearlCreamWarm
import com.torjanan.tjchatt.ui.theme.PearlDarkBase
import com.torjanan.tjchatt.ui.theme.PearlDarkBlush
import com.torjanan.tjchatt.ui.theme.PearlDarkMint
import com.torjanan.tjchatt.ui.theme.PlusJakartaFontFamily
import com.torjanan.tjchatt.ui.theme.RoyalGold
import com.torjanan.tjchatt.ui.theme.RoyalGoldDeep
import com.torjanan.tjchatt.ui.theme.RoyalGoldLight
import com.torjanan.tjchatt.ui.theme.RoyalNavyBright
import com.torjanan.tjchatt.ui.theme.RoyalNavyDeep
import com.torjanan.tjchatt.ui.theme.RoyalNavyMuted
import com.torjanan.tjchatt.ui.theme.RoyalNavySapphire
import java.util.Calendar

/**
 * Swirling creamy pearl background infused with Aqua Mint and Soft Blush Pink
 * silk waves and gentle warm golden light flecks, faithfully matching the
 * TJ CHATT Home Screen reference aesthetic.
 */
@Composable
fun PearlAmbientBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (isDark) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(PearlDarkBase, PearlDarkMint, PearlDarkBlush, PearlDarkBase),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAquaMintDeep.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * 0.9f, h * 0.08f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.9f, h * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlBlushPink.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.85f),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * 0.12f, h * 0.85f)
                )
            } else {
                // Base creamy pearl wash
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFDF7F0),
                            PearlCream,
                            PearlCreamWarm,
                            Color(0xFFF3ECE8)
                        )
                    )
                )
                // Upper-right Aqua Mint silk plume
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFB3DFD5).copy(alpha = 0.88f),
                            PearlAquaMint.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.10f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.92f, h * 0.10f)
                )
                // Soft blush pink upper-left ribbon
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PearlBlushPink.copy(alpha = 0.72f),
                            PearlBlushSoft.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.06f, h * 0.18f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.06f, h * 0.18f)
                )
                // Mid-right gentle mint glow behind post card
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PearlAquaMint.copy(alpha = 0.70f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.86f, h * 0.56f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.86f, h * 0.56f)
                )
                // Lower-left creamy blush petal wave
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF4CCD4).copy(alpha = 0.76f),
                            PearlBlushSoft.copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.10f, h * 0.82f),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * 0.10f, h * 0.82f)
                )
                // Lower-right aqua mint wash behind Citizens orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFAADBD0).copy(alpha = 0.82f),
                            PearlAquaMint.copy(alpha = 0.40f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.94f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.90f, h * 0.94f)
                )
                // Subtle translucent pearl silk ribbon sweeping diagonally
                val silkPath = Path().apply {
                    moveTo(0f, h * 0.08f)
                    cubicTo(w * 0.32f, h * 0.01f, w * 0.56f, h * 0.16f, w, h * 0.06f)
                    lineTo(w, h * 0.24f)
                    cubicTo(w * 0.62f, h * 0.32f, w * 0.26f, h * 0.14f, 0f, h * 0.28f)
                    close()
                }
                drawPath(
                    path = silkPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.26f),
                            PearlBlushSoft.copy(alpha = 0.20f),
                            PearlAquaMint.copy(alpha = 0.22f)
                        ),
                        start = Offset(0f, h * 0.06f),
                        end = Offset(w, h * 0.28f)
                    )
                )
                val bottomSilk = Path().apply {
                    moveTo(-w * 0.05f, h * 0.74f)
                    cubicTo(w * 0.32f, h * 0.68f, w * 0.52f, h * 0.92f, w * 1.05f, h * 0.78f)
                    lineTo(w * 1.05f, h)
                    lineTo(-w * 0.05f, h)
                    close()
                }
                drawPath(
                    path = bottomSilk,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            PearlAquaMint.copy(alpha = 0.18f),
                            Color(0xFFF6DFCF).copy(alpha = 0.26f)
                        ),
                        start = Offset(0f, h * 0.74f),
                        end = Offset(w, h)
                    )
                )
                // Delicate warm golden bokeh light flecks
                val flecks = listOf(
                    Triple(0.95f, 0.135f, 18f),
                    Triple(0.89f, 0.165f, 9f),
                    Triple(0.96f, 0.21f, 14f),
                    Triple(0.05f, 0.89f, 20f),
                    Triple(0.14f, 0.95f, 12f),
                    Triple(0.76f, 0.05f, 7f),
                    Triple(0.19f, 0.09f, 6f)
                )
                flecks.forEach { (fx, fy, r) ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF4CC).copy(alpha = 0.72f),
                                RoyalGoldLight.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(w * fx, h * fy),
                            radius = r * 2.4f
                        ),
                        radius = r * 2.4f,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Ornate metallic 3-point royal crown drawn crisply on Canvas so it scales cleanly
 * above the TJ monogram, beside the greeting name, and atop the TJ AI rose orb.
 */
@Composable
fun RoyalCrownMark(
    modifier: Modifier = Modifier,
    goldLight: Color = RoyalGoldLight,
    goldMid: Color = RoyalGold,
    goldDeep: Color = RoyalGoldDeep
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val brush = Brush.verticalGradient(listOf(goldLight, goldMid, goldDeep))

        val body = Path().apply {
            moveTo(w * 0.16f, h * 0.82f)
            lineTo(w * 0.08f, h * 0.36f)
            lineTo(w * 0.32f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.56f)
            lineTo(w * 0.92f, h * 0.36f)
            lineTo(w * 0.84f, h * 0.82f)
            close()
        }
        drawPath(path = body, brush = brush, style = Fill)
        drawPath(
            path = body,
            color = goldDeep.copy(alpha = 0.65f),
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )
        // Base band
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(goldDeep, goldLight, goldMid, goldDeep)),
            topLeft = Offset(w * 0.15f, h * 0.78f),
            size = Size(w * 0.70f, h * 0.14f),
            cornerRadius = CornerRadius(h * 0.06f, h * 0.06f)
        )
        // Crown tips
        listOf(
            Offset(w * 0.08f, h * 0.32f) to w * 0.065f,
            Offset(w * 0.50f, h * 0.10f) to w * 0.08f,
            Offset(w * 0.92f, h * 0.32f) to w * 0.065f
        ).forEach { (c, r) ->
            drawCircle(color = goldLight, radius = r, center = c)
            drawCircle(
                color = goldDeep.copy(alpha = 0.45f),
                radius = r,
                center = c,
                style = Stroke(width = 0.9f)
            )
        }
    }
}

/**
 * Centered TJ CHATT golden crown monogram and tracked wordmark matching the reference.
 */
@Composable
fun TjCrownLogoMark(
    isDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val goldBrush = remember {
        Brush.verticalGradient(
            listOf(RoyalGoldLight, RoyalGold, RoyalGoldDeep)
        )
    }
    val taglineColor = if (isDark) Color(0xFFE7DFCF) else RoyalNavyDeep

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            RoyalCrownMark(
                modifier = Modifier
                    .padding(top = 0.dp)
                    .size(width = 24.dp, height = 14.dp)
            )
            Text(
                text = "TJ",
                style = TextStyle(
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 31.sp,
                    letterSpacing = (-2.2).sp,
                    lineHeight = 32.sp,
                    brush = goldBrush
                ),
                modifier = Modifier.padding(top = 9.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.offset(y = (-4).dp)
        ) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(0.8.dp)
                    .background(RoyalGold.copy(alpha = 0.75f))
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "CHATT",
                style = TextStyle(
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    letterSpacing = 2.4.sp,
                    brush = goldBrush
                ),
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(0.8.dp)
                    .background(RoyalGold.copy(alpha = 0.75f))
            )
        }
        Text(
            text = "CONNECT • SHARE • BELONG",
            style = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 5.6.sp,
                letterSpacing = 0.45.sp,
                color = taglineColor.copy(alpha = 0.88f)
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(y = (-2).dp)
        )
    }
}

/**
 * Circular glossy pearl-glass orb button with metallic Royal Gold border used for
 * Search and Notifications in the Home header. Reserves a 48.dp touch target.
 */
@Composable
fun PearlGlassOrbIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    badgeCount: Int = 0,
    isDark: Boolean = false,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(41.dp)
                .shadow(
                    elevation = 7.dp,
                    shape = CircleShape,
                    ambientColor = RoyalGold.copy(alpha = 0.25f),
                    spotColor = Color(0xFF3E6360).copy(alpha = 0.22f)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (isDark) {
                            listOf(Color(0xFF3A3548), Color(0xFF211E2D))
                        } else {
                            listOf(
                                Color(0xE8FFFFFF),
                                Color(0xD8F2FAF8),
                                Color(0xC9D5EAE5)
                            )
                        },
                        center = Offset(18f, 16f),
                        radius = 75f
                    )
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            RoyalGoldLight,
                            RoyalGold.copy(alpha = 0.85f),
                            RoyalGoldDeep.copy(alpha = 0.55f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            // Subtle inner specular highlight dome
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (isDark) 0.20f else 0.70f), Color.Transparent)
                    ),
                    topLeft = Offset(size.width * 0.18f, size.height * 0.08f),
                    size = Size(size.width * 0.64f, size.height * 0.34f)
                )
            }
            icon()
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = BadgeRose,
                shadowElevation = 3.dp,
                border = BorderStroke(1.2.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (badgeCount > 99) "99" else badgeCount.toString(),
                        color = Color.White,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Exact 3-part Home Screen top header bar:
 * - Left: Gold-ringed user avatar + time-of-day greeting + first name + tiny golden crown
 * - Center: TJ CHATT golden crown monogram logo
 * - Right: Search and Notifications pearl orb buttons with badge
 */
@Composable
fun HomePearlHeaderBar(
    displayName: String,
    avatarUrl: String,
    avatarBase64: String,
    unreadNotificationsCount: Int,
    isDark: Boolean,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning,"
            in 12..16 -> "Good afternoon,"
            else -> "Good evening,"
        }
    }
    val shortName = remember(displayName) {
        displayName.trim().substringBefore(" ").ifBlank { "TJ User" }
    }
    val primaryText = if (isDark) Color(0xFFF6EFE6) else RoyalNavyDeep
    val mutedText = if (isDark) Color(0xFFCFC6B8) else RoyalNavyMuted
    val iconTint = if (isDark) Color(0xFF9DE6DA) else Color(0xFF285F5C)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        // Left: Avatar + greeting + name + crown (gets generous weight so "Good afternoon," never truncates)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onProfileClick)
                .padding(vertical = 2.dp, horizontal = 2.dp)
                .testTag("home_profile_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(RoyalGoldLight, RoyalGold, RoyalGoldDeep)),
                        shape = CircleShape
                    )
                    .padding(1.8.dp)
                    .background(Color.White.copy(alpha = 0.9f), CircleShape)
                    .padding(1.2.dp)
            ) {
                UserAvatar(
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    avatarBase64 = avatarBase64,
                    size = 34.dp,
                    ringColors = listOf(Color.Transparent, Color.Transparent)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = greeting,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    color = mutedText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = shortName,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        color = primaryText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    RoyalCrownMark(modifier = Modifier.size(width = 12.dp, height = 8.5.dp))
                }
            }
        }

        // Center: TJ CHATT golden crown monogram logo (fits full tagline cleanly on 360dp)
        TjCrownLogoMark(
            isDark = isDark,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Right: Search & Notifications pearl orb buttons (fixed 96.dp for two 48.dp touch targets)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            PearlGlassOrbIconButton(
                onClick = onSearchClick,
                contentDescription = "Search",
                isDark = isDark,
                modifier = Modifier.testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            PearlGlassOrbIconButton(
                onClick = onNotificationsClick,
                contentDescription = "Notifications",
                badgeCount = unreadNotificationsCount,
                isDark = isDark,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = if (isDark) RoyalGoldLight else RoyalNavyDeep,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Floating crystal sphere holding the pink rose with a tiny golden crown and an
 * overlapping gold-rimmed Deep Royal Navy glass pill reading "TJ AI".
 */
@Composable
fun TjAiRoseOrbFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .width(86.dp)
            .height(92.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "Open TJ AI" }
            .testTag("tj_ai_orb_button")
    ) {
        // Outer luminous halo + crystal bubble
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFFF3B8C8).copy(alpha = 0.55f),
                    spotColor = RoyalGold.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xF5FFF9F4),
                            Color(0xD8F8E5E8),
                            Color(0xC2D3EAE4)
                        ),
                        center = Offset(55f, 45f),
                        radius = 125f
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            RoyalGoldLight,
                            RoyalGold,
                            Color.White.copy(alpha = 0.85f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            // Soft inner pink glow behind the rose
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66FFB8CC), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.55f),
                        radius = size.width * 0.48f
                    )
                )
            }
            Image(
                painter = painterResource(id = R.drawable.rose_pink),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(56.dp)
                    .offset(y = 3.dp)
            )
            // Tiny golden crown perched atop the rose
            RoyalCrownMark(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .size(width = 16.dp, height = 10.dp)
            )
            // Glossy crystal dome reflection & tiny sparkles
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.78f), Color.Transparent)
                    ),
                    startAngle = 200f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.12f, size.height * 0.08f),
                    size = Size(size.width * 0.76f, size.height * 0.52f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawSparkleStar(Offset(size.width * 0.24f, size.height * 0.28f), 4.5f, Color.White.copy(alpha = 0.9f))
                drawSparkleStar(Offset(size.width * 0.78f, size.height * 0.24f), 3.8f, RoyalGoldLight.copy(alpha = 0.95f))
            }
        }

        // Overlapping gold-rimmed navy frosted pill: "TJ AI"
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .height(26.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(50),
                    spotColor = RoyalNavySapphire.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xE8354E6E),
                            Color(0xEB1F345C),
                            Color(0xE82D5462)
                        )
                    )
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.horizontalGradient(
                        listOf(RoyalGoldLight, RoyalGold, RoyalGoldLight)
                    ),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(modifier = Modifier.size(9.dp)) {
                    drawSparkleStar(center, size.minDimension * 0.55f, RoyalGoldLight)
                }
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "TJ AI",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.4.sp,
                    color = Color(0xFFFFF8E8),
                    maxLines = 1
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color, style = Fill)
}

/**
 * Reusable Design 16 floating crystal orb action button (48dp touch target,
 * crisp metallic gold rim, specular dome, optional compact count label).
 */
@Composable
fun PearlDesign16OrbAction(
    onClick: () -> Unit,
    contentDescription: String,
    tint: Color,
    isDark: Boolean,
    countText: String? = null,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val labelColor = if (isDark) Color(0xFFF3ECE2) else RoyalNavyDeep
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .shadow(
                    elevation = if (active) 7.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = tint.copy(alpha = 0.28f),
                    spotColor = RoyalGold.copy(alpha = 0.22f)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (isDark) {
                            listOf(
                                tint.copy(alpha = if (active) 0.48f else 0.24f),
                                Color(0xCC241D2E)
                            )
                        } else {
                            listOf(
                                Color(0xF0FFFFFF),
                                tint.copy(alpha = if (active) 0.28f else 0.14f),
                                PearlAquaMint.copy(alpha = 0.20f)
                            )
                        },
                        center = Offset(16f, 14f),
                        radius = 70f
                    )
                )
                .border(
                    width = if (active) 1.5.dp else 1.1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.92f),
                            if (active) RoyalGold else RoyalGoldLight.copy(alpha = 0.85f),
                            tint.copy(alpha = 0.60f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            icon()
        }
        if (!countText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = countText,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

enum class PearlOrbTabKind { HOME, CHATS, REELS, CITIZENS }

data class PearlOrbTabSpec(
    val route: String,
    val label: String,
    val kind: PearlOrbTabKind,
    val badgeCount: Int = 0,
    val testTag: String
)

/**
 * Four large 3D glossy floating crystal navigation orbs floating directly over the
 * ambient background (no rectangular dock card). Exact order: Home, Chats, Reels, Citizens.
 */
@Composable
fun PearlBottomNavOrbRow(
    tabs: List<PearlOrbTabSpec>,
    selectedRoute: String?,
    isDark: Boolean,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.Transparent,
                            PearlDarkBase.copy(alpha = 0.72f),
                            PearlDarkBase.copy(alpha = 0.94f)
                        )
                    } else {
                        listOf(
                            Color.Transparent,
                            PearlCream.copy(alpha = 0.78f),
                            PearlCream.copy(alpha = 0.96f)
                        )
                    }
                )
            )
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp)
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            tabs.forEach { tab ->
                val selected = selectedRoute == tab.route
                PearlNavOrbButton(
                    spec = tab,
                    selected = selected,
                    isDark = isDark,
                    onClick = { onTabSelected(tab.route) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PearlNavOrbButton(
    spec: PearlOrbTabSpec,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orbSize: Dp by animateDpAsState(
        targetValue = if (selected) 64.dp else 56.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "orb_size_${spec.route}"
    )
    val labelScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = tween(180),
        label = "orb_label_scale_${spec.route}"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            isDark && selected -> RoyalGoldLight
            isDark -> Color(0xFFE5DFD4)
            else -> RoyalNavyDeep
        },
        label = "orb_label_color_${spec.route}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 2.dp)
            .testTag(spec.testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(72.dp)
        ) {
            // Luminous outer golden glow halo for the active orb
            if (selected) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                RoyalGoldLight.copy(alpha = 0.65f),
                                RoyalGold.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
                }
            }

            // 3D glossy crystal sphere
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(orbSize)
                    .shadow(
                        elevation = if (selected) 14.dp else 9.dp,
                        shape = CircleShape,
                        ambientColor = if (selected) RoyalGold.copy(alpha = 0.55f) else Color(0xFF426164).copy(alpha = 0.24f),
                        spotColor = if (selected) RoyalNavySapphire.copy(alpha = 0.55f) else Color(0xFF426164).copy(alpha = 0.28f)
                    )
                    .clip(CircleShape)
                    .background(orbFillBrush(spec.kind, selected, isDark))
                    .border(
                        width = if (selected) 2.2.dp else 1.4.dp,
                        brush = orbBorderBrush(selected),
                        shape = CircleShape
                    )
            ) {
                // Inner glass bevel & specular crescent reflection
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (selected) 0.42f else 0.85f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(size.width * 0.16f, size.height * 0.06f),
                        size = Size(size.width * 0.68f, size.height * 0.34f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                if (selected) Color(0x44FFFFFF) else Color(0x40FFFFFF)
                            )
                        )
                    )
                }

                // Crisp custom 3D icon matching each reference orb
                when (spec.kind) {
                    PearlOrbTabKind.HOME -> HomeHouseOrbIcon(selected = selected, isDark = isDark)
                    PearlOrbTabKind.CHATS -> ChatsBubbleOrbIcon(selected = selected)
                    PearlOrbTabKind.REELS -> FilmReelOrbIcon(selected = selected)
                    PearlOrbTabKind.CITIZENS -> CitizensGoldGroupOrbIcon(selected = selected)
                }
            }

            if (spec.badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = BadgeRose,
                    border = BorderStroke(1.2.dp, Color.White),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (spec.badgeCount > 99) "99" else spec.badgeCount.toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = spec.label,
            fontFamily = PlusJakartaFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 12.sp,
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.scale(labelScale)
        )
        Spacer(modifier = Modifier.height(3.dp))
        // Glowing golden dot below active tab label
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        Brush.radialGradient(listOf(RoyalGoldLight, RoyalGold))
                    } else {
                        Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )
    }
}

private fun orbFillBrush(kind: PearlOrbTabKind, selected: Boolean, isDark: Boolean): Brush {
    if (selected) {
        return Brush.radialGradient(
            colors = listOf(
                Color(0xFF3E58B5),
                RoyalNavyBright,
                RoyalNavyDeep,
                RoyalNavySapphire
            ),
            center = Offset(72f, 52f),
            radius = 165f
        )
    }
    return when (kind) {
        PearlOrbTabKind.HOME -> Brush.radialGradient(
            colors = if (isDark) listOf(Color(0xFF3C446B), Color(0xFF1F2340))
            else listOf(Color(0xFFFDFDFF), Color(0xFFE7EBF8), Color(0xFFC8D2EE))
        )
        PearlOrbTabKind.CHATS -> Brush.radialGradient(
            colors = if (isDark) listOf(Color(0xFF285554), Color(0xFF163235))
            else listOf(Color(0xFFF7FFFD), Color(0xFFD6F1EC), Color(0xFF9FD9CE))
        )
        PearlOrbTabKind.REELS -> Brush.radialGradient(
            colors = if (isDark) listOf(Color(0xFF4B3744), Color(0xFF291D28))
            else listOf(Color(0xFFFFFBFD), Color(0xFFF6ECEE), Color(0xFFE3D5DA))
        )
        PearlOrbTabKind.CITIZENS -> Brush.radialGradient(
            colors = if (isDark) listOf(Color(0xFF4C4530), Color(0xFF29241B))
            else listOf(Color(0xFFFAFCF6), Color(0xFFDFEFE4), Color(0xFFB5DDD0))
        )
    }
}

private fun orbBorderBrush(selected: Boolean): Brush =
    if (selected) {
        Brush.linearGradient(
            listOf(RoyalGoldLight, RoyalGold, RoyalGoldLight, RoyalGoldDeep, RoyalGoldLight)
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                RoyalGoldLight.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.85f)
            )
        )
    }

@Composable
private fun HomeHouseOrbIcon(selected: Boolean, isDark: Boolean) {
    val fill = when {
        selected -> Brush.verticalGradient(listOf(Color(0xFFFFFDF7), Color(0xFFF3E2B6)))
        isDark -> Brush.verticalGradient(listOf(RoyalGoldLight, RoyalGold))
        else -> Brush.verticalGradient(listOf(RoyalNavyBright, RoyalNavyDeep))
    }
    Canvas(modifier = Modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.86f)
            lineTo(w * 0.59f, h * 0.86f)
            lineTo(w * 0.59f, h * 0.60f)
            lineTo(w * 0.41f, h * 0.60f)
            lineTo(w * 0.41f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.48f)
            lineTo(w * 0.10f, h * 0.48f)
            close()
        }
        drawPath(path = path, brush = fill, style = Fill)
    }
}

@Composable
private fun ChatsBubbleOrbIcon(selected: Boolean) {
    val strokeColor = if (selected) Color(0xFFE7FFF9) else AquaLinkTeal
    Canvas(modifier = Modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val bubble = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            cubicTo(w * 0.77f, h * 0.14f, w * 0.90f, h * 0.30f, w * 0.90f, h * 0.48f)
            cubicTo(w * 0.90f, h * 0.66f, w * 0.77f, h * 0.80f, w * 0.50f, h * 0.80f)
            lineTo(w * 0.34f, h * 0.80f)
            lineTo(w * 0.16f, h * 0.90f)
            lineTo(w * 0.22f, h * 0.72f)
            cubicTo(w * 0.14f, h * 0.66f, w * 0.10f, h * 0.57f, w * 0.10f, h * 0.48f)
            cubicTo(w * 0.10f, h * 0.30f, w * 0.23f, h * 0.14f, w * 0.50f, h * 0.14f)
            close()
        }
        drawPath(
            path = bubble,
            color = strokeColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        listOf(0.34f, 0.50f, 0.66f).forEach { fx ->
            drawCircle(color = strokeColor, radius = 2.dp.toPx(), center = Offset(w * fx, h * 0.48f))
        }
    }
}

@Composable
private fun FilmReelOrbIcon(selected: Boolean) {
    val reelColor = if (selected) Color(0xFFFDF7F0) else RoyalNavyDeep
    Canvas(modifier = Modifier.size(27.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f
        drawCircle(color = reelColor, radius = r, center = c, style = Fill)
        // Perforated holes
        val cutColor = if (selected) RoyalNavyDeep else Color(0xFFF6EEF0)
        drawCircle(color = cutColor, radius = r * 0.14f, center = c)
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60.0) - 90.0)
            val hx = c.x + (r * 0.54f * kotlin.math.cos(angle)).toFloat()
            val hy = c.y + (r * 0.54f * kotlin.math.sin(angle)).toFloat()
            drawCircle(color = cutColor, radius = r * 0.19f, center = Offset(hx, hy))
        }
    }
}

@Composable
private fun CitizensGoldGroupOrbIcon(selected: Boolean) {
    val goldBrush = if (selected) {
        Brush.verticalGradient(listOf(Color(0xFFFFF8DF), RoyalGoldLight, RoyalGold))
    } else {
        Brush.verticalGradient(listOf(RoyalGoldLight, RoyalGold, RoyalGoldDeep))
    }
    Canvas(modifier = Modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        // Left & right secondary figures
        listOf(0.24f, 0.76f).forEach { fx ->
            drawCircle(brush = goldBrush, radius = w * 0.115f, center = Offset(w * fx, h * 0.36f))
            val sideBody = Path().apply {
                moveTo(w * (fx - 0.18f), h * 0.76f)
                cubicTo(w * (fx - 0.18f), h * 0.54f, w * (fx - 0.10f), h * 0.50f, w * fx, h * 0.50f)
                cubicTo(w * (fx + 0.10f), h * 0.50f, w * (fx + 0.18f), h * 0.54f, w * (fx + 0.18f), h * 0.76f)
                close()
            }
            drawPath(path = sideBody, brush = goldBrush, style = Fill)
        }
        // Center primary figure
        drawCircle(brush = goldBrush, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.30f))
        val centerBody = Path().apply {
            moveTo(w * 0.25f, h * 0.80f)
            cubicTo(w * 0.25f, h * 0.52f, w * 0.36f, h * 0.47f, w * 0.50f, h * 0.47f)
            cubicTo(w * 0.64f, h * 0.47f, w * 0.75f, h * 0.52f, w * 0.75f, h * 0.80f)
            close()
        }
        drawPath(path = centerBody, brush = goldBrush, style = Fill)
    }
}

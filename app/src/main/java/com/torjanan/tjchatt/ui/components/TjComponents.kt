package com.torjanan.tjchatt.ui.components

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.MediaDownloadHelper
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.OutfitFontFamily
import com.torjanan.tjchatt.ui.theme.CreamDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.UniverseGlassLight
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.AquaLinkTeal
import com.torjanan.tjchatt.ui.theme.PearlAquaMint
import com.torjanan.tjchatt.ui.theme.PearlBlushPink
import com.torjanan.tjchatt.ui.theme.PearlCream
import com.torjanan.tjchatt.ui.theme.PearlCreamWarm
import com.torjanan.tjchatt.ui.theme.PearlDarkBase
import com.torjanan.tjchatt.ui.theme.PearlDarkBlush
import com.torjanan.tjchatt.ui.theme.PearlDarkMint
import com.torjanan.tjchatt.ui.theme.PearlGlassBlushTint
import com.torjanan.tjchatt.ui.theme.PearlGlassFill
import com.torjanan.tjchatt.ui.theme.PearlGlassMintTint
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.RoyalGold
import com.torjanan.tjchatt.ui.theme.RoyalGoldDeep
import com.torjanan.tjchatt.ui.theme.RoyalGoldLight
import com.torjanan.tjchatt.ui.theme.RoyalNavyDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.accent
import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Futuristic 3D orbital emblem for TJ CHATT DIGITAL UNIVERSE, combining tilted planetary rings,
 * multicolor nebula depth, and the signature TJ core without heavy GPU overhead.
 */
@Composable
fun UniverseOrbitalLogo(
    size: Dp = 112.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val orbitAngle = if (animate) {
        val transition = rememberInfiniteTransition(label = "universe_orbit")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_deg"
        ).value
    } else {
        28f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = minDim / 2f

            // Ambient holographic nebula halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoseSoft.copy(alpha = 0.42f),
                        RosePrimary.copy(alpha = 0.28f),
                        CosmicPink.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer tilted orbital ring 1
            rotate(degrees = orbitAngle * 0.6f, pivot = center) {
                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(RoseSoft, RosePrimary, CosmicPink, YellowHeartGold)
                    ),
                    topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.36f),
                    size = Size(radius * 1.88f, radius * 0.72f),
                    style = Stroke(width = (minDim * 0.032f).coerceAtLeast(2.2f))
                )
            }

            // Counter-tilted orbital ring 2
            rotate(degrees = -orbitAngle * 0.45f - 48f, pivot = center) {
                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(GoldSoft, RoseSoft, RosePrimary)
                    ),
                    topLeft = Offset(center.x - radius * 0.86f, center.y - radius * 0.32f),
                    size = Size(radius * 1.72f, radius * 0.64f),
                    style = Stroke(width = (minDim * 0.025f).coerceAtLeast(1.8f))
                )
            }

            // Orbiting energy satellite node
            val rad = Math.toRadians(orbitAngle.toDouble())
            val satX = center.x + (radius * 0.80f * cos(rad)).toFloat()
            val satY = center.y + (radius * 0.34f * sin(rad)).toFloat()
            drawCircle(
                color = YellowHeartGold,
                radius = (minDim * 0.048f).coerceAtLeast(3.2f),
                center = Offset(satX, satY)
            )
        }

        // Inner TJ creator core orb
        TjBrandOrb(size = size * 0.66f)
    }
}

/**
 * Branded glowing TJ orb featuring the creator portrait and bold TJ emblem,
 * shown on Splash, Auth, and app headers.
 */
@Composable
fun TjBrandOrb(
    size: Dp = 96.dp,
    accentColors: List<Color> = listOf(RoseSoft, RosePrimary, GoldSoft),
    modifier: Modifier = Modifier
) {
    val photoSize = size * 0.80f
    val badgeHeight = (size.value * 0.30f).dp.coerceAtLeast(14.dp)
    val badgeFontSize = (size.value * 0.16f).coerceAtLeast(8.5f).sp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColors.first().copy(alpha = 0.50f),
                        accentColors.last().copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(colors = accentColors),
                radius = radius * 0.85f,
                center = center,
                style = Stroke(width = (size.toPx() * 0.048f).coerceAtLeast(2.2f))
            )
            // 3D sphere finish: top-left specular highlight + bottom shade
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(center.x - radius * 0.34f, center.y - radius * 0.40f),
                    radius = radius * 0.55f
                ),
                radius = radius * 0.55f,
                center = Offset(center.x - radius * 0.34f, center.y - radius * 0.40f)
            )
            drawArc(
                color = Color.Black.copy(alpha = 0.22f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.80f, center.y - radius * 0.80f),
                size = Size(radius * 1.60f, radius * 1.60f),
                style = Stroke(width = (size.toPx() * 0.05f).coerceAtLeast(2.4f))
            )
        }
        Image(
            painter = painterResource(id = R.drawable.tj_creator_photo),
            contentDescription = "TJ CHATT creator emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(photoSize)
                .clip(CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF3A222B), RoseDeep))
                )
                .border(1.3.dp, accentColors.first(), RoundedCornerShape(50))
                .padding(horizontal = (size.value * 0.06f).dp.coerceAtLeast(4.dp), vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "TJ",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = badgeFontSize,
                lineHeight = badgeFontSize,
                modifier = Modifier.padding(vertical = if (badgeHeight > 20.dp) 1.dp else 0.dp)
            )
        }
    }
}

/**
 * Lightweight ambient spatial backdrop giving translucent glass cards luminous depth
 * across Midnight Obsidian (dark) and Clean Editorial Glass (light) themes.
 */
@Composable
fun SpatialBackdrop(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // Lightweight static Pearl Glass backdrop (zero continuous animation loops)
    // so low-end Android devices stay smooth while keeping luminous depth.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) PearlDarkBase else PearlCream)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(PearlDarkBase, PearlDarkMint, PearlDarkBlush, PearlDarkBase)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlLavender.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.12f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = w * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAquaMint.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.56f),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.88f, h * 0.56f),
                    radius = w * 0.68f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SunsetCoral.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.88f),
                        radius = w * 0.60f
                    ),
                    center = Offset(w * 0.25f, h * 0.88f),
                    radius = w * 0.60f
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFDF8F2), PearlCream, PearlCreamWarm)
                    )
                )
                // Aqua Mint upper-right wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAquaMint.copy(alpha = 0.70f), Color.Transparent),
                        center = Offset(w * 0.90f, h * 0.10f),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.90f, h * 0.10f),
                    radius = w * 0.68f
                )
                // Pearl Lavender upper-left mist
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlLavender.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(w * 0.08f, h * 0.22f),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.08f, h * 0.22f),
                    radius = w * 0.62f
                )
                // Sunset Coral / blush lower-left glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlBlushPink.copy(alpha = 0.62f), SunsetCoral.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.80f),
                        radius = w * 0.66f
                    ),
                    center = Offset(w * 0.14f, h * 0.80f),
                    radius = w * 0.66f
                )
                // Subtle Royal Gold gleam
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(RoyalGoldLight.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.88f),
                        radius = w * 0.50f
                    ),
                    center = Offset(w * 0.82f, h * 0.88f),
                    radius = w * 0.50f
                )
            }
        }
        content()
    }
}

/**
 * Reusable spatial frosted glass container with top-lit specular hairline border.
 */
@Composable
fun UniverseGlassCard(
    modifier: Modifier = Modifier,
    borderColors: List<Color> = listOf(Color.White.copy(alpha = 0.90f), RoyalGoldLight, RoyalGold.copy(alpha = 0.70f)),
    cornerRadius: Dp = TjPremiumTokens.RadiusLg,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f || isSystemInDarkTheme() && MaterialTheme.colorScheme.surface.red < 0.2f
    val containerColor = if (isDark) Color(0xDC272133) else PearlGlassFill
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = 1.15.dp,
            brush = Brush.linearGradient(
                if (isDark) listOf(Color.White.copy(alpha = 0.28f), RoyalGoldLight.copy(alpha = 0.65f), RoyalGold.copy(alpha = 0.40f))
                else borderColors
            )
        ),
        shadowElevation = if (isDark) 5.dp else 7.dp
    ) {
        Column(content = content)
    }
}

/**
 * Sleek translucent spatial glass top bar supporting per-section atmospheric accents.
 */
@Composable
fun EmeraldHeaderBar(
    title: String,
    subtitle: String? = null,
    showBack: Boolean = false,
    showLogo: Boolean = true,
    onBack: () -> Unit = {},
    section: TjUniverseSection = TjUniverseSection.HOME,
    colour: TjScreenColour? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isDarkHeader = MaterialTheme.colorScheme.background.red < 0.2f
    if (colour != null) {
        TjGlassTopBar(
            title = title,
            subtitle = subtitle,
            colour = colour,
            showBack = showBack,
            showLogo = showLogo,
            onBack = onBack,
            actions = actions
        )
        return
    }
    val themeAccent = section.accent(isDark = isDarkHeader)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(colors = themeAccent.headerGradient))
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                TjGlassIconButton(
                    onClick = onBack,
                    size = TjPremiumTokens.AvatarMd,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            }
            if (showLogo) {
                TjBrandOrb(
                    size = if (showBack) 34.dp else 40.dp,
                    accentColors = listOf(themeAccent.accentSecondary, themeAccent.accent, RoseSoft)
                )
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkHeader) Color(0xFFF7F0E6) else RoyalNavyDeep,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDarkHeader) RoyalGoldLight.copy(alpha = 0.85f) else RoyalNavyDeep.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
                content = actions
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            RoyalGoldLight.copy(alpha = 0.75f),
                            RoyalGold.copy(alpha = 0.85f),
                            themeAccent.accent.copy(alpha = 0.35f),
                            RoyalGoldLight.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Spatial glass pill segmented selector with specular rim and luminous active capsule.
 */
@Composable
fun TjSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList(),
    activeColor: Color = MaterialTheme.colorScheme.primary,
    colours: List<TjScreenColour>? = null
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm),
        shape = RoundedCornerShape(50),
        color = if (isDark) Color(0xBD251F30) else PearlGlassFill,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                if (isDark) listOf(Color.White.copy(alpha = 0.25f), RoyalGold.copy(alpha = 0.45f), Color.White.copy(alpha = 0.20f))
                else listOf(Color.White.copy(alpha = 0.90f), RoyalGoldLight, RoyalGold.copy(alpha = 0.50f))
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TjPremiumTokens.SpaceXs),
            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val tabFamily = colours?.getOrNull(index)?.family()
                val bgColor by animateColorAsState(
                    targetValue = when {
                        selected && tabFamily != null -> tabFamily.deep
                        selected && isDark -> RoyalSapphire
                        selected -> RoyalNavyDeep
                        isDark -> Color.Transparent
                        else -> Color(0x66FFFFFF)
                    },
                    label = "tab_bg_$index"
                )
                val textColor by animateColorAsState(
                    targetValue = when {
                        selected -> Color(0xFFFFF8E8)
                        isDark -> Color(0xFFDCD3C8)
                        tabFamily != null -> tabFamily.ink
                        else -> RoyalNavyDeep.copy(alpha = 0.80f)
                    },
                    label = "tab_fg_$index"
                )
                val tag = testTags.getOrNull(index).orEmpty()
                Surface(
                    onClick = { onSelectTab(index) },
                    shape = RoundedCornerShape(50),
                    color = bgColor,
                    border = if (selected) {
                        BorderStroke(1.1.dp, Brush.horizontalGradient(listOf(RoyalGoldLight, RoyalGold)))
                    } else {
                        BorderStroke(0.6.dp, Color.Transparent)
                    },
                    shadowElevation = if (selected) 4.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(TjPremiumTokens.ChipHeight)
                        .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceXs)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Abdul's rose for a [HeartReaction]: the dew-covered pink rose from his
 * photo, background removed, recoloured per reaction (black / pink /
 * yellow / bandaged with cream stripe / broken wilting maroon). Real
 * photo asset (512px WebP) so the beauty, petal layers and dew drops stay
 * sharp from picker size down to the small like button. [muted] is the
 * pale unselected rose.
 */
@Composable
fun FlowerReactionIcon(
    reaction: HeartReaction,
    modifier: Modifier = Modifier,
    muted: Boolean = false
) {
    val resId = when {
        muted -> R.drawable.rose_muted
        reaction == HeartReaction.BLACK -> R.drawable.rose_black
        reaction == HeartReaction.RED -> R.drawable.rose_pink
        reaction == HeartReaction.YELLOW -> R.drawable.rose_yellow
        reaction == HeartReaction.BANDAGED -> R.drawable.rose_bandaged
        else -> R.drawable.rose_broken
    }
    Image(
        painter = painterResource(resId),
        contentDescription = reaction.label,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

/**
 * Flower reaction button: tap = quick pink flower (tap again removes),
 * long-press opens Abdul's five flowers (black, pink, yellow, bandaged,
 * broken — same stored keys as the old hearts). Shows total count plus the
 * per-flower breakdown where counts exist. Used on posts, videos, reels.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeartReactionButton(
    current: HeartReaction?,
    count: Long,
    reactionCounts: Map<String, Long> = emptyMap(),
    onReact: (HeartReaction?) -> Unit,
    modifier: Modifier = Modifier,
    darkBackdrop: Boolean = false,
    compactRail: Boolean = false
) {
    var pickerOpen by remember { mutableStateOf(false) }
    val pressSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val breakdown = HeartReaction.breakdown(reactionCounts)
    val scale by animateFloatAsState(
        targetValue = if (current != null) 1.1f else 1f,
        label = "flower_reaction_scale"
    )

    Box(modifier = modifier) {
        if (compactRail) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .tjPressDepth(pressSource)
                        .combinedClickable(
                            interactionSource = pressSource,
                            indication = null,
                            onClick = { onReact(if (current == null) HeartReaction.RED else null) },
                            onLongClick = { pickerOpen = true }
                        )
                        .testTag("heart_reaction_button"),
                    contentAlignment = Alignment.Center
                ) {
                    FlowerReactionIcon(
                        reaction = current ?: HeartReaction.RED,
                        muted = current == null,
                        modifier = Modifier.size(38.dp).scale(scale)
                    )
                }
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(RosePrimary.copy(alpha = 0.55f))
                        .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 1.dp)
                )
                if (breakdown.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        breakdown.take(2).forEach { (reaction, n) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                FlowerReactionIcon(reaction, Modifier.size(14.dp))
                                Text(
                                    text = "$n",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val bgColor = when {
                current != null && darkBackdrop -> RosePrimary.copy(alpha = 0.55f)
                current != null -> RosePrimary.copy(alpha = 0.20f)
                darkBackdrop -> Color.Black.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(
                    1.dp,
                    if (current != null) RosePrimary.copy(alpha = 0.55f) else Color.Transparent
                ),
                modifier = Modifier
                    .tjPressDepth(pressSource)
                    .clip(RoundedCornerShape(50))
                    .combinedClickable(
                        interactionSource = pressSource,
                        indication = null,
                        onClick = { onReact(if (current == null) HeartReaction.RED else null) },
                        onLongClick = { pickerOpen = true }
                    )
                    .testTag("heart_reaction_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowerReactionIcon(
                        reaction = current ?: HeartReaction.RED,
                        muted = current == null,
                        modifier = Modifier.size(TjPremiumTokens.IconLg).scale(scale)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (current != null) FontWeight.Bold else FontWeight.SemiBold,
                        color = when {
                            darkBackdrop -> Color.White
                            current != null -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    if (breakdown.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        breakdown.take(3).forEach { (reaction, n) ->
                            FlowerReactionIcon(reaction, Modifier.size(TjPremiumTokens.IconSm))
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            Text(
                                text = "$n",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (darkBackdrop) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                        }
                    }
                }
            }
        }

        DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
            Row(
                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
            ) {
                HeartReaction.entries.forEach { reaction ->
                    Surface(
                        shape = CircleShape,
                        color = if (reaction == current) {
                            RosePrimary.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                pickerOpen = false
                                onReact(if (reaction == current) null else reaction)
                            }
                            .testTag("heart_option_${reaction.key}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            FlowerReactionIcon(reaction, Modifier.size(38.dp))
                        }
                    }
                }
            }
            Text(
                text = "Apna phool chuno",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
            )
        }
    }
}

/**
 * Displays user avatar from Base64, remote URL, or gradient initials with optional online indicator.
 */
@Composable
fun UserAvatar(
    displayName: String,
    avatarUrl: String = "",
    avatarBase64: String = "",
    size: Dp = TjPremiumTokens.AvatarMd,
    isOnline: Boolean = false,
    showVerifiedBadge: Boolean = false,
    ringColors: List<Color> = listOf(CreamDeep, RoseSoft, RosePrimary),
    modifier: Modifier = Modifier
) {
    // Cloudinary avatarUrl wins; legacy avatarBase64 is only the fallback.
    val avatarSource = remember(avatarUrl, avatarBase64) {
        ImageUtils.resolveImageSource(avatarUrl, avatarBase64)
    }
    val decodedBitmap = rememberBase64Bitmap(avatarUrl, avatarBase64)
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(ringColors))
                .border(1.4.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarSource.kind == com.torjanan.tjchatt.core.ImageSourceKind.URL -> {
                    AsyncImage(
                        model = avatarSource.value,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    val initials = displayName
                        .trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "TJ" }
                    Text(
                        text = initials,
                        color = RoseDeep,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp
                    )
                }
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).dp.coerceAtLeast(10.dp))
                    .clip(CircleShape)
                    .background(Color(0xFF2E9E6B))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
        if (showVerifiedBadge) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Verified",
                tint = RosePrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.30f).dp.coerceAtLeast(14.dp))
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun OfflineBanner(isOffline: Boolean) {
    if (!isOffline) return
    val strings = LocalAppStrings.current
    Surface(
        color = Color(0xFF3A222B), // warm plum banner, white writing both modes
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = strings.offlineQueued,
                tint = YellowHeartGold,
                modifier = Modifier.size(TjPremiumTokens.IconSm)
            )
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Text(
                text = strings.offlineQueued,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

@Composable
fun OnlineSyncPill(
    isOffline: Boolean,
    isSyncing: Boolean = false
) {
    val strings = LocalAppStrings.current
    val (icon, text, tint) = when {
        isOffline -> Triple(Icons.Filled.CloudOff, strings.offlineQueued, YellowHeartGold)
        isSyncing -> Triple(Icons.Filled.CloudSync, strings.syncingNow, RosePrimary)
        else -> Triple(Icons.Filled.CloudDone, strings.onlineSynced, Color(0xFF2E9E6B))
    }
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            // Icon only: the full "Online - Synced" text squeezed the
            // header name into "Vi...". Status stays in contentDescription.
        }
    }
}

@Composable
fun HdQualityToggleChip(
    hdEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    detailText: String? = null,
    testTag: String = "hd_quality_toggle"
) {
    val containerColor by animateColorAsState(
        targetValue = if (hdEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        label = "hd_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (hdEnabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        },
        label = "hd_chip_border"
    )
    Surface(
        onClick = { if (enabled) onToggle(!hdEnabled) },
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                    .background(if (hdEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                    .padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Hd,
                    contentDescription = if (hdEnabled) "HD quality enabled" else "Standard quality",
                    tint = if (hdEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                )
            }
            Column {
                Text(
                    text = if (hdEnabled) "HD Quality • ON" else "Standard Quality",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (hdEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                val subtitle = buildString {
                    append(if (hdEnabled) "High clarity upload" else "Faster upload")
                    if (!detailText.isNullOrBlank()) {
                        append(" • ")
                        append(detailText)
                    }
                }
                Text(
                    text = subtitle,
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
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(TjPremiumTokens.ScreenPadding),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
        border = BorderStroke(
            0.9.dp,
            Brush.verticalGradient(listOf(SpecularWhiteHigh, accentColor.copy(alpha = 0.35f), SpecularWhiteLow))
        ),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TjPremiumTokens.SpaceXl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TjPremiumIconHalo(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.ScreenPadding))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                TjGlassButton(tone = TjGlassTone.NEUTRAL, onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    isLiked: Boolean,
    currentReaction: HeartReaction? = null,
    onReact: (HeartReaction?) -> Unit = {},
    isOwnPost: Boolean,
    authorProfile: PublicProfile? = null,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAuthorClick: () -> Unit = {},
    // Kept for caller compatibility. Fullscreen is shown inside
    // PostCard (URL and bitmap alike) so the post's source identity
    // travels with the photo and the download tap can re-check the
    // owner's don't-share/privacy lock fresh; a bitmap+Boolean handed
    // to a screen lost that identity and bypassed the re-check.
    onPhotoClick: (ImageBitmap, Boolean) -> Unit = { _, _ -> },
    onBlockAuthorClick: (() -> Unit)? = null,
    isSaved: Boolean = false,
    onSaveClick: (() -> Unit)? = null,
    isAuthorLive: Boolean = false,
    onLiveBadgeClick: (() -> Unit)? = null,
    // False where the viewer must not save this media (e.g. blocked author
    // profile); the Download item is then not offered at all.
    canDownloadMedia: Boolean = true,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    colour: TjScreenColour? = null
) {
    val strings = LocalAppStrings.current
    val downloadMedia = rememberTjMediaDownloader()
    val canSharePost = post.allowShare || isOwnPost
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    // URL wins: no base64 decode when Coil will load photoUrl.
    val photoBitmap = rememberBase64Bitmap(post.photoUrl, post.photoBase64)
    // Cloudinary photoUrl preferred over legacy photoBase64 (Models contract).
    val photoSource = remember(post.photoUrl, post.photoBase64) {
        ImageUtils.resolveImageSource(post.photoUrl, post.photoBase64)
    }
    var showFullScreenUrlPhoto by remember { mutableStateOf(false) }
    var showFullScreenBitmapPhoto by remember { mutableStateOf(false) }
    val resolvedName = authorProfile?.displayName?.ifBlank { post.authorName } ?: post.authorName
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { post.authorAvatarUrl } ?: post.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()
    val isOnline = authorProfile?.isReallyOnline() == true
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val cardFamily = colour?.family()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            .tjCardPressDepth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isDark -> Color(0xDC272133)
                cardFamily != null -> cardFamily.soft.copy(alpha = 0.62f)
                else -> PearlGlassFill
            }
        ),
        border = BorderStroke(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                when {
                    isDark -> listOf(
                        Color.White.copy(alpha = 0.30f),
                        RoyalGoldLight.copy(alpha = 0.55f),
                        RoyalGold.copy(alpha = 0.35f)
                    )
                    cardFamily != null -> listOf(
                        cardFamily.main.copy(alpha = 0.65f),
                        RoyalGoldLight.copy(alpha = 0.85f),
                        cardFamily.soft
                    )
                    else -> listOf(
                        Color.White.copy(alpha = 0.95f),
                        RoyalGoldLight.copy(alpha = 0.90f),
                        RoyalGold.copy(alpha = 0.65f)
                    )
                }
            )
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 6.dp else 5.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceLg, vertical = TjPremiumTokens.ScreenPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        .clickable { onAuthorClick() }
                        .padding(vertical = TjPremiumTokens.SpaceXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = TjPremiumTokens.AvatarMd,
                        isOnline = isOnline,
                        ringColors = if (isAuthorLive) {
                            listOf(LiveCrimson, LiveRose, GoldenAmber)
                        } else {
                            listOf(RosePrimary, RoseSoft, CosmicPink)
                        }
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            Text(
                                text = resolvedName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isAuthorLive) {
                                Surface(
                                    onClick = { onLiveBadgeClick?.invoke() },
                                    shape = RoundedCornerShape(50),
                                    color = LiveCrimson,
                                    modifier = Modifier.testTag("post_author_live_badge_${post.authorId}")
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${post.authorHandle} • ${formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onSaveClick != null) {
                    TjGlassIconButton(onClick = onSaveClick) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isSaved) "Remove from Favourites" else "Add to Favourites",
                            tint = YellowHeartGold
                        )
                    }
                }
                // Don't-share: non-owners get no download/share affordance.
                val canSharePost = isOwnPost || post.allowShare
                val hasDownloadablePhoto = canDownloadMedia && canSharePost &&
                    (post.photoUrl.isNotBlank() || post.photoBase64.isNotBlank())
                if (isOwnPost || onBlockAuthorClick != null || onSaveClick != null ||
                    hasDownloadablePhoto
                ) {
                    Box {
                        TjGlassIconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Post options",
                                tint = TjOptionColors.More
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (hasDownloadablePhoto) {
                                TjDownloadMenuItem(label = "Download Photo") {
                                    menuExpanded = false
                                    downloadMedia(
                                        TjDownloadRequest(
                                            url = post.photoUrl,
                                            base64 = post.photoBase64,
                                            kind = TjDownloadKind.IMAGE,
                                            suggestedName = "TJCHATT_${resolvedName}_photo",
                                            sourceCollection = "posts",
                                            sourceId = post.id,
                                            sourceOwnerId = post.authorId
                                        )
                                    )
                                }
                            }
                            if (onSaveClick != null) {
                                DropdownMenuItem(
                                    text = { Text(if (isSaved) "Remove from Favourites" else "Add to Favourites") },
                                    onClick = {
                                        menuExpanded = false
                                        onSaveClick()
                                    }
                                )
                            }
                            if (isOwnPost && onChangePrivacy != null) {
                                DropdownMenuItem(
                                    text = { Text("Privacy badlo") },
                                    onClick = {
                                        menuExpanded = false
                                        showPrivacyDialog = true
                                    }
                                )
                            }
                            if (isOwnPost) {
                                DropdownMenuItem(
                                    text = { Text("Delete Post") },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteConfirm = true
                                    }
                                )
                            } else if (onBlockAuthorClick != null) {
                                ReportMenuItem(
                                    target = com.torjanan.tjchatt.data.repository.ReportTarget(
                                        targetType = "post",
                                        targetId = post.id,
                                        reportedUserId = post.authorId,
                                        label = resolvedName
                                    )
                                ) { menuExpanded = false }
                                DropdownMenuItem(
                                    text = { Text("Block $resolvedName") },
                                    onClick = {
                                        menuExpanded = false
                                        showBlockConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (photoSource.kind != com.torjanan.tjchatt.core.ImageSourceKind.NONE) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                TjPhotoImage(
                    photoUrl = post.photoUrl,
                    photoBase64 = post.photoBase64,
                    contentDescription = "Post photo by $resolvedName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            RoundedCornerShape(TjPremiumTokens.RadiusMd)
                        )
                        .clickable {
                            if (photoSource.kind == com.torjanan.tjchatt.core.ImageSourceKind.URL) {
                                showFullScreenUrlPhoto = true
                            } else if (photoBitmap != null) {
                                showFullScreenBitmapPhoto = true
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeartReactionButton(
                    current = currentReaction,
                    count = post.likesCount,
                    reactionCounts = post.reactionCounts,
                    onReact = { target ->
                        onReact(target)
                        if (target != null && !isOwnPost) {
                            TjPush.notify(
                                recipientUid = post.authorId,
                                eventType = PushNotifyClient.EVENT_REACTION,
                                preview = "${target.flowerEmoji} on your post"
                            )
                        }
                    }
                )

                Surface(
                    onClick = onCommentClick,
                    shape = RoundedCornerShape(50),
                    color = TjOptionColors.Comment.copy(alpha = 0.22f),
                    border = BorderStroke(1.3.dp, TjOptionColors.Comment.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comment on post",
                            tint = TjOptionColors.Comment,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = "${post.commentsCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (canSharePost) {
                Surface(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(50),
                    color = TjOptionColors.Share.copy(alpha = 0.22f),
                    border = BorderStroke(1.3.dp, TjOptionColors.Share.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share post",
                            tint = TjOptionColors.Share,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = if (post.sharesCount > 0) "${post.sharesCount}" else "Share",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
            }
        }
    }

    if (showFullScreenUrlPhoto) {
        FullScreenPhotoUrlDialog(
            photoUrl = post.photoUrl,
            photoBase64 = post.photoBase64,
            canDownload = canDownloadMedia && (isOwnPost || post.allowShare),
            title = "Photo by $resolvedName",
            sourceCollection = "posts",
            sourceId = post.id,
            sourceOwnerId = post.authorId,
            onDismiss = { showFullScreenUrlPhoto = false }
        )
    }

    if (showFullScreenBitmapPhoto && photoBitmap != null) {
        FullScreenPhotoDialog(
            bitmap = photoBitmap,
            title = "Photo by $resolvedName",
            downloadUrl = post.photoUrl,
            downloadBase64 = post.photoBase64,
            canDownload = canDownloadMedia && (isOwnPost || post.allowShare),
            sourceCollection = "posts",
            sourceId = post.id,
            sourceOwnerId = post.authorId,
            onDismiss = { showFullScreenBitmapPhoto = false }
        )
    }

    if (showPrivacyDialog && onChangePrivacy != null) {
        ChangePrivacyDialog(
            initialVisibility = post.visibility,
            initialAllowShare = post.allowShare,
            onDismiss = { showPrivacyDialog = false },
            onSave = { visibility, allowShare ->
                onChangePrivacy("posts", post.id, visibility, allowShare)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Post") },
            text = { Text("Permanently delete this post? This cannot be undone.") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick()
                    }
                ) {
                    Text(strings.delete, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showBlockConfirm && onBlockAuthorClick != null) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            title = { Text("Block $resolvedName?") },
            text = { Text("They will no longer be able to message or call you, and you will not see their posts. You can unblock them later in Settings.") },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showBlockConfirm = false
                        onBlockAuthorClick()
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

@Composable
fun FullScreenPhotoDialog(
    bitmap: ImageBitmap,
    title: String,
    onDismiss: () -> Unit,
    // Original media for full-quality download when known; the decoded
    // bitmap is the fallback. canDownload=false hides the button entirely
    // (blocked/private content the viewer may see but must not save).
    downloadUrl: String = "",
    downloadBase64: String = "",
    // Fail-closed default: a caller that forgets the lock gets no
    // download button, never an unlocked one.
    canDownload: Boolean = false,
    // Source doc for the fresh don't-share/privacy re-check at
    // download tap; null only where no owner lock exists (chat/avatar).
    sourceCollection: String? = null,
    sourceId: String? = null,
    sourceOwnerId: String? = null
) {
    val downloadMedia = rememberTjMediaDownloader()
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(TjPremiumTokens.ScreenPadding)
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canDownload) {
                    TjDownloadPill(
                        onClick = {
                            if (downloadUrl.isNotBlank() || downloadBase64.isNotBlank()) {
                                downloadMedia(
                                    TjDownloadRequest(
                                        url = downloadUrl,
                                        base64 = downloadBase64,
                                        kind = TjDownloadKind.IMAGE,
                                        sourceCollection = sourceCollection,
                                        sourceId = sourceId,
                                        sourceOwnerId = sourceOwnerId
                                    )
                                )
                            } else {
                                // Bitmap fallback bypasses TjDownloadRequest,
                                // so run the same fresh lock re-check first.
                                scope.launch {
                                    if (tjDownloadSourceRecheckAllows(
                                            context, sourceCollection, sourceId, sourceOwnerId
                                        )
                                    ) {
                                        MediaDownloadHelper.downloadBitmapInBackground(
                                            context = context,
                                            bitmap = bitmap.asAndroidBitmap()
                                        )
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            strings.downloadLocked,
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        testTag = "fullscreen_photo_download_button"
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo",
                        tint = LocalContentColor.current
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenPhotoUrlDialog(
    photoUrl: String,
    title: String,
    onDismiss: () -> Unit,
    photoBase64: String = "",
    // Fail-closed default, same as FullScreenPhotoDialog.
    canDownload: Boolean = false,
    sourceCollection: String? = null,
    sourceId: String? = null,
    sourceOwnerId: String? = null
) {
    val downloadMedia = rememberTjMediaDownloader()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(TjPremiumTokens.ScreenPadding)
        ) {
            AsyncImage(
                model = photoUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canDownload && (photoUrl.isNotBlank() || photoBase64.isNotBlank())) {
                    TjDownloadPill(
                        onClick = {
                            downloadMedia(
                                TjDownloadRequest(
                                    url = photoUrl,
                                    base64 = photoBase64,
                                    kind = TjDownloadKind.IMAGE,
                                    sourceCollection = sourceCollection,
                                    sourceId = sourceId,
                                    sourceOwnerId = sourceOwnerId
                                )
                            )
                        },
                        testTag = "fullscreen_photo_url_download_button"
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo",
                        tint = LocalContentColor.current
                    )
                }
            }
        }
    }
}

@Composable
fun SharePostDialog(
    post: Post,
    currentUserId: String,
    conversations: List<Conversation>,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onShareToChat: (Conversation) -> Unit,
    // Called when the chooser is launched (remember which post);
    // the caller's chooser callback counts the share only if the
    // user actually picks an app. See rememberExternalShareChooser.
    onExternalShareDone: () -> Unit,
    launchExternalShare: (Intent, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    // Privacy lock: friends/private or don't-share content may only be
    // shared by its owner; others never get the raw link/text out.
    val canShare = post.authorId == currentUserId ||
        (post.visibility == "public" && post.allowShare)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                Text("Share Post", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                if (!canShare) {
                    Text("🔒 Yeh post share nahi ho sakti — owner ne privacy lock lagaya hai.")
                }
                if (canShare) TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${post.authorName} on TJ CHATT:\n${post.content.ifBlank { "Shared a photo on TJ CHATT" }}"
                            )
                        }
                        onExternalShareDone()
                        launchExternalShare(shareIntent, "Share via")
                        onDismiss()
                    },
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share outside app")
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text("Share to Another App")
                }

                if (canShare && conversations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Text("Send to TJ CHATT", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(conversations, key = { _, conv -> "${conv.id.ifBlank { "conv" }}" }) { _, conv ->
                            val isSelf = conv.participantUids.size == 1 && conv.participantUids.first() == currentUserId
                            val partnerId = conv.participantUids.firstOrNull { it != currentUserId }
                            val partner = partnerId?.let { profileById[it] }
                            val name = when {
                                isSelf -> "Saved Messages"
                                conv.groupChat -> conv.title.ifBlank { "Group Chat" }
                                partner != null -> partner.displayName
                                else -> "TJ Chat"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                    .clickable {
                                        onShareToChat(conv)
                                        onDismiss()
                                    }
                                    .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceXs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (conv.groupChat) {
                                    Icon(Icons.Filled.Group, contentDescription = name, tint = RosePrimary)
                                } else {
                                    UserAvatar(
                                        displayName = name,
                                        avatarUrl = partner?.avatarUrl.orEmpty(),
                                        avatarBase64 = partner?.avatarBase64.orEmpty(),
                                        size = TjPremiumTokens.AvatarSm
                                    )
                                }
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(strings.close)
                }
            }
        }
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}

/**
 * Pagination trigger: calls [onLoadMore] when the last visible item is
 * within [threshold] of the end. The ViewModel pager guards against
 * duplicate/exhausted loads, so firing repeatedly is harmless.
 */
@androidx.compose.runtime.Composable
fun LoadMoreNearEndEffect(
    listState: androidx.compose.foundation.lazy.LazyListState,
    threshold: Int = 5,
    onLoadMore: () -> Unit
) {
    val latestOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    androidx.compose.runtime.LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.layoutInfo }.collect { info ->
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (total > 0 && lastVisible >= total - 1 - threshold) {
                latestOnLoadMore()
            }
        }
    }
}

/**
 * Pagination trigger for ascending lists (messages/comments) where older
 * items prepend at the top. Only fires after the user has actually
 * scrolled, so opening a chat/sheet (which auto-scrolls to the bottom)
 * does not chain-load every older page.
 */
@androidx.compose.runtime.Composable
fun LoadMoreNearTopEffect(
    listState: androidx.compose.foundation.lazy.LazyListState,
    threshold: Int = 2,
    onLoadMore: () -> Unit
) {
    val latestOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    var userScrolled by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    androidx.compose.runtime.LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (scrolling) userScrolled = true
        }
    }
    androidx.compose.runtime.LaunchedEffect(listState, userScrolled) {
        if (!userScrolled) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (index <= threshold) latestOnLoadMore()
        }
    }
}

/**
 * Pagination footer (creamy soft): spinner while the next older page
 * loads, or a plain "could not load more" + Retry after a failure.
 * Renders nothing when idle. Retry is the only way past an error —
 * scroll triggers stay blocked so a failing fetch never loops.
 */
@Composable
fun PaginationFooter(
    isLoadingMore: Boolean,
    loadMoreFailed: Boolean,
    onRetryLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    when {
        isLoadingMore -> Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = TjPremiumTokens.SpaceMd)
                .testTag("pagination_loading_footer"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TjPremiumLoadingDots()
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Text(
                text = "Loading more...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        loadMoreFailed -> Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd)
                .testTag("pagination_error_footer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            Text(
                text = "Could not load more. Check your connection.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TjGlassButton(
                tone = TjGlassTone.PRIMARY,
                compact = true,
                onClick = onRetryLoadMore,
                modifier = Modifier.testTag("pagination_retry_button")
            ) {
                Text(strings.retry)
            }
        }
    }
}

/**
 * External share chooser that only reports success when the user
 * actually picks a target app (Android's chosen-component callback).
 * Cancelling the chooser, or the chooser failing to open, never
 * calls [onShareChosen] — so share counts are never inflated.
 * Honest limit: a few OEM choosers never send the callback, so a
 * real share there may go uncounted (under-count, never over-count).
 *
 * Returns a launcher: (shareIntent, chooserTitle) -> Unit.
 * The callback receiver uses a random per-composition action and is
 * registered NOT_EXPORTED, so no other app can fake a share.
 */
@Composable
fun rememberExternalShareChooser(
    onShareChosen: () -> Unit
): (Intent, String) -> Unit {
    val context = LocalContext.current
    val latestOnShareChosen by androidx.compose.runtime.rememberUpdatedState(onShareChosen)
    val action = remember {
        "com.torjanan.tjchatt.SHARE_CHOSEN." + java.util.UUID.randomUUID().toString()
    }
    androidx.compose.runtime.DisposableEffect(context, action) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: Intent?) {
                // Only a real chosen component counts as a share.
                @Suppress("DEPRECATION")
                val chosen = intent?.getParcelableExtra<android.content.ComponentName>(
                    Intent.EXTRA_CHOSEN_COMPONENT
                )
                if (chosen != null) latestOnShareChosen()
            }
        }
        val filter = android.content.IntentFilter(action)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
        }
    }
    return remember(context, action) {
        { shareIntent: Intent, title: String ->
            try {
                val callbackIntent = Intent(action).setPackage(context.packageName)
                val pending = android.app.PendingIntent.getBroadcast(
                    context,
                    action.hashCode(),
                    callbackIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_MUTABLE
                )
                context.startActivity(
                    Intent.createChooser(shareIntent, title, pending.intentSender)
                )
            } catch (_: Throwable) {
                // Chooser could not open: no share happened, count nothing.
            }
        }
    }
}

/** Compact character-length supporting counter for text inputs. */
@Composable
fun TjLengthCounter(
    current: Int,
    max: Int,
    modifier: Modifier = Modifier
) {
    val isNearLimit = current >= (max * 0.9f).toInt()
    val isOverLimit = current > max
    Text(
        text = "$current / $max",
        style = MaterialTheme.typography.labelSmall,
        color = when {
            isOverLimit -> MaterialTheme.colorScheme.error
            isNearLimit -> TjGoldDeep
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
    )
}


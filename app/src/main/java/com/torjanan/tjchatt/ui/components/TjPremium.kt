package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.ui.theme.CreamSoft
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft

/**
 * TJ CHATT premium design tokens + shared polish components.
 *
 * Modernisation patterns (generic UX patterns, original TJ design —
 * creamy rose/gold glass identity stays Abdul's, nothing copied):
 * - Skeleton/shimmer loading rows instead of a bare spinner
 *   (the pattern feed/video apps use so layout never jumps).
 * - Empty states with a soft animated halo + clear next action
 *   (the pattern chat apps use instead of a blank screen).
 * - Pulsing LIVE / gradient VIP-gift badges (the pattern live apps
 *   use so "live now" reads at a glance).
 * - Press-scale touch feedback on tappable cards (the pattern
 *   modern mobile UIs use so every tap feels answered).
 * One token set so chat, reels, LIVE, gift and profile surfaces
 * share spacing/radius/motion instead of drifting apart.
 */
object TjPremiumTokens {
    // ONE scale for the whole app (Abdul, 2026-12-28: kuch bara kuch
    // chota kuch purana lagta tha). Every screen — LIVE, feed, reels,
    // chat, profile — picks from these sizes only, so nothing drifts:
    // spacing 4/8/12/16/20/24, radius 12/20/28/pill, icon 18/22/26,
    // avatar 32/44/56/88, touch 48, button 52, chip 36, rail 52.
    val SpaceXs: Dp = 4.dp
    val SpaceSm: Dp = 8.dp
    val SpaceMd: Dp = 12.dp
    val ScreenPadding: Dp = 16.dp
    val SpaceLg: Dp = 20.dp
    val SpaceXl: Dp = 24.dp
    val RadiusSm: Dp = 12.dp
    val RadiusMd: Dp = 20.dp
    val RadiusLg: Dp = 28.dp
    val RadiusPill: Dp = 50.dp
    val IconSm: Dp = 17.dp
    val IconMd: Dp = 20.dp
    val IconLg: Dp = 24.dp
    val AvatarSm: Dp = 32.dp
    val AvatarMd: Dp = 44.dp
    val AvatarLg: Dp = 56.dp
    val AvatarXl: Dp = 88.dp
    val TouchTarget: Dp = 48.dp
    val ButtonHeight: Dp = 48.dp
    val ChipHeight: Dp = 32.dp
    val RailButton: Dp = 46.dp
    val HeaderIconButton: Dp = 40.dp
    const val MotionFastMs: Int = 160
    const val MotionMediumMs: Int = 280
    const val ShimmerMs: Int = 1300

    /** Signature rose-to-gold gradient (badges, halos, accents). */
    val roseGoldBrush: Brush
        get() = Brush.horizontalGradient(listOf(RoseDeep, RosePrimary, GoldSoft))

    val liveBrush: Brush
        get() = Brush.horizontalGradient(listOf(LiveCrimson, RosePrimary))
}

/**
 * Har option ka apna rang (Abdul, 2026-12-29: sirf share theek hua,
 * baki sara app waisa hi). Pehle unselected option grey ho jata tha,
 * is liye rang nazar hi nahi ata tha. Ab har option hamesha apne
 * rang mein dikhega — Home pink, Chats teal, Reels violet, Citizens
 * orange, comment sky, share pink, favourite gold, sound teal.
 */
object TjOptionColors {
    val Home: Color = Color(0xFF233A7E)         // Royal Sapphire
    val Chats: Color = Color(0xFF1B8F8A)        // Aqua Mint Teal
    val Reels: Color = Color(0xFF6B56A6)        // Pearl Lavender Deep
    val Citizens: Color = Color(0xFFA37322)     // Royal Gold Deep
    val Comment: Color = Color(0xFF1A275A)      // Deep Royal Navy
    val Share: Color = Color(0xFFD65E58)        // Sunset Coral Deep
    val Favourite: Color = Color(0xFFD5A94E)    // Royal Gold
    val Sound: Color = Color(0xFF2BA8A0)        // Aqua Mint
    val More: Color = Color(0xFF7B6C8F)         // Muted Lavender
    val Live: Color = Color(0xFFFF1744)         // LIVE Crimson
    val Ai: Color = Color(0xFF8167BE)           // Pearl Lavender Royal
    val Friends: Color = Color(0xFF283C85)      // Royal Sapphire
    val Search: Color = Color(0xFF1B8F8A)       // Aqua Mint Teal
    val Settings: Color = Color(0xFF566082)     // Royal Navy Muted
    val Calls: Color = Color(0xFF1E8E78)        // Emerald Mint
    val Notifications: Color = Color(0xFFD65E58)// Sunset Coral Deep

    /** Tab/row cycle: har agli row ko agla rang, koi do sath wali ek jaisi nahi. */
    val cycle: List<Color> = listOf(
        Home, Chats, Reels, Citizens, Comment, Favourite, Ai, Calls
    )

    /** Deep twins matching [cycle] for selected chips with white text (WCAG >= 4.5:1). */
    val selectedCycle: List<Color> = listOf(
        Color(0xFF1C3273), // RoyalSapphireDeep
        Color(0xFF146B60), // AquaMintDeep
        Color(0xFF6B56A6), // PearlLavenderDeep
        Color(0xFF8A5E14), // TjGoldDeep
        Color(0xFF1A275A), // RoyalNavyDeep
        Color(0xFF4A310A), // TjGoldDark
        Color(0xFF3B2C66), // PearlLavenderInk
        Color(0xFF0E4942)  // AquaMintInk
    )

    fun forIndex(index: Int): Color = cycle[((index % cycle.size) + cycle.size) % cycle.size]

    /** Settings/menu row ka rang title se pakka (har dafa wahi rang). */
    fun forTitle(title: String): Color =
        forIndex(title.fold(0) { acc, ch -> acc + ch.code })

    fun brush(color: Color): Brush =
        Brush.linearGradient(listOf(color.copy(alpha = 0.85f), color, color.copy(alpha = 0.65f)))
}

/** Soft pulsing halo behind an empty-state / feature icon. */
@Composable
fun TjPremiumIconHalo(
    icon: ImageVector,
    contentDescription: String,
    accentColor: Color = RosePrimary,
    size: Dp = 76.dp
) {
    val transition = rememberInfiniteTransition(label = "tjHalo")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tjHaloPulse"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(size * 0.72f)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accentColor,
                modifier = Modifier.size(size * 0.36f)
            )
        }
    }
}

/** Three-dot premium loading indicator (pagination, inline waits). */
@Composable
fun TjPremiumLoadingDots(
    modifier: Modifier = Modifier,
    color: Color = RosePrimary
) {
    val transition = rememberInfiniteTransition(label = "tjDots")
    Row(
        modifier = modifier.semantics { contentDescription = "Loading" },
        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(520, delayMillis = index * 140, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "tjDot$index"
            )
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.55f + 0.45f * scale))
            )
        }
    }
}

/**
 * Skeleton loading rows: grey-rose shimmer placeholders shaped like
 * real list content, so feeds/chat lists do not jump when data lands.
 */
@Composable
fun TjPremiumSkeletonRows(
    rows: Int = 4,
    modifier: Modifier = Modifier
) {
    // One shimmer implementation for the whole app (TjGlassEffects):
    // skeleton rows reuse it instead of a second copy drifting apart.
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            .semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
    ) {
        repeat(rows.coerceIn(1, 8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(brush = brush, modifier = Modifier.size(48.dp), shape = CircleShape)
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                    ShimmerBox(
                        brush = brush,
                        modifier = Modifier.fillMaxWidth(0.62f).height(14.dp),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                    )
                    ShimmerBox(
                        brush = brush,
                        modifier = Modifier.fillMaxWidth(0.88f).height(12.dp),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                    )
                }
            }
        }
    }
}

enum class TjPremiumBadgeKind { LIVE, VIP, GIFT }

/** Gradient pill badge: pulsing dot for LIVE, rose-gold for VIP/gift. */
@Composable
fun TjPremiumBadge(
    label: String,
    kind: TjPremiumBadgeKind = TjPremiumBadgeKind.VIP,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "tjBadge")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tjBadgeDot"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusPill))
            .background(
                if (kind == TjPremiumBadgeKind.LIVE) TjPremiumTokens.liveBrush
                else TjPremiumTokens.roseGoldBrush
            )
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
    ) {
        if (kind == TjPremiumBadgeKind.LIVE) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CreamSoft.copy(alpha = dotAlpha))
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

/**
 * Press-scale feedback for tappable premium cards: the surface dips
 * slightly under the finger and springs back, so taps feel answered
 * even before navigation completes.
 */
@Composable
fun Modifier.tjPremiumPress(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(TjPremiumTokens.MotionFastMs),
        label = "tjPressScale"
    )
    return this
        .scale(scale)
        .clickable(interactionSource = interactionSource, indication = null) { onClick() }
}

/**
 * LIVE gift-score goal bar. Pattern learned from live apps (a visible
 * goal + progress makes support feel recognised); TJ wording/design
 * is original and this is score only — never a cash promise.
 */
@Composable
fun TjPremiumGoalBar(
    current: Long,
    milestones: List<Long> = listOf(100L, 500L, 1000L, 5000L, 10000L, 20000L),
    modifier: Modifier = Modifier
) {
    val safeCurrent = current.coerceAtLeast(0L)
    val goal = milestones.firstOrNull { safeCurrent < it } ?: milestones.last()
    val previous = milestones.lastOrNull { safeCurrent >= it } ?: 0L
    val target = if (safeCurrent >= milestones.last()) 1f
        else ((safeCurrent - previous).toFloat() / (goal - previous).coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = target,
        animationSpec = tween(TjPremiumTokens.MotionMediumMs),
        label = "tjGoalProgress"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
            .background(Color.Black.copy(alpha = 0.54f))
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            .semantics {
                contentDescription = "Gift score $safeCurrent, next goal $goal"
            },
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🌹 Gift score $safeCurrent",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = if (safeCurrent >= milestones.last()) "Top goal complete"
                    else "Goal $goal",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusPill))
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceAtLeast(0.02f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusPill))
                    .background(TjPremiumTokens.roseGoldBrush)
            )
        }
    }
}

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
    val SpaceXs: Dp = 4.dp
    val SpaceSm: Dp = 8.dp
    val SpaceMd: Dp = 14.dp
    val SpaceLg: Dp = 20.dp
    val SpaceXl: Dp = 28.dp
    val RadiusSm: Dp = 12.dp
    val RadiusMd: Dp = 18.dp
    val RadiusLg: Dp = 26.dp
    val RadiusPill: Dp = 50.dp
    const val MotionFastMs: Int = 160
    const val MotionMediumMs: Int = 280
    const val ShimmerMs: Int = 1300

    /** Signature rose-to-gold gradient (badges, halos, accents). */
    val roseGoldBrush: Brush
        get() = Brush.horizontalGradient(listOf(RoseDeep, RosePrimary, GoldSoft))

    val liveBrush: Brush
        get() = Brush.horizontalGradient(listOf(LiveCrimson, RosePrimary))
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
    val transition = rememberInfiniteTransition(label = "tjShimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(TjPremiumTokens.ShimmerMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tjShimmerShift"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = RoseSoft.copy(alpha = 0.45f)
    val brush = Brush.horizontalGradient(
        colors = listOf(base, highlight, base),
        startX = -320f + shift * 640f,
        endX = shift * 640f
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
            .semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
    ) {
        repeat(rows.coerceIn(1, 8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                            .background(brush)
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
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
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

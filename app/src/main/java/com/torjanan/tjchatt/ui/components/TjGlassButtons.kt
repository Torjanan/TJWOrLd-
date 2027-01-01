package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.BorderStroke
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.Creamy
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.material3.ripple
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.ui.theme.DustyRose
import com.torjanan.tjchatt.ui.theme.GlassGoldDeep
import com.torjanan.tjchatt.ui.theme.GlassGoldLight
import com.torjanan.tjchatt.ui.theme.GlassOrange
import com.torjanan.tjchatt.ui.theme.GlassOrangeDeep
import com.torjanan.tjchatt.ui.theme.GlassOrangeLight
import com.torjanan.tjchatt.ui.theme.GlassPink
import com.torjanan.tjchatt.ui.theme.GlassPinkDeep
import com.torjanan.tjchatt.ui.theme.GlassPinkLight
import com.torjanan.tjchatt.ui.theme.GlassSuccessDeep
import com.torjanan.tjchatt.ui.theme.GlassSuccessLight
import com.torjanan.tjchatt.ui.theme.GlassTeal
import com.torjanan.tjchatt.ui.theme.GlassTealDeep
import com.torjanan.tjchatt.ui.theme.GlassTealLight
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.GoldWarm
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.CoralWarm

/** Colour meaning for the shared transparent-glass button family. */
enum class TjGlassTone { PRIMARY, SUCCESS, DANGER, GOLD, NEUTRAL, SKY, VIOLET, TEAL, ORANGE, PINK }

internal fun TjGlassTone.gradient(): List<Color> = when (this) {
    // Creamy soft glass (rose/gold, Abdul's rose identity) instead of the old
    // violet/blue. Fills composite over the surface scrim at tjGlassFillAlpha,
    // keeping onSurface writing above 5:1 in both light and dark modes.
    TjGlassTone.PRIMARY -> listOf(RoseSoft, RosePrimary, GoldSoft)
    TjGlassTone.SUCCESS -> listOf(GlassSuccessLight, GlassSuccessDeep)
    TjGlassTone.DANGER -> listOf(CoralWarm, LiveCrimson)
    TjGlassTone.GOLD -> listOf(GlassGoldLight, YellowHeartGold, GlassGoldDeep)
    TjGlassTone.NEUTRAL -> listOf(GoldWarm, DustyRose)
    TjGlassTone.SKY -> listOf(RoyalSapphireSoft, RoyalSapphire, RoyalSapphireDeep)
    TjGlassTone.VIOLET -> listOf(PearlLavenderSoft, PearlLavender, PearlLavenderDeep)
    TjGlassTone.TEAL -> listOf(GlassTealLight, GlassTeal, GlassTealDeep)
    TjGlassTone.ORANGE -> listOf(GlassOrangeLight, GlassOrange, GlassOrangeDeep)
    TjGlassTone.PINK -> listOf(GlassPinkLight, GlassPink, GlassPinkDeep)
}

/** Glass fill strength: backdrop stays visible, label stays readable. */
internal fun tjGlassFillAlpha(enabled: Boolean, compact: Boolean): Float = when {
    !enabled -> 0.16f
    compact -> 0.42f
    else -> 0.52f
}

/**
 * Transparent glass button (Abdul: "tamam buttons transparent jaise karo aur
 * hobsurat colourised karo"): dream backdrop shows through a tinted glass
 * fill, gradient border/glow colourised by [tone], 3D press depth, >=48dp
 * touch target, readable label, loading/disabled states. This content-slot
 * overload is the drop-in replacement for Material Button/TextButton/
 * OutlinedButton call sites: onClick, enabled, modifier (incl. test tags)
 * and content are carried over unchanged.
 */
@Composable
fun TjGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TjGlassTone = TjGlassTone.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    selected: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val colors = tone.gradient()
    val padding = contentPadding
        ?: if (compact) PaddingValues(horizontal = TjPremiumTokens.SpaceSm, vertical = 6.dp) // kam padding: chip label ek line mein rahe, toote nahi
        else PaddingValues(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .tjPressDepth(source)
            .shadow(
                if (enabled && selected) 14.dp else if (enabled) 10.dp else 0.dp, shape,
                ambientColor = colors[1], spotColor = colors[1]
            )
            .clip(shape)
            // Readability scrim under the glass tint: writing stays clear
            // over any backdrop while the colourised glass look remains.
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (selected) 0.86f else 0.68f))
            .background(
                Brush.linearGradient(
                    colors.map { it.copy(alpha = tjGlassFillAlpha(enabled, compact) + if (selected) 0.16f else 0f) }
                )
            )
            .border(
                BorderStroke(
                    if (selected) 2.dp else 1.5.dp,
                    Brush.horizontalGradient(
                        colors.map { it.copy(alpha = if (enabled) 0.95f else 0.35f) }
                    )
                ),
                shape
            )
            .semantics { this.selected = selected }
            .indication(source, ripple(color = colors[1]))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
                .copy(alpha = if (enabled) 1f else 0.45f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/** Label convenience overload of [TjGlassButton] with optional icon/loading. */
@Composable
fun TjGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TjGlassTone = TjGlassTone.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    TjGlassButton(
        onClick = onClick,
        modifier = modifier,
        tone = tone,
        enabled = enabled,
        loading = loading
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(TjPremiumTokens.IconSm),
                strokeWidth = 2.dp,
                color = LocalContentColor.current
            )
        } else if (icon != null) {
            Icon(
                icon, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconMd),
                tint = LocalContentColor.current
            )
        }
        if (loading || icon != null) {
            Box(modifier = Modifier.size(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = LocalContentColor.current,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

/** Round transparent-glass icon button from the same family (FABs included). */
@Composable
fun TjGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TjGlassTone = TjGlassTone.NEUTRAL,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    shape: Shape = CircleShape
) {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val colors = tone.gradient()
    Box(
        modifier = modifier
            .size(size)
            .tjPressDepth(source)
            .shadow(8.dp, shape, ambientColor = colors.last(), spotColor = colors.last())
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f))
            .background(
                Brush.linearGradient(
                    colors.map { it.copy(alpha = if (enabled) 0.40f else 0.14f) }
                )
            )
            .border(
                BorderStroke(
                    1.1.dp,
                    Brush.linearGradient(
                        colors.map { it.copy(alpha = if (enabled) 0.9f else 0.3f) }
                    )
                ),
                shape
            )
            .indication(source, ripple(color = colors[1]))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, contentDescription = contentDescription,
            modifier = Modifier.size(if (size > 48.dp) 22.dp else 19.dp),
            tint = colors.last().copy(alpha = if (enabled) 1f else 0.4f)
        )
    }
}

/**
 * Content-slot glass icon ring: drop-in replacement for Material IconButton
 * header/back/action sites whose content is more than a plain icon (custom
 * tint, badge, spinner). onClick/enabled/modifier (incl. test tags and
 * semantics) carry over unchanged; the transparent glass ring + gradient
 * border + 3D press depth come from the same family as [TjGlassIconButton].
 */
@Composable
fun TjGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TjGlassTone = TjGlassTone.NEUTRAL,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val colors = tone.gradient()
    Box(
        modifier = modifier
            .size(size)
            .tjPressDepth(source)
            .shadow(8.dp, shape, ambientColor = colors.last(), spotColor = colors.last())
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f))
            .background(
                Brush.linearGradient(
                    colors.map { it.copy(alpha = if (enabled) 0.40f else 0.14f) }
                )
            )
            .border(
                BorderStroke(
                    1.1.dp,
                    Brush.linearGradient(
                        colors.map { it.copy(alpha = if (enabled) 0.9f else 0.3f) }
                    )
                ),
                shape
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .indication(source, ripple(color = colors[1]))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
                .copy(alpha = if (enabled) 1f else 0.4f)
        ) {
            content()
        }
    }
}

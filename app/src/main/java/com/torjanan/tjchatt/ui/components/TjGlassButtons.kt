package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.YellowHeartGold

/** Colour meaning for the shared transparent-glass button family. */
enum class TjGlassTone { PRIMARY, SUCCESS, DANGER, GOLD, NEUTRAL }

private fun TjGlassTone.gradient(): List<Color> = when (this) {
    TjGlassTone.PRIMARY -> listOf(VioletNeon, RoyalPurple, CosmicPink)
    TjGlassTone.SUCCESS -> listOf(Color(0xFF34D399), Color(0xFF059669))
    TjGlassTone.DANGER -> listOf(Color(0xFFFB7185), LiveCrimson)
    TjGlassTone.GOLD -> listOf(Color(0xFFFDE68A), YellowHeartGold)
    TjGlassTone.NEUTRAL -> listOf(VioletNeon.copy(alpha = 0.7f), RoyalPurple.copy(alpha = 0.7f))
}

/**
 * Transparent glass button (Abdul: "tamam buttons transparent jaise karo"):
 * dream backdrop shows through a tinted glass fill, gradient border/glow,
 * 3D press depth, >=48dp touch target, readable label, loading state.
 */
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
    val source = remember { MutableInteractionSource() }
    val colors = tone.gradient()
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .tjPressDepth(source)
            .shadow(if (enabled) 10.dp else 0.dp, shape, ambientColor = colors[1], spotColor = colors[1])
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors.map { it.copy(alpha = if (enabled) 0.28f else 0.10f) }
                )
            )
            .border(
                BorderStroke(1.2.dp, Brush.horizontalGradient(colors.map { it.copy(alpha = if (enabled) 0.95f else 0.35f) })),
                shape
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button
            ) { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f)
            )
        }
    }
}

/** Round transparent-glass icon button from the same family. */
@Composable
fun TjGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TjGlassTone = TjGlassTone.NEUTRAL,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val colors = tone.gradient()
    Box(
        modifier = modifier
            .size(48.dp)
            .tjPressDepth(source)
            .shadow(8.dp, CircleShape, ambientColor = colors.last(), spotColor = colors.last())
            .clip(CircleShape)
            .background(Brush.linearGradient(colors.map { it.copy(alpha = if (enabled) 0.24f else 0.08f) }))
            .border(
                BorderStroke(1.1.dp, Brush.linearGradient(colors.map { it.copy(alpha = if (enabled) 0.9f else 0.3f) })),
                CircleShape
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(21.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

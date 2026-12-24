package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Compose-native 3D press depth (phase-2 VIP pass): while pressed, the
 * element sinks with a slight perspective tilt; on release it springs back.
 * Cheap (one graphicsLayer), no blur, safe on mid-range phones.
 */
@Composable
fun Modifier.tjPressDepth(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tj_press_scale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (pressed) 7f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tj_press_tilt"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        rotationX = tilt
        cameraDistance = 14f * density
    }
}

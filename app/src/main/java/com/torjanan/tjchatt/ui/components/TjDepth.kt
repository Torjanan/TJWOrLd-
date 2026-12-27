package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.torjanan.tjchatt.core.TjPerf

/**
 * Compose-native 3D press depth (phase-2 VIP pass): while pressed, the
 * element sinks with a slight perspective tilt; on release it springs back.
 * Cheap (one graphicsLayer), no blur, safe on mid-range phones.
 */
@Composable
fun Modifier.tjPressDepth(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val lowEnd = TjPerf.isLowEnd(LocalContext.current)
    return tjDepthLayer(
        pressed = pressed,
        pressedScale = if (lowEnd) 0.97f else 0.94f,
        pressedTilt = if (lowEnd) 0f else 7f
    )
}

/**
 * Press depth for large cards (post/video/reel) that are not themselves
 * clickable: observes pointer down/up in the Initial pass WITHOUT consuming
 * events, so inner buttons, photo taps and list scrolling behave exactly as
 * before. Transform is press-only (subtle sink + tilt), so there is no
 * scroll-time layout or draw cost beyond one graphicsLayer.
 */
@Composable
fun Modifier.tjCardPressDepth(): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val observed = this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                pressed = event.changes.any { it.pressed }
            }
        }
    }
    return observed.tjDepthLayer(pressed = pressed, pressedScale = 0.985f, pressedTilt = 2.5f)
}

@Composable
private fun Modifier.tjDepthLayer(
    pressed: Boolean,
    pressedScale: Float,
    pressedTilt: Float
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tj_press_scale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (pressed) pressedTilt else 0f,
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

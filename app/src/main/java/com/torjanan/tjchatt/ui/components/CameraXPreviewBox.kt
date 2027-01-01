package com.torjanan.tjchatt.ui.components

import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.AquaMint
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.theme.UniverseMidnight
import com.torjanan.tjchatt.ui.theme.UniverseVoid
import com.torjanan.tjchatt.ui.theme.TjScene12F97316
import com.torjanan.tjchatt.ui.theme.TjScene16F472B6
import com.torjanan.tjchatt.ui.theme.TjScene181E293B
import com.torjanan.tjchatt.ui.theme.TjScene28FFF3E0
import com.torjanan.tjchatt.ui.theme.TjScene3304060E
import com.torjanan.tjchatt.ui.theme.TjScene331E1205
import com.torjanan.tjchatt.ui.theme.TjScene38090B1A
import com.torjanan.tjchatt.ui.theme.TjScene4D04060E
import com.torjanan.tjchatt.ui.theme.TjSceneFF1D071D

/**
 * Lifecycle-safe CameraX live preview with front/back switching, beauty/filter atmospheric overlay,
 * automatic unbinding during calls/dispose, and resilient fallback UI when camera is off or unavailable.
 */
@Composable
fun CameraXPreviewBox(
    hasCameraPermission: Boolean,
    cameraEnabled: Boolean,
    isFrontCamera: Boolean,
    filterPreset: LiveFilterPreset,
    isPausedByOverlay: Boolean = false,
    hostName: String = "",
    hostAvatarUrl: String = "",
    coverUrl: String = "",
    coverBase64: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraError by remember { mutableStateOf(false) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val shouldBindCamera = hasCameraPermission && cameraEnabled && !isPausedByOverlay && !cameraError

    DisposableEffect(lifecycleOwner, shouldBindCamera, isFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                val provider = cameraProviderFuture.get()
                providerRef = provider
                provider.unbindAll()
                if (shouldBindCamera) {
                    val lensSelector = if (isFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.bindToLifecycle(lifecycleOwner, lensSelector, preview)
                }
            } catch (t: Throwable) {
                Log.w("CameraXPreviewBox", "Camera preview unavailable, showing stage fallback", t)
                cameraError = true
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            try {
                providerRef?.unbindAll()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(cameraEnabled, hasCameraPermission, isFrontCamera) {
        if (cameraEnabled && hasCameraPermission) {
            cameraError = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (shouldBindCamera) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LiveStageFallbackBackdrop(
                hostName = hostName,
                hostAvatarUrl = hostAvatarUrl,
                coverUrl = coverUrl,
                coverBase64 = coverBase64,
                cameraOffReason = when {
                    isPausedByOverlay -> LocalAppStrings.current.cameraPausedCall
                    !hasCameraPermission -> LocalAppStrings.current.cameraPermissionLive
                    !cameraEnabled -> LocalAppStrings.current.cameraPausedAudioLive
                    else -> LocalAppStrings.current.cameraPreviewUnavailable
                }
            )
        }

        // Beauty / Atmospheric Filter Overlay
        LiveFilterOverlay(preset = filterPreset)
    }
}

@Composable
fun LiveFilterOverlay(preset: LiveFilterPreset) {
    val overlayBrush = when (preset) {
        LiveFilterPreset.NATURAL -> Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent, Color.Black.copy(alpha = 0.35f))
        )
        LiveFilterPreset.STUDIO_GLOW -> Brush.radialGradient(
            colors = listOf(TjScene28FFF3E0, TjScene16F472B6, TjScene38090B1A)
        )
        LiveFilterPreset.NEON_CYBER -> Brush.linearGradient(
            colors = listOf(AquaMint.copy(alpha = 0.16f), RosePrimary.copy(alpha = 0.22f), SunsetCoral.copy(alpha = 0.14f)) // Filters: aqua/coral, purana neon nahi
        )
        LiveFilterPreset.WARM_GOLD -> Brush.verticalGradient(
            colors = listOf(LiveGold.copy(alpha = 0.18f), TjScene12F97316, TjScene331E1205)
        )
        LiveFilterPreset.CINEMA_NOIR -> Brush.verticalGradient(
            colors = listOf(TjScene3304060E, TjScene181E293B, TjScene4D04060E)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayBrush)
    )
}

@Composable
fun LiveStageFallbackBackdrop(
    hostName: String,
    hostAvatarUrl: String,
    coverUrl: String = "",
    coverBase64: String,
    cameraOffReason: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_stage_bg")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UniverseVoid, UniverseMidnight, TjSceneFF1D071D)))
    ) {
        if (coverUrl.isNotBlank() || coverBase64.isNotBlank()) {
            TjPhotoImage(
                photoUrl = coverUrl,
                photoBase64 = coverBase64,
                contentDescription = LocalAppStrings.current.liveCoverBackdropDesc,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(LiveCrimson.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(w * 0.2f, h * 0.28f),
                        radius = w * 0.65f * pulse
                    ),
                    radius = w * 0.65f * pulse,
                    center = Offset(w * 0.2f, h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(RosePrimary.copy(alpha = 0.20f), LiveGold.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.66f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.82f, h * 0.66f)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceMd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (hostName.isNotBlank()) {
                UserAvatar(
                    displayName = hostName,
                    avatarUrl = hostAvatarUrl,
                    size = TjPremiumTokens.AvatarXl
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Text(
                    text = hostName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            } else {
                Icon(
                    imageVector = Icons.Default.VideocamOff,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            }
            Text(
                text = cameraOffReason,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
        }
    }
}

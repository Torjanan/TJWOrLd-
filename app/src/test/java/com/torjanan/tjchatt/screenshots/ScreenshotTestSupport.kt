package com.torjanan.tjchatt.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.torjanan.tjchatt.core.AppStrings
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.components.PearlAmbientBackground
import com.torjanan.tjchatt.ui.theme.TJChattTheme
import java.io.File

/**
 * Shared deterministic Roborazzi capture helper for TJ CHATT screenshot batches.
 * Saves golden PNGs directly under app/src/test/screenshots/ (relative to module dir).
 */
object ScreenshotTestSupport {
    const val PHONE_QUALIFIERS = "w393dp-h852dp-xxhdpi"
    const val NARROW_QUALIFIERS = "w360dp-h780dp-xhdpi"

    private val defaultOptions = RoborazziOptions(
        captureType = RoborazziOptions.CaptureType.Screenshot()
    )

    fun captureScreen(
        rule: ComposeContentTestRule,
        name: String,
        fontScale: Float = 1.0f,
        darkTheme: Boolean = false,
        advanceMs: Long = 600L,
        preferDialogRoot: Boolean = false,
        content: @Composable () -> Unit
    ) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalAppStrings provides AppStrings(),
                LocalDensity provides Density(
                    density = baseDensity.density,
                    fontScale = fontScale
                )
            ) {
                TJChattTheme(darkTheme = darkTheme) {
                    PearlAmbientBackground(isDark = darkTheme, modifier = Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(advanceMs)
        rule.waitForIdle()

        val outFile = File("src/test/screenshots/$name.png")
        outFile.parentFile?.mkdirs()

        val dialogNodes = if (preferDialogRoot) {
            runCatching { rule.onAllNodes(isDialog()).fetchSemanticsNodes() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        if (preferDialogRoot && dialogNodes.isNotEmpty()) {
            rule.onAllNodes(isDialog())[0].captureRoboImage(
                filePath = outFile.path,
                roborazziOptions = defaultOptions
            )
        } else {
            rule.onRoot().captureRoboImage(
                filePath = outFile.path,
                roborazziOptions = defaultOptions
            )
        }
    }
}

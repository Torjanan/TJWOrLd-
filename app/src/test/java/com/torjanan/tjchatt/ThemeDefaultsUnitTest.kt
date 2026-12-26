package com.torjanan.tjchatt

import androidx.compose.ui.graphics.luminance
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.resolveSyncedDarkMode
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.ui.theme.DarkBackground
import com.torjanan.tjchatt.ui.theme.LightBackground
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.accent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeDefaultsUnitTest {

    @Test
    fun creamyLight_isTheDefaultEverywhere() {
        // Local default must match the server-side PrivateAccount default,
        // otherwise startup flashes dark then flips creamy (or vice versa).
        assertFalse(LocalAppPreferences().darkMode)
        assertEquals(PrivateAccount().darkMode, LocalAppPreferences().darkMode)
    }

    @Test
    fun creamyReset_survivesEverySyncUntilUserChoosesDark() {
        // Stale server dark=true (old-build default), user never toggled on
        // this device: creamy wins and the reset is reported for push-back,
        // on every sync — not just the first launch.
        val first = resolveSyncedDarkMode(serverDarkMode = true, userChoseThemeOnDevice = false)
        assertFalse(first.darkMode)
        assertTrue(first.resetApplied)
        val second = resolveSyncedDarkMode(serverDarkMode = true, userChoseThemeOnDevice = false)
        assertFalse(second.darkMode)
        assertTrue(second.resetApplied)
        // Server already creamy: nothing to push back.
        val clean = resolveSyncedDarkMode(serverDarkMode = false, userChoseThemeOnDevice = false)
        assertFalse(clean.darkMode)
        assertFalse(clean.resetApplied)
        // User personally chose dark on this device: honoured as-is.
        val chosen = resolveSyncedDarkMode(serverDarkMode = true, userChoseThemeOnDevice = true)
        assertTrue(chosen.darkMode)
        assertFalse(chosen.resetApplied)
    }

    @Test
    fun lightHeader_isCreamyAndDarkHeader_isWarmNotBlue() {
        val light = TjUniverseSection.HOME.accent(isDark = false).headerGradient
        assertTrue("light header creamy/bright", light.all { it.luminance() > 0.6f })
        val dark = TjUniverseSection.HOME.accent(isDark = true).headerGradient
        assertTrue("dark header warm plum-brown", dark.all { it.red > it.blue })
        assertTrue("dark background warm, no blue void", DarkBackground.red > DarkBackground.blue)
        assertTrue(LightBackground.luminance() > 0.8f)
    }
}

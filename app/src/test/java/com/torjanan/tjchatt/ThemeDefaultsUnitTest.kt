package com.torjanan.tjchatt

import androidx.compose.ui.graphics.luminance
import com.torjanan.tjchatt.core.LocalAppPreferences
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
    fun lightHeader_isCreamyAndDarkHeader_isWarmNotBlue() {
        val light = TjUniverseSection.HOME.accent(isDark = false).headerGradient
        assertTrue("light header creamy/bright", light.all { it.luminance() > 0.6f })
        val dark = TjUniverseSection.HOME.accent(isDark = true).headerGradient
        assertTrue("dark header warm plum-brown", dark.all { it.red > it.blue })
        assertTrue("dark background warm, no blue void", DarkBackground.red > DarkBackground.blue)
        assertTrue(LightBackground.luminance() > 0.8f)
    }
}

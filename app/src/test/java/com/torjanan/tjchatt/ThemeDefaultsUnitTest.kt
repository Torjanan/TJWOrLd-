package com.torjanan.tjchatt

import androidx.compose.ui.graphics.luminance
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.resolveSyncedDarkMode
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.ui.theme.DarkBackground
import com.torjanan.tjchatt.ui.theme.LightBackground
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.accent
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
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

    @Test
    fun redesignBatch1_sixColoursAndPerScreenMap() {
        // Abdul 2027-01-01: 6 rang, har screen ka ek rang.
        assertEquals(6, TjScreenColour.entries.size)
        assertEquals(TjScreenColour.AQUA_MINT, TjScreenColours.Home)
        assertEquals(TjScreenColour.PEARL_LAVENDER, TjScreenColours.Chats)
        assertEquals(TjScreenColour.SUNSET_CORAL, TjScreenColours.Profile)
        assertEquals(TjScreenColour.ROYAL_SAPPHIRE, TjScreenColours.Live)
        assertEquals(TjScreenColour.CREAMY, TjScreenColours.Reels)
        assertEquals(TjScreenColour.GOLD, TjScreenColours.Splash)
        // Har family ka deep rang safed writing ke liye gehra, soft halka.
        TjScreenColour.entries.forEach { colour ->
            val family = colour.family()
            assertTrue("$colour soft halka", family.soft.luminance() > 0.45f)
            assertTrue("$colour deep gehra", family.deep.luminance() < 0.25f)
        }
        // Home header aqua tint bhi creamy-bright rehta hai (gehri writing).
        val home = TjUniverseSection.HOME.accent(isDark = false)
        assertTrue(home.headerGradient.all { it.luminance() > 0.6f })
    }

    @Test
    fun redesignBatch5_innerScreensOneColourAndNoOldBlueViolet() {
        // Story 2/3 aqua, Story 4 sapphire frame; inner har screen ek rang.
        assertEquals(TjScreenColour.AQUA_MINT, TjScreenColours.StoryCreate)
        assertEquals(TjScreenColour.AQUA_MINT, TjScreenColours.StoryTray)
        assertEquals(TjScreenColour.ROYAL_SAPPHIRE, TjScreenColours.StoryViewer)
        assertEquals(TjScreenColour.GOLD, TjScreenColours.Favourites)
        assertEquals(TjScreenColour.GOLD, TjScreenColours.GiftsWallet)
        assertEquals(TjScreenColour.GOLD, TjScreenColours.CoinPacks)
        assertEquals(TjScreenColour.PEARL_LAVENDER, TjScreenColours.Feedback)
        assertEquals(TjScreenColour.PEARL_LAVENDER, TjScreenColours.NewChat)
        assertEquals(TjScreenColour.SUNSET_CORAL, TjScreenColours.EditProfile)
        assertEquals(TjScreenColour.SUNSET_CORAL, TjScreenColours.Report)
        assertEquals(TjScreenColour.ROYAL_SAPPHIRE, TjScreenColours.Blocked)
        assertEquals(TjScreenColour.ROYAL_SAPPHIRE, TjScreenColours.Privacy)
        assertEquals(TjScreenColour.AQUA_MINT, TjScreenColours.Language)
        assertEquals(TjScreenColour.CREAMY, TjScreenColours.MediaViewer)
        assertEquals(TjScreenColour.CREAMY, TjScreenColours.HelpAbout)
        assertEquals(TjScreenColour.GOLD, TjScreenColours.EmailVerification)
        // Legacy token values ab approved families hi hain (purana
        // blue/violet render nahi hota).
        assertEquals(RoyalSapphireDeep, EmeraldPrimary)
        assertEquals(PearlLavenderDeep, RoyalPurple)
    }
}

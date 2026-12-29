package com.torjanan.tjchatt

import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjOptionColors
import com.torjanan.tjchatt.ui.components.gradient
import com.torjanan.tjchatt.ui.components.tjGlassFillAlpha
import com.torjanan.tjchatt.ui.theme.DustyRose
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.GoldWarm
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TjGlassButtonsUnitTest {

    @Test
    fun everyTone_hasColourisedGradient() {
        TjGlassTone.entries.forEach { tone ->
            assertTrue("$tone gradient", tone.gradient().size >= 2)
        }
        // Creamy rose/gold glass, no violet/blue primary or neutral.
        assertEquals(listOf(RoseSoft, RosePrimary, GoldSoft), TjGlassTone.PRIMARY.gradient())
        assertEquals(listOf(GoldWarm, DustyRose), TjGlassTone.NEUTRAL.gradient())
        assertTrue(TjGlassTone.DANGER.gradient().contains(LiveCrimson))
    }

    @Test
    fun glassFill_staysTransparentButReadable() {
        // Backdrop must show through (alpha well below solid) in every state.
        assertTrue(tjGlassFillAlpha(enabled = true, compact = false) in 0.35f..0.55f)
        assertTrue(tjGlassFillAlpha(enabled = true, compact = true) in 0.3f..0.45f)
        assertTrue(
            tjGlassFillAlpha(enabled = false, compact = false) <
                tjGlassFillAlpha(enabled = true, compact = false)
        )
    }

    @Test
    fun harOption_kaApnaRang() {
        // Abdul 2026-12-29: sirf share nahi, har option alag rang.
        val rang = listOf(
            TjOptionColors.Home, TjOptionColors.Chats, TjOptionColors.Reels,
            TjOptionColors.Citizens, TjOptionColors.Comment, TjOptionColors.Share,
            TjOptionColors.Favourite, TjOptionColors.Sound, TjOptionColors.More
        )
        assertEquals(rang.size, rang.distinct().size)
        assertEquals(TjOptionColors.cycle.size, TjOptionColors.cycle.distinct().size)
        // Sath wali tab/row kabhi ek rang ki nahi.
        for (i in 0 until 16) {
            assertTrue(TjOptionColors.forIndex(i) != TjOptionColors.forIndex(i + 1))
        }
        // Settings row ka rang har dafa wahi.
        assertEquals(TjOptionColors.forTitle("Privacy"), TjOptionColors.forTitle("Privacy"))
        // Naye glass tone bhi rangdar gradient rakhte hain.
        listOf(
            TjGlassTone.SKY, TjGlassTone.VIOLET, TjGlassTone.TEAL,
            TjGlassTone.ORANGE, TjGlassTone.PINK
        ).forEach { assertTrue(it.gradient().size >= 3) }
    }
}

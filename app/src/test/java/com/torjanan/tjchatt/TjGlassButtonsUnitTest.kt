package com.torjanan.tjchatt

import com.torjanan.tjchatt.ui.components.TjGlassTone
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
}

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
import androidx.compose.ui.graphics.Color
import com.torjanan.tjchatt.core.stringsForLanguage
import org.junit.Test
import kotlin.math.pow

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

    @Test
    fun selectedChip_whiteTextReadableOnEveryDeepStop() {
        // VVIP selected chips: white writing on the deep twin of every
        // option colour must clear WCAG AA (4.5:1).
        fun luminance(c: Color): Double {
            fun channel(v: Float): Double {
                val d = v.toDouble()
                return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
        }
        TjOptionColors.selectedCycle.forEach { deep ->
            val ratio = 1.05 / (luminance(deep) + 0.05)
            assertTrue("selected stop $deep ratio $ratio", ratio >= 4.5)
        }
        assertEquals(TjOptionColors.cycle.size, TjOptionColors.selectedCycle.size)
    }

    @Test
    fun nayeStrings_harZubanMein() {
        // Language switch: the newly wired strings exist in every
        // language and actually change with the language.
        val english = stringsForLanguage("English")
        listOf("Urdu", "Pashto", "Arabic", "Spanish").forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang, s.privacyChange.isNotBlank() && s.privacyChange != english.privacyChange)
            assertTrue(lang, s.deleteCommentTitle.isNotBlank() && s.deleteCommentTitle != english.deleteCommentTitle)
            assertTrue(lang, s.keepStreaming.isNotBlank() && s.keepStreaming != english.keepStreaming)
            assertTrue(lang, s.notifRationaleBody.isNotBlank() && s.notifRationaleBody != english.notifRationaleBody)
            assertTrue(lang, s.blockName.contains("%s") && s.viewersCount.contains("%s"))
            // Batch 2026-12-31: empty-state + delete/dialog strings.
            assertTrue(lang, s.noPostsYet.isNotBlank() && s.noPostsYet != english.noPostsYet)
            assertTrue(lang, s.noReelsYet.isNotBlank() && s.noReelsYet != english.noReelsYet)
            assertTrue(lang, s.noCitizensYet.isNotBlank() && s.noCitizensYet != english.noCitizensYet)
            assertTrue(lang, s.deleteVideoBody.contains("%s") && s.addCount.contains("%s"))
        }
    }
}

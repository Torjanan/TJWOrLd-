package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.LiveModerationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveModerationUtilsTest {

    @Test
    fun `containsBannedWord detects case insensitive matches and ignores clean text`() {
        val banned = listOf("spam", "scam", "phish")
        assertTrue(LiveModerationUtils.containsBannedWord("Free gift SCAM link!", banned))
        assertTrue(LiveModerationUtils.containsBannedWord("This is spam", banned))
        assertFalse(LiveModerationUtils.containsBannedWord("Awesome broadcast!", banned))
        assertFalse(LiveModerationUtils.containsBannedWord("   ", banned))
        assertFalse(LiveModerationUtils.containsBannedWord("Anything", emptyList()))
    }

    @Test
    fun `remainingSlowModeSeconds calculates ceiling cooldown accurately`() {
        assertEquals(0, LiveModerationUtils.remainingSlowModeSeconds(10_000L, 12_000L, 0))
        assertEquals(0, LiveModerationUtils.remainingSlowModeSeconds(0L, 12_000L, 15))
        assertEquals(15, LiveModerationUtils.remainingSlowModeSeconds(10_000L, 10_000L, 15))
        assertEquals(10, LiveModerationUtils.remainingSlowModeSeconds(10_000L, 15_100L, 15))
        assertEquals(1, LiveModerationUtils.remainingSlowModeSeconds(10_000L, 24_900L, 15))
        assertEquals(0, LiveModerationUtils.remainingSlowModeSeconds(10_000L, 25_000L, 15))
    }

    @Test
    fun `formatLiveDuration formats mm_ss and hh_mm_ss properly`() {
        assertEquals("00:00", LiveModerationUtils.formatLiveDuration(-500L))
        assertEquals("00:45", LiveModerationUtils.formatLiveDuration(45_000L))
        assertEquals("12:05", LiveModerationUtils.formatLiveDuration(725_000L))
        assertEquals("1:05:09", LiveModerationUtils.formatLiveDuration(3_909_000L))
    }

    @Test
    fun `formatCompactCount formats thousands and millions cleanly`() {
        assertEquals("0", LiveModerationUtils.formatCompactCount(-3L))
        assertEquals("999", LiveModerationUtils.formatCompactCount(999L))
        assertEquals("1K", LiveModerationUtils.formatCompactCount(1_000L))
        assertEquals("1.5K", LiveModerationUtils.formatCompactCount(1_520L))
        assertEquals("2M", LiveModerationUtils.formatCompactCount(2_000_000L))
        assertEquals("2.4M", LiveModerationUtils.formatCompactCount(2_430_000L))
    }

    @Test
    fun `parseBannedWordsInput trims lowercases deduplicates and caps entries`() {
        val parsed = LiveModerationUtils.parseBannedWordsInput(" Spam, SCAM , , spam \n Phish ")
        assertEquals(listOf("spam", "scam", "phish"), parsed)

        val oversized = (1..75).joinToString(",") { "word$it" }
        assertEquals(50, LiveModerationUtils.parseBannedWordsInput(oversized).size)
    }

    @Test
    fun `isGhostLive heartbeat window and legacy fallback`() {
        val now = 10_000_000L
        // Fresh heartbeat (60s cadence): alive.
        assertFalse(LiveModerationUtils.isGhostLive(now - 60_000L, now, now, now))
        // Exactly at the 240s window edge: still alive.
        assertFalse(LiveModerationUtils.isGhostLive(now - 240_000L, now, now, now))
        // Heartbeat stopped past 240s: ghost, even if viewers kept
        // bumping updatedAt.
        assertTrue(LiveModerationUtils.isGhostLive(now - 241_000L, now, now, now))
        // Legacy stream without heartbeat: 30min updatedAt window.
        assertFalse(LiveModerationUtils.isGhostLive(null, now - 29L * 60_000L, now, now))
        assertTrue(LiveModerationUtils.isGhostLive(null, now - 31L * 60_000L, now, now))
        // No timestamps at all: never hide on missing data.
        assertFalse(LiveModerationUtils.isGhostLive(null, null, null, now))
    }
}

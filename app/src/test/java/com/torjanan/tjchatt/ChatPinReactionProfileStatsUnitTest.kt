package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.stringsForLanguage
import com.torjanan.tjchatt.data.model.ChatReactionLogic
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.ProfileContentLogic
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.VideoPost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatPinReactionProfileStatsUnitTest {

    @Test
    fun reactionToggle_onlyOwnEntryAndAllowlist() {
        val start = mapOf("bob" to "👍")
        val added = ChatReactionLogic.toggled(start, "alice", "🌸")
        assertEquals(mapOf("bob" to "👍", "alice" to "🌸"), added)
        // Same emoji again removes only own entry.
        assertEquals(start, ChatReactionLogic.toggled(added, "alice", "🌸"))
        // Another emoji replaces own entry, bob untouched.
        assertEquals(
            mapOf("bob" to "👍", "alice" to "🔥"),
            ChatReactionLogic.toggled(added, "alice", "🔥")
        )
        // Arbitrary text is never a reaction.
        assertEquals(start, ChatReactionLogic.toggled(start, "alice", "spam"))
        assertEquals(start, ChatReactionLogic.toggled(start, "", "🌸"))
    }

    @Test
    fun reactionSummary_countsAllowlistedOnly() {
        val summary = ChatReactionLogic.summary(
            mapOf("a" to "🌸", "b" to "🌸", "c" to "👍", "d" to "junk")
        )
        assertEquals(listOf("🌸" to 2, "👍" to 1), summary)
    }

    @Test
    fun profileStats_sumsVisibleContentAndClampsNegatives() {
        val stats = ProfileContentLogic.stats(
            posts = listOf(Post(likesCount = 10, sharesCount = 2, commentsCount = 3)),
            videos = listOf(VideoPost(likesCount = 5, sharesCount = -4, commentsCount = 1)),
            reels = listOf(ReelItem(likesCount = 7, sharesCount = 6, commentsCount = 2))
        )
        assertEquals(1, stats.posts)
        assertEquals(22L, stats.totalLikes)
        assertEquals(8L, stats.totalShares)
        assertEquals(6L, stats.totalComments)
    }

    @Test
    fun formatCount_compactBoundaries() {
        assertEquals("0", ProfileContentLogic.formatCount(-5))
        assertEquals("999", ProfileContentLogic.formatCount(999))
        assertEquals("1K", ProfileContentLogic.formatCount(1_000))
        assertEquals("1.2K", ProfileContentLogic.formatCount(1_200))
        assertEquals("999.9K", ProfileContentLogic.formatCount(999_949))
        assertEquals("1M", ProfileContentLogic.formatCount(999_950))
        assertEquals("3.4M", ProfileContentLogic.formatCount(3_400_000))
    }

    @Test
    fun languageStrings_newFeaturesTranslated() {
        listOf("English", "Urdu", "Pashto", "Arabic", "Spanish").forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang, s.pinnedMessage.isNotBlank())
            assertTrue(lang, s.pinMessage.isNotBlank())
            assertTrue(lang, s.privacyPolicy.isNotBlank())
            assertTrue(lang, s.language.isNotBlank())
            assertTrue(lang, s.totalLikes.isNotBlank())
        }
        // Unknown language falls back to English, never blank UI.
        assertEquals("Pinned message", stringsForLanguage("Klingon").pinnedMessage)
    }
}

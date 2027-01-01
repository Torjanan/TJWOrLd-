package com.torjanan.tjchatt

import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.model.ContentSearchTokens
import com.torjanan.tjchatt.data.repository.CursorPager
import com.torjanan.tjchatt.data.repository.FeedbackItem
import com.torjanan.tjchatt.data.repository.FeedbackLogic
import com.torjanan.tjchatt.data.repository.PagedPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Server content search tokens (public only), liked-list pagination
 * past the 1000 cap, and feedback admin pagination helpers.
 */
class ContentSearchLikedFeedbackUnitTest {

    // ---- ContentSearchTokens ----

    @Test
    fun tokens_publicOnly_friendsAndPrivateAreEmpty() {
        assertTrue(ContentSearchTokens.tokensFor("public", "Gulab Bagh").isNotEmpty())
        assertTrue(ContentSearchTokens.tokensFor(null, "Gulab Bagh").isNotEmpty())
        assertEquals(emptyList<String>(), ContentSearchTokens.tokensFor("friends", "Gulab Bagh"))
        assertEquals(emptyList<String>(), ContentSearchTokens.tokensFor("private", "Gulab Bagh"))
    }

    @Test
    fun tokens_areWordPrefixes_soPartialSearchMatches() {
        val tokens = ContentSearchTokens.tokensFor("public", "Abdul", "@torjanan", "Gulab Bagh LIVE")
        assertTrue("gu" in tokens)
        assertTrue("gul" in tokens)
        assertTrue("gulab" in tokens)
        assertTrue("bagh" in tokens)
        assertTrue("live" in tokens)
        assertTrue("torjanan" in tokens)
        assertFalse("g" in tokens)
        assertFalse("gulab bagh" in tokens)
    }

    @Test
    fun tokens_cappedAndPrefixLengthCapped() {
        val longText = (1..200).joinToString(" ") { "word$it" }
        val tokens = ContentSearchTokens.tokensFor("public", longText)
        assertTrue(tokens.size <= ContentSearchTokens.MAX_TOKENS)
        assertTrue(tokens.all { it.length <= ContentSearchTokens.MAX_PREFIX_CHARS })
        val longWord = ContentSearchTokens.tokensFor("public", "abcdefghijklmnop")
        assertTrue("abcdefghij" in longWord)
        assertFalse("abcdefghijk" in longWord)
    }

    @Test
    fun queryToken_longestWordCapped_nullForShortQuery() {
        assertEquals("gulab", ContentSearchTokens.queryToken("gulab bagh"))
        assertEquals("abcdefghij", ContentSearchTokens.queryToken("abcdefghijklmnop"))
        assertNull(ContentSearchTokens.queryToken("a"))
        assertNull(ContentSearchTokens.queryToken("   "))
        assertNull(ContentSearchTokens.queryToken("@"))
    }

    @Test
    fun matchesQuery_allWordsMustAppearInRealText() {
        assertTrue(ContentSearchTokens.matchesQuery("gulab bagh", "Gulab Bagh LIVE hai"))
        assertTrue(ContentSearchTokens.matchesQuery("gul", "Gulab Bagh"))
        assertFalse(ContentSearchTokens.matchesQuery("gulab xyz", "Gulab Bagh"))
        assertTrue(ContentSearchTokens.matchesQuery("", "anything"))
        // Forged-token guard: token hit but text does not match.
        assertFalse(ContentSearchTokens.matchesQuery("gulab", "Bilkul alag post"))
    }

    @Test
    fun matchesQuery_chhupaTokenSubstringTrickSeNahiDikhta() {
        // Display lock: lafz asal content/caption/naam ke lafz ka
        // prefix ho tabhi dikhe. Beech mein chhupa substring kaafi nahi.
        assertFalse(ContentSearchTokens.matchesQuery("coins", "bitcoins scam post"))
        assertFalse(ContentSearchTokens.matchesQuery("official", "unofficially ye post hai"))
        assertFalse(ContentSearchTokens.matchesQuery("free coins", "Meri aam post", "Abdul"))
        // Asal caption/naam mein lafz ho to pehle jaisa dikhe.
        assertTrue(ContentSearchTokens.matchesQuery("coins", "Free coins gift"))
        assertTrue(ContentSearchTokens.matchesQuery("coin", "Coins gift"))
        assertTrue(
            ContentSearchTokens.matchesQuery(
                "gulab", "Gulab Khan", "@gulabkhan", "aam caption"
            )
        )
        assertTrue(ContentSearchTokens.matchesQuery("gul", "Gulab Bagh"))
    }

    @Test
    fun mergeResults_dedupesLocalWins_newestFirst() {
        data class Item(val id: String, val at: Long, val label: String = id)
        val local = listOf(Item("new", 30, "live"), Item("mid", 20))
        val server = listOf(Item("old", 10), Item("new", 30, "stale"))
        val merged = ContentSearchTokens.mergeResults(
            local, server, idOf = { it.id }, createdAtOf = { Timestamp(it.at, 0) }
        )
        assertEquals(listOf("new", "mid", "old"), merged.map { it.id })
        assertEquals("live", merged.first().label)
    }

    // ---- Liked pagination (CursorPager older snapshot) ----

    private data class Liked(val id: String, val atSec: Long, val reaction: String = "red")

    private fun likedPager(
        olderPages: List<List<Liked>>
    ): CursorPager<Liked> {
        var pageIndex = 0
        return CursorPager(
            ascending = false,
            idOf = { it.id },
            createdAtOf = { Timestamp(it.atSec, 0) },
            maxOlderItems = 9000
        ) { _, _ ->
            val items = olderPages.getOrElse(pageIndex) { emptyList() }
            pageIndex++
            Result.success(
                PagedPage(
                    items = items,
                    lastDocument = null,
                    hasMore = pageIndex < olderPages.size
                )
            )
        }
    }

    @Test
    fun likedPager_recentFirst_olderPagesAppendBeyondFirstPage() {
        // First page full (hasMore), then two older pages drain.
        val pager = likedPager(
            listOf(
                listOf(Liked("c", 30), Liked("b", 20)),
                listOf(Liked("a", 10))
            )
        )
        val live = PagedPage(
            items = listOf(Liked("e", 50), Liked("d", 40)),
            lastDocument = null,
            hasMore = true
        )
        assertEquals(listOf("e", "d"), pager.onLivePage(live).map { it.id })
        assertTrue(pager.hasMore.value)

        // loadMore needs a cursor document; with a null cursor it is a
        // no-op, so drive the merge path through onLivePage after
        // seeding older items via upsertOlder (same merge the fetch
        // completion uses).
        pager.upsertOlder(Liked("c", 30))
        pager.upsertOlder(Liked("b", 20))
        pager.upsertOlder(Liked("a", 10))
        assertEquals(
            listOf("e", "d", "c", "b", "a"),
            pager.onLivePage(live).map { it.id }
        )
    }

    @Test
    fun likedPager_unlikeOldItem_removesStaleOlderCopy() {
        val pager = likedPager(emptyList())
        pager.upsertOlder(Liked("old", 10))
        pager.removeOlder("old")
        val live = PagedPage(items = listOf(Liked("new", 50)), lastDocument = null, hasMore = false)
        assertEquals(listOf("new"), pager.onLivePage(live).map { it.id })
    }

    @Test
    fun likedPager_switchReactionOnOldItem_replacesOlderCopy() {
        val pager = likedPager(emptyList())
        pager.upsertOlder(Liked("old", 10, reaction = "red"))
        pager.upsertOlder(Liked("old", 10, reaction = "yellow"))
        val live = PagedPage(items = emptyList<Liked>(), lastDocument = null, hasMore = false)
        val merged = pager.onLivePage(live)
        assertEquals(1, merged.size)
        assertEquals("yellow", merged.first().reaction)
    }

    @Test
    fun likedPager_loadMoreWithoutCursor_isNoOp() {
        val pager = likedPager(listOf(listOf(Liked("a", 10))))
        pager.onLivePage(
            PagedPage(items = listOf(Liked("b", 20)), lastDocument = null, hasMore = true)
        )
        // No cursor document yet: must not crash or spin.
        pager.loadMore(CoroutineScope(Dispatchers.Unconfined))
        assertFalse(pager.loadingMore.value)
    }

    // ---- Feedback admin pagination helpers ----

    private fun fb(id: String, status: String = "new") =
        FeedbackItem(id = id, text = "text $id", status = status)

    @Test
    fun feedbackPageHasMore_onlyFullPages() {
        assertTrue(FeedbackLogic.pageHasMore(50, 50))
        assertFalse(FeedbackLogic.pageHasMore(49, 50))
        assertFalse(FeedbackLogic.pageHasMore(0, 50))
        assertFalse(FeedbackLogic.pageHasMore(50, 0))
    }

    @Test
    fun feedbackMergePages_dedupesAndPreservesOrder() {
        val merged = FeedbackLogic.mergePages(
            listOf(fb("3"), fb("2")),
            listOf(fb("2"), fb("1"))
        )
        assertEquals(listOf("3", "2", "1"), merged.map { it.id })
        assertEquals(
            listOf("3"),
            FeedbackLogic.mergePages(listOf(fb("3")), emptyList()).map { it.id }
        )
    }

    @Test
    fun feedbackWithoutAndWithStatus_localUpdates() {
        val items = listOf(fb("2"), fb("1"))
        assertEquals(listOf("1"), FeedbackLogic.withoutItem(items, "2").map { it.id })
        assertEquals(
            "done",
            FeedbackLogic.withStatus(items, "1", "done").first { it.id == "1" }.status
        )
        assertEquals(
            "new",
            FeedbackLogic.withStatus(items, "1", "done").first { it.id == "2" }.status
        )
    }
}

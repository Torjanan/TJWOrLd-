package com.torjanan.tjchatt

import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.repository.CursorPager
import com.torjanan.tjchatt.data.repository.PagedPage
import com.torjanan.tjchatt.data.repository.gapRemainsAfterFetch
import com.torjanan.tjchatt.data.repository.mergePagedItems
import com.torjanan.tjchatt.data.repository.olderWithinWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationUnitTest {

    private data class Item(val id: String, val atSec: Long, val label: String = id)

    private fun merge(live: List<Item>, older: List<Item>, ascending: Boolean) =
        mergePagedItems(live, older, ascending, idOf = { it.id }, createdAtOf = { Timestamp(it.atSec, 0) })

    @Test
    fun merge_descendingFeed_olderAppendedInOrder() {
        val live = listOf(Item("c", 30), Item("b", 20))
        val older = listOf(Item("a", 10), Item("z", 5))
        assertEquals(listOf("c", "b", "a", "z"), merge(live, older, ascending = false).map { it.id })
    }

    @Test
    fun merge_ascendingMessages_olderPrependedInOrder() {
        val live = listOf(Item("b", 20), Item("c", 30))
        val older = listOf(Item("z", 5), Item("a", 10))
        assertEquals(listOf("z", "a", "b", "c"), merge(live, older, ascending = true).map { it.id })
    }

    @Test
    fun merge_duplicateId_liveCopyWinsAndNoDuplicates() {
        val live = listOf(Item("b", 20, "live"), Item("c", 30))
        val older = listOf(Item("a", 10), Item("b", 20, "stale"))
        val merged = merge(live, older, ascending = true)
        assertEquals(listOf("a", "b", "c"), merged.map { it.id })
        assertEquals("live", merged.first { it.id == "b" }.label)
    }

    @Test
    fun merge_equalTimestamps_stableIdTiebreak() {
        val live = listOf(Item("b", 10))
        val older = listOf(Item("a", 10), Item("c", 10))
        assertEquals(listOf("a", "b", "c"), merge(live, older, ascending = true).map { it.id })
        assertEquals(listOf("c", "b", "a"), merge(live, older, ascending = false).map { it.id })
    }

    @Test
    fun merge_blankIds_notCollapsed() {
        val live = listOf(Item("", 20))
        val older = listOf(Item("", 10))
        assertEquals(2, merge(live, older, ascending = true).size)
    }

    @Test
    fun merge_noOlder_returnsLiveUnchanged() {
        val live = listOf(Item("b", 20), Item("a", 10))
        assertEquals(live, merge(live, emptyList(), ascending = false))
    }

    @Test
    fun gapRemains_fullPageStillNewerThanOlder_true() {
        assertTrue(
            gapRemainsAfterFetch(
                fetchedHasMore = true,
                fetchedOldestAt = Timestamp(50, 0), fetchedOldestId = "e",
                previousOlderNewestAt = Timestamp(10, 0), previousOlderNewestId = "a"
            )
        )
    }

    @Test
    fun gapRemains_shortPageOrOverlap_false() {
        // Short page: reached the end, no gap can remain.
        assertFalse(
            gapRemainsAfterFetch(
                fetchedHasMore = false,
                fetchedOldestAt = Timestamp(50, 0), fetchedOldestId = "e",
                previousOlderNewestAt = Timestamp(10, 0), previousOlderNewestId = "a"
            )
        )
        // Fetched page overlaps previously loaded older items.
        assertFalse(
            gapRemainsAfterFetch(
                fetchedHasMore = true,
                fetchedOldestAt = Timestamp(10, 0), fetchedOldestId = "a",
                previousOlderNewestAt = Timestamp(10, 0), previousOlderNewestId = "a"
            )
        )
        assertFalse(
            gapRemainsAfterFetch(
                fetchedHasMore = true,
                fetchedOldestAt = Timestamp(5, 0), fetchedOldestId = "z",
                previousOlderNewestAt = Timestamp(10, 0), previousOlderNewestId = "a"
            )
        )
    }

    @Test
    fun merge_updatedItemBumpedIntoLivePage_staleOlderCopyDropped() {
        // Conversations/profiles/friendships page on updatedAt: when an
        // older item updates it re-enters the live page at the top and
        // its stale older copy must not duplicate or keep the old spot.
        val live = listOf(Item("b", 100, "live"), Item("c", 30))
        val older = listOf(Item("a", 20), Item("b", 10, "stale"))
        val merged = merge(live, older, ascending = false)
        assertEquals(listOf("b", "c", "a"), merged.map { it.id })
        assertEquals("live", merged.first { it.id == "b" }.label)
    }

    @Test
    fun olderWithinWindow_storiesStopPagingOnceOldestExpired() {
        val windowStartMs = 1_000_000L
        // Full page whose oldest story is still inside the 24h window:
        // older unexpired stories may exist.
        assertTrue(olderWithinWindow(true, Timestamp(2_000, 0), windowStartMs))
        // Oldest exactly at the window start is not expired yet.
        assertTrue(olderWithinWindow(true, Timestamp(1_000, 0), windowStartMs))
        // Oldest already expired: everything older is expired too.
        assertFalse(olderWithinWindow(true, Timestamp(999, 0), windowStartMs))
        // Short page: nothing older exists regardless of the window.
        assertFalse(olderWithinWindow(false, Timestamp(2_000, 0), windowStartMs))
        // Pending server timestamp counts as fresh.
        assertTrue(olderWithinWindow(true, null, windowStartMs))
    }

    @Test
    fun pager_hasMoreFollowsLivePageFullness_andResetClears() {
        val pager = CursorPager<Item>(
            ascending = false,
            idOf = { it.id },
            createdAtOf = { Timestamp(it.atSec, 0) }
        ) { _, _ -> Result.success(PagedPage(emptyList(), null, hasMore = false)) }

        pager.resetForKey("conv1")
        val merged = pager.onLivePage(
            PagedPage(listOf(Item("b", 20), Item("a", 10)), lastDocument = null, hasMore = true)
        )
        assertEquals(listOf("b", "a"), merged.map { it.id })
        assertTrue(pager.hasMore.value)

        // Short live page: nothing older exists.
        pager.onLivePage(PagedPage(listOf(Item("b", 20)), lastDocument = null, hasMore = false))
        assertFalse(pager.hasMore.value)

        // loadMore is a no-op without a cursor / when exhausted.
        pager.loadMore(CoroutineScope(Dispatchers.Unconfined))
        assertFalse(pager.loadingMore.value)
        assertTrue(pager.olderItems.value.isEmpty())

        // Switching parent resets pagination state.
        pager.onLivePage(
            PagedPage(listOf(Item("b", 20), Item("a", 10)), lastDocument = null, hasMore = true)
        )
        assertTrue(pager.hasMore.value)
        pager.resetForKey("conv2")
        assertFalse(pager.hasMore.value)
        assertTrue(pager.olderItems.value.isEmpty())
        // Same key again: no reset (retry/resubscribe keeps state).
        pager.onLivePage(
            PagedPage(listOf(Item("b", 20)), lastDocument = null, hasMore = true)
        )
        pager.resetForKey("conv2")
        assertTrue(pager.hasMore.value)
    }
}

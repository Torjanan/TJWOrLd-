package com.torjanan.tjchatt

import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.repository.mergePrivacyLists
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Home/Reels load fix: public feed friends/own query ke peeche
 * nahi rukti (friends side pehle khaali emit karti hai), aur
 * merge public + friends + older ko dedupe karke newest-first
 * rakhta hai.
 */
class FeedLoadUnitTest {

    private data class Item(val id: String, val atSec: Long)

    private fun merge(vararg lists: List<Item>): List<Item> =
        mergePrivacyLists(lists.toList(), idOf = { it.id }, createdAtOf = { Timestamp(it.atSec, 0) })

    @Test
    fun publicOnly_showsImmediatelyWhenFriendsEmpty() {
        val public = listOf(Item("p2", 200), Item("p1", 100))
        assertEquals(public, merge(public, emptyList(), emptyList()))
    }

    @Test
    fun friendsMerge_dedupesAndSortsNewestFirst() {
        val public = listOf(Item("p1", 100), Item("shared", 300))
        val friends = listOf(Item("f1", 400), Item("shared", 300))
        val older = listOf(Item("o1", 50))
        assertEquals(
            listOf("f1", "shared", "p1", "o1"),
            merge(public, friends, older).map { it.id }
        )
    }

    @Test
    fun allEmpty_staysEmpty() {
        assertEquals(emptyList<Item>(), merge(emptyList(), emptyList(), emptyList()))
    }
}

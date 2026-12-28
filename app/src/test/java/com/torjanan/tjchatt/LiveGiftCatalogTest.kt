package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.DEFAULT_LIVE_GIFTS
import com.torjanan.tjchatt.data.model.LiveComment
import com.torjanan.tjchatt.data.model.LiveGiftTier
import com.torjanan.tjchatt.data.model.liveGiftById
import com.torjanan.tjchatt.data.model.liveGiftFromComment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveGiftCatalogTest {
    @Test
    fun catalogIsOriginalUniqueAndSortedByCoins() {
        assertEquals(DEFAULT_LIVE_GIFTS.size, DEFAULT_LIVE_GIFTS.map { it.id }.toSet().size)
        assertEquals(DEFAULT_LIVE_GIFTS.map { it.coins }.sorted(), DEFAULT_LIVE_GIFTS.map { it.coins })
        assertTrue(DEFAULT_LIVE_GIFTS.all { it.coins > 0 && it.emote.isNotBlank() })
    }

    @Test
    fun sherRoarIsLegendary() {
        val sher = liveGiftById("sher_roar")
        assertEquals(5000, sher?.coins)
        assertEquals(LiveGiftTier.LEGENDARY, sher?.tier)
    }

    @Test
    fun giftCommentResolvesForEveryViewer() {
        val comment = LiveComment(
            commentType = "gift",
            giftId = "sher_roar",
            giftName = "Sher Roar",
            giftCoins = 5000
        )
        assertEquals("sher_roar", liveGiftFromComment(comment)?.id)
    }
}

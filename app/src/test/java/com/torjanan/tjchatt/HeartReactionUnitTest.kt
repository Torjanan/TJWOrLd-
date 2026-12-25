package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.ReactionPlanner
import org.junit.Assert.assertEquals
import org.junit.Test

class HeartReactionUnitTest {

    @Test
    fun fiveFlowers_sameStoredKeysAsHearts() {
        // Flower redesign keeps the stored keys, so legacy likes/counts and
        // Firestore rules keep working; 'red' now reads as the pink flower.
        assertEquals(
            listOf("black", "red", "yellow", "bandaged", "broken"),
            HeartReaction.entries.map { it.key }
        )
        assertEquals(
            listOf("Black flower", "Pink flower", "Yellow flower", "Bandaged flower", "Broken flower"),
            HeartReaction.entries.map { it.label }
        )
        assertEquals("Pink flower", HeartReaction.fromKey("red").label)
    }

    @Test
    fun legacyLikeWithoutKey_readsAsPinkFlower() {
        assertEquals(HeartReaction.RED, HeartReaction.fromKey(""))
        assertEquals(HeartReaction.RED, HeartReaction.fromKey(null))
        assertEquals(HeartReaction.BLACK, HeartReaction.fromKey("black"))
    }

    @Test
    fun plan_addRemoveSwitch_neverDoubleCounts() {
        val add = ReactionPlanner.plan(null, HeartReaction.YELLOW, 3L, mapOf("red" to 3L))
        assertEquals(ReactionPlanner.Action.ADD, add.action)
        assertEquals(1L, add.likesDelta)
        assertEquals(mapOf(HeartReaction.YELLOW to 1L), add.countDeltas)

        val switch = ReactionPlanner.plan(
            HeartReaction.YELLOW, HeartReaction.BROKEN, 4L,
            mapOf("red" to 3L, "yellow" to 1L)
        )
        assertEquals(ReactionPlanner.Action.SWITCH, switch.action)
        assertEquals(0L, switch.likesDelta)
        assertEquals(
            mapOf(HeartReaction.YELLOW to -1L, HeartReaction.BROKEN to 1L),
            switch.countDeltas
        )

        val removeSame = ReactionPlanner.plan(
            HeartReaction.BROKEN, HeartReaction.BROKEN, 4L, mapOf("broken" to 1L)
        )
        assertEquals(ReactionPlanner.Action.REMOVE, removeSame.action)
        assertEquals(-1L, removeSame.likesDelta)

        // Legacy like with no per-heart count: removal must not go negative.
        val removeLegacy = ReactionPlanner.plan(HeartReaction.RED, null, 2L, emptyMap())
        assertEquals(ReactionPlanner.Action.REMOVE, removeLegacy.action)
        assertEquals(-1L, removeLegacy.likesDelta)
        assertEquals(emptyMap<HeartReaction, Long>(), removeLegacy.countDeltas)
    }

    @Test
    fun breakdown_sortedAndSkipsZero() {
        val breakdown = HeartReaction.breakdown(
            mapOf("red" to 2L, "black" to 5L, "yellow" to 0L, "broken" to 1L)
        )
        assertEquals(
            listOf(HeartReaction.BLACK to 5L, HeartReaction.RED to 2L, HeartReaction.BROKEN to 1L),
            breakdown
        )
    }
}

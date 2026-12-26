package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Friendship
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyVisibilityUnitTest {

    @Test
    fun normalize_legacyAndUnknownBecomePublic() {
        assertEquals(ContentVisibility.PUBLIC, ContentVisibility.normalize(null))
        assertEquals(ContentVisibility.PUBLIC, ContentVisibility.normalize(""))
        assertEquals(ContentVisibility.PUBLIC, ContentVisibility.normalize("legacy"))
        assertEquals(ContentVisibility.FRIENDS, ContentVisibility.normalize(" Friends "))
        assertEquals(ContentVisibility.PRIVATE, ContentVisibility.normalize("PRIVATE"))
        assertTrue(ContentVisibility.isValid(ContentVisibility.FRIENDS))
        assertFalse(ContentVisibility.isValid("followers"))
        assertFalse(ContentVisibility.isValid(null))
    }

    @Test
    fun canView_ownerPublicFriendsPrivate() {
        assertTrue(ContentVisibility.canView("private", "alice", "alice", false))
        assertTrue(ContentVisibility.canView("public", "alice", "charlie", false))
        assertTrue(ContentVisibility.canView(null, "alice", "charlie", false))
        assertTrue(ContentVisibility.canView("friends", "alice", "bob", true))
        assertFalse(ContentVisibility.canView("friends", "alice", "charlie", false))
        assertFalse(ContentVisibility.canView("private", "alice", "bob", true))
    }

    @Test
    fun canShare_ownerAlwaysOthersOnlyWhenAllowed() {
        assertTrue(ContentVisibility.canShare(false, "alice", "alice"))
        assertTrue(ContentVisibility.canShare(true, "alice", "bob"))
        assertFalse(ContentVisibility.canShare(false, "alice", "bob"))
        assertFalse(ContentVisibility.canShare(false, "", "bob"))
    }

    @Test
    fun acceptedFriendIds_onlyAcceptedPairsContainingUid() {
        val friendships = listOf(
            Friendship(participantUids = listOf("alice", "bob"), status = "accepted"),
            Friendship(participantUids = listOf("alice", "charlie"), status = "pending"),
            Friendship(participantUids = listOf("bob", "charlie"), status = "accepted"),
            Friendship(participantUids = listOf("alice", ""), status = "accepted")
        )
        assertEquals(setOf("bob"), ContentVisibility.acceptedFriendIds("alice", friendships))
    }

    @Test
    fun friendIdChunks_dedupesBlanksAndChunksAtThirty() {
        val ids = (1..65).map { "friend_$it" } + listOf("", "friend_1")
        val chunks = ContentVisibility.friendIdChunks(ids)
        assertEquals(listOf(30, 30, 5), chunks.map { it.size })
        assertEquals(65, chunks.flatten().distinct().size)
    }
}

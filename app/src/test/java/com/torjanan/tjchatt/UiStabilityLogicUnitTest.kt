package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.filterGroupCandidateProfiles
import com.torjanan.tjchatt.ui.components.selectAllGroupMembers
import com.torjanan.tjchatt.ui.components.shouldAutoScrollChat
import com.torjanan.tjchatt.ui.components.toggleGroupMemberSelection
import com.torjanan.tjchatt.ui.theme.DarkSurface
import com.torjanan.tjchatt.ui.theme.DarkSurfaceVariant
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStabilityLogicUnitTest {

    @Test
    fun shouldAutoScrollChat_skipsEmptyOrBlankLists() {
        assertFalse(
            shouldAutoScrollChat(
                displayedCount = 0,
                previousLastId = null,
                currentLastId = "msg_1",
                lastItemIsMine = true,
                lastVisibleItemIndex = 0
            )
        )
        assertFalse(
            shouldAutoScrollChat(
                displayedCount = 2,
                previousLastId = null,
                currentLastId = "   ",
                lastItemIsMine = true,
                lastVisibleItemIndex = 0
            )
        )
    }

    @Test
    fun shouldAutoScrollChat_scrollsOnInitialLoadAndOwnMessages() {
        assertTrue(
            shouldAutoScrollChat(
                displayedCount = 12,
                previousLastId = null,
                currentLastId = "msg_12",
                lastItemIsMine = false,
                lastVisibleItemIndex = 0
            )
        )
        assertTrue(
            shouldAutoScrollChat(
                displayedCount = 40,
                previousLastId = "msg_39",
                currentLastId = "msg_40",
                lastItemIsMine = true,
                lastVisibleItemIndex = 4
            )
        )
    }

    @Test
    fun shouldAutoScrollChat_preservesScrollWhenReadingHistoryOnIncomingMessage() {
        assertFalse(
            shouldAutoScrollChat(
                displayedCount = 40,
                previousLastId = "msg_39",
                currentLastId = "msg_40",
                lastItemIsMine = false,
                lastVisibleItemIndex = 10
            )
        )
        assertTrue(
            shouldAutoScrollChat(
                displayedCount = 40,
                previousLastId = "msg_39",
                currentLastId = "msg_40",
                lastItemIsMine = false,
                lastVisibleItemIndex = 37
            )
        )
        assertFalse(
            shouldAutoScrollChat(
                displayedCount = 40,
                previousLastId = "msg_40",
                currentLastId = "msg_40",
                lastItemIsMine = false,
                lastVisibleItemIndex = 39
            )
        )
    }

    @Test
    fun modalAndGlassSurfaceOpacity_preventsDialogBleedThroughWhileKeepingCardGlass() {
        assertEquals(1.0f, DarkSurface.alpha, 0.0001f)
        assertEquals(1.0f, DarkSurfaceVariant.alpha, 0.0001f)
        // Glass stays translucent but opaque enough for readable writing
        // over any backdrop (Abdul contrast fix, 2026-12-25).
        assertTrue(UniverseGlassDark.alpha < 0.95f)
        assertTrue(UniverseGlassDark.alpha > 0.8f)
    }

    @Test
    fun groupMemberMultiSelection_togglesMultipleUsersAndRespectsLimit() {
        var selected = emptySet<String>()
        selected = toggleGroupMemberSelection(selected, "uid_1")
        selected = toggleGroupMemberSelection(selected, "uid_2")
        selected = toggleGroupMemberSelection(selected, "   ")
        assertEquals(setOf("uid_1", "uid_2"), selected)

        selected = toggleGroupMemberSelection(selected, "uid_3", maxSelectable = 2)
        assertEquals(setOf("uid_1", "uid_2"), selected)

        selected = toggleGroupMemberSelection(selected, "uid_1")
        assertEquals(setOf("uid_2"), selected)
    }

    @Test
    fun selectAllGroupMembers_selectsAllAndClearsFilteredCandidates() {
        val initial = setOf("uid_1")
        val selectedAll = selectAllGroupMembers(
            selected = initial,
            candidateUids = listOf("uid_1", "uid_2", "uid_3"),
            maxSelectable = 49
        )
        assertEquals(setOf("uid_1", "uid_2", "uid_3"), selectedAll)

        val clearedFiltered = selectAllGroupMembers(
            selected = selectedAll,
            candidateUids = listOf("uid_2", "uid_3"),
            maxSelectable = 49
        )
        assertEquals(setOf("uid_1"), clearedFiltered)
    }

    @Test
    fun filterGroupCandidateProfiles_excludesSelfExistingMembersAndMatchesQuery() {
        val profiles = listOf(
            PublicProfile(userId = "me", displayName = "Me", handle = "@me"),
            PublicProfile(userId = "u1", displayName = "Ali Khan", handle = "@ali_1"),
            PublicProfile(userId = "u2", displayName = "Zara Noor", handle = "@zara_2"),
            PublicProfile(userId = "u1", displayName = "Ali Duplicate", handle = "@ali_dup"),
            PublicProfile(userId = "", displayName = "Blank", handle = "@blank")
        )
        val filtered = filterGroupCandidateProfiles(
            profiles = profiles,
            currentUserId = "me",
            excludedUids = setOf("u2"),
            query = "ali"
        )
        assertEquals(1, filtered.size)
        assertEquals("u1", filtered.first().userId)
    }
}

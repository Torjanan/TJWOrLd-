package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.MediaUrls
import com.torjanan.tjchatt.data.model.ProfileSearchKeys
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.Story
import com.torjanan.tjchatt.data.model.StoryExpiry
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ProfileSearchAndStoryExpiryUnitTest {

    @Test
    fun normalizeHandle_addsAtAndRejectsInvalid() {
        assertEquals("@abdul_1", ProfileSearchKeys.normalizeHandle("abdul_1"))
        assertEquals("@Abdul.1-x", ProfileSearchKeys.normalizeHandle(" @Abdul.1-x "))
        assertNull(ProfileSearchKeys.normalizeHandle(""))
        assertNull(ProfileSearchKeys.normalizeHandle("@"))
        assertNull(ProfileSearchKeys.normalizeHandle("@bad handle"))
        assertNull(ProfileSearchKeys.normalizeHandle("@" + "a".repeat(32)))
        assertEquals("@" + "a".repeat(31), ProfileSearchKeys.normalizeHandle("a".repeat(31)))
    }

    @Test
    fun handleLower_keepsAtAndLowercases() {
        assertEquals("@abdul_1", ProfileSearchKeys.handleLower("@Abdul_1"))
        assertTrue(ProfileSearchKeys.isValidHandleLower("@abdul_1"))
        assertFalse(ProfileSearchKeys.isValidHandleLower("abdul_1"))
        assertFalse(ProfileSearchKeys.isValidHandleLower("@Abdul"))
    }

    @Test
    fun nameLower_trimsAndLowercases() {
        assertEquals("abdul khan", ProfileSearchKeys.nameLower("  Abdul Khan "))
    }

    @Test
    fun queryPrefixes_handleAndName() {
        assertEquals("@abd", ProfileSearchKeys.handleQueryPrefix("abd"))
        assertEquals("@abd", ProfileSearchKeys.handleQueryPrefix("@ABD"))
        assertNull(ProfileSearchKeys.handleQueryPrefix(""))
        assertNull(ProfileSearchKeys.handleQueryPrefix("ab d"))
        assertEquals("abdul k", ProfileSearchKeys.nameQueryPrefix("Abdul K"))
        assertEquals("abdul", ProfileSearchKeys.nameQueryPrefix("@abdul"))
        assertNull(ProfileSearchKeys.nameQueryPrefix("  "))
        assertEquals("@abd\uf8ff", ProfileSearchKeys.prefixUpperBound("@abd"))
    }

    @Test
    fun mergeProfiles_dedupesHandleFirstAndCaps() {
        val a = PublicProfile(userId = "a", displayName = "A")
        val b = PublicProfile(userId = "b", displayName = "B")
        val c = PublicProfile(id = "c", displayName = "C")
        val merged = ProfileSearchKeys.mergeProfiles(
            listOf(listOf(a, b), listOf(b, c, PublicProfile(displayName = "no id"))),
            limit = 50
        )
        assertEquals(listOf("a", "b", "c"), merged.map { it.userId })
        assertEquals(
            listOf("a", "b"),
            ProfileSearchKeys.mergeProfiles(listOf(listOf(a, b, c)), limit = 2).map { it.userId }
        )
    }

    @Test
    fun storyExpiry_24Hours() {
        val now = 1_700_000_000_000L
        assertFalse(StoryExpiry.isExpired(now, now))
        assertFalse(StoryExpiry.isExpired(now - StoryExpiry.STORY_TTL_MS, now))
        assertTrue(StoryExpiry.isExpired(now - StoryExpiry.STORY_TTL_MS - 1, now))
        assertFalse(StoryExpiry.isExpired(null, now))
        val fresh = Story(createdAt = Timestamp(Date(now - 60_000L)))
        val old = Story(createdAt = Timestamp(Date(now - StoryExpiry.STORY_TTL_MS - 60_000L)))
        assertFalse(StoryExpiry.isExpired(fresh, now))
        assertTrue(StoryExpiry.isExpired(old, now))
        assertFalse(StoryExpiry.isExpired(Story(), now))
    }

    @Test
    fun mediaUrls_httpsOnlyAndCapped() {
        assertTrue(MediaUrls.isValidHttpsUrl("https://res.cloudinary.com/x/y.jpg"))
        assertFalse(MediaUrls.isValidHttpsUrl("http://example.com/y.jpg"))
        assertFalse(MediaUrls.isValidHttpsUrl("https://exa mple.com/y.jpg"))
        assertFalse(MediaUrls.isValidHttpsUrl(""))
        assertFalse(MediaUrls.isValidHttpsUrl(null))
        assertFalse(MediaUrls.isValidHttpsUrl("https://" + "a".repeat(2048)))
        assertEquals(
            "https://example.com/a.jpg",
            MediaUrls.validHttpsUrlOrNull(" https://example.com/a.jpg ")
        )
        assertNull(MediaUrls.validHttpsUrlOrNull("javascript:alert(1)"))
    }
}

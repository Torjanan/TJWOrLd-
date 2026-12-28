package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.ProfileContentLogic
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.data.repository.FeedbackLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * TJ AI Feedback assistant caps + TikTok-style profile tabs.
 * The same caps are enforced server-side in firestore.rules; these
 * tests pin the client-side logic the UI relies on.
 */
class FeedbackAndProfileTabsUnitTest {

    @Test
    fun feedbackTextValidation_capsLength() {
        assertTrue(FeedbackLogic.validateText("") != null)
        assertTrue(FeedbackLogic.validateText("ab") != null)
        assertNull(FeedbackLogic.validateText("App crash ho raha hai"))
        assertNull(FeedbackLogic.validateText("x".repeat(FeedbackLogic.MAX_TEXT_CHARS)))
        assertTrue(
            FeedbackLogic.validateText("x".repeat(FeedbackLogic.MAX_TEXT_CHARS + 1)) != null
        )
    }

    @Test
    fun feedbackCategory_normalizesUnknownToGeneral() {
        assertEquals("bug", FeedbackLogic.normalizedCategory(" BUG "))
        assertEquals("ai", FeedbackLogic.normalizedCategory("ai"))
        assertEquals("general", FeedbackLogic.normalizedCategory("spam"))
        assertEquals("general", FeedbackLogic.normalizedCategory(null))
    }

    @Test
    fun feedbackAdmin_onlyAbdulEmail() {
        assertTrue(FeedbackLogic.isAdminEmail("bazygrbazigar@gmail.com"))
        assertTrue(FeedbackLogic.isAdminEmail("  BazygrBazigar@Gmail.com "))
        assertFalse(FeedbackLogic.isAdminEmail("someone@gmail.com"))
        assertFalse(FeedbackLogic.isAdminEmail(null))
        assertFalse(FeedbackLogic.isAdminEmail(""))
    }

    @Test
    fun feedbackDayKey_isUtcAndPadded() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2027, Calendar.JANUARY, 5, 23, 59, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("2027-01-05", FeedbackLogic.utcDayKey(cal.timeInMillis))
        cal.set(2026, Calendar.DECEMBER, 26)
        assertEquals("2026-12-26", FeedbackLogic.utcDayKey(cal.timeInMillis))
    }

    @Test
    fun feedbackRemaining_neverNegativeOrAboveCap() {
        assertEquals(5, FeedbackLogic.remainingToday(0))
        assertEquals(2, FeedbackLogic.remainingToday(3))
        assertEquals(0, FeedbackLogic.remainingToday(5))
        assertEquals(0, FeedbackLogic.remainingToday(99))
    }

    @Test
    fun feedbackMailto_targetsAdminWithEncodedBody() {
        val uri = FeedbackLogic.mailtoUri("bug", "App crash & band ho gaya")
        assertTrue(uri.startsWith("mailto:bazygrbazigar@gmail.com?subject="))
        assertTrue(uri.contains("App%20crash%20%26%20band%20ho%20gaya"))
    }

    @Test
    fun profileTabs_tiktokOrderFirst() {
        assertEquals(
            listOf("Videos", "Reels", "Most Shared", "Photos"),
            ProfileContentLogic.USER_PROFILE_TABS.take(4)
        )
        assertEquals(
            listOf("Videos", "Reels", "Most Shared", "Photos"),
            ProfileContentLogic.OWN_PROFILE_TABS.take(4)
        )
        assertEquals("Favourites", ProfileContentLogic.OWN_PROFILE_TABS.last())
    }

    @Test
    fun profileVisibility_nonPublicOnlyForAuthor() {
        val publicPost = Post(id = "p1", authorId = "author", visibility = "public")
        val privatePost = Post(id = "p2", authorId = "author", visibility = "private")
        val followersPost = Post(id = "p3", authorId = "author", visibility = "followers")
        val posts = listOf(publicPost, privatePost, followersPost)

        // Legacy/unknown visibility normalizes to public (rules parity).
        assertEquals(
            listOf("p1", "p3"),
            ProfileContentLogic.visiblePosts(posts, viewerId = "someone-else").map { it.id }
        )
        assertEquals(
            listOf("p1", "p2", "p3"),
            ProfileContentLogic.visiblePosts(posts, viewerId = "author").map { it.id }
        )

        val privateVideo = VideoPost(id = "v1", authorId = "author", visibility = "private")
        val privateReel = ReelItem(id = "r1", authorId = "author", visibility = "private")
        assertTrue(
            ProfileContentLogic.visibleVideos(listOf(privateVideo), "someone-else").isEmpty()
        )
        assertTrue(
            ProfileContentLogic.visibleReels(listOf(privateReel), "someone-else").isEmpty()
        )
    }

    @Test
    fun profileVisibility_friendsOnlyForAcceptedFriend() {
        val friendsPost = Post(id = "pf", authorId = "author", visibility = "friends")
        val privatePost = Post(id = "pp", authorId = "author", visibility = "private")
        val posts = listOf(friendsPost, privatePost)
        // Stranger: neither friends nor private content.
        assertTrue(
            ProfileContentLogic.visiblePosts(posts, "stranger", isAcceptedFriend = false)
                .isEmpty()
        )
        // Accepted friend: friends content yes, private never.
        assertEquals(
            listOf("pf"),
            ProfileContentLogic.visiblePosts(posts, "friend", isAcceptedFriend = true)
                .map { it.id }
        )
        val friendsVideo = VideoPost(id = "vf", authorId = "author", visibility = "friends")
        val friendsReel = ReelItem(id = "rf", authorId = "author", visibility = "friends")
        assertEquals(
            listOf("vf"),
            ProfileContentLogic.visibleVideos(listOf(friendsVideo), "friend", true).map { it.id }
        )
        assertEquals(
            listOf("rf"),
            ProfileContentLogic.visibleReels(listOf(friendsReel), "friend", true).map { it.id }
        )
        assertTrue(
            ProfileContentLogic.visibleVideos(listOf(friendsVideo), "stranger", false).isEmpty()
        )
    }

    @Test
    fun profilePhotos_onlyPostsWithPhoto() {
        val posts = listOf(
            Post(id = "p1", authorId = "a", content = "text only"),
            Post(id = "p2", authorId = "a", photoUrl = "https://example.com/x.jpg"),
            Post(id = "p3", authorId = "a", photoBase64 = "abc")
        )
        assertEquals(
            listOf("p2", "p3"),
            ProfileContentLogic.photoPosts(posts).map { it.id }
        )
    }

    @Test
    fun profileReposts_mostSharedFirstAndZeroSharesExcluded() {
        val posts = listOf(
            Post(id = "p1", authorId = "a", content = "kam share", sharesCount = 2),
            Post(id = "p2", authorId = "a", content = "koi share nahi", sharesCount = 0)
        )
        val videos = listOf(
            VideoPost(id = "v1", authorId = "a", caption = "video", sharesCount = 9)
        )
        val reels = listOf(
            ReelItem(id = "r1", authorId = "a", caption = "reel", sharesCount = 5)
        )
        val entries = ProfileContentLogic.repostEntries(posts, videos, reels)
        assertEquals(listOf("v1", "r1", "p1"), entries.map { it.id })
        assertEquals(16L, ProfileContentLogic.totalShares(posts, videos, reels))
    }
}

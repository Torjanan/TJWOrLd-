package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.SocialRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Visibility fix: a profile avatar rules would reject (invalid host or
 * over-long) must be omitted, never sent — sending it used to fail the
 * whole profile create, after which identity-locked content creates
 * (post/video/reel/story/LIVE) rejected against the missing profile.
 * Mirrors firestore.rules isValidAvatarSource.
 */
class VisibilityProfileGateUnitTest {

    @Test
    fun validAvatarSources_areAccepted() {
        assertTrue(
            SocialRepository.isValidProfileAvatarSource(
                "https://lh3.googleusercontent.com/a/ACg8ocK123=s96-c"
            )
        )
        assertTrue(
            SocialRepository.isValidProfileAvatarSource(
                "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/uid123/avatar.jpg"
            )
        )
    }

    @Test
    fun invalidAvatarSources_areOmitted() {
        // Other hosts, plain http, missing path, whitespace, over-long.
        assertFalse(
            SocialRepository.isValidProfileAvatarSource(
                "https://graph.facebook.com/123/picture"
            )
        )
        assertFalse(
            SocialRepository.isValidProfileAvatarSource(
                "http://lh3.googleusercontent.com/a/photo"
            )
        )
        assertFalse(
            SocialRepository.isValidProfileAvatarSource(
                "https://lh3.googleusercontent.com"
            )
        )
        assertFalse(
            SocialRepository.isValidProfileAvatarSource(
                "https://res.cloudinary.com/demo/image/upload/v1/other/avatar.jpg"
            )
        )
        assertFalse(SocialRepository.isValidProfileAvatarSource(null))
        assertFalse(SocialRepository.isValidProfileAvatarSource(""))
        assertFalse(
            SocialRepository.isValidProfileAvatarSource(
                "https://lh3.googleusercontent.com/a/" + "x".repeat(1100)
            )
        )
        assertEquals(
            "",
            SocialRepository.validProfileAvatarOrEmpty(
                "https://example.com/avatar.png"
            )
        )
    }

    @Test
    fun buildDefaultProfile_omitsInvalidAvatar_keepsValidAvatar() {
        val invalid = SocialRepository.buildDefaultProfile(
            uid = "uid_test_1234",
            displayName = "Test User",
            email = "test@gmail.com",
            photoUrl = "https://example.com/avatar.png"
        )
        assertEquals("", invalid.avatarUrl)

        val valid = SocialRepository.buildDefaultProfile(
            uid = "uid_test_1234",
            displayName = "Test User",
            email = "test@gmail.com",
            photoUrl = "https://lh3.googleusercontent.com/a/photo=s96-c"
        )
        assertEquals(
            "https://lh3.googleusercontent.com/a/photo=s96-c",
            valid.avatarUrl
        )
    }
}

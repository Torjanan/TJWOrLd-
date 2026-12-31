package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.auth.GoogleNonce
import com.torjanan.tjchatt.data.model.ProfileSearchKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class NonceAndReservedIdentityUnitTest {

    @Test
    fun `nonce is fresh random and hash matches sha256`() {
        val a = GoogleNonce.newRawNonce()
        val b = GoogleNonce.newRawNonce()
        assertEquals(64, a.length)
        assertNotEquals(a, b)
        val expected = MessageDigest.getInstance("SHA-256")
            .digest(a.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, GoogleNonce.hashedNonce(a))
        assertNotEquals(a, GoogleNonce.hashedNonce(a))
    }

    @Test
    fun `fake official handles are reserved after normalization`() {
        listOf(
            "@tjchatt", "@tj_chatt1", "@TJ.Official", "@official_tj",
            "@support", "@supp0rt", "@admin2", "@tj-support",
            "@torjanan", "@helpdesk", "@verified_tjchat"
        ).forEach { assertTrue(it, ProfileSearchKeys.isReservedHandle(it)) }
    }

    @Test
    fun `normal handles pass`() {
        listOf("@abdul", "@alice", "@tj_user", "@supportlover", "@officialfan")
            .forEach { assertFalse(it, ProfileSearchKeys.isReservedHandle(it)) }
    }

    @Test
    fun `fake official display names and ticks are reserved`() {
        listOf(
            "TJ CHATT Official ✓", "TJ Chatt Support", "Official Support",
            "Abdul ✔", "Torjanan Admin", "Support Team"
        ).forEach { assertTrue(it, ProfileSearchKeys.isReservedDisplayName(it)) }
        listOf("Abdul", "Alice Khan", "TJ User", "Official Fan")
            .forEach { assertFalse(it, ProfileSearchKeys.isReservedDisplayName(it)) }
    }
}

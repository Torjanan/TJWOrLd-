package com.torjanan.tjchatt

import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.model.PublicProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PresenceFreshnessUnitTest {
    private fun profile(status: String, ageMs: Long, now: Long) = PublicProfile(
        onlineStatus = status,
        updatedAt = Timestamp(Date(now - ageMs))
    )

    @Test fun freshHeartbeatIsOnline() {
        val now = 1_800_000_000_000L
        assertTrue(profile("online", 60_000L, now).isReallyOnline(now))
    }

    @Test fun killedAppStopsShowingOnline() {
        val now = 1_800_000_000_000L
        assertFalse(profile("online", 10 * 60_000L, now).isReallyOnline(now))
    }

    @Test fun offlineAndMissingTimestampAreOffline() {
        val now = 1_800_000_000_000L
        assertFalse(profile("offline", 0L, now).isReallyOnline(now))
        assertFalse(PublicProfile(onlineStatus = "online").isReallyOnline(now))
    }
}

package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.BlockedVisibilityLogic
import com.torjanan.tjchatt.core.BlockedVisibilityLogic.PresenceWrite
import com.torjanan.tjchatt.data.model.AppNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedVisibilityUnitTest {

    private fun notif(id: String, sender: String, read: Boolean = false) =
        AppNotification(id = id, senderId = sender, read = read)

    @Test fun blockedSenderNotificationsHiddenSenderlessKept() {
        val all = listOf(
            notif("1", "friend"),
            notif("2", "blocked"),
            notif("3", ""), // feedback/system, no sender
            notif("4", "blocked", read = true)
        )
        val visible = BlockedVisibilityLogic.visibleNotifications(
            all, setOf("blocked")
        )
        assertEquals(listOf("1", "3"), visible.map { it.id })
        // Unblock brings the old notifications back (never deleted).
        assertEquals(
            4,
            BlockedVisibilityLogic.visibleNotifications(all, emptySet()).size
        )
        assertTrue(BlockedVisibilityLogic.isBlockedSender("blocked", setOf("blocked")))
        assertFalse(BlockedVisibilityLogic.isBlockedSender("", setOf("blocked")))
        assertFalse(BlockedVisibilityLogic.isBlockedSender("friend", setOf("blocked")))
    }

    @Test fun hideOnlineHeartbeatNeverRefreshesUpdatedAt() {
        // Hidden + already offline on server: every heartbeat skips.
        assertEquals(
            PresenceWrite.SKIP,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = true, hideOnline = true,
                serverOnlineStatus = "offline", offlineAlreadyWritten = false
            )
        )
        // Hidden + profile not loaded yet: skip, do not leak open time.
        assertEquals(
            PresenceWrite.SKIP,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = true, hideOnline = true,
                serverOnlineStatus = null, offlineAlreadyWritten = false
            )
        )
        // Hidden but server still says online (stale): write offline once.
        assertEquals(
            PresenceWrite.WRITE_OFFLINE,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = true, hideOnline = true,
                serverOnlineStatus = "online", offlineAlreadyWritten = false
            )
        )
        assertEquals(
            PresenceWrite.SKIP,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = true, hideOnline = true,
                serverOnlineStatus = "online", offlineAlreadyWritten = true
            )
        )
        // Hidden + background: no stop-time write either.
        assertEquals(
            PresenceWrite.SKIP,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = false, hideOnline = true,
                serverOnlineStatus = "offline", offlineAlreadyWritten = true
            )
        )
    }

    @Test fun visiblePresenceBehavesAsBefore() {
        assertEquals(
            PresenceWrite.WRITE_ONLINE,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = true, hideOnline = false,
                serverOnlineStatus = "offline", offlineAlreadyWritten = true
            )
        )
        assertEquals(
            PresenceWrite.WRITE_OFFLINE,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = false, hideOnline = false,
                serverOnlineStatus = "online", offlineAlreadyWritten = false
            )
        )
        // Repeated background events do not rewrite offline.
        assertEquals(
            PresenceWrite.SKIP,
            BlockedVisibilityLogic.presenceWrite(
                wantOnline = false, hideOnline = false,
                serverOnlineStatus = "offline", offlineAlreadyWritten = true
            )
        )
    }
}

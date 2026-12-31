package com.torjanan.tjchatt.core

import com.torjanan.tjchatt.data.model.AppNotification

/**
 * Blocked-visibility and hide-online presence decisions, kept pure so
 * they are unit-tested without Compose/Firestore.
 *
 * Security notes:
 * - A blocked sender's old notifications must not show in the list,
 *   count in unread badges, or open chat/profile/LIVE on tap. The
 *   notification doc itself is never deleted here, so unblocking
 *   brings it back. Sender-less (feedback/system) notifications stay.
 * - Hide-online must not leak activity timing: while hidden, the
 *   120s heartbeat must not keep refreshing the public profile's
 *   updatedAt, or anyone could track when the app opens/closes even
 *   though the screen shows "offline".
 */
object BlockedVisibilityLogic {

    fun visibleNotifications(
        notifications: List<AppNotification>,
        blockedUserIds: Set<String>
    ): List<AppNotification> =
        notifications.filter {
            it.senderId.isBlank() || it.senderId !in blockedUserIds
        }

    fun isBlockedSender(senderId: String, blockedUserIds: Set<String>): Boolean =
        senderId.isNotBlank() && senderId in blockedUserIds

    enum class PresenceWrite { WRITE_ONLINE, WRITE_OFFLINE, SKIP }

    /**
     * Decide the presence write for one heartbeat/lifecycle event.
     *
     * @param wantOnline foreground heartbeat wants online; background
     *   or sign-out wants offline.
     * @param hideOnline the user's hide-online choice.
     * @param serverOnlineStatus last known public profile status, or
     *   null when the profile has not loaded yet.
     * @param offlineAlreadyWritten this session already wrote offline
     *   for this account.
     */
    fun presenceWrite(
        wantOnline: Boolean,
        hideOnline: Boolean,
        serverOnlineStatus: String?,
        offlineAlreadyWritten: Boolean
    ): PresenceWrite {
        if (hideOnline) {
            // Hidden: only write when the server still says "online"
            // (stale from before hiding / another device). Writing
            // offline again would leak timing through updatedAt.
            return if (serverOnlineStatus == "online" && !offlineAlreadyWritten) {
                PresenceWrite.WRITE_OFFLINE
            } else {
                PresenceWrite.SKIP
            }
        }
        if (wantOnline) return PresenceWrite.WRITE_ONLINE
        return if (offlineAlreadyWritten) {
            PresenceWrite.SKIP
        } else {
            PresenceWrite.WRITE_OFFLINE
        }
    }
}

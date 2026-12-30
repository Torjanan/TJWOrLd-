package com.torjanan.tjchatt.core

import java.util.Locale
import kotlin.math.max

/**
 * Pure moderation, cooldown, and formatting utilities for TikTok-style LIVE rooms.
 */
object LiveModerationUtils {

    /** Host heartbeat cadence while the host is in the LIVE room. */
    const val HOST_HEARTBEAT_INTERVAL_MS = 60_000L

    /**
     * A LIVE whose host heartbeat is older than this is a ghost: the
     * host app died/was killed without ending the stream. 240s = four
     * missed 60s beats, so a brief network stall never hides a real
     * LIVE. firestore.rules enforces the same 240s window server-side.
     */
    const val GHOST_LIVE_STALE_MS = 240_000L

    /** Legacy streams (started before heartbeats existed) fall back
     * to updatedAt with a longer window so an old-APK host who is
     * really broadcasting is not hidden mid-stream. */
    const val LEGACY_LIVE_STALE_MS = 30L * 60L * 1000L

    fun isGhostLive(
        hostHeartbeatMs: Long?,
        updatedMs: Long?,
        createdMs: Long?,
        nowMs: Long
    ): Boolean {
        if (hostHeartbeatMs != null && hostHeartbeatMs > 0L) {
            return nowMs - hostHeartbeatMs > GHOST_LIVE_STALE_MS
        }
        val effective = updatedMs?.takeIf { it > 0L }
            ?: createdMs?.takeIf { it > 0L }
            ?: return false
        return nowMs - effective > LEGACY_LIVE_STALE_MS
    }

    fun containsBannedWord(comment: String, bannedWords: List<String>): Boolean {
        if (comment.isBlank() || bannedWords.isEmpty()) return false
        val normalizedComment = comment.lowercase(Locale.US)
        return bannedWords.any { rawWord ->
            val word = rawWord.trim().lowercase(Locale.US)
            word.isNotEmpty() && normalizedComment.contains(word)
        }
    }

    fun remainingSlowModeSeconds(
        lastCommentEpochMs: Long,
        nowEpochMs: Long,
        slowModeSeconds: Int
    ): Int {
        if (slowModeSeconds <= 0 || lastCommentEpochMs <= 0L) return 0
        val elapsedMs = max(0L, nowEpochMs - lastCommentEpochMs)
        val cooldownMs = slowModeSeconds * 1000L
        if (elapsedMs >= cooldownMs) return 0
        val remainingMs = cooldownMs - elapsedMs
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun formatLiveDuration(durationMs: Long): String {
        val totalSeconds = max(0L, durationMs / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatCompactCount(count: Long): String {
        val safe = max(0L, count)
        return when {
            safe >= 1_000_000L -> String.format(Locale.US, "%.1fM", safe / 1_000_000.0).replace(".0M", "M")
            safe >= 1_000L -> String.format(Locale.US, "%.1fK", safe / 1_000.0).replace(".0K", "K")
            else -> safe.toString()
        }
    }

    fun parseBannedWordsInput(raw: String): List<String> =
        raw.split(',', '\n')
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(50)
}

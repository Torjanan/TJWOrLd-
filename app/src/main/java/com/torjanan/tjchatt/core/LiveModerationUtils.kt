package com.torjanan.tjchatt.core

import java.util.Locale
import kotlin.math.max

/**
 * Pure moderation, cooldown, and formatting utilities for TikTok-style LIVE rooms.
 */
object LiveModerationUtils {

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

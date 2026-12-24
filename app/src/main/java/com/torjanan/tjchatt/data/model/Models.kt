package com.torjanan.tjchatt.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Heart reactions Abdul asked for on the Like option. Stored by [key] in the
 * per-user liked_* document; legacy likes without a key read as [RED].
 */
enum class HeartReaction(val key: String, val emoji: String, val label: String) {
    BLACK("black", "🖤", "Black heart"),
    RED("red", "❤️", "Red heart"),
    YELLOW("yellow", "💛", "Yellow heart"),
    BANDAGED("bandaged", "❤️‍🩹", "Bandaged heart"),
    BROKEN("broken", "💔", "Broken heart");

    companion object {
        fun fromKey(key: String?): HeartReaction =
            entries.firstOrNull { it.key == key } ?: RED

        /** Non-zero breakdown, most-used first, for like-count labels. */
        fun breakdown(counts: Map<String, Long>): List<Pair<HeartReaction, Long>> =
            entries.mapNotNull { reaction ->
                val count = counts[reaction.key] ?: 0L
                if (count > 0L) reaction to count else null
            }.sortedByDescending { it.second }
    }
}

/**
 * Pure reaction-transition planner shared by posts/videos/reels so the three
 * repositories cannot drift. Tapping the same heart (or target == null)
 * removes it; choosing another heart switches without changing the total.
 * Legacy likes may have no per-heart count yet, so a missing count is never
 * decremented below zero.
 */
object ReactionPlanner {
    enum class Action { NONE, ADD, REMOVE, SWITCH }

    data class Plan(
        val action: Action,
        val likesDelta: Long,
        val countDeltas: Map<HeartReaction, Long>
    )

    fun plan(
        current: HeartReaction?,
        target: HeartReaction?,
        likesCount: Long,
        reactionCounts: Map<String, Long>
    ): Plan = when {
        current == null && target == null -> Plan(Action.NONE, 0L, emptyMap())
        current == null && target != null ->
            Plan(Action.ADD, 1L, mapOf(target to 1L))
        current != null && (target == null || target == current) -> Plan(
            Action.REMOVE,
            if (likesCount > 0L) -1L else 0L,
            if ((reactionCounts[current.key] ?: 0L) > 0L) mapOf(current to -1L) else emptyMap()
        )
        else -> {
            val deltas = mutableMapOf<HeartReaction, Long>()
            if ((reactionCounts[current!!.key] ?: 0L) > 0L) deltas[current] = -1L
            deltas[target!!] = 1L
            Plan(Action.SWITCH, 0L, deltas)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val avatarBase64: String = "",
    val visibility: String = "public",
    val verifiedBadge: Boolean = false,
    val onlineStatus: String = "online",
    val friendsCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = "English",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val content: String = "",
    val photoBase64: String = "",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val reactionCounts: Map<String, Long> = emptyMap(),
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedPost(
    @DocumentId val id: String = "",
    val postId: String = "",
    val reaction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val backgroundHex: String = "#0E9F4C",
    val photoBase64: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val visibility: String = "public",
    val viewersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterHandle: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val recipientHandle: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val groupChat: Boolean = false,
    val participantUids: List<String> = emptyList(),
    val createdBy: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val typingUids: List<String> = emptyList(),
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val photoBase64: String = "",
    val audioBase64: String = "",
    val durationSec: Long = 0L,
    val participantUids: List<String> = emptyList(),
    val seenBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:com.google.firebase.firestore.Exclude val hasPendingWrites: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "voice",
    val status: String = "ringing",
    val offerSdp: String = "",
    val answerSdp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateDoc(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val type: String = "message",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false,
    // Generated-image bubble in the single TJ AI thread (CDN URL from Worker).
    val imageUrl: String? = null,
    // Attached document name shown on the user's attachment bubble.
    val attachmentName: String? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val reactionCounts: Map<String, Long> = emptyMap(),
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedVideo(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val reaction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val reactionCounts: Map<String, Long> = emptyMap(),
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedReel(
    @DocumentId val id: String = "",
    val reelId: String = "",
    val reaction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelComment(
    @DocumentId val id: String = "",
    val reelId: String = "",
    val reelVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)



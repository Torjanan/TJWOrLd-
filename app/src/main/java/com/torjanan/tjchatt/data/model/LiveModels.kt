package com.torjanan.tjchatt.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val followerName: String = "",
    val followingName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStream(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostHandle: String = "",
    val hostAvatarUrl: String = "",
    val title: String = "",
    val category: String = "Chat",
    // Cloudinary cover URL for new streams; coverBase64 is legacy-only
    // (old streams) and is never written by new sends.
    val coverUrl: String = "",
    val coverBase64: String = "",
    val filterPreset: String = "natural",
    val cameraEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    val visibility: String = "public",
    val allowShare: Boolean = true,
    val status: String = "live",
    val viewerCount: Long = 0L,
    val peakViewerCount: Long = 0L,
    val likesCount: Long = 0L,
    val giftsCount: Long = 0L,
    val giftsCoins: Long = 0L,
    val slowModeSeconds: Int = 0,
    val bannedWordsEnabled: Boolean = true,
    val bannedWords: List<String> = emptyList(),
    val pinnedCommentId: String = "",
    val pinnedCommentText: String = "",
    val pinnedCommentAuthor: String = "",
    val mutedUserIds: List<String> = emptyList(),
    val kickedUserIds: List<String> = emptyList(),
    val activeGuestIds: List<String> = emptyList(),
    val replayPostId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val endedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamVisibility: String = "public",
    val streamHostId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val commentType: String = "chat",
    val giftName: String = "",
    val giftCoins: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveGuestRequest(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamVisibility: String = "public",
    val hostId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterHandle: String = "",
    val requesterAvatarUrl: String = "",
    val status: String = "pending",
    val micMuted: Boolean = false,
    val offerSdp: String = "",
    val answerSdp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveViewer(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamVisibility: String = "public",
    val streamHostId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarUrl: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val streamId: String = "",
    val reportedUserId: String = "",
    val reason: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class LiveFilterPreset(
    val id: String,
    val label: String
) {
    NATURAL("natural", "Natural"),
    STUDIO_GLOW("studio_glow", "Studio Glow"),
    NEON_CYBER("neon_cyber", "Neon Cyber"),
    WARM_GOLD("warm_gold", "Warm Gold"),
    CINEMA_NOIR("cinema_noir", "Cinema Noir");

    companion object {
        fun fromId(id: String): LiveFilterPreset =
            entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

data class LiveGiftOption(
    val id: String,
    val name: String,
    val emoji: String,
    val coins: Int
)

val DEFAULT_LIVE_GIFTS = listOf(
    LiveGiftOption(id = "rose", name = "Rose", emoji = "\uD83C\uDF39", coins = 1),
    LiveGiftOption(id = "spark", name = "Spark", emoji = "\u2728", coins = 5),
    LiveGiftOption(id = "flame", name = "Flame", emoji = "\uD83D\uDD25", coins = 15),
    LiveGiftOption(id = "crown", name = "Crown", emoji = "\uD83D\uDC51", coins = 50),
    LiveGiftOption(id = "galaxy", name = "Galaxy", emoji = "\uD83C\uDF0C", coins = 150),
    LiveGiftOption(id = "diamond", name = "TJ Diamond", emoji = "\uD83D\uDC8E", coins = 500)
)

val LIVE_CATEGORIES = listOf("All", "Following", "Chat", "Music", "Gaming", "Creative")
val LIVE_BROADCAST_CATEGORIES = listOf("Chat", "Music", "Gaming", "Creative")

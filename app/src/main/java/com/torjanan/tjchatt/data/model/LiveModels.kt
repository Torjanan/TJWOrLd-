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
    val endedAt: Timestamp? = null,
    // Host liveness beat (60s) while the host is in the room. Null on
    // legacy streams started before heartbeats existed.
    val hostHeartbeatAt: Timestamp? = null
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
    val giftId: String = "",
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

enum class LiveGiftTier(val label: String, val bannerMillis: Long) {
    SMALL("Small", 2800L),
    BIG("Big", 4200L),
    LEGENDARY("Legendary", 6500L)
}

/**
 * TJ CHATT's own original LIVE gift catalog ("Gulab Bagh" gifts).
 * Coins are only an in-app appreciation unit: sending a gift never
 * promises cash to the host. Any future creator reward split is a
 * separate product/legal decision and is not encoded here.
 */
data class LiveGiftOption(
    val id: String,
    val name: String,
    val emoji: String,
    val coins: Int,
    val tier: LiveGiftTier,
    val emote: String
)

val DEFAULT_LIVE_GIFTS = listOf(
    LiveGiftOption("gulab", "Gulab", "\uD83C\uDF39", 1, LiveGiftTier.SMALL, "Gulab qabool karo"),
    LiveGiftOption("dil_spark", "Dil Spark", "\uD83D\uDC96", 5, LiveGiftTier.SMALL, "Dil chamak gaya"),
    LiveGiftOption("garam_chai", "Garam Chai", "\u2615", 10, LiveGiftTier.SMALL, "Chai hazir hai"),
    LiveGiftOption("mor_pankh", "Mor Pankh", "\uD83E\uDEB6", 25, LiveGiftTier.SMALL, "Mor naach utha"),
    LiveGiftOption("noor_lantern", "Noor Lantern", "\uD83C\uDFEE", 50, LiveGiftTier.BIG, "Noor phail gaya"),
    LiveGiftOption("sitara_jhoomar", "Sitara Jhoomar", "\u2728", 100, LiveGiftTier.BIG, "Sitare jagmaga uthe"),
    LiveGiftOption("kohinoor", "Kohinoor", "\uD83D\uDC8E", 250, LiveGiftTier.BIG, "Kohinoor chamka"),
    LiveGiftOption("tj_rocket", "TJ Rocket", "\uD83D\uDE80", 500, LiveGiftTier.BIG, "Rocket ur gaya"),
    LiveGiftOption("baaz_flight", "Baaz Flight", "\uD83E\uDD85", 1000, LiveGiftTier.LEGENDARY, "Baaz asmaan par"),
    LiveGiftOption("sher_roar", "Sher Roar", "\uD83E\uDD81", 5000, LiveGiftTier.LEGENDARY, "Sher dahara"),
    LiveGiftOption("gulab_bagh", "Gulab Bagh", "\uD83C\uDF3A", 10000, LiveGiftTier.LEGENDARY, "Poora bagh khil gaya"),
    LiveGiftOption("noor_jahan", "Noor Jahan", "\uD83C\uDF0C", 20000, LiveGiftTier.LEGENDARY, "Noor Jahan aa gaya")
)

fun liveGiftById(id: String): LiveGiftOption? =
    DEFAULT_LIVE_GIFTS.firstOrNull { it.id == id }

fun liveGiftFromComment(comment: LiveComment): LiveGiftOption? =
    liveGiftById(comment.giftId)
        ?: DEFAULT_LIVE_GIFTS.firstOrNull {
            it.name == comment.giftName && it.coins == comment.giftCoins
        }

val LIVE_CATEGORIES = listOf("All", "Following", "Chat", "Music", "Gaming", "Creative")
val LIVE_BROADCAST_CATEGORIES = listOf("Chat", "Music", "Gaming", "Creative")

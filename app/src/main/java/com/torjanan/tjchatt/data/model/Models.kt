package com.torjanan.tjchatt.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Flower reactions on the Like option (Abdul, 2026-12-25: the five hearts
 * become flowers in the same colours; the default quick-tap like is a pink
 * flower). Stored by [key] in the per-user liked_* document and in
 * reactionCounts — keys are UNCHANGED from the heart era, so legacy 'red'
 * likes/counts simply read as the pink flower and no data or rules change
 * is needed. [petalColorHex]/[centerColorHex] drive the drawn flower icon
 * (no black-flower emoji exists, so the flower is drawn, not an emoji).
 */
enum class HeartReaction(
    val key: String,
    val label: String,
    val petalColorHex: Long,
    val centerColorHex: Long,
    /** Text-only fallback (notification bodies); UI draws the flower. */
    val flowerEmoji: String
) {
    BLACK("black", "Black flower", 0xFF1A1A22, 0xFFFFF3D6, "🌸"),
    RED("red", "Pink flower", 0xFFF472B6, 0xFFFFF3D6, "🌸"),
    YELLOW("yellow", "Yellow flower", 0xFFFACC15, 0xFFB45309, "🌼"),
    BANDAGED("bandaged", "Bandaged flower", 0xFFF43F5E, 0xFFFFF3D6, "🌺"),
    BROKEN("broken", "Broken flower", 0xFF991B1B, 0xFF450A0A, "🥀");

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
 * repositories cannot drift. Tapping the same flower (or target == null)
 * removes it; choosing another flower switches without changing the total.
 * Legacy likes may have no per-flower count yet, so a missing count is never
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
            if (current != null && (reactionCounts[current.key] ?: 0L) > 0L) {
                deltas[current] = -1L
            }
            if (target != null) deltas[target] = 1L
            Plan(Action.SWITCH, 0L, deltas)
        }
    }
}


/**
 * Privacy system (Abdul, 2026-12-26): every account and every photo /
 * video / reel / story / LIVE stream carries a visibility of exactly
 * "public", "friends" or "private". Legacy docs without the field (or
 * with an unknown value) read as "public", matching the pre-privacy
 * behaviour. The account-level setting is public_profiles.visibility;
 * it is also the default for new content, and each create can override
 * it. "allowShare=false" is the don't-share lock: share / forward /
 * download buttons are hidden for non-owners and firestore.rules blocks
 * the share marker + sharesCount and shared-content chat forwards.
 * Rules are the real lock (owner, or public, or friends with an
 * accepted friendships/{sortedPair} doc); the UI only mirrors them.
 */
object ContentVisibility {
    const val PUBLIC = "public"
    const val FRIENDS = "friends"
    const val PRIVATE = "private"
    val ALL: List<String> = listOf(PUBLIC, FRIENDS, PRIVATE)

    /** Unknown / missing / legacy values normalize to public. */
    fun normalize(value: String?): String =
        value?.trim()?.lowercase()?.takeIf { it in ALL } ?: PUBLIC

    fun isValid(value: String?): Boolean = value in ALL

    fun label(value: String?): String = when (normalize(value)) {
        FRIENDS -> "Friends only"
        PRIVATE -> "Private"
        else -> "Public"
    }

    /**
     * Client mirror of the rules read lock, for UI decisions only
     * (which author queries to run, whether to show a lock badge).
     * [isAcceptedFriend] must come from an accepted friendship doc.
     */
    fun canView(
        visibility: String?,
        ownerId: String,
        viewerId: String,
        isAcceptedFriend: Boolean
    ): Boolean = when {
        ownerId.isNotBlank() && ownerId == viewerId -> true
        else -> when (normalize(visibility)) {
            PUBLIC -> true
            FRIENDS -> isAcceptedFriend
            else -> false
        }
    }

    /** Share/forward/download affordance: owner always, others only when allowed. */
    fun canShare(allowShare: Boolean, ownerId: String, viewerId: String): Boolean =
        allowShare || (ownerId.isNotBlank() && ownerId == viewerId)

    /** Accepted-friend ids for [uid] from friendship participant pairs. */
    fun acceptedFriendIds(
        uid: String,
        friendships: List<Friendship>
    ): Set<String> = friendships.asSequence()
        .filter { it.status == "accepted" && uid in it.participantUids }
        .flatMap { it.participantUids.asSequence() }
        .filter { it.isNotBlank() && it != uid }
        .toSet()

    /** Firestore whereIn chunks (limit 30) for friends-feed queries. */
    fun friendIdChunks(friendIds: Collection<String>): List<List<String>> =
        friendIds.filter { it.isNotBlank() }.distinct().chunked(30)
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    // Lowercase search keys (handleLower keeps the leading '@'); written on
    // profile create/edit and backfilled on own-profile load. Empty on
    // legacy profiles until their owner next opens the app.
    val handleLower: String = "",
    val nameLower: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val avatarBase64: String = "",
    val visibility: String = "public",
    val verifiedBadge: Boolean = false,
    val onlineStatus: String = "online",
    // In-memory only: filled from the server aggregate count() over
    // accepted friendships before display. The stored legacy field (always
    // 0, like the removed followers/following counters) is never written
    // by the app and must not be trusted as the real count.
    val friendsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * True only while the app is really foreground: onlineStatus is
     * refreshed by a 120s heartbeat (updatedAt), so a killed/crashed app
     * stops looking online within ~4.5 minutes instead of forever. The
     * window must stay >2x the heartbeat or online users flicker offline.
     */
    fun isReallyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (onlineStatus != "online") return false
        val seenMs = updatedAt?.toDate()?.time ?: return false
        return nowMs - seenMs in -120_000L..270_000L
    }
}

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
/** Chat shared-content card preview, fetched live so privacy/don't-share
 *  changes after sharing lock the card instead of leaking a copied URL. */
data class SharedContentPreview(
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val locked: Boolean = false
)

data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarUrl: String = "",
    val content: String = "",
    // CDN photo URL preferred over photoBase64 when present (base64 kept for
    // backward compatibility with older posts).
    val photoUrl: String = "",
    val photoBase64: String = "",
    val visibility: String = "public",
    // Don't-share lock; legacy docs without it read as shareable.
    val allowShare: Boolean = true,
    // Server-search word prefixes; non-empty ONLY on public docs
    // (see ContentSearchTokens). Empty on legacy/friends/private docs.
    val searchTokens: List<String> = emptyList(),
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
    // Parent author copy, bound to the real post in rules; legacy
    // comments lack it and stay readable via the parent-doc check.
    val postAuthorId: String = "",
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
    val photoUrl: String = "",
    val photoBase64: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val visibility: String = "public",
    val allowShare: Boolean = true,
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
    // Id of the real message the preview came from; rules only let
    // the preview change in the same batch that creates/deletes it.
    val lastMessageId: String = "",
    val typingUids: List<String> = emptyList(),
    // Pinned chat message: only the id is stored (never a text copy,
    // so rules can verify the real message and deletion clears it).
    val pinnedMessageId: String = "",
    val pinnedBy: String = "",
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
    val photoUrl: String = "",
    val photoBase64: String = "",
    // Voice notes live on Cloudinary now: audioUrl is the stored form.
    // audioBase64 is legacy-only (old messages) and is never written by
    // new sends; playback prefers audioUrl and falls back to base64.
    val audioUrl: String = "",
    val audioBase64: String = "",
    val durationSec: Long = 0L,
    val participantUids: List<String> = emptyList(),
    val seenBy: List<String> = emptyList(),
    // Set only when this message forwards a post/video/reel into chat;
    // rules re-check that content's allowShare + visibility on create.
    val sharedContentType: String = "",
    val sharedContentId: String = "",
    // Chat reactions pill: uid -> one allowed emoji. Rules allow a
    // participant to change only their own key (see ChatReactionLogic).
    val reactions: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:com.google.firebase.firestore.Exclude val hasPendingWrites: Boolean = false
) {
    /** True when this voice note can actually play (URL or legacy base64). */
    @get:com.google.firebase.firestore.Exclude
    val hasPlayableVoice: Boolean
        get() = audioUrl.isNotBlank() || audioBase64.isNotBlank()
}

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

/**
 * A ringing call is only real for a short window. The caller side times
 * out at ~45s, but if the caller app dies (or a modified client never
 * ends it) the doc stays "ringing" forever: without an age check it
 * resurfaces as a full-screen incoming call on every app open, and a
 * flood of such ghost docs can fill the newest-calls window so a real
 * new call never shows. 90s gives slow networks room while killing
 * ghosts. Rules enforce the same window server-side for accept/ICE.
 * Null createdAt (pending server timestamp estimate) counts as fresh.
 */
object CallFreshness {
    const val RINGING_TTL_MS: Long = 90_000L

    fun isFreshRinging(call: CallSession, nowMs: Long): Boolean {
        if (call.status != "ringing") return false
        val createdMs = call.createdAt?.toDate()?.time ?: return true
        // Small future skew (device clock behind server) is still fresh.
        return createdMs >= nowMs - RINGING_TTL_MS
    }

    fun isStaleRinging(call: CallSession, nowMs: Long): Boolean =
        call.status == "ringing" && !isFreshRinging(call, nowMs)
}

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
    // Real event behind the notification (message/comment/friendship id);
    // with type+senderId it forms the one canonical notification dedup key
    // shared by FCM, the realtime listener and the in-app stream.
    val eventId: String = "",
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
    val allowShare: Boolean = true,
    // Server-search word prefixes; public docs only (ContentSearchTokens).
    val searchTokens: List<String> = emptyList(),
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
    val videoAuthorId: String = "",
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
    val allowShare: Boolean = true,
    // Server-search word prefixes; public docs only (ContentSearchTokens).
    val searchTokens: List<String> = emptyList(),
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
    val reelAuthorId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)



/**
 * Handle + profile-search key logic, shared by the repository and unit
 * tests. The canonical handleLower keeps the leading '@' (e.g. "@abdul_1")
 * so Firestore rules can check handleLower == handle.lower() directly and
 * the handles/{handleLower} claim doc id is the same string.
 */
object ProfileSearchKeys {
    private val handlePattern = Regex("^@[a-zA-Z0-9_.\\-]{1,31}$")
    private val handleLowerPattern = Regex("^@[a-z0-9_.\\-]{1,31}$")

    /** Normalizes user input to "@name" form, or null when invalid. */
    fun normalizeHandle(raw: String): String? {
        val trimmed = raw.trim()
        val withAt = if (trimmed.startsWith("@")) trimmed else "@$trimmed"
        return withAt.takeIf { handlePattern.matches(it) }
    }

    fun handleLower(handle: String): String = handle.trim().lowercase()

    fun isValidHandleLower(value: String): Boolean = handleLowerPattern.matches(value)

    /**
     * Fake-official lock: identity keys are normalized (lowercase,
     * leetspeak folded, separators/digits stripped) before matching,
     * so @tj_chatt1, @TJ.Official, "TJ CHATT Official \u2713" and
     * friends cannot pose as TJ CHATT / support / admin. Firestore
     * rules mirror this on create and on identity change only, so an
     * existing owner's unchanged name/handle is never broken.
     */
    private fun identityKey(raw: String): String =
        raw.lowercase().trimEnd { it.isDigit() }
            .replace('0', 'o').replace('1', 'i').replace('3', 'e')
            .replace('4', 'a').replace('5', 's').replace('7', 't')
            .filter { it.isLetter() }

    private val reservedIdentityKeys = setOf(
        "admin", "support", "official", "moderator", "system", "help",
        "helpdesk", "verified", "staff", "team", "tjchatt", "tjchat",
        "tjapp", "tjworld", "torjanan", "tjteam", "tjstaff",
        "tjofficial", "tjsupport", "tjadmin", "tjhelp", "tjhelpdesk",
        "officialtj", "supporttj", "admintj", "tjchatofficial",
        "officialtjchat", "tjchatsupport", "supporttjchat",
        "tjchatadmin", "admintjchat", "officialsupport",
        "supportofficial", "officialteam", "supportteam", "adminteam",
        "helpdeskteam", "verifiedofficial", "officialverified"
    )

    private fun isReservedKey(key: String): Boolean {
        if (key in reservedIdentityKeys) return true
        val authority = listOf(
            "official", "support", "admin", "helpdesk", "moderator", "verified"
        )
        val brand = listOf("tjchatt", "tjchat", "torjanan")
        return brand.any { key.contains(it) } &&
            authority.any { key.contains(it) }
    }

    fun isReservedHandle(handle: String): Boolean =
        isReservedKey(identityKey(handle.removePrefix("@")))

    fun isReservedDisplayName(displayName: String): Boolean =
        displayName.any { it in "\u2713\u2714\u2611\u2705" } ||
            isReservedKey(identityKey(displayName))

    fun nameLower(displayName: String): String = displayName.trim().lowercase()

    /** Prefix range start for a handle search typed with or without '@'. */
    fun handleQueryPrefix(rawQuery: String): String? {
        val q = rawQuery.trim().lowercase().removePrefix("@")
        if (q.isEmpty() || q.length > 31) return null
        if (!q.all { it.isLetterOrDigit() || it in "_.-" }) return null
        return "@$q"
    }

    /** Prefix range start for a display-name search. */
    fun nameQueryPrefix(rawQuery: String): String? {
        val q = rawQuery.trim().lowercase().removePrefix("@")
        return q.takeIf { it.isNotEmpty() && it.length <= 60 }
    }

    /** Firestore prefix-range upper bound: prefix + '\uf8ff'. */
    fun prefixUpperBound(prefix: String): String = prefix + "\uf8ff"

    /**
     * Merges server search result lists (handle matches first, then name
     * matches), de-duplicated by userId, capped at [limit].
     */
    fun mergeProfiles(lists: List<List<PublicProfile>>, limit: Int = 50): List<PublicProfile> {
        val seen = HashSet<String>()
        val merged = ArrayList<PublicProfile>()
        for (list in lists) {
            for (profile in list) {
                val uid = profile.userId.ifBlank { profile.id }
                if (uid.isBlank() || !seen.add(uid)) continue
                merged.add(if (profile.userId.isBlank()) profile.copy(userId = uid) else profile)
                if (merged.size >= limit) return merged
            }
        }
        return merged
    }
}

/**
 * Server-side content search tokens for posts/videos/reels.
 *
 * Firestore has no substring search, so each PUBLIC doc carries
 * [tokensFor] word prefixes in `searchTokens` and search runs
 * `visibility == 'public' AND searchTokens array-contains <token>`
 * ordered by createdAt — old public content is found, not just the
 * loaded feed pages. Privacy lock, defence in depth:
 *  - tokens are generated ONLY for visibility == 'public'; friends /
 *    private docs always carry an empty list (rules enforce this too),
 *    so making content private clears its search footprint in the
 *    same write that changes visibility;
 *  - the query itself constrains visibility == 'public', which is
 *    what firestore.rules can prove for a list read;
 *  - results are re-filtered client-side with [matchesQuery] against
 *    the real text, so forged tokens on someone's own public doc
 *    cannot surface content that does not actually match.
 */
object ContentSearchTokens {
    const val MAX_TOKENS = 100
    const val MIN_WORD_CHARS = 2
    const val MAX_PREFIX_CHARS = 10
    const val SEARCH_PAGE_SIZE = 25

    private val wordSplitter = Regex("[^\\p{L}\\p{N}]+")

    /** Lowercase words (letters/digits) of at least [MIN_WORD_CHARS]. */
    fun words(vararg texts: String?): List<String> =
        texts.asSequence()
            .filterNotNull()
            .flatMap { it.lowercase().split(wordSplitter).asSequence() }
            .filter { it.length >= MIN_WORD_CHARS }
            .toList()

    /**
     * Prefix tokens for a doc: every prefix (2..10 chars) of every
     * distinct word, in text order, capped at [MAX_TOKENS]. Author
     * name/handle should be passed first so they survive the cap.
     * Empty unless [visibility] is public.
     */
    fun tokensFor(visibility: String?, vararg texts: String?): List<String> {
        if (ContentVisibility.normalize(visibility) != ContentVisibility.PUBLIC) {
            return emptyList()
        }
        val tokens = LinkedHashSet<String>()
        for (word in words(*texts)) {
            val maxPrefix = minOf(word.length, MAX_PREFIX_CHARS)
            for (len in MIN_WORD_CHARS..maxPrefix) {
                tokens.add(word.substring(0, len))
                if (tokens.size >= MAX_TOKENS) return tokens.toList()
            }
        }
        return tokens.toList()
    }

    /**
     * The single array-contains token for a query: its longest word
     * (most selective), capped at the stored prefix length. Null when
     * the query has no word of [MIN_WORD_CHARS]+ (local filter only).
     */
    fun queryToken(rawQuery: String): String? =
        words(rawQuery).maxByOrNull { it.length }
            ?.take(MAX_PREFIX_CHARS)

    /**
     * Client display lock: har query lafz asal text ke kisi lafz ka
     * PREFIX hona chahiye (content/caption/author naam/handle mein).
     * Sirf substring kaafi nahi — chhupa searchToken wali post
     * "coins" talash mein "bitcoins" ke andar chhup kar nahi aa
     * sakti, aur token mein dala gaya woh lafz jo content mein hai
     * hi nahi, result kabhi nahi dikhayega. Partial talash phir bhi
     * chalti hai: "gul" -> "Gulab". Blank query matches.
     */
    fun matchesQuery(rawQuery: String, vararg texts: String?): Boolean {
        val queryWords = words(rawQuery)
        if (queryWords.isEmpty()) return true
        val haystackWords = words(*texts)
        return queryWords.all { queryWord ->
            haystackWords.any { it.startsWith(queryWord) }
        }
    }

    /**
     * Merge locally-loaded matches with server search results,
     * de-duplicated by id (local copy wins — it is live), newest
     * first so old server hits land in correct chronological place.
     */
    fun <T> mergeResults(
        local: List<T>,
        server: List<T>,
        idOf: (T) -> String,
        createdAtOf: (T) -> Timestamp?
    ): List<T> {
        if (server.isEmpty()) return local
        val byId = LinkedHashMap<String, T>()
        server.forEach { item ->
            val id = idOf(item)
            if (id.isNotBlank()) byId[id] = item
        }
        local.forEach { item ->
            val id = idOf(item)
            if (id.isNotBlank()) byId[id] = item
        }
        return byId.values.sortedWith(
            compareByDescending<T> { createdAtOf(it) ?: Timestamp(0, 0) }
                .thenByDescending { idOf(it) }
        )
    }
}

/** Stories live for 24 hours from creation. */
object StoryExpiry {
    const val STORY_TTL_MS: Long = 24L * 60L * 60L * 1000L

    /** Null createdAt (pending server timestamp estimate) is not expired. */
    fun isExpired(createdAtMs: Long?, nowMs: Long): Boolean =
        createdAtMs != null && createdAtMs < nowMs - STORY_TTL_MS

    fun isExpired(story: Story, nowMs: Long): Boolean =
        isExpired(story.createdAt?.toDate()?.time, nowMs)

    /**
     * Query cutoff for non-own story lists: rules only let a
     * non-author read stories inside the 24h window, and a list
     * query must prove that with createdAt > cutoff. The 5-minute
     * margin keeps the client cutoff ahead of the server's even
     * with small phone clock skew (a story in its last 5 minutes
     * may drop off lists slightly early; direct get still works
     * until the full 24h).
     */
    fun queryCutoff(nowMs: Long): Timestamp =
        Timestamp(java.util.Date(nowMs - STORY_TTL_MS + 5L * 60L * 1000L))
}

/** CDN media URLs stored in photoUrl/avatarUrl must be https and capped. */
object MediaUrls {
    const val MAX_URL_LENGTH = 2048

    fun isValidHttpsUrl(value: String?): Boolean {
        val url = value?.trim().orEmpty()
        return url.length in 9..MAX_URL_LENGTH &&
            url.startsWith("https://") &&
            !url.any { it.isWhitespace() }
    }

    /** Returns the trimmed URL when valid, else null. */
    fun validHttpsUrlOrNull(value: String?): String? =
        value?.trim()?.takeIf { isValidHttpsUrl(it) }
}

/** Pure chat-reaction rules shared by UI, repository and unit tests.
 *  The same allowlist is enforced in firestore.rules, so a modified
 *  client cannot store arbitrary text as a "reaction". */
object ChatReactionLogic {
    val ALLOWED: List<String> = listOf("🌸", "❤️", "😂", "😮", "😢", "👍", "🔥")

    fun isAllowed(reaction: String?): Boolean = reaction in ALLOWED

    /** Tap same emoji removes it; another emoji replaces only own entry. */
    fun toggled(
        reactions: Map<String, String>,
        uid: String,
        reaction: String
    ): Map<String, String> {
        if (uid.isBlank() || !isAllowed(reaction)) return reactions
        return if (reactions[uid] == reaction) reactions - uid
        else reactions + (uid to reaction)
    }

    /** Pill summary: emoji -> count, most-used first, allowlist only. */
    fun summary(reactions: Map<String, String>): List<Pair<String, Int>> =
        reactions.values.filter { isAllowed(it) }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { ALLOWED.indexOf(it.key) })
            .map { it.key to it.value }
}

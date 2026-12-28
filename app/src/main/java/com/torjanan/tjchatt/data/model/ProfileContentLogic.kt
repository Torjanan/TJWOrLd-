package com.torjanan.tjchatt.data.model

/**
 * TikTok-style profile tabs (Videos / Reels / Reposts / Photos first,
 * then the app's own Posts / Saved) plus the pure filtering behind
 * them. Kept Android-free so unit tests can pin the rules.
 *
 * Visibility mirrors firestore.rules (ContentVisibility.canView):
 * public for everyone, friends only for an accepted friend, private
 * only for the author. Unknown/legacy values normalize to public,
 * matching the rules. This filter is the second lock at the UI layer
 * so a merged global-feed copy can never render friends/private
 * content to the wrong viewer.
 */
object ProfileContentLogic {

    /** Tab order on another member's profile. */
    val USER_PROFILE_TABS = listOf("Videos", "Reels", "Most Shared", "Photos", "Posts")

    /** Tab order on the signed-in member's own profile (Saved last). */
    val OWN_PROFILE_TABS = listOf("Videos", "Reels", "Most Shared", "Photos", "Posts", "Favourites")

    fun isVisibleTo(
        visibility: String,
        authorId: String,
        viewerId: String,
        isAcceptedFriend: Boolean = false
    ): Boolean = ContentVisibility.canView(visibility, authorId, viewerId, isAcceptedFriend)

    fun visiblePosts(
        posts: List<Post>,
        viewerId: String,
        isAcceptedFriend: Boolean = false
    ): List<Post> =
        posts.filter { isVisibleTo(it.visibility, it.authorId, viewerId, isAcceptedFriend) }

    fun visibleVideos(
        videos: List<VideoPost>,
        viewerId: String,
        isAcceptedFriend: Boolean = false
    ): List<VideoPost> =
        videos.filter { isVisibleTo(it.visibility, it.authorId, viewerId, isAcceptedFriend) }

    fun visibleReels(
        reels: List<ReelItem>,
        viewerId: String,
        isAcceptedFriend: Boolean = false
    ): List<ReelItem> =
        reels.filter { isVisibleTo(it.visibility, it.authorId, viewerId, isAcceptedFriend) }

    /** Photos tab = posts that actually carry a photo. */
    fun photoPosts(posts: List<Post>): List<Post> =
        posts.filter { it.photoUrl.isNotBlank() || it.photoBase64.isNotBlank() }

    enum class RepostKind { POST, VIDEO, REEL }

    /**
     * One row of the "Most Shared" tab. There is no repost model in
     * the app: sharing writes a private per-user marker under the
     * content (shares/{uid}, list denied by rules), so "what X
     * reposted" is not queryable for anyone. The tab is therefore
     * named honestly for what it shows: the author's own most-shared
     * content, driven by the public sharesCount.
     */
    data class RepostEntry(
        val kind: RepostKind,
        val id: String,
        val title: String,
        val sharesCount: Long,
        val likesCount: Long,
        val commentsCount: Long,
        val thumbnailUrl: String = "",
        val photoUrl: String = "",
        val photoBase64: String = ""
    )

    /** Author's shared content (sharesCount > 0), most-shared first. */
    fun repostEntries(
        posts: List<Post>,
        videos: List<VideoPost>,
        reels: List<ReelItem>
    ): List<RepostEntry> {
        val entries = ArrayList<RepostEntry>()
        posts.filter { it.sharesCount > 0 }.forEach { post ->
            entries += RepostEntry(
                kind = RepostKind.POST,
                id = post.id,
                title = post.content.ifBlank { "TJ CHATT Post" },
                sharesCount = post.sharesCount,
                likesCount = post.likesCount,
                commentsCount = post.commentsCount,
                photoUrl = post.photoUrl,
                photoBase64 = post.photoBase64
            )
        }
        videos.filter { it.sharesCount > 0 }.forEach { video ->
            entries += RepostEntry(
                kind = RepostKind.VIDEO,
                id = video.id,
                title = video.caption.ifBlank { video.description.ifBlank { "TJ CHATT Video" } },
                sharesCount = video.sharesCount,
                likesCount = video.likesCount,
                commentsCount = video.commentsCount,
                thumbnailUrl = video.thumbnailUrl
            )
        }
        reels.filter { it.sharesCount > 0 }.forEach { reel ->
            entries += RepostEntry(
                kind = RepostKind.REEL,
                id = reel.id,
                title = reel.caption.ifBlank { "TJ CHATT Reel" },
                sharesCount = reel.sharesCount,
                likesCount = reel.likesCount,
                commentsCount = reel.commentsCount,
                thumbnailUrl = reel.thumbnailUrl
            )
        }
        return entries.sortedWith(
            compareByDescending<RepostEntry> { it.sharesCount }
                .thenByDescending { it.likesCount }
                .thenBy { it.id }
        )
    }

    /** Profile stats row values from already-visible content only.
     *  Counts are the loaded page (50+ shown by UI when more exist);
     *  likes/shares sum the same visible lists, never private data. */
    data class ProfileStats(
        val posts: Int, val videos: Int, val reels: Int,
        val totalLikes: Long, val totalShares: Long, val totalComments: Long
    )

    fun stats(posts: List<Post>, videos: List<VideoPost>, reels: List<ReelItem>): ProfileStats =
        ProfileStats(
            posts = posts.size, videos = videos.size, reels = reels.size,
            totalLikes = posts.sumOf { it.likesCount.coerceAtLeast(0) } +
                videos.sumOf { it.likesCount.coerceAtLeast(0) } +
                reels.sumOf { it.likesCount.coerceAtLeast(0) },
            totalShares = totalShares(posts, videos, reels),
            totalComments = posts.sumOf { it.commentsCount.coerceAtLeast(0) } +
                videos.sumOf { it.commentsCount.coerceAtLeast(0) } +
                reels.sumOf { it.commentsCount.coerceAtLeast(0) }
        )

    /** Compact stat label: 999, 1.2K, 3.4M (never rounds 999950 to 1000K). */
    fun formatCount(value: Long): String {
        val v = value.coerceAtLeast(0)
        fun one(n: Long, suffix: String): String {
            val whole = n / 10; val tenth = n % 10
            return if (tenth == 0L) "$whole$suffix" else "$whole.$tenth$suffix"
        }
        return when {
            v < 1_000 -> "$v"
            v < 999_950 -> one((v + 50) / 100, "K")
            else -> one((v + 50_000) / 100_000, "M")
        }
    }

    /** Total shares across the author's content, for the tab header. */
    fun totalShares(
        posts: List<Post>,
        videos: List<VideoPost>,
        reels: List<ReelItem>
    ): Long =
        posts.sumOf { it.sharesCount.coerceAtLeast(0) } +
            videos.sumOf { it.sharesCount.coerceAtLeast(0) } +
            reels.sumOf { it.sharesCount.coerceAtLeast(0) }
}

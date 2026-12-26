package com.torjanan.tjchatt.data.model

/**
 * TikTok-style profile tabs (Videos / Reels / Reposts / Photos first,
 * then the app's own Posts / Saved) plus the pure filtering behind
 * them. Kept Android-free so unit tests can pin the rules.
 *
 * Visibility: author queries already ask Firestore for
 * visibility == "public" only; this filter is the second lock at the
 * UI layer. Anything not public is shown only to its own author, so
 * if a future privacy change adds "followers"/"private" values, a
 * profile can never render them to someone else just because a
 * merged global-feed copy slipped in.
 */
object ProfileContentLogic {

    /** Tab order on another member's profile. */
    val USER_PROFILE_TABS = listOf("Videos", "Reels", "Reposts", "Photos", "Posts")

    /** Tab order on the signed-in member's own profile (Saved last). */
    val OWN_PROFILE_TABS = listOf("Videos", "Reels", "Reposts", "Photos", "Posts", "Saved")

    fun isVisibleTo(visibility: String, authorId: String, viewerId: String): Boolean =
        visibility == "public" || (authorId.isNotBlank() && authorId == viewerId)

    fun visiblePosts(posts: List<Post>, viewerId: String): List<Post> =
        posts.filter { isVisibleTo(it.visibility, it.authorId, viewerId) }

    fun visibleVideos(videos: List<VideoPost>, viewerId: String): List<VideoPost> =
        videos.filter { isVisibleTo(it.visibility, it.authorId, viewerId) }

    fun visibleReels(reels: List<ReelItem>, viewerId: String): List<ReelItem> =
        reels.filter { isVisibleTo(it.visibility, it.authorId, viewerId) }

    /** Photos tab = posts that actually carry a photo. */
    fun photoPosts(posts: List<Post>): List<Post> =
        posts.filter { it.photoUrl.isNotBlank() || it.photoBase64.isNotBlank() }

    enum class RepostKind { POST, VIDEO, REEL }

    /**
     * One row of the Reposts tab. There is no repost model in the app:
     * sharing writes a private per-user marker under the content
     * (shares/{uid}, list denied by rules), so "what X reposted" is
     * not queryable for anyone. The honest fallback is the author's
     * own most-shared content, driven by the public sharesCount.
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

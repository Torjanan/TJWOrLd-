package com.torjanan.tjchatt.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.torjanan.tjchatt.core.OperationType
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.core.handleFirestoreError
import com.torjanan.tjchatt.data.model.ContentSearchTokens
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.ReactionPlanner
import com.torjanan.tjchatt.data.model.LikedVideo
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Call
import java.io.IOException
import java.util.Collections
import java.util.UUID

/**
 * Manages public Video Feed items: uploads videos and thumbnails directly to Cloudinary Free
 * using short-lived signatures from the TJ CHATT Cloudflare Worker, tracks progress/cancellation,
 * and syncs VideoPost, likes, comments, shares, and owner deletions in Firestore.
 */
class VideoFeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val socialRepository: SocialRepository,
    private val cloudinaryClient: CloudinaryUploadClient = CloudinaryUploadClient()
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing videos.")
    }

    private suspend fun requireFirebaseIdToken(forceRefresh: Boolean = false): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google before uploading.")
        val token = user.getIdToken(forceRefresh).await()?.token
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Unable to verify Google Sign-In session. Please sign in again.")
        }
        return token
    }

    private suspend fun <T> withRefreshedTokenOn401(
        initialToken: String? = null,
        onTokenResolved: (String) -> Unit = {},
        block: suspend (String) -> T
    ): T {
        val firstToken = initialToken ?: requireFirebaseIdToken(forceRefresh = false)
        onTokenResolved(firstToken)
        return try {
            block(firstToken)
        } catch (err: CloudinaryHttpException) {
            if (err.statusCode != 401) throw err
            val refreshed = requireFirebaseIdToken(forceRefresh = true)
            onTokenResolved(refreshed)
            block(refreshed)
        }
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, path: String, op: OperationType = OperationType.LIST): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    private fun <T> QuerySnapshot.toObjectsSafe(clazz: Class<T>): List<T> =
        documents.mapNotNull { doc ->
            try {
                doc.toObject(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } catch (_: Throwable) {
                null
            }
        }

    /**
     * One video by id from the server — notification taps for videos
     * older than the loaded feed pages. Rules gate visibility.
     */
    suspend fun getVideoById(videoId: String): Result<VideoPost?> {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return Result.success(null)
        val path = "videos/$cleanId"
        return try {
            requireUserId()
            val snap = db.collection("videos").document(cleanId)
                .get(com.google.firebase.firestore.Source.SERVER).await()
            val video = if (snap.exists()) {
                try {
                    snap.toObject(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Throwable) {
                    null
                }?.let { it.copy(id = it.id.ifBlank { snap.id }) }
            } else {
                null
            }
            Result.success(video)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeVideos(uid: String): Flow<PagedPage<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.FEED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.FEED_FIRST) { doc ->
                        try {
                            doc.toObject(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }.let { page ->
                        page.copy(items = page.items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older videos page after [after] (no listener). */
    suspend fun loadOlderVideos(uid: String, after: DocumentSnapshot): Result<PagedPage<VideoPost>> {
        val path = "videos"
        return try {
            val snapshot = db.collection("videos")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.FEED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.FEED_OLDER) { doc ->
                    try {
                        doc.toObject(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } catch (_: Throwable) {
                        null
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * One author's public videos, newest first (profile screen).
     * Server query by authorId — the global feed's first page must not
     * decide what a profile shows. Needs authorId+visibility+createdAt
     * index on videos.
     */
    fun observeAuthorVideos(
        uid: String,
        authorId: String,
        includeFriends: Boolean = false
    ): Flow<List<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.observeAuthorContent(
                collection = "videos",
                authorField = "authorId",
                uid = uid,
                authorId = authorId,
                includeFriends = includeFriends,
                limit = PageSizes.FEED_FIRST.toLong(),
                clazz = VideoPost::class.java,
                idOf = { it.id },
                createdAtOf = { it.createdAt }
            ).logAndRethrow(uid, path)
        )
    }

    suspend fun fetchOlderAuthorVideos(
        uid: String, authorId: String, includeFriends: Boolean,
        afterCreatedAt: com.google.firebase.Timestamp
    ): Result<List<VideoPost>> = try {
        Result.success(db.fetchOlderAuthorContent(
            "videos", "authorId", uid, authorId, includeFriends, afterCreatedAt,
            PageSizes.FEED_OLDER.toLong(), VideoPost::class.java, { it.id }, { it.createdAt }
        ))
    } catch (e: CancellationException) { throw e }
    catch (e: Exception) { Result.failure(e) }

    /** Friends-only videos from accepted friends + own non-public videos. */
    fun observeFriendsFeedVideos(
        uid: String,
        friendIds: Collection<String>
    ): Flow<List<VideoPost>> = db.observeFriendsAndOwnContent(
        collection = "videos",
        authorField = "authorId",
        uid = uid,
        friendIds = friendIds,
        limit = PageSizes.FEED_FIRST.toLong(),
        clazz = VideoPost::class.java,
        idOf = { it.id },
        createdAtOf = { it.createdAt }
    )

    suspend fun fetchOlderFriendsFeedVideos(
        uid: String,
        friendIds: Collection<String>,
        afterCreatedAt: com.google.firebase.Timestamp
    ): List<VideoPost> = db.fetchOlderFriendsAndOwnContent(
        collection = "videos", authorField = "authorId", uid = uid,
        friendIds = friendIds, afterCreatedAt = afterCreatedAt,
        limit = PageSizes.FEED_FIRST.toLong(), clazz = VideoPost::class.java,
        idOf = { it.id }, createdAtOf = { it.createdAt }
    )

    /**
     * Liked videos, most-recently-liked first. First page is
     * the realtime listener (historic 1000 cap); older liked pages
     * load one-shot via [loadOlderLikedVideos] so likes beyond 1000
     * are no longer invisible (and cannot be double-counted).
     */
    fun observeLikedVideos(uid: String): Flow<PagedPage<LikedVideo>> = flow {
        val path = "users/$uid/liked_videos"
        emitAll(
            db.collection("users").document(uid).collection("liked_videos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.LIKED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.LIKED_FIRST) { doc ->
                        try {
                            doc.toObject(LikedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older liked-videos page after [after] (no listener). */
    suspend fun loadOlderLikedVideos(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<LikedVideo>> {
        val path = "users/$uid/liked_videos"
        return try {
            val snapshot = db.collection("users").document(uid).collection("liked_videos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.LIKED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.LIKED_OLDER) { doc ->
                    try {
                        doc.toObject(LikedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } catch (_: Throwable) {
                        null
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Server-side search of PUBLIC videos by word-prefix token,
     * newest first — finds old videos beyond the loaded feed
     * pages. visibility == 'public' is what rules can prove for the
     * list; results are re-filtered against the real text so forged
     * tokens cannot surface non-matching content.
     * Needs visibility+searchTokens+createdAt index.
     */
    suspend fun searchPublicVideos(
        rawQuery: String,
        limit: Int = ContentSearchTokens.SEARCH_PAGE_SIZE
    ): Result<List<VideoPost>> {
        val path = "videos"
        return try {
            requireUserId()
            val token = ContentSearchTokens.queryToken(rawQuery)
                ?: return Result.success(emptyList())
            val snapshot = db.collection("videos")
                .whereEqualTo("visibility", ContentVisibility.PUBLIC)
                .whereArrayContains("searchTokens", token)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, ContentSearchTokens.SEARCH_PAGE_SIZE).toLong())
                .get().await()
            Result.success(
                snapshot.toObjectsSafe(VideoPost::class.java).filter { item ->
                    ContentVisibility.normalize(item.visibility) ==
                        ContentVisibility.PUBLIC &&
                        ContentSearchTokens.matchesQuery(
                            rawQuery, item.authorName, item.authorHandle, item.caption, item.description
                        )
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeVideoComments(uid: String, videoId: String): Flow<PagedPage<VideoComment>> = flow {
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.COMMENTS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.COMMENTS_FIRST) { doc ->
                        try {
                            doc.toObject(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }.let { page ->
                        page.copy(items = page.items.sortedBy { it.createdAt ?: Timestamp(0, 0) })
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older video comments page after [after] (no listener). */
    suspend fun loadOlderVideoComments(
        uid: String,
        videoId: String,
        after: DocumentSnapshot
    ): Result<PagedPage<VideoComment>> {
        val path = "videos/$videoId/comments"
        return try {
            val snapshot = db.collection("videos").document(videoId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.COMMENTS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.COMMENTS_OLDER) { doc ->
                    try {
                        doc.toObject(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } catch (_: Throwable) {
                        null
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun uploadVideo(
        context: Context,
        author: PublicProfile,
        videoUri: Uri,
        metadata: VideoMediaMetadata,
        caption: String,
        description: String,
        customThumbnailBytes: ByteArray? = null,
        hd: Boolean = false,
        onCancelHandle: ((() -> Unit)?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {},
        visibility: String? = null,
        allowShare: Boolean = true
    ): Result<String> {
        val videoId = "vid_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val firestorePath = "videos/$videoId"
        var uploadedThumbPublicId: String? = null
        var uploadedVideoPublicId: String? = null
        var cachedIdToken: String? = null

        return try {
            val uid = requireUserId()
            val trimmedCaption = caption.trim()
            val trimmedDesc = description.trim()
            require(trimmedCaption.length in 1..120) {
                "Caption must be between 1 and 120 characters."
            }
            require(trimmedDesc.length <= 1000) {
                "Description cannot exceed 1000 characters."
            }
            VideoUtils.validateVideoMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                throw IllegalArgumentException(msg)
            }

            if (customThumbnailBytes != null && customThumbnailBytes.size > VideoUtils.MAX_THUMBNAIL_BYTES) {
                throw IllegalArgumentException("Thumbnail exceeds the 2 MB limit.")
            }

            // Identity gate before uploading: rules lock the video to the
            // server profile, never the client fallback profile.
            val serverAuthor = socialRepository.requireServerProfile().getOrThrow()

            val idToken = requireFirebaseIdToken()
            cachedIdToken = idToken

            val activeCalls = Collections.synchronizedSet(mutableSetOf<Call>())
            fun publishActiveCanceller() {
                onCancelHandle {
                    activeCalls.toList().forEach { runCatching { it.cancel() } }
                }
            }

            var thumbnailUrl = ""
            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.05f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Authorizing HD upload..." else "Authorizing upload..."
                )
            )

            val videoAsset = coroutineScope {
                val customThumbDeferred = if (customThumbnailBytes != null && customThumbnailBytes.isNotEmpty()) {
                    async {
                        var registeredThumbCall: Call? = null
                        cloudinaryClient.uploadBytesWithFreshGrant(
                            signGrant = {
                                withRefreshedTokenOn401(
                                    initialToken = cachedIdToken,
                                    onTokenResolved = { cachedIdToken = it }
                                ) { activeToken ->
                                    cloudinaryClient.requestUploadSignature(
                                        firebaseIdToken = activeToken,
                                        videoId = videoId,
                                        resourceType = "image",
                                        fileSizeBytes = customThumbnailBytes.size.toLong()
                                    )
                                }
                            },
                            bytes = customThumbnailBytes,
                            fileName = "thumbnail.jpg",
                            mimeType = "image/jpeg",
                            onCallCreated = { call ->
                                registeredThumbCall?.let { activeCalls.remove(it) }
                                registeredThumbCall = call
                                if (call != null) {
                                    activeCalls.add(call)
                                    publishActiveCanceller()
                                }
                            }
                        )
                    }
                } else {
                    null
                }

                onProgress(
                    VideoUploadState.Uploading(
                        progress = 0.08f,
                        bytesTransferred = 0L,
                        totalBytes = metadata.fileSizeBytes,
                        stageLabel = if (hd) "Uploading HD video..." else "Uploading video..."
                    )
                )
                var registeredVideoCall: Call? = null
                val uploadedVideo = cloudinaryClient.uploadContentUriWithFreshGrant(
                    context = context.applicationContext,
                    signGrant = {
                        withRefreshedTokenOn401(
                            initialToken = cachedIdToken,
                            onTokenResolved = { cachedIdToken = it }
                        ) { activeToken ->
                            cloudinaryClient.requestUploadSignature(
                                firebaseIdToken = activeToken,
                                videoId = videoId,
                                resourceType = "video",
                                fileSizeBytes = metadata.fileSizeBytes
                            )
                        }
                    },
                    contentUri = videoUri,
                    fileName = "video.${metadata.fileExtension}",
                    mimeType = metadata.mimeType,
                    expectedSizeBytes = metadata.fileSizeBytes,
                    onCallCreated = { call ->
                        registeredVideoCall?.let { activeCalls.remove(it) }
                        registeredVideoCall = call
                        if (call != null) {
                            activeCalls.add(call)
                            publishActiveCanceller()
                        }
                    },
                    onProgress = { state ->
                        onProgress(
                            if (hd) state.copy(stageLabel = "Uploading HD video...") else state
                        )
                    }
                )

                val thumbAsset = customThumbDeferred?.await()
                if (thumbAsset != null) {
                    thumbnailUrl = thumbAsset.secureUrl
                    uploadedThumbPublicId = thumbAsset.publicId
                }
                uploadedVideo
            }
            uploadedVideoPublicId = videoAsset.publicId
            onCancelHandle(null)

            if (thumbnailUrl.isBlank()) {
                thumbnailUrl = CloudinaryUploadClient.buildFallbackVideoThumbnailUrl(videoAsset.secureUrl)
            }

            val resolvedDurationMs = if (metadata.durationMs > 0L) {
                metadata.durationMs
            } else {
                (videoAsset.durationSec * 1000.0).toLong().coerceIn(0L, VideoUtils.MAX_VIDEO_DURATION_MS)
            }
            val resolvedFileSize = metadata.fileSizeBytes.coerceIn(1L, VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES)

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.98f,
                    bytesTransferred = resolvedFileSize,
                    totalBytes = resolvedFileSize,
                    stageLabel = "Publishing video..."
                )
            )

            val resolvedVisibility = ContentVisibility.normalize(
                visibility ?: serverAuthor.visibility
            )
            val authorName = serverAuthor.displayName.ifBlank { "TJ User" }.take(60)
            val authorHandle = serverAuthor.handle.ifBlank { "@user" }.take(32)
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName,
                "authorHandle" to authorHandle,
                "caption" to trimmedCaption,
                "description" to trimmedDesc,
                "videoUrl" to videoAsset.secureUrl.take(2048),
                "storagePath" to videoAsset.publicId.take(256),
                "mimeType" to metadata.mimeType.take(64),
                "fileSizeBytes" to resolvedFileSize,
                "durationMs" to resolvedDurationMs,
                "visibility" to resolvedVisibility,
                "allowShare" to allowShare,
                // Public-only search tokens (empty for friends/private).
                "searchTokens" to ContentSearchTokens.tokensFor(
                    resolvedVisibility, authorName, authorHandle,
                    trimmedCaption, trimmedDesc
                ),
                "likesCount" to 0L,
                "reactionCounts" to emptyMap<String, Long>(),
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (serverAuthor.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = serverAuthor.avatarUrl.take(1000)
            }
            if (thumbnailUrl.isNotBlank()) {
                payload["thumbnailUrl"] = thumbnailUrl.take(2048)
            }
            if (!uploadedThumbPublicId.isNullOrBlank()) {
                payload["thumbnailStoragePath"] = uploadedThumbPublicId.take(256)
            }

            val batch = db.batch()
            batch.set(db.collection("videos").document(videoId), payload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "video/$videoId")
            batch.commit().await()
            Result.success(videoId)
        } catch (e: CancellationException) {
            onCancelHandle(null)
            cleanupOrphanCloudinaryAssets(
                idToken = cachedIdToken,
                videoId = videoId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            throw e
        } catch (e: Exception) {
            onCancelHandle(null)
            cleanupOrphanCloudinaryAssets(
                idToken = cachedIdToken,
                videoId = videoId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, firestorePath)
            }
            val friendlyMessage = mapUploadErrorMessage(e)
            Log.e(TAG, "Video upload failed ($videoId): $friendlyMessage", e)
            Result.failure(IllegalStateException(friendlyMessage, e))
        }
    }

    suspend fun reactToVideo(
        item: VideoPost,
        current: HeartReaction?,
        target: HeartReaction?,
        actorName: String
    ): Result<Unit> {
        val itemId = item.id
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "videos/$itemId"
        return try {
            val plan = ReactionPlanner.plan(current, target, item.likesCount, item.reactionCounts)
            if (plan.action == ReactionPlanner.Action.NONE) return Result.success(Unit)
            val itemRef = db.collection("videos").document(itemId)
            val likeRef = db.collection("users").document(uid).collection("liked_videos").document(itemId)
            val batch = db.batch()
            when (plan.action) {
                ReactionPlanner.Action.ADD -> batch.set(
                    likeRef,
                    mapOf(
                        "videoId" to itemId,
                        "reaction" to (target ?: HeartReaction.RED).key,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                ReactionPlanner.Action.SWITCH -> batch.update(
                    likeRef,
                    mapOf(
                        "reaction" to (target ?: HeartReaction.RED).key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                ReactionPlanner.Action.REMOVE -> batch.delete(likeRef)
                ReactionPlanner.Action.NONE -> Unit
            }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (plan.likesDelta != 0L) {
                updates["likesCount"] = FieldValue.increment(plan.likesDelta)
            }
            plan.countDeltas.forEach { (reaction, delta) ->
                updates["reactionCounts.${reaction.key}"] = FieldValue.increment(delta)
            }
            batch.update(itemRef, updates)
            batch.commit().await()

            if (plan.action == ReactionPlanner.Action.ADD && item.authorId != uid && item.authorId.isNotBlank()) {
                socialRepository.sendNotification(
                    recipientId = item.authorId,
                    senderName = actorName,
                    type = "video_like",
                    title = "Video Liked",
                    body = "$actorName reacted ${(target ?: HeartReaction.RED).flowerEmoji} to your video",
                    targetId = itemId,
                    eventId = itemId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addVideoComment(
        video: VideoPost,
        author: PublicProfile,
        text: String
    ): Result<Unit> {
        val commentId = "vcmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "videos/${video.id}/comments/$commentId"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.length in 1..500) { "Comment must be 1 to 500 characters." }
            val serverAuthor = socialRepository.requireServerProfile().getOrThrow()

            val videoRef = db.collection("videos").document(video.id)
            val commentRef = videoRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "videoId" to video.id,
                    "videoVisibility" to ContentVisibility.normalize(video.visibility),
                    "videoAuthorId" to video.authorId,
                    "authorId" to uid,
                    "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                    "authorHandle" to serverAuthor.handle.ifBlank { "@user" }.take(32),
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                videoRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    // Rules tie the +1 to this exact new comment doc.
                    "lastCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_COMMENT, "video/${video.id}/$commentId")
            batch.commit().await()

            if (video.authorId != uid && video.authorId.isNotBlank()) {
                socialRepository.sendNotification(
                    recipientId = video.authorId,
                    senderName = serverAuthor.displayName.ifBlank { "Someone" },
                    type = "video_comment",
                    title = "New Video Comment",
                    body = "${serverAuthor.displayName} commented on your video",
                    targetId = video.id,
                    eventId = commentId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideoComment(
        videoId: String,
        commentId: String,
        currentCommentsCount: Long
    ): Result<Unit> {
        val path = "videos/$videoId/comments/$commentId"
        return try {
            requireUserId()
            val videoRef = db.collection("videos").document(videoId)
            db.runTransaction { tx ->
                val count = tx.get(videoRef).getLong("commentsCount") ?: currentCommentsCount
                tx.delete(videoRef.collection("comments").document(commentId))
                val updates = mutableMapOf<String, Any>(
                    "lastDeletedCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (count > 0L) updates["commentsCount"] = FieldValue.increment(-1)
                tx.update(videoRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementVideoShare(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("videos").document(videoId)
            val shareRef = ref.collection("shares").document(uid)
            db.runTransaction { tx ->
                val contentSnap = tx.get(ref)
                val shareLocked = contentSnap.exists() &&
                    contentSnap.getBoolean("allowShare") == false &&
                    contentSnap.getString("authorId") != uid
                if (!shareLocked && !tx.get(shareRef).exists()) {
                    tx.set(shareRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                    tx.update(ref, mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(video: VideoPost): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            val uid = requireUserId()
            require(video.authorId == uid) { "You can only delete your own videos." }

            if (video.storagePath.startsWith("tj_chatt/videos/$uid/") ||
                video.videoUrl.contains("res.cloudinary.com", ignoreCase = true)
            ) {
                val targetResource = if (video.thumbnailStoragePath.isNotBlank()) "both" else "video"
                withRefreshedTokenOn401 { activeToken ->
                    cloudinaryClient.deleteVideoAssets(
                        firebaseIdToken = activeToken,
                        videoId = video.id,
                        resourceType = targetResource
                    )
                }
            }

            val parentRef = db.collection("videos").document(video.id)
            val parentSnap = parentRef.get().await()
            if (parentSnap.exists() && parentSnap.getBoolean("deleting") != true) {
                parentRef.update(mapOf("deleting" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            for (sub in listOf("comments", "shares")) {
                while (true) {
                    val page = parentRef.collection(sub).limit(200).get().await()
                    if (page.isEmpty) break
                    val batch = db.batch()
                    page.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                    if (page.size() < 200) break
                }
            }
            parentRef.delete().await()
            try {
                db.collection("users").document(uid)
                    .collection("liked_videos").document(video.id)
                    .delete().await()
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
            Result.failure(e)
        }
    }

    private suspend fun cleanupOrphanCloudinaryAssets(
        idToken: String?,
        videoId: String,
        hasVideo: Boolean,
        hasThumbnail: Boolean
    ) {
        if (idToken.isNullOrBlank() || (!hasVideo && !hasThumbnail)) return
        val resourceType = when {
            hasVideo && hasThumbnail -> "both"
            hasVideo -> "video"
            else -> "image"
        }
        withContext(NonCancellable) {
            try {
                withRefreshedTokenOn401(initialToken = idToken) { activeToken ->
                    cloudinaryClient.deleteVideoAssets(
                        firebaseIdToken = activeToken,
                        videoId = videoId,
                        resourceType = resourceType
                    )
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Orphan Cloudinary cleanup skipped ($videoId): ${t.message}")
            }
        }
    }

    private fun mapUploadErrorMessage(error: Exception): String {
        return when {
            error is IOException && error.message?.contains("Canceled", ignoreCase = true) == true ->
                "Upload was cancelled."
            error is IOException ->
                error.message ?: "Network error while uploading video. Please try again."
            else -> error.message ?: "Video upload failed."
        }
    }

    companion object {
        private const val TAG = "VideoFeedRepository"
    }
}

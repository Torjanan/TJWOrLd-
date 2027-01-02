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
import com.torjanan.tjchatt.data.model.LikedReel
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelComment
import com.torjanan.tjchatt.data.model.ReelItem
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
 * Manages TJ CHATT Reels: short-form vertical videos uploaded via the existing Cloudinary
 * signed-upload pipeline, plus real-time likes, comments, shares, notifications, and deletion.
 */
class ReelsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val socialRepository: SocialRepository,
    private val cloudinaryClient: CloudinaryUploadClient = CloudinaryUploadClient()
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Reels.")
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

    /** One reel by id from the server (notification/Explore tap). */
    suspend fun getReelById(reelId: String): Result<ReelItem?> {
        val cleanId = reelId.trim()
        if (cleanId.isBlank()) return Result.success(null)
        val path = "reels/$cleanId"
        return try {
            requireUserId()
            val snap = db.collection("reels").document(cleanId)
                .get(com.google.firebase.firestore.Source.SERVER).await()
            val reel = if (snap.exists()) {
                try {
                    snap.toObject(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Throwable) {
                    null
                }?.let { it.copy(id = it.id.ifBlank { snap.id }) }
            } else {
                null
            }
            Result.success(reel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeReels(uid: String): Flow<PagedPage<ReelItem>> = flow {
        val path = "reels"
        emitAll(
            db.collection("reels")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.FEED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.FEED_FIRST) { doc ->
                        try {
                            doc.toObject(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /** One-shot older reels page after [after] (no listener). */
    suspend fun loadOlderReels(uid: String, after: DocumentSnapshot): Result<PagedPage<ReelItem>> {
        val path = "reels"
        return try {
            val snapshot = db.collection("reels")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.FEED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.FEED_OLDER) { doc ->
                    try {
                        doc.toObject(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
     * One author's public reels, newest first (profile screen).
     * Server query by authorId — the global feed's first page must not
     * decide what a profile shows. Needs authorId+visibility+createdAt
     * index on reels.
     */
    fun observeAuthorReels(
        uid: String,
        authorId: String,
        includeFriends: Boolean = false
    ): Flow<List<ReelItem>> = flow {
        val path = "reels"
        emitAll(
            db.observeAuthorContent(
                collection = "reels",
                authorField = "authorId",
                uid = uid,
                authorId = authorId,
                includeFriends = includeFriends,
                limit = PageSizes.FEED_FIRST.toLong(),
                clazz = ReelItem::class.java,
                idOf = { it.id },
                createdAtOf = { it.createdAt }
            ).logAndRethrow(uid, path)
        )
    }

    suspend fun fetchOlderAuthorReels(
        uid: String, authorId: String, includeFriends: Boolean,
        afterCreatedAt: com.google.firebase.Timestamp
    ): Result<List<ReelItem>> = try {
        Result.success(db.fetchOlderAuthorContent(
            "reels", "authorId", uid, authorId, includeFriends, afterCreatedAt,
            PageSizes.FEED_OLDER.toLong(), ReelItem::class.java, { it.id }, { it.createdAt }
        ))
    } catch (e: CancellationException) { throw e }
    catch (e: Exception) { Result.failure(e) }

    /** Friends-only reels from accepted friends + own non-public reels. */
    fun observeFriendsFeedReels(
        uid: String,
        friendIds: Collection<String>
    ): Flow<List<ReelItem>> = db.observeFriendsAndOwnContent(
        collection = "reels",
        authorField = "authorId",
        uid = uid,
        friendIds = friendIds,
        limit = PageSizes.FEED_FIRST.toLong(),
        clazz = ReelItem::class.java,
        idOf = { it.id },
        createdAtOf = { it.createdAt }
    )

    suspend fun fetchOlderFriendsFeedReels(
        uid: String,
        friendIds: Collection<String>,
        afterCreatedAt: com.google.firebase.Timestamp
    ): List<ReelItem> = db.fetchOlderFriendsAndOwnContent(
        collection = "reels", authorField = "authorId", uid = uid,
        friendIds = friendIds, afterCreatedAt = afterCreatedAt,
        limit = PageSizes.FEED_FIRST.toLong(), clazz = ReelItem::class.java,
        idOf = { it.id }, createdAtOf = { it.createdAt }
    )

    /**
     * Liked reels, most-recently-liked first. First page is
     * the realtime listener (historic 1000 cap); older liked pages
     * load one-shot via [loadOlderLikedReels] so likes beyond 1000
     * are no longer invisible (and cannot be double-counted).
     */
    fun observeLikedReels(uid: String): Flow<PagedPage<LikedReel>> = flow {
        val path = "users/$uid/liked_reels"
        emitAll(
            db.collection("users").document(uid).collection("liked_reels")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.LIKED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.LIKED_FIRST) { doc ->
                        try {
                            doc.toObject(LikedReel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older liked-reels page after [after] (no listener). */
    suspend fun loadOlderLikedReels(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<LikedReel>> {
        val path = "users/$uid/liked_reels"
        return try {
            val snapshot = db.collection("users").document(uid).collection("liked_reels")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.LIKED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.LIKED_OLDER) { doc ->
                    try {
                        doc.toObject(LikedReel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
     * Server-side search of PUBLIC reels by word-prefix token,
     * newest first — finds old reels beyond the loaded feed
     * pages. visibility == 'public' is what rules can prove for the
     * list; results are re-filtered against the real text so forged
     * tokens cannot surface non-matching content.
     * Needs visibility+searchTokens+createdAt index.
     */
    suspend fun searchPublicReels(
        rawQuery: String,
        limit: Int = ContentSearchTokens.SEARCH_PAGE_SIZE
    ): Result<List<ReelItem>> {
        val path = "reels"
        return try {
            requireUserId()
            val token = ContentSearchTokens.queryToken(rawQuery)
                ?: return Result.success(emptyList())
            val snapshot = db.collection("reels")
                .whereEqualTo("visibility", ContentVisibility.PUBLIC)
                .whereArrayContains("searchTokens", token)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, ContentSearchTokens.SEARCH_PAGE_SIZE).toLong())
                .get().await()
            Result.success(
                snapshot.toObjectsSafe(ReelItem::class.java).filter { item ->
                    ContentVisibility.normalize(item.visibility) ==
                        ContentVisibility.PUBLIC &&
                        ContentSearchTokens.matchesQuery(
                            rawQuery, item.authorName, item.authorHandle, item.caption, item.musicTitle, item.musicArtist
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

    fun observeReelComments(uid: String, reelId: String): Flow<PagedPage<ReelComment>> = flow {
        val path = "reels/$reelId/comments"
        emitAll(
            db.collection("reels").document(reelId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.COMMENTS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.COMMENTS_FIRST) { doc ->
                        try {
                            doc.toObject(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /** One-shot older reel comments page after [after] (no listener). */
    suspend fun loadOlderReelComments(
        uid: String,
        reelId: String,
        after: DocumentSnapshot
    ): Result<PagedPage<ReelComment>> {
        val path = "reels/$reelId/comments"
        return try {
            val snapshot = db.collection("reels").document(reelId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.COMMENTS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.COMMENTS_OLDER) { doc ->
                    try {
                        doc.toObject(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun uploadReel(
        context: Context,
        author: PublicProfile,
        videoUri: Uri,
        metadata: VideoMediaMetadata,
        caption: String,
        musicTitle: String = "",
        musicArtist: String = "",
        customThumbnailBytes: ByteArray? = null,
        hd: Boolean = false,
        onCancelHandle: ((() -> Unit)?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {},
        visibility: String? = null,
        allowShare: Boolean = true
    ): Result<String> {
        val reelId = "reel_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val firestorePath = "reels/$reelId"
        var uploadedThumbPublicId: String? = null
        var uploadedVideoPublicId: String? = null
        var cachedIdToken: String? = null

        return try {
            val uid = requireUserId()
            val trimmedCaption = caption.trim()
            val trimmedMusicTitle = musicTitle.trim()
            val trimmedMusicArtist = musicArtist.trim()
            require(trimmedCaption.length in 1..150) {
                "Caption must be between 1 and 150 characters."
            }
            require(trimmedMusicTitle.length <= 80) {
                "Music title cannot exceed 80 characters."
            }
            require(trimmedMusicArtist.length <= 60) {
                "Music artist cannot exceed 60 characters."
            }
            VideoUtils.validateReelMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                throw IllegalArgumentException(msg)
            }

            if (customThumbnailBytes != null && customThumbnailBytes.size > VideoUtils.MAX_THUMBNAIL_BYTES) {
                throw IllegalArgumentException("Thumbnail exceeds the 2 MB limit.")
            }

            // Identity gate before uploading: rules lock the Reel to the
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
                    stageLabel = if (hd) "Authorizing HD Reel..." else "Authorizing Reel upload..."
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
                                        videoId = reelId,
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
                        stageLabel = if (hd) "Uploading HD Reel..." else "Uploading Reel..."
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
                                videoId = reelId,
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
                            if (hd) state.copy(stageLabel = "Uploading HD Reel...") else state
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
                (videoAsset.durationSec * 1000.0).toLong().coerceIn(0L, VideoUtils.MAX_REEL_DURATION_MS)
            }
            if (resolvedDurationMs > VideoUtils.MAX_REEL_DURATION_MS) {
                throw IllegalArgumentException("Reels must be 3 minutes or shorter.")
            }
            val resolvedFileSize = metadata.fileSizeBytes.coerceIn(1L, VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES)

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.98f,
                    bytesTransferred = resolvedFileSize,
                    totalBytes = resolvedFileSize,
                    stageLabel = "Publishing Reel..."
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
                    trimmedCaption, trimmedMusicTitle, trimmedMusicArtist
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
            if (trimmedMusicTitle.isNotBlank()) {
                payload["musicTitle"] = trimmedMusicTitle
            }
            if (trimmedMusicArtist.isNotBlank()) {
                payload["musicArtist"] = trimmedMusicArtist
            }
            if (thumbnailUrl.isNotBlank()) {
                payload["thumbnailUrl"] = thumbnailUrl.take(2048)
            }
            if (!uploadedThumbPublicId.isNullOrBlank()) {
                payload["thumbnailStoragePath"] = uploadedThumbPublicId.take(256)
            }

            val batch = db.batch()
            batch.set(db.collection("reels").document(reelId), payload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "reel/$reelId")
            batch.commit().await()
            Result.success(reelId)
        } catch (e: CancellationException) {
            onCancelHandle(null)
            cleanupOrphanCloudinaryAssets(
                idToken = cachedIdToken,
                reelId = reelId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            throw e
        } catch (e: Exception) {
            onCancelHandle(null)
            cleanupOrphanCloudinaryAssets(
                idToken = cachedIdToken,
                reelId = reelId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, firestorePath)
            }
            val friendlyMessage = mapUploadErrorMessage(e)
            Log.e(TAG, "Reel upload failed ($reelId): $friendlyMessage", e)
            Result.failure(IllegalStateException(friendlyMessage, e))
        }
    }

    suspend fun reactToReel(
        item: ReelItem,
        current: HeartReaction?,
        target: HeartReaction?,
        actorName: String
    ): Result<Unit> {
        val itemId = item.id
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/$itemId"
        return try {
            val plan = ReactionPlanner.plan(current, target, item.likesCount, item.reactionCounts)
            if (plan.action == ReactionPlanner.Action.NONE) return Result.success(Unit)
            val itemRef = db.collection("reels").document(itemId)
            val likeRef = db.collection("users").document(uid).collection("liked_reels").document(itemId)
            val batch = db.batch()
            when (plan.action) {
                ReactionPlanner.Action.ADD -> batch.set(
                    likeRef,
                    mapOf(
                        "reelId" to itemId,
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
                    type = "reel_like",
                    title = "Reel Liked",
                    body = "$actorName reacted ${(target ?: HeartReaction.RED).flowerEmoji} to your Reel",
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

    suspend fun addReelComment(
        reel: ReelItem,
        author: PublicProfile,
        text: String
    ): Result<Unit> {
        val commentId = "rcmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "reels/${reel.id}/comments/$commentId"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.length in 1..500) { "Comment must be 1 to 500 characters." }
            val serverAuthor = socialRepository.requireServerProfile().getOrThrow()

            val reelRef = db.collection("reels").document(reel.id)
            val commentRef = reelRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "reelId" to reel.id,
                    "reelVisibility" to ContentVisibility.normalize(reel.visibility),
                    "reelAuthorId" to reel.authorId,
                    "authorId" to uid,
                    "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                    "authorHandle" to serverAuthor.handle.ifBlank { "@user" }.take(32),
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                reelRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    // Rules tie the +1 to this exact new comment doc.
                    "lastCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_COMMENT, "reel/${reel.id}/$commentId")
            batch.commit().await()

            if (reel.authorId != uid && reel.authorId.isNotBlank()) {
                socialRepository.sendNotification(
                    recipientId = reel.authorId,
                    senderName = serverAuthor.displayName.ifBlank { "Someone" },
                    type = "reel_comment",
                    title = "New Reel Comment",
                    body = "${serverAuthor.displayName} commented on your Reel",
                    targetId = reel.id,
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

    suspend fun deleteReelComment(
        reelId: String,
        commentId: String,
        currentCommentsCount: Long
    ): Result<Unit> {
        val path = "reels/$reelId/comments/$commentId"
        return try {
            requireUserId()
            val reelRef = db.collection("reels").document(reelId)
            db.runTransaction { tx ->
                val count = tx.get(reelRef).getLong("commentsCount") ?: currentCommentsCount
                tx.delete(reelRef.collection("comments").document(commentId))
                val updates = mutableMapOf<String, Any>(
                    "lastDeletedCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (count > 0L) updates["commentsCount"] = FieldValue.increment(-1)
                tx.update(reelRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementReelShare(reelId: String): Result<Unit> {
        val path = "reels/$reelId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reels").document(reelId)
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

    suspend fun deleteReel(reel: ReelItem): Result<Unit> {
        val path = "reels/${reel.id}"
        return try {
            val uid = requireUserId()
            require(reel.authorId == uid) { "You can only delete your own Reels." }

            if (reel.storagePath.startsWith("tj_chatt/videos/$uid/") ||
                reel.videoUrl.contains("res.cloudinary.com", ignoreCase = true)
            ) {
                val targetResource = if (reel.thumbnailStoragePath.isNotBlank()) "both" else "video"
                withRefreshedTokenOn401 { activeToken ->
                    cloudinaryClient.deleteVideoAssets(
                        firebaseIdToken = activeToken,
                        videoId = reel.id,
                        resourceType = targetResource
                    )
                }
            }

            val parentRef = db.collection("reels").document(reel.id)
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
                    .collection("liked_reels").document(reel.id)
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
        reelId: String,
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
                        videoId = reelId,
                        resourceType = resourceType
                    )
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Orphan Cloudinary cleanup skipped ($reelId): ${t.message}")
            }
        }
    }

    private fun mapUploadErrorMessage(error: Exception): String {
        return when {
            error is IOException && error.message?.contains("Canceled", ignoreCase = true) == true ->
                "Reel upload was cancelled."
            error is IOException ->
                error.message ?: "Network error while uploading Reel. Please try again."
            else -> error.message ?: "Reel upload failed."
        }
    }

    companion object {
        private const val TAG = "ReelsRepository"

        fun formatMusicLabel(reel: ReelItem): String {
            val title = reel.musicTitle.trim()
            val artist = reel.musicArtist.trim()
            val creator = reel.authorName.trim().ifBlank { "TJ Creator" }
            return when {
                title.isNotBlank() && artist.isNotBlank() -> "$title — $artist"
                title.isNotBlank() -> "$title • $creator"
                else -> "Original Audio • $creator"
            }
        }
    }
}

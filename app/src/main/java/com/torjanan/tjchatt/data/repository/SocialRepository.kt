package com.torjanan.tjchatt.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.torjanan.tjchatt.core.OperationType
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.core.handleFirestoreError
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.ReactionPlanner
import com.torjanan.tjchatt.data.model.LikedPost
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.Story
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.UUID

/**
 * Handles all social graph, profile, feed, story, friendship, notification,
 * and private settings operations against the named Firestore database.
 */
class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val cloudinaryClient: CloudinaryUploadClient = CloudinaryUploadClient()
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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

    companion object {
        fun buildDefaultProfile(user: FirebaseUser): PublicProfile =
            buildDefaultProfile(
                uid = user.uid,
                displayName = user.displayName,
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )

        fun buildDefaultProfile(
            uid: String,
            displayName: String?,
            email: String?,
            photoUrl: String?
        ): PublicProfile {
            val rawEmailPrefix = email?.substringBefore("@")?.trim().orEmpty()
            val cleanHandlePrefix = rawEmailPrefix
                .lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank {
                    displayName?.lowercase()?.replace(Regex("[^a-z0-9]"), "").orEmpty()
                }
                .take(18)
                .ifBlank { "tjuser" }
            val resolvedName = (
                displayName?.takeIf { it.isNotBlank() }
                    ?: rawEmailPrefix.takeIf { it.isNotBlank() }
                    ?: "TJ User"
                ).take(60)
            val resolvedHandle = "@${cleanHandlePrefix}_${uid.take(4)}".take(32)
            return PublicProfile(
                userId = uid,
                displayName = resolvedName,
                handle = resolvedHandle,
                bio = "Connect • Chat • Share on TJ CHATT",
                avatarUrl = photoUrl?.take(1000).orEmpty()
            )
        }
    }

    suspend fun ensureUserProfileInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val publicPath = "public_profiles/$uid"
        return try {
            val publicRef = db.collection("public_profiles").document(uid)
            val existingPublic = withTimeoutOrNull(5000L) {
                try {
                    publicRef.get(Source.SERVER).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    try {
                        publicRef.get().await()
                    } catch (e2: CancellationException) {
                        throw e2
                    } catch (_: Exception) {
                        null
                    }
                }
            } ?: try {
                publicRef.get(Source.CACHE).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            val defaults = buildDefaultProfile(user)

            if (existingPublic == null || !existingPublic.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to defaults.displayName,
                    "handle" to defaults.handle,
                    "bio" to defaults.bio,
                    "visibility" to "public",
                    "verifiedBadge" to false,
                    "onlineStatus" to "online",
                    "friendsCount" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (defaults.avatarUrl.isNotBlank()) {
                    payload["avatarUrl"] = defaults.avatarUrl
                }
                try {
                    withTimeoutOrNull(6000L) {
                        publicRef.set(payload).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fallback if doc actually existed on server while cache was stale
                    withTimeoutOrNull(4000L) {
                        publicRef.update(
                            mapOf(
                                "onlineStatus" to "online",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else {
                val updates = mutableMapOf<String, Any>(
                    "onlineStatus" to "online",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val existingName = existingPublic.getString("displayName").orEmpty()
                val existingHandle = existingPublic.getString("handle").orEmpty()
                if ((existingName.isBlank() || existingName == "TJ User") && defaults.displayName != "TJ User") {
                    updates["displayName"] = defaults.displayName
                }
                if ((existingHandle.isBlank() || existingHandle.startsWith("@tj_")) && !defaults.handle.startsWith("@tjuser_")) {
                    updates["handle"] = defaults.handle
                }
                if (existingPublic.getString("avatarUrl").isNullOrBlank() && defaults.avatarUrl.isNotBlank()) {
                    updates["avatarUrl"] = defaults.avatarUrl
                }
                withTimeoutOrNull(4000L) {
                    try {
                        publicRef.update(updates).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            }

            val privateRef = db.collection("users").document(uid).collection("private").document("account")
            val existingPrivate = withTimeoutOrNull(4000L) {
                try {
                    privateRef.get().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            if (existingPrivate == null || !existingPrivate.exists()) {
                val privatePayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "darkMode" to false,
                    "notificationsEnabled" to true,
                    "language" to "English",
                    "blockedUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.email?.takeIf { it.isNotBlank() }?.let { email ->
                    privatePayload["email"] = email.take(256)
                }
                withTimeoutOrNull(4000L) {
                    try {
                        privateRef.set(privatePayload).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, publicPath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<PublicProfile?> = flow {
        val path = "public_profiles/$uid"
        emitAll(
            db.collection("public_profiles").document(uid)
                .snapshots()
                .map { snapshot ->
                    try {
                        snapshot.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { p -> p.copy(userId = p.userId.ifBlank { snapshot.id }) }
                    } catch (_: Throwable) {
                        null
                    }
                }
                .logAndRethrow(uid, path, OperationType.GET)
        )
    }

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(PublicProfile::class.java)
                        .mapNotNull { p ->
                            val resolvedUid = p.userId.ifBlank { p.id }
                            if (resolvedUid.isBlank()) null else p.copy(userId = resolvedUid)
                        }
                        .distinctBy { it.userId }
                        .sortedBy { it.displayName.lowercase() }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun refreshPublicProfiles(): Result<List<PublicProfile>> {
        val path = "public_profiles"
        return try {
            val currentUser = auth.currentUser
            currentUser?.let { ensureUserProfileInitialized(it) }
            val query = db.collection("public_profiles").whereEqualTo("visibility", "public")
            val snap = withTimeoutOrNull(6000L) {
                try {
                    query.get(Source.SERVER).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    query.get().await()
                }
            } ?: query.get().await()
            val list = snap.toObjectsSafe(PublicProfile::class.java)
                .mapNotNull { p ->
                    val resolvedUid = p.userId.ifBlank { p.id }
                    if (resolvedUid.isBlank()) null else p.copy(userId = resolvedUid)
                }
                .distinctBy { it.userId }
                .sortedBy { it.displayName.lowercase() }
            if (currentUser != null && list.none { it.userId == currentUser.uid }) {
                ensureUserProfileInitialized(currentUser)
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarBase64: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            require(displayName.trim().length in 1..60) { "Name must be 1 to 60 characters." }
            val formattedHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
            require(formattedHandle.length in 2..32) { "Handle must be 2 to 32 characters." }
            require(bio.trim().length <= 220) { "Bio cannot exceed 220 characters." }

            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim(),
                "handle" to formattedHandle,
                "bio" to bio.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarBase64.isNullOrBlank()) {
                require(avatarBase64.length <= 160_000) { "Selected photo is too large." }
                updates["avatarBase64"] = avatarBase64
            }
            db.collection("public_profiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "public_profiles/$uid"
        return try {
            db.collection("public_profiles").document(uid)
                .update(
                    mapOf(
                        "onlineStatus" to if (online) "online" else "offline",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }


    fun observeFeedPosts(uid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(Post::class.java)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    fun observeLikedPostIds(uid: String): Flow<Map<String, HeartReaction>> = flow {
        val path = "users/$uid/liked_posts"
        emitAll(
            db.collection("users").document(uid).collection("liked_posts")
                .limit(500)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(LikedPost::class.java)
                        .mapNotNull { liked ->
                            val id = liked.postId.ifBlank { liked.id }
                            if (id.isBlank()) null else id to HeartReaction.fromKey(liked.reaction)
                        }
                        .toMap()
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun createPost(
        author: PublicProfile,
        content: String,
        photoBase64: String?
    ): Result<Unit> {
        val docId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "posts/$docId"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim()
            require(trimmed.isNotEmpty() || !photoBase64.isNullOrBlank()) {
                "Write something or attach a photo to post."
            }
            require(trimmed.length <= 2000) { "Post cannot exceed 2000 characters." }

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "TJ User" }.take(60),
                "authorHandle" to author.handle.ifBlank { "@user" }.take(32),
                "content" to trimmed,
                "visibility" to "public",
                "likesCount" to 0L,
                "reactionCounts" to emptyMap<String, Long>(),
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (author.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = author.avatarUrl.take(1000)
            }
            if (!photoBase64.isNullOrBlank()) {
                require(photoBase64.length <= 160_000) { "Image is too large." }
                payload["photoBase64"] = photoBase64
            }
            db.collection("posts").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactToPost(
        item: Post,
        current: HeartReaction?,
        target: HeartReaction?,
        actorName: String
    ): Result<Unit> {
        val itemId = item.id
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "posts/$itemId"
        return try {
            val plan = ReactionPlanner.plan(current, target, item.likesCount, item.reactionCounts)
            if (plan.action == ReactionPlanner.Action.NONE) return Result.success(Unit)
            val itemRef = db.collection("posts").document(itemId)
            val likeRef = db.collection("users").document(uid).collection("liked_posts").document(itemId)
            val batch = db.batch()
            when (plan.action) {
                ReactionPlanner.Action.ADD -> batch.set(
                    likeRef,
                    mapOf(
                        "postId" to itemId,
                        "reaction" to target!!.key,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                ReactionPlanner.Action.SWITCH -> batch.update(
                    likeRef,
                    mapOf(
                        "reaction" to target!!.key,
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
                sendNotification(
                    recipientId = item.authorId,
                    senderName = actorName,
                    type = "like",
                    title = "New Like",
                    body = "$actorName reacted ${target!!.emoji} to your post",
                    targetId = itemId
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

    suspend fun incrementPostShare(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeComments(uid: String, postId: String): Flow<List<PostComment>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(PostComment::class.java)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun addComment(
        post: Post,
        author: PublicProfile,
        text: String
    ): Result<Unit> {
        val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "posts/${post.id}/comments/$commentId"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.length in 1..500) { "Comment must be 1 to 500 characters." }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "postVisibility" to "public",
                    "authorId" to uid,
                    "authorName" to author.displayName.ifBlank { "TJ User" }.take(60),
                    "authorHandle" to author.handle.ifBlank { "@user" }.take(32),
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            if (post.authorId != uid && post.authorId.isNotBlank()) {
                sendNotification(
                    recipientId = post.authorId,
                    senderName = author.displayName.ifBlank { "Someone" },
                    type = "comment",
                    title = "New Comment",
                    body = "${author.displayName} commented: ${trimmed.take(80)}",
                    targetId = post.id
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

    fun observeStories(uid: String): Flow<List<Story>> = flow {
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(Story::class.java)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun createStory(
        author: PublicProfile,
        caption: String,
        backgroundHex: String,
        photoBase64: String?
    ): Result<Unit> {
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "stories/$storyId"
        return try {
            val uid = requireUserId()
            val trimmed = caption.trim()
            require(trimmed.isNotEmpty() || !photoBase64.isNullOrBlank()) {
                "Add text or a photo to share your story."
            }
            require(trimmed.length <= 300) { "Story caption cannot exceed 300 characters." }

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "TJ User" }.take(60),
                "caption" to trimmed,
                "backgroundHex" to backgroundHex.take(7),
                "visibility" to "public",
                "viewersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (author.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = author.avatarUrl.take(1000)
            }
            if (!photoBase64.isNullOrBlank()) {
                require(photoBase64.length <= 160_000) { "Story image is too large." }
                payload["photoBase64"] = photoBase64
            }
            db.collection("stories").document(storyId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVideoStory(
        context: Context,
        author: PublicProfile,
        caption: String,
        backgroundHex: String,
        videoUri: Uri,
        metadata: VideoMediaMetadata,
        hd: Boolean = false,
        onCancelHandle: ((() -> Unit)?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {}
    ): Result<String> {
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "stories/$storyId"
        var uploadedThumbPublicId: String? = null
        var uploadedVideoPublicId: String? = null
        var cachedIdToken: String? = null

        return try {
            val uid = requireUserId()
            val trimmed = caption.trim()
            require(trimmed.length <= 300) { "Story caption cannot exceed 300 characters." }
            VideoUtils.validateStoryVideoMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                throw IllegalArgumentException(msg)
            }

            val idToken = requireFirebaseIdToken()
            cachedIdToken = idToken

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.05f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Authorizing HD Story..." else "Authorizing Story upload..."
                )
            )
            val videoGrant = withRefreshedTokenOn401(
                initialToken = cachedIdToken,
                onTokenResolved = { cachedIdToken = it }
            ) { activeToken ->
                cloudinaryClient.requestUploadSignature(
                    firebaseIdToken = activeToken,
                    videoId = storyId,
                    resourceType = "video",
                    fileSizeBytes = metadata.fileSizeBytes
                )
            }

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.08f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Uploading HD Story video..." else "Uploading Story video..."
                )
            )
            val videoAsset = cloudinaryClient.uploadContentUri(
                context = context.applicationContext,
                grant = videoGrant,
                contentUri = videoUri,
                fileName = "video.${metadata.fileExtension}",
                mimeType = metadata.mimeType,
                expectedSizeBytes = metadata.fileSizeBytes,
                onCallCreated = { call -> onCancelHandle(call?.let { { it.cancel() } }) },
                onProgress = { state ->
                    onProgress(
                        if (hd) state.copy(stageLabel = "Uploading HD Story video...") else state
                    )
                }
            )
            uploadedVideoPublicId = videoAsset.publicId
            onCancelHandle(null)

            val thumbnailUrl = CloudinaryUploadClient.buildFallbackVideoThumbnailUrl(videoAsset.secureUrl)

            val resolvedDurationMs = if (metadata.durationMs > 0L) {
                metadata.durationMs
            } else {
                (videoAsset.durationSec * 1000.0).toLong().coerceIn(0L, VideoUtils.MAX_STORY_DURATION_MS)
            }
            if (resolvedDurationMs > VideoUtils.MAX_STORY_DURATION_MS) {
                throw IllegalArgumentException("Story videos must be 3 minutes or shorter.")
            }
            val resolvedFileSize = metadata.fileSizeBytes.coerceIn(1L, VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES)

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.98f,
                    bytesTransferred = resolvedFileSize,
                    totalBytes = resolvedFileSize,
                    stageLabel = "Publishing Story..."
                )
            )

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "TJ User" }.take(60),
                "caption" to trimmed,
                "backgroundHex" to backgroundHex.take(7),
                "videoUrl" to videoAsset.secureUrl.take(2048),
                "storagePath" to videoAsset.publicId.take(256),
                "mimeType" to metadata.mimeType.take(64),
                "fileSizeBytes" to resolvedFileSize,
                "durationMs" to resolvedDurationMs,
                "visibility" to "public",
                "viewersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (author.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = author.avatarUrl.take(1000)
            }
            if (thumbnailUrl.isNotBlank()) {
                payload["thumbnailUrl"] = thumbnailUrl.take(2048)
            }
            if (!uploadedThumbPublicId.isNullOrBlank()) {
                payload["thumbnailStoragePath"] = uploadedThumbPublicId.take(256)
            }

            db.collection("stories").document(storyId).set(payload).await()
            Result.success(storyId)
        } catch (e: CancellationException) {
            onCancelHandle(null)
            cleanupOrphanStoryAssets(
                idToken = cachedIdToken,
                storyId = storyId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            throw e
        } catch (e: Exception) {
            onCancelHandle(null)
            cleanupOrphanStoryAssets(
                idToken = cachedIdToken,
                storyId = storyId,
                hasVideo = uploadedVideoPublicId != null,
                hasThumbnail = uploadedThumbPublicId != null
            )
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, path)
            }
            val friendlyMessage = when {
                e is IOException && e.message?.contains("Canceled", ignoreCase = true) == true ->
                    "Story upload was cancelled."
                e is IOException ->
                    e.message ?: "Network error while uploading Story video. Please try again."
                else -> e.message ?: "Story video upload failed."
            }
            Log.e("SocialRepository", "Story video upload failed ($storyId): $friendlyMessage", e)
            Result.failure(IllegalStateException(friendlyMessage, e))
        }
    }

    suspend fun deleteStory(story: Story): Result<Unit> {
        val path = "stories/${story.id}"
        return try {
            val uid = requireUserId()
            require(story.authorId == uid) { "You can only delete your own Story." }

            if (story.videoUrl.isNotBlank() && (
                    story.storagePath.startsWith("tj_chatt/videos/$uid/") ||
                        story.videoUrl.contains("res.cloudinary.com", ignoreCase = true)
                    )
            ) {
                val targetResource = if (story.thumbnailStoragePath.isNotBlank()) "both" else "video"
                withRefreshedTokenOn401 { activeToken ->
                    cloudinaryClient.deleteVideoAssets(
                        firebaseIdToken = activeToken,
                        videoId = story.id,
                        resourceType = targetResource
                    )
                }
            }

            db.collection("stories").document(story.id).delete().await()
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

    private suspend fun cleanupOrphanStoryAssets(
        idToken: String?,
        storyId: String,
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
                        videoId = storyId,
                        resourceType = resourceType
                    )
                }
            } catch (t: Throwable) {
                Log.w("SocialRepository", "Orphan Story Cloudinary cleanup skipped ($storyId): ${t.message}")
            }
        }
    }

    suspend fun markStoryViewed(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId)
                .update("viewersCount", FieldValue.increment(1))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFriendships(uid: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                .limit(500)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(Friendship::class.java)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun sendFriendRequest(
        me: PublicProfile,
        target: PublicProfile
    ): Result<Unit> {
        val pair = listOf(me.userId, target.userId).sorted()
        val friendshipId = "${pair[0]}_${pair[1]}"
        val path = "friendships/$friendshipId"
        return try {
            val uid = requireUserId()
            require(uid == me.userId && target.userId != uid) { "Invalid friend target." }
            db.collection("friendships").document(friendshipId).set(
                mapOf(
                    "participantUids" to pair,
                    "requesterId" to uid,
                    "requesterName" to me.displayName.ifBlank { "TJ User" }.take(60),
                    "requesterHandle" to me.handle.ifBlank { "@user" }.take(32),
                    "recipientId" to target.userId,
                    "recipientName" to target.displayName.ifBlank { "TJ User" }.take(60),
                    "recipientHandle" to target.handle.ifBlank { "@user" }.take(32),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendNotification(
                recipientId = target.userId,
                senderName = me.displayName.ifBlank { "TJ User" },
                type = "friend_request",
                title = "Friend Request",
                body = "${me.displayName} sent you a friend request",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(friendship: Friendship, myName: String): Result<Unit> {
        val path = "friendships/${friendship.id}"
        return try {
            val uid = requireUserId()
            require(friendship.recipientId == uid) { "Only recipient can accept request." }
            db.collection("friendships").document(friendship.id).update(
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                recipientId = friendship.requesterId,
                senderName = myName,
                type = "friend_accepted",
                title = "Request Accepted",
                body = "$myName accepted your friend request",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(AppNotification::class.java)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun markAllNotificationsRead(uid: String, unreadIds: List<String>): Result<Unit> {
        val path = "users/$uid/notifications"
        return try {
            requireUserId()
            if (unreadIds.isEmpty()) return Result.success(Unit)
            // Per-document updates, not one atomic batch: a single legacy
            // notification that fails validation must not block the rest
            // (that left the badge stuck at 1 forever).
            var lastFailure: Exception? = null
            unreadIds.take(100).forEach { notifId ->
                try {
                    db.collection("users").document(uid).collection("notifications")
                        .document(notifId)
                        .update(mapOf("read" to true)).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastFailure = e
                }
            }
            if (lastFailure != null && unreadIds.size == 1) Result.failure(lastFailure!!)
            else Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        recipientId: String,
        senderName: String,
        type: String,
        title: String,
        body: String,
        targetId: String = ""
    ): Result<Unit> {
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$recipientId/notifications/$notifId"
        return try {
            val uid = requireUserId()
            if (recipientId == uid) return Result.success(Unit)
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "TJ User" }.take(60),
                "type" to type,
                "title" to title.take(100),
                "body" to body.take(240),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (targetId.isNotBlank()) {
                payload["targetId"] = targetId.take(128)
            }
            db.collection("users").document(recipientId)
                .collection("notifications").document(notifId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePrivateAccount(uid: String): Flow<PrivateAccount?> = flow {
        val path = "users/$uid/private/account"
        emitAll(
            db.collection("users").document(uid).collection("private").document("account")
                .snapshots()
                .map { snapshot ->
                    try {
                        snapshot.toObject(PrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } catch (_: Throwable) {
                        null
                    }
                }
                .logAndRethrow(uid, path, OperationType.GET)
        )
    }

    suspend fun updatePrivateSettings(
        darkMode: Boolean? = null,
        notificationsEnabled: Boolean? = null,
        language: String? = null,
        blockedUserIds: List<String>? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/account"
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            darkMode?.let { updates["darkMode"] = it }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            language?.let { updates["language"] = it.take(32) }
            blockedUserIds?.let { updates["blockedUserIds"] = it.take(200) }
            db.collection("users").document(uid).collection("private").document("account")
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerFcmToken(
        token: String,
        appVersion: String
    ): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length < 10) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = fcmTokenDocId(cleanToken)
        val path = "users/$uid/fcm_tokens/$docId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "token" to cleanToken.take(512),
                "platform" to "android",
                "appVersion" to appVersion.take(32),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("fcm_tokens").document(docId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unregisterFcmToken(uid: String, token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (uid.isBlank() || cleanToken.length < 10) return Result.success(Unit)
        if (auth.currentUser?.uid != uid) return Result.success(Unit)
        val docId = fcmTokenDocId(cleanToken)
        val path = "users/$uid/fcm_tokens/$docId"
        return try {
            db.collection("users").document(uid)
                .collection("fcm_tokens").document(docId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

internal fun fcmTokenDocId(token: String): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(token.trim().toByteArray(Charsets.UTF_8))
    return "tok_" + digest.joinToString("") { "%02x".format(it) }.take(32)
}

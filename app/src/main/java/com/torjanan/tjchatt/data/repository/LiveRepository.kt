package com.torjanan.tjchatt.data.repository

import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.LegacyMediaAction
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.core.OperationType
import com.torjanan.tjchatt.core.handleFirestoreError
import com.torjanan.tjchatt.data.model.ContentSearchTokens
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.FollowRecord
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.LiveComment
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.data.model.LiveGiftOption
import com.torjanan.tjchatt.data.model.LiveGuestRequest
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.LiveViewer
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.live.LiveWorkerClient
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Manages TikTok-style LIVE broadcasts, real-time room comments, gifts,
 * co-host guest requests, moderation controls, follows, notifications, and safety reports.
 */
enum class LiveJoinResult { JOINED, HOST, ENDED, KICKED, FULL }

class LiveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val socialRepository: SocialRepository = SocialRepository(db, auth),
    private val liveWorkerClient: LiveWorkerClient = LiveWorkerClient()
) {
    /**
     * Server-confirmed own profile for identity-locked LIVE creates
     * (stream, comment, viewer, guest request, replay post). The client
     * fallback profile must never be used for those writes.
     */
    suspend fun requireServerProfile(): Result<PublicProfile> =
        socialRepository.requireServerProfile()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before using LIVE.")

    /**
     * Ghost LIVE: host app died without ending the stream, so the
     * heartbeat stopped. Other people's ghosts are hidden from feeds
     * and cannot be joined; the host's own ghost stays visible so the
     * host can re-enter and resume the same room (heartbeat restarts).
     */
    private fun LiveStream.isGhostFor(viewerUid: String): Boolean =
        hostId != viewerUid && LiveModerationUtils.isGhostLive(
            hostHeartbeatMs = hostHeartbeatAt?.toDate()?.time,
            updatedMs = updatedAt?.toDate()?.time,
            createdMs = createdAt?.toDate()?.time,
            nowMs = System.currentTimeMillis()
        )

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
     * Currently-live public streams only: status is filtered on the
     * SERVER, so ended streams never eat the limit(50) window and hide
     * a live stream. Needs visibility+status+createdAt index.
     */
    fun observePublicLiveStreams(uid: String): Flow<List<LiveStream>> = flow {
        val path = "live_streams"
        emitAll(
            db.collection("live_streams")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", "live")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(LiveStream::class.java)
                        .filter { !it.isGhostFor(uid) }
                        .sortedWith(
                            compareByDescending<LiveStream> { it.viewerCount }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logAndRethrow(uid, path)
        )
    }

    /**
     * Recent ended public streams (replays), queried separately from the
     * live list. Same visibility+status+createdAt index.
     */
    fun observeEndedLiveStreams(uid: String): Flow<List<LiveStream>> = flow {
        val path = "live_streams"
        emitAll(
            db.collection("live_streams")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", "ended")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(8)
                .snapshots()
                .map { snapshot -> snapshot.toObjectsSafe(LiveStream::class.java) }
                .logAndRethrow(uid, path)
        )
    }

    /**
     * One host's public streams, newest first (profile screen: active
     * LIVE badge + recent streams). Server query by hostId instead of
     * filtering the global live list. Needs hostId+visibility+createdAt
     * index.
     */
    fun observeAuthorLiveStreams(
        uid: String,
        hostId: String,
        includeFriends: Boolean = false
    ): Flow<List<LiveStream>> = flow {
        val path = "live_streams"
        emitAll(
            db.observeAuthorContent(
                collection = "live_streams",
                authorField = "hostId",
                uid = uid,
                authorId = hostId,
                includeFriends = includeFriends,
                limit = 50,
                clazz = LiveStream::class.java,
                idOf = { it.id },
                createdAtOf = { it.createdAt }
            ).logAndRethrow(uid, path)
        )
    }

    /**
     * Currently-live friends-only streams from accepted friends + own
     * non-public live streams. Merged over the public live list by the
     * ViewModel; query constraints prove the rules read lock.
     */
    fun observeFriendsLiveStreams(
        uid: String,
        friendIds: Collection<String>
    ): Flow<List<LiveStream>> = db.observeFriendsAndOwnContent(
        collection = "live_streams",
        authorField = "hostId",
        uid = uid,
        friendIds = friendIds,
        limit = 50,
        clazz = LiveStream::class.java,
        idOf = { it.id },
        createdAtOf = { it.createdAt },
        statusEquals = "live"
    ).map { streams -> streams.filter { !it.isGhostFor(uid) } }

    fun observeLiveStream(uid: String, streamId: String): Flow<LiveStream?> = flow {
        val path = "live_streams/$streamId"
        emitAll(
            db.collection("live_streams").document(streamId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, path, OperationType.GET)
        )
    }

    fun observeLiveComments(uid: String, streamId: String): Flow<List<LiveComment>> = flow {
        val path = "live_streams/$streamId/comments"
        emitAll(
            db.collection("live_streams").document(streamId)
                .collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(LiveComment::class.java)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    fun observeGuestRequests(uid: String, streamId: String): Flow<List<LiveGuestRequest>> = flow {
        val path = "live_streams/$streamId/guest_requests"
        // Guest requests hold WebRTC SDP and are readable only by the host
        // or the requester (firestore.rules), so query both roles for this
        // user and merge: the host sees every request, a guest sees only
        // their own, and other viewers see none.
        val requests = db.collection("live_streams").document(streamId)
            .collection("guest_requests")
        val asHost = requests.whereEqualTo("hostId", uid).limit(50).snapshots()
            .map { it.toObjectsSafe(LiveGuestRequest::class.java) }
        val asRequester = requests.whereEqualTo("requesterId", uid).limit(50).snapshots()
            .map { it.toObjectsSafe(LiveGuestRequest::class.java) }
        emitAll(
            combine(asHost, asRequester) { hostRequests, ownRequests ->
                (hostRequests + ownRequests)
                    .distinctBy { it.id.ifBlank { it.requesterId } }
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }.logAndRethrow(uid, path)
        )
    }

    fun observeLiveViewers(uid: String, streamId: String): Flow<List<LiveViewer>> = flow {
        val path = "live_streams/$streamId/viewers"
        emitAll(
            db.collection("live_streams").document(streamId)
                .collection("viewers")
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(LiveViewer::class.java)
                        .sortedByDescending { it.joinedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, path)
        )
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .limit(500)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(FollowRecord::class.java)
                        .map { it.followingId }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun startLiveStream(
        host: PublicProfile,
        title: String,
        category: String,
        coverUrl: String?,
        filterPreset: LiveFilterPreset,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        slowModeSeconds: Int,
        bannedWordsEnabled: Boolean,
        bannedWords: List<String>,
        visibility: String? = null,
        allowShare: Boolean = true
    ): Result<String> {
        val streamId = "live_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "live_streams/$streamId"
        return try {
            val uid = requireUserId()
            // Identity gate: rules lock host name/handle/avatar to the
            // server profile, never the client fallback profile.
            val serverHost = socialRepository.requireServerProfile().getOrThrow()
            val cleanTitle = title.trim().ifBlank { "${serverHost.displayName.ifBlank { "TJ Creator" }} LIVE" }.take(100)
            val cleanCategory = category.trim().ifBlank { "Chat" }.take(32)
            val hostName = serverHost.displayName.ifBlank { "TJ User" }.take(60)
            val hostHandle = serverHost.handle.ifBlank { "@user" }.take(32)

            val payload = mutableMapOf<String, Any>(
                "hostId" to uid,
                "hostName" to hostName,
                "hostHandle" to hostHandle,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "filterPreset" to filterPreset.id,
                "cameraEnabled" to cameraEnabled,
                "micEnabled" to micEnabled,
                "visibility" to ContentVisibility.normalize(
                    visibility ?: serverHost.visibility
                ),
                "allowShare" to allowShare,
                "status" to "live",
                "viewerCount" to 0L,
                "peakViewerCount" to 0L,
                "likesCount" to 0L,
                "giftsCount" to 0L,
                "giftsCoins" to 0L,
                "slowModeSeconds" to slowModeSeconds.coerceIn(0, 60),
                "bannedWordsEnabled" to bannedWordsEnabled,
                "bannedWords" to bannedWords.take(50),
                "pinnedCommentId" to "",
                "pinnedCommentText" to "",
                "pinnedCommentAuthor" to "",
                "mutedUserIds" to emptyList<String>(),
                "kickedUserIds" to emptyList<String>(),
                "activeGuestIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "hostHeartbeatAt" to FieldValue.serverTimestamp()
            )
            if (serverHost.avatarUrl.isNotBlank()) {
                payload["hostAvatarUrl"] = serverHost.avatarUrl.take(1000)
            }
            if (!coverUrl.isNullOrBlank()) {
                require(ImageUtils.isCloudinaryImageUrl(coverUrl)) {
                    "Cover photo upload theek nahi hua. Dobara try karo."
                }
                payload["coverUrl"] = coverUrl.trim()
            }

            // One host, one LIVE: active_live/{uid} claim in the same
            // transaction. A stale claim whose stream already ended (or
            // vanished) may be replaced; a live one blocks a second
            // stream + notification spam.
            val streamRef = db.collection("live_streams").document(streamId)
            val claimRef = db.collection("active_live").document(uid)
            db.runTransaction { tx ->
                val claim = tx.get(claimRef)
                var ghostRef: com.google.firebase.firestore.DocumentReference? = null
                if (claim.exists()) {
                    val existingId = claim.getString("streamId").orEmpty()
                    if (existingId.isNotBlank() && existingId != streamId) {
                        val existingRef =
                            db.collection("live_streams").document(existingId)
                        val existing = tx.get(existingRef)
                        if (existing.exists() &&
                            existing.getString("status") == "live" &&
                            existing.getString("hostId") == uid
                        ) {
                            // Ghost LIVE (host app died, heartbeat
                            // stopped): end the stale room in this
                            // same transaction so it never blocks a
                            // fresh LIVE. A fresh heartbeat still
                            // blocks a second LIVE (one host, one
                            // LIVE + notification spam lock).
                            val ghost = LiveModerationUtils.isGhostLive(
                                hostHeartbeatMs = existing
                                    .getTimestamp("hostHeartbeatAt")
                                    ?.toDate()?.time,
                                updatedMs = existing
                                    .getTimestamp("updatedAt")
                                    ?.toDate()?.time,
                                createdMs = existing
                                    .getTimestamp("createdAt")
                                    ?.toDate()?.time,
                                nowMs = System.currentTimeMillis()
                            )
                            if (!ghost) {
                                throw IllegalStateException(
                                    "Aap ki ek LIVE pehle se chal rahi hai. Pehle use khatam karo."
                                )
                            }
                            ghostRef = existingRef
                        }
                    }
                }
                // LIVE spam lock: stream create + rate marker in the
                // same transaction (rules: 5 LIVE starts/hour), so
                // start/end loops cannot spam live_started notices.
                RateLimitMarker.addToTransaction(
                    db, tx, uid, RateLimitMarker.BUCKET_LIVE, streamId
                )
                ghostRef?.let { ref ->
                    tx.update(
                        ref,
                        mapOf(
                            "status" to "ended",
                            "viewerCount" to 0L,
                            "endedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(streamRef, payload)
                tx.set(
                    claimRef,
                    mapOf(
                        "streamId" to streamId,
                        "hostId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            // Welcome system message
            val sysId = "sys_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            runCatching {
                db.collection("live_streams").document(streamId)
                    .collection("comments").document(sysId)
                    .set(
                        mapOf(
                            "streamId" to streamId,
                            "streamVisibility" to ContentVisibility.normalize(
                                visibility ?: serverHost.visibility
                            ),
                            "streamHostId" to uid,
                            "authorId" to uid,
                            "authorName" to hostName,
                            "authorHandle" to hostHandle,
                            "text" to "Welcome to the LIVE room! Keep chat friendly.",
                            "commentType" to "system",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            // Notify followers & accepted friends in the background (best-effort)
            notifyFollowersAndFriendsOfLive(
                hostId = uid,
                hostName = hostName,
                streamId = streamId,
                streamTitle = cleanTitle,
                visibility = ContentVisibility.normalize(
                    visibility ?: serverHost.visibility
                )
            )
            Result.success(streamId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun notifyFollowersAndFriendsOfLive(
        hostId: String,
        hostName: String,
        streamId: String,
        streamTitle: String,
        visibility: String = ContentVisibility.PUBLIC
    ) {
        // Private LIVE notifies nobody; friends LIVE only accepted
        // friends (rules reject a live_started notification to anyone
        // who may not watch, so followers are not even attempted).
        if (visibility == ContentVisibility.PRIVATE) return
        try {
            val recipientIds = LinkedHashSet<String>()
            if (visibility == ContentVisibility.PUBLIC) {
                val followersSnap = db.collection("follows")
                    .whereEqualTo("followingId", hostId)
                    .limit(100)
                    .get()
                    .await()
                followersSnap.toObjectsSafe(FollowRecord::class.java)
                    .mapNotNull { it.followerId.takeIf(String::isNotBlank) }
                    .forEach { if (it != hostId) recipientIds.add(it) }
            }

            val friendsSnap = db.collection("friendships")
                .whereArrayContains("participantUids", hostId)
                .limit(100)
                .get()
                .await()
            friendsSnap.toObjectsSafe(Friendship::class.java)
                .filter { it.status == "accepted" }
                .forEach { f ->
                    val other = f.participantUids.firstOrNull { it != hostId }
                    if (!other.isNullOrBlank()) recipientIds.add(other)
                }

            val targets = recipientIds.take(40)
            if (targets.isEmpty()) return

            val batch = db.batch()
            targets.forEach { recipientId ->
                val notifId = "n_live_started_$streamId"
                val ref = db.collection("users").document(recipientId)
                    .collection("notifications").document(notifId)
                batch.set(
                    ref,
                    mapOf(
                        "recipientId" to recipientId,
                        "senderId" to hostId,
                        "senderName" to hostName.take(60),
                        "type" to "live_started",
                        "title" to "$hostName is LIVE now".take(100),
                        "body" to streamTitle.take(240),
                        "targetId" to streamId,
                        "eventId" to streamId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                // Resurrection lock: sender marker in same batch.
                NotificationMark.addToBatch(
                    db, batch, hostId, recipientId, notifId,
                    "live_started", streamId
                )
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    /**
     * Host liveness beat. Called every
     * [LiveModerationUtils.HOST_HEARTBEAT_INTERVAL_MS] while the host
     * is in the room; rules only let the host move this timestamp and
     * only to server time, so nobody can fake a live host.
     */
    suspend fun hostHeartbeat(streamId: String) {
        runCatching {
            requireUserId()
            db.collection("live_streams").document(streamId).update(
                mapOf(
                    "hostHeartbeatAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun endLiveStream(streamId: String): Result<Unit> {
        val path = "live_streams/$streamId"
        return try {
            val uid = requireUserId()
            withContext(NonCancellable) {
                val batch = db.batch()
                batch.update(
                    db.collection("live_streams").document(streamId),
                    mapOf(
                        "status" to "ended",
                        "viewerCount" to 0L,
                        "endedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(db.collection("active_live").document(uid))
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHostMediaControls(
        streamId: String,
        cameraEnabled: Boolean? = null,
        micEnabled: Boolean? = null,
        filterPreset: LiveFilterPreset? = null
    ): Result<Unit> {
        val path = "live_streams/$streamId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            cameraEnabled?.let { updates["cameraEnabled"] = it }
            micEnabled?.let { updates["micEnabled"] = it }
            filterPreset?.let { updates["filterPreset"] = it.id }
            db.collection("live_streams").document(streamId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinAsViewer(
        streamId: String,
        viewer: PublicProfile
    ): Result<LiveJoinResult> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "live_streams/$streamId/viewers/$uid"
        return try {
            val serverViewer = socialRepository.requireServerProfile().getOrThrow()
            val streamRef = db.collection("live_streams").document(streamId)
            val viewerRef = streamRef.collection("viewers").document(uid)
            val joinResult = db.runTransaction { tx ->
                val streamSnap = tx.get(streamRef)
                if (!streamSnap.exists() || streamSnap.getString("status") != "live") {
                    return@runTransaction LiveJoinResult.ENDED
                }
                val hostId = streamSnap.getString("hostId").orEmpty()
                val kicked = (streamSnap.get("kickedUserIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                if (uid in kicked && uid != hostId) return@runTransaction LiveJoinResult.KICKED
                // Ghost LIVE: host is gone (heartbeat stopped), so a
                // viewer must not join a dead room. The host rejoining
                // resumes the same room and restarts the heartbeat.
                if (uid != hostId && LiveModerationUtils.isGhostLive(
                        hostHeartbeatMs = streamSnap
                            .getTimestamp("hostHeartbeatAt")?.toDate()?.time,
                        updatedMs = streamSnap
                            .getTimestamp("updatedAt")?.toDate()?.time,
                        createdMs = streamSnap
                            .getTimestamp("createdAt")?.toDate()?.time,
                        nowMs = System.currentTimeMillis()
                    )
                ) {
                    return@runTransaction LiveJoinResult.ENDED
                }

                val viewerSnap = tx.get(viewerRef)
                // 100-viewer cap at join too: a new viewer beyond the cap
                // gets no viewer doc and does not inflate viewerCount past
                // 100 (the Worker rechecks the same cap at subscribe and
                // counts actual subscribed sessions). Already-joined
                // viewers and the host are unaffected.
                val currentCount = streamSnap.getLong("viewerCount") ?: 0L
                if (uid != hostId && !viewerSnap.exists() && currentCount >= MAX_LIVE_VIEWERS) {
                    return@runTransaction LiveJoinResult.FULL
                }
                val viewerPayload = mutableMapOf<String, Any>(
                    "streamId" to streamId,
                    "streamVisibility" to ContentVisibility.normalize(
                        streamSnap.getString("visibility")
                    ),
                    "streamHostId" to hostId,
                    "userId" to uid,
                    "displayName" to serverViewer.displayName.ifBlank { "TJ Viewer" }.take(60),
                    "handle" to serverViewer.handle.ifBlank { "@viewer" }.take(32),
                    "joinedAt" to (viewerSnap.getTimestamp("joinedAt") ?: FieldValue.serverTimestamp()),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
                if (serverViewer.avatarUrl.isNotBlank()) {
                    viewerPayload["avatarUrl"] = serverViewer.avatarUrl.take(1000)
                }
                tx.set(viewerRef, viewerPayload)

                if (uid == hostId) {
                    // Host resume: fresh heartbeat in the same
                    // transaction, so viewers see the room alive again.
                    tx.update(
                        streamRef,
                        mapOf(
                            "hostHeartbeatAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (uid != hostId && !viewerSnap.exists()) {
                    val currentPeak = streamSnap.getLong("peakViewerCount") ?: 0L
                    val nextCount = currentCount + 1L
                    val nextPeak = maxOf(currentPeak, nextCount)
                    tx.update(
                        streamRef,
                        mapOf(
                            "viewerCount" to nextCount,
                            "peakViewerCount" to nextPeak,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (uid == hostId) LiveJoinResult.HOST else LiveJoinResult.JOINED
            }.await()
            Result.success(joinResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveAsViewer(streamId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "live_streams/$streamId/viewers/$uid"
        return try {
            withContext(NonCancellable) {
                val streamRef = db.collection("live_streams").document(streamId)
                val viewerRef = streamRef.collection("viewers").document(uid)
                db.runTransaction { tx ->
                    val streamSnap = tx.get(streamRef)
                    val viewerSnap = tx.get(viewerRef)
                    if (viewerSnap.exists()) {
                        tx.delete(viewerRef)
                    }
                    if (streamSnap.exists() &&
                        streamSnap.getString("status") == "live" &&
                        viewerSnap.exists()
                    ) {
                        val hostId = streamSnap.getString("hostId").orEmpty()
                        val currentCount = streamSnap.getLong("viewerCount") ?: 0L
                        if (uid != hostId && currentCount > 0L) {
                            tx.update(
                                streamRef,
                                mapOf(
                                    "viewerCount" to (currentCount - 1L).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    null
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveComment(
        stream: LiveStream,
        author: PublicProfile,
        rawText: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == stream.hostId) {
            return Result.failure(IllegalStateException("Apni LIVE par khud ko gift nahi bhej sakte."))
        }
        val streamId = stream.id
        val commentId = "lc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "live_streams/$streamId/comments/$commentId"
        return try {
            val text = rawText.trim()
            require(text.isNotEmpty()) { "Enter a comment first." }
            require(text.length <= 300) { "Comment cannot exceed 300 characters." }
            if (uid != stream.hostId) {
                require(uid !in stream.kickedUserIds) { "You were removed from this LIVE room." }
                require(uid !in stream.mutedUserIds) { "You are muted by the host." }
                if (stream.bannedWordsEnabled && LiveModerationUtils.containsBannedWord(text, stream.bannedWords)) {
                    throw IllegalArgumentException("Your comment contains a word blocked by host moderation.")
                }
            }
            val serverAuthor = socialRepository.requireServerProfile().getOrThrow()
            val payload = mutableMapOf<String, Any>(
                "streamId" to streamId,
                "streamVisibility" to ContentVisibility.normalize(stream.visibility),
                "streamHostId" to stream.hostId,
                "authorId" to uid,
                "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                "authorHandle" to serverAuthor.handle.ifBlank { "@user" }.take(32),
                "text" to text,
                "commentType" to "chat",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (serverAuthor.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = serverAuthor.avatarUrl.take(1000)
            }
            val streamRef = db.collection("live_streams").document(streamId)
            if (uid == stream.hostId) {
                streamRef.collection("comments").document(commentId)
                    .set(payload).await()
            } else {
                // Slow-mode / rate marker in the same batch: rules
                // check the previous marker time against the stream's
                // slowModeSeconds (min 2s), so a modified client
                // cannot flood past host moderation.
                val batch = db.batch()
                batch.set(
                    streamRef.collection("comment_marks").document(uid),
                    mapOf(
                        "userId" to uid,
                        "lastCommentAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(streamRef.collection("comments").document(commentId), payload)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveLikesBatch(streamId: String, count: Int): Result<Unit> {
        val path = "live_streams/$streamId"
        val safeCount = count.coerceIn(1, 25).toLong()
        return try {
            val uid = requireUserId()
            val streamRef = db.collection("live_streams").document(streamId)
            // Per-user like marker: rules tie the likesCount delta to the
            // marker's own count delta in the same batch, so likes are
            // attributable per user instead of an anonymous counter bump.
            val markerRef = streamRef.collection("like_marks").document(uid)
            val batch = db.batch()
            batch.set(
                markerRef,
                mapOf(
                    "userId" to uid,
                    "count" to FieldValue.increment(safeCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
            batch.update(
                streamRef,
                mapOf(
                    "likesCount" to FieldValue.increment(safeCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveGift(
        stream: LiveStream,
        sender: PublicProfile,
        gift: LiveGiftOption
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == stream.hostId) {
            return Result.failure(IllegalStateException("Apni LIVE par khud ko gift nahi bhej sakte."))
        }
        val streamId = stream.id
        val commentId = "lg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "live_streams/$streamId"
        return try {
            // Server profile identity (like comments): a stale client
            // profile after a name/handle change must not fail gifts.
            val serverSender = socialRepository.requireServerProfile().getOrThrow()
            // Gift wallet debit lock: rules only accept a gift when the
            // sender wallet drops by exactly gift.coins in the same
            // batch. Balance can never be credited by the client, so
            // with no coins the gift honestly fails here instead of
            // forging gift counters.
            val walletRef = db.collection("users").document(uid)
                .collection("wallet").document("main")
            val walletSnap = walletRef.get().await()
            val balance = walletSnap.getLong("balance") ?: 0L
            if (!walletSnap.exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "balance" to 0L,
                        "lastGiftCommentId" to "",
                        "lastGiftStreamId" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (balance < gift.coins.toLong()) {
                return Result.failure(
                    IllegalStateException(
                        "Coins balance kam hai ($balance). Gift coins earning system ke baad chalega."
                    )
                )
            }
            val streamRef = db.collection("live_streams").document(streamId)
            val commentRef = streamRef.collection("comments").document(commentId)
            val batch = db.batch()
            if (uid != stream.hostId) {
                batch.set(
                    streamRef.collection("comment_marks").document(uid),
                    mapOf(
                        "userId" to uid,
                        "lastCommentAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                streamRef,
                mapOf(
                    "giftsCount" to FieldValue.increment(1L),
                    "giftsCoins" to FieldValue.increment(gift.coins.toLong()),
                    // Rules tie the gift counters to this exact new gift
                    // comment (its giftCoins must equal the coins delta).
                    "lastGiftCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val commentPayload = mutableMapOf<String, Any>(
                "streamId" to streamId,
                "streamVisibility" to ContentVisibility.normalize(stream.visibility),
                "streamHostId" to stream.hostId,
                "authorId" to uid,
                "authorName" to serverSender.displayName.ifBlank { "TJ Fan" }.take(60),
                "authorHandle" to serverSender.handle.ifBlank { "@fan" }.take(32),
                "text" to "Sent a TJ gift",
                "commentType" to "gift",
                "giftId" to gift.id,
                "giftName" to gift.name.take(40),
                "giftCoins" to gift.coins,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (serverSender.avatarUrl.isNotBlank()) {
                commentPayload["authorAvatarUrl"] = serverSender.avatarUrl.take(1000)
            }
            batch.set(commentRef, commentPayload)
            batch.update(
                walletRef,
                mapOf(
                    "balance" to FieldValue.increment(-gift.coins.toLong()),
                    "lastGiftCommentId" to commentId,
                    "lastGiftStreamId" to streamId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun getGiftWalletBalance(): Long {
        val uid = auth.currentUser?.uid ?: return 0L
        return try {
            db.collection("users").document(uid)
                .collection("wallet").document("main")
                .get().await().getLong("balance") ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun pinLiveComment(streamId: String, comment: LiveComment?): Result<Unit> {
        val path = "live_streams/$streamId"
        return try {
            requireUserId()
            db.collection("live_streams").document(streamId).update(
                mapOf(
                    "pinnedCommentId" to (comment?.id.orEmpty().take(128)),
                    "pinnedCommentText" to (comment?.text.orEmpty().take(300)),
                    "pinnedCommentAuthor" to (comment?.authorName.orEmpty().take(60)),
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

    suspend fun updateModerationSettings(
        streamId: String,
        slowModeSeconds: Int,
        bannedWordsEnabled: Boolean,
        bannedWords: List<String>
    ): Result<Unit> {
        val path = "live_streams/$streamId"
        return try {
            requireUserId()
            db.collection("live_streams").document(streamId).update(
                mapOf(
                    "slowModeSeconds" to slowModeSeconds.coerceIn(0, 60),
                    "bannedWordsEnabled" to bannedWordsEnabled,
                    "bannedWords" to bannedWords.take(50),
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

    suspend fun toggleMuteViewer(stream: LiveStream, targetUserId: String): Result<Boolean> {
        val path = "live_streams/${stream.id}"
        return try {
            requireUserId()
            val isMutedNow = targetUserId !in stream.mutedUserIds
            val updated = if (isMutedNow) {
                (stream.mutedUserIds + targetUserId).distinct().take(200)
            } else {
                stream.mutedUserIds.filterNot { it == targetUserId }
            }
            db.collection("live_streams").document(stream.id).update(
                mapOf(
                    "mutedUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(isMutedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun kickViewer(stream: LiveStream, targetUserId: String): Result<Unit> {
        val path = "live_streams/${stream.id}"
        return try {
            val hostUid = requireUserId()
            val streamRef = db.collection("live_streams").document(stream.id)
            val viewerRef = streamRef.collection("viewers").document(targetUserId)
            // Transaction on fresh stream state: kicked/guest lists and
            // viewerCount move together. Count decrements only when a
            // viewer doc actually existed (leave later cannot double
            // decrement because the doc is gone).
            db.runTransaction { tx ->
                val snap = tx.get(streamRef)
                val viewerSnap = tx.get(viewerRef)
                val kicked = (snap.get("kickedUserIds") as? List<*>)
                    ?.mapNotNull { it as? String }.orEmpty()
                val guests = (snap.get("activeGuestIds") as? List<*>)
                    ?.mapNotNull { it as? String }.orEmpty()
                val count = snap.getLong("viewerCount") ?: 0L
                val updates = mutableMapOf<String, Any>(
                    "kickedUserIds" to (kicked + targetUserId).distinct().take(200),
                    "activeGuestIds" to guests.filterNot { it == targetUserId },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (viewerSnap.exists() && targetUserId != hostUid && count > 0L) {
                    updates["viewerCount"] = (count - 1L).coerceAtLeast(0L)
                }
                tx.update(streamRef, updates)
                tx.delete(viewerRef)
                null
            }.await()
            // Firestore kick stands first; now ask the Worker to close the
            // kicked viewer's SFU tracks so their video stops immediately
            // (best-effort: the Worker also rechecks kickedUserIds on the
            // viewer's next subscribe/renegotiate and terminates there).
            liveWorkerClient.kickViewerQuietly(stream.id, targetUserId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestToJoinAsGuest(stream: LiveStream, requester: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "live_streams/${stream.id}/guest_requests/$uid"
        return try {
            val docRef = db.collection("live_streams").document(stream.id)
                .collection("guest_requests").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to "pending",
                        "micMuted" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val serverRequester = socialRepository.requireServerProfile().getOrThrow()
                val payload = mutableMapOf<String, Any>(
                    "streamId" to stream.id,
                    "streamVisibility" to ContentVisibility.normalize(stream.visibility),
                    "hostId" to stream.hostId,
                    "requesterId" to uid,
                    "requesterName" to serverRequester.displayName.ifBlank { "TJ Guest" }.take(60),
                    "requesterHandle" to serverRequester.handle.ifBlank { "@guest" }.take(32),
                    "status" to "pending",
                    "micMuted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (serverRequester.avatarUrl.isNotBlank()) {
                    payload["requesterAvatarUrl"] = serverRequester.avatarUrl.take(1000)
                }
                val batch = db.batch()
                batch.set(docRef, payload)
                RateLimitMarker.addToBatch(
                    db, batch, uid, RateLimitMarker.BUCKET_GUEST, "${stream.id}_$uid"
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToGuestRequest(
        stream: LiveStream,
        request: LiveGuestRequest,
        accept: Boolean
    ): Result<Unit> {
        val path = "live_streams/${stream.id}/guest_requests/${request.requesterId}"
        return try {
            val hostId = requireUserId()
            val streamRef = db.collection("live_streams").document(stream.id)
            val reqRef = streamRef.collection("guest_requests").document(request.requesterId)
            // Transaction on fresh guest list: concurrent accepts
            // cannot overwrite each other, and a 7th guest is refused
            // plainly instead of silently dropped with a success note.
            db.runTransaction { tx ->
                val snap = tx.get(streamRef)
                val guests = (snap.get("activeGuestIds") as? List<*>)
                    ?.mapNotNull { it as? String }.orEmpty()
                if (accept && request.requesterId !in guests && guests.size >= 6) {
                    throw IllegalStateException(
                        "Co-host full hain (6). Pehle kisi guest ko hatao."
                    )
                }
                // Resurrection lock read (transactions: reads first):
                // notify only the first co-host accept.
                val cohostNotifId = "n_live_cohost_${stream.id}"
                val cohostMarkExists = accept && tx.get(
                    db.collection("users").document(hostId)
                        .collection("notif_marks")
                        .document(
                            NotificationMark.markId(
                                request.requesterId, cohostNotifId
                            )
                        )
                ).exists()
                val nextGuests = if (accept) {
                    (guests + request.requesterId).distinct().take(6)
                } else {
                    guests.filterNot { it == request.requesterId }
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to if (accept) "accepted" else "declined",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    streamRef,
                    mapOf(
                        "activeGuestIds" to nextGuests,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (accept && !cohostMarkExists) {
                    // A re-accept after remove still works: an existing
                    // marker skips the notification instead of failing
                    // the whole accept transaction.
                    NotificationMark.addToTransaction(
                        db, tx, hostId, request.requesterId, cohostNotifId,
                        "live_cohost", stream.id
                    )
                    tx.set(
                        db.collection("users").document(request.requesterId)
                            .collection("notifications").document(cohostNotifId),
                        mapOf(
                            "recipientId" to request.requesterId,
                            "senderId" to hostId,
                            "senderName" to stream.hostName.take(60),
                            "type" to "live_cohost",
                            "title" to "You're co-hosting LIVE!".take(100),
                            "body" to "${stream.hostName} accepted your guest request".take(240),
                            "targetId" to stream.id,
                            "eventId" to stream.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGuest(stream: LiveStream, guestUserId: String): Result<Unit> {
        val path = "live_streams/${stream.id}/guest_requests/$guestUserId"
        return try {
            requireUserId()
            val streamRef = db.collection("live_streams").document(stream.id)
            val reqRef = streamRef.collection("guest_requests").document(guestUserId)
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "removed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (stream.hostId == auth.currentUser?.uid) {
                batch.update(
                    streamRef,
                    mapOf(
                        "activeGuestIds" to stream.activeGuestIds.filterNot { it == guestUserId },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGuestMic(streamId: String, guestUserId: String, micMuted: Boolean): Result<Unit> {
        val path = "live_streams/$streamId/guest_requests/$guestUserId"
        return try {
            requireUserId()
            db.collection("live_streams").document(streamId)
                .collection("guest_requests").document(guestUserId)
                .update(
                    mapOf(
                        "micMuted" to micMuted,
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

    suspend fun toggleFollowUser(
        currentUser: PublicProfile,
        targetUserId: String,
        targetUserName: String,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetUserId) return Result.success(false)
        val followId = "${uid}_$targetUserId"
        val path = "follows/$followId"
        return try {
            val followRef = db.collection("follows").document(followId)
            if (currentlyFollowing) {
                followRef.delete().await()
            } else {
                // Follow rate limit (60/hour marker) + one deterministic
                // notification, atomically: rules tie the follow create
                // to the rate marker, and the notification to this exact
                // follow doc + sender notif_mark. A re-follow after
                // unfollow finds the old marker and skips the
                // notification instead of failing or spamming again.
                // Blocked either way: rules refuse the follow itself,
                // so a blocked user is never notified.
                val senderName = currentUser.displayName.ifBlank { "TJ User" }.take(60)
                val notifId = "n_follow_$followId"
                db.runTransaction { tx ->
                    val markExists = tx.get(
                        db.collection("users").document(uid)
                            .collection("notif_marks")
                            .document(NotificationMark.markId(targetUserId, notifId))
                    ).exists()
                    RateLimitMarker.addToTransaction(
                        db, tx, uid, RateLimitMarker.BUCKET_FOLLOW, followId
                    )
                    tx.set(
                        followRef,
                        mapOf(
                            "followerId" to uid,
                            "followingId" to targetUserId,
                            "followerName" to senderName,
                            "followingName" to targetUserName.ifBlank { "TJ Creator" }.take(60),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (!markExists) {
                        NotificationMark.addToTransaction(
                            db, tx, uid, targetUserId, notifId, "follow", followId
                        )
                        tx.set(
                            db.collection("users").document(targetUserId)
                                .collection("notifications").document(notifId),
                            mapOf(
                                "recipientId" to targetUserId,
                                "senderId" to uid,
                                "senderName" to senderName,
                                "type" to "follow",
                                "title" to "New Follower",
                                "body" to "$senderName started following you".take(240),
                                "targetId" to uid,
                                "eventId" to followId,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    null
                }.await()
            }
            // No stored following counter is written; counts are derived, never stored on the profile.
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitLiveReport(
        streamId: String,
        reportedUserId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportId = "rep_${streamId.take(80)}_$uid"
        val path = "live_reports/$reportId"
        return try {
            // Roz ki had: wahi report_limits 20/day counter jo content
            // reports use karte hain, usi transaction mein lastReportId
            // is exact report se bandha (rules bhi yahi mangte hain) --
            // content+live mila kar 20/day se zyada report nahi ja sakti.
            val reportRef = db.collection("live_reports").document(reportId)
            val limitRef = db.collection("report_limits").document(uid)
            val day = FeedbackLogic.utcDayKey(System.currentTimeMillis())
            db.runTransaction { tx ->
                if (tx.get(reportRef).exists()) {
                    throw AlreadyReportedException(
                        "Tum ye pehle hi report kar chuke ho. Admin dekh lega."
                    )
                }
                val limitSnap = tx.get(limitRef)
                val sameDay = limitSnap.exists() && limitSnap.getString("day") == day
                val countToday = if (sameDay) (limitSnap.getLong("count") ?: 0L) else 0L
                if (countToday >= ReportLogic.MAX_PER_DAY) {
                    throw ReportLimitException(
                        "Aaj ki ${ReportLogic.MAX_PER_DAY} reports ho gayi hain. Kal phir karna."
                    )
                }
                tx.set(
                    limitRef,
                    mapOf(
                        "userId" to uid,
                        "day" to day,
                        "count" to countToday + 1,
                        "lastReportId" to reportId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    reportRef,
                    mapOf(
                        "reporterId" to uid,
                        "streamId" to streamId.take(128),
                        "reportedUserId" to reportedUserId.take(128),
                        "reason" to reason.trim().ifBlank { "Safety concern" }.take(80),
                        "details" to details.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLiveReplayToFeed(
        stream: LiveStream,
        author: PublicProfile,
        caption: String
    ): Result<String> {
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val postPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            val serverAuthor = socialRepository.requireServerProfile().getOrThrow()
            val summaryText = caption.trim().ifBlank {
                "LIVE Replay: ${stream.title} • ${LiveModerationUtils.formatCompactCount(stream.peakViewerCount)} peak viewers, ${LiveModerationUtils.formatCompactCount(stream.likesCount)} likes"
            }.take(2000)

            val replayVisibility = ContentVisibility.normalize(stream.visibility)
            val replayAuthorName = serverAuthor.displayName.ifBlank { "TJ User" }.take(60)
            val replayAuthorHandle = serverAuthor.handle.ifBlank { "@user" }.take(32)
            val postPayload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to replayAuthorName,
                "authorHandle" to replayAuthorHandle,
                "content" to summaryText,
                // Replay keeps the stream's privacy + don't-share choice.
                "visibility" to replayVisibility,
                "allowShare" to stream.allowShare,
                // Public-only search tokens (empty for friends/private).
                "searchTokens" to ContentSearchTokens.tokensFor(
                    replayVisibility, replayAuthorName, replayAuthorHandle, summaryText
                ),
                "likesCount" to 0L,
                "reactionCounts" to emptyMap<String, Long>(),
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (serverAuthor.avatarUrl.isNotBlank()) {
                postPayload["authorAvatarUrl"] = serverAuthor.avatarUrl.take(1000)
            }
            // Replay cover: reuse the Cloudinary URL; a legacy base64 cover
            // is re-uploaded once so the replay post never copies base64.
            when (ImageUtils.legacyMediaAction(stream.coverUrl, stream.coverBase64)) {
                LegacyMediaAction.USE_URL -> postPayload["photoUrl"] = stream.coverUrl.trim()
                LegacyMediaAction.REUPLOAD_BASE64 -> {
                    val bytes = ImageUtils.decodeBase64ToBytes(stream.coverBase64)
                        ?: throw IllegalStateException(
                            "Purani LIVE cover photo parhi nahi ja saki, replay baghair cover save karo."
                        )
                    postPayload["photoUrl"] =
                        CloudinaryUploadClient().uploadImageBytesAuthed(bytes = bytes)
                }
                LegacyMediaAction.NONE -> Unit
            }

            val batch = db.batch()
            batch.set(db.collection("posts").document(postId), postPayload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "post/$postId")
            batch.update(
                db.collection("live_streams").document(stream.id),
                mapOf(
                    "replayPostId" to postId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, postPath)
            Result.failure(e)
        }
    }

    companion object {
        /** Concurrent viewer cap; the Worker enforces the same 100 at subscribe. */
        const val MAX_LIVE_VIEWERS = 100L
    }
}

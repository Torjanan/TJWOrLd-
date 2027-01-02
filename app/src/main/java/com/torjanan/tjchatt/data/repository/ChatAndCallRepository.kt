package com.torjanan.tjchatt.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.torjanan.tjchatt.core.OperationType
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.core.handleFirestoreError
import com.torjanan.tjchatt.data.model.CallFreshness
import com.torjanan.tjchatt.data.model.CallSession
import com.torjanan.tjchatt.data.model.MediaUrls
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.ChatReactionLogic
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.IceCandidateDoc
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Call
import java.io.IOException
import java.util.UUID

/**
 * Handles real-time 1-on-1 & group messaging and voice/video call signaling
 * with built-in Firestore offline persistence and cross-device sync.
 */
class ChatAndCallRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val socialRepository: SocialRepository,
    private val cloudinaryClient: CloudinaryUploadClient = CloudinaryUploadClient()
) {
    // Notification-doc writes run here so message/call send returns as
    // soon as the real message/call doc commits; recipients still get
    // the in-app notification + FCM push, just not on the sender's path.
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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

    fun observeConversations(uid: String): Flow<PagedPage<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                // Newest first server-side so the first page keeps recent
                // chats, not an arbitrary 100; older chats page past it
                // with startAfter. Needs participantUids+updatedAt index.
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(PageSizes.CONVERSATIONS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.CONVERSATIONS_FIRST) { doc ->
                        try {
                            doc.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older conversations page after [after] (no listener). */
    suspend fun loadOlderConversations(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<Conversation>> {
        val path = "conversations"
        return try {
            val snapshot = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.CONVERSATIONS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.CONVERSATIONS_OLDER) { doc ->
                    try {
                        doc.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
     * One conversation by id from the server — opening an old chat
     * (notification tap / deep link) that is beyond the inbox's
     * loaded pages. Rules only allow participants to read it, and we
     * re-check membership here so a stale/foreign id never opens a
     * composer into someone else's chat.
     */
    suspend fun getConversationById(conversationId: String): Result<Conversation?> {
        val cleanId = conversationId.trim()
        if (cleanId.isBlank()) return Result.success(null)
        val path = "conversations/$cleanId"
        return try {
            val uid = requireUserId()
            val snap = db.collection("conversations").document(cleanId)
                .get(com.google.firebase.firestore.Source.SERVER).await()
            val conversation = if (snap.exists()) {
                try {
                    snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Throwable) {
                    null
                }?.let { it.copy(id = it.id.ifBlank { snap.id }) }
            } else {
                null
            }
            Result.success(conversation?.takeIf { uid in it.participantUids })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Leave a group: removes ONLY the signed-in user from
     * participantUids (and typingUids). Rules allow exactly this
     * self-removal shape and nothing else, so nobody can kick
     * another member through this path.
     */
    suspend fun leaveGroup(conversation: Conversation): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            require(conversation.groupChat) { "Only group chats can be left." }
            require(uid in conversation.participantUids) { "You are not in this group." }
            val remaining = conversation.participantUids - uid
            require(remaining.isNotEmpty()) { "Last member cannot leave; delete the group instead." }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "participantUids" to remaining,
                    "typingUids" to (conversation.typingUids - uid),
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

    /**
     * Delete a group the signed-in user is now ALONE in. Rules only
     * allow the conversation delete when participantUids == [uid]
     * (creator or not); with 2+ members nobody can delete it.
     * Orphan-message lock: the conversation is deleted ONLY after
     * message cleanup is confirmed complete (an empty page). Any
     * cleanup failure stops here with an error and leaves the
     * conversation in place, so ex-members can never keep reading
     * leftover messages by direct path after the group is gone.
     */
    suspend fun deleteGroup(conversation: Conversation): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            require(conversation.groupChat) { "Only group chats can be deleted this way." }
            require(conversation.participantUids == listOf(uid)) {
                "Group tabhi delete hoga jab aap akelay member hon."
            }
            val convRef = db.collection("conversations").document(conversation.id)
            // Message cleanup must finish before the conversation
            // goes: keep paging until an empty page confirms zero
            // messages remain. No round cap (a huge group still
            // clears), but every round must make progress — a page
            // that does not shrink means we are stuck, so stop with
            // an error instead of deleting around leftovers.
            var previousFirstId: String? = null
            while (true) {
                val page = convRef.collection("messages").limit(400).get().await()
                if (page.isEmpty) break
                // Same first message again = last delete made no
                // progress; stop instead of looping or deleting
                // the conversation around leftover messages.
                check(page.documents.first().id != previousFirstId) {
                    "Messages saaf nahi ho sake — group delete nahi hua, dobara koshish karein."
                }
                previousFirstId = page.documents.first().id
                val batch = db.batch()
                page.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getOrCreateDirectConversation(partnerUid: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val pair = listOf(uid, partnerUid).sorted()
        val conversationId = "dm_${pair[0]}_${pair[1]}".take(128)
        val path = "conversations/$conversationId"
        return try {
            val docRef = db.collection("conversations").document(conversationId)
            val snapshot = try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (snapshot == null || !snapshot.exists()) {
                val isSelf = partnerUid == uid
                try {
                    // Conversation spam lock: create + rate marker in
                    // one batch (rules: 30 conversation creates/hour).
                    val batch = db.batch()
                    batch.set(
                        docRef,
                        mapOf(
                            "title" to if (isSelf) "Saved Messages" else "",
                            "groupChat" to false,
                            "participantUids" to if (isSelf) listOf(uid) else pair,
                            "createdBy" to uid,
                            "lastMessageText" to if (isSelf) "Personal cloud notes & voice memos" else "Start chatting on TJ CHATT",
                            "lastMessageSenderId" to uid,
                            "lastMessageId" to "",
                            "typingUids" to emptyList<String>(),
                            "lastMessageAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    RateLimitMarker.addToBatch(
                        db, batch, uid,
                        RateLimitMarker.BUCKET_CONVERSATION, conversationId
                    )
                    batch.commit().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (setError: Exception) {
                    val retrySnap = try {
                        docRef.get().await()
                    } catch (_: Exception) {
                        null
                    }
                    if (retrySnap == null || !retrySnap.exists()) {
                        throw setError
                    }
                }
            }
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        title: String,
        memberUids: List<String>
    ): Result<String> {
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "conversations/$convId"
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim()
            require(trimmedTitle.length in 1..80) { "Group name must be 1 to 80 characters." }
            val allMembers = (memberUids + uid).distinct()
            require(allMembers.size <= 6) {
                "Group mein zyada se zyada 6 log ho sakte hain (aap samait)."
            }
            // Conversation spam lock: group create + rate marker in
            // one batch (rules: 30 conversation creates/hour), so a
            // victim's chat list cannot be flooded with new groups.
            val batch = db.batch()
            batch.set(
                db.collection("conversations").document(convId),
                mapOf(
                    "title" to trimmedTitle,
                    "groupChat" to true,
                    "participantUids" to allMembers,
                    "createdBy" to uid,
                    "lastMessageText" to "Group created",
                    "lastMessageSenderId" to uid,
                    "lastMessageId" to "",
                    "typingUids" to emptyList<String>(),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            RateLimitMarker.addToBatch(
                db, batch, uid, RateLimitMarker.BUCKET_CONVERSATION, convId
            )
            batch.commit().await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMembersToGroup(
        conversation: Conversation,
        newMemberUids: List<String>
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            require(conversation.groupChat) { "Only group chats support adding members." }
            val updated = (conversation.participantUids + newMemberUids).distinct()
            require(updated.size <= 6) {
                "Group full hai: zyada se zyada 6 log ho sakte hain."
            }
            // Rules block/private-check only the last 4 added slots, so
            // add in chunks of 4: every new member gets checked, and a
            // 5-person add still works as two writes.
            val toAdd = updated.filter { it !in conversation.participantUids }
            var current = conversation.participantUids
            for (chunk in toAdd.chunked(4)) {
                current = current + chunk
                db.collection("conversations").document(conversation.id).update(
                    mapOf(
                        "participantUids" to current,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTypingStatus(conversation: Conversation, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (conversation.participantUids.size <= 1) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            // Atomic arrayUnion/arrayRemove: a stale local snapshot can
            // never erase the partner's typing flag (or fail the send).
            // No updatedAt: typing must not reorder the inbox.
            db.collection("conversations").document(conversation.id).update(
                "typingUids",
                if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    fun observeMessages(uid: String, conversationId: String): Flow<PagedPage<ChatMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.MESSAGES_FIRST.toLong())
                .snapshots(com.google.firebase.firestore.MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.MESSAGES_FIRST) { doc ->
                        try {
                            doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.copy(hasPendingWrites = doc.metadata.hasPendingWrites())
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

    /** One-shot older messages page after [after] (no listener). */
    suspend fun loadOlderMessages(
        uid: String,
        conversationId: String,
        after: DocumentSnapshot
    ): Result<PagedPage<ChatMessage>> {
        val path = "conversations/$conversationId/messages"
        return try {
            val snapshot = db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.MESSAGES_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.MESSAGES_OLDER) { doc ->
                    try {
                        doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(hasPendingWrites = doc.metadata.hasPendingWrites())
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

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "text",
        durationSec: Long? = null,
        photoUrl: String? = null,
        audioUrl: String? = null,
        // Set when forwarding a post/video/reel into chat; rules
        // re-check that content's visibility + don't-share lock.
        sharedContentType: String? = null,
        sharedContentId: String? = null
    ): Result<Unit> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val convId = conversation.id
        val path = "conversations/$convId/messages/$msgId"
        return try {
            val uid = requireUserId()
            val trimmedText = text.trim()
            val validPhotoUrl = MediaUrls.validHttpsUrlOrNull(photoUrl)
            if (photoUrl != null && validPhotoUrl == null) {
                throw IllegalArgumentException("Photo URL must be a valid https link.")
            }
            val validAudioUrl = MediaUrls.validHttpsUrlOrNull(audioUrl)
            if (audioUrl != null && validAudioUrl == null) {
                throw IllegalArgumentException("Voice note URL must be a valid https link.")
            }
            require(
                trimmedText.isNotEmpty() || validPhotoUrl != null || validAudioUrl != null
            ) {
                "Message cannot be empty."
            }
            require(trimmedText.length <= 2000) { "Message is too long." }

            val convRef = db.collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document(msgId)
            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to convId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "TJ User" }.take(60),
                "text" to trimmedText,
                "messageType" to messageType,
                "participantUids" to conversation.participantUids,
                "seenBy" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp()
            )
            // Media is Cloudinary URL only; legacy base64 is re-uploaded
            // by the caller before it reaches here, never copied.
            if (validPhotoUrl != null) {
                msgPayload["photoUrl"] = validPhotoUrl
            }
            if (validAudioUrl != null) {
                msgPayload["audioUrl"] = validAudioUrl
            }
            if (durationSec != null) {
                msgPayload["durationSec"] = durationSec.coerceIn(0L, 600L)
            }
            if (!sharedContentType.isNullOrBlank() && !sharedContentId.isNullOrBlank()) {
                msgPayload["sharedContentType"] = sharedContentType
                msgPayload["sharedContentId"] = sharedContentId
            }

            val chatVideo = VideoUtils.parseChatVideoText(trimmedText)
            val preview = when {
                chatVideo != null -> {
                    val hdLabel = if (chatVideo.hd) " [HD]" else ""
                    if (chatVideo.caption.isNotBlank()) "🎥$hdLabel ${chatVideo.caption}" else "🎥$hdLabel Video"
                }
                messageType == "image" -> if (trimmedText.isNotBlank()) "📷 $trimmedText" else "📷 Photo"
                messageType == "voice_note" -> "🎤 Voice Note (${durationSec ?: 0}s)"
                messageType == "call_log" -> trimmedText
                else -> trimmedText
            }.take(500)

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_MESSAGE, "$convId/$msgId")
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "lastMessageId" to msgId,
                    "typingUids" to FieldValue.arrayRemove(uid),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Notification docs ride the SAME batch: if the sender app
            // dies right after commit, unread badge + notification can
            // no longer be lost. Rules verify the event message with
            // getAfter, so the in-batch message satisfies them.
            if (messageType != "call_log") {
                conversation.participantUids.filter { it != uid }.forEach { recipient ->
                    val notifId = "n_message_$msgId".take(128)
                    batch.set(
                        db.collection("users").document(recipient)
                            .collection("notifications").document(notifId),
                        mapOf(
                            "recipientId" to recipient,
                            "senderId" to uid,
                            "senderName" to senderName.ifBlank { "TJ User" }.take(60),
                            "type" to "message",
                            "title" to "New Message",
                            "body" to "$senderName sent you a message".take(240),
                            "targetId" to convId,
                            "eventId" to msgId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    // Resurrection lock: sender marker in same batch.
                    NotificationMark.addToBatch(
                        db, batch, uid, recipient, notifId, "message", msgId
                    )
                }
            }
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Uploads a recorded voice note to Cloudinary (signed Worker grant) and
     * sends it as a voice_note message carrying only the audioUrl. On any
     * upload failure nothing is sent and the failure carries an honest
     * Roman Urdu message — there is no silent Firestore base64 fallback.
     */
    suspend fun sendVoiceNote(
        conversation: Conversation,
        senderName: String,
        audioBytes: ByteArray,
        durationSec: Long
    ): Result<Unit> {
        return try {
            requireUserId()
            val audioUrl = cloudinaryClient.uploadVoiceNote(audioBytes)
            sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = "Voice Message (0:%02d)".format(durationSec.coerceAtLeast(1L)),
                messageType = "voice_note",
                durationSec = durationSec,
                audioUrl = audioUrl
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ChatRepo", "Voice note send failed: ${e.message}")
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Voice note nahi bheja ja saka. Dobara try karo.",
                    e
                )
            )
        }
    }

    suspend fun sendVideoMessage(
        context: Context,
        conversation: Conversation,
        senderName: String,
        videoUri: Uri,
        metadata: VideoMediaMetadata,
        caption: String,
        hd: Boolean = false,
        onCancelHandle: ((() -> Unit)?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {}
    ): Result<String> {
        val mediaId = "cmsg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var uploadedVideo = false
        var cachedToken: String? = null
        return try {
            requireUserId()
            VideoUtils.validateVideoMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                throw IllegalArgumentException(msg)
            }
            val user = auth.currentUser
                ?: throw IllegalStateException("Please sign in with Google before uploading.")
            var activeToken = user.getIdToken(false).await()?.token
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Please sign in again before sending video.")
            cachedToken = activeToken

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.06f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Authorizing HD video..." else "Authorizing video..."
                )
            )

            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.1f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Uploading HD video..." else "Uploading video..."
                )
            )


            val uploadedAsset = cloudinaryClient.uploadContentUriWithFreshGrant(
                context = context.applicationContext,
                signGrant = {
                    try {
                        cloudinaryClient.requestUploadSignature(
                            firebaseIdToken = activeToken,
                            videoId = mediaId,
                            resourceType = "video",
                            fileSizeBytes = metadata.fileSizeBytes
                        )
                    } catch (err: CloudinaryHttpException) {
                        if (err.statusCode != 401) throw err
                        activeToken = user.getIdToken(true).await()?.token
                            ?.takeIf { it.isNotBlank() }
                            ?: throw err
                        cachedToken = activeToken
                        cloudinaryClient.requestUploadSignature(
                            firebaseIdToken = activeToken,
                            videoId = mediaId,
                            resourceType = "video",
                            fileSizeBytes = metadata.fileSizeBytes
                        )
                    }
                },
                contentUri = videoUri,
                fileName = "video.${metadata.fileExtension}",
                mimeType = metadata.mimeType,
                expectedSizeBytes = metadata.fileSizeBytes,
                onCallCreated = { call -> onCancelHandle(call?.let { { it.cancel() } }) },
                onProgress = { state ->
                    onProgress(
                        state.copy(
                            stageLabel = if (hd) "Uploading HD video..." else "Uploading video..."
                        )
                    )
                }
            )
            uploadedVideo = true
            onCancelHandle(null)

            val thumbUrl = CloudinaryUploadClient.buildFallbackVideoThumbnailUrl(uploadedAsset.secureUrl)
            val resolvedDurationMs = if (metadata.durationMs > 0L) {
                metadata.durationMs
            } else {
                (uploadedAsset.durationSec * 1000.0).toLong().coerceIn(0L, VideoUtils.MAX_VIDEO_DURATION_MS)
            }

            val encodedMessage = VideoUtils.encodeChatVideoText(
                videoUrl = uploadedAsset.secureUrl,
                thumbnailUrl = thumbUrl,
                durationMs = resolvedDurationMs,
                hd = hd,
                caption = caption
            )

            val sendResult = sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = encodedMessage,
                messageType = "text",
                durationSec = (resolvedDurationMs / 1000L).coerceIn(0L, 600L)
            )
            sendResult.fold(
                onSuccess = { Result.success(mediaId) },
                onFailure = { err ->
                    if (uploadedVideo) {
                        cleanupChatVideo(cachedToken, mediaId)
                    }
                    Result.failure(err)
                }
            )
        } catch (e: CancellationException) {
            onCancelHandle(null)
            if (uploadedVideo) cleanupChatVideo(cachedToken, mediaId)
            throw e
        } catch (e: Exception) {
            onCancelHandle(null)
            if (uploadedVideo) cleanupChatVideo(cachedToken, mediaId)
            val msg = when {
                e is IOException && e.message?.contains("Canceled", ignoreCase = true) == true ->
                    "Video upload cancelled."
                else -> e.message ?: "Failed to send video."
            }
            Result.failure(IllegalStateException(msg, e))
        }
    }

    private suspend fun cleanupChatVideo(idToken: String?, videoId: String) {
        if (idToken.isNullOrBlank()) return
        withContext(NonCancellable) {
            try {
                cloudinaryClient.deleteVideoAssets(
                    firebaseIdToken = idToken,
                    videoId = videoId,
                    resourceType = "video"
                )
            } catch (t: Throwable) {
                Log.w("ChatAndCallRepository", "Cleanup skipped for $videoId: ${t.message}")
            }
        }
    }

    suspend fun markMessagesSeen(conversationId: String, messages: List<ChatMessage>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val unseen = messages.filter { msg ->
            msg.id.isNotBlank() &&
                !msg.hasPendingWrites &&
                msg.senderId != uid &&
                uid !in msg.seenBy
        }.take(50)
        if (unseen.isEmpty()) return Result.success(Unit)

        val path = "conversations/$conversationId/messages"
        return try {
            val batch = db.batch()
            unseen.forEach { msg ->
                val ref = db.collection("conversations")
                    .document(conversationId)
                    .collection("messages")
                    .document(msg.id)
                batch.update(ref, mapOf("seenBy" to FieldValue.arrayUnion(uid)))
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

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document(messageId)
            val msgSnap = msgRef.get().await()
            val convSnap = convRef.get().await()
            val participants = (msgSnap.get("participantUids") as? List<*>)
                ?.filterIsInstance<String>().orEmpty()
            val photoUrl = msgSnap.getString("photoUrl").orEmpty()
            val audioUrl = msgSnap.getString("audioUrl").orEmpty()
            val batch = db.batch()
            batch.delete(msgRef)
            // Recipient notification docs go in the same batch (rules
            // allow sender delete only tied to this message delete).
            participants.filter { it != uid }.forEach { recipient ->
                batch.delete(
                    db.collection("users").document(recipient)
                        .collection("notifications")
                        .document("n_message_$messageId".take(128))
                )
            }
            // Inbox preview must not keep deleted text: if this was the
            // latest message, preview becomes "Message deleted".
            val msgAt = msgSnap.getTimestamp("createdAt")
            val lastAt = convSnap.getTimestamp("lastMessageAt")
            val convUpdates = mutableMapOf<String, Any>()
            if (convSnap.exists() && msgAt != null && lastAt != null &&
                msgAt >= lastAt && convSnap.getString("lastMessageSenderId") == uid
            ) {
                convUpdates["lastMessageText"] = "Message deleted"
                convUpdates["lastMessageSenderId"] = uid
                convUpdates["lastMessageId"] = messageId
                convUpdates["lastMessageAt"] = FieldValue.serverTimestamp()
            }
            // A deleted message must not stay pinned for everyone.
            if (convSnap.exists() && convSnap.getString("pinnedMessageId") == messageId) {
                convUpdates["pinnedMessageId"] = ""
                convUpdates["pinnedBy"] = ""
            }
            if (convUpdates.isNotEmpty()) {
                convUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(convRef, convUpdates)
            }
            batch.commit().await()
            // Own Cloudinary media: raw link must die with the message.
            val token = auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
            if (token.isNotBlank()) {
                val imageId = Regex("/tj_chatt/images/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
                    .find(photoUrl)?.groupValues?.getOrNull(1)
                if (!imageId.isNullOrBlank()) {
                    runCatching { cloudinaryClient.deleteImageAsset(token, imageId) }
                }
                val voiceId = Regex("/tj_chatt/voice/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
                    .find(audioUrl)?.groupValues?.getOrNull(1)
                if (!voiceId.isNullOrBlank()) {
                    runCatching {
                        cloudinaryClient.deleteVoiceAsset(token, voiceId)
                    }
                }
                val chatVideoId = Regex("/tj_chatt/videos/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
                    .find(msgSnap.getString("text").orEmpty())?.groupValues?.getOrNull(1)
                if (!chatVideoId.isNullOrBlank()) {
                    runCatching {
                        cloudinaryClient.deleteVideoAssets(token, chatVideoId, "both")
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /** Pin (messageId) or unpin ("") one message for the whole chat.
     *  Only the id is stored; rules verify it is a real message of
     *  this conversation, so pinned text can never be forged. */
    suspend fun setPinnedMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId"
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "pinnedMessageId" to messageId,
                    "pinnedBy" to if (messageId.isBlank()) "" else uid,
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

    /** Toggle own chat reaction in a transaction so two participants
     *  reacting at once cannot overwrite each other's entry. */
    suspend fun toggleMessageReaction(
        conversationId: String,
        messageId: String,
        reaction: String
    ): Result<Unit> {
        if (!ChatReactionLogic.isAllowed(reaction)) {
            return Result.failure(IllegalArgumentException("Reaction not allowed"))
        }
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                @Suppress("UNCHECKED_CAST")
                val current = (snap.get("reactions") as? Map<String, String>).orEmpty()
                tx.update(ref, "reactions", ChatReactionLogic.toggled(current, uid, reaction))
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

    // Stale ringing docs this process already tried to clean up, so the
    // snapshot listener does not re-write them on every emission.
    private val staleCallCleanupAttempted =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun observeActiveCalls(uid: String): Flow<List<CallSession>> = flow {
        val path = "calls"
        emitAll(
            db.collection("calls")
                .whereArrayContains("participantUids", uid)
                // Newest first (participantUids+createdAt index exists):
                // a flood of old ghost ringing docs can never push a
                // real new call out of the limit-20 window.
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    val nowMs = System.currentTimeMillis()
                    val calls = snapshot.toObjectsSafe(CallSession::class.java)
                    // Ghost cleanup: a ringing call older than the TTL
                    // whose caller never ended it is closed by whichever
                    // side sees it (callee -> declined, caller -> missed,
                    // matching the rules transitions). Best-effort only;
                    // the freshness filter below hides it either way.
                    calls.filter { CallFreshness.isStaleRinging(it, nowMs) }
                        .take(20)
                        .forEach { stale ->
                            if (stale.id.isNotBlank() &&
                                staleCallCleanupAttempted.add(stale.id)
                            ) {
                                val terminal = when (uid) {
                                    stale.calleeId -> "declined"
                                    stale.callerId -> "missed"
                                    else -> null
                                }
                                if (terminal != null) {
                                    db.collection("calls").document(stale.id)
                                        .update(
                                            mapOf(
                                                "status" to terminal,
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        )
                                        .addOnFailureListener { }
                                }
                            }
                        }
                    calls.filter {
                        it.status == "accepted" ||
                            CallFreshness.isFreshRinging(it, nowMs)
                    }.sortedWith(
                        compareByDescending<CallSession> { it.status == "accepted" }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun startCall(
        callerName: String,
        calleeId: String,
        calleeName: String,
        callType: String
    ): Result<String> {
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "calls/$callId"
        return try {
            val uid = requireUserId()
            require(calleeId.isNotBlank() && calleeId != uid) { "Invalid call recipient." }
            require(callType == "voice" || callType == "video") { "Invalid call type." }
            // No stale-call pre-query on the dial path (it added up to
            // seconds before ringing): observeActiveCalls is newest-first
            // and ghost cleanup closes stale ringing docs in background.
            val batch = db.batch()
            batch.set(
                db.collection("calls").document(callId),
                mapOf(
                    "callerId" to uid,
                    "callerName" to callerName.ifBlank { "TJ User" }.take(60),
                    "calleeId" to calleeId,
                    "calleeName" to calleeName.ifBlank { "TJ Friend" }.take(60),
                    "participantUids" to listOf(uid, calleeId),
                    "callType" to callType,
                    "status" to "ringing",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CALL, callId)
            batch.commit().await()

            backgroundScope.launch {
              socialRepository.sendNotification(
                recipientId = calleeId,
                senderName = callerName,
                type = "call",
                title = if (callType == "video") "Incoming Video Call" else "Incoming Voice Call",
                body = "$callerName is calling you",
                targetId = uid,
                eventId = callId
              )
            }
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            require(status in listOf("accepted", "declined", "ended", "missed")) {
                "Unsupported call status."
            }
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to status,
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

    suspend fun updateCallOfferSdp(callId: String, offerSdp: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            require(offerSdp.isNotBlank() && offerSdp.length <= 64_000) { "Invalid WebRTC offer SDP." }
            db.collection("calls").document(callId).update(
                mapOf(
                    "offerSdp" to offerSdp,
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

    suspend fun updateCallAnswerSdp(callId: String, answerSdp: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            require(answerSdp.isNotBlank() && answerSdp.length <= 64_000) { "Invalid WebRTC answer SDP." }
            db.collection("calls").document(callId).update(
                mapOf(
                    "answerSdp" to answerSdp,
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

    suspend fun addIceCandidate(
        call: CallSession,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        val candId = "ice_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "calls/${call.id}/candidates/$candId"
        return try {
            val uid = requireUserId()
            if (call.participantUids.size != 2 || uid !in call.participantUids) {
                return Result.failure(IllegalArgumentException("Not a participant in this call."))
            }
            if (candidate.isBlank() || candidate.length > 2048 ||
                !candidate.startsWith("candidate:") ||
                sdpMLineIndex < 0 || sdpMLineIndex > 16
            ) {
                return Result.failure(IllegalArgumentException("Invalid ICE candidate."))
            }
            // ICE flood cap: candidate + ice_marks counter in one
            // transaction (rules cap the counter at 100 per sender
            // per call). The transaction serializes the burst of
            // candidates WebRTC fires at call start, so the count
            // the rules check is always exact.
            val callRef = db.collection("calls").document(call.id)
            val candidateRef = callRef.collection("candidates").document(candId)
            val markRef = callRef.collection("ice_marks").document(uid)
            db.runTransaction { tx ->
                val mark = tx.get(markRef)
                val nextCount = (mark.getLong("count") ?: 0L) + 1L
                if (nextCount > MAX_ICE_CANDIDATES_PER_SENDER) {
                    throw IllegalStateException("ICE candidate limit reached for this call.")
                }
                tx.set(
                    candidateRef,
                    mapOf(
                        "senderId" to uid,
                        "participantUids" to call.participantUids,
                        "sdpMid" to sdpMid.take(64),
                        "sdpMLineIndex" to sdpMLineIndex,
                        "candidate" to candidate,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    markRef,
                    mapOf(
                        "userId" to uid,
                        "count" to nextCount,
                        "lastCandidateId" to candId,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    fun observeIceCandidates(uid: String, callId: String): Flow<List<IceCandidateDoc>> = flow {
        val path = "calls/$callId/candidates"
        emitAll(
            db.collection("calls").document(callId)
                .collection("candidates")
                .whereArrayContains("participantUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjectsSafe(IceCandidateDoc::class.java)
                        .filter { it.senderId != uid && it.candidate.isNotBlank() }
                }
                .logAndRethrow(uid, path)
        )
    }

    suspend fun logCallSummaryToChat(
        partnerUid: String,
        senderName: String,
        callType: String,
        status: String,
        durationSec: Int
    ) {
        val convId = getOrCreateDirectConversation(partnerUid).getOrNull() ?: return
        val uid = auth.currentUser?.uid ?: return
        val detail = formatCallSummaryText(callType = callType, status = status, durationSec = durationSec)
        val conv = Conversation(
            id = convId,
            participantUids = listOf(uid, partnerUid).distinct()
        )
        sendMessage(
            conversation = conv,
            senderName = senderName,
            text = detail,
            messageType = "call_log",
            durationSec = durationSec.toLong()
        )
    }

    internal companion object {
        // Matches the firestore.rules ice_marks cap (100/sender/call).
        const val MAX_ICE_CANDIDATES_PER_SENDER = 100L

        internal fun formatCallSummaryText(
            callType: String,
            status: String,
            durationSec: Int
        ): String {
            val label = if (callType == "video") "📹 Video Call" else "📞 Voice Call"
            return when {
                status == "declined" -> "$label • Declined"
                status == "missed" -> "$label • Missed"
                durationSec > 0 -> "$label • %02d:%02d".format(durationSec / 60, durationSec % 60)
                else -> "$label • Cancelled"
            }
        }
    }
}

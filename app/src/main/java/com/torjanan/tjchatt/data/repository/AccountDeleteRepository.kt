package com.torjanan.tjchatt.data.repository

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Account deletion purge (Settings -> "Account delete karo").
 *
 * The UI re-authenticates with Google first (recent login, same uid)
 * and only then calls [deleteAccountData]. Order is deliberate and
 * every step is idempotent, so an interrupted delete can simply be
 * run again from Settings after signing back in:
 *
 * 1. deleted_accounts/{uid} tombstone + public profile + handle
 *    claim + private account doc, in one batch. The tombstone is
 *    undeletable and permanently blocks profile recreation for this
 *    uid; together with the profile being gone it is what unlocks
 *    the purge-only rules clauses (create-only markers can only be
 *    deleted then, so they can never be reset while the account is
 *    alive — deleting the profile alone used to allow a
 *    wipe-counters-and-recreate loop). If the user abandons here,
 *    signing in shows resume-delete, never a fresh profile; a fresh
 *    account only comes from a new Auth uid after step 7.
 * 2. Own content: posts/videos/reels/stories (+ comments/shares/
 *    viewers under them) and LIVE streams, media files first via the
 *    Worker Cloudinary delete route — if a media delete fails (for
 *    example the daily delete cap), the content doc is kept so a
 *    retry can still find and remove the file; the purge stops with
 *    a clear message instead of orphaning a public media link.
 * 3. Own comments/likes on other people's content (counter-correct
 *    transactions, same as the normal unlike/delete-comment paths;
 *    if a parent is no longer viewable the own comment/marker is
 *    plain-deleted under the purge-only rules branch and that
 *    parent's counter stays stale — see purgeOwnCommentsElsewhere
 *    and purgeOwnLikes).
 * 4. Friendships, follows, feedback + reports filed by the user.
 * 5. users/{uid} subcollections: liked_*, notifications, fcm_tokens,
 *    wallet, rate_limits, notif_marks; feedback/report daily caps;
 *    active_live claim.
 * 6. Firebase Auth user delete (last — after this the uid can no
 *    longer authenticate to clean anything up).
 *
 * Every query is bound to the signed-in uid and firestore.rules only
 * ever allows deleting own docs, so another user's data cannot be
 * touched by this flow. Chat messages inside other people's
 * conversations are intentionally not deleted (they are part of the
 * other person's chat history); uid-only markers under other
 * people's content (share/viewer/like marks) also remain, as rules
 * deliberately keep them un-resettable.
 */
object AccountDeleteLogic {
    /** Purge steps in order; UI shows these as progress labels. */
    val STEPS = listOf(
        "Profile aur handle",
        "Posts, videos, reels, stories aur media",
        "LIVE streams",
        "Dusron ke content par apne comments/likes",
        "Dosti, follows, feedback, reports",
        "Private data aur markers",
        "Login account"
    )

    const val BATCH_LIMIT = 400

    /** Firestore collection holding the undeletable delete tombstone. */
    const val TOMBSTONE_COLLECTION = "deleted_accounts"

    /** Split doc refs into Firestore-safe batch chunks. */
    fun <T> chunks(items: List<T>, size: Int = BATCH_LIMIT): List<List<T>> =
        if (items.isEmpty()) emptyList() else items.chunked(size.coerceAtLeast(1))

    /**
     * Account-delete purge only: try the counter-correct [primary]
     * write first; if it fails (for example the parent content has
     * since become private/friends-only or its author blocked this
     * user, so the parent can no longer be read or counter-updated),
     * fall back to the plain own-doc delete in [fallback], which
     * firestore.rules only allows while accountPurging() holds
     * (tombstone present + profile gone). Returns true when either
     * write removed the doc, false when both failed — the caller
     * then moves on to the remaining docs instead of letting one
     * unreachable parent stop the whole purge. Cancellation is
     * never swallowed.
     */
    suspend fun purgeWithFallback(
        primary: suspend () -> Unit,
        fallback: suspend () -> Unit
    ): Boolean {
        try {
            primary()
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall through to the purge-only plain delete below.
        }
        return try {
            fallback()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /** Cloudinary image id from an own-folder image URL, or null. */
    fun ownImageId(url: String, uid: String): String? {
        if (url.isBlank() || uid.isBlank()) return null
        return Regex("/tj_chatt/images/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
            .find(url)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    /** True when a video/reel/story doc carries own Cloudinary media. */
    fun hasOwnVideoMedia(storagePath: String, videoUrl: String, uid: String): Boolean =
        storagePath.startsWith("tj_chatt/videos/$uid/") ||
            videoUrl.contains("res.cloudinary.com", ignoreCase = true)
}

class AccountDeleteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val cloudinaryClient: CloudinaryUploadClient = CloudinaryUploadClient()
) {
    /**
     * Runs the full purge for the signed-in user. [onStep] receives
     * the step label from [AccountDeleteLogic.STEPS] as each phase
     * starts. Throws with a user-facing Roman Urdu message on the
     * first failure; everything already deleted stays deleted and
     * re-running resumes where it stopped.
     */
    suspend fun deleteAccountData(onStep: (String) -> Unit = {}) {
        val user = auth.currentUser
            ?: throw IllegalStateException("Account delete ke liye pehle login karo.")
        val uid = user.uid

        // 1) Profile + handle + private account.
        onStep(AccountDeleteLogic.STEPS[0])
        deleteProfileHandlePrivate(uid)

        // 2) Own content + media.
        onStep(AccountDeleteLogic.STEPS[1])
        purgeOwnContent(uid, "posts")
        purgeOwnContent(uid, "videos")
        purgeOwnContent(uid, "reels")
        purgeOwnContent(uid, "stories")

        // 3) Own LIVE streams + dusron ki LIVE par apne guest/viewer nishan.
        onStep(AccountDeleteLogic.STEPS[2])
        purgeOwnLiveStreams(uid)
        purgeOwnLiveMarksElsewhere(uid)
        purgeOwnChatAndCalls(uid)

        // 4) Own comments/likes on other people's content.
        onStep(AccountDeleteLogic.STEPS[3])
        purgeOwnCommentsElsewhere(uid)
        purgeOwnLikes(uid, "liked_posts", "posts")
        purgeOwnLikes(uid, "liked_videos", "videos")
        purgeOwnLikes(uid, "liked_reels", "reels")

        // 5) Social graph + own feedback/reports.
        onStep(AccountDeleteLogic.STEPS[4])
        deleteQueryPages(
            db.collection("friendships").whereArrayContains("participantUids", uid)
        )
        deleteQueryPages(db.collection("follows").whereEqualTo("followerId", uid))
        deleteQueryPages(db.collection("follows").whereEqualTo("followingId", uid))
        deleteQueryPages(db.collection("feedback").whereEqualTo("authorId", uid))
        deleteQueryPages(db.collection("content_reports").whereEqualTo("reporterId", uid))
        deleteQueryPages(db.collection("live_reports").whereEqualTo("reporterId", uid))

        // 6) users/{uid} subcollections + daily caps + live claim.
        onStep(AccountDeleteLogic.STEPS[5])
        val userRef = db.collection("users").document(uid)
        for (sub in listOf(
            "private", "liked_posts", "liked_videos", "liked_reels",
            "notifications", "fcm_tokens", "wallet", "rate_limits", "notif_marks"
        )) {
            deleteCollectionPages(userRef.collection(sub))
        }
        runCatching { db.collection("feedback_limits").document(uid).delete().await() }
        runCatching { db.collection("report_limits").document(uid).delete().await() }
        runCatching { db.collection("active_live").document(uid).delete().await() }

        // 7) Auth account last.
        onStep(AccountDeleteLogic.STEPS[6])
        try {
            user.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(
                "Data delete ho gaya, lekin login account abhi nahi delete hua. " +
                    "Dobara Google sign-in karke phir try karo.",
                e
            )
        }
    }

    private suspend fun deleteProfileHandlePrivate(uid: String) {
        val profileRef = db.collection("public_profiles").document(uid)
        val profileSnap = try {
            profileRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val handleLower = profileSnap?.getString("handleLower").orEmpty()
        // Own avatar file first: if this fails nothing is deleted yet
        // and the whole flow can simply be retried.
        val avatarImageId = AccountDeleteLogic.ownImageId(
            profileSnap?.getString("avatarUrl").orEmpty(), uid
        )
        if (avatarImageId != null) {
            try {
                withRefreshedTokenOn401 { token ->
                    cloudinaryClient.deleteImageAsset(token, avatarImageId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Profile photo abhi delete nahi hui. Kuch dair baad dobara try karo.",
                    e
                )
            }
        }
        // Tombstone first, in the same batch as the profile delete:
        // rules only unlock purge deletes when the tombstone exists
        // AND the profile is gone, and the tombstone blocks profile
        // recreation for this uid forever. On a resumed delete the
        // tombstone already exists (it can never be updated/deleted),
        // so only create it when missing.
        val tombstoneRef = db.collection(AccountDeleteLogic.TOMBSTONE_COLLECTION)
            .document(uid)
        val tombstoneExists = try {
            tombstoneRef.get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        val batch = db.batch()
        if (!tombstoneExists) {
            batch.set(
                tombstoneRef,
                mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.delete(profileRef)
        if (handleLower.isNotBlank()) {
            batch.delete(db.collection("handles").document(handleLower))
        }
        batch.delete(
            db.collection("users").document(uid)
                .collection("private").document("account")
        )
        batch.commit().await()
    }

    /**
     * Deletes every own doc in [collection] (posts/videos/reels/
     * stories): media file first, then subcollections, then the doc.
     * A media failure stops the purge with the doc kept for retry.
     */
    private suspend fun purgeOwnContent(uid: String, collection: String) {
        while (true) {
            val page = db.collection(collection)
                .whereEqualTo("authorId", uid)
                .limit(25)
                .get().await()
            if (page.isEmpty) return
            for (doc in page.documents) {
                deleteContentMedia(uid, collection, doc)
                val subs = when (collection) {
                    "stories" -> listOf("viewers")
                    else -> listOf("comments", "shares")
                }
                for (sub in subs) {
                    deleteCollectionPages(doc.reference.collection(sub))
                }
                doc.reference.delete().await()
            }
        }
    }

    private suspend fun deleteContentMedia(
        uid: String,
        collection: String,
        doc: DocumentSnapshot
    ) {
        val photoUrl = doc.getString("photoUrl").orEmpty()
        val imageId = AccountDeleteLogic.ownImageId(photoUrl, uid)
        val videoUrl = doc.getString("videoUrl").orEmpty()
        val storagePath = doc.getString("storagePath").orEmpty()
        val hasVideo = videoUrl.isNotBlank() &&
            AccountDeleteLogic.hasOwnVideoMedia(storagePath, videoUrl, uid)
        if (imageId == null && !hasVideo) return
        try {
            withRefreshedTokenOn401 { token ->
                if (hasVideo) {
                    val target = if (doc.getString("thumbnailStoragePath")
                            .orEmpty().isNotBlank()
                    ) {
                        "both"
                    } else {
                        "video"
                    }
                    cloudinaryClient.deleteVideoAssets(token, doc.id, target)
                }
                if (imageId != null) {
                    cloudinaryClient.deleteImageAsset(token, imageId)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(
                "Ek media file abhi delete nahi hui (roz ki delete limit ho sakti hai). " +
                    "Account abhi pura delete nahi hua — kuch dair baad dobara try karo, " +
                    "baqi kaam wahi se aage chalega.",
                e
            )
        }
    }

    private suspend fun purgeOwnLiveStreams(uid: String) {
        while (true) {
            val page = db.collection("live_streams")
                .whereEqualTo("hostId", uid)
                .limit(25)
                .get().await()
            if (page.isEmpty) return
            for (doc in page.documents) {
                // Live stream pehle ended: warna viewers counter lock par
                // atak jata tha aur account delete ruk jata tha.
                if (doc.getString("status") == "live") {
                    runCatching {
                        doc.reference.update(
                            mapOf(
                                "status" to "ended",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val coverImageId = AccountDeleteLogic.ownImageId(
                    doc.getString("coverUrl").orEmpty(), uid
                )
                if (coverImageId != null) {
                    try {
                        withRefreshedTokenOn401 { token ->
                            cloudinaryClient.deleteImageAsset(token, coverImageId)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        throw IllegalStateException(
                            "LIVE cover photo abhi delete nahi hui. Kuch dair baad dobara try karo.",
                            e
                        )
                    }
                }
                for (sub in listOf(
                    "comments", "viewers",
                    "like_marks", "comment_marks", "ice_marks"
                )) {
                    deleteCollectionPages(doc.reference.collection(sub))
                }
                deleteQueryPages(
                    doc.reference.collection("guest_requests")
                        .whereEqualTo("hostId", uid)
                )
                deleteQueryPages(
                    doc.reference.collection("candidates")
                        .whereArrayContains("participantUids", uid)
                )
                doc.reference.delete().await()
            }
        }
    }


    /** Dusron ki LIVE par apne guest request (SDP) aur viewer nishan. */
    private suspend fun purgeOwnLiveMarksElsewhere(uid: String) {
        runCatching {
            deleteQueryPages(
                db.collectionGroup("guest_requests").whereEqualTo("requesterId", uid)
            )
        }
        runCatching {
            deleteQueryPages(
                db.collectionGroup("viewers").whereEqualTo("userId", uid)
            )
        }
        runCatching {
            deleteQueryPages(
                db.collectionGroup("notifications").whereEqualTo("senderId", uid)
            )
        }
        runCatching {
            deleteQueryPages(
                db.collectionGroup("shares").whereEqualTo("userId", uid)
            )
        }
    }

    /** Apne chat messages (+ apni media) aur apni calls (+ SDP/candidates). */
    private suspend fun purgeOwnChatAndCalls(uid: String) {
        while (true) {
            val convs = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .limit(25).get().await()
            if (convs.isEmpty) break
            var progressed = false
            for (conv in convs.documents) {
                while (true) {
                    val msgs = conv.reference.collection("messages")
                        .whereEqualTo("senderId", uid).limit(50).get().await()
                    if (msgs.isEmpty) break
                    for (msg in msgs.documents) {
                        deleteChatMessageMedia(uid, msg)
                        msg.reference.delete().await()
                        progressed = true
                    }
                }
                // Akela bacha member: conversation bhi saaf.
                @Suppress("UNCHECKED_CAST")
                val parts = (conv.get("participantUids") as? List<String>).orEmpty()
                if (parts == listOf(uid)) {
                    deleteCollectionPages(conv.reference.collection("messages"))
                    conv.reference.delete().await()
                    progressed = true
                }
            }
            if (!progressed) break
        }
        while (true) {
            val calls = db.collection("calls")
                .whereArrayContains("participantUids", uid)
                .limit(25).get().await()
            if (calls.isEmpty) break
            for (call in calls.documents) {
                deleteCollectionPages(call.reference.collection("candidates"))
                deleteCollectionPages(call.reference.collection("ice_marks"))
                call.reference.delete().await()
            }
        }
    }

    private suspend fun deleteChatMessageMedia(uid: String, msg: DocumentSnapshot) {
        val text = msg.getString("text").orEmpty()
        val imageId = AccountDeleteLogic.ownImageId(text, uid)
        val videoId = Regex("/tj_chatt/videos/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
            .find(text)?.groupValues?.getOrNull(1)
        if (imageId == null && videoId.isNullOrBlank()) return
        runCatching {
            withRefreshedTokenOn401 { token ->
                if (!videoId.isNullOrBlank()) {
                    cloudinaryClient.deleteVideoAssets(token, videoId, "both")
                }
                if (imageId != null) cloudinaryClient.deleteImageAsset(token, imageId)
            }
        }
    }

    /**
     * Own comments under other people's posts/videos/reels, deleted
     * with the same counter transaction as the normal delete path.
     * Comments under own content are already gone with the content.
     *
     * If the counter transaction fails — the parent has since become
     * private/friends-only or its author blocked this user, so the
     * parent get / contentCounterUpdateOk canViewDoc check is denied
     * — the comment is removed with a plain delete instead. That
     * plain delete is purge-only: this function runs solely inside
     * the account-delete flow, after step 1 created the tombstone
     * and deleted the profile, and the rules branch additionally
     * requires accountPurging() plus own authorship, so a living
     * account still cannot plain-delete a comment and skip the
     * counter. Accepted cost of the fallback: the parent's
     * commentsCount stays stale (one too high) because the counter
     * could not be touched; a leftover own comment after account
     * deletion would be worse. Cursor paging (not re-querying the
     * first page) means one comment that fails both writes cannot
     * block the comments behind it.
     */
    private suspend fun purgeOwnCommentsElsewhere(uid: String) {
        var lastDoc: DocumentSnapshot? = null
        while (true) {
            val page = try {
                // Composite COLLECTION_GROUP index
                // (authorId + createdAt) in firestore.indexes.json
                // serves this query. A single-field fieldOverride
                // cannot be used: Firestore Enterprise edition does
                // not support field index configuration (deploy
                // EXIT:1), only composite indexes in the indexes
                // array. orderBy matches the index exactly; every
                // comment doc carries createdAt (rules require it).
                var query = db.collectionGroup("comments")
                    .whereEqualTo("authorId", uid)
                    .orderBy("createdAt")
                    .limit(50)
                lastDoc?.let { query = query.startAfter(it) }
                query.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Collection-group query unavailable (index/rules):
                // do not block the whole account delete on it.
                return
            }
            if (page.isEmpty) return
            lastDoc = page.documents.last()
            for (doc in page.documents) {
                val parentRef = doc.reference.parent.parent ?: continue
                when (parentRef.parent.id) {
                    "posts", "videos", "reels" ->
                        AccountDeleteLogic.purgeWithFallback(
                            primary = { deleteCommentWithCounter(parentRef, doc.id) },
                            fallback = { doc.reference.delete().await() }
                        )
                    "live_streams" -> try {
                        doc.reference.delete().await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Leave it; remaining comments still purge.
                    }
                }
            }
            if (page.size() < 50) return
        }
    }

    private suspend fun deleteCommentWithCounter(
        parentRef: DocumentReference,
        commentId: String
    ) {
        db.runTransaction { tx ->
            val parentSnap = tx.get(parentRef)
            if (!parentSnap.exists()) {
                tx.delete(parentRef.collection("comments").document(commentId))
                return@runTransaction null
            }
            val count = parentSnap.getLong("commentsCount") ?: 0L
            tx.delete(parentRef.collection("comments").document(commentId))
            val updates = mutableMapOf<String, Any>(
                "lastDeletedCommentId" to commentId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (count > 0L) {
                updates["commentsCount"] = FieldValue.increment(-1)
            }
            tx.update(parentRef, updates)
            null
        }.await()
    }

    /**
     * Own liked_* markers: unlike properly (likesCount/reactionCounts
     * decremented in the same transaction) so other people's counts
     * stay honest. If the parent is already gone, just drop the marker.
     *
     * If the transaction fails — the parent has since become
     * private/friends-only or its author blocked this user, so the
     * parent get / counter update is denied — only the own liked
     * marker is plain-deleted instead (purge-only rules branch:
     * own marker + accountPurging(); a living account still cannot
     * drop a marker without the counter decrement). Accepted cost:
     * the parent's likesCount/reactionCounts stay stale (one too
     * high). If even the plain marker delete fails, the marker is
     * left for step 6, whose plain batch delete of liked_* is a
     * second attempt under the same purge rule; if that also fails
     * the flow stops before the Auth delete and can be re-run, so
     * nothing is orphaned silently. Cursor paging means one bad
     * parent cannot block the remaining markers or collections.
     */
    private suspend fun purgeOwnLikes(uid: String, likedCollection: String, parentCollection: String) {
        val likedRef = db.collection("users").document(uid).collection(likedCollection)
        var lastDoc: DocumentSnapshot? = null
        while (true) {
            var query = likedRef.orderBy(FieldPath.documentId()).limit(50)
            lastDoc?.let { query = query.startAfter(it) }
            val page = query.get().await()
            if (page.isEmpty) return
            lastDoc = page.documents.last()
            for (doc in page.documents) {
                val parentRef = db.collection(parentCollection).document(doc.id)
                val reaction = doc.getString("reaction").orEmpty()
                AccountDeleteLogic.purgeWithFallback(
                    primary = {
                        db.runTransaction { tx ->
                            val parentSnap = tx.get(parentRef)
                            tx.delete(doc.reference)
                            if (parentSnap.exists() &&
                                parentSnap.getString("authorId") != uid
                            ) {
                                val likes = parentSnap.getLong("likesCount") ?: 0L
                                val updates = mutableMapOf<String, Any>(
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                if (likes > 0L) {
                                    updates["likesCount"] = FieldValue.increment(-1)
                                }
                                if (reaction.isNotBlank()) {
                                    @Suppress("UNCHECKED_CAST")
                                    val counts = (parentSnap.get("reactionCounts")
                                        as? Map<String, Any>).orEmpty()
                                    val current =
                                        (counts[reaction] as? Number)?.toLong() ?: 0L
                                    if (current > 0L) {
                                        val next = counts.toMutableMap()
                                        next[reaction] = current - 1
                                        updates["reactionCounts"] = next
                                    }
                                }
                                if (updates.size > 1) {
                                    tx.update(parentRef, updates)
                                }
                            }
                            null
                        }.await()
                    },
                    fallback = { doc.reference.delete().await() }
                )
            }
            if (page.size() < 50) return
        }
    }

    private suspend fun deleteQueryPages(
        query: com.google.firebase.firestore.Query
    ) {
        while (true) {
            val page = query.limit(200).get().await()
            if (page.isEmpty) return
            deleteRefs(page.documents.map { it.reference })
            if (page.size() < 200) return
        }
    }

    private suspend fun deleteCollectionPages(
        collection: com.google.firebase.firestore.CollectionReference
    ) {
        while (true) {
            val page = collection.limit(200).get().await()
            if (page.isEmpty) return
            deleteRefs(page.documents.map { it.reference })
            if (page.size() < 200) return
        }
    }

    private suspend fun deleteRefs(refs: List<DocumentReference>) {
        for (chunk in AccountDeleteLogic.chunks(refs)) {
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private suspend fun <T> withRefreshedTokenOn401(
        block: suspend (String) -> T
    ): T {
        val user = auth.currentUser
            ?: throw IllegalStateException("Login khatam ho gaya. Dobara sign-in karo.")
        val first = user.getIdToken(false).await()?.token
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Login verify nahi hua. Dobara sign-in karo.")
        return try {
            block(first)
        } catch (e: CloudinaryHttpException) {
            if (e.statusCode != 401) throw e
            val refreshed = user.getIdToken(true).await()?.token
                ?.takeIf { it.isNotBlank() } ?: throw e
            block(refreshed)
        }
    }
}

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
import com.torjanan.tjchatt.data.model.ContentSearchTokens
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.ReactionPlanner
import com.torjanan.tjchatt.data.model.LikedPost
import com.torjanan.tjchatt.data.model.MediaUrls
import com.torjanan.tjchatt.data.model.ProfileSearchKeys
import com.torjanan.tjchatt.data.model.StoryExpiry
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
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
    // Fire-and-forget hygiene work (expired own stories, search-key backfill)
    // triggered from snapshot flows; never blocks the UI stream.
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val expiredStoryCleanupAttempted: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())
    private val searchKeyBackfillAttempted: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())
    private val contentTokenBackfillAttempted: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())
    private val ownStorySweepAttempted: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())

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
        /** Clear user-facing error when the server profile cannot be confirmed. */
        const val PROFILE_NOT_READY_MESSAGE =
            "Tumhara profile server par confirm nahi hua, is liye ye abhi " +
                "publish nahi ho sakta. Internet check karke dobara try karo."

        /** Shown when this uid has an account-delete tombstone. */
        const val ACCOUNT_DELETE_PENDING_MESSAGE =
            "Ye account delete ho raha hai ya delete adhoora reh gaya hai. " +
                "Settings se Account delete dobara chalao, ya sign out karo. " +
                "Isi login se naya profile nahi ban sakta."

        // Mirrors firestore.rules isValidAvatarSource: a profile avatar may
        // only be our Cloudinary tj_chatt/images delivery shape or a Google
        // account photo. Anything else (other hosts, over-long URLs) makes
        // the profile create reject, so it must be omitted, never sent.
        private val CLOUDINARY_AVATAR_REGEX =
            Regex("^https://res\\.cloudinary\\.com/\\S+/image/upload/\\S*tj_chatt/images/\\S+$")
        private val GOOGLE_AVATAR_REGEX =
            Regex("^https://[a-zA-Z0-9-]+\\.googleusercontent\\.com/\\S+$")

        fun isValidProfileAvatarSource(value: String?): Boolean {
            val url = value?.trim().orEmpty()
            return url.length in 1..1000 &&
                !url.any { it.isWhitespace() } &&
                (CLOUDINARY_AVATAR_REGEX.matches(url) || GOOGLE_AVATAR_REGEX.matches(url))
        }

        /** The avatar URL when rules would accept it, else empty (omit it). */
        fun validProfileAvatarOrEmpty(value: String?): String =
            value?.trim()?.takeIf { isValidProfileAvatarSource(it) }.orEmpty()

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
                // Invalid avatar host/length is omitted up front: sending it
                // would make the whole profile create reject in rules.
                avatarUrl = validProfileAvatarOrEmpty(photoUrl)
            )
        }
    }

    /**
     * Atomically claims handles/{handleLower} for [uid] and performs the
     * profile write in the same transaction. Throws [HandleTakenException]
     * (and writes nothing) when another user owns the handle. Releases the
     * previous claim when the handle changed and we owned it.
     */
    private suspend fun writeProfileWithHandleClaim(
        uid: String,
        newHandle: String,
        oldHandle: String?,
        writeProfile: (Transaction) -> Unit
    ) {
        val newLower = ProfileSearchKeys.handleLower(newHandle)
        val newRef = db.collection("handles").document(newLower)
        val oldLower = oldHandle?.takeIf { it.isNotBlank() }
            ?.let { ProfileSearchKeys.handleLower(it) }
            ?.takeIf { it != newLower && ProfileSearchKeys.isValidHandleLower(it) }
        val oldRef = oldLower?.let { db.collection("handles").document(it) }
        db.runTransaction { tx ->
            val newSnap = tx.get(newRef)
            val oldSnap = oldRef?.let { tx.get(it) }
            if (newSnap.exists() && newSnap.getString("uid") != uid) {
                throw HandleTakenException(newHandle)
            }
            if (!newSnap.exists()) {
                tx.set(
                    newRef,
                    mapOf(
                        "uid" to uid,
                        "handle" to newHandle,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (newSnap.getString("handle") != newHandle) {
                // Same owner, casing-only change.
                tx.update(newRef, mapOf("handle" to newHandle))
            }
            if (oldRef != null && oldSnap != null && oldSnap.exists() &&
                oldSnap.getString("uid") == uid
            ) {
                tx.delete(oldRef)
            }
            writeProfile(tx)
            null
        }.await()
    }

    private fun isHandleTakenError(e: Exception): Boolean =
        e is HandleTakenException ||
            e.cause is HandleTakenException ||
            e.message?.contains("already taken") == true

    /** True only when the server itself confirms the profile doc exists. */
    private suspend fun serverProfileExists(
        publicRef: com.google.firebase.firestore.DocumentReference
    ): Boolean = try {
        withTimeoutOrNull(5000L) {
            publicRef.get(Source.SERVER).await().exists()
        } ?: false
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    /**
     * Makes sure public_profiles/{uid} (and the private account doc) exist
     * on the SERVER. Honest result: a timeout or write error is a failure,
     * never a silent success — content creates are identity-locked to this
     * profile in rules, so pretending it exists only moves the rejection
     * to the post/video/reel/story/LIVE create. An avatar URL rules would
     * reject (invalid host/length) is omitted and the create retried
     * without it instead of failing the whole profile.
     */
    suspend fun ensureUserProfileInitialized(
        user: FirebaseUser,
        desiredName: String? = null,
        desiredHandle: String? = null
    ): Result<Unit> {
        val uid = user.uid
        val publicPath = "public_profiles/$uid"
        return try {
            val publicRef = db.collection("public_profiles").document(uid)
            // Server truth first. If the server cannot be reached we do not
            // guess from cache: creating blind could clash with a real
            // profile, and "not exists" from cache is exactly how a missing
            // profile used to slip through to a rejected content create.
            val existingPublic = try {
                withTimeoutOrNull(8000L) {
                    publicRef.get(Source.SERVER).await()
                } ?: throw IllegalStateException(PROFILE_NOT_READY_MESSAGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException(PROFILE_NOT_READY_MESSAGE, e)
            }

            // Account-delete tombstone: this uid is being deleted (or
            // a delete was interrupted). Never recreate/onboard a
            // profile here — rules block it anyway; surface the clear
            // resume-delete message instead of a stuck profile create.
            val tombstoneExists = try {
                withTimeoutOrNull(8000L) {
                    db.collection("deleted_accounts").document(uid)
                        .get(Source.SERVER).await().exists()
                } ?: throw IllegalStateException(PROFILE_NOT_READY_MESSAGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException(PROFILE_NOT_READY_MESSAGE, e)
            }
            if (tombstoneExists) {
                throw IllegalStateException(ACCOUNT_DELETE_PENDING_MESSAGE)
            }

            val defaults = buildDefaultProfile(user).let { base ->
                val wantedHandle = desiredHandle
                    ?.let { ProfileSearchKeys.normalizeHandle(it) }
                    ?.takeIf { !ProfileSearchKeys.isReservedHandle(it) }
                val wantedName = desiredName?.trim()?.take(60)
                    ?.takeIf { it.isNotBlank() && !ProfileSearchKeys.isReservedDisplayName(it) }
                base.copy(
                    displayName = wantedName ?: base.displayName,
                    handle = wantedHandle ?: base.handle
                )
            }
            val validAvatar = validProfileAvatarOrEmpty(defaults.avatarUrl)

            if (!existingPublic.exists()) {
                // Claim the handle and create the profile atomically. If the
                // generated handle is already owned by someone else, retry
                // with a longer uid suffix instead of stealing or failing.
                val candidates = listOf(
                    defaults.handle,
                    (defaults.handle + uid.drop(4).take(4)).take(32),
                    (defaults.handle + uid.drop(4).take(10)).take(32)
                ).distinct()
                var created = false
                var lastError: Exception? = null
                for (candidate in candidates) {
                    if (created) break
                    // First attempt carries the (pre-validated) avatar; if
                    // the create still rejects, retry the same candidate
                    // with the avatar omitted before giving up.
                    for (avatar in listOf(validAvatar, "").distinct()) {
                        val payload = mutableMapOf<String, Any>(
                            "userId" to uid,
                            "displayName" to defaults.displayName,
                            "handle" to candidate,
                            "handleLower" to ProfileSearchKeys.handleLower(candidate),
                            "nameLower" to ProfileSearchKeys.nameLower(defaults.displayName),
                            "bio" to defaults.bio,
                            "visibility" to if (user.isEmailVerified) "public" else "private",
                            "verifiedBadge" to false,
                            "onlineStatus" to "online",
                            // No stored profile counters: friends count comes
                            // from the aggregate count() over friendships;
                            // followers/following counts are not displayed.
                            // Rules keep the legacy fields optional so old
                            // docs/APKs keep working.
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (avatar.isNotBlank()) {
                            payload["avatarUrl"] = avatar
                        }
                        try {
                            val done = withTimeoutOrNull(8000L) {
                                writeProfileWithHandleClaim(uid, candidate, null) { tx ->
                                    tx.set(publicRef, payload)
                                }
                                true
                            }
                            if (done == true || serverProfileExists(publicRef)) {
                                // Only a completed write (or a server doc
                                // that appeared concurrently) counts.
                                created = true
                                break
                            }
                            lastError = IllegalStateException(PROFILE_NOT_READY_MESSAGE)
                            if (avatar.isBlank()) break
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            lastError = e
                            if (isHandleTakenError(e)) break
                            if (serverProfileExists(publicRef)) {
                                created = true
                                break
                            }
                            if (avatar.isBlank()) break
                            // else: loop retries with avatar omitted.
                        }
                    }
                }
                if (!created) {
                    throw IllegalStateException(
                        PROFILE_NOT_READY_MESSAGE,
                        lastError
                    )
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
                // Only a rules-valid avatar is backfilled; an invalid one
                // would reject the whole update (online status included).
                if (existingPublic.getString("avatarUrl").isNullOrBlank() && validAvatar.isNotBlank()) {
                    updates["avatarUrl"] = validAvatar
                }
                // Backfill lowercase search keys on own profile load.
                val desiredName = (updates["displayName"] as? String) ?: existingName
                val desiredNameLower = ProfileSearchKeys.nameLower(desiredName)
                if (desiredNameLower.isNotBlank() &&
                    existingPublic.getString("nameLower") != desiredNameLower
                ) {
                    updates["nameLower"] = desiredNameLower
                }
                val desiredHandle = (updates["handle"] as? String) ?: existingHandle
                val normalizedDesiredHandle = ProfileSearchKeys.normalizeHandle(desiredHandle)
                if (normalizedDesiredHandle != null &&
                    existingPublic.getString("handleLower") !=
                    ProfileSearchKeys.handleLower(normalizedDesiredHandle)
                ) {
                    updates["handleLower"] = ProfileSearchKeys.handleLower(normalizedDesiredHandle)
                }
                val updated = withTimeoutOrNull(8000L) {
                    try {
                        // Always verify/claim: a legacy profile may have
                        // search keys but no handles/ claim yet.
                        if (normalizedDesiredHandle != null) {
                            // Claim (or confirm) the handle in the same
                            // transaction as the profile update/backfill.
                            writeProfileWithHandleClaim(
                                uid, normalizedDesiredHandle, existingHandle
                            ) { tx -> tx.update(publicRef, updates) }
                        } else {
                            publicRef.update(updates).await()
                        }
                        true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Legacy duplicate handle owned by someone else (or a
                        // transient failure): never change/steal the handle,
                        // but still apply the non-handle updates. If even
                        // those fail, surface it instead of hiding it.
                        val safeUpdates = updates.filterKeys {
                            it != "handle" && it != "handleLower"
                        }
                        try {
                            publicRef.update(safeUpdates).await()
                            true
                        } catch (e2: CancellationException) {
                            throw e2
                        } catch (e2: Exception) {
                            throw IllegalStateException(PROFILE_NOT_READY_MESSAGE, e2)
                        }
                    }
                }
                if (updated != true) {
                    throw IllegalStateException(PROFILE_NOT_READY_MESSAGE)
                }
            }

            val privateRef = db.collection("users").document(uid).collection("private").document("account")
            // Server read: a cache miss must never trigger a set() that
            // would wipe blockedUserIds on the real account doc.
            val existingPrivate = try {
                withTimeoutOrNull(5000L) {
                    privateRef.get(Source.SERVER).await()
                } ?: throw IllegalStateException(PROFILE_NOT_READY_MESSAGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException(PROFILE_NOT_READY_MESSAGE, e)
            }
            if (!existingPrivate.exists()) {
                val privatePayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "darkMode" to false,
                    "notificationsEnabled" to true,
                    "language" to "English",
                    "blockedUserIds" to emptyList<String>(),
                    "visibility" to (existingPublic.getString("visibility") ?: "public"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.email?.takeIf { it.isNotBlank() }?.let { email ->
                    privatePayload["email"] = email.take(256)
                }
                val privateCreated = try {
                    withTimeoutOrNull(5000L) {
                        privateRef.set(privatePayload).await()
                        true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw IllegalStateException(PROFILE_NOT_READY_MESSAGE, e)
                }
                if (privateCreated != true) {
                    val confirmed = try {
                        withTimeoutOrNull(5000L) {
                            privateRef.get(Source.SERVER).await().exists()
                        } ?: false
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        false
                    }
                    if (!confirmed) {
                        throw IllegalStateException(PROFILE_NOT_READY_MESSAGE)
                    }
                }
            } else {
                // Keep the private/account visibility mirror in sync:
                // group-create rules read it (one doc per member).
                val profileVisibility =
                    existingPublic.getString("visibility") ?: "public"
                if (existingPrivate.getString("visibility") != profileVisibility) {
                    try {
                        withTimeoutOrNull(5000L) {
                            privateRef.update(
                                mapOf(
                                    "visibility" to profileVisibility,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    } catch (_: Exception) {
                        // Best effort; next profile load retries.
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

    /** Server copy of the own profile, or null when missing/unreachable. */
    private suspend fun fetchServerProfile(uid: String): PublicProfile? = try {
        val snap = withTimeoutOrNull(8000L) {
            db.collection("public_profiles").document(uid).get(Source.SERVER).await()
        }
        snap?.takeIf { it.exists() }?.let { doc ->
            try {
                doc.toObject(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } catch (_: Throwable) {
                null
            }?.copy(userId = uid)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /**
     * The identity gate for every content create. Rules identity-lock
     * posts/videos/reels/stories/LIVE/comments to the real
     * public_profiles doc, so creates must use the SERVER profile —
     * never the client-side fallback default profile. Fetches the server
     * profile first; when it is missing/incomplete, ensures (creates) it
     * and fetches again. Failure is a clear error and the caller must
     * not create anything.
     */
    suspend fun requireServerProfile(): Result<PublicProfile> {
        val user = auth.currentUser
            ?: return Result.failure(
                IllegalStateException("Pehle Google se sign in karo, phir dobara try karo.")
            )
        fun usable(profile: PublicProfile?): PublicProfile? =
            profile?.takeIf { it.displayName.isNotBlank() && it.handle.isNotBlank() }

        usable(fetchServerProfile(user.uid))?.let { return Result.success(it) }

        val ensureResult = ensureUserProfileInitialized(user)
        usable(fetchServerProfile(user.uid))?.let { return Result.success(it) }

        return Result.failure(
            ensureResult.exceptionOrNull() as? IllegalStateException
                ?: IllegalStateException(PROFILE_NOT_READY_MESSAGE)
        )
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
                            ?.also { profile ->
                                backfillSearchKeysIfMissing(uid, profile)
                                backfillOwnContentSearchTokens(uid)
                            }
                    } catch (_: Throwable) {
                        null
                    }
                }
                .logAndRethrow(uid, path, OperationType.GET)
        )
    }

    /**
     * Own-profile-load backfill: writes nameLower/handleLower (claiming the
     * handle if free) when a legacy profile is missing them. Runs at most
     * once per handle/name combination per app session; a handle owned by
     * someone else is left untouched (conflict surfaces on profile edit).
     */
    private fun backfillSearchKeysIfMissing(uid: String, profile: PublicProfile) {
        if (auth.currentUser?.uid != uid) return
        val normalizedHandle = ProfileSearchKeys.normalizeHandle(profile.handle) ?: return
        val wantHandleLower = ProfileSearchKeys.handleLower(normalizedHandle)
        val wantNameLower = ProfileSearchKeys.nameLower(profile.displayName)
        if (profile.handleLower == wantHandleLower && profile.nameLower == wantNameLower) return
        val attemptKey = "$uid|$wantHandleLower|$wantNameLower"
        if (!searchKeyBackfillAttempted.add(attemptKey)) return
        backgroundScope.launch {
            try {
                val updates = mutableMapOf<String, Any>(
                    "handleLower" to wantHandleLower,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (wantNameLower.isNotBlank()) updates["nameLower"] = wantNameLower
                writeProfileWithHandleClaim(uid, normalizedHandle, profile.handle) { tx ->
                    tx.update(db.collection("public_profiles").document(uid), updates)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Handle owned by another user or transient failure: leave
                // the profile as-is; edit-profile surfaces the conflict.
                try {
                    if (wantNameLower.isNotBlank() && profile.nameLower != wantNameLower) {
                        db.collection("public_profiles").document(uid).update(
                            mapOf(
                                "nameLower" to wantNameLower,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } catch (e2: CancellationException) {
                    throw e2
                } catch (_: Exception) {
                }
            }
        }
    }

    suspend fun getPublicProfile(uid: String): Result<PublicProfile?> {
        val path = "public_profiles/$uid"
        return try {
            requireUserId()
            val snap = db.collection("public_profiles").document(uid).get().await()
            val profile = try {
                snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } catch (_: Throwable) {
                null
            }?.let { it.copy(userId = it.userId.ifBlank { snap.id }) }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * One post by id, straight from the server — for notification /
     * Explore taps and saved posts that are older than the feed's
     * loaded pages. Rules still gate visibility: a private or deleted
     * post comes back null/failure, never leaked.
     */
    suspend fun getPostById(postId: String): Result<Post?> {
        val cleanId = postId.trim()
        if (cleanId.isBlank()) return Result.success(null)
        val path = "posts/$cleanId"
        return try {
            requireUserId()
            val snap = db.collection("posts").document(cleanId).get(Source.SERVER).await()
            val post = if (snap.exists()) {
                try {
                    snap.toObject(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Throwable) {
                    null
                }?.let { it.copy(id = it.id.ifBlank { snap.id }) }
            } else {
                null
            }
            Result.success(post)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Saved posts by id, newest first. Each id is fetched with its own
     * document get(), never a document-id whereIn list query: the posts
     * list rule requires canViewDoc(...) for every returned doc and
     * Firestore rules are not filters, so a list query over mixed
     * public/private saved ids fails PERMISSION_DENIED as a whole and
     * older saved posts never load. A single get() is checked per doc,
     * so a post that was deleted or turned private/friends-only is
     * skipped on its own and the rest still load. Rules stay strict.
     * Capped at 300 ids, 20 parallel reads, so a huge saved list
     * cannot fan out unbounded reads or burn quota in one burst.
     */
    suspend fun getPostsByIds(postIds: Collection<String>): Result<List<Post>> {
        val ids = postIds.map { it.trim() }.filter { it.isNotBlank() }
            .distinct().take(300)
        if (ids.isEmpty()) return Result.success(emptyList())
        return try {
            requireUserId()
            val found = mutableListOf<Post>()
            var firstHardFailure: Exception? = null
            for (chunk in ids.chunked(20)) {
                val outcomes = coroutineScope {
                    chunk.map { id ->
                        async<Pair<Post?, Exception?>> {
                            try {
                                val doc = db.collection("posts").document(id)
                                    .get(Source.SERVER).await()
                                if (!doc.exists()) {
                                    null
                                } else {
                                    try {
                                        doc.toObject(
                                            Post::class.java,
                                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                        )
                                    } catch (_: Throwable) {
                                        null
                                    }?.copy(id = doc.id)
                                } to null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                // PERMISSION_DENIED = post turned private or
                                // friends-only since it was saved: skip just
                                // this one. Anything else (offline etc.) is a
                                // real failure worth surfacing if nothing loaded.
                                val denied = e is FirebaseFirestoreException &&
                                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                                null to if (denied) null else e
                            }
                        }
                    }.awaitAll()
                }
                outcomes.forEach { (post, failure) ->
                    if (post != null) found.add(post)
                    if (failure != null && firstHardFailure == null) {
                        firstHardFailure = failure
                    }
                }
            }
            val hardFailure = firstHardFailure
            if (found.isEmpty() && hardFailure != null) {
                handleFirestoreError(hardFailure, OperationType.GET, "posts")
                Result.failure(hardFailure)
            } else {
                Result.success(
                    found.distinctBy { it.id }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "posts")
            Result.failure(e)
        }
    }

    /**
     * Honest accepted-friends count for any user via a server aggregate
     * count() over accepted friendships. Rules permit listing accepted
     * friendships (public social graph); pending requests stay private.
     */
    suspend fun countAcceptedFriends(uid: String): Result<Long> {
        val path = "friendships"
        return try {
            requireUserId()
            val snap = db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                .whereEqualTo("status", "accepted")
                .count()
                .get(AggregateSource.SERVER)
                .await()
            Result.success(snap.count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Server-side people search beyond the 100-profile directory: prefix
     * range queries on handleLower and nameLower (limit 50 each), merged
     * and de-duplicated with handle matches first.
     */
    suspend fun searchProfiles(rawQuery: String, limit: Int = 50): Result<List<PublicProfile>> {
        val path = "public_profiles"
        return try {
            requireUserId()
            val safeLimit = limit.coerceIn(1, 50)
            val handlePrefix = ProfileSearchKeys.handleQueryPrefix(rawQuery)
            val namePrefix = ProfileSearchKeys.nameQueryPrefix(rawQuery)
            if (handlePrefix == null && namePrefix == null) {
                return Result.success(emptyList())
            }
            suspend fun prefixQuery(field: String, prefix: String): List<PublicProfile> {
                val snap = db.collection("public_profiles")
                    .whereEqualTo("visibility", "public")
                    .whereGreaterThanOrEqualTo(field, prefix)
                    .whereLessThan(field, ProfileSearchKeys.prefixUpperBound(prefix))
                    .limit(safeLimit.toLong())
                    .get()
                    .await()
                return snap.toObjectsSafe(PublicProfile::class.java)
            }
            val byHandle = handlePrefix?.let { prefixQuery("handleLower", it) }.orEmpty()
            val byName = namePrefix?.let { prefixQuery("nameLower", it) }.orEmpty()
            // Exact user-ID search (placeholder promises ID): a direct
            // doc get, rules still enforce profile privacy.
            val exactId = rawQuery.trim().removePrefix("@")
            val byId = if (exactId.length >= 8 && exactId.all {
                    it.isLetterOrDigit() || it == '_' || it == '-'
                }
            ) {
                runCatching {
                    val doc = db.collection("public_profiles").document(exactId)
                        .get().await()
                    if (doc.exists()) listOfNotNull(profileFromDoc(doc)) else emptyList()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            Result.success(
                ProfileSearchKeys.mergeProfiles(listOf(byId, byHandle, byName), safeLimit)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Server-side search of PUBLIC posts by word-prefix token, newest
     * first — finds old posts beyond the loaded feed pages. The
     * visibility == 'public' constraint is what rules can prove, and
     * results are re-filtered against the real text so forged tokens
     * on a public doc cannot surface non-matching content.
     * Needs visibility+searchTokens+createdAt index.
     */
    suspend fun searchPublicPosts(
        rawQuery: String,
        limit: Int = ContentSearchTokens.SEARCH_PAGE_SIZE
    ): Result<List<Post>> {
        val path = "posts"
        return try {
            requireUserId()
            val token = ContentSearchTokens.queryToken(rawQuery)
                ?: return Result.success(emptyList())
            val snapshot = db.collection("posts")
                .whereEqualTo("visibility", ContentVisibility.PUBLIC)
                .whereArrayContains("searchTokens", token)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, ContentSearchTokens.SEARCH_PAGE_SIZE).toLong())
                .get().await()
            Result.success(
                snapshot.toObjectsSafe(Post::class.java).filter { post ->
                    ContentVisibility.normalize(post.visibility) ==
                        ContentVisibility.PUBLIC &&
                        ContentSearchTokens.matchesQuery(
                            rawQuery, post.authorName, post.authorHandle, post.content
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

    /**
     * One-time-per-session backfill of searchTokens on the signed-in
     * user's OWN posts/videos/reels (rules only let the author write
     * them, so other people's old content gains tokens when their own
     * app next opens). Public docs get tokens computed from their
     * stored text; friends/private docs get any stale tokens cleared.
     * Bounded scan (newest 500 per collection per session); docs that
     * already match are not rewritten.
     */
    private fun backfillOwnContentSearchTokens(uid: String) {
        if (auth.currentUser?.uid != uid) return
        if (!contentTokenBackfillAttempted.add(uid)) return
        backgroundScope.launch {
            val textFields = mapOf(
                "posts" to listOf("content"),
                "videos" to listOf("caption", "description"),
                "reels" to listOf("caption", "musicTitle", "musicArtist")
            )
            for ((collection, fields) in textFields) {
                try {
                    var cursor: DocumentSnapshot? = null
                    var scanned = 0
                    while (scanned < 500) {
                        var query = db.collection(collection)
                            .whereEqualTo("authorId", uid)
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(100)
                        if (cursor != null) query = query.startAfter(cursor)
                        val snap = query.get().await()
                        if (snap.isEmpty) break
                        scanned += snap.size()
                        cursor = snap.documents.lastOrNull()
                        val stale = snap.documents.mapNotNull { doc ->
                            val want = ContentSearchTokens.tokensFor(
                                doc.getString("visibility"),
                                doc.getString("authorName"),
                                doc.getString("authorHandle"),
                                *fields.map { doc.getString(it) }.toTypedArray()
                            )
                            @Suppress("UNCHECKED_CAST")
                            val have = (doc.get("searchTokens") as? List<*>)
                                ?.filterIsInstance<String>()
                            if (have == want) null else doc.reference to want
                        }
                        // Chunked batches; one invalid legacy doc must
                        // not poison the rest, so fall back per-doc.
                        for (chunk in stale.chunked(50)) {
                            try {
                                val batch = db.batch()
                                chunk.forEach { (ref, tokens) ->
                                    batch.update(
                                        ref,
                                        mapOf(
                                            "searchTokens" to tokens,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                                batch.commit().await()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                chunk.forEach { (ref, tokens) ->
                                    try {
                                        ref.update(
                                            mapOf(
                                                "searchTokens" to tokens,
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        ).await()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        // Legacy doc rules reject; leave it.
                                    }
                                }
                            }
                        }
                        if (snap.size() < 100) break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort hygiene; retried next session.
                }
            }
        }
    }

    fun observePublicProfiles(uid: String): Flow<PagedPage<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                // Most-recently-active first so the first page is
                // deterministic; older directory pages page past it with
                // startAfter. Needs visibility+updatedAt index.
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(PageSizes.PROFILES_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.PROFILES_FIRST) { doc ->
                        profileFromDoc(doc)
                    }.let { page ->
                        page.copy(items = page.items.distinctBy { it.userId })
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older directory page after [after] (no listener). */
    suspend fun loadOlderPublicProfiles(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<PublicProfile>> {
        val path = "public_profiles"
        return try {
            val snapshot = db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.PROFILES_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.PROFILES_OLDER) { doc ->
                    profileFromDoc(doc)
                }.let { page ->
                    page.copy(items = page.items.distinctBy { it.userId })
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /** Profile doc with userId resolved from the document id; null if unusable. */
    private fun profileFromDoc(doc: DocumentSnapshot): PublicProfile? {
        val profile = try {
            doc.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (_: Throwable) {
            null
        } ?: return null
        val resolvedUid = profile.userId.ifBlank { profile.id }
        return if (resolvedUid.isBlank()) null else profile.copy(userId = resolvedUid)
    }

    suspend fun refreshPublicProfiles(): Result<List<PublicProfile>> {
        val path = "public_profiles"
        return try {
            val currentUser = auth.currentUser
            currentUser?.let { ensureUserProfileInitialized(it) }
            val query = db.collection("public_profiles").whereEqualTo("visibility", "public")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(PageSizes.PROFILES_FIRST.toLong())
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
        avatarUrl: String? = null,
        accountVisibility: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            require(displayName.trim().length in 1..60) { "Name must be 1 to 60 characters." }
            val formattedHandle = ProfileSearchKeys.normalizeHandle(handle)
                ?: throw IllegalArgumentException(
                    "Handle must be @ plus 1-31 letters, numbers, dots, dashes or underscores."
                )
            require(bio.trim().length <= 220) { "Bio cannot exceed 220 characters." }

            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim(),
                "handle" to formattedHandle,
                "handleLower" to ProfileSearchKeys.handleLower(formattedHandle),
                "nameLower" to ProfileSearchKeys.nameLower(displayName),
                "bio" to bio.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Account privacy (public/friends/private). This is also the
            // default visibility for new content; existing content keeps
            // the visibility it was created with.
            if (accountVisibility != null) {
                require(ContentVisibility.isValid(accountVisibility)) {
                    "Account privacy must be public, friends or private."
                }
                updates["visibility"] = accountVisibility
            }
            // Avatar is a CDN URL only; clear stale legacy base64 so
            // every client renders the same photo.
            val validAvatarUrl = MediaUrls.validHttpsUrlOrNull(avatarUrl)
            if (avatarUrl != null && validAvatarUrl == null) {
                throw IllegalArgumentException("Avatar photo URL must be a valid https link.")
            }
            if (validAvatarUrl != null) {
                updates["avatarUrl"] = validAvatarUrl
                updates["avatarBase64"] = ""
            }
            val profileRef = db.collection("public_profiles").document(uid)
            val oldProfile = try {
                profileRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val oldHandle = oldProfile?.getString("handle")
            // Fake-official lock, changed identity only: an existing
            // owner's unchanged name/handle (Abdul included) is never
            // rejected, but a new official/support/admin pose is.
            if (displayName.trim() != oldProfile?.getString("displayName") &&
                ProfileSearchKeys.isReservedDisplayName(displayName)
            ) {
                throw IllegalArgumentException(
                    "Ye naam official/support jaisa hai, ye nahi rakh sakte. Apna asal naam likho."
                )
            }
            if (ProfileSearchKeys.handleLower(formattedHandle) !=
                oldHandle?.let { ProfileSearchKeys.handleLower(it) } &&
                ProfileSearchKeys.isReservedHandle(formattedHandle)
            ) {
                throw IllegalArgumentException(
                    "Ye handle official/support ke liye reserved hai. Dusra handle chuno."
                )
            }
            // Visibility mirror lock: account privacy changes update
            // private/account in the same transaction, so group rules
            // never read a stale public mirror (see firestore.rules).
            val privateRef = db.collection("users").document(uid)
                .collection("private").document("account")
            val privateExists = if (accountVisibility != null) {
                try {
                    privateRef.get(Source.SERVER).await().exists()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
            try {
                writeProfileWithHandleClaim(uid, formattedHandle, oldHandle) { tx ->
                    tx.update(profileRef, updates)
                    if (accountVisibility != null && privateExists) {
                        tx.update(
                            privateRef,
                            mapOf(
                                "visibility" to accountVisibility,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                if (e is HandleTakenException || e.cause is HandleTakenException) {
                    return Result.failure(
                        IllegalStateException(
                            "That handle is already taken. Choose another handle."
                        )
                    )
                }
                throw e
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Sets only the account privacy; see [updateMyProfile]. */
    suspend fun updateAccountVisibility(visibility: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            require(ContentVisibility.isValid(visibility)) {
                "Account privacy must be public, friends or private."
            }
            val privateRef = db.collection("users").document(uid)
                .collection("private").document("account")
            val privateExists = try {
                privateRef.get(Source.SERVER).await().exists()
            } catch (_: Exception) {
                false
            }
            val batch = db.batch()
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "visibility" to visibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (privateExists) {
                batch.update(
                    privateRef,
                    mapOf(
                        "visibility" to visibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                // Mirror must exist after a privacy change, so group
                // rules never read a missing/stale mirror for a
                // private account (private-group stranger lock).
                batch.set(
                    privateRef,
                    mapOf(
                        "userId" to uid,
                        "darkMode" to false,
                        "notificationsEnabled" to true,
                        "language" to "English",
                        "blockedUserIds" to emptyList<String>(),
                        "visibility" to visibility,
                        "createdAt" to FieldValue.serverTimestamp(),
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


    fun observeFeedPosts(uid: String): Flow<PagedPage<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.FEED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.FEED_FIRST) { doc ->
                        try {
                            doc.toObject(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /** One-shot older feed page after [after] (no listener). */
    suspend fun loadOlderFeedPosts(uid: String, after: DocumentSnapshot): Result<PagedPage<Post>> {
        val path = "posts"
        return try {
            val snapshot = db.collection("posts")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.FEED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.FEED_OLDER) { doc ->
                    try {
                        doc.toObject(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
     * One author's public posts, newest first (profile screen). Server
     * query by authorId — the global feed's first page must not decide
     * what a profile shows. Needs authorId+visibility+createdAt index.
     */
    fun observeAuthorPosts(
        uid: String,
        authorId: String,
        includeFriends: Boolean = false
    ): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.observeAuthorContent(
                collection = "posts",
                authorField = "authorId",
                uid = uid,
                authorId = authorId,
                includeFriends = includeFriends,
                limit = PageSizes.FEED_FIRST.toLong(),
                clazz = Post::class.java,
                idOf = { it.id },
                createdAtOf = { it.createdAt }
            ).logAndRethrow(uid, path)
        )
    }

    suspend fun fetchOlderAuthorPosts(
        uid: String, authorId: String, includeFriends: Boolean,
        afterCreatedAt: com.google.firebase.Timestamp
    ): Result<List<Post>> = try {
        Result.success(db.fetchOlderAuthorContent(
            "posts", "authorId", uid, authorId, includeFriends, afterCreatedAt,
            PageSizes.FEED_OLDER.toLong(), Post::class.java, { it.id }, { it.createdAt }
        ))
    } catch (e: CancellationException) { throw e }
    catch (e: Exception) { Result.failure(e) }

    /**
     * Friends-only posts from accepted friends + own friends/private
     * posts (first page; merged over the public feed by the ViewModel).
     * Query constraints prove the rules read lock; see PrivacyQueries.
     */
    fun observeFriendsFeedPosts(
        uid: String,
        friendIds: Collection<String>
    ): Flow<List<Post>> = db.observeFriendsAndOwnContent(
        collection = "posts",
        authorField = "authorId",
        uid = uid,
        friendIds = friendIds,
        limit = PageSizes.FEED_FIRST.toLong(),
        clazz = Post::class.java,
        idOf = { it.id },
        createdAtOf = { it.createdAt }
    )

    suspend fun fetchOlderFriendsFeedPosts(
        uid: String,
        friendIds: Collection<String>,
        afterCreatedAt: com.google.firebase.Timestamp
    ): List<Post> = db.fetchOlderFriendsAndOwnContent(
        collection = "posts", authorField = "authorId", uid = uid,
        friendIds = friendIds, afterCreatedAt = afterCreatedAt,
        limit = PageSizes.FEED_FIRST.toLong(), clazz = Post::class.java,
        idOf = { it.id }, createdAtOf = { it.createdAt }
    )

    /**
     * One author's public, unexpired stories, newest first (profile
     * screen). Needs authorId+visibility+createdAt index on stories.
     */
    fun observeAuthorStories(
        uid: String,
        authorId: String,
        includeFriends: Boolean = false
    ): Flow<List<Story>> = flow {
        val path = "stories"
        emitAll(
            db.observeAuthorContent(
                collection = "stories",
                authorField = "authorId",
                uid = uid,
                authorId = authorId,
                includeFriends = includeFriends,
                limit = PageSizes.STORIES_FIRST.toLong(),
                clazz = Story::class.java,
                idOf = { it.id },
                createdAtOf = { it.createdAt },
                createdAfter = StoryExpiry.queryCutoff(System.currentTimeMillis())
            ).map { stories ->
                val nowMs = System.currentTimeMillis()
                stories.filter { !StoryExpiry.isExpired(it, nowMs) }
            }.logAndRethrow(uid, path)
        )
    }

    /** Friends-only + own non-public stories, unexpired, newest first. */
    fun observeFriendsStories(
        uid: String,
        friendIds: Collection<String>
    ): Flow<List<Story>> = db.observeFriendsAndOwnContent(
        collection = "stories",
        authorField = "authorId",
        uid = uid,
        friendIds = friendIds,
        limit = PageSizes.STORIES_FIRST.toLong(),
        clazz = Story::class.java,
        idOf = { it.id },
        createdAtOf = { it.createdAt },
        createdAfter = StoryExpiry.queryCutoff(System.currentTimeMillis())
    ).map { stories ->
        val nowMs = System.currentTimeMillis()
        stories.filter { !StoryExpiry.isExpired(it, nowMs) }
    }

    /**
     * Liked posts, most-recently-liked first. First page is the
     * realtime listener (historic 1000 cap); older liked pages load
     * one-shot via [loadOlderLikedPosts] so likes beyond 1000 are
     * no longer invisible (and re-tapping them cannot double-count).
     */
    fun observeLikedPosts(uid: String): Flow<PagedPage<LikedPost>> = flow {
        val path = "users/$uid/liked_posts"
        emitAll(
            db.collection("users").document(uid).collection("liked_posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.LIKED_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.LIKED_FIRST) { doc ->
                        try {
                            doc.toObject(LikedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older liked-posts page after [after] (no listener). */
    suspend fun loadOlderLikedPosts(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<LikedPost>> {
        val path = "users/$uid/liked_posts"
        return try {
            val snapshot = db.collection("users").document(uid).collection("liked_posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.LIKED_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.LIKED_OLDER) { doc ->
                    try {
                        doc.toObject(LikedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createPost(
        author: PublicProfile,
        content: String,
        photoUrl: String? = null,
        // Null = account default (public_profiles.visibility).
        visibility: String? = null,
        allowShare: Boolean = true
    ): Result<Unit> {
        val docId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "posts/$docId"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim()
            val validPhotoUrl = MediaUrls.validHttpsUrlOrNull(photoUrl)
            if (photoUrl != null && validPhotoUrl == null) {
                throw IllegalArgumentException("Post photo URL must be a valid https link.")
            }
            require(trimmed.isNotEmpty() || validPhotoUrl != null) {
                "Write something or attach a photo to post."
            }
            require(trimmed.length <= 2000) { "Post cannot exceed 2000 characters." }
            // Identity lock: create only with the server-confirmed profile.
            val serverAuthor = requireServerProfile().getOrThrow()

            val resolvedVisibility = ContentVisibility.normalize(
                visibility ?: serverAuthor.visibility
            )
            val authorName = serverAuthor.displayName.ifBlank { "TJ User" }.take(60)
            val authorHandle = serverAuthor.handle.ifBlank { "@user" }.take(32)
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName,
                "authorHandle" to authorHandle,
                "content" to trimmed,
                "visibility" to resolvedVisibility,
                // Public-only search tokens (empty for friends/private).
                "searchTokens" to ContentSearchTokens.tokensFor(
                    resolvedVisibility, authorName, authorHandle, trimmed
                ),
                "allowShare" to allowShare,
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
            if (validPhotoUrl != null) {
                payload["photoUrl"] = validPhotoUrl
            }
            val batch = db.batch()
            batch.set(db.collection("posts").document(docId), payload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "post/$docId")
            batch.commit().await()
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
                sendNotification(
                    recipientId = item.authorId,
                    senderName = actorName,
                    type = "like",
                    title = "New Like",
                    body = "$actorName reacted ${(target ?: HeartReaction.RED).flowerEmoji} to your post",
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

    /**
     * Counts each user as a sharer at most once: the sharesCount increment
     * is tied in rules to creating posts/{id}/shares/{uid} in the same
     * transaction, so the counter cannot be forged by repeat updates.
     */
    suspend fun incrementPostShare(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(postId)
            val shareRef = postRef.collection("shares").document(uid)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                // Don't-share lock (rules enforce it too): a non-owner
                // share of an allowShare=false post counts nothing.
                val shareLocked = postSnap.exists() &&
                    postSnap.getBoolean("allowShare") == false &&
                    postSnap.getString("authorId") != uid
                if (!shareLocked && !tx.get(shareRef).exists()) {
                    tx.set(
                        shareRef,
                        mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        postRef,
                        mapOf(
                            "sharesCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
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

    /**
     * Change privacy of already-published own content. Collection is
     * allowlisted here and firestore.rules re-checks ownership +
     * valid visibility (author-update functions), so nobody can
     * loosen or tighten someone else's content. Stories have no
     * updatedAt field in their author-update rule, so it is omitted
     * there.
     */
    suspend fun updateContentPrivacy(
        collection: String,
        contentId: String,
        visibility: String,
        allowShare: Boolean
    ): Result<Unit> {
        val path = "$collection/$contentId"
        return try {
            requireUserId()
            require(collection in setOf("posts", "videos", "reels", "stories")) {
                "Unknown content type."
            }
            require(ContentVisibility.isValid(visibility)) { "Invalid visibility." }
            require(contentId.isNotBlank()) { "Missing content id." }
            val updates = mutableMapOf<String, Any>(
                "visibility" to visibility,
                "allowShare" to allowShare
            )
            if (collection != "stories") {
                updates["updatedAt"] = FieldValue.serverTimestamp()
                // Search tokens follow privacy in the SAME write:
                // public gains tokens from the stored text, friends /
                // private clears them so the doc leaves server search
                // immediately. If the read fails while going public,
                // tokens stay as-is and the own-content backfill
                // repairs them next session; going non-public always
                // clears, read or no read.
                if (visibility != ContentVisibility.PUBLIC) {
                    updates["searchTokens"] = emptyList<String>()
                } else {
                    val fields = when (collection) {
                        "posts" -> listOf("content")
                        "videos" -> listOf("caption", "description")
                        else -> listOf("caption", "musicTitle", "musicArtist")
                    }
                    val snap = runCatching {
                        db.collection(collection).document(contentId).get().await()
                    }.getOrNull()
                    if (snap != null && snap.exists()) {
                        updates["searchTokens"] = ContentSearchTokens.tokensFor(
                            visibility,
                            snap.getString("authorName"),
                            snap.getString("authorHandle"),
                            *fields.map { snap.getString(it) }.toTypedArray()
                        )
                    }
                }
            }
            db.collection(collection).document(contentId).update(updates).await()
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
            val uid = requireUserId()
            val postRef = db.collection("posts").document(postId)
            val snap = postRef.get().await()
            val photoUrl = snap.getString("photoUrl").orEmpty()
            // Deleting flag pehle: dusron ke liye band, phir comments/shares
            // saaf karne ki rules ijazat milti hai (orphan nahi bachega).
            if (snap.getBoolean("deleting") != true) {
                postRef.update(mapOf("deleting" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            // Comments/shares subcollections first (bounded batches),
            // then the post doc, then the Cloudinary photo so the raw
            // link dies with the post like story/video/reel delete.
            for (sub in listOf("comments", "shares")) {
                while (true) {
                    val page = postRef.collection(sub).limit(200).get().await()
                    if (page.isEmpty) break
                    val batch = db.batch()
                    page.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                    if (page.size() < 200) break
                }
            }
            postRef.delete().await()
            val imageId = Regex("/tj_chatt/images/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
                .find(photoUrl)?.groupValues?.getOrNull(1)
            if (!imageId.isNullOrBlank()) {
                runCatching {
                    withRefreshedTokenOn401 { token ->
                        cloudinaryClient.deleteImageAsset(token, imageId)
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

    fun observeComments(uid: String, postId: String): Flow<PagedPage<PostComment>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.COMMENTS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.COMMENTS_FIRST) { doc ->
                        try {
                            doc.toObject(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /** One-shot older comments page after [after] (no listener). */
    suspend fun loadOlderComments(
        uid: String,
        postId: String,
        after: DocumentSnapshot
    ): Result<PagedPage<PostComment>> {
        val path = "posts/$postId/comments"
        return try {
            val snapshot = db.collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.COMMENTS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.COMMENTS_OLDER) { doc ->
                    try {
                        doc.toObject(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
            val serverAuthor = requireServerProfile().getOrThrow()

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "postVisibility" to ContentVisibility.normalize(post.visibility),
                    "postAuthorId" to post.authorId,
                    "authorId" to uid,
                    "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                    "authorHandle" to serverAuthor.handle.ifBlank { "@user" }.take(32),
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    // Rules tie the +1 to this exact new comment doc.
                    "lastCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_COMMENT, "post/${post.id}/$commentId")
            batch.commit().await()

            if (post.authorId != uid && post.authorId.isNotBlank()) {
                sendNotification(
                    recipientId = post.authorId,
                    senderName = serverAuthor.displayName.ifBlank { "Someone" },
                    type = "comment",
                    title = "New Comment",
                    body = "${serverAuthor.displayName} commented on your post",
                    targetId = post.id,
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

    suspend fun deletePostComment(postId: String, commentId: String): Result<Unit> {
        val path = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            val postRef = db.collection("posts").document(postId)
            db.runTransaction { tx ->
                val count = tx.get(postRef).getLong("commentsCount") ?: 0L
                tx.delete(postRef.collection("comments").document(commentId))
                val updates = mutableMapOf<String, Any>(
                    "lastDeletedCommentId" to commentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (count > 0L) {
                    updates["commentsCount"] = FieldValue.increment(-1)
                }
                tx.update(postRef, updates)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeStories(uid: String): Flow<PagedPage<Story>> = flow {
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                // Expired-story lock: non-author list must prove the
                // 24h window in the query (rules are not filters).
                .whereGreaterThan(
                    "createdAt",
                    StoryExpiry.queryCutoff(System.currentTimeMillis())
                )
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.STORIES_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    val nowMs = System.currentTimeMillis()
                    val page = snapshot.toPagedPage(PageSizes.STORIES_FIRST) { doc ->
                        try {
                            doc.toObject(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    // Stories expire after 24h: never show expired ones, and
                    // clean up our own expired story docs in the background.
                    cleanupOwnExpiredStories(uid, page.items, nowMs)
                    sweepOwnExpiredStories(uid, nowMs)
                    storyPageWithinWindow(page, nowMs)
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older stories page after [after] (no listener). */
    suspend fun loadOlderStories(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<Story>> {
        val path = "stories"
        return try {
            val snapshot = db.collection("stories")
                .whereEqualTo("visibility", "public")
                .whereGreaterThan(
                    "createdAt",
                    StoryExpiry.queryCutoff(System.currentTimeMillis())
                )
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.STORIES_OLDER.toLong())
                .get().await()
            val page = snapshot.toPagedPage(PageSizes.STORIES_OLDER) { doc ->
                try {
                    doc.toObject(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Throwable) {
                    null
                }
            }
            Result.success(storyPageWithinWindow(page, System.currentTimeMillis()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Drop expired stories from a raw page and stop paging once the
     * page's oldest story is expired: createdAt DESC means every older
     * story is expired too, so further pages would only fetch dead docs.
     */
    private fun storyPageWithinWindow(page: PagedPage<Story>, nowMs: Long): PagedPage<Story> {
        val oldestAt = page.items.mapNotNull { it.createdAt }.minOrNull()
        return page.copy(
            items = page.items
                .filter { !StoryExpiry.isExpired(it, nowMs) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            hasMore = olderWithinWindow(
                rawHasMore = page.hasMore,
                oldestAt = oldestAt,
                windowStartMs = nowMs - StoryExpiry.STORY_TTL_MS
            )
        )
    }

    private fun cleanupOwnExpiredStories(uid: String, stories: List<Story>, nowMs: Long) {
        // Only the 20 actually attempted are marked; the rest retry
        // on the next snapshot instead of being stranded all session.
        val ownExpired = stories.filter {
            it.authorId == uid && StoryExpiry.isExpired(it, nowMs) &&
                it.id !in expiredStoryCleanupAttempted
        }.take(20)
        if (ownExpired.isEmpty()) return
        ownExpired.forEach { expiredStoryCleanupAttempted.add(it.id) }
        backgroundScope.launch {
            ownExpired.forEach { story ->
                try {
                    // deleteStory also removes Cloudinary video assets.
                    deleteStory(story)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Friends/private own stories never appear in the public query, so
     *  sweep by authorId once per session or they would live forever. */
    private fun sweepOwnExpiredStories(uid: String, nowMs: Long) {
        if (!ownStorySweepAttempted.add(uid)) return
        backgroundScope.launch {
            try {
                val snap = db.collection("stories")
                    .whereEqualTo("authorId", uid)
                    .limit(50)
                    .get().await()
                val own = snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                cleanupOwnExpiredStories(uid, own, nowMs)
            } catch (_: Exception) {
                ownStorySweepAttempted.remove(uid)
            }
        }
    }

    suspend fun createStory(
        author: PublicProfile,
        caption: String,
        backgroundHex: String,
        photoUrl: String? = null,
        visibility: String? = null,
        allowShare: Boolean = true
    ): Result<Unit> {
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "stories/$storyId"
        return try {
            val uid = requireUserId()
            val trimmed = caption.trim()
            val validPhotoUrl = MediaUrls.validHttpsUrlOrNull(photoUrl)
            if (photoUrl != null && validPhotoUrl == null) {
                throw IllegalArgumentException("Story photo URL must be a valid https link.")
            }
            require(trimmed.isNotEmpty() || validPhotoUrl != null) {
                "Add text or a photo to share your story."
            }
            require(trimmed.length <= 300) { "Story caption cannot exceed 300 characters." }
            val serverAuthor = requireServerProfile().getOrThrow()

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                "caption" to trimmed,
                "backgroundHex" to backgroundHex.take(7),
                "visibility" to ContentVisibility.normalize(
                    visibility ?: serverAuthor.visibility
                ),
                "allowShare" to allowShare,
                "viewersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (serverAuthor.avatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = serverAuthor.avatarUrl.take(1000)
            }
            if (validPhotoUrl != null) {
                payload["photoUrl"] = validPhotoUrl
            }
            val batch = db.batch()
            batch.set(db.collection("stories").document(storyId), payload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "story/$storyId")
            batch.commit().await()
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
        onProgress: (VideoUploadState.Uploading) -> Unit = {},
        visibility: String? = null,
        allowShare: Boolean = true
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
            // Gate before uploading: no orphan Cloudinary asset when the
            // server profile cannot be confirmed.
            val serverAuthor = requireServerProfile().getOrThrow()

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
            onProgress(
                VideoUploadState.Uploading(
                    progress = 0.08f,
                    bytesTransferred = 0L,
                    totalBytes = metadata.fileSizeBytes,
                    stageLabel = if (hd) "Uploading HD Story video..." else "Uploading Story video..."
                )
            )
            val videoAsset = cloudinaryClient.uploadContentUriWithFreshGrant(
                context = context.applicationContext,
                signGrant = {
                    withRefreshedTokenOn401(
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
                },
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
                "authorName" to serverAuthor.displayName.ifBlank { "TJ User" }.take(60),
                "caption" to trimmed,
                "backgroundHex" to backgroundHex.take(7),
                "videoUrl" to videoAsset.secureUrl.take(2048),
                "storagePath" to videoAsset.publicId.take(256),
                "mimeType" to metadata.mimeType.take(64),
                "fileSizeBytes" to resolvedFileSize,
                "durationMs" to resolvedDurationMs,
                "visibility" to ContentVisibility.normalize(
                    visibility ?: serverAuthor.visibility
                ),
                "allowShare" to allowShare,
                "viewersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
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
            batch.set(db.collection("stories").document(storyId), payload)
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_CONTENT, "story/$storyId")
            batch.commit().await()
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

            // Photo story: remove the Cloudinary image too, or the raw
            // link keeps working after the story is gone.
            val photoImageId = Regex("/tj_chatt/images/${Regex.escape(uid)}/([A-Za-z0-9_-]+)")
                .find(story.photoUrl)?.groupValues?.getOrNull(1)
            if (!photoImageId.isNullOrBlank()) {
                runCatching {
                    withRefreshedTokenOn401 { activeToken ->
                        cloudinaryClient.deleteImageAsset(activeToken, photoImageId)
                    }
                }
            }

            val storyRef = db.collection("stories").document(story.id)
            val storySnap = storyRef.get().await()
            if (storySnap.exists() && storySnap.getBoolean("deleting") != true) {
                storyRef.update(mapOf("deleting" to true)).await()
            }
            while (true) {
                val page = storyRef.collection("viewers").limit(200).get().await()
                if (page.isEmpty) break
                val batch = db.batch()
                page.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
                if (page.size() < 200) break
            }
            storyRef.delete().await()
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

    /**
     * Counts each viewer once (author excluded, expired stories ignored):
     * the viewersCount increment is tied in rules to creating
     * stories/{id}/viewers/{uid} in the same transaction.
     */
    suspend fun markStoryViewed(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            val uid = requireUserId()
            val storyRef = db.collection("stories").document(storyId)
            val viewerRef = storyRef.collection("viewers").document(uid)
            db.runTransaction { tx ->
                val storySnap = tx.get(storyRef)
                if (storySnap.exists() &&
                    storySnap.getString("authorId") != uid &&
                    !StoryExpiry.isExpired(
                        storySnap.getTimestamp("createdAt")?.toDate()?.time,
                        System.currentTimeMillis()
                    ) &&
                    !tx.get(viewerRef).exists()
                ) {
                    tx.set(
                        viewerRef,
                        mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        storyRef,
                        mapOf("viewersCount" to FieldValue.increment(1))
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

    fun observeFriendships(uid: String): Flow<PagedPage<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                // Most-recently-updated first so the first page keeps the
                // newest friendships/requests; older ones page past it
                // with startAfter. Rules require updatedAt on every
                // friendship doc. Needs participantUids+updatedAt index.
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(PageSizes.FRIENDSHIPS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.FRIENDSHIPS_FIRST) { doc ->
                        try {
                            doc.toObject(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Throwable) {
                            null
                        }
                    }.let { page ->
                        page.copy(
                            items = page.items
                                .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                        )
                    }
                }
                .logAndRethrow(uid, path)
        )
    }

    /** One-shot older friendships page after [after] (no listener). */
    suspend fun loadOlderFriendships(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<Friendship>> {
        val path = "friendships"
        return try {
            val snapshot = db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.FRIENDSHIPS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.FRIENDSHIPS_OLDER) { doc ->
                    try {
                        doc.toObject(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
            val batch = db.batch()
            batch.set(
                db.collection("friendships").document(friendshipId),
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
            )
            RateLimitMarker.addToBatch(db, batch, uid, RateLimitMarker.BUCKET_FRIEND, friendshipId)
            batch.commit().await()

            sendNotification(
                recipientId = target.userId,
                senderName = me.displayName.ifBlank { "TJ User" },
                type = "friend_request",
                title = "Friend Request",
                body = "${me.displayName} sent you a friend request",
                targetId = uid,
                eventId = friendshipId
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
                targetId = uid,
                eventId = listOf(uid, friendship.requesterId).sorted().joinToString("_")
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Block severs ties: friendship + follows both ways deleted, so a
     *  blocked former friend loses friends-only access immediately. */
    suspend fun severTiesOnBlock(targetUid: String) {
        try {
            val uid = requireUserId()
            if (uid == targetUid) return
            val pair = listOf(uid, targetUid).sorted()
            val batch = db.batch()
            batch.delete(db.collection("friendships").document("${pair[0]}_${pair[1]}"))
            batch.delete(db.collection("follows").document("${uid}_$targetUid"))
            batch.delete(db.collection("follows").document("${targetUid}_$uid"))
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort: rules also block friends-visibility/like/share
            // for blocked users even if this cleanup fails offline.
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

    fun observeNotifications(uid: String): Flow<PagedPage<AppNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PageSizes.NOTIFICATIONS_FIRST.toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toPagedPage(PageSizes.NOTIFICATIONS_FIRST) { doc ->
                        try {
                            doc.toObject(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    /** One-shot older notifications page after [after] (no listener). */
    suspend fun loadOlderNotifications(
        uid: String,
        after: DocumentSnapshot
    ): Result<PagedPage<AppNotification>> {
        val path = "users/$uid/notifications"
        return try {
            val snapshot = db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(PageSizes.NOTIFICATIONS_OLDER.toLong())
                .get().await()
            Result.success(
                snapshot.toPagedPage(PageSizes.NOTIFICATIONS_OLDER) { doc ->
                    try {
                        doc.toObject(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
            val failure = lastFailure
            if (failure != null && unreadIds.size == 1) Result.failure(failure)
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
        targetId: String = "",
        eventId: String = ""
    ): Result<Unit> {
        // S3: deterministic id per real event — one notification per event,
        // rules verify the event doc exists and matches sender/recipient.
        val notifId = if (eventId.isNotBlank()) "n_${type}_$eventId".take(128)
            else "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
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
            if (eventId.isNotBlank()) {
                payload["eventId"] = eventId.take(128)
            }
            // Resurrection lock: notification + sender marker in one
            // batch. A repeat of the same event (re-like, re-request)
            // fails on the existing marker and no badge revives; the
            // Result failure is ignored by callers by design.
            val batch = db.batch()
            batch.set(
                db.collection("users").document(recipientId)
                    .collection("notifications").document(notifId),
                payload
            )
            NotificationMark.addToBatch(
                db, batch, uid, recipientId, notifId, type, eventId
            )
            batch.commit().await()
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

/** Thrown when a handle claim doc is owned by a different user. */
class HandleTakenException(handle: String) :
    IllegalStateException("Handle $handle is already taken.")

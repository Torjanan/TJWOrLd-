package com.torjanan.tjchatt.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.torjanan.tjchatt.data.model.ContentVisibility
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Privacy-aware list queries. Firestore rules are NOT filters: a list
 * query is only allowed when its constraints prove every returned doc
 * passes the read lock (owner, or public, or friends with an accepted
 * friendship). So friends/private content is never fetched with a bare
 * visibility query; it is fetched per author set the viewer is
 * entitled to:
 *
 *  - friends feed: authorId in [accepted friend ids, chunks of 30]
 *    AND visibility == 'friends'
 *  - own non-public: authorId == uid AND visibility in [friends, private]
 *  - profile: authorId == X AND visibility == public (stranger),
 *    plus visibility == friends when X is an accepted friend, or no
 *    visibility constraint at all on the owner's own profile.
 *
 * The public feed query (visibility == 'public') is unchanged and
 * paginates as before; these flows supply the first page of
 * friends/own content merged on top by the ViewModel. A chunk query
 * that fails (e.g. a friendship was just removed, so rules no longer
 * prove it) emits empty instead of killing the whole feed.
 */

internal fun <T> DocumentSnapshot.toObjectOrNull(clazz: Class<T>): T? = try {
    toObject(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
} catch (_: Throwable) {
    null
}

internal fun <T> Query.observePrivacyList(
    clazz: Class<T>,
    swallowErrors: Boolean = false
): Flow<List<T>> {
    val upstream = snapshots().map { snapshot ->
        snapshot.documents.mapNotNull { it.toObjectOrNull(clazz) }
    }
    return if (!swallowErrors) {
        upstream
    } else {
        upstream.catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
    }
}

internal fun <T> mergePrivacyLists(
    lists: List<List<T>>,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?
): List<T> = lists.flatten()
    .distinctBy { idOf(it).ifBlank { System.identityHashCode(it).toString() } }
    .sortedByDescending { createdAtOf(it) ?: Timestamp(0, 0) }

/**
 * Friends-only content from accepted friends plus the viewer's own
 * friends/private content, newest first. [statusEquals] adds an extra
 * equality constraint (LIVE: status == 'live').
 */
internal fun <T> FirebaseFirestore.observeFriendsAndOwnContent(
    collection: String,
    authorField: String,
    uid: String,
    friendIds: Collection<String>,
    limit: Long,
    clazz: Class<T>,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?,
    statusEquals: String? = null,
    // Non-own cutoff (stories: 24h expiry lock in rules). Applied to
    // friend chunks only; the own query proves via authorId == uid.
    createdAfter: Timestamp? = null
): Flow<List<T>> {
    val queries = mutableListOf<Flow<List<T>>>()
    val chunks = ContentVisibility.friendIdChunks(friendIds)
    // Quota lock: dost zyada hon to har chunk poora limit na parhay —
    // kul friends reads limit ke aas paas rahen (kam se kam 10/chunk
    // taake har dost ki nayi post phir bhi nazar aye).
    val perChunkLimit = if (chunks.size <= 1) limit
        else maxOf(10L, limit / chunks.size)
    for (chunk in chunks) {
        var query = collection(collection)
            .whereIn(authorField, chunk)
            .whereEqualTo("visibility", ContentVisibility.FRIENDS)
        if (statusEquals != null) {
            query = query.whereEqualTo("status", statusEquals)
        }
        if (createdAfter != null) {
            query = query.whereGreaterThan("createdAt", createdAfter)
        }
        queries += query
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(perChunkLimit)
            .observePrivacyList(clazz, swallowErrors = true)
    }
    var ownQuery = collection(collection)
        .whereEqualTo(authorField, uid)
        .whereIn(
            "visibility",
            listOf(ContentVisibility.FRIENDS, ContentVisibility.PRIVATE)
        )
    if (statusEquals != null) {
        ownQuery = ownQuery.whereEqualTo("status", statusEquals)
    }
    queries += ownQuery
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(limit)
        .observePrivacyList(clazz, swallowErrors = true)

    return combine(queries) { lists ->
        mergePrivacyLists(lists.toList(), idOf, createdAtOf)
    }
}

/**
 * One author's content for a profile screen, privacy-aware: own
 * profile sees everything, an accepted friend also sees friends-only,
 * everyone else public only.
 */
internal fun <T> FirebaseFirestore.observeAuthorContent(
    collection: String,
    authorField: String,
    uid: String,
    authorId: String,
    includeFriends: Boolean,
    limit: Long,
    clazz: Class<T>,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?,
    // Non-own cutoff (stories: 24h expiry lock in rules).
    createdAfter: Timestamp? = null
): Flow<List<T>> {
    fun authorQuery(visibility: String?): Flow<List<T>> {
        var query = collection(collection).whereEqualTo(authorField, authorId)
        if (visibility != null) {
            query = query.whereEqualTo("visibility", visibility)
        }
        if (createdAfter != null && authorId != uid) {
            query = query.whereGreaterThan("createdAt", createdAfter)
        }
        return query
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .observePrivacyList(clazz)
    }
    return when {
        authorId == uid -> authorQuery(null)
        includeFriends -> combine(
            authorQuery(ContentVisibility.PUBLIC),
            authorQuery(ContentVisibility.FRIENDS)
        ) { public, friends ->
            mergePrivacyLists(listOf(public, friends), idOf, createdAtOf)
        }
        else -> authorQuery(ContentVisibility.PUBLIC)
    }
}

/** Empty friends/own stream used before friendships load. */
internal fun <T> emptyPrivacyFlow(): Flow<List<T>> = flowOf(emptyList())


/**
 * Older page of one author's content (profile load-more), same
 * privacy-aware query shapes as [observeAuthorContent]. Cursor is the
 * oldest loaded createdAt; equal-timestamp items may repeat and are
 * deduped by the caller.
 */
internal suspend fun <T> FirebaseFirestore.fetchOlderAuthorContent(
    collection: String,
    authorField: String,
    uid: String,
    authorId: String,
    includeFriends: Boolean,
    afterCreatedAt: Timestamp,
    limit: Long,
    clazz: Class<T>,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?
): List<T> {
    suspend fun authorPage(visibility: String?): List<T> {
        var query = collection(collection).whereEqualTo(authorField, authorId)
        if (visibility != null) query = query.whereEqualTo("visibility", visibility)
        val snap = query
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .startAfter(afterCreatedAt)
            .limit(limit)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toObjectOrNull(clazz) }
    }
    return when {
        authorId == uid -> authorPage(null)
        includeFriends -> mergePrivacyLists(
            listOf(authorPage(ContentVisibility.PUBLIC), authorPage(ContentVisibility.FRIENDS)),
            idOf, createdAtOf
        )
        else -> authorPage(ContentVisibility.PUBLIC)
    }
}

/**
 * Older friends/own page (feed load-more), same query shapes as
 * [observeFriendsAndOwnContent] with a createdAt cursor.
 */
internal suspend fun <T> FirebaseFirestore.fetchOlderFriendsAndOwnContent(
    collection: String,
    authorField: String,
    uid: String,
    friendIds: Collection<String>,
    afterCreatedAt: Timestamp,
    limit: Long,
    clazz: Class<T>,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?
): List<T> {
    suspend fun page(query: Query): List<T> = try {
        val snap = query
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .startAfter(afterCreatedAt)
            .limit(limit)
            .get()
            .await()
        snap.documents.mapNotNull { it.toObjectOrNull(clazz) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }
    val lists = mutableListOf<List<T>>()
    for (chunk in ContentVisibility.friendIdChunks(friendIds)) {
        lists += page(
            collection(collection)
                .whereIn(authorField, chunk)
                .whereEqualTo("visibility", ContentVisibility.FRIENDS)
        )
    }
    lists += page(
        collection(collection)
            .whereEqualTo(authorField, uid)
            .whereIn(
                "visibility",
                listOf(ContentVisibility.FRIENDS, ContentVisibility.PRIVATE)
            )
    )
    return mergePrivacyLists(lists, idOf, createdAtOf)
}

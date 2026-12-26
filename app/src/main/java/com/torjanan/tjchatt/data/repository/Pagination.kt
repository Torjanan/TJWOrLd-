package com.torjanan.tjchatt.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Cursor pagination shared by feed / messages / comments style streams.
 *
 * Model: the FIRST page stays a realtime Firestore listener exactly as
 * before (same query, same limit — one bounded listener per stream).
 * Older pages are fetched one-shot with `startAfter(lastDocument)` only
 * when the UI asks (scroll near the end / top), so no extra listeners
 * are ever opened. Older items are static snapshots; if an item is also
 * in the live page, the live copy wins in the merge.
 */
data class PagedPage<T>(
    val items: List<T>,
    /** Oldest document of this page (query order is createdAt DESC). */
    val lastDocument: DocumentSnapshot?,
    /** True when the page came back full, so older docs may exist. */
    val hasMore: Boolean
)

/** First-page (live listener) sizes — unchanged from pre-pagination. */
object PageSizes {
    const val FEED_FIRST = 50
    const val FEED_OLDER = 50
    const val NOTIFICATIONS_FIRST = 50
    const val NOTIFICATIONS_OLDER = 50
    const val MESSAGES_FIRST = 200
    const val MESSAGES_OLDER = 100
    const val COMMENTS_FIRST = 200
    const val COMMENTS_OLDER = 100
    const val PROFILES_FIRST = 100
    const val PROFILES_OLDER = 100
    const val CONVERSATIONS_FIRST = 100
    const val CONVERSATIONS_OLDER = 100
    const val STORIES_FIRST = 50
    const val STORIES_OLDER = 50
    const val FRIENDSHIPS_FIRST = 500
    const val FRIENDSHIPS_OLDER = 500

    /** Memory guard: stop paging once this many older items are held. */
    const val MAX_OLDER_ITEMS = 1000
}

/** Build a [PagedPage] from a snapshot whose query is createdAt DESC. */
fun <T> QuerySnapshot.toPagedPage(pageSize: Int, mapper: (DocumentSnapshot) -> T?): PagedPage<T> =
    PagedPage(
        items = documents.mapNotNull(mapper),
        lastDocument = documents.lastOrNull(),
        hasMore = size() >= pageSize
    )

/**
 * Merge the live first page with fetched older pages.
 * Dedupes by id (live copy wins — it is fresher), keeps blank-id items
 * instead of collapsing them, and sorts by (createdAt, id) so equal
 * timestamps still have a stable order matching Firestore's implicit
 * document-id tiebreak.
 */
fun <T> mergePagedItems(
    live: List<T>,
    older: List<T>,
    ascending: Boolean,
    idOf: (T) -> String,
    createdAtOf: (T) -> Timestamp?
): List<T> {
    if (older.isEmpty()) return live
    val byKey = LinkedHashMap<String, T>()
    older.forEachIndexed { index, item ->
        val id = idOf(item)
        byKey[if (id.isBlank()) "older_blank_$index" else id] = item
    }
    live.forEachIndexed { index, item ->
        val id = idOf(item)
        byKey[if (id.isBlank()) "live_blank_$index" else id] = item
    }
    val comparator = compareBy<T> { createdAtOf(it) ?: Timestamp(0, 0) }
        .thenBy { idOf(it) }
    return if (ascending) byKey.values.sortedWith(comparator)
    else byKey.values.sortedWith(comparator.reversed())
}

/**
 * After a gap-fill fetch (see [CursorPager]), is there possibly still a
 * gap between the fetched page and the previously loaded older items?
 * True only when the fetched page was full and its oldest item is still
 * strictly newer than the newest previously-loaded older item.
 */
fun gapRemainsAfterFetch(
    fetchedHasMore: Boolean,
    fetchedOldestAt: Timestamp?,
    fetchedOldestId: String?,
    previousOlderNewestAt: Timestamp?,
    previousOlderNewestId: String?
): Boolean {
    if (!fetchedHasMore) return false
    if (fetchedOldestAt == null || previousOlderNewestAt == null) return false
    if (fetchedOldestId != null && fetchedOldestId == previousOlderNewestId) return false
    val byTime = fetchedOldestAt.compareTo(previousOlderNewestAt)
    if (byTime != 0) return byTime > 0
    return (fetchedOldestId ?: "") > (previousOlderNewestId ?: "")
}

/**
 * For time-windowed streams (stories expire after 24h, query is
 * createdAt DESC): an older page can only contain in-window items while
 * this page's oldest document is still inside the window. Once the
 * oldest document is older than [windowStartMs], everything after the
 * cursor is older still, so paging further would only fetch expired
 * docs. A null timestamp (pending server-timestamp estimate) counts as
 * fresh, matching how unexpired it is treated for display.
 */
fun olderWithinWindow(rawHasMore: Boolean, oldestAt: Timestamp?, windowStartMs: Long): Boolean =
    rawHasMore && (oldestAt == null || oldestAt.toDate().time >= windowStartMs)

/**
 * Holds pagination state for one stream: older items, cursor, flags.
 * [fetchOlder] receives the current stream key (conversation/post id,
 * empty for unkeyed feeds) and the cursor document to startAfter.
 */
class CursorPager<T>(
    private val ascending: Boolean,
    private val idOf: (T) -> String,
    private val createdAtOf: (T) -> Timestamp?,
    private val fetchOlder: suspend (key: String, after: DocumentSnapshot) -> Result<PagedPage<T>>
) {
    private val _olderItems = MutableStateFlow<List<T>>(emptyList())
    val olderItems: StateFlow<List<T>> = _olderItems.asStateFlow()

    private val _hasMore = MutableStateFlow(false)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore.asStateFlow()

    // True after an older-page fetch failed; the footer shows Retry and
    // loadMore() (same cursor, hasMore kept) is the retry. Cleared when
    // a fetch starts again or succeeds.
    private val _loadMoreError = MutableStateFlow(false)
    val loadMoreError: StateFlow<Boolean> = _loadMoreError.asStateFlow()

    private var key: String = ""
    private var liveLastDocument: DocumentSnapshot? = null
    private var liveOldestId: String? = null
    private var oldestCursor: DocumentSnapshot? = null
    // New items pushed docs out of the live window while older pages are
    // loaded: those docs sit between live-oldest and older-newest and
    // would be skipped by startAfter(oldestCursor). Next loadMore then
    // fetches startAfter(liveLastDocument) instead and dedupe merges.
    private var gapPending = false

    /** Keyed streams (messages/comments): reset when the parent changes. */
    @Synchronized
    fun resetForKey(newKey: String) {
        if (key == newKey) return
        key = newKey
        _olderItems.value = emptyList()
        _hasMore.value = false
        _loadingMore.value = false
        _loadMoreError.value = false
        liveLastDocument = null
        liveOldestId = null
        oldestCursor = null
        gapPending = false
        olderExhausted = false
    }

    /**
     * Record a live first-page emission and return it merged with the
     * older items loaded so far. Safe to call repeatedly with the same
     * page (e.g. when only older items changed).
     */
    @Synchronized
    fun onLivePage(page: PagedPage<T>): List<T> {
        val previousLiveOldestId = liveOldestId
        val newLiveOldestId = page.items.minWithOrNull(
            compareBy<T> { createdAtOf(it) ?: Timestamp(0, 0) }.thenBy { idOf(it) }
        )?.let(idOf)
        liveLastDocument = page.lastDocument
        liveOldestId = newLiveOldestId
        when {
            _olderItems.value.isEmpty() -> _hasMore.value = page.hasMore
            page.hasMore && previousLiveOldestId != null &&
                newLiveOldestId != null && newLiveOldestId != previousLiveOldestId -> {
                gapPending = true
                _hasMore.value = true
            }
        }
        return mergePagedItems(page.items, _olderItems.value, ascending, idOf, createdAtOf)
    }

    /**
     * Fetch the next older page. No-op while loading or exhausted.
     * After a failure, scroll triggers stay blocked (no retry loop);
     * only the footer's Retry button passes [retryAfterError] = true.
     */
    fun loadMore(scope: CoroutineScope, retryAfterError: Boolean = false) {
        val cursor: DocumentSnapshot
        val fetchKey: String
        val fillingGap: Boolean
        synchronized(this) {
            if (_loadingMore.value || !_hasMore.value) return
            if (_loadMoreError.value && !retryAfterError) return
            if (_olderItems.value.size >= PageSizes.MAX_OLDER_ITEMS) {
                _hasMore.value = false
                return
            }
            fillingGap = gapPending && liveLastDocument != null
            cursor = (if (fillingGap) liveLastDocument else oldestCursor ?: liveLastDocument)
                ?: return
            fetchKey = key
            _loadingMore.value = true
            _loadMoreError.value = false
        }
        scope.launch {
            val result = try {
                fetchOlder(fetchKey, cursor)
            } catch (_: Exception) {
                Result.failure<PagedPage<T>>(IllegalStateException("loadMore failed"))
            }
            synchronized(this@CursorPager) {
                if (fetchKey != key) return@synchronized // parent changed mid-fetch: discard
                _loadingMore.value = false
                val page = result.getOrNull() ?: run {
                    // keep hasMore + cursor: footer Retry re-runs loadMore
                    _loadMoreError.value = true
                    return@synchronized
                }
                val previousOlder = _olderItems.value
                val previousOlderNewest = previousOlder.maxWithOrNull(
                    compareBy<T> { createdAtOf(it) ?: Timestamp(0, 0) }.thenBy { idOf(it) }
                )
                _olderItems.value = mergePagedItems(
                    live = emptyList(),
                    older = previousOlder + page.items,
                    ascending = ascending,
                    idOf = idOf,
                    createdAtOf = createdAtOf
                )
                if (fillingGap) {
                    val fetchedOldest = page.items.minWithOrNull(
                        compareBy<T> { createdAtOf(it) ?: Timestamp(0, 0) }.thenBy { idOf(it) }
                    )
                    gapPending = gapRemainsAfterFetch(
                        fetchedHasMore = page.hasMore,
                        fetchedOldestAt = fetchedOldest?.let(createdAtOf),
                        fetchedOldestId = fetchedOldest?.let(idOf),
                        previousOlderNewestAt = previousOlderNewest?.let(createdAtOf),
                        previousOlderNewestId = previousOlderNewest?.let(idOf)
                    )
                    // Oldest cursor only moves when this fetch also reached
                    // below everything previously loaded.
                    if (previousOlder.isEmpty()) {
                        if (page.lastDocument != null) oldestCursor = page.lastDocument
                        olderExhausted = !page.hasMore
                    }
                    _hasMore.value = (gapPending || !olderExhausted) &&
                        _olderItems.value.size < PageSizes.MAX_OLDER_ITEMS
                } else {
                    if (page.lastDocument != null) oldestCursor = page.lastDocument
                    olderExhausted = !page.hasMore
                    _hasMore.value = page.hasMore &&
                        _olderItems.value.size < PageSizes.MAX_OLDER_ITEMS
                }
            }
        }
    }

    // True once a normal (non-gap) older fetch returned a short page.
    private var olderExhausted = false
}

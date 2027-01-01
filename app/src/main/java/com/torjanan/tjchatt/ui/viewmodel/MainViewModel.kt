package com.torjanan.tjchatt.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.torjanan.tjchatt.core.BlockedVisibilityLogic
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.LegacyMediaAction
import com.torjanan.tjchatt.core.RecordedAudioNote
import com.torjanan.tjchatt.core.PreferencesManager
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.stringsForLanguage
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LikedPost
import com.torjanan.tjchatt.data.model.LikedReel
import com.torjanan.tjchatt.data.model.LikedVideo
import com.torjanan.tjchatt.data.model.ReactionPlanner
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.CallSession
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.IceCandidateDoc
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelComment
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.SharedContentPreview
import com.torjanan.tjchatt.data.model.Story
import com.torjanan.tjchatt.data.model.StoryExpiry
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.data.repository.ChatAndCallRepository
import com.torjanan.tjchatt.data.repository.LiveRepository
import com.torjanan.tjchatt.data.repository.mergePrivacyLists
import com.torjanan.tjchatt.data.repository.CursorPager
import com.torjanan.tjchatt.data.repository.PageSizes
import com.torjanan.tjchatt.data.repository.PagedPage
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.data.repository.ReelsRepository
import com.torjanan.tjchatt.data.repository.SocialRepository
import com.torjanan.tjchatt.data.repository.VideoFeedRepository
import com.torjanan.tjchatt.ui.components.tjUploadPhotoBytes
import com.torjanan.tjchatt.ui.components.tjUploadVoiceBytes
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

/**
 * One profile's own content from authorId/hostId server queries
 * (posts/videos/reels/stories/live), not filtered from the global
 * first-page feeds. [authorUid] guards against showing the previous
 * profile's content while a new profile loads.
 */
data class ProfileContent(
    val authorUid: String = "",
    val posts: List<Post> = emptyList(),
    val videos: List<VideoPost> = emptyList(),
    val reels: List<ReelItem> = emptyList(),
    val stories: List<Story> = emptyList(),
    val liveStreams: List<LiveStream> = emptyList()
)

/**
 * Primary ViewModel scoped to the authenticated user's UID.
 * Coordinates real-time Firestore streams, offline-queued mutations, and call signaling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val socialRepository: SocialRepository,
    private val chatAndCallRepository: ChatAndCallRepository,
    private val videoFeedRepository: VideoFeedRepository,
    private val reelsRepository: ReelsRepository,
    private val liveRepository: LiveRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    /** User ki zuban ke alfaaz (account prefs se). */
    private fun strings() = stringsForLanguage(
        (privateAccountState.value as? UiState.Success)?.data?.language
            ?: "English"
    )

    /**
     * Raw exception kabhi snackbar mein nahi: asal tafseel sirf log
     * mein, user ko paanch-zuban aam alfaaz.
     */
    private fun statusError(error: Throwable?, message: String): String {
        Log.w(TAG, message, error)
        return message
    }

    private val _sharedPreviews =
        MutableStateFlow<Map<String, SharedContentPreview>>(emptyMap())
    val sharedPreviews: StateFlow<Map<String, SharedContentPreview>> =
        _sharedPreviews.asStateFlow()
    private val sharedPreviewLoading = mutableSetOf<String>()

    /** Fetch shared post/video/reel live (rules enforce privacy); locked
     *  card when deleted, made private, or don't-share turned on. */
    fun loadSharedPreview(type: String, id: String) {
        val key = "$type:$id"
        if (id.isBlank() || key in _sharedPreviews.value || !sharedPreviewLoading.add(key)) return
        viewModelScope.launch {
            val strings = stringsForLanguage(
                (privateAccountState.value as? UiState.Success)?.data?.language ?: "English"
            )
            val locked = SharedContentPreview(
                title = strings.contentUnavailableTitle,
                subtitle = strings.sharedUnavailableSubtitle,
                locked = true
            )
            val preview = try {
                when (type) {
                    "post" -> socialRepository.getPostById(id).getOrNull()?.let { post ->
                        if (!post.allowShare && post.authorId != currentUserId) locked
                        else SharedContentPreview(
                            title = strings.sharedPostBy.format(post.authorName),
                            subtitle = post.content.ifBlank { strings.sharedPhotoFallback },
                            imageUrl = post.photoUrl
                        )
                    }
                    "video" -> videoFeedRepository.getVideoById(id).getOrNull()?.let { v ->
                        if (!v.allowShare && v.authorId != currentUserId) locked
                        else SharedContentPreview(
                            title = strings.sharedVideoBy.format(v.authorName),
                            subtitle = v.caption,
                            imageUrl = v.thumbnailUrl
                        )
                    }
                    "reel" -> reelsRepository.getReelById(id).getOrNull()?.let { r ->
                        if (!r.allowShare && r.authorId != currentUserId) locked
                        else SharedContentPreview(
                            title = strings.sharedReelBy.format(r.authorName),
                            subtitle = r.caption,
                            imageUrl = r.thumbnailUrl
                        )
                    }
                    else -> null
                } ?: locked
            } catch (_: Exception) {
                locked
            }
            sharedPreviewLoading.remove(key)
            _sharedPreviews.value = (_sharedPreviews.value + (key to preview)).entries.toList().takeLast(200).associate { it.key to it.value }
        }
    }

    /**
     * Chat shared-card tap: re-fetch the content fresh (never trust the
     * cached preview) and open it only if it is still shareable and its
     * author is not blocked. Security/privacy lock: private/friends-only
     * content fails in Firestore rules on get, don't-share and blocked
     * authors are checked here, and any failure marks the card locked
     * instead of opening anything (fail-closed).
     */
    fun openSharedContent(
        type: String,
        id: String,
        blockedUserIds: Set<String>,
        onOpen: (String, String) -> Unit
    ) {
        val cleanId = id.trim()
        if (cleanId.isBlank()) return
        viewModelScope.launch {
            val strings = stringsForLanguage(
                (privateAccountState.value as? UiState.Success)?.data?.language ?: "English"
            )
            val locked = SharedContentPreview(
                title = strings.contentUnavailableTitle,
                subtitle = strings.sharedUnavailableSubtitle,
                locked = true
            )
            val opened = try {
                when (type) {
                    "post" -> socialRepository.getPostById(cleanId).getOrNull()?.let { post ->
                        if (post.authorId in blockedUserIds ||
                            (!post.allowShare && post.authorId != currentUserId)
                        ) false else {
                            _focusedPost.value = post
                            true
                        }
                    } ?: false
                    "video" -> videoFeedRepository.getVideoById(cleanId).getOrNull()?.let { v ->
                        if (v.authorId in blockedUserIds ||
                            (!v.allowShare && v.authorId != currentUserId)
                        ) false else {
                            _focusedVideo.value = v
                            true
                        }
                    } ?: false
                    "reel" -> reelsRepository.getReelById(cleanId).getOrNull()?.let { r ->
                        if (r.authorId in blockedUserIds ||
                            (!r.allowShare && r.authorId != currentUserId)
                        ) false else {
                            _focusedReel.value = r
                            true
                        }
                    } ?: false
                    else -> false
                }
            } catch (_: Exception) {
                false
            }
            if (opened) {
                onOpen(type, cleanId)
            } else {
                val key = "$type:$cleanId"
                _sharedPreviews.value = _sharedPreviews.value + (key to locked)
                _statusMessage.value =
                    strings().contentUnavailableStatus
            }
        }
    }

    // Voice notes uploading right now (conversationId -> durations), so
    // chat shows a "sending" bubble immediately instead of nothing
    // until the upload + Firestore write finish.
    private val _pendingVoiceNotes = MutableStateFlow<Map<String, List<Long>>>(emptyMap())
    val pendingVoiceNotes: StateFlow<Map<String, List<Long>>> = _pendingVoiceNotes.asStateFlow()

    // Honest accepted-friends counts by uid (server aggregate count()),
    // loaded on demand when another user's profile opens.
    private val _friendCounts = MutableStateFlow<Map<String, Long>>(emptyMap())
    val friendCounts: StateFlow<Map<String, Long>> = _friendCounts.asStateFlow()
    private val friendCountLoadsInFlight = mutableSetOf<String>()

    // Profiles fetched individually (e.g. a search result or author who is
    // not in the first-100 directory page), by uid.
    private val _fetchedProfiles = MutableStateFlow<Map<String, PublicProfile>>(emptyMap())
    val fetchedProfiles: StateFlow<Map<String, PublicProfile>> = _fetchedProfiles.asStateFlow()

    // Post/video opened by id (notification or Explore tap) when it is
    // older than the loaded feed pages; merged into the feed by
    // navigation so the tap lands on the real item, not just the tab.
    private val _focusedPost = MutableStateFlow<Post?>(null)
    val focusedPost: StateFlow<Post?> = _focusedPost.asStateFlow()
    private val _focusedVideo = MutableStateFlow<VideoPost?>(null)
    val focusedVideo: StateFlow<VideoPost?> = _focusedVideo.asStateFlow()
    private val _focusedReel = MutableStateFlow<ReelItem?>(null)
    val focusedReel: StateFlow<ReelItem?> = _focusedReel.asStateFlow()

    // Saved posts fetched by id (not filtered from the feed page).
    private val _savedPosts = MutableStateFlow<List<Post>>(emptyList())
    val savedPosts: StateFlow<List<Post>> = _savedPosts.asStateFlow()
    // Favourite videos/reels bhi id se fetch (purani loaded list se bahar
    // wali ghayab na hon).
    private val _favouriteVideos = MutableStateFlow<List<VideoPost>>(emptyList())
    val favouriteVideos: StateFlow<List<VideoPost>> = _favouriteVideos.asStateFlow()
    private val _favouriteReels = MutableStateFlow<List<ReelItem>>(emptyList())
    val favouriteReels: StateFlow<List<ReelItem>> = _favouriteReels.asStateFlow()
    private var lastSavedIdsKey: String? = null

    // Conversation fetched by id when an old chat is opened beyond
    // the inbox's loaded pages.
    private val _fetchedConversation = MutableStateFlow<Conversation?>(null)
    val fetchedConversation: StateFlow<Conversation?> = _fetchedConversation.asStateFlow()
    private val conversationLoadsInFlight = mutableSetOf<String>()

    fun loadFocusedPost(postId: String) {
        val cleanId = postId.trim()
        if (cleanId.isBlank() || _focusedPost.value?.id == cleanId) return
        viewModelScope.launch {
            socialRepository.getPostById(cleanId).fold(
                onSuccess = { post ->
                    if (post != null) {
                        _focusedPost.value = post
                    } else {
                        _statusMessage.value =
                            strings().postUnavailableStatus
                    }
                },
                onFailure = {
                    _statusMessage.value =
                        strings().postLoadFailedStatus
                }
            )
        }
    }

    fun loadFocusedVideo(videoId: String) {
        val cleanId = videoId.trim()
        if (cleanId.isBlank() || _focusedVideo.value?.id == cleanId) return
        viewModelScope.launch {
            videoFeedRepository.getVideoById(cleanId).fold(
                onSuccess = { video ->
                    if (video != null) {
                        _focusedVideo.value = video
                    } else {
                        _statusMessage.value =
                            strings().videoUnavailableStatus
                    }
                },
                onFailure = {
                    _statusMessage.value =
                        strings().videoLoadFailedStatus
                }
            )
        }
    }

    fun loadFocusedReel(reelId: String) {
        val cleanId = reelId.trim()
        if (cleanId.isBlank() || _focusedReel.value?.id == cleanId) return
        viewModelScope.launch {
            reelsRepository.getReelById(cleanId).fold(
                onSuccess = { reel ->
                    if (reel != null) {
                        _focusedReel.value = reel
                    } else {
                        _statusMessage.value =
                            strings().reelUnavailableStatus
                    }
                },
                onFailure = {
                    _statusMessage.value =
                        strings().reelLoadFailedStatus
                }
            )
        }
    }

    /** Fetch saved posts by id; re-runs only when the id set changes. */
    fun loadSavedPosts(savedIds: Set<String>) {
        val key = savedIds.sorted().joinToString(",")
        if (key == lastSavedIdsKey) return
        lastSavedIdsKey = key
        if (savedIds.isEmpty()) {
            _savedPosts.value = emptyList()
            _favouriteVideos.value = emptyList()
            _favouriteReels.value = emptyList()
            return
        }
        // "video:<id>" / "reel:<id>" favourites id se lao, bounded parallel.
        viewModelScope.launch {
            val videoIds = savedIds.filter { it.startsWith("video:") }
                .map { it.removePrefix("video:") }.filter { it.isNotBlank() }.take(300)
            val reelIds = savedIds.filter { it.startsWith("reel:") }
                .map { it.removePrefix("reel:") }.filter { it.isNotBlank() }.take(300)
            val videos = mutableListOf<VideoPost>()
            for (chunk in videoIds.chunked(20)) {
                videos += kotlinx.coroutines.coroutineScope {
                    chunk.map { id -> async { videoFeedRepository.getVideoById(id).getOrNull() } }
                        .mapNotNull { it.await() }
                }
            }
            val reels = mutableListOf<ReelItem>()
            for (chunk in reelIds.chunked(20)) {
                reels += kotlinx.coroutines.coroutineScope {
                    chunk.map { id -> async { reelsRepository.getReelById(id).getOrNull() } }
                        .mapNotNull { it.await() }
                }
            }
            if (lastSavedIdsKey == key) {
                _favouriteVideos.value = videos
                _favouriteReels.value = reels
            }
        }
        viewModelScope.launch {
            socialRepository.getPostsByIds(savedIds.filter { !it.contains(":") }).fold(
                onSuccess = { posts ->
                    // Only publish if the saved set did not change mid-fetch.
                    if (lastSavedIdsKey == key) _savedPosts.value = posts
                },
                onFailure = {
                    if (lastSavedIdsKey == key) lastSavedIdsKey = null // allow retry
                    _statusMessage.value =
                        strings().savedPostsLoadFailedStatus
                }
            )
        }
    }

    fun loadConversationById(conversationId: String) {
        val cleanId = conversationId.trim()
        if (cleanId.isBlank() || _fetchedConversation.value?.id == cleanId) return
        synchronized(conversationLoadsInFlight) {
            if (!conversationLoadsInFlight.add(cleanId)) return
        }
        viewModelScope.launch {
            try {
                chatAndCallRepository.getConversationById(cleanId).fold(
                    onSuccess = { conversation ->
                        if (conversation != null) {
                            _fetchedConversation.value = conversation
                        } else {
                            _statusMessage.value =
                                strings().chatUnavailableStatus
                        }
                    },
                    onFailure = {
                        _statusMessage.value =
                            strings().chatLoadFailedStatus
                    }
                )
            } finally {
                synchronized(conversationLoadsInFlight) {
                    conversationLoadsInFlight.remove(cleanId)
                }
            }
        }
    }

    fun leaveGroup(conversation: Conversation, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = chatAndCallRepository.leaveGroup(conversation)
            _statusMessage.value = result.fold(
                onSuccess = { strings().groupLeftStatus },
                onFailure = { statusError(it, strings().groupLeaveFailedStatus) }
            )
            if (result.isSuccess) {
                if (_fetchedConversation.value?.id == conversation.id) {
                    _fetchedConversation.value = null
                }
                onDone()
            }
        }
    }

    fun deleteGroup(conversation: Conversation, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = chatAndCallRepository.deleteGroup(conversation)
            _statusMessage.value = result.fold(
                onSuccess = { strings().groupDeletedStatus },
                onFailure = { statusError(it, strings().groupDeleteFailedStatus) }
            )
            if (result.isSuccess) {
                if (_fetchedConversation.value?.id == conversation.id) {
                    _fetchedConversation.value = null
                }
                onDone()
            }
        }
    }

    // Server-side people search results (prefix queries on
    // handleLower/nameLower), merged into the directory by navigation.
    private val _searchResults = MutableStateFlow<List<PublicProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicProfile>> = _searchResults.asStateFlow()

    // Server-side PUBLIC content search results (searchTokens
    // array-contains), merged with locally-loaded matches by the
    // search screen so old posts/videos/reels are findable too.
    private val _searchPosts = MutableStateFlow<List<Post>>(emptyList())
    val searchPosts: StateFlow<List<Post>> = _searchPosts.asStateFlow()
    private val _searchVideos = MutableStateFlow<List<VideoPost>>(emptyList())
    val searchVideos: StateFlow<List<VideoPost>> = _searchVideos.asStateFlow()
    private val _searchReels = MutableStateFlow<List<ReelItem>>(emptyList())
    val searchReels: StateFlow<List<ReelItem>> = _searchReels.asStateFlow()
    private var searchJob: Job? = null

    fun loadFriendCount(uid: String) {
        if (uid.isBlank() || uid == currentUserId) return
        synchronized(friendCountLoadsInFlight) {
            if (!friendCountLoadsInFlight.add(uid)) return
        }
        viewModelScope.launch {
            try {
                socialRepository.countAcceptedFriends(uid).onSuccess { count ->
                    _friendCounts.value = (_friendCounts.value + (uid to count)).entries.toList().takeLast(500).associate { it.key to it.value }
                }
            } finally {
                synchronized(friendCountLoadsInFlight) { friendCountLoadsInFlight.remove(uid) }
            }
        }
    }

    fun loadPublicProfile(uid: String) {
        if (uid.isBlank()) return
        // Always refresh on profile open: name/photo/privacy changes
        // must not stay stale for the whole session. A now-private
        // profile drops out of the cache (locked state shows).
        viewModelScope.launch {
            socialRepository.getPublicProfile(uid).fold(
                onSuccess = { profile ->
                    _fetchedProfiles.value = if (profile != null) {
                        (_fetchedProfiles.value + (uid to profile)).entries.toList().takeLast(500).associate { it.key to it.value }
                    } else {
                        _fetchedProfiles.value - uid
                    }
                },
                onFailure = {
                    _fetchedProfiles.value = _fetchedProfiles.value - uid
                }
            )
        }
    }

    /**
     * Server-side search. Call from the search screen's query change:
     * people (prefix queries) land in [searchResults]; public
     * posts/videos/reels (searchTokens) land in [searchPosts] /
     * [searchVideos] / [searchReels] for the screen to merge with
     * locally-loaded matches. A failed leg keeps its previous
     * results cleared rather than showing stale hits for a new query.
     */
    fun searchProfiles(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _searchPosts.value = emptyList()
            _searchVideos.value = emptyList()
            _searchReels.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(400L)
            coroutineScope {
                val people = async { socialRepository.searchProfiles(query) }
                val posts = async { socialRepository.searchPublicPosts(query) }
                val videos = async { videoFeedRepository.searchPublicVideos(query) }
                val reels = async { reelsRepository.searchPublicReels(query) }
                _searchResults.value = people.await().getOrDefault(emptyList())
                _searchPosts.value = posts.await().getOrDefault(emptyList())
                _searchVideos.value = videos.await().getOrDefault(emptyList())
                _searchReels.value = reels.await().getOrDefault(emptyList())
            }
        }
    }

    private val _isRefreshingDirectory = MutableStateFlow(false)
    val isRefreshingDirectory: StateFlow<Boolean> = _isRefreshingDirectory.asStateFlow()

    // Bumped by retryStreams() so errored Firestore streams are re-collected.
    private val _streamRetryNonce = MutableStateFlow(0)

    fun retryStreams() {
        _streamRetryNonce.value += 1
    }

    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _activePostForComments = MutableStateFlow<String?>(null)
    private val _activeVideoForComments = MutableStateFlow<String?>(null)
    private val _activeReelForComments = MutableStateFlow<String?>(null)

    private val _videoUploadState = MutableStateFlow<VideoUploadState>(VideoUploadState.Idle)
    val videoUploadState: StateFlow<VideoUploadState> = _videoUploadState.asStateFlow()

    private val _reelUploadState = MutableStateFlow<VideoUploadState>(VideoUploadState.Idle)
    val reelUploadState: StateFlow<VideoUploadState> = _reelUploadState.asStateFlow()

    private val _storyUploadState = MutableStateFlow<VideoUploadState>(VideoUploadState.Idle)
    val storyUploadState: StateFlow<VideoUploadState> = _storyUploadState.asStateFlow()

    private val _chatVideoUploadState = MutableStateFlow<VideoUploadState>(VideoUploadState.Idle)
    val chatVideoUploadState: StateFlow<VideoUploadState> = _chatVideoUploadState.asStateFlow()

    private var videoUploadJob: Job? = null
    private var activeUploadCancel: (() -> Unit)? = null
    private var reelUploadJob: Job? = null
    private var activeReelUploadCancel: (() -> Unit)? = null
    private var storyUploadJob: Job? = null
    private var activeStoryUploadCancel: (() -> Unit)? = null
    private var chatVideoUploadJob: Job? = null
    private var activeChatVideoUploadCancel: (() -> Unit)? = null

    init {
        Firebase.auth.currentUser?.takeIf { it.uid == currentUserId }?.let { user ->
            viewModelScope.launch {
                try {
                    socialRepository.ensureUserProfileInitialized(
                        user,
                        preferencesManager.pendingProfileIdentity(user.uid).first,
                        preferencesManager.pendingProfileIdentity(user.uid).second
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
        viewModelScope.launch {
            try {
                val firstLoaded = myProfileState.firstOrNull {
                    it is UiState.Success || it is UiState.Error
                }
                val needsInit = when (firstLoaded) {
                    is UiState.Success -> firstLoaded.data == null
                    is UiState.Error -> true
                    else -> false
                }
                if (needsInit) {
                    Firebase.auth.currentUser?.takeIf { it.uid == currentUserId }?.let { user ->
                        socialRepository.ensureUserProfileInitialized(
                        user,
                        preferencesManager.pendingProfileIdentity(user.uid).first,
                        preferencesManager.pendingProfileIdentity(user.uid).second
                    )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    // User-facing text for a failed stream; raw backend messages stay in Logcat only.
    private fun friendlyStreamError(tag: String, error: Throwable, fallbackError: () -> String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(tag, fallbackError(), firestoreError ?: error)
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                strings().streamNoConnection
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                strings().streamNoAccess
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                strings().streamSessionExpired
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                strings().streamServerBusy
            else -> strings().streamRetryFormat.format(fallbackError())
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(
        tag: String,
        fallbackError: () -> String,
        // Feed streams: agar pehli dafa itni der mein kuch na aye
        // (listener latka hua, net band, quota) to hamesha Loading
        // ghumane ke bajaye Retry wala error dikhao. Listener chalta
        // rehta hai — data baad mein aye to khud screen par aa jayega.
        firstLoadTimeoutMs: Long = 0L
    ): StateFlow<UiState<T>> {
        val upstream = this
        // Aakhri kamyab data: refresh/retry par screen khaali karke
        // dobara Loading nahi dikhana — purana data dikhta rahe,
        // naya listener usi par update kar dega. Listener error par
        // bhi purana data hi behtar hai khaali screen se.
        val lastSuccess = AtomicReference<T?>(null)
        return _streamRetryNonce.flatMapLatest { nonce ->
            val mapped = upstream
                .map<T, UiState<T>> {
                    lastSuccess.set(it)
                    UiState.Success(it)
                }
                .onStart {
                    val previous = lastSuccess.get()
                    if (previous != null) {
                        emit(UiState.Success(previous))
                    } else if (nonce > 0) {
                        emit(UiState.Loading)
                    }
                }
                .catch { error ->
                    val previous = lastSuccess.get()
                    if (previous != null) {
                        emit(UiState.Success(previous))
                    } else {
                        emit(UiState.Error(friendlyStreamError(tag, error, fallbackError)))
                    }
                }
            if (firstLoadTimeoutMs > 0L && lastSuccess.get() == null) {
                merge(
                    mapped,
                    flow<UiState<T>> {
                        delay(firstLoadTimeoutMs)
                        if (lastSuccess.get() == null) {
                            emit(
                                UiState.Error(strings().loadingTooLongStatus)
                            )
                        }
                    }
                )
            } else {
                mapped
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
    }

    private fun <K, T> StateFlow<K>.switchToUiStateFlow(
        tag: String,
        fallbackError: () -> String,
        emptyValue: T,
        isEmptyKey: (K) -> Boolean,
        upstream: (K) -> Flow<T>
    ): StateFlow<UiState<T>> {
        val keys = this
        return _streamRetryNonce.flatMapLatest {
            keys.flatMapLatest { key ->
                if (isEmptyKey(key)) {
                    flowOf(UiState.Success(emptyValue))
                } else {
                    upstream(key)
                        .map<T, UiState<T>> { UiState.Success(it) }
                        .onStart { emit(UiState.Loading) }
                        .catch { error ->
                            emit(UiState.Error(friendlyStreamError(tag, error, fallbackError)))
                        }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
    }

    // Cursor pagination: first page stays the realtime listener above;
    // older pages load one-shot via startAfter when UI scrolls near the
    // end (feeds) or top (messages/comments). See Pagination.kt.
    private fun <T> Flow<PagedPage<T>>.paged(pager: CursorPager<T>): Flow<List<T>> =
        combine(this, pager.olderItems) { page, _ -> pager.onLivePage(page) }

    private val postsPager = CursorPager<Post>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { _, after -> socialRepository.loadOlderFeedPosts(currentUserId, after) }
    private val notificationsPager = CursorPager<AppNotification>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { _, after -> socialRepository.loadOlderNotifications(currentUserId, after) }
    private val messagesPager = CursorPager<ChatMessage>(
        ascending = true, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { convId, after -> chatAndCallRepository.loadOlderMessages(currentUserId, convId, after) }
    private val commentsPager = CursorPager<PostComment>(
        ascending = true, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { postId, after -> socialRepository.loadOlderComments(currentUserId, postId, after) }
    private val videosPager = CursorPager<VideoPost>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { _, after -> videoFeedRepository.loadOlderVideos(currentUserId, after) }
    private val videoCommentsPager = CursorPager<VideoComment>(
        ascending = true, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { videoId, after -> videoFeedRepository.loadOlderVideoComments(currentUserId, videoId, after) }
    private val reelsPager = CursorPager<ReelItem>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { _, after -> reelsRepository.loadOlderReels(currentUserId, after) }
    private val reelCommentsPager = CursorPager<ReelComment>(
        ascending = true, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { reelId, after -> reelsRepository.loadOlderReelComments(currentUserId, reelId, after) }
    // Directory/conversations/friendships page on updatedAt (their query
    // order): an item that updates bumps into the live page and the
    // pager's dedupe drops its stale older copy.
    private val profilesPager = CursorPager<PublicProfile>(
        ascending = false, idOf = { it.userId }, createdAtOf = { it.updatedAt }
    ) { _, after -> socialRepository.loadOlderPublicProfiles(currentUserId, after) }
    private val storiesPager = CursorPager<Story>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.createdAt }
    ) { _, after -> socialRepository.loadOlderStories(currentUserId, after) }
    private val friendshipsPager = CursorPager<Friendship>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.updatedAt }
    ) { _, after -> socialRepository.loadOlderFriendships(currentUserId, after) }
    private val conversationsPager = CursorPager<Conversation>(
        ascending = false, idOf = { it.id }, createdAtOf = { it.updatedAt }
    ) { _, after -> chatAndCallRepository.loadOlderConversations(currentUserId, after) }
    // Liked-reaction state pages past the historic 1000 cap: first
    // page realtime (recent likes first), older pages auto-load
    // one-shot until exhausted (see autoLoadAllLikedPages).
    private val likedPostsPager = CursorPager<LikedPost>(
        ascending = false,
        idOf = { it.postId.ifBlank { it.id } },
        createdAtOf = { it.createdAt },
        maxOlderItems = PageSizes.LIKED_MAX_OLDER_ITEMS
    ) { _, after -> socialRepository.loadOlderLikedPosts(currentUserId, after) }
    private val likedVideosPager = CursorPager<LikedVideo>(
        ascending = false,
        idOf = { it.videoId.ifBlank { it.id } },
        createdAtOf = { it.createdAt },
        maxOlderItems = PageSizes.LIKED_MAX_OLDER_ITEMS
    ) { _, after -> videoFeedRepository.loadOlderLikedVideos(currentUserId, after) }
    private val likedReelsPager = CursorPager<LikedReel>(
        ascending = false,
        idOf = { it.reelId.ifBlank { it.id } },
        createdAtOf = { it.createdAt },
        maxOlderItems = PageSizes.LIKED_MAX_OLDER_ITEMS
    ) { _, after -> reelsRepository.loadOlderLikedReels(currentUserId, after) }

    /**
     * Drain a liked pager's older pages in the background. hasMore
     * only flips true when a full page lands; a failed fetch keeps
     * hasMore true but blocks loadMore (loadMoreError), and since
     * the value does not change again there is no retry loop — the
     * recent-first first page keeps working either way.
     */
    private fun <T> autoLoadAllLikedPages(pager: CursorPager<T>) {
        viewModelScope.launch {
            // Watch loading/older too: hasMore stays true across a
            // page load, and a StateFlow does not re-emit an unchanged
            // value, so hasMore alone would stall after one page.
            combine(pager.hasMore, pager.loadingMore, pager.olderItems) {
                    hasMore, loading, _ -> hasMore && !loading
            }.collect { shouldLoad ->
                if (shouldLoad) pager.loadMore(viewModelScope)
            }
        }
    }

    /**
     * After a successful reaction change, fix the pager's older-page
     * snapshot copy: an unlike / flower-switch on a like older than
     * the live window produces no listener event, so without this
     * the stale older copy would keep showing the old reaction
     * until app restart. First-page items are still owned by the
     * realtime listener (its copy wins the merge).
     */
    private fun <T> applyLikedChangeToPager(
        pager: CursorPager<T>,
        plan: ReactionPlanner.Plan,
        target: HeartReaction?,
        itemId: String,
        copyWithReaction: (String) -> T
    ) {
        when (plan.action) {
            ReactionPlanner.Action.REMOVE -> pager.removeOlder(itemId)
            ReactionPlanner.Action.SWITCH ->
                target?.let { pager.upsertOlder(copyWithReaction(it.key)) }
            else -> Unit
        }
    }

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        socialRepository.observeMyProfile(currentUserId)
            .toUiStateFlow(TAG, { strings().loadProfileFailed })

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        socialRepository.observePublicProfiles(currentUserId).paged(profilesPager)
            // Directory has always been shown A-Z, whatever page a
            // profile arrived on.
            .map { profiles -> profiles.sortedBy { it.displayName.lowercase() } }
            .toUiStateFlow(TAG, { strings().loadDirectoryFailed })

    val friendshipsState: StateFlow<UiState<List<Friendship>>> =
        socialRepository.observeFriendships(currentUserId).paged(friendshipsPager)
            .toUiStateFlow(TAG, { strings().loadFriendshipsFailed })

    // Accepted-friend ids driving the privacy-aware friends-feed
    // queries (authorId in [friend ids] + visibility == 'friends').
    private val acceptedFriendIdsFlow: Flow<Set<String>> = friendshipsState
        .map { state ->
            ContentVisibility.acceptedFriendIds(
                currentUserId,
                (state as? UiState.Success)?.data.orEmpty()
            )
        }
        .distinctUntilChanged()

    /**
     * Merges the public paginated feed with the first page of
     * friends-only + own non-public content, newest first. The public
     * pager keeps owning older pages; friends/own items are deduped
     * against it by id.
     */
    // Older friends/own pages fetched on feed load-more (the live
    // friends query is first-page only).
    private val _olderFriendsPosts = MutableStateFlow<List<Post>>(emptyList())
    private val _olderFriendsVideos = MutableStateFlow<List<VideoPost>>(emptyList())
    private val _olderFriendsReels = MutableStateFlow<List<ReelItem>>(emptyList())
    private var olderFriendsPostsLoading = false
    private var olderFriendsVideosLoading = false
    private var olderFriendsReelsLoading = false

    private fun currentFriendIds(): Set<String> =
        ContentVisibility.acceptedFriendIds(
            currentUserId,
            (friendshipsState.value as? UiState.Success)?.data.orEmpty()
        )

    private fun <T> Flow<List<T>>.withFriendsFeed(
        friendsFlow: (Set<String>) -> Flow<List<T>>,
        idOf: (T) -> String,
        createdAtOf: (T) -> com.google.firebase.Timestamp?,
        olderFriendsFlow: Flow<List<T>> = flowOf(emptyList())
    ): Flow<List<T>> = combine(
        this,
        // Friends/own query public feed ko kabhi na roke: combine
        // har flow ki pehli value ka intizar karta hai, is liye
        // friends side pehle khaali emit karti hai aur error par
        // bhi khaali ho jati hai. Public posts/reels foran dikhenge,
        // friends wala hissa jab aye ga merge ho jayega.
        acceptedFriendIdsFlow
            .flatMapLatest { friendIds -> friendsFlow(friendIds) }
            .onStart { emit(emptyList()) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            },
        olderFriendsFlow
    ) { publicItems, friendsItems, olderFriends ->
        mergePrivacyLists(
            listOf(publicItems, friendsItems, olderFriends),
            idOf,
            createdAtOf
        )
    }

    val postsState: StateFlow<UiState<List<Post>>> =
        socialRepository.observeFeedPosts(currentUserId).paged(postsPager)
            .withFriendsFeed(
                friendsFlow = { friendIds ->
                    socialRepository.observeFriendsFeedPosts(currentUserId, friendIds)
                },
                idOf = { it.id },
                createdAtOf = { it.createdAt },
                olderFriendsFlow = _olderFriendsPosts
            )
            .toUiStateFlow(TAG, { strings().loadNewsfeedFailed }, firstLoadTimeoutMs = 20_000L)

    val likedPostIdsState: StateFlow<UiState<Map<String, HeartReaction>>> =
        socialRepository.observeLikedPosts(currentUserId)
            .paged(likedPostsPager)
            .map { liked ->
                liked.mapNotNull { item ->
                    val id = item.postId.ifBlank { item.id }
                    if (id.isBlank()) null else id to HeartReaction.fromKey(item.reaction)
                }.toMap()
            }
            .toUiStateFlow(TAG, { strings().loadLikedPostsFailed })
            .also { autoLoadAllLikedPages(likedPostsPager) }

    val storiesState: StateFlow<UiState<List<Story>>> =
        socialRepository.observeStories(currentUserId).paged(storiesPager)
            .withFriendsFeed(
                friendsFlow = { friendIds ->
                    socialRepository.observeFriendsStories(currentUserId, friendIds)
                },
                idOf = { it.id },
                createdAtOf = { it.createdAt }
            )
            // Older pages are snapshots: drop anything that has crossed
            // the 24h expiry since it was fetched.
            .map { stories ->
                val nowMs = System.currentTimeMillis()
                stories.filter { !StoryExpiry.isExpired(it, nowMs) }
            }
            .toUiStateFlow(TAG, { strings().loadStoriesFailed }, firstLoadTimeoutMs = 20_000L)

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        chatAndCallRepository.observeConversations(currentUserId).paged(conversationsPager)
            // Inbox order has always been last-message first; paging
            // itself runs on updatedAt (the query order).
            .map { conversations ->
                conversations.sortedByDescending {
                    it.lastMessageAt ?: it.updatedAt ?: it.createdAt
                        ?: com.google.firebase.Timestamp(0, 0)
                }
            }
            .toUiStateFlow(TAG, { strings().loadConversationsFailed })

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        socialRepository.observeNotifications(currentUserId).paged(notificationsPager)
            .toUiStateFlow(TAG, { strings().loadNotificationsFailed })

    val activeCallsState: StateFlow<UiState<List<CallSession>>> =
        chatAndCallRepository.observeActiveCalls(currentUserId)
            .toUiStateFlow(TAG, { strings().loadCallsFailed })

    val activeCallCandidatesState: StateFlow<List<IceCandidateDoc>> =
        activeCallsState
            .map { callState ->
                (callState as? UiState.Success)?.data?.firstOrNull()?.id.orEmpty()
            }
            .distinctUntilChanged()
            .flatMapLatest { callId ->
                if (callId.isBlank()) {
                    flowOf(emptyList())
                } else {
                    chatAndCallRepository.observeIceCandidates(currentUserId, callId)
                        .catch { emit(emptyList()) }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val privateAccountState: StateFlow<UiState<PrivateAccount?>> =
        socialRepository.observePrivateAccount(currentUserId)
            .toUiStateFlow(TAG, { strings().loadAccountSettingsFailed })

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.switchToUiStateFlow(
            tag = TAG,
            fallbackError = { strings().loadMessagesFailed },
            emptyValue = emptyList(),
            isEmptyKey = { it.isNullOrBlank() },
            upstream = { convId ->
                val streamKey = convId.orEmpty()
                messagesPager.resetForKey(streamKey)
                chatAndCallRepository.observeMessages(currentUserId, streamKey).paged(messagesPager)
            }
        )

    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activePostForComments.switchToUiStateFlow(
            tag = TAG,
            fallbackError = { strings().loadCommentsFailed },
            emptyValue = emptyList(),
            isEmptyKey = { it.isNullOrBlank() },
            upstream = { postId ->
                val streamKey = postId.orEmpty()
                commentsPager.resetForKey(streamKey)
                socialRepository.observeComments(currentUserId, streamKey).paged(commentsPager)
            }
        )

    val videosState: StateFlow<UiState<List<VideoPost>>> =
        videoFeedRepository.observeVideos(currentUserId).paged(videosPager)
            .withFriendsFeed(
                friendsFlow = { friendIds ->
                    videoFeedRepository.observeFriendsFeedVideos(currentUserId, friendIds)
                },
                idOf = { it.id },
                createdAtOf = { it.createdAt },
                olderFriendsFlow = _olderFriendsVideos
            )
            .toUiStateFlow(TAG, { strings().loadVideoFeedFailed }, firstLoadTimeoutMs = 20_000L)

    val likedVideoIdsState: StateFlow<UiState<Map<String, HeartReaction>>> =
        videoFeedRepository.observeLikedVideos(currentUserId)
            .paged(likedVideosPager)
            .map { liked ->
                liked.mapNotNull { item ->
                    val id = item.videoId.ifBlank { item.id }
                    if (id.isBlank()) null else id to HeartReaction.fromKey(item.reaction)
                }.toMap()
            }
            .toUiStateFlow(TAG, { strings().loadLikedVideosFailed })
            .also { autoLoadAllLikedPages(likedVideosPager) }

    val activeVideoCommentsState: StateFlow<UiState<List<VideoComment>>> =
        _activeVideoForComments.switchToUiStateFlow(
            tag = TAG,
            fallbackError = { strings().loadVideoCommentsFailed },
            emptyValue = emptyList(),
            isEmptyKey = { it.isNullOrBlank() },
            upstream = { videoId ->
                val streamKey = videoId.orEmpty()
                videoCommentsPager.resetForKey(streamKey)
                videoFeedRepository.observeVideoComments(currentUserId, streamKey).paged(videoCommentsPager)
            }
        )

    val reelsState: StateFlow<UiState<List<ReelItem>>> =
        reelsRepository.observeReels(currentUserId).paged(reelsPager)
            .withFriendsFeed(
                friendsFlow = { friendIds ->
                    reelsRepository.observeFriendsFeedReels(currentUserId, friendIds)
                },
                idOf = { it.id },
                createdAtOf = { it.createdAt },
                olderFriendsFlow = _olderFriendsReels
            )
            .toUiStateFlow(TAG, { strings().loadReelsFailed }, firstLoadTimeoutMs = 20_000L)

    // Profile author content: set by loadProfileContent() when a profile
    // screen opens, cleared on dispose so the five author listeners do
    // not stay subscribed for the whole session.
    private val _profileAuthorUid = MutableStateFlow<String?>(null)

    fun loadProfileContent(authorUid: String) {
        if (authorUid.isNotBlank() && _profileAuthorUid.value != authorUid) {
            _profileOlder.value = ProfileContent(authorUid = authorUid)
            _profileHasMore.value = true
            _profileAuthorUid.value = authorUid
        }
    }

    fun clearProfileContent(authorUid: String) {
        if (_profileAuthorUid.value == authorUid) _profileAuthorUid.value = null
    }

    // Profile load-more: older posts/videos/reels past the first 50.
    private val _profileOlder = MutableStateFlow(ProfileContent())
    private val _profileHasMore = MutableStateFlow(true)
    val profileHasMore: StateFlow<Boolean> = _profileHasMore.asStateFlow()
    private val _profileLoadingMore = MutableStateFlow(false)
    val profileLoadingMore: StateFlow<Boolean> = _profileLoadingMore.asStateFlow()

    fun loadMoreProfileContent() {
        val authorUid = _profileAuthorUid.value ?: return
        if (_profileLoadingMore.value || !_profileHasMore.value) return
        val current = (profileContentState.value as? UiState.Success)?.data ?: return
        if (current.authorUid != authorUid) return
        _profileLoadingMore.value = true
        viewModelScope.launch {
            try {
                val includeFriends = acceptedFriendIdsFlow.firstOrNull()
                    ?.contains(authorUid) == true
                suspend fun <T> older(
                    items: List<T>, createdAtOf: (T) -> com.google.firebase.Timestamp?,
                    fetch: suspend (com.google.firebase.Timestamp) -> Result<List<T>>
                ): List<T> {
                    val oldest = items.mapNotNull(createdAtOf).minOrNull() ?: return emptyList()
                    if (items.size < 50) return emptyList()
                    return fetch(oldest).getOrDefault(emptyList())
                }
                val olderPosts = older(current.posts, { it.createdAt }) {
                    socialRepository.fetchOlderAuthorPosts(currentUserId, authorUid, includeFriends, it)
                }
                val olderVideos = older(current.videos, { it.createdAt }) {
                    videoFeedRepository.fetchOlderAuthorVideos(currentUserId, authorUid, includeFriends, it)
                }
                val olderReels = older(current.reels, { it.createdAt }) {
                    reelsRepository.fetchOlderAuthorReels(currentUserId, authorUid, includeFriends, it)
                }
                val prev = _profileOlder.value
                fun <T> merge(old: List<T>, new: List<T>, idOf: (T) -> String): List<T> =
                    (old + new).distinctBy(idOf)
                _profileOlder.value = ProfileContent(
                    authorUid = authorUid,
                    posts = merge(prev.posts, olderPosts) { it.id },
                    videos = merge(prev.videos, olderVideos) { it.id },
                    reels = merge(prev.reels, olderReels) { it.id }
                )
                val anyFull = listOf(olderPosts.size, olderVideos.size, olderReels.size)
                    .any { it >= 50 }
                val anyNew = olderPosts.isNotEmpty() || olderVideos.isNotEmpty() ||
                    olderReels.isNotEmpty()
                _profileHasMore.value = anyNew && anyFull
            } finally {
                _profileLoadingMore.value = false
            }
        }
    }

    val profileContentState: StateFlow<UiState<ProfileContent>> =
        combine(_profileAuthorUid, acceptedFriendIdsFlow) { authorUid, friendIds ->
            authorUid to (authorUid != null && authorUid in friendIds)
        }.distinctUntilChanged()
            .flatMapLatest { (authorUid, includeFriends) ->
            if (authorUid.isNullOrBlank()) {
                flowOf(ProfileContent())
            } else {
                combine(
                    socialRepository.observeAuthorPosts(currentUserId, authorUid, includeFriends),
                    videoFeedRepository.observeAuthorVideos(currentUserId, authorUid, includeFriends),
                    reelsRepository.observeAuthorReels(currentUserId, authorUid, includeFriends),
                    socialRepository.observeAuthorStories(currentUserId, authorUid, includeFriends),
                    liveRepository.observeAuthorLiveStreams(currentUserId, authorUid, includeFriends)
                ) { posts, videos, reels, stories, liveStreams ->
                    ProfileContent(
                        authorUid = authorUid,
                        posts = posts,
                        videos = videos,
                        reels = reels,
                        stories = stories,
                        liveStreams = liveStreams
                    )
                }.combine(_profileOlder) { live, older ->
                    if (older.authorUid != authorUid) live else live.copy(
                        posts = (live.posts + older.posts).distinctBy { it.id }
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) },
                        videos = (live.videos + older.videos).distinctBy { it.id }
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) },
                        reels = (live.reels + older.reels).distinctBy { it.id }
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    )
                }
            }
        }.toUiStateFlow(TAG, { strings().loadProfileContentFailed })

    val likedReelIdsState: StateFlow<UiState<Map<String, HeartReaction>>> =
        reelsRepository.observeLikedReels(currentUserId)
            .paged(likedReelsPager)
            .map { liked ->
                liked.mapNotNull { item ->
                    val id = item.reelId.ifBlank { item.id }
                    if (id.isBlank()) null else id to HeartReaction.fromKey(item.reaction)
                }.toMap()
            }
            .toUiStateFlow(TAG, { strings().loadLikedReelsFailed })
            .also { autoLoadAllLikedPages(likedReelsPager) }

    val activeReelCommentsState: StateFlow<UiState<List<ReelComment>>> =
        _activeReelForComments.switchToUiStateFlow(
            tag = TAG,
            fallbackError = { strings().loadReelCommentsFailed },
            emptyValue = emptyList(),
            isEmptyKey = { it.isNullOrBlank() },
            upstream = { reelId ->
                val streamKey = reelId.orEmpty()
                reelCommentsPager.resetForKey(streamKey)
                reelsRepository.observeReelComments(currentUserId, streamKey).paged(reelCommentsPager)
            }
        )

    // Pagination surface for UI scroll triggers. loadMore* are no-ops
    // while a page is loading or no older page exists.
    val postsHasMore: StateFlow<Boolean> = postsPager.hasMore
    val postsLoadingMore: StateFlow<Boolean> = postsPager.loadingMore
    val postsLoadMoreError: StateFlow<Boolean> = postsPager.loadMoreError
    fun loadMorePosts() {
        postsPager.loadMore(viewModelScope)
        if (!olderFriendsPostsLoading) {
            olderFriendsPostsLoading = true
            viewModelScope.launch {
                try {
                    val loaded = (postsState.value as? UiState.Success)?.data.orEmpty()
                    val cursor = loaded.mapNotNull { it.createdAt }.minOrNull()
                    if (cursor != null) {
                        val older = socialRepository.fetchOlderFriendsFeedPosts(
                            currentUserId, currentFriendIds(), cursor
                        )
                        _olderFriendsPosts.value =
                            (_olderFriendsPosts.value + older).distinctBy { it.id }
                    }
                } catch (_: Exception) {
                } finally {
                    olderFriendsPostsLoading = false
                }
            }
        }
    }
    fun retryLoadMorePosts() = postsPager.loadMore(viewModelScope, retryAfterError = true)

    val notificationsHasMore: StateFlow<Boolean> = notificationsPager.hasMore
    val notificationsLoadingMore: StateFlow<Boolean> = notificationsPager.loadingMore
    val notificationsLoadMoreError: StateFlow<Boolean> = notificationsPager.loadMoreError
    fun loadMoreNotifications() = notificationsPager.loadMore(viewModelScope)
    fun retryLoadMoreNotifications() = notificationsPager.loadMore(viewModelScope, retryAfterError = true)

    val messagesHasMore: StateFlow<Boolean> = messagesPager.hasMore
    val messagesLoadingMore: StateFlow<Boolean> = messagesPager.loadingMore
    val messagesLoadMoreError: StateFlow<Boolean> = messagesPager.loadMoreError
    fun loadMoreMessages() = messagesPager.loadMore(viewModelScope)
    fun retryLoadMoreMessages() = messagesPager.loadMore(viewModelScope, retryAfterError = true)

    val commentsHasMore: StateFlow<Boolean> = commentsPager.hasMore
    val commentsLoadingMore: StateFlow<Boolean> = commentsPager.loadingMore
    val commentsLoadMoreError: StateFlow<Boolean> = commentsPager.loadMoreError
    fun loadMoreComments() = commentsPager.loadMore(viewModelScope)
    fun retryLoadMoreComments() = commentsPager.loadMore(viewModelScope, retryAfterError = true)

    val videosHasMore: StateFlow<Boolean> = videosPager.hasMore
    val videosLoadingMore: StateFlow<Boolean> = videosPager.loadingMore
    val videosLoadMoreError: StateFlow<Boolean> = videosPager.loadMoreError
    fun loadMoreVideos() {
        videosPager.loadMore(viewModelScope)
        if (!olderFriendsVideosLoading) {
            olderFriendsVideosLoading = true
            viewModelScope.launch {
                try {
                    val loaded = (videosState.value as? UiState.Success)?.data.orEmpty()
                    val cursor = loaded.mapNotNull { it.createdAt }.minOrNull()
                    if (cursor != null) {
                        val older = videoFeedRepository.fetchOlderFriendsFeedVideos(
                            currentUserId, currentFriendIds(), cursor
                        )
                        _olderFriendsVideos.value =
                            (_olderFriendsVideos.value + older).distinctBy { it.id }
                    }
                } catch (_: Exception) {
                } finally {
                    olderFriendsVideosLoading = false
                }
            }
        }
    }
    fun retryLoadMoreVideos() = videosPager.loadMore(viewModelScope, retryAfterError = true)

    val videoCommentsHasMore: StateFlow<Boolean> = videoCommentsPager.hasMore
    val videoCommentsLoadingMore: StateFlow<Boolean> = videoCommentsPager.loadingMore
    val videoCommentsLoadMoreError: StateFlow<Boolean> = videoCommentsPager.loadMoreError
    fun loadMoreVideoComments() = videoCommentsPager.loadMore(viewModelScope)
    fun retryLoadMoreVideoComments() = videoCommentsPager.loadMore(viewModelScope, retryAfterError = true)

    val reelsHasMore: StateFlow<Boolean> = reelsPager.hasMore
    val reelsLoadingMore: StateFlow<Boolean> = reelsPager.loadingMore
    val reelsLoadMoreError: StateFlow<Boolean> = reelsPager.loadMoreError
    fun loadMoreReels() {
        reelsPager.loadMore(viewModelScope)
        if (!olderFriendsReelsLoading) {
            olderFriendsReelsLoading = true
            viewModelScope.launch {
                try {
                    val loaded = (reelsState.value as? UiState.Success)?.data.orEmpty()
                    val cursor = loaded.mapNotNull { it.createdAt }.minOrNull()
                    if (cursor != null) {
                        val older = reelsRepository.fetchOlderFriendsFeedReels(
                            currentUserId, currentFriendIds(), cursor
                        )
                        _olderFriendsReels.value =
                            (_olderFriendsReels.value + older).distinctBy { it.id }
                    }
                } catch (_: Exception) {
                } finally {
                    olderFriendsReelsLoading = false
                }
            }
        }
    }
    fun retryLoadMoreReels() = reelsPager.loadMore(viewModelScope, retryAfterError = true)

    val reelCommentsHasMore: StateFlow<Boolean> = reelCommentsPager.hasMore
    val reelCommentsLoadingMore: StateFlow<Boolean> = reelCommentsPager.loadingMore
    val reelCommentsLoadMoreError: StateFlow<Boolean> = reelCommentsPager.loadMoreError
    fun loadMoreReelComments() = reelCommentsPager.loadMore(viewModelScope)
    fun retryLoadMoreReelComments() = reelCommentsPager.loadMore(viewModelScope, retryAfterError = true)

    val profilesHasMore: StateFlow<Boolean> = profilesPager.hasMore
    val profilesLoadingMore: StateFlow<Boolean> = profilesPager.loadingMore
    val profilesLoadMoreError: StateFlow<Boolean> = profilesPager.loadMoreError
    fun loadMoreProfiles() = profilesPager.loadMore(viewModelScope)
    fun retryLoadMoreProfiles() = profilesPager.loadMore(viewModelScope, retryAfterError = true)

    val storiesHasMore: StateFlow<Boolean> = storiesPager.hasMore
    val storiesLoadingMore: StateFlow<Boolean> = storiesPager.loadingMore
    val storiesLoadMoreError: StateFlow<Boolean> = storiesPager.loadMoreError
    fun loadMoreStories() = storiesPager.loadMore(viewModelScope)
    fun retryLoadMoreStories() = storiesPager.loadMore(viewModelScope, retryAfterError = true)

    val friendshipsHasMore: StateFlow<Boolean> = friendshipsPager.hasMore
    val friendshipsLoadingMore: StateFlow<Boolean> = friendshipsPager.loadingMore
    val friendshipsLoadMoreError: StateFlow<Boolean> = friendshipsPager.loadMoreError
    fun loadMoreFriendships() = friendshipsPager.loadMore(viewModelScope)
    fun retryLoadMoreFriendships() = friendshipsPager.loadMore(viewModelScope, retryAfterError = true)

    val conversationsHasMore: StateFlow<Boolean> = conversationsPager.hasMore
    val conversationsLoadingMore: StateFlow<Boolean> = conversationsPager.loadingMore
    val conversationsLoadMoreError: StateFlow<Boolean> = conversationsPager.loadMoreError
    fun loadMoreConversations() = conversationsPager.loadMore(viewModelScope)
    fun retryLoadMoreConversations() = conversationsPager.loadMore(viewModelScope, retryAfterError = true)

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun selectPostForComments(postId: String?) {
        _activePostForComments.value = postId
    }

    fun selectVideoForComments(videoId: String?) {
        _activeVideoForComments.value = videoId
    }

    fun resetVideoUploadState() {
        val current = _videoUploadState.value
        if (current !is VideoUploadState.Preparing && current !is VideoUploadState.Uploading) {
            _videoUploadState.value = VideoUploadState.Idle
        }
    }

    fun cancelVideoUpload() {
        activeUploadCancel?.invoke()
        activeUploadCancel = null
        videoUploadJob?.cancel()
        videoUploadJob = null
        _videoUploadState.value = VideoUploadState.Idle
        _statusMessage.value = strings().videoUploadCancelledStatus
    }

    fun uploadVideo(
        context: Context,
        videoUri: Uri,
        caption: String,
        description: String,
        customThumbnailUri: Uri? = null,
        cachedMetadata: VideoMediaMetadata? = null,
        hd: Boolean = false,
        visibility: String? = null,
        allowShare: Boolean = true
    ) {
        val currentState = _videoUploadState.value
        if (currentState is VideoUploadState.Preparing || currentState is VideoUploadState.Uploading) {
            return
        }
        val appContext = context.applicationContext
        videoUploadJob = viewModelScope.launch {
            try {
                val serverAuthor = serverProfileOrNull() ?: run {
                    _videoUploadState.value = VideoUploadState.Error(
                        _statusMessage.value
                            ?: strings().liveProfileConfirmFailed
                    )
                    return@launch
                }
                _videoUploadState.value = VideoUploadState.Preparing
                val metadataResult = if (cachedMetadata != null) {
                    Result.success(cachedMetadata)
                } else {
                    VideoUtils.inspectGalleryVideo(appContext, videoUri)
                }
                val metadata = metadataResult.getOrElse { err ->
                    val message = statusError(err, strings().inspectVideoFailedStatus)
                    _videoUploadState.value = VideoUploadState.Error(message)
                    return@launch
                }

                val customThumbBytes = if (customThumbnailUri != null) {
                    val encoded = VideoUtils.encodeCustomThumbnailJpeg(appContext, customThumbnailUri, hd = hd)
                    if (encoded == null) {
                        _videoUploadState.value = VideoUploadState.Error(
                            strings().thumbnailProcessFailedStatus
                        )
                        return@launch
                    }
                    encoded
                } else {
                    null
                }

                val result = videoFeedRepository.uploadVideo(
                    context = appContext,
                    author = serverAuthor,
                    videoUri = videoUri,
                    metadata = metadata,
                    caption = caption,
                    description = description,
                    customThumbnailBytes = customThumbBytes,
                    hd = hd,
                    onCancelHandle = { cancelFn -> activeUploadCancel = cancelFn },
                    onProgress = { progressState -> _videoUploadState.value = progressState },
                    visibility = visibility,
                    allowShare = allowShare
                )
                activeUploadCancel = null
                result.fold(
                    onSuccess = { videoId ->
                        _videoUploadState.value = VideoUploadState.Success(videoId)
                        _statusMessage.value = strings().videoUploadedFeedStatus
                    },
                    onFailure = { err ->
                        val msg = statusError(err, strings().videoUploadFailedStatus)
                        _videoUploadState.value = VideoUploadState.Error(msg)
                    }
                )
            } catch (e: CancellationException) {
                activeUploadCancel?.invoke()
                activeUploadCancel = null
                _videoUploadState.value = VideoUploadState.Idle
                throw e
            }
        }
    }

    fun reactToVideo(video: VideoPost, current: HeartReaction?, target: HeartReaction?) {
        viewModelScope.launch {
            val result = videoFeedRepository.reactToVideo(
                item = video,
                current = current,
                target = target,
                actorName = currentProfileOrDefault().displayName
            )
            result.onSuccess {
                applyLikedChangeToPager(
                    likedVideosPager,
                    ReactionPlanner.plan(current, target, video.likesCount, video.reactionCounts),
                    target,
                    video.id
                ) { key -> LikedVideo(id = video.id, videoId = video.id, reaction = key) }
            }
            result.onFailure {
                _statusMessage.value = statusError(it, strings().videoLikeUpdateFailedStatus)
            }
        }
    }

    fun addVideoComment(
        video: VideoPost,
        text: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val serverAuthor = serverProfileOrNull() ?: run {
                onResult(false)
                return@launch
            }
            val result = videoFeedRepository.addVideoComment(video, serverAuthor, text)
            result.onFailure {
                _statusMessage.value = statusError(it, strings().commentPostFailedStatus)
            }
            onResult(result.isSuccess)
        }
    }

    fun deleteVideoComment(video: VideoPost, commentId: String) {
        viewModelScope.launch {
            val result = videoFeedRepository.deleteVideoComment(
                videoId = video.id,
                commentId = commentId,
                currentCommentsCount = video.commentsCount
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().commentDeletedStatus },
                onFailure = { statusError(it, strings().commentDeleteFailedStatus) }
            )
        }
    }

    fun incrementVideoShare(videoId: String) {
        viewModelScope.launch {
            videoFeedRepository.incrementVideoShare(videoId)
        }
    }

    fun shareVideoToConversation(video: VideoPost, conversation: Conversation) {
        if (!ContentVisibility.canShare(video.allowShare, video.authorId, currentUserId)) {
            _statusMessage.value = strings().videoShareDisabledStatus
            return
        }
        viewModelScope.launch {
            val summary = buildString {
                append("🎬 Shared video by ${video.authorName}: ${video.caption}")
                if (video.description.isNotBlank()) {
                    append("\n${video.description.take(120)}")
                }
            }.take(1800)
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = summary,
                messageType = "text",
                sharedContentType = "video",
                sharedContentId = video.id
            )
            if (result.isSuccess) {
                videoFeedRepository.incrementVideoShare(video.id)
                _statusMessage.value = strings().videoSharedChatStatus
            } else {
                _statusMessage.value = statusError(result.exceptionOrNull(), strings().videoShareFailedStatus)
            }
        }
    }

    fun deleteVideo(video: VideoPost) {
        viewModelScope.launch {
            val result = videoFeedRepository.deleteVideo(video)
            _statusMessage.value = result.fold(
                onSuccess = { strings().videoDeletedStatus },
                onFailure = { statusError(it, strings().videoDeleteFailedStatus) }
            )
        }
    }

    fun selectReelForComments(reelId: String?) {
        _activeReelForComments.value = reelId
    }

    fun resetReelUploadState() {
        val current = _reelUploadState.value
        if (current !is VideoUploadState.Preparing && current !is VideoUploadState.Uploading) {
            _reelUploadState.value = VideoUploadState.Idle
        }
    }

    fun cancelReelUpload() {
        activeReelUploadCancel?.invoke()
        activeReelUploadCancel = null
        reelUploadJob?.cancel()
        reelUploadJob = null
        _reelUploadState.value = VideoUploadState.Idle
        _statusMessage.value = strings().reelUploadCancelledStatus
    }

    fun uploadReel(
        context: Context,
        videoUri: Uri,
        caption: String,
        musicTitle: String = "",
        musicArtist: String = "",
        customThumbnailUri: Uri? = null,
        cachedMetadata: VideoMediaMetadata? = null,
        hd: Boolean = false,
        visibility: String? = null,
        allowShare: Boolean = true
    ) {
        val currentState = _reelUploadState.value
        if (currentState is VideoUploadState.Preparing || currentState is VideoUploadState.Uploading) {
            return
        }
        val appContext = context.applicationContext
        reelUploadJob = viewModelScope.launch {
            try {
                val serverAuthor = serverProfileOrNull() ?: run {
                    _reelUploadState.value = VideoUploadState.Error(
                        _statusMessage.value
                            ?: strings().liveProfileConfirmFailed
                    )
                    return@launch
                }
                _reelUploadState.value = VideoUploadState.Preparing
                val metadataResult = if (cachedMetadata != null) {
                    Result.success(cachedMetadata)
                } else {
                    VideoUtils.inspectGalleryVideo(appContext, videoUri)
                }
                val metadata = metadataResult.getOrElse { err ->
                    val message = statusError(err, strings().inspectReelFailedStatus)
                    _reelUploadState.value = VideoUploadState.Error(message)
                    return@launch
                }

                VideoUtils.validateReelMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                    _reelUploadState.value =
                        VideoUploadState.Error(statusError(IllegalStateException(msg), strings().reelInvalidStatus))
                    return@launch
                }

                val customThumbBytes = if (customThumbnailUri != null) {
                    val encoded = VideoUtils.encodeCustomThumbnailJpeg(appContext, customThumbnailUri, hd = hd)
                    if (encoded == null) {
                        _reelUploadState.value = VideoUploadState.Error(
                            strings().reelCoverProcessFailedStatus
                        )
                        return@launch
                    }
                    encoded
                } else {
                    null
                }

                val result = reelsRepository.uploadReel(
                    context = appContext,
                    author = serverAuthor,
                    videoUri = videoUri,
                    metadata = metadata,
                    caption = caption,
                    musicTitle = musicTitle,
                    musicArtist = musicArtist,
                    customThumbnailBytes = customThumbBytes,
                    hd = hd,
                    onCancelHandle = { cancelFn -> activeReelUploadCancel = cancelFn },
                    onProgress = { progressState -> _reelUploadState.value = progressState },
                    visibility = visibility,
                    allowShare = allowShare
                )
                activeReelUploadCancel = null
                result.fold(
                    onSuccess = { reelId ->
                        _reelUploadState.value = VideoUploadState.Success(reelId)
                        _statusMessage.value = strings().reelPublishedStatus
                    },
                    onFailure = { err ->
                        val msg = statusError(err, strings().reelUploadFailedStatus)
                        _reelUploadState.value = VideoUploadState.Error(msg)
                    }
                )
            } catch (e: CancellationException) {
                activeReelUploadCancel?.invoke()
                activeReelUploadCancel = null
                _reelUploadState.value = VideoUploadState.Idle
                throw e
            }
        }
    }

    fun reactToReel(reel: ReelItem, current: HeartReaction?, target: HeartReaction?) {
        viewModelScope.launch {
            val result = reelsRepository.reactToReel(
                item = reel,
                current = current,
                target = target,
                actorName = currentProfileOrDefault().displayName
            )
            result.onSuccess {
                applyLikedChangeToPager(
                    likedReelsPager,
                    ReactionPlanner.plan(current, target, reel.likesCount, reel.reactionCounts),
                    target,
                    reel.id
                ) { key -> LikedReel(id = reel.id, reelId = reel.id, reaction = key) }
            }
            result.onFailure {
                _statusMessage.value = statusError(it, strings().reelLikeUpdateFailedStatus)
            }
        }
    }

    fun addReelComment(
        reel: ReelItem,
        text: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val serverAuthor = serverProfileOrNull() ?: run {
                onResult(false)
                return@launch
            }
            val result = reelsRepository.addReelComment(reel, serverAuthor, text)
            result.onFailure {
                _statusMessage.value = statusError(it, strings().commentPostFailedStatus)
            }
            onResult(result.isSuccess)
        }
    }

    fun deleteReelComment(reel: ReelItem, commentId: String) {
        viewModelScope.launch {
            val result = reelsRepository.deleteReelComment(
                reelId = reel.id,
                commentId = commentId,
                currentCommentsCount = reel.commentsCount
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().commentDeletedStatus },
                onFailure = { statusError(it, strings().commentDeleteFailedStatus) }
            )
        }
    }

    fun incrementReelShare(reelId: String) {
        viewModelScope.launch {
            reelsRepository.incrementReelShare(reelId)
        }
    }

    fun shareReelToConversation(reel: ReelItem, conversation: Conversation) {
        if (!ContentVisibility.canShare(reel.allowShare, reel.authorId, currentUserId)) {
            _statusMessage.value = strings().reelShareDisabledStatus
            return
        }
        viewModelScope.launch {
            val musicLabel = ReelsRepository.formatMusicLabel(reel)
            val summary = buildString {
                append("🎥 Shared Reel by ${reel.authorName}: ${reel.caption}")
                append("\n🎵 $musicLabel")
            }.take(1800)
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = summary,
                messageType = "text",
                sharedContentType = "reel",
                sharedContentId = reel.id
            )
            if (result.isSuccess) {
                reelsRepository.incrementReelShare(reel.id)
                _statusMessage.value = strings().reelSharedChatStatus
            } else {
                _statusMessage.value = statusError(result.exceptionOrNull(), strings().reelShareFailedStatus)
            }
        }
    }

    fun deleteReel(reel: ReelItem) {
        viewModelScope.launch {
            val result = reelsRepository.deleteReel(reel)
            _statusMessage.value = result.fold(
                onSuccess = { strings().reelDeletedStatus },
                onFailure = { statusError(it, strings().reelDeleteFailedStatus) }
            )
        }
    }

    /**
     * Server-confirmed profile for content creates, or null after showing
     * a clear error. Content creates are identity-locked in rules to the
     * real public_profiles doc, so they must never use the client-side
     * fallback profile below.
     */
    private suspend fun serverProfileOrNull(): PublicProfile? {
        val result = socialRepository.requireServerProfile()
        result.onFailure { err ->
            _statusMessage.value =
                statusError(err, strings().liveProfileConfirmFailed)
        }
        return result.getOrNull()
    }

    // Display/actor-name fallback only (reactions, chat sender name).
    // Never for content creates — those go through serverProfileOrNull()
    // here and requireServerProfile() again in the repositories.
    private fun currentProfileOrDefault(): PublicProfile {
        val current = (myProfileState.value as? UiState.Success)?.data
        if (current != null) return current
        val authUser = Firebase.auth.currentUser?.takeIf { it.uid == currentUserId }
        return if (authUser != null) {
            SocialRepository.buildDefaultProfile(authUser)
        } else {
            SocialRepository.buildDefaultProfile(
                uid = currentUserId,
                displayName = null,
                email = null,
                photoUrl = null
            )
        }
    }

    fun createPost(
        context: Context,
        content: String,
        imageUri: Uri?,
        hd: Boolean = false,
        photoUrl: String? = null,
        visibility: String? = null,
        allowShare: Boolean = true
    ) {
        viewModelScope.launch {
            // Orphan lock: lambai check repo se pehle (UI upload se bhi
            // pehle check karta hai; ye dusri deewar hai).
            if (content.trim().length > 2000) {
                _statusMessage.value = strings().postTooLongStatus
                return@launch
            }
            // Screens upload the picked photo to Cloudinary first and pass
            // photoUrl; a uri without a URL means that upload did not
            // happen, so fail honestly instead of writing Firestore base64.
            if (photoUrl.isNullOrBlank() && imageUri != null) {
                _statusMessage.value = strings().photoUploadFailedRetryStatus
                return@launch
            }
            val serverAuthor = serverProfileOrNull() ?: return@launch
            val result = socialRepository.createPost(
                serverAuthor, content, photoUrl = photoUrl,
                visibility = visibility, allowShare = allowShare
            )

            _statusMessage.value = result.fold(
                onSuccess = { if (hd && imageUri != null) strings().hdPostSharedStatus else strings().postSharedStatus },
                onFailure = { statusError(it, strings().postCreateFailedStatus) }
            )
        }
    }

    fun reactToPost(post: Post, current: HeartReaction?, target: HeartReaction?) {
        viewModelScope.launch {
            val result = socialRepository.reactToPost(
                item = post,
                current = current,
                target = target,
                actorName = currentProfileOrDefault().displayName
            )
            result.onSuccess {
                applyLikedChangeToPager(
                    likedPostsPager,
                    ReactionPlanner.plan(current, target, post.likesCount, post.reactionCounts),
                    target,
                    post.id
                ) { key -> LikedPost(id = post.id, postId = post.id, reaction = key) }
            }
            result.onFailure {
                _statusMessage.value = statusError(it, strings().likeUpdateFailedStatus)
            }
        }
    }

    fun addComment(
        post: Post,
        text: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val serverAuthor = serverProfileOrNull() ?: run {
                onResult(false)
                return@launch
            }
            val result = socialRepository.addComment(post, serverAuthor, text)
            result.onFailure {
                _statusMessage.value = statusError(it, strings().commentPostFailedStatus)
            }
            onResult(result.isSuccess)
        }
    }

    fun deletePostComment(postId: String, commentId: String) {
        viewModelScope.launch {
            val result = socialRepository.deletePostComment(postId, commentId)
            _statusMessage.value = result.fold(
                onSuccess = { strings().commentDeletedStatus },
                onFailure = { statusError(it, strings().commentDeleteFailedStatus) }
            )
        }
    }

    fun incrementShare(postId: String) {
        viewModelScope.launch {
            socialRepository.incrementPostShare(postId)
        }
    }

    fun changeContentPrivacy(
        collection: String,
        contentId: String,
        visibility: String,
        allowShare: Boolean
    ) {
        viewModelScope.launch {
            val result = socialRepository.updateContentPrivacy(
                collection, contentId, visibility, allowShare
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().privacyChangedStatus },
                onFailure = { statusError(it, strings().privacyChangeFailedStatus) }
            )
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = socialRepository.deletePost(postId)
            _statusMessage.value = result.fold(
                onSuccess = { strings().postRemovedStatus },
                onFailure = { statusError(it, strings().postDeleteFailedStatus) }
            )
        }
    }

    fun createStory(
        context: Context,
        caption: String,
        backgroundHex: String,
        imageUri: Uri?,
        hd: Boolean = false,
        photoUrl: String? = null,
        visibility: String? = null,
        allowShare: Boolean = true
    ) {
        viewModelScope.launch {
            if (caption.trim().length > 300) {
                _statusMessage.value = strings().storyCaptionTooLongStatus
                return@launch
            }
            if (photoUrl.isNullOrBlank() && imageUri != null) {
                _statusMessage.value = strings().storyPhotoUploadFailedStatus
                return@launch
            }
            val serverAuthor = serverProfileOrNull() ?: return@launch
            val result = socialRepository.createStory(
                author = serverAuthor,
                caption = caption,
                backgroundHex = backgroundHex,
                photoUrl = photoUrl,
                visibility = visibility,
                allowShare = allowShare
            )
            _statusMessage.value = result.fold(
                onSuccess = { if (hd && imageUri != null) strings().hdStoryPublishedStatus else strings().storyPublishedStatus },
                onFailure = { statusError(it, strings().storyPublishFailedStatus) }
            )
        }
    }

    fun resetStoryUploadState() {
        val current = _storyUploadState.value
        if (current !is VideoUploadState.Preparing && current !is VideoUploadState.Uploading) {
            _storyUploadState.value = VideoUploadState.Idle
        }
    }

    fun cancelStoryUpload() {
        activeStoryUploadCancel?.invoke()
        activeStoryUploadCancel = null
        storyUploadJob?.cancel()
        storyUploadJob = null
        _storyUploadState.value = VideoUploadState.Idle
        _statusMessage.value = strings().storyVideoUploadCancelledStatus
    }

    fun uploadStoryVideo(
        context: Context,
        videoUri: Uri,
        caption: String,
        backgroundHex: String,
        cachedMetadata: VideoMediaMetadata? = null,
        hd: Boolean = false,
        visibility: String? = null,
        allowShare: Boolean = true
    ) {
        val currentState = _storyUploadState.value
        if (currentState is VideoUploadState.Preparing || currentState is VideoUploadState.Uploading) {
            return
        }
        val appContext = context.applicationContext
        storyUploadJob = viewModelScope.launch {
            try {
                val serverAuthor = serverProfileOrNull() ?: run {
                    _storyUploadState.value = VideoUploadState.Error(
                        _statusMessage.value
                            ?: strings().liveProfileConfirmFailed
                    )
                    return@launch
                }
                _storyUploadState.value = VideoUploadState.Preparing
                val metadataResult = if (cachedMetadata != null) {
                    Result.success(cachedMetadata)
                } else {
                    VideoUtils.inspectStoryVideo(appContext, videoUri)
                }
                val metadata = metadataResult.getOrElse { err ->
                    val message = statusError(err, strings().inspectStoryVideoFailedStatus)
                    _storyUploadState.value = VideoUploadState.Error(message)
                    return@launch
                }

                VideoUtils.validateStoryVideoMetadata(metadata.fileSizeBytes, metadata.durationMs)?.let { msg ->
                    _storyUploadState.value =
                        VideoUploadState.Error(
                            statusError(IllegalStateException(msg), strings().storyVideoInvalidStatus)
                        )
                    return@launch
                }

                val result = socialRepository.createVideoStory(
                    context = appContext,
                    author = serverAuthor,
                    caption = caption,
                    backgroundHex = backgroundHex,
                    videoUri = videoUri,
                    metadata = metadata,
                    hd = hd,
                    onCancelHandle = { cancelFn -> activeStoryUploadCancel = cancelFn },
                    onProgress = { progressState -> _storyUploadState.value = progressState },
                    visibility = visibility,
                    allowShare = allowShare
                )
                activeStoryUploadCancel = null
                result.fold(
                    onSuccess = { storyId ->
                        _storyUploadState.value = VideoUploadState.Success(storyId)
                        _statusMessage.value = strings().videoStoryPublishedStatus
                    },
                    onFailure = { err ->
                        val msg = statusError(err, strings().storyVideoUploadFailedStatus)
                        _storyUploadState.value = VideoUploadState.Error(msg)
                    }
                )
            } catch (e: CancellationException) {
                activeStoryUploadCancel?.invoke()
                activeStoryUploadCancel = null
                _storyUploadState.value = VideoUploadState.Idle
                throw e
            }
        }
    }

    fun deleteStory(story: Story) {
        viewModelScope.launch {
            val result = socialRepository.deleteStory(story)
            _statusMessage.value = result.fold(
                onSuccess = { strings().storyDeletedStatus },
                onFailure = { statusError(it, strings().storyDeleteFailedStatus) }
            )
        }
    }

    fun markStoryViewed(storyId: String) {
        viewModelScope.launch {
            socialRepository.markStoryViewed(storyId)
        }
    }

    /** Account privacy: public / friends / private (also the default
     *  visibility for new content; existing content is unchanged). */
    fun setAccountVisibility(visibility: String) {
        viewModelScope.launch {
            val result = socialRepository.updateAccountVisibility(visibility)
            _statusMessage.value = result.fold(
                onSuccess = {
                    strings().accountPrivacyStatus.format(
                        when (ContentVisibility.normalize(visibility)) {
                            ContentVisibility.FRIENDS -> strings().privacyFriendsLabel
                            ContentVisibility.PRIVATE -> strings().privacyPrivateLabel
                            else -> strings().privacyPublicLabel
                        }
                    )
                },
                onFailure = {
                    statusError(it, strings().privacySettingSaveFailedStatus)
                }
            )
        }
    }

    fun sendFriendRequest(target: PublicProfile) {
        viewModelScope.launch {
            val serverAuthor = serverProfileOrNull() ?: return@launch
            val result = socialRepository.sendFriendRequest(serverAuthor, target)
            _statusMessage.value = result.fold(
                onSuccess = { strings().friendRequestSentToStatus.format(target.displayName) },
                onFailure = { statusError(it, strings().friendRequestSendFailedStatus) }
            )
        }
    }

    fun acceptFriendRequest(friendship: Friendship) {
        viewModelScope.launch {
            val result = socialRepository.acceptFriendRequest(
                friendship,
                currentProfileOrDefault().displayName
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().nowFriendsStatus },
                onFailure = { statusError(it, strings().friendRequestAcceptFailedStatus) }
            )
        }
    }

    fun removeFriendship(friendshipId: String) {
        viewModelScope.launch {
            val result = socialRepository.removeFriendship(friendshipId)
            result.onFailure {
                _statusMessage.value = statusError(it, strings().friendshipUpdateFailedStatus)
            }
        }
    }

    fun openDirectChat(partnerUid: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val result = chatAndCallRepository.getOrCreateDirectConversation(partnerUid)
            result.fold(
                onSuccess = { convId -> onReady(convId) },
                onFailure = { _statusMessage.value = statusError(it, strings().openChatFailedStatus) }
            )
        }
    }

    fun openSavedMessages(onReady: (String) -> Unit) {
        openDirectChat(currentUserId, onReady)
    }

    fun createGroupChat(title: String, memberUids: List<String>, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val result = chatAndCallRepository.createGroupConversation(title, memberUids)
            result.fold(
                onSuccess = { convId -> onReady(convId) },
                onFailure = { _statusMessage.value = statusError(it, strings().createGroupFailedStatus) }
            )
        }
    }

    fun addGroupMembers(conversation: Conversation, memberUids: List<String>) {
        if (memberUids.isEmpty()) return
        viewModelScope.launch {
            val result = chatAndCallRepository.addMembersToGroup(conversation, memberUids)
            _statusMessage.value = result.fold(
                onSuccess = { strings().groupMembersUpdatedStatus },
                onFailure = { statusError(it, strings().addMembersFailedStatus) }
            )
        }
    }

    fun setTypingStatus(conversation: Conversation, isTyping: Boolean) {
        viewModelScope.launch {
            chatAndCallRepository.updateTypingStatus(conversation, isTyping)
        }
    }

    fun sendChatMessage(
        context: Context,
        conversation: Conversation,
        text: String,
        imageUri: Uri? = null,
        messageType: String = if (imageUri != null) "image" else "text",
        durationSec: Long? = null,
        hd: Boolean = false,
        photoUrl: String? = null,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            if (photoUrl.isNullOrBlank() && imageUri != null) {
                _statusMessage.value = strings().photoUploadFailedRetryStatus
                onResult(false)
                return@launch
            }
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = text,
                messageType = messageType,
                durationSec = durationSec,
                photoUrl = photoUrl
            )
            result.onFailure {
                _statusMessage.value = statusError(it, strings().messageSendFailedStatus)
            }
            onResult(result.isSuccess)
        }
    }

    /**
     * Sends a recorded voice note: uploads to Cloudinary, then writes the
     * message with audioUrl only. Failure is shown honestly in Roman Urdu;
     * the recording file is always cleaned up and nothing falls back to
     * Firestore base64.
     */
    fun sendVoiceNote(conversation: Conversation, note: RecordedAudioNote) {
        _pendingVoiceNotes.value = _pendingVoiceNotes.value +
            (conversation.id to ((_pendingVoiceNotes.value[conversation.id] ?: emptyList()) + note.durationSec))
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    if (note.file.exists()) note.file.readBytes() else ByteArray(0)
                }
                if (bytes.isEmpty()) {
                    _statusMessage.value =
                        strings().voiceNoteFileMissingStatus
                    return@launch
                }
                _statusMessage.value = strings().voiceNoteSendingStatus
                val result = chatAndCallRepository.sendVoiceNote(
                    conversation = conversation,
                    senderName = currentProfileOrDefault().displayName,
                    audioBytes = bytes,
                    durationSec = note.durationSec
                )
                result.fold(
                    onSuccess = {
                        _statusMessage.value = strings().voiceNoteSentStatus
                        // Push only after the real message exists, so the
                        // Worker's event verification can find it.
                        conversation.participantUids
                            .filter { it.isNotBlank() && it != currentUserId }
                            .forEach { recipient ->
                                TjPush.notify(
                                    recipient,
                                    PushNotifyClient.EVENT_MESSAGE,
                                    "🎤 Voice note",
                                    conversationId = conversation.id
                                )
                            }
                    },
                    onFailure = {
                        _statusMessage.value = statusError(it, strings().voiceNoteSendFailedStatus)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value =
                    strings().voiceNoteSendFailedStatus
            } finally {
                val remaining = (_pendingVoiceNotes.value[conversation.id] ?: emptyList())
                    .toMutableList().apply { remove(note.durationSec) }
                _pendingVoiceNotes.value = if (remaining.isEmpty()) {
                    _pendingVoiceNotes.value - conversation.id
                } else {
                    _pendingVoiceNotes.value + (conversation.id to remaining)
                }
                runCatching { note.file.delete() }
            }
        }
    }

    fun resetChatVideoUploadState() {
        val current = _chatVideoUploadState.value
        if (current !is VideoUploadState.Preparing && current !is VideoUploadState.Uploading) {
            _chatVideoUploadState.value = VideoUploadState.Idle
        }
    }

    fun cancelChatVideoUpload() {
        activeChatVideoUploadCancel?.invoke()
        activeChatVideoUploadCancel = null
        chatVideoUploadJob?.cancel()
        chatVideoUploadJob = null
        _chatVideoUploadState.value = VideoUploadState.Idle
        _statusMessage.value = strings().videoSendCancelledStatus
    }

    fun sendChatVideo(
        context: Context,
        conversation: Conversation,
        videoUri: Uri,
        caption: String,
        hd: Boolean = false,
        cachedMetadata: VideoMediaMetadata? = null
    ) {
        val currentState = _chatVideoUploadState.value
        if (currentState is VideoUploadState.Preparing || currentState is VideoUploadState.Uploading) {
            return
        }
        val appContext = context.applicationContext
        chatVideoUploadJob = viewModelScope.launch {
            try {
                _chatVideoUploadState.value = VideoUploadState.Preparing
                val metadataResult = if (cachedMetadata != null) {
                    Result.success(cachedMetadata)
                } else {
                    VideoUtils.inspectGalleryVideo(appContext, videoUri)
                }
                val metadata = metadataResult.getOrElse { err ->
                    val message = statusError(err, strings().inspectVideoFailedStatus)
                    _chatVideoUploadState.value = VideoUploadState.Error(message)
                    _statusMessage.value = message
                    return@launch
                }

                val result = chatAndCallRepository.sendVideoMessage(
                    context = appContext,
                    conversation = conversation,
                    senderName = currentProfileOrDefault().displayName,
                    videoUri = videoUri,
                    metadata = metadata,
                    caption = caption,
                    hd = hd,
                    onCancelHandle = { cancelFn -> activeChatVideoUploadCancel = cancelFn },
                    onProgress = { progressState -> _chatVideoUploadState.value = progressState }
                )
                activeChatVideoUploadCancel = null
                result.fold(
                    onSuccess = { mediaId ->
                        _chatVideoUploadState.value = VideoUploadState.Success(mediaId)
                        conversation.participantUids
                            .filter { it.isNotBlank() && it != currentUserId }
                            .forEach { recipient ->
                                TjPush.notify(
                                    recipient,
                                    PushNotifyClient.EVENT_MESSAGE,
                                    caption.ifBlank { "🎬 Video" },
                                    conversationId = conversation.id
                                )
                            }
                    },
                    onFailure = { err ->
                        val msg = statusError(err, strings().videoSendFailedStatus)
                        _chatVideoUploadState.value = VideoUploadState.Error(msg)
                        _statusMessage.value = msg
                    }
                )
            } catch (e: CancellationException) {
                activeChatVideoUploadCancel?.invoke()
                activeChatVideoUploadCancel = null
                _chatVideoUploadState.value = VideoUploadState.Idle
                throw e
            }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val result = chatAndCallRepository.deleteMessage(conversationId, messageId)
            result.onFailure {
                _statusMessage.value = statusError(it, strings().messageDeleteFailedStatus)
            }
        }
    }

    fun setPinnedMessage(conversationId: String, messageId: String) {
        if (conversationId.isBlank()) return
        viewModelScope.launch {
            chatAndCallRepository.setPinnedMessage(conversationId, messageId)
                .onFailure { _statusMessage.value = statusError(it, strings().messagePinFailedStatus) }
        }
    }

    fun toggleMessageReaction(conversationId: String, messageId: String, reaction: String) {
        if (conversationId.isBlank() || messageId.isBlank()) return
        viewModelScope.launch {
            chatAndCallRepository.toggleMessageReaction(conversationId, messageId, reaction)
                .onFailure { _statusMessage.value = statusError(it, strings().messageReactFailedStatus) }
        }
    }

    fun markConversationMessagesSeen(conversationId: String, messages: List<ChatMessage>) {
        if (conversationId.isBlank() || messages.isEmpty()) return
        viewModelScope.launch {
            chatAndCallRepository.markMessagesSeen(conversationId, messages)
        }
    }

    /**
     * Photo URL to store when sharing/forwarding stored media: reuse the
     * existing URL, or re-upload legacy base64 bytes to Cloudinary once so
     * the new message never copies base64. Null + status message on failure.
     */
    /** Bounded download of a Cloudinary photo for forward re-upload. */
    private suspend fun downloadPhotoBytes(url: String): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                if (!url.startsWith("https://res.cloudinary.com/")) return@withContext null
                val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 20000
                    instanceFollowRedirects = false
                }
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16384)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > 8 * 1024 * 1024) return@withContext null
                        out.write(buf, 0, n)
                    }
                    out.toByteArray().takeIf { it.isNotEmpty() }
                }
            } catch (_: Exception) {
                null
            }
        }

    private suspend fun resolveSharedPhotoUrl(
        photoUrl: String,
        photoBase64: String,
        originalSenderId: String = currentUserId
    ): String? =
        when (ImageUtils.legacyMediaAction(photoUrl, photoBase64)) {
            LegacyMediaAction.USE_URL -> {
                // Message rules only accept photoUrl in sender's own
                // Cloudinary folder. Forwarding someone else's photo must
                // re-upload into my folder, never copy their URL.
                if (originalSenderId == currentUserId ||
                    photoUrl.contains("/tj_chatt/images/$currentUserId/")
                ) {
                    photoUrl.trim()
                } else {
                    val bytes = downloadPhotoBytes(photoUrl.trim())
                    if (bytes == null) {
                        _statusMessage.value = strings().photoDownloadForwardFailedStatus
                        null
                    } else {
                        tjUploadPhotoBytes(bytes).getOrElse { err ->
                            _statusMessage.value = statusError(err, strings().photoUploadForwardFailedStatus)
                            null
                        }
                    }
                }
            }
            LegacyMediaAction.NONE -> null
            LegacyMediaAction.REUPLOAD_BASE64 -> {
                val bytes = ImageUtils.decodeBase64ToBytes(photoBase64)
                if (bytes == null) {
                    _statusMessage.value = strings().oldPhotoReadShareFailedStatus
                    null
                } else {
                    tjUploadPhotoBytes(bytes).getOrElse { err ->
                        _statusMessage.value = statusError(err, strings().photoUploadShareFailedStatus)
                        null
                    }
                }
            }
        }

    fun sharePostToConversation(post: Post, conversation: Conversation) {
        if (!ContentVisibility.canShare(post.allowShare, post.authorId, currentUserId)) {
            _statusMessage.value = strings().postShareDisabledStatus
            return
        }
        viewModelScope.launch {
            // No copied photo URL: chat renders a live shared card via
            // sharedContentType/Id, so privacy/don't-share stays enforced
            // and another author's folder URL never hits message rules.
            val summary = "Shared post by ${post.authorName}: ${post.content.ifBlank { "📷 Photo" }}".take(400)
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = summary,
                messageType = "text",
                sharedContentType = "post",
                sharedContentId = post.id
            )
            if (result.isSuccess) {
                socialRepository.incrementPostShare(post.id)
                _statusMessage.value = strings().postSharedChatStatus
            } else {
                _statusMessage.value = statusError(result.exceptionOrNull(), strings().postShareFailedStatus)
            }
        }
    }

    fun startCall(callee: PublicProfile, callType: String) {
        val blockedIds = (privateAccountState.value as? UiState.Success)?.data?.blockedUserIds.orEmpty()
        if (callee.userId in blockedIds) {
            _statusMessage.value = strings().unblockBeforeCallStatus.format(callee.displayName)
            return
        }
        val activeCalls = (activeCallsState.value as? UiState.Success)?.data.orEmpty()
        if (activeCalls.isNotEmpty()) {
            _statusMessage.value = strings().finishCurrentCallStatus
            return
        }
        viewModelScope.launch {
            val result = chatAndCallRepository.startCall(
                callerName = currentProfileOrDefault().displayName,
                calleeId = callee.userId,
                calleeName = callee.displayName,
                callType = callType
            )
            result.onSuccess { callId ->
                // Push after the ringing doc exists, with its exact id:
                // Worker does one doc-get, no query, no retry wait.
                TjPush.notify(
                    callee.userId,
                    PushNotifyClient.EVENT_CALL,
                    if (callType == "video") "Video call" else "Voice call",
                    callId = callId
                )
            }
            result.onFailure {
                _statusMessage.value = statusError(it, strings().callPlaceFailedStatus)
            }
        }
    }

    fun updateCallStatus(call: CallSession, status: String, elapsedSeconds: Int = 0) {
        viewModelScope.launch {
            val updateResult = chatAndCallRepository.updateCallStatus(call.id, status)
            if (updateResult.isSuccess && status in listOf("ended", "declined", "missed")) {
                val partnerId = if (call.callerId == currentUserId) call.calleeId else call.callerId
                chatAndCallRepository.logCallSummaryToChat(
                    partnerUid = partnerId,
                    senderName = currentProfileOrDefault().displayName,
                    callType = call.callType,
                    status = status,
                    durationSec = elapsedSeconds
                )
            }
        }
    }

    fun sendCallOffer(callId: String, offerSdp: String) {
        viewModelScope.launch {
            chatAndCallRepository.updateCallOfferSdp(callId, offerSdp).onFailure {
                Log.w(TAG, "sendCallOffer failed: ${it.localizedMessage}")
                _statusMessage.value = statusError(it, strings().callOfferSendFailedStatus)
            }
        }
    }

    fun sendCallAnswer(callId: String, answerSdp: String) {
        viewModelScope.launch {
            chatAndCallRepository.updateCallAnswerSdp(callId, answerSdp).onFailure {
                Log.w(TAG, "sendCallAnswer failed: ${it.localizedMessage}")
                _statusMessage.value = statusError(it, strings().callAnswerSendFailedStatus)
            }
        }
    }

    fun sendIceCandidate(call: CallSession, sdpMid: String, sdpMLineIndex: Int, candidate: String) {
        viewModelScope.launch {
            chatAndCallRepository.addIceCandidate(call, sdpMid, sdpMLineIndex, candidate)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        val unreadIds = notifications.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            socialRepository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    fun markNotificationRead(notification: AppNotification) {
        if (notification.read || notification.id.isBlank()) return
        viewModelScope.launch {
            socialRepository.markAllNotificationsRead(currentUserId, listOf(notification.id))
        }
    }

    /** Opening a chat clears its message notifications so badges drop. */
    fun markConversationNotificationsRead(conversationId: String) {
        if (conversationId.isBlank()) return
        val ids = (notificationsState.value as? UiState.Success)?.data
            ?.filter { !it.read && it.type == "message" && it.targetId == conversationId }
            ?.map { it.id }
            .orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            socialRepository.markAllNotificationsRead(currentUserId, ids)
        }
    }

    fun refreshDirectory() {
        viewModelScope.launch {
            _isRefreshingDirectory.value = true
            val result = socialRepository.refreshPublicProfiles()
            _isRefreshingDirectory.value = false
            result.fold(
                onSuccess = { list ->
                    val others = list.count { it.userId != currentUserId }
                    _statusMessage.value = if (others > 0) {
                        strings().directorySyncedCountStatus.format(others)
                    } else {
                        strings().directorySyncedInviteStatus
                    }
                },
                onFailure = {
                    _statusMessage.value = statusError(it, strings().directoryRefreshFailedStatus)
                }
            )
        }
    }

    fun updateProfile(context: Context, displayName: String, handle: String, bio: String, avatarUri: Uri?, avatarUrl: String? = null) {
        viewModelScope.launch {
            if (displayName.trim().length !in 1..60 ||
                com.torjanan.tjchatt.data.model.ProfileSearchKeys.normalizeHandle(handle) == null ||
                bio.trim().length > 220
            ) {
                _statusMessage.value =
                    strings().profileFieldsLimitStatus
                return@launch
            }
            if (avatarUrl.isNullOrBlank() && avatarUri != null) {
                _statusMessage.value = strings().profilePhotoUploadFailedStatus
                return@launch
            }
            val result = socialRepository.updateMyProfile(
                displayName, handle, bio, avatarUrl = avatarUrl
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().profileUpdatedStatus },
                onFailure = { statusError(it, strings().profileUpdateFailedStatus) }
            )
        }
    }

    fun updateProfileWithAvatarUrl(displayName: String, handle: String, bio: String, avatarUrl: String) {
        viewModelScope.launch {
            if (displayName.trim().length !in 1..60 ||
                com.torjanan.tjchatt.data.model.ProfileSearchKeys.normalizeHandle(handle) == null ||
                bio.trim().length > 220
            ) {
                _statusMessage.value =
                    strings().profileFieldsLimitStatus
                return@launch
            }
            val result = socialRepository.updateMyProfile(
                displayName, handle, bio, avatarUrl = avatarUrl
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().profileUpdatedStatus },
                onFailure = { statusError(it, strings().profileUpdateFailedStatus) }
            )
        }
    }

    fun updateProfileWithDrawable(
        context: Context,
        displayName: String,
        handle: String,
        bio: String,
        drawableResId: Int
    ) {
        viewModelScope.launch {
            if (displayName.trim().length !in 1..60 ||
                com.torjanan.tjchatt.data.model.ProfileSearchKeys.normalizeHandle(handle) == null ||
                bio.trim().length > 220
            ) {
                _statusMessage.value =
                    strings().profileFieldsLimitStatus
                return@launch
            }
            val uri = Uri.parse("android.resource://${context.packageName}/$drawableResId")
            // Creator photo also goes to Cloudinary (avatarUrl); failure is
            // shown honestly, never stored as Firestore base64.
            val bytes = ImageUtils.encodeUriToJpegBytes(context, uri)
            if (bytes == null) {
                _statusMessage.value = strings().tjPhotoReadFailedStatus
                return@launch
            }
            val avatarUrl = tjUploadPhotoBytes(bytes).getOrElse { err ->
                _statusMessage.value = statusError(err, strings().tjPhotoUploadFailedStatus)
                return@launch
            }
            val result = socialRepository.updateMyProfile(
                displayName, handle, bio, avatarUrl = avatarUrl
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().profileUpdatedTjPhotoStatus },
                onFailure = { statusError(it, strings().profileUpdateFailedStatus) }
            )
        }
    }

    fun forwardChatMessageToConversation(message: ChatMessage, targetConversation: Conversation) {
        viewModelScope.launch {
            val isVoice = message.messageType == "voice_note" && message.hasPlayableVoice
            val forwardedText = when {
                isVoice -> "↪ Forwarded Voice Note"
                message.text.isNotBlank() -> "↪ Forwarded:\n${message.text}".take(1950)
                message.photoUrl.isNotBlank() || message.photoBase64.isNotBlank() -> "↪ Forwarded Photo"
                else -> "↪ Forwarded Message"
            }
            // Legacy base64 photo/voice is re-uploaded once and forwarded
            // as a Cloudinary URL; failure stops the forward honestly
            // instead of copying base64 into the target chat.
            val forwardedPhotoUrl = if (isVoice) {
                null
            } else {
                resolveSharedPhotoUrl(message.photoUrl, message.photoBase64, message.senderId)
            }
            if (!isVoice && forwardedPhotoUrl == null &&
                (message.photoUrl.isNotBlank() || message.photoBase64.isNotBlank())
            ) {
                return@launch
            }
            var forwardedAudioUrl = message.audioUrl.takeIf { isVoice && it.isNotBlank() }
            if (isVoice && forwardedAudioUrl == null && message.audioBase64.isNotBlank()) {
                val bytes = ImageUtils.decodeBase64ToBytes(message.audioBase64)
                if (bytes == null) {
                    _statusMessage.value = strings().oldVoiceNoteReadForwardFailedStatus
                    return@launch
                }
                forwardedAudioUrl = tjUploadVoiceBytes(bytes).getOrElse { err ->
                    _statusMessage.value = statusError(err, strings().voiceNoteUploadForwardFailedStatus)
                    return@launch
                }
            }
            val result = chatAndCallRepository.sendMessage(
                conversation = targetConversation,
                senderName = currentProfileOrDefault().displayName,
                text = forwardedText,
                messageType = when {
                    isVoice -> "voice_note"
                    forwardedPhotoUrl != null -> "image"
                    else -> "text"
                },
                photoUrl = forwardedPhotoUrl,
                audioUrl = forwardedAudioUrl,
                durationSec = message.durationSec.takeIf { isVoice },
                // A shared post/video/reel card must forward as a card,
                // not plain caption text: passing the shared ids lets
                // rules re-check visibility + don't-share on create, so
                // content the owner later made private (or don't-share)
                // fails closed instead of leaking its caption/description
                // into a new chat, and the tappable card survives.
                sharedContentType = message.sharedContentType.takeIf { it.isNotBlank() },
                sharedContentId = message.sharedContentId.takeIf { it.isNotBlank() }
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings().messageForwardedStatus },
                onFailure = { statusError(it, strings().messageForwardFailedStatus) }
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(currentUserId, enabled)
            socialRepository.updatePrivateSettings(darkMode = enabled)
        }
    }

    fun setUniverseLiteMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setUniverseLiteMode(currentUserId, enabled)
        }
    }

    fun toggleSavedPost(postId: String) {
        viewModelScope.launch {
            preferencesManager.toggleSavedPost(currentUserId, postId)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(currentUserId, enabled)
            socialRepository.updatePrivateSettings(notificationsEnabled = enabled)
        }
    }

    @Volatile private var hideOnlineStatusCached = false

    // Hide-online leak lock: offline ek dafa likh diya to heartbeat
    // dobara profile updatedAt NAHI badalta, warna doosra banda har
    // 2 minute ki write se app khulne/band honay ka waqt track kar
    // sakta tha jab ke screen par offline dikhta tha.
    @Volatile private var presenceOfflineWrittenForUid: String? = null

    fun setHideOnlineStatus(enabled: Boolean) {
        hideOnlineStatusCached = enabled
        viewModelScope.launch {
            preferencesManager.setHideOnlineStatus(currentUserId, enabled)
            // Apply immediately: hiding goes offline now; unhiding
            // comes back online without waiting for next heartbeat.
            val result = socialRepository.updateOnlineStatus(!enabled)
            if (result.isSuccess) {
                presenceOfflineWrittenForUid =
                    if (enabled) currentUserId else null
            }
        }
    }

    fun setHideLockscreenPreview(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setHideLockscreenPreview(currentUserId, enabled)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferencesManager.setLanguage(currentUserId, language)
            socialRepository.updatePrivateSettings(language = language)
        }
    }

    fun setTurnRelayOnlyTest(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setTurnRelayOnlyTest(currentUserId, enabled)
        }
    }

    fun syncPreferencesFromAccount(account: PrivateAccount) {
        viewModelScope.launch {
            val creamyResetApplied = preferencesManager.syncFromPrivateAccount(
                uid = currentUserId,
                darkMode = account.darkMode,
                notificationsEnabled = account.notificationsEnabled,
                language = account.language
            )
            if (creamyResetApplied) {
                // Server still held the old dark default: write the creamy
                // choice back so every device/install opens creamy too.
                socialRepository.updatePrivateSettings(darkMode = false)
            }
        }
    }

    fun registerDeviceFcmToken(token: String, appVersion: String) {
        viewModelScope.launch {
            socialRepository.registerFcmToken(token = token, appVersion = appVersion)
        }
    }

    suspend fun unregisterDeviceFcmToken(token: String) {
        socialRepository.unregisterFcmToken(uid = currentUserId, token = token)
    }

    fun toggleBlockUser(targetUid: String, currentBlocked: List<String>) {
        viewModelScope.launch {
            // Freshest known list wins over a stale UI snapshot, so two
            // quick blocks cannot overwrite each other.
            val freshBlocked = (privateAccountState.value as? UiState.Success)
                ?.data?.blockedUserIds ?: currentBlocked
            if (targetUid !in freshBlocked && freshBlocked.size >= 200) {
                _statusMessage.value =
                    strings().blockListFullStatus
                return@launch
            }
            val updated = if (targetUid in freshBlocked) {
                freshBlocked - targetUid
            } else {
                freshBlocked + targetUid
            }
            val result = socialRepository.updatePrivateSettings(blockedUserIds = updated)
            if (result.isSuccess && targetUid in updated) {
                socialRepository.severTiesOnBlock(targetUid)
            }
            _statusMessage.value = result.fold(
                onSuccess = {
                    if (targetUid in updated) strings().userBlockedStatus else strings().userUnblockedStatus
                },
                onFailure = { statusError(it, strings().blockListUpdateFailedStatus) }
            )
        }
    }

    fun setOnlineStatus(online: Boolean) {
        viewModelScope.launch {
            // Read the hide choice fresh each heartbeat so a cold
            // start never leaks "online" before settings load.
            val hide = try {
                preferencesManager.preferencesFor(currentUserId)
                    .firstOrNull()?.hideOnlineStatus ?: hideOnlineStatusCached
            } catch (_: Throwable) {
                hideOnlineStatusCached
            }
            hideOnlineStatusCached = hide
            val serverStatus =
                (myProfileState.value as? UiState.Success)?.data?.onlineStatus
            // Hide-online leak lock (BlockedVisibilityLogic): hidden
            // heartbeat profile updatedAt dobara nahi badalta.
            when (
                BlockedVisibilityLogic.presenceWrite(
                    wantOnline = online,
                    hideOnline = hide,
                    serverOnlineStatus = serverStatus,
                    offlineAlreadyWritten =
                        presenceOfflineWrittenForUid == currentUserId
                )
            ) {
                BlockedVisibilityLogic.PresenceWrite.SKIP -> {
                    if (hide && serverStatus != null &&
                        serverStatus != "online"
                    ) {
                        presenceOfflineWrittenForUid = currentUserId
                    }
                }
                BlockedVisibilityLogic.PresenceWrite.WRITE_ONLINE -> {
                    val result = socialRepository.updateOnlineStatus(true)
                    if (result.isSuccess) {
                        presenceOfflineWrittenForUid = null
                    }
                }
                BlockedVisibilityLogic.PresenceWrite.WRITE_OFFLINE -> {
                    val result = socialRepository.updateOnlineStatus(false)
                    if (result.isSuccess) {
                        presenceOfflineWrittenForUid = currentUserId
                    }
                }
            }
        }
    }


    suspend fun setOfflineBeforeSignOut() {
        if (presenceOfflineWrittenForUid == currentUserId) return
        val result = socialRepository.updateOnlineStatus(false)
        if (result.isSuccess) {
            presenceOfflineWrittenForUid = currentUserId
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}

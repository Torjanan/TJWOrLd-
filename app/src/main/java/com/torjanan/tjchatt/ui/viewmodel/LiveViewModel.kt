package com.torjanan.tjchatt.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.torjanan.tjchatt.core.AppStrings
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.core.stringsForLanguage
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.LiveComment
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.data.model.LiveGiftOption
import com.torjanan.tjchatt.data.model.liveGiftFromComment
import com.torjanan.tjchatt.data.model.LiveGuestRequest
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.LiveViewer
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.repository.LiveRepository
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FloatingGiftBanner(
    val id: String = UUID.randomUUID().toString(),
    val senderName: String,
    val gift: LiveGiftOption
)

/**
 * ViewModel scoped per signed-in UID managing the TikTok-style LIVE feed,
 * active Live Room state, co-host slots, moderation, likes/gifts batching, and follows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveViewModel(
    private val liveRepository: LiveRepository,
    val currentUserId: String
) : ViewModel() {

    private var strings: AppStrings = AppStrings()

    fun updateLanguage(language: String) {
        strings = stringsForLanguage(language)
    }

    private val _activeStreamId = MutableStateFlow<String?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _floatingGift = MutableStateFlow<FloatingGiftBanner?>(null)
    val floatingGift: StateFlow<FloatingGiftBanner?> = _floatingGift.asStateFlow()

    private val _giftWalletBalance = MutableStateFlow(0L)
    val giftWalletBalance: StateFlow<Long> = _giftWalletBalance.asStateFlow()

    private var seenGiftCommentIds: Set<String>? = null
    private var seenGiftStreamId: String? = null

    private val _lastCommentEpochMs = MutableStateFlow(0L)
    val lastCommentEpochMs: StateFlow<Long> = _lastCommentEpochMs.asStateFlow()

    private var hostHeartbeatJob: Job? = null
    private var hostHeartbeatStreamId: String? = null
    private var pendingLikeBatchCount = 0
    private var likeFlushJob: Job? = null
    private var giftBannerJob: Job? = null

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> StateFlow<String?>.switchStreamFlow(
        emptyValue: T,
        fallbackError: String,
        upstream: (String) -> Flow<T>
    ): StateFlow<UiState<T>> =
        flatMapLatest { streamId ->
            if (streamId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyValue))
            } else {
                upstream(streamId)
                    .map<T, UiState<T>> { UiState.Success(it) }
                    .onStart { emit(UiState.Loading) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Live streams and ended replays are separate server queries
    // (status==live / status==ended) so ended streams can never push a
    // live stream out of the limit window; merged here for the feed UI.
    // Accepted-friend ids fed from navigation (friendships live in
    // MainViewModel); drives the friends-only LIVE query.
    private val _acceptedFriendIds = MutableStateFlow<Set<String>>(emptySet())

    fun updateAcceptedFriendIds(friendIds: Set<String>) {
        _acceptedFriendIds.value = friendIds
    }

    val liveStreamsState: StateFlow<UiState<List<LiveStream>>> =
        combine(
            liveRepository.observePublicLiveStreams(currentUserId),
            liveRepository.observeEndedLiveStreams(currentUserId),
            _acceptedFriendIds.flatMapLatest { friendIds ->
                liveRepository.observeFriendsLiveStreams(currentUserId, friendIds)
            }
        ) { live, ended, friendsLive ->
            (live + friendsLive).distinctBy { it.id } + ended
        }.toUiStateFlow(strings.failedLoadLiveStreams)

    val followingIdsState: StateFlow<UiState<Set<String>>> =
        liveRepository.observeFollowingIds(currentUserId)
            .toUiStateFlow(strings.failedLoadFollowing)

    val activeStreamState: StateFlow<UiState<LiveStream?>> =
        _activeStreamId.switchStreamFlow(
            emptyValue = null,
            fallbackError = strings.failedLoadLiveRoom
        ) { streamId -> liveRepository.observeLiveStream(currentUserId, streamId) }

    val activeCommentsState: StateFlow<UiState<List<LiveComment>>> =
        _activeStreamId.switchStreamFlow(
            emptyValue = emptyList(),
            fallbackError = strings.failedLoadLiveComments
        ) { streamId -> liveRepository.observeLiveComments(currentUserId, streamId) }

    init {
        // Every viewer (not only the sender) sees a gift celebration:
        // new gift comments in the active room drive the banner. The
        // first snapshot only seeds seen ids so old gifts do not replay.
        viewModelScope.launch {
            activeCommentsState.collect { state ->
                val comments = (state as? UiState.Success)?.data ?: return@collect
                val streamId = _activeStreamId.value
                val giftComments = comments.filter { it.commentType == "gift" }
                if (seenGiftStreamId != streamId || seenGiftCommentIds == null) {
                    seenGiftStreamId = streamId
                    seenGiftCommentIds = giftComments.map { it.id }.toSet()
                    return@collect
                }
                val fresh = giftComments.filter { it.id !in seenGiftCommentIds.orEmpty() }
                seenGiftCommentIds = seenGiftCommentIds.orEmpty() + giftComments.map { it.id }
                fresh.lastOrNull()?.let { comment ->
                    liveGiftFromComment(comment)?.let { gift ->
                        showGiftBanner(comment.authorName.ifBlank { strings.tjUserFallback }, gift)
                    }
                }
            }
        }
        refreshGiftWalletBalance()
        // Ghost LIVE lock: while I am the host of the active live
        // room, beat every 60s. If the app dies the beat stops and
        // viewers stop seeing/joining the dead room (240s window);
        // re-entering the room restarts the beat and resumes it.
        viewModelScope.launch {
            activeStreamState.collect { state ->
                val stream = (state as? UiState.Success)?.data
                val hosting = stream != null &&
                    stream.hostId == currentUserId &&
                    stream.status == "live"
                if (hosting && hostHeartbeatStreamId != stream.id) {
                    hostHeartbeatJob?.cancel()
                    hostHeartbeatStreamId = stream.id
                    val streamId = stream.id
                    hostHeartbeatJob = viewModelScope.launch {
                        while (true) {
                            liveRepository.hostHeartbeat(streamId)
                            delay(LiveModerationUtils.HOST_HEARTBEAT_INTERVAL_MS)
                        }
                    }
                } else if (!hosting && hostHeartbeatJob != null) {
                    hostHeartbeatJob?.cancel()
                    hostHeartbeatJob = null
                    hostHeartbeatStreamId = null
                }
            }
        }
    }

    fun refreshGiftWalletBalance() {
        viewModelScope.launch {
            _giftWalletBalance.value = liveRepository.getGiftWalletBalance()
        }
    }

    val activeGuestRequestsState: StateFlow<UiState<List<LiveGuestRequest>>> =
        _activeStreamId.switchStreamFlow(
            emptyValue = emptyList(),
            fallbackError = strings.failedLoadCoHostRequests
        ) { streamId -> liveRepository.observeGuestRequests(currentUserId, streamId) }

    val activeViewersState: StateFlow<UiState<List<LiveViewer>>> =
        _activeStreamId.switchStreamFlow(
            emptyValue = emptyList(),
            fallbackError = strings.failedLoadRoomViewers
        ) { streamId -> liveRepository.observeLiveViewers(currentUserId, streamId) }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openStream(streamId: String, currentUser: PublicProfile?) {
        _activeStreamId.value = streamId
        if (currentUser != null) {
            viewModelScope.launch {
                val result = liveRepository.joinAsViewer(streamId, currentUser)
                result.fold(
                    onSuccess = { join ->
                        _statusMessage.value = when (join) {
                            com.torjanan.tjchatt.data.repository.LiveJoinResult.JOINED,
                            com.torjanan.tjchatt.data.repository.LiveJoinResult.HOST -> null
                            com.torjanan.tjchatt.data.repository.LiveJoinResult.ENDED ->
                                strings.liveEndedMessage
                            com.torjanan.tjchatt.data.repository.LiveJoinResult.KICKED ->
                                strings.liveKickedMessage
                            com.torjanan.tjchatt.data.repository.LiveJoinResult.FULL ->
                                strings.liveFullMessage
                        }
                    },
                    onFailure = { err ->
                        _statusMessage.value = err.localizedMessage
                            ?: strings.liveJoinFailed
                    }
                )
            }
        }
    }

    fun closeStream(streamId: String) {
        flushPendingLikes(streamId)
        if (_activeStreamId.value == streamId) {
            _activeStreamId.value = null
        }
        viewModelScope.launch {
            liveRepository.leaveAsViewer(streamId)
        }
    }

    fun startLiveStream(
        context: Context,
        host: PublicProfile,
        title: String,
        category: String,
        coverUri: Uri?,
        filterPreset: LiveFilterPreset,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        slowModeSeconds: Int,
        bannedWordsEnabled: Boolean,
        bannedWords: List<String>,
        visibility: String? = null,
        allowShare: Boolean = true,
        onStarted: (String) -> Unit
    ) {
        viewModelScope.launch {
            // Identity gate first: LIVE create is locked to the server
            // profile; fail clearly before uploading a cover.
            val profileResult = liveRepository.requireServerProfile()
            val serverHost = profileResult.getOrNull()
            if (serverHost == null) {
                _statusMessage.value = profileResult.exceptionOrNull()?.message
                    ?: strings.liveProfileConfirmFailed
                return@launch
            }
            // Cover goes to Cloudinary first (coverUrl); if that upload
            // fails the LIVE still starts without a cover and the host is
            // told plainly — cover is decoration, never Firestore base64.
            var coverUrl: String? = null
            if (coverUri != null) {
                tjUploadPhoto(context, coverUri).fold(
                    onSuccess = { coverUrl = it },
                    onFailure = {
                        _statusMessage.value =
                            strings.liveCoverUploadFailed
                    }
                )
            }
            val result = liveRepository.startLiveStream(
                host = serverHost,
                title = title,
                category = category,
                coverUrl = coverUrl,
                filterPreset = filterPreset,
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled,
                slowModeSeconds = slowModeSeconds,
                bannedWordsEnabled = bannedWordsEnabled,
                bannedWords = bannedWords,
                visibility = visibility,
                allowShare = allowShare
            )
            result.fold(
                onSuccess = { streamId ->
                    _activeStreamId.value = streamId
                    onStarted(streamId)
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: strings.liveStartFailed
                }
            )
        }
    }

    fun endLiveStream(streamId: String, onEnded: () -> Unit) {
        flushPendingLikes(streamId)
        viewModelScope.launch {
            val result = liveRepository.endLiveStream(streamId)
            result.fold(
                onSuccess = { onEnded() },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: strings.liveEndFailed
                }
            )
        }
    }

    fun updateHostMedia(
        streamId: String,
        cameraEnabled: Boolean? = null,
        micEnabled: Boolean? = null,
        filterPreset: LiveFilterPreset? = null
    ) {
        viewModelScope.launch {
            liveRepository.updateHostMediaControls(streamId, cameraEnabled, micEnabled, filterPreset)
        }
    }

    fun sendComment(stream: LiveStream, author: PublicProfile, text: String, onSent: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (author.userId != stream.hostId) {
            val waitSec = LiveModerationUtils.remainingSlowModeSeconds(
                lastCommentEpochMs = _lastCommentEpochMs.value,
                nowEpochMs = now,
                slowModeSeconds = stream.slowModeSeconds
            )
            if (waitSec > 0) {
                _statusMessage.value = strings.slowModeWait.format(waitSec)
                return
            }
        }
        viewModelScope.launch {
            val result = liveRepository.sendLiveComment(stream, author, text)
            result.fold(
                onSuccess = {
                    _lastCommentEpochMs.value = System.currentTimeMillis()
                    onSent()
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: strings.commentSendFailed
                }
            )
        }
    }

    fun sendHeartLike(streamId: String) {
        pendingLikeBatchCount = (pendingLikeBatchCount + 1).coerceAtMost(25)
        if (likeFlushJob?.isActive == true) return
        likeFlushJob = viewModelScope.launch {
            // Rules rate-cap like writes to 1/second per user.
            delay(1100L)
            flushPendingLikes(streamId)
        }
    }

    private fun flushPendingLikes(streamId: String) {
        val count = pendingLikeBatchCount
        if (count <= 0) return
        pendingLikeBatchCount = 0
        viewModelScope.launch {
            liveRepository.sendLiveLikesBatch(streamId, count)
        }
    }

    fun sendGift(stream: LiveStream, sender: PublicProfile, gift: LiveGiftOption) {
        if (sender.userId == stream.hostId) {
            _statusMessage.value = strings.selfGiftNotAllowed
            return
        }
        viewModelScope.launch {
            val result = liveRepository.sendLiveGift(stream, sender, gift)
            result.fold(
                onSuccess = {
                    showGiftBanner(sender.displayName.ifBlank { strings.youLabel }, gift)
                    refreshGiftWalletBalance()
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: strings.giftSendFailed
                }
            )
        }
    }

    fun showGiftBanner(senderName: String, gift: LiveGiftOption) {
        giftBannerJob?.cancel()
        _floatingGift.value = FloatingGiftBanner(senderName = senderName, gift = gift)
        giftBannerJob = viewModelScope.launch {
            delay(gift.tier.bannerMillis)
            _floatingGift.value = null
        }
    }

    fun pinComment(streamId: String, comment: LiveComment?) {
        viewModelScope.launch {
            val result = liveRepository.pinLiveComment(streamId, comment)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: strings.pinnedCommentUpdateFailed
            }
        }
    }

    fun updateModeration(
        streamId: String,
        slowModeSeconds: Int,
        bannedWordsEnabled: Boolean,
        bannedWords: List<String>
    ) {
        viewModelScope.launch {
            val result = liveRepository.updateModerationSettings(
                streamId, slowModeSeconds, bannedWordsEnabled, bannedWords
            )
            _statusMessage.value = result.fold(
                onSuccess = { strings.moderationUpdated },
                onFailure = { it.localizedMessage ?: strings.moderationUpdateFailed }
            )
        }
    }

    fun toggleMuteViewer(stream: LiveStream, targetUserId: String, targetName: String) {
        viewModelScope.launch {
            val result = liveRepository.toggleMuteViewer(stream, targetUserId)
            _statusMessage.value = result.fold(
                onSuccess = { muted -> if (muted) strings.viewerMuted.format(targetName) else strings.viewerUnmuted.format(targetName) },
                onFailure = { it.localizedMessage ?: strings.actionFailed }
            )
        }
    }

    fun kickViewer(stream: LiveStream, targetUserId: String, targetName: String) {
        viewModelScope.launch {
            val result = liveRepository.kickViewer(stream, targetUserId)
            _statusMessage.value = result.fold(
                onSuccess = { strings.viewerRemoved.format(targetName) },
                onFailure = { it.localizedMessage ?: strings.viewerRemoveFailed }
            )
        }
    }

    fun requestToJoin(stream: LiveStream, requester: PublicProfile) {
        viewModelScope.launch {
            val result = liveRepository.requestToJoinAsGuest(stream, requester)
            _statusMessage.value = result.fold(
                onSuccess = { strings.joinRequestSent.format(stream.hostName) },
                onFailure = { it.localizedMessage ?: strings.coHostRequestFailed }
            )
        }
    }

    fun respondToGuestRequest(stream: LiveStream, request: LiveGuestRequest, accept: Boolean) {
        viewModelScope.launch {
            val result = liveRepository.respondToGuestRequest(stream, request, accept)
            _statusMessage.value = result.fold(
                onSuccess = {
                    if (accept) strings.joinedAsCoHost.format(request.requesterName)
                    else strings.declinedRequest.format(request.requesterName)
                },
                onFailure = { it.localizedMessage ?: strings.guestRequestUpdateFailed }
            )
        }
    }

    fun removeGuest(stream: LiveStream, guestUserId: String) {
        viewModelScope.launch {
            liveRepository.removeGuest(stream, guestUserId)
        }
    }

    fun toggleGuestMic(streamId: String, guestUserId: String, currentMuted: Boolean) {
        viewModelScope.launch {
            liveRepository.toggleGuestMic(streamId, guestUserId, !currentMuted)
        }
    }

    fun toggleFollow(currentUser: PublicProfile, targetUserId: String, targetUserName: String) {
        val currentlyFollowing = (followingIdsState.value as? UiState.Success)?.data?.contains(targetUserId) == true
        viewModelScope.launch {
            val result = liveRepository.toggleFollowUser(currentUser, targetUserId, targetUserName, currentlyFollowing)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: strings.followUpdateFailed
            }
        }
    }

    fun reportLiveStream(streamId: String, reportedUserId: String, reason: String, details: String) {
        viewModelScope.launch {
            val result = liveRepository.submitLiveReport(streamId, reportedUserId, reason, details)
            _statusMessage.value = result.fold(
                onSuccess = { strings.reportSubmittedSafe },
                onFailure = { it.localizedMessage ?: strings.reportSubmitFailed }
            )
        }
    }

    fun shareReplayToFeed(
        stream: LiveStream,
        author: PublicProfile,
        caption: String,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = liveRepository.saveLiveReplayToFeed(stream, author, caption)
            result.fold(
                onSuccess = { postId ->
                    _statusMessage.value = strings.replaySharedHome
                    onSaved(postId)
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: strings.replaySaveFailed
                }
            )
        }
    }

    override fun onCleared() {
        likeFlushJob?.cancel()
        giftBannerJob?.cancel()
        super.onCleared()
    }
}

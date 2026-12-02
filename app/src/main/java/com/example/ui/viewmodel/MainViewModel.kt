package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ImageUtils
import com.example.core.PreferencesManager
import com.example.core.UiState
import com.example.data.model.AppNotification
import com.example.data.model.CallSession
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.IceCandidateDoc
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PrivateAccount
import com.example.data.model.PublicProfile
import com.example.data.model.Story
import com.example.data.repository.ChatAndCallRepository
import com.example.data.repository.SocialRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Primary ViewModel scoped to the authenticated user's UID.
 * Coordinates real-time Firestore streams, offline-queued mutations, and call signaling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val socialRepository: SocialRepository,
    private val chatAndCallRepository: ChatAndCallRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isRefreshingDirectory = MutableStateFlow(false)
    val isRefreshingDirectory: StateFlow<Boolean> = _isRefreshingDirectory.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _activePostForComments = MutableStateFlow<String?>(null)

    init {
        Firebase.auth.currentUser?.takeIf { it.uid == currentUserId }?.let { user ->
            viewModelScope.launch {
                try {
                    socialRepository.ensureUserProfileInitialized(user)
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
                        socialRepository.ensureUserProfileInitialized(user)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(
        tag: String,
        fallbackError: String
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        socialRepository.observeMyProfile(currentUserId)
            .toUiStateFlow(TAG, "Failed to load your profile")

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        socialRepository.observePublicProfiles(currentUserId)
            .toUiStateFlow(TAG, "Failed to load people directory")

    val postsState: StateFlow<UiState<List<Post>>> =
        socialRepository.observeFeedPosts(currentUserId)
            .toUiStateFlow(TAG, "Failed to load newsfeed")

    val likedPostIdsState: StateFlow<UiState<Set<String>>> =
        socialRepository.observeLikedPostIds(currentUserId)
            .toUiStateFlow(TAG, "Failed to load liked posts")

    val storiesState: StateFlow<UiState<List<Story>>> =
        socialRepository.observeStories(currentUserId)
            .toUiStateFlow(TAG, "Failed to load stories")

    val friendshipsState: StateFlow<UiState<List<Friendship>>> =
        socialRepository.observeFriendships(currentUserId)
            .toUiStateFlow(TAG, "Failed to load friendships")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        chatAndCallRepository.observeConversations(currentUserId)
            .toUiStateFlow(TAG, "Failed to load conversations")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        socialRepository.observeNotifications(currentUserId)
            .toUiStateFlow(TAG, "Failed to load notifications")

    val activeCallsState: StateFlow<UiState<List<CallSession>>> =
        chatAndCallRepository.observeActiveCalls(currentUserId)
            .toUiStateFlow(TAG, "Failed to observe calls")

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
            .toUiStateFlow(TAG, "Failed to load account settings")

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                chatAndCallRepository.observeMessages(currentUserId, convId)
            }
        }.toUiStateFlow(TAG, "Failed to load messages")

    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activePostForComments.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                socialRepository.observeComments(currentUserId, postId)
            }
        }.toUiStateFlow(TAG, "Failed to load comments")

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun selectPostForComments(postId: String?) {
        _activePostForComments.value = postId
    }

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

    fun createPost(context: Context, content: String, imageUri: Uri?) {
        viewModelScope.launch {
            val base64 = imageUri?.let { ImageUtils.encodeUriToCompactBase64(context, it) }
            if (imageUri != null && base64 == null) {
                _statusMessage.value = "Could not compress image under size limit. Try another photo."
                return@launch
            }
            val result = socialRepository.createPost(currentProfileOrDefault(), content, base64)
            _statusMessage.value = result.fold(
                onSuccess = { "Post shared!" },
                onFailure = { it.localizedMessage ?: "Failed to create post." }
            )
        }
    }

    fun toggleLike(post: Post, isLiked: Boolean) {
        viewModelScope.launch {
            val result = socialRepository.togglePostLike(
                post = post,
                currentlyLiked = isLiked,
                actorName = currentProfileOrDefault().displayName
            )
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun addComment(post: Post, text: String) {
        viewModelScope.launch {
            val result = socialRepository.addComment(post, currentProfileOrDefault(), text)
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to post comment."
            }
        }
    }

    fun incrementShare(postId: String) {
        viewModelScope.launch {
            socialRepository.incrementPostShare(postId)
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = socialRepository.deletePost(postId)
            _statusMessage.value = result.fold(
                onSuccess = { "Post removed." },
                onFailure = { it.localizedMessage ?: "Failed to delete post." }
            )
        }
    }

    fun createStory(context: Context, caption: String, backgroundHex: String, imageUri: Uri?) {
        viewModelScope.launch {
            val base64 = imageUri?.let { ImageUtils.encodeUriToCompactBase64(context, it) }
            val result = socialRepository.createStory(
                author = currentProfileOrDefault(),
                caption = caption,
                backgroundHex = backgroundHex,
                photoBase64 = base64
            )
            _statusMessage.value = result.fold(
                onSuccess = { "Story published!" },
                onFailure = { it.localizedMessage ?: "Failed to publish story." }
            )
        }
    }

    fun markStoryViewed(storyId: String) {
        viewModelScope.launch {
            socialRepository.markStoryViewed(storyId)
        }
    }

    fun sendFriendRequest(target: PublicProfile) {
        viewModelScope.launch {
            val result = socialRepository.sendFriendRequest(currentProfileOrDefault(), target)
            _statusMessage.value = result.fold(
                onSuccess = { "Friend request sent to ${target.displayName}" },
                onFailure = { it.localizedMessage ?: "Failed to send request." }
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
                onSuccess = { "You are now friends!" },
                onFailure = { it.localizedMessage ?: "Failed to accept request." }
            )
        }
    }

    fun removeFriendship(friendshipId: String) {
        viewModelScope.launch {
            val result = socialRepository.removeFriendship(friendshipId)
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update friendship."
            }
        }
    }

    fun openDirectChat(partnerUid: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val result = chatAndCallRepository.getOrCreateDirectConversation(partnerUid)
            result.fold(
                onSuccess = { convId -> onReady(convId) },
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Could not open chat." }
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
                onFailure = { _statusMessage.value = it.localizedMessage ?: "Could not create group." }
            )
        }
    }

    fun addGroupMembers(conversation: Conversation, memberUids: List<String>) {
        if (memberUids.isEmpty()) return
        viewModelScope.launch {
            val result = chatAndCallRepository.addMembersToGroup(conversation, memberUids)
            _statusMessage.value = result.fold(
                onSuccess = { "Group members updated!" },
                onFailure = { it.localizedMessage ?: "Could not add members." }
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
        audioBase64: String? = null,
        durationSec: Long? = null
    ) {
        viewModelScope.launch {
            val base64 = imageUri?.let { ImageUtils.encodeUriToCompactBase64(context, it) }
            if (imageUri != null && base64 == null) {
                _statusMessage.value = "Photo is too large to send."
                return@launch
            }
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = text,
                messageType = messageType,
                photoBase64 = base64,
                audioBase64 = audioBase64,
                durationSec = durationSec
            )
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to send message."
            }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val result = chatAndCallRepository.deleteMessage(conversationId, messageId)
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not delete message."
            }
        }
    }

    fun sharePostToConversation(post: Post, conversation: Conversation) {
        viewModelScope.launch {
            val summary = "Shared post by ${post.authorName}: ${post.content.ifBlank { "📷 Photo" }}".take(400)
            val result = chatAndCallRepository.sendMessage(
                conversation = conversation,
                senderName = currentProfileOrDefault().displayName,
                text = summary,
                messageType = "text",
                photoBase64 = post.photoBase64.takeIf { it.isNotBlank() }
            )
            if (result.isSuccess) {
                socialRepository.incrementPostShare(post.id)
                _statusMessage.value = "Post shared to chat!"
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to share post."
            }
        }
    }

    fun startCall(callee: PublicProfile, callType: String) {
        viewModelScope.launch {
            val result = chatAndCallRepository.startCall(
                callerName = currentProfileOrDefault().displayName,
                calleeId = callee.userId,
                calleeName = callee.displayName,
                callType = callType
            )
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not place call."
            }
        }
    }

    fun updateCallStatus(call: CallSession, status: String, elapsedSeconds: Int = 0) {
        viewModelScope.launch {
            chatAndCallRepository.updateCallStatus(call.id, status)
            if (status == "ended" || status == "declined") {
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
                _statusMessage.value = it.localizedMessage ?: "Failed to send call offer."
            }
        }
    }

    fun sendCallAnswer(callId: String, answerSdp: String) {
        viewModelScope.launch {
            chatAndCallRepository.updateCallAnswerSdp(callId, answerSdp).onFailure {
                Log.w(TAG, "sendCallAnswer failed: ${it.localizedMessage}")
                _statusMessage.value = it.localizedMessage ?: "Failed to send call answer."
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

    fun refreshDirectory() {
        viewModelScope.launch {
            _isRefreshingDirectory.value = true
            val result = socialRepository.refreshPublicProfiles()
            _isRefreshingDirectory.value = false
            result.fold(
                onSuccess = { list ->
                    val others = list.count { it.userId != currentUserId }
                    _statusMessage.value = if (others > 0) {
                        "Synced directory ($others member${if (others == 1) "" else "s"} found)."
                    } else {
                        "Directory synced. Invite friends or sign in on a second device to connect!"
                    }
                },
                onFailure = {
                    _statusMessage.value = it.localizedMessage ?: "Could not refresh directory."
                }
            )
        }
    }

    fun updateProfile(context: Context, displayName: String, handle: String, bio: String, avatarUri: Uri?) {
        viewModelScope.launch {
            val base64 = avatarUri?.let { ImageUtils.encodeUriToCompactBase64(context, it) }
            val result = socialRepository.updateMyProfile(displayName, handle, bio, base64)
            _statusMessage.value = result.fold(
                onSuccess = { "Profile updated!" },
                onFailure = { it.localizedMessage ?: "Failed to update profile." }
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
            val uri = Uri.parse("android.resource://${context.packageName}/$drawableResId")
            val base64 = ImageUtils.encodeUriToCompactBase64(context, uri)
            val result = socialRepository.updateMyProfile(displayName, handle, bio, base64)
            _statusMessage.value = result.fold(
                onSuccess = { "Profile updated with TJ photo!" },
                onFailure = { it.localizedMessage ?: "Failed to update profile." }
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
            socialRepository.updatePrivateSettings(darkMode = enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
            socialRepository.updatePrivateSettings(notificationsEnabled = enabled)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferencesManager.setLanguage(language)
            socialRepository.updatePrivateSettings(language = language)
        }
    }

    fun setTurnRelayOnlyTest(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setTurnRelayOnlyTest(enabled)
        }
    }

    fun toggleBlockUser(targetUid: String, currentBlocked: List<String>) {
        viewModelScope.launch {
            val updated = if (targetUid in currentBlocked) {
                currentBlocked - targetUid
            } else {
                currentBlocked + targetUid
            }
            val result = socialRepository.updatePrivateSettings(blockedUserIds = updated)
            _statusMessage.value = result.fold(
                onSuccess = {
                    if (targetUid in updated) "User blocked." else "User unblocked."
                },
                onFailure = { it.localizedMessage ?: "Failed to update block list." }
            )
        }
    }

    fun setOnlineStatus(online: Boolean) {
        viewModelScope.launch {
            socialRepository.updateOnlineStatus(online)
        }
    }

    fun syncFriendsCount(acceptedCount: Int) {
        val currentCount = (myProfileState.value as? UiState.Success)?.data?.friendsCount ?: return
        if (currentCount.toInt() != acceptedCount) {
            viewModelScope.launch {
                socialRepository.syncFriendsCount(acceptedCount)
            }
        }
    }

    suspend fun setOfflineBeforeSignOut() {
        socialRepository.updateOnlineStatus(false)
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}

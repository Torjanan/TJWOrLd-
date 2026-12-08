package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.AudioNotePlayer
import com.example.core.AudioNoteRecorder
import com.example.core.ImageUtils
import com.example.core.LocalAppStrings
import com.example.core.UiState
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.PublicProfile
import com.example.ui.components.EmeraldHeaderBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullScreenPhotoDialog
import com.example.ui.components.OnlineSyncPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.CallDeclineRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesListScreen(
    currentUserId: String,
    isOffline: Boolean,
    conversationsState: UiState<List<Conversation>>,
    profiles: List<PublicProfile>,
    onOpenSearch: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onStartDirectChat: (String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }
    val otherUsers = remember(profiles, currentUserId) {
        profiles.filter { it.userId != currentUserId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldHeaderBar(
                title = strings.headerMessages,
                showLogo = true,
                actions = {
                    OnlineSyncPill(isOffline = isOffline, isSyncing = isRefreshing)
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = strings.headerSearch,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { showCreateGroupDialog = true },
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = "Create Group",
                            tint = Color.White
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(strings.allChats) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.groups) }
                    )
                }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        scope.launch {
                            isRefreshing = true
                            delay(450L)
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (conversationsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmeraldPrimary)
                            }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                title = "Unable to load messages",
                                description = conversationsState.message
                            )
                        }
                        is UiState.Success -> {
                            val list = conversationsState.data.let { all ->
                                if (selectedTab == 1) all.filter { it.groupChat } else all
                            }
                            val hasSavedThread = list.any {
                                !it.groupChat && it.participantUids.size == 1 && it.participantUids.first() == currentUserId
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedTab == 0 && !hasSavedThread) {
                                    item(key = "saved_messages_shortcut") {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenSavedMessages() },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .background(EmeraldPrimary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Bookmark,
                                                        contentDescription = strings.savedMessages,
                                                        tint = Color.White
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(strings.savedMessages, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        "Personal cloud notes, photos & voice memos synced across devices",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (list.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = if (selectedTab == 1) Icons.Filled.Group else Icons.AutoMirrored.Filled.Chat,
                                            title = if (selectedTab == 1) "No group chats yet" else "No conversations yet",
                                            description = if (selectedTab == 1) {
                                                "Tap the group icon in the top bar to start a Friends or Study Group."
                                            } else {
                                                "Tap Saved Messages above or + below to message someone on TJ CHATT."
                                            }
                                        )
                                    }
                                } else {
                                    itemsIndexed(list, key = { index, conv -> "${conv.id.ifBlank { "conv" }}_$index" }) { _, conv ->
                                        val isSavedMessages = !conv.groupChat &&
                                            conv.participantUids.size == 1 &&
                                            conv.participantUids.first() == currentUserId
                                        val partnerId = conv.participantUids.firstOrNull { it != currentUserId }
                                        val partner = partnerId?.let { profileById[it] }
                                        val otherTyping = conv.typingUids.any { it != currentUserId }
                                        val displayTitle = when {
                                            isSavedMessages -> strings.savedMessages
                                            conv.groupChat -> conv.title.ifBlank { "Group Chat" }
                                            partner != null -> partner.displayName
                                            else -> "TJ Friend"
                                        }
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenConversation(conv.id) },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                when {
                                                    isSavedMessages -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(48.dp)
                                                                .clip(CircleShape)
                                                                .background(EmeraldPrimary),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Bookmark,
                                                                contentDescription = displayTitle,
                                                                tint = Color.White
                                                            )
                                                        }
                                                    }
                                                    conv.groupChat -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(48.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Group,
                                                                contentDescription = displayTitle,
                                                                tint = EmeraldPrimary
                                                            )
                                                        }
                                                    }
                                                    else -> {
                                                        UserAvatar(
                                                            displayName = displayTitle,
                                                            avatarUrl = partner?.avatarUrl.orEmpty(),
                                                            avatarBase64 = partner?.avatarBase64.orEmpty(),
                                                            size = 48.dp,
                                                            isOnline = partner?.onlineStatus == "online"
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = displayTitle,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = formatRelativeTime(conv.lastMessageAt ?: conv.updatedAt),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = when {
                                                            otherTyping -> "typing..."
                                                            conv.groupChat -> "${conv.participantUids.size} members • ${conv.lastMessageText}"
                                                            else -> conv.lastMessageText.ifBlank { "Tap to start chatting" }
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (otherTyping) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewChatDialog = true },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Start new chat")
        }
    }

    if (showNewChatDialog) {
        Dialog(onDismissRequest = { showNewChatDialog = false }) {
            Card(shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Start New Chat", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            showNewChatDialog = false
                            onOpenSavedMessages()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.savedMessages)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (otherUsers.isEmpty()) {
                        Text(
                            text = "No other users have signed in yet. Sign in on another device with another Google account to chat live!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            itemsIndexed(otherUsers, key = { index, user -> "${user.userId.ifBlank { "user" }}_$index" }) { _, user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showNewChatDialog = false
                                            onStartDirectChat(user.userId)
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        displayName = user.displayName,
                                        avatarUrl = user.avatarUrl,
                                        avatarBase64 = user.avatarBase64,
                                        size = 40.dp,
                                        isOnline = user.onlineStatus == "online"
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            user.handle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { showNewChatDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            otherUsers = otherUsers,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { title, selectedIds ->
                showCreateGroupDialog = false
                onCreateGroup(title, selectedIds)
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    otherUsers: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Create Group", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Group Name (e.g. Friends Group)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Select Members", style = MaterialTheme.typography.labelLarge)
                if (otherUsers.isEmpty()) {
                    Text(
                        text = "You can create a group now and add members later when friends join.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(otherUsers, key = { index, user -> "${user.userId.ifBlank { "user" }}_$index" }) { _, user ->
                            val checked = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedUids.remove(user.userId)
                                        else selectedUids.add(user.userId)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) selectedUids.add(user.userId)
                                        else selectedUids.remove(user.userId)
                                    }
                                )
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = { onCreate(title, selectedUids.toList()) },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Create Group")
                    }
                }
            }
        }
    }
}

@Composable
fun ChatDetailScreen(
    currentUserId: String,
    conversation: Conversation?,
    partner: PublicProfile?,
    allProfiles: List<PublicProfile>,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSendMessage: (String, Uri?) -> Unit,
    onSendVoiceNote: (String, Long) -> Unit,
    onTypingChanged: (Boolean) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onMarkMessagesSeen: (List<ChatMessage>) -> Unit,
    onAddGroupMembers: (Conversation, List<String>) -> Unit,
    onAuthorClick: (String) -> Unit,
    onVoiceCall: (PublicProfile) -> Unit,
    onVideoCall: (PublicProfile) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var messageInput by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var fullScreenPhoto by remember { mutableStateOf<Pair<ImageBitmap, String>?>(null) }
    var deleteCandidateMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showGroupInfoDialog by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val audioRecorder = remember(context) { AudioNoteRecorder(context) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingImageUri = uri
    }

    val beginVoiceRecording = {
        val started = audioRecorder.startRecording()
        if (started) {
            recordingSeconds = 0
            isRecordingAudio = true
            micNotice = null
        } else {
            micNotice = "Microphone unavailable on this device."
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceRecording()
        } else {
            micNotice = "Microphone permission is required to record voice messages."
        }
    }

    val latestOnTypingChanged by rememberUpdatedState(onTypingChanged)

    DisposableEffect(Unit) {
        onDispose {
            audioRecorder.cancelRecording()
            AudioNotePlayer.stop()
        }
    }

    DisposableEffect(conversation?.id) {
        onDispose {
            latestOnTypingChanged(false)
        }
    }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            while (isRecordingAudio && recordingSeconds < 24) {
                delay(1000L)
                recordingSeconds++
            }
            if (isRecordingAudio && recordingSeconds >= 24) {
                val note = audioRecorder.stopRecording()
                isRecordingAudio = false
                if (note != null) {
                    onSendVoiceNote(note.base64, note.durationSec)
                }
            }
        }
    }

    LaunchedEffect(messageInput, conversation?.id) {
        if (conversation == null || conversation.participantUids.size <= 1) return@LaunchedEffect
        if (messageInput.isNotBlank()) {
            onTypingChanged(true)
            delay(2500L)
            onTypingChanged(false)
        } else {
            onTypingChanged(false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    LaunchedEffect(conversation?.id, messages, isResumed) {
        if (
            isResumed &&
            conversation != null &&
            messages.any { it.senderId != currentUserId && currentUserId !in it.seenBy && !it.hasPendingWrites }
        ) {
            onMarkMessagesSeen(messages)
        }
    }

    val isSavedMessages = conversation != null &&
        !conversation.groupChat &&
        conversation.participantUids.size == 1 &&
        conversation.participantUids.first() == currentUserId

    val otherTyping = conversation?.typingUids?.any { it != currentUserId } == true

    val title = when {
        conversation == null -> "Chat"
        isSavedMessages -> strings.savedMessages
        conversation.groupChat -> conversation.title.ifBlank { "Group Chat" }
        partner != null -> partner.displayName
        else -> "TJ Friend"
    }
    val subtitle = when {
        otherTyping -> "typing..."
        isSavedMessages -> "Cloud notes & voice memos"
        conversation?.groupChat == true -> "${conversation.participantUids.size} members • Tap to manage"
        partner?.onlineStatus == "online" -> "Online"
        else -> "Offline"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldDark))
                )
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            when {
                                conversation?.groupChat == true -> showGroupInfoDialog = true
                                partner != null -> onAuthorClick(partner.userId)
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        isSavedMessages -> {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Bookmark, contentDescription = title, tint = Color.White)
                            }
                        }
                        conversation?.groupChat == true -> {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Group, contentDescription = title, tint = Color.White)
                            }
                        }
                        else -> {
                            UserAvatar(
                                displayName = title,
                                avatarUrl = partner?.avatarUrl.orEmpty(),
                                avatarBase64 = partner?.avatarBase64.orEmpty(),
                                size = 40.dp,
                                isOnline = partner?.onlineStatus == "online"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldNeon
                        )
                    }
                }
                if (conversation?.groupChat == true) {
                    IconButton(onClick = { showGroupInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = "Manage group",
                            tint = Color.White
                        )
                    }
                } else if (partner != null && !isSavedMessages) {
                    IconButton(
                        onClick = { onVideoCall(partner) },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Video call",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { onVoiceCall(partner) },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Voice call",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = EmeraldPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = if (isSavedMessages) strings.savedMessages else "Say hello!",
                            description = "Messages, photos, and voice notes sync across devices in real time and queue automatically offline.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 700.dp)
                                .align(Alignment.Center),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(messages, key = { index, msg -> "${msg.id.ifBlank { "msg" }}_$index" }) { _, msg ->
                                ChatMessageBubble(
                                    message = msg,
                                    currentUserId = currentUserId,
                                    isMine = msg.senderId == currentUserId,
                                    showSenderName = conversation?.groupChat == true,
                                    isPlayingAudio = playingMessageId == msg.id,
                                    onPlayAudioClick = {
                                        AudioNotePlayer.togglePlay(
                                            context = context,
                                            messageId = msg.id,
                                            audioBase64 = msg.audioBase64
                                        ) { activeId ->
                                            playingMessageId = activeId
                                        }
                                    },
                                    onPhotoClick = { bmp -> fullScreenPhoto = bmp to msg.senderName },
                                    onLongClick = {
                                        if (msg.senderId == currentUserId) {
                                            deleteCandidateMessage = msg
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        micNotice?.let { notice ->
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { micNotice = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        pendingImageUri?.let { uri ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Pending attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Photo attached",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { pendingImageUri = null }) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove attachment")
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            if (isRecordingAudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            audioRecorder.cancelRecording()
                            isRecordingAudio = false
                        }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = CallDeclineRed)
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recording voice note • 0:%02d".format(recordingSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val recorded = audioRecorder.stopRecording()
                            isRecordingAudio = false
                            if (recorded != null && conversation != null) {
                                onSendVoiceNote(recorded.base64, recorded.durationSec)
                            } else {
                                micNotice = "Voice note was too short or failed to save."
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send voice note",
                            tint = Color.White
                        )
                    }
                }
            } else {
                val canCompose = conversation != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = canCompose,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Attach photo",
                            tint = if (canCompose) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        enabled = canCompose,
                        placeholder = { Text(if (canCompose) strings.typeMessage else "Loading chat...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (messageInput.isBlank() && pendingImageUri == null) {
                        IconButton(
                            enabled = canCompose,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginVoiceRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Record voice note",
                                tint = EmeraldPrimary
                            )
                        }
                    } else {
                        IconButton(
                            enabled = canCompose,
                            onClick = {
                                if (canCompose) {
                                    onSendMessage(messageInput, pendingImageUri)
                                    messageInput = ""
                                    pendingImageUri = null
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (canCompose) EmeraldPrimary else MaterialTheme.colorScheme.outline)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    fullScreenPhoto?.let { (bmp, owner) ->
        FullScreenPhotoDialog(
            bitmap = bmp,
            title = "Photo from $owner",
            onDismiss = { fullScreenPhoto = null }
        )
    }

    deleteCandidateMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { deleteCandidateMessage = null },
            title = { Text("Delete Message") },
            text = { Text("Remove this message for everyone in the chat?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMessage(msg.id)
                        deleteCandidateMessage = null
                    }
                ) {
                    Text("Delete", color = CallDeclineRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateMessage = null }) { Text("Cancel") }
            }
        )
    }

    if (showGroupInfoDialog && conversation != null && conversation.groupChat) {
        GroupInfoDialog(
            conversation = conversation,
            currentUserId = currentUserId,
            allProfiles = allProfiles,
            onDismiss = { showGroupInfoDialog = false },
            onAddMembers = { selectedIds ->
                onAddGroupMembers(conversation, selectedIds)
                showGroupInfoDialog = false
            }
        )
    }
}

@Composable
private fun GroupInfoDialog(
    conversation: Conversation,
    currentUserId: String,
    allProfiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onAddMembers: (List<String>) -> Unit
) {
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    val candidates = remember(allProfiles, conversation.participantUids) {
        allProfiles.filter { it.userId != currentUserId && it.userId !in conversation.participantUids }
    }
    val selectedNew = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(conversation.title.ifBlank { "Group Chat" }, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Members (${conversation.participantUids.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.height(140.dp)) {
                    itemsIndexed(conversation.participantUids.distinct(), key = { index, uid -> "${uid.ifBlank { "uid" }}_$index" }) { _, uid ->
                        val p = profileById[uid]
                        val name = when {
                            uid == currentUserId -> "You"
                            p != null -> p.displayName
                            else -> uid
                        }
                        Text(
                            text = "• $name",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
                if (candidates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Add Members", style = MaterialTheme.typography.labelLarge)
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        itemsIndexed(candidates, key = { index, user -> "${user.userId.ifBlank { "cand" }}_$index" }) { _, user ->
                            val checked = user.userId in selectedNew
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedNew.remove(user.userId)
                                        else selectedNew.add(user.userId)
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        if (c) selectedNew.add(user.userId) else selectedNew.remove(user.userId)
                                    }
                                )
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    if (selectedNew.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onAddMembers(selectedNew.toList()) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Add (${selectedNew.size})")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    showSenderName: Boolean,
    isPlayingAudio: Boolean,
    onPlayAudioClick: () -> Unit,
    onPhotoClick: (ImageBitmap) -> Unit,
    onLongClick: () -> Unit
) {
    val photoBitmap = remember(message.photoBase64) {
        ImageUtils.decodeBase64ToBitmap(message.photoBase64)?.asImageBitmap()
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isMine) EmeraldPrimary else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            tonalElevation = if (isMine) 0.dp else 2.dp,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.padding(11.dp)) {
                if (showSenderName && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap,
                        contentDescription = "Chat image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPhotoClick(photoBitmap) }
                    )
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
                when (message.messageType) {
                    "voice_note" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = message.audioBase64.isNotBlank()) { onPlayAudioClick() }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMine) Color.White.copy(alpha = 0.22f)
                                        else EmeraldPrimary.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        message.audioBase64.isBlank() -> Icons.Filled.Mic
                                        isPlayingAudio -> Icons.Filled.Pause
                                        else -> Icons.Filled.PlayArrow
                                    },
                                    contentDescription = if (isPlayingAudio) "Pause voice note" else "Play voice note",
                                    tint = if (isMine) Color.White else EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isPlayingAudio) "Playing voice note..." else "Voice Message",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "0:%02d".format(message.durationSec.coerceAtLeast(1L)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    "call_log" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Call log",
                                tint = if (isMine) Color.White else EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    else -> {
                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) {
                        val isSeen = message.seenBy.any { it != currentUserId }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (message.hasPendingWrites) Icons.Filled.Check else Icons.Filled.DoneAll,
                            contentDescription = when {
                                message.hasPendingWrites -> "Sending"
                                isSeen -> "Seen"
                                else -> "Sent/Delivered"
                            },
                            tint = when {
                                message.hasPendingWrites -> Color.White.copy(alpha = 0.65f)
                                isSeen -> EmeraldNeon
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        if (message.messageType != "call_log") {
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = when {
                                    message.hasPendingWrites -> "Sending"
                                    isSeen -> "Seen"
                                    else -> "Sent/Delivered"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSeen) EmeraldNeon else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }
    }
}

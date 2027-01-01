package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjLengthCounter
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.AudioNoteRecorder
import com.torjanan.tjchatt.core.RecordedAudioNote
import com.torjanan.tjchatt.core.ChatVideoPayload
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.ChatReactionLogic
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.SharedContentPreview
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjPremiumSkeletonRows
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.FullScreenPhotoUrlDialog
import com.torjanan.tjchatt.ui.components.TjDownloadPill
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.chatMessageDownloadRequest
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CoralWarm
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.InfoBlue
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.rememberBase64Bitmap
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import androidx.compose.foundation.border
import androidx.compose.material3.CheckboxDefaults
import com.torjanan.tjchatt.ui.components.TjGroupMark
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.TjGold

@Composable
internal fun CreateGroupDialog(
    otherUsers: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by rememberSaveable { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(containerColor = CreamySoft),
            border = BorderStroke(1.dp, TjGold.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TjGroupMark(size = 48.dp, contentDescription = strings.createGroup)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        strings.createGroup,
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlLavenderInk
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(strings.groupNameHint) },
                    supportingText = { TjLengthCounter(title.trim().length, 80) },
                    singleLine = true,
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PearlLavenderDeep,
                        unfocusedBorderColor = PearlLavender.copy(alpha = 0.7f),
                        focusedContainerColor = PearlLavenderSoft.copy(alpha = 0.5f),
                        unfocusedContainerColor = PearlLavenderSoft.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(strings.selectMembersMax, style = MaterialTheme.typography.labelLarge)
                if (otherUsers.isEmpty()) {
                    Text(
                        text = strings.groupLaterHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceSm)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(otherUsers, key = { _, user -> "${user.userId.ifBlank { "user" }}" }) { _, user ->
                            val checked = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                    .background(
                                        if (checked) PearlLavenderSoft.copy(alpha = 0.85f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (checked) selectedUids.remove(user.userId)
                                        else if (selectedUids.size < 5) selectedUids.add(user.userId)
                                    }
                                    .padding(
                                        horizontal = TjPremiumTokens.SpaceSm,
                                        vertical = TjPremiumTokens.SpaceXs
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = user.displayName,
                                    avatarUrl = user.avatarUrl,
                                    avatarBase64 = user.avatarBase64,
                                    size = TjPremiumTokens.AvatarSm
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    user.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = checked,
                                    enabled = checked || selectedUids.size < 5,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PearlLavenderDeep,
                                        uncheckedColor = PearlLavender
                                    ),
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (selectedUids.size < 5) selectedUids.add(user.userId)
                                        } else selectedUids.remove(user.userId)
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = { onCreate(title, selectedUids.toList()) },
                        enabled = title.isNotBlank() && title.trim().length <= 80
                    ) {
                        Text(strings.createGroup)
                    }
                }
            }
        }
    }
}


@Composable
internal fun GroupInfoDialog(
    conversation: Conversation,
    currentUserId: String,
    allProfiles: List<PublicProfile>,
    onAuthorClick: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onAddMembers: (List<String>) -> Unit,
    onLeaveGroup: () -> Unit = {},
    blockedUserIds: Set<String> = emptySet(),
    onDeleteGroup: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var showLeaveConfirm by remember { mutableStateOf(false) }
    // Akela member group chhor nahi sakta (rules last member ko
    // leave nahi karne dete) — us ke liye Delete group hai.
    val isSoleMember = conversation.participantUids == listOf(currentUserId)
    val profileById = remember(allProfiles) { allProfiles.associateBy { it.userId } }
    val candidates = remember(allProfiles, conversation.participantUids) {
        allProfiles.filter { it.userId != currentUserId && it.userId !in conversation.participantUids }
    }
    val selectedNew = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(containerColor = CreamySoft),
            border = BorderStroke(1.dp, TjGold.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceLg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TjGroupMark(
                        size = 52.dp,
                        contentDescription = conversation.title.ifBlank { strings.groupChatLabel }
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Text(
                            conversation.title.ifBlank { strings.groupChatLabel },
                            style = MaterialTheme.typography.titleLarge,
                            color = PearlLavenderInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            strings.membersTapProfile.format(conversation.participantUids.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = PearlLavenderDeep
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                LazyColumn(modifier = Modifier.height(140.dp)) {
                    itemsIndexed(conversation.participantUids.distinct(), key = { _, uid -> "${uid.ifBlank { "uid" }}" }) { _, uid ->
                        val p = profileById[uid]
                        // Blocked member: raw UID kabhi nahi, photo
                        // nahi, profile tap band — sirf saaf naam.
                        val isBlocked = uid != currentUserId && uid in blockedUserIds
                        val name = when {
                            uid == currentUserId -> strings.youLabel
                            isBlocked -> strings.blockedUserLabel
                            p != null -> p.displayName
                            else -> uid
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = TjPremiumTokens.SpaceXs)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                .background(PearlLavenderSoft.copy(alpha = 0.55f))
                                .border(
                                    0.8.dp,
                                    TjGold.copy(alpha = 0.4f),
                                    RoundedCornerShape(TjPremiumTokens.RadiusMd)
                                )
                                .then(
                                    if (isBlocked) Modifier
                                    else Modifier.clickable {
                                        onDismiss()
                                        onAuthorClick(uid)
                                    }
                                )
                                .padding(
                                    horizontal = TjPremiumTokens.SpaceSm,
                                    vertical = TjPremiumTokens.SpaceSm
                                )
                                .testTag("group_member_profile")
                        ) {
                            UserAvatar(
                                displayName = name,
                                avatarUrl = if (isBlocked) "" else p?.avatarUrl.orEmpty(),
                                avatarBase64 = if (isBlocked) "" else p?.avatarBase64.orEmpty(),
                                size = TjPremiumTokens.AvatarSm
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isBlocked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
                if (candidates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        strings.addMembersFull.format(conversation.participantUids.size),
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        itemsIndexed(candidates, key = { _, user -> "${user.userId.ifBlank { "cand" }}" }) { _, user ->
                            val checked = user.userId in selectedNew
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                    .background(
                                        if (checked) PearlLavenderSoft.copy(alpha = 0.85f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (checked) selectedNew.remove(user.userId)
                                        else if (conversation.participantUids.size + selectedNew.size < 6) {
                                            selectedNew.add(user.userId)
                                        }
                                    }
                                    .padding(
                                        horizontal = TjPremiumTokens.SpaceSm,
                                        vertical = TjPremiumTokens.SpaceXs
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    displayName = user.displayName,
                                    avatarUrl = user.avatarUrl,
                                    avatarBase64 = user.avatarBase64,
                                    size = TjPremiumTokens.AvatarSm
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    user.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = checked,
                                    enabled = checked ||
                                        conversation.participantUids.size + selectedNew.size < 6,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PearlLavenderDeep,
                                        uncheckedColor = PearlLavender
                                    ),
                                    onCheckedChange = { c ->
                                        if (c) {
                                            if (conversation.participantUids.size + selectedNew.size < 6) {
                                                selectedNew.add(user.userId)
                                            }
                                        } else selectedNew.remove(user.userId)
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    onClick = { showLeaveConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isSoleMember) "delete_group_button" else "leave_group_button")
                ) {
                    Icon(
                        imageVector = if (isSoleMember) {
                            Icons.Filled.Delete
                        } else {
                            Icons.AutoMirrored.Filled.ExitToApp
                        },
                        contentDescription = null,
                        tint = CallDeclineRed,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        if (isSoleMember) strings.deleteGroupLabel else strings.leaveGroupLabel,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.close) }
                    if (selectedNew.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = { onAddMembers(selectedNew.toList()) }
                        ) {
                            Text(strings.addCount.format(selectedNew.size))
                        }
                    }
                }
            }
        }
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text(if (isSoleMember) strings.deleteGroupQuestion else strings.leaveGroupQuestion) },
            text = {
                Text(
                    if (isSoleMember) strings.deleteGroupBody else strings.leaveGroupBody
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        showLeaveConfirm = false
                        if (isSoleMember) onDeleteGroup() else onLeaveGroup()
                    }
                ) {
                    Text(
                        if (isSoleMember) strings.deleteGroupLabel else strings.leaveGroupLabel,
                        color = CallDeclineRed
                    )
                }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { showLeaveConfirm = false }
                ) { Text(strings.cancel) }
            }
        )
    }
}


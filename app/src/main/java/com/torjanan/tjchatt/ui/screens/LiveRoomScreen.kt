package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.tjLiveCreamyBackdrop
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.components.tjSheetColor
import com.torjanan.tjchatt.ui.components.tjSapphireTopScrim
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireInk
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.components.TjPremiumGoalBar
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.torjanan.tjchatt.call.TextureViewVideoRenderer
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.LiveComment
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.data.model.LiveGiftOption
import com.torjanan.tjchatt.data.model.LiveGuestRequest
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.LiveViewer
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.live.LiveRtcManager
import com.torjanan.tjchatt.live.LiveRtcPhase
import com.torjanan.tjchatt.live.LiveRtcRole
import com.torjanan.tjchatt.live.LiveRtcStatus
import com.torjanan.tjchatt.ui.components.FlowerReactionIcon
import com.torjanan.tjchatt.ui.components.EndLiveConfirmationDialog
import com.torjanan.tjchatt.ui.components.FloatingHeartParticle
import com.torjanan.tjchatt.ui.components.FloatingHeartsOverlay
import com.torjanan.tjchatt.ui.components.LiveFilterOverlay
import com.torjanan.tjchatt.ui.components.LiveGiftCelebrationBanner
import com.torjanan.tjchatt.ui.components.LiveGiftPickerSheet
import com.torjanan.tjchatt.ui.components.LiveGuestsAndViewersSheet
import com.torjanan.tjchatt.ui.components.LiveModerationSheet
import com.torjanan.tjchatt.ui.components.LiveReportAndBlockDialog
import com.torjanan.tjchatt.ui.components.LiveStageFallbackBackdrop
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.viewmodel.FloatingGiftBanner
import kotlinx.coroutines.delay
import kotlin.random.Random
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.core.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveRoomScreen(
    streamId: String,
    streamState: UiState<LiveStream?>,
    commentsState: UiState<List<LiveComment>>,
    guestRequestsState: UiState<List<LiveGuestRequest>>,
    viewersState: UiState<List<LiveViewer>>,
    currentUser: PublicProfile?,
    followingIds: Set<String>,
    blockedUserIds: List<String>,
    floatingGift: FloatingGiftBanner?,
    giftWalletBalance: Long = 0L,
    onRefreshGiftWallet: () -> Unit = {},
    lastCommentEpochMs: Long,
    isPausedByCall: Boolean,
    onEnterRoom: (String, PublicProfile?) -> Unit,
    onLeaveRoom: (String) -> Unit,
    onEndLive: (String) -> Unit,
    onNavigateSummary: (String) -> Unit,
    onUpdateHostMedia: (streamId: String, cameraEnabled: Boolean?, micEnabled: Boolean?, filterPreset: LiveFilterPreset?) -> Unit,
    onSendComment: (LiveStream, PublicProfile, String, () -> Unit) -> Unit,
    onSendHeart: (String) -> Unit,
    onSendGift: (LiveStream, PublicProfile, LiveGiftOption) -> Unit,
    onPinComment: (String, LiveComment?) -> Unit,
    onUpdateModeration: (String, Int, Boolean, List<String>) -> Unit,
    onToggleMuteViewer: (LiveStream, String, String) -> Unit,
    onKickViewer: (LiveStream, String, String) -> Unit,
    onRequestJoin: (LiveStream, PublicProfile) -> Unit,
    onRespondGuest: (LiveStream, LiveGuestRequest, Boolean) -> Unit,
    onRemoveGuest: (LiveStream, String) -> Unit,
    onToggleGuestMic: (String, String, Boolean) -> Unit,
    onToggleFollow: (PublicProfile, String, String) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onToggleBlockHost: (String) -> Unit,
    // Host/comment author avatar+name opens their profile for viewers.
    // The host keeps moderation taps and never navigates away from
    // their own LIVE (that would tear the room down).
    onAuthorClick: (String) -> Unit = {},
    onExitToFeed: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val stream = (streamState as? UiState.Success)?.data
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()
    val guestRequests = (guestRequestsState as? UiState.Success)?.data.orEmpty()
    val viewers = (viewersState as? UiState.Success)?.data.orEmpty()

    val isHost = stream != null && currentUser?.userId == stream.hostId
    val isFollowing = stream != null && stream.hostId in followingIds
    val isBlocked = stream != null && stream.hostId in blockedUserIds
    val isKicked = stream != null && currentUser != null && currentUser.userId in stream.kickedUserIds
    val isMuted = stream != null && currentUser != null && currentUser.userId in stream.mutedUserIds

    var isFrontCamera by remember { mutableStateOf(true) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showGuestsSheet by remember { mutableStateOf(false) }
    var guestsSheetInitialTab by remember { mutableIntStateOf(0) }
    var showModerationSheet by remember { mutableStateOf(false) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showEndDialog by remember { mutableStateOf(false) }
    var selectedCommentForHostAction by remember { mutableStateOf<LiveComment?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hearts = remember { mutableStateListOf<FloatingHeartParticle>() }
    val commentListState = rememberLazyListState()

    val hasCameraPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }
    val hasMicPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    // Real LIVE video (SFU via Worker). Manager lives with the room, exactly
    // like CallScreen owns its WebRtcCallManager: created once the stream is
    // known to be live, disposed on leave/end/kick. While a 1-1 call owns
    // the camera/mic the manager is torn down and recreated afterwards, so
    // the capturer never fights the call (or GoLivePreScreen's CameraX,
    // which is already popped off the back stack before the room opens).
    // Any video failure is a chat-room fallback — the room never closes.
    var rtcManager by remember(streamId) { mutableStateOf<LiveRtcManager?>(null) }
    var rtcStatus by remember(streamId) { mutableStateOf(LiveRtcStatus()) }
    DisposableEffect(
        streamId,
        isHost,
        stream?.status,
        isPausedByCall,
        hasCameraPermission,
        hasMicPermission
    ) {
        val liveStream = stream
        val manager = if (liveStream != null && liveStream.status == "live" && !isPausedByCall) {
            LiveRtcManager(
                context = context,
                streamId = streamId,
                role = if (isHost) LiveRtcRole.HOST else LiveRtcRole.VIEWER,
                onStatusChanged = { rtcStatus = it },
                onCameraFacingChanged = { isFrontCamera = it }
            ).also { created ->
                rtcManager = created
                created.start(
                    hasCameraPermission = hasCameraPermission,
                    hasMicPermission = hasMicPermission,
                    cameraEnabled = liveStream.cameraEnabled,
                    micEnabled = liveStream.micEnabled,
                    frontCamera = isFrontCamera
                )
            }
        } else {
            null
        }
        if (manager == null) {
            rtcManager = null
            rtcStatus = LiveRtcStatus()
        }
        onDispose {
            manager?.dispose()
            if (rtcManager === manager) {
                rtcManager = null
            }
        }
    }

    // Host camera/mic toggles land on the real WebRTC tracks as well as
    // Firestore (the buttons below also poke the manager for instant effect).
    LaunchedEffect(rtcManager, stream?.cameraEnabled, stream?.micEnabled) {
        if (isHost) {
            stream?.let { liveStream ->
                rtcManager?.setCameraEnabled(liveStream.cameraEnabled)
                rtcManager?.setMicEnabled(liveStream.micEnabled)
            }
        }
    }

    LaunchedEffect(streamId, currentUser?.userId) {
        onEnterRoom(streamId, currentUser)
    }

    DisposableEffect(streamId) {
        onDispose {
            onLeaveRoom(streamId)
        }
    }

    // Live elapsed timer + slow-mode countdown tick
    LaunchedEffect(stream?.id, stream?.status) {
        while (stream?.status == "live") {
            nowEpochMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Auto-scroll live chat
    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            commentListState.animateScrollToItem(comments.lastIndex)
        }
    }

    // Redirect when stream ends or viewer is kicked
    LaunchedEffect(stream?.status, isHost, isKicked) {
        if (stream != null && stream.status == "ended") {
            if (isHost) onNavigateSummary(stream.id) else onExitToFeed()
        } else if (isKicked && !isHost) {
            onExitToFeed()
        }
    }

    val handleBackOrClose: () -> Unit = {
        if (isHost && stream?.status == "live") {
            showEndDialog = true
        } else {
            onExitToFeed()
        }
    }
    BackHandler { handleBackOrClose() }

    val spawnHeart: () -> Unit = {
        val tints = listOf(LiveCrimson, RosePrimary, TjGold, RoyalSapphireSoft)
        hearts.add(
            FloatingHeartParticle(
                id = System.nanoTime(),
                horizontalBiasDp = Random.nextInt(-36, 12).toFloat(),
                tint = tints.random()
            )
        )
        if (hearts.size > 18) hearts.removeAt(0)
    }

    // Design 13: full-screen video, creamy bunyad, sapphire top.
    Box(modifier = Modifier.fillMaxSize().then(tjLiveCreamyBackdrop())) {
        when (streamState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalSapphireDeep)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(TjPremiumTokens.SpaceXl), contentAlignment = Alignment.Center) {
                    Text(
                        text = streamState.message,
                        color = RoyalSapphireInk,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is UiState.Success -> {
                if (stream == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(strings.liveRoomNotFound, color = RoyalSapphireInk)
                    }
                } else {
                    val activeFilter = LiveFilterPreset.fromId(stream.filterPreset)
                    val acceptedGuests = guestRequests.filter { it.status == "accepted" }
                    val pendingCount = guestRequests.count { it.status == "pending" }

                    // 1. Video / Broadcast Backdrop
                    // Host preview and viewer video both render from the real
                    // WebRTC track; the cover backdrop shows until frames
                    // arrive (or honestly explains why they cannot).
                    Box(modifier = Modifier.fillMaxSize()) {
                        val manager = rtcManager
                        if (isHost) {
                            LiveStageFallbackBackdrop(
                                hostName = stream.hostName,
                                hostAvatarUrl = stream.hostAvatarUrl,
                                coverUrl = stream.coverUrl,
                                coverBase64 = stream.coverBase64,
                                cameraOffReason = when {
                                    isPausedByCall -> strings.cameraPausedCall
                                    !hasCameraPermission ->
                                        strings.cameraPermissionLive
                                    !stream.cameraEnabled -> strings.cameraPausedAudioLive
                                    else -> strings.cameraPreviewComing
                                }
                            )
                            if (manager != null && stream.cameraEnabled && hasCameraPermission) {
                                key(manager) {
                                    AndroidView(
                                        factory = { ctx ->
                                            TextureViewVideoRenderer(ctx).apply {
                                                manager.attachRenderer(this)
                                            }
                                        },
                                        onRelease = { renderer ->
                                            manager.detachRenderer(renderer)
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("live_host_preview")
                                    )
                                }
                            }
                        } else {
                            if (manager != null) {
                                key(manager) {
                                    AndroidView(
                                        factory = { ctx ->
                                            TextureViewVideoRenderer(ctx).apply {
                                                manager.attachRenderer(this)
                                            }
                                        },
                                        onRelease = { renderer ->
                                            manager.detachRenderer(renderer)
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("live_remote_video")
                                    )
                                }
                            }
                            if (!rtcStatus.hasVideoFrame || !stream.cameraEnabled) {
                                LiveStageFallbackBackdrop(
                                    hostName = stream.hostName,
                                    hostAvatarUrl = stream.hostAvatarUrl,
                                    coverUrl = stream.coverUrl,
                                    coverBase64 = stream.coverBase64,
                                    cameraOffReason = when {
                                        isPausedByCall ->
                                            "Call chal raha hai — LIVE video ruka hai, chat chal raha hai."
                                        !stream.cameraEnabled ->
                                            "Host ne camera band kiya hai — audio aur chat LIVE hai."
                                        rtcStatus.phase == LiveRtcPhase.FALLBACK ->
                                            rtcStatus.message
                                                ?: "Host video nahi aa raha — LIVE chat chal raha hai."
                                        else -> "Host video aa raha hai…"
                                    }
                                )
                            }
                        }
                        LiveFilterOverlay(preset = activeFilter)
                    }

                    // Bottom readability scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        RoyalSapphireDeep.copy(alpha = 0.55f),
                                        RoyalSapphire.copy(alpha = 0.18f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )

                    // 2. Top Overlay Bar + Pinned Comment + Guest Slots
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tjSapphireTopScrim()
                            .statusBarsPadding()
                            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Host Pill + Follow
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RoyalSapphireInk.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.75f)),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable(enabled = !isHost) {
                                                onAuthorClick(stream.hostId)
                                            }
                                            .testTag("live_host_profile")
                                    ) {
                                        UserAvatar(
                                            displayName = stream.hostName,
                                            avatarUrl = stream.hostAvatarUrl,
                                            size = TjPremiumTokens.AvatarSm
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = stream.hostName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                            Text(
                                                text = strings.liveLikesValue.format(LiveModerationUtils.formatCompactCount(stream.likesCount)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                    if (!isHost && currentUser != null) {
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Surface(
                                            onClick = { onToggleFollow(currentUser, stream.hostId, stream.hostName) },
                                            shape = RoundedCornerShape(50),
                                            color = if (isFollowing) Color.White.copy(alpha = 0.18f) else RoyalSapphireDeep,
                                            modifier = Modifier.testTag("live_follow_button")
                                        ) {
                                            Text(
                                                text = if (isFollowing) strings.followingLabel else strings.followLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))

                            // Viewer count + LIVE timer + Close
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val elapsedMs = (nowEpochMs - (stream.createdAt?.toDate()?.time ?: nowEpochMs))
                                    .coerceAtLeast(0L)
                                PulsingLiveBadge(label = "LIVE ${LiveModerationUtils.formatLiveDuration(elapsedMs)}")

                                Surface(
                                    onClick = {
                                        guestsSheetInitialTab = 1
                                        showGuestsSheet = true
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = RoyalSapphireInk.copy(alpha = 0.62f),
                                    modifier = Modifier.testTag("live_viewers_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceXs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = strings.viewersDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(
                                            text = LiveModerationUtils.formatCompactCount(stream.viewerCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    onClick = handleBackOrClose,
                                    shape = CircleShape,
                                    color = RoyalSapphireInk.copy(alpha = 0.62f),
                                    modifier = Modifier
                                        .size(TjPremiumTokens.HeaderIconButton)
                                        .testTag("live_close_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isHost) strings.endLiveLabel else strings.leaveLiveLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(TjPremiumTokens.IconMd)
                                        )
                                    }
                                }
                            }
                        }

                        TjPremiumGoalBar(
                            current = stream.giftsCoins,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Pinned Comment Banner
                        if (stream.pinnedCommentText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                color = RoyalSapphireInk.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.75f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = strings.pinnedDesc,
                                        tint = LiveGold,
                                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                                    )
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(
                                        text = "${stream.pinnedCommentAuthor}: ${stream.pinnedCommentText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isHost) {
                                        IconButton(
                                            onClick = { onPinComment(stream.id, null) },
                                            modifier = Modifier.size(TjPremiumTokens.TouchTarget)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = strings.unpinDesc, tint = LiveGold, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                        }
                                    }
                                }
                            }
                        }

                        // Co-Host Guest Slots
                        if (acceptedGuests.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
                            ) {
                                acceptedGuests.forEach { guest ->
                                    Surface(
                                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                        color = RoyalSapphireInk.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, TjGold.copy(alpha = 0.75f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            UserAvatar(displayName = guest.requesterName, avatarUrl = guest.requesterAvatarUrl, size = TjPremiumTokens.AvatarSm)
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Text(
                                                text = guest.requesterName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                            Icon(
                                                imageVector = if (guest.micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                                contentDescription = null,
                                                tint = if (guest.micMuted) LiveCrimson else LiveGold,
                                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                                            )
                                            if (isHost) {
                                                IconButton(
                                                    onClick = { onRemoveGuest(stream, guest.requesterId) },
                                                    modifier = Modifier.size(TjPremiumTokens.TouchTarget)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = strings.removeCoHostDesc,
                                                        tint = Color.White.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        LiveGiftCelebrationBanner(banner = floatingGift)

                        // Honest host video status: publishing, partial media,
                        // or chat-room fallback. Viewers get the backdrop text.
                        if (isHost && (rtcStatus.message != null ||
                                rtcStatus.phase == LiveRtcPhase.CONNECTING)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RoyalSapphireInk.copy(alpha = 0.72f),
                                border = BorderStroke(0.8.dp, TjGold.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("live_host_video_status")
                            ) {
                                Text(
                                    text = rtcStatus.message ?: strings.liveVideoStarting,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                                )
                            }
                        }
                    }

                    // 3. Floating Hearts Particle Layer
                    FloatingHeartsOverlay(
                        hearts = hearts,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 28.dp, bottom = 120.dp)
                    )

                    // 4. Bottom Chat Feed + Controls Dock
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        // Filter selector strip for host when toggled
                        if (isHost && showFilterStrip) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
                            ) {
                                LiveFilterPreset.entries.forEach { preset ->
                                    val selected = activeFilter == preset
                                    Surface(
                                        onClick = { onUpdateHostMedia(stream.id, null, null, preset) },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) TjGold else RoyalSapphireInk.copy(alpha = 0.72f),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.Black else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                                        )
                                    }
                                }
                            }
                        }

                        // Semi-transparent Live Comments Stream
                        LazyColumn(
                            state = commentListState,
                            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .heightIn(max = 200.dp)
                        ) {
                            items(comments, key = { it.id }) { item ->
                                val bgColor = when (item.commentType) {
                                    "gift" -> Brush.horizontalGradient(listOf(RoseDeep.copy(alpha = 0.85f), RosePrimary.copy(alpha = 0.78f)))
                                    "system" -> Brush.horizontalGradient(listOf(RoyalSapphireDeep.copy(alpha = 0.80f), RoyalSapphireInk.copy(alpha = 0.72f)))
                                    else -> Brush.horizontalGradient(listOf(RoyalSapphireInk.copy(alpha = 0.72f), RoyalSapphireDeep.copy(alpha = 0.55f)))
                                }
                                Box(
                                    modifier = Modifier
                                        .background(bgColor, RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                        .clickable(
                                            enabled = item.commentType != "system" &&
                                                item.authorId.isNotBlank() &&
                                                (isHost || item.authorId != currentUser?.userId)
                                        ) {
                                            if (isHost) {
                                                if (item.authorId != stream.hostId) {
                                                    selectedCommentForHostAction = item
                                                }
                                            } else {
                                                onAuthorClick(item.authorId)
                                            }
                                        }
                                        .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                                ) {
                                    Text(
                                        text = when (item.commentType) {
                                            "system" -> item.text
                                            // Gift line is built from the
                                            // rules-bound gift fields, never
                                            // the free text (spoof lock).
                                            "gift" -> "${item.authorName}: 🌸 ${item.giftName} (${item.giftCoins} coins)"
                                            else -> "${item.authorName}: ${item.text}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.commentType == "gift") LiveGold else Color.White
                                    )
                                }
                            }
                        }

                        // Host quick media bar
                        if (isHost) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiveActionPill(
                                    icon = if (stream.cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                    label = if (stream.cameraEnabled) strings.camLabel else strings.camOffLabel,
                                    active = stream.cameraEnabled,
                                    onClick = {
                                        rtcManager?.setCameraEnabled(!stream.cameraEnabled)
                                        onUpdateHostMedia(stream.id, !stream.cameraEnabled, null, null)
                                    },
                                    testTag = "host_toggle_cam"
                                )
                                LiveActionPill(
                                    icon = if (stream.micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                    label = if (stream.micEnabled) strings.micLabel else strings.mutedLabel,
                                    active = stream.micEnabled,
                                    onClick = {
                                        rtcManager?.setMicEnabled(!stream.micEnabled)
                                        onUpdateHostMedia(stream.id, null, !stream.micEnabled, null)
                                    },
                                    testTag = "host_toggle_mic"
                                )
                                LiveActionPill(
                                    icon = Icons.Default.Cameraswitch,
                                    label = strings.flipLabel,
                                    active = true,
                                    onClick = {
                                        val manager = rtcManager
                                        if (manager != null) {
                                            // Facing state syncs back via
                                            // onCameraFacingChanged when done.
                                            manager.switchCamera()
                                        } else {
                                            isFrontCamera = !isFrontCamera
                                        }
                                    },
                                    testTag = "host_flip_cam"
                                )
                                LiveActionPill(
                                    icon = Icons.Default.AutoAwesome,
                                    label = "FX",
                                    active = showFilterStrip,
                                    onClick = { showFilterStrip = !showFilterStrip },
                                    testTag = "host_toggle_fx"
                                )
                                LiveActionPill(
                                    icon = Icons.Default.Shield,
                                    label = strings.liveModerationShort,
                                    active = stream.slowModeSeconds > 0,
                                    onClick = { showModerationSheet = true },
                                    testTag = "host_moderation_button"
                                )
                            }
                        }

                        // Comment composer + engagement icons
                        val cooldown = if (!isHost) {
                            LiveModerationUtils.remainingSlowModeSeconds(lastCommentEpochMs, nowEpochMs, stream.slowModeSeconds)
                        } else 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { if (it.length <= 300) commentDraft = it },
                                enabled = !isMuted && !isKicked && stream.status == "live",
                                placeholder = {
                                    Text(
                                        text = when {
                                            isMuted -> strings.mutedByHostLabel
                                            cooldown > 0 -> strings.slowModeCountdown.format(cooldown)
                                            else -> strings.saySomethingPlaceholder
                                        },
                                        color = Color.White.copy(alpha = 0.65f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                maxLines = 3,
                                trailingIcon = {
                                    if (commentDraft.isNotBlank() && currentUser != null) {
                                        IconButton(
                                            onClick = {
                                                onSendComment(stream, currentUser, commentDraft) {
                                                    commentDraft = ""
                                                }
                                            },
                                            modifier = Modifier.testTag("live_send_comment_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendCommentDesc, tint = LiveGold)
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = RoyalSapphireInk.copy(alpha = 0.72f),
                                    unfocusedContainerColor = RoyalSapphireInk.copy(alpha = 0.62f),
                                    focusedBorderColor = TjGold,
                                    unfocusedBorderColor = RoyalSapphireSoft.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("live_comment_input")
                            )

                            // Co-Host button
                            Surface(
                                onClick = {
                                    guestsSheetInitialTab = 0
                                    showGuestsSheet = true
                                },
                                shape = CircleShape,
                                color = RoyalSapphireInk.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .size(TjPremiumTokens.RailButton)
                                    .testTag("live_cohost_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BadgedBox(
                                        badge = {
                                            if (isHost && pendingCount > 0) {
                                                Badge(containerColor = LiveCrimson) { Text("$pendingCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.GroupAdd, contentDescription = strings.coHostDesc, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconMd))
                                    }
                                }
                            }

                            // Gift button (host apni LIVE par khud ko gift nahi bhej sakta)
                            if (!isHost) {
                            Surface(
                                onClick = { onRefreshGiftWallet(); showGiftSheet = true },
                                shape = CircleShape,
                                color = RoseDeep.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, TjGold.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .size(TjPremiumTokens.RailButton)
                                    .testTag("live_gift_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CardGiftcard, contentDescription = strings.sendGiftDesc, tint = LiveGold, modifier = Modifier.size(TjPremiumTokens.IconMd))
                                }
                            }
                            }

                            // Share button (hidden when host set don't-share)
                            if (isHost || stream.allowShare) {
                            Surface(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Watch ${stream.hostName} LIVE on TJ CHATT: \"${stream.title}\" (Room ID: ${stream.id})"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, strings.shareLiveRoom))
                                },
                                shape = CircleShape,
                                color = RoyalSapphireInk.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .size(TjPremiumTokens.RailButton)
                                    .testTag("live_share_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Share, contentDescription = strings.shareLiveDesc, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconMd))
                                }
                            }
                            }

                            if (!isHost) {
                                Surface(
                                    onClick = { showReportDialog = true },
                                    shape = CircleShape,
                                    color = RoyalSapphireInk.copy(alpha = 0.62f),
                                    modifier = Modifier
                                        .size(TjPremiumTokens.RailButton)
                                        .testTag("live_report_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Flag, contentDescription = strings.reportOrBlockDesc, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconMd))
                                    }
                                }
                            }

                            // Heart Like button
                            Surface(
                                onClick = {
                                    spawnHeart()
                                    onSendHeart(stream.id)
                                },
                                shape = CircleShape,
                                color = LiveCrimson,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("live_heart_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    FlowerReactionIcon(HeartReaction.RED, Modifier.size(TjPremiumTokens.IconLg))
                                }
                            }
                        }
                    }

                    // Host Comment Quick Actions Sheet (Pin / Mute / Kick)
                    selectedCommentForHostAction?.let { comment ->
                        androidx.compose.material3.AlertDialog(
    containerColor = tjSheetColor(TjScreenColours.CoHost),
                            onDismissRequest = { selectedCommentForHostAction = null },
                            title = { Text("${comment.authorName} (${comment.authorHandle})") },
                            text = { Text("\"${comment.text}\"") },
                            confirmButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                                        onClick = {
                                            onPinComment(stream.id, comment)
                                            selectedCommentForHostAction = null
                                        }
                                    ) { Text(strings.pinMessage) }
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                                        onClick = {
                                            onToggleMuteViewer(stream, comment.authorId, comment.authorName)
                                            selectedCommentForHostAction = null
                                        }
                                    ) { Text(strings.mute) }
                                    com.torjanan.tjchatt.ui.components.ReportIconButton(
                                        com.torjanan.tjchatt.data.repository.ReportTarget(
                                            targetType = "live_comment",
                                            targetId = comment.id,
                                            parentType = "live",
                                            parentId = stream.id,
                                            reportedUserId = comment.authorId,
                                            label = comment.authorName
                                        )
                                    )
                                    TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                                        onClick = {
                                            onKickViewer(stream, comment.authorId, comment.authorName)
                                            selectedCommentForHostAction = null
                                        }
                                    ) { Text(strings.kick, color = LiveCrimson) }
                                }
                            },
                            dismissButton = {
                                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { selectedCommentForHostAction = null }) {
                                    Text(strings.cancel)
                                }
                            }
                        )
                    }

                    if (showGiftSheet && !isHost && currentUser != null) {
                        LiveGiftPickerSheet(
                            walletBalance = giftWalletBalance,
                            onDismiss = { showGiftSheet = false },
                            onSendGift = { gift -> onSendGift(stream, currentUser, gift) }
                        )
                    }

                    if (showGuestsSheet && currentUser != null) {
                        LiveGuestsAndViewersSheet(
                            stream = stream,
                            currentUserId = currentUser.userId,
                            isHost = isHost,
                            guestRequests = guestRequests,
                            viewers = viewers,
                            initialTab = guestsSheetInitialTab,
                            onDismiss = { showGuestsSheet = false },
                            onRequestJoin = { onRequestJoin(stream, currentUser) },
                            onLeaveCoHost = { onRemoveGuest(stream, currentUser.userId) },
                            onToggleMyGuestMic = { req -> onToggleGuestMic(stream.id, req.requesterId, req.micMuted) },
                            onRespondGuest = { req, accept -> onRespondGuest(stream, req, accept) },
                            onRemoveGuest = { uid -> onRemoveGuest(stream, uid) },
                            onToggleMuteViewer = { uid, name -> onToggleMuteViewer(stream, uid, name) },
                            onKickViewer = { uid, name -> onKickViewer(stream, uid, name) },
                            onAuthorClick = onAuthorClick
                        )
                    }

                    if (showModerationSheet && isHost) {
                        LiveModerationSheet(
                            stream = stream,
                            onDismiss = { showModerationSheet = false },
                            onSaveModeration = { slow, enabled, words ->
                                onUpdateModeration(stream.id, slow, enabled, words)
                            }
                        )
                    }

                    if (showReportDialog && !isHost) {
                        LiveReportAndBlockDialog(
                            hostName = stream.hostName,
                            isBlocked = isBlocked,
                            onDismiss = { showReportDialog = false },
                            onSubmitReport = { reason, details ->
                                onSubmitReport(stream.id, stream.hostId, reason, details)
                            },
                            onToggleBlockHost = {
                                onToggleBlockHost(stream.hostId)
                                onExitToFeed()
                            }
                        )
                    }

                    if (showEndDialog && isHost) {
                        EndLiveConfirmationDialog(
                            viewerCount = stream.viewerCount,
                            onDismiss = { showEndDialog = false },
                            onConfirmEnd = {
                                showEndDialog = false
                                // Close SFU tracks first; dispose is
                                // idempotent with the room's effect cleanup.
                                rtcManager?.dispose()
                                onEndLive(stream.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) RoyalSapphireInk.copy(alpha = 0.72f) else LiveCrimson.copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, TjGold.copy(alpha = 0.55f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconSm))
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

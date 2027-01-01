package com.torjanan.tjchatt.ui.screens
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.torjanan.tjchatt.call.CallAudioRoute
import com.torjanan.tjchatt.call.CallAudioRouter
import com.torjanan.tjchatt.call.CallAudioState
import com.torjanan.tjchatt.call.CallMediaPhase
import com.torjanan.tjchatt.call.CallMediaStatus
import com.torjanan.tjchatt.call.IceResolution
import com.torjanan.tjchatt.call.ScreenShareForegroundService
import com.torjanan.tjchatt.call.TextureViewVideoRenderer
import com.torjanan.tjchatt.call.TurnCredentialProvider
import com.torjanan.tjchatt.call.WebRtcCallManager
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.CallSession
import com.torjanan.tjchatt.data.model.IceCandidateDoc
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.TjGlowingVoiceOrb
import com.torjanan.tjchatt.ui.components.tjCallBubbleBar
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.CallAcceptGreen
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphireInk
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjStatBand
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.StopScreenShare
import com.torjanan.tjchatt.ui.theme.TjSceneFF03140A
import com.torjanan.tjchatt.ui.theme.TjSceneFFFF8A80
import com.torjanan.tjchatt.ui.theme.TjSceneFFFFB4AB

/**
 * Full-screen incoming and active Voice / Video Call overlay with Firestore SDP/ICE signaling,
 * authenticated TURN + STUN ICE configuration, TextureView WebRTC video rendering, and live media.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveCallScreen(
    call: CallSession,
    currentUserId: String,
    partnerProfile: PublicProfile?,
    remoteIceCandidates: List<IceCandidateDoc>,
    relayOnlyMode: Boolean,
    onSendOffer: (String) -> Unit,
    onSendAnswer: (String) -> Unit,
    onSendIceCandidate: (sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
    onAccept: () -> Unit,
    onDecline: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    onMissed: () -> Unit = { onEnd(0) }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isCaller = call.callerId == currentUserId
    val isIncoming = call.calleeId == currentUserId && call.status == "ringing"
    val partnerName = if (isCaller) call.calleeName else call.callerName

    var isMuted by remember(call.id) { mutableStateOf(false) }
    var isVideoEnabled by remember(call.id) { mutableStateOf(call.callType == "video") }
    var useFrontCamera by remember(call.id) { mutableStateOf(true) }
    var isScreenSharing by remember(call.id) { mutableStateOf(false) }
    var isRemoteScreenSharing by remember(call.id) { mutableStateOf(false) }
    var screenShareStarting by remember(call.id) { mutableStateOf(false) }
    var screenShareError by remember(call.id) { mutableStateOf<String?>(null) }
    var showScreenShareWarning by remember(call.id) { mutableStateOf(false) }
    var elapsedSeconds by remember(call.id) { mutableIntStateOf(0) }
    var hasRemoteVideo by remember(call.id) { mutableStateOf(false) }
    var hasLocalVideo by remember(call.id) { mutableStateOf(false) }
    var localCameraSlow by remember(call.id) { mutableStateOf(false) }
    var actionSubmitted by remember(call.id, call.status) { mutableStateOf(false) }
    var iceResolution by remember(call.id) { mutableStateOf<IceResolution?>(null) }
    var mediaStatus by remember(call.id) {
        mutableStateOf(CallMediaStatus(relayOnlyMode = relayOnlyMode))
    }
    var audioState by remember(call.id) {
        mutableStateOf(
            CallAudioState(
                activeRoute = if (call.callType == "video") CallAudioRoute.SPEAKER else CallAudioRoute.EARPIECE
            )
        )
    }

    val strings = LocalAppStrings.current
    var hasAudioPermission by remember(call.id) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember(call.id) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasBluetoothConnectPermission by remember(call.id) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionsResolved by remember(call.id) {
        mutableStateOf(
            hasAudioPermission && (call.callType != "video" || hasCameraPermission)
        )
    }
    var permissionPromptLaunched by remember(call.id) { mutableStateOf(false) }
    var bluetoothPromptLaunched by remember(call.id) { mutableStateOf(false) }

    // Keep system back from navigating NavHost behind the full-screen call overlay
    BackHandler(enabled = true) {
        // Users finish/decline active calls explicitly via the call controls.
    }

    val latestOnSendOffer by rememberUpdatedState(onSendOffer)
    val latestOnSendAnswer by rememberUpdatedState(onSendAnswer)
    val latestOnSendIceCandidate by rememberUpdatedState(onSendIceCandidate)
    val latestOnMissed by rememberUpdatedState(onMissed)

    val audioRouter = remember(call.id, call.callType) {
        CallAudioRouter(
            context = context,
            isVideoCall = call.callType == "video",
            onStateChanged = { state -> audioState = state }
        )
    }

    val rtcManager = remember(call.id, call.callType, relayOnlyMode) {
        WebRtcCallManager(
            context = context,
            isVideoCall = call.callType == "video",
            isCaller = isCaller,
            relayOnlyMode = relayOnlyMode,
            onLocalOffer = { sdp -> latestOnSendOffer(sdp) },
            onLocalAnswer = { sdp -> latestOnSendAnswer(sdp) },
            onLocalIceCandidate = { sdpMid, index, candidate ->
                latestOnSendIceCandidate(sdpMid, index, candidate)
            },
            onMediaStatusChanged = { status -> mediaStatus = status },
            onRemoteVideoAvailable = { available -> hasRemoteVideo = available },
            onLocalVideoAvailable = { available ->
                hasLocalVideo = available
                if (available) localCameraSlow = false
            },
            onCameraFacingChanged = { isFront -> useFrontCamera = isFront },
            onScreenShareChanged = { sharing ->
                isScreenSharing = sharing
                if (sharing) {
                    screenShareError = null
                }
            },
            onRemoteScreenShareChanged = { remoteSharing ->
                isRemoteScreenSharing = remoteSharing
            },
            onScreenShareError = { err ->
                screenShareError = err
                isScreenSharing = false
                screenShareStarting = false
            }
        )
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            screenShareError = null
            screenShareStarting = true
            coroutineScope.launch {
                val serviceReady = ScreenShareForegroundService.startAndAwait(context)
                screenShareStarting = false
                if (!serviceReady) {
                    screenShareError = strings.screenShareStartFail
                    return@launch
                }
                val metrics = context.resources.displayMetrics
                rtcManager.startScreenShare(
                    mediaProjectionData = data,
                    displayWidth = metrics.widthPixels,
                    displayHeight = metrics.heightPixels
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasBluetoothConnectPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            results[Manifest.permission.BLUETOOTH_CONNECT] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        audioRouter.onBluetoothPermissionUpdated()
        permissionsResolved = true
    }

    // Request mic/camera (+ BLUETOOTH_CONNECT on Android 12+) immediately for caller, or after callee taps Accept
    LaunchedEffect(call.id, call.callType, isCaller, call.status) {
        if ((isCaller || call.status == "accepted") && !permissionPromptLaunched && !permissionsResolved) {
            permissionPromptLaunched = true
            val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (call.callType == "video") {
                perms.add(Manifest.permission.CAMERA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetoothConnectPermission) {
                perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            permissionLauncher.launch(perms.toTypedArray())
        } else if ((isCaller || call.status == "accepted") &&
            permissionsResolved &&
            !bluetoothPromptLaunched &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !hasBluetoothConnectPermission
        ) {
            bluetoothPromptLaunched = true
            permissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
        }
    }

    // Fetch authenticated ephemeral TURN credentials + STUN servers before WebRTC start
    LaunchedEffect(call.id) {
        iceResolution = TurnCredentialProvider.resolveIceServers()
    }

    // Stop any playing voice note and manage CallAudioRouter + ScreenShareForegroundService + WebRTC teardown
    DisposableEffect(call.id) {
        AudioNotePlayer.stop()
        onDispose {
            ScreenShareForegroundService.stop(context)
            rtcManager.dispose()
            audioRouter.release()
        }
    }

    LaunchedEffect(call.id, call.status) {
        if (call.status == "accepted") {
            audioRouter.startRouting(muted = isMuted)
        }
    }

    LaunchedEffect(call.id, isMuted) {
        rtcManager.setMuted(isMuted)
        audioRouter.setMuted(isMuted)
    }

    LaunchedEffect(call.id, call.status, mediaStatus.phase) {
        if (call.status == "accepted") {
            audioRouter.reapplyCurrentRoute()
        }
    }

    LaunchedEffect(isVideoEnabled) {
        rtcManager.setVideoEnabled(isVideoEnabled)
    }

    LaunchedEffect(call.id, hasCameraPermission) {
        if (hasCameraPermission) {
            rtcManager.enableLocalVideoIfPermitted(true)
        }
    }

    // Detect slow/stalled local camera initialization so the user gets an explicit retry action
    LaunchedEffect(call.id, call.callType, call.status, isCaller, hasCameraPermission, isVideoEnabled, hasLocalVideo) {
        localCameraSlow = false
        if (call.callType == "video" &&
            isVideoEnabled &&
            hasCameraPermission &&
            !hasLocalVideo &&
            (isCaller || call.status == "accepted")
        ) {
            delay(4_500L)
            if (!hasLocalVideo) {
                localCameraSlow = true
            }
        }
    }

    // Caller-side unanswered ring timeout (~45s) so stale ringing calls terminate cleanly
    LaunchedEffect(call.id, isCaller, call.status) {
        if (isCaller && call.status == "ringing") {
            delay(45_000L)
            if (!actionSubmitted) {
                actionSubmitted = true
                latestOnMissed()
            }
        }
    }

    // Caller initializes WebRTC and sends Offer SDP once permissions & ICE servers resolve
    LaunchedEffect(call.id, isCaller, permissionsResolved, hasAudioPermission, hasCameraPermission, iceResolution) {
        val ice = iceResolution ?: return@LaunchedEffect
        if (isCaller && permissionsResolved) {
            rtcManager.start(ice, hasAudioPermission, hasCameraPermission)
            if (hasAudioPermission) {
                rtcManager.createAndSendOffer()
            }
        }
    }

    // Callee initializes WebRTC once accepted and applies Offer SDP to produce Answer SDP
    LaunchedEffect(call.id, isCaller, call.status, call.offerSdp, permissionsResolved, hasAudioPermission, hasCameraPermission, iceResolution) {
        val ice = iceResolution ?: return@LaunchedEffect
        if (!isCaller && call.status == "accepted" && permissionsResolved && call.offerSdp.isNotBlank()) {
            rtcManager.start(ice, hasAudioPermission, hasCameraPermission)
            if (hasAudioPermission) {
                rtcManager.applyRemoteOfferAndCreateAnswer(call.offerSdp)
            }
        }
    }

    // Caller applies Answer SDP as soon as Callee responds (supports ICE restarts too)
    LaunchedEffect(call.id, isCaller, call.answerSdp) {
        if (isCaller && call.answerSdp.isNotBlank()) {
            rtcManager.applyRemoteAnswer(call.answerSdp)
        }
    }

    // Feed incoming ICE candidates from Firestore to WebRTC
    LaunchedEffect(call.id, remoteIceCandidates) {
        if (remoteIceCandidates.isNotEmpty()) {
            rtcManager.addRemoteIceCandidates(remoteIceCandidates)
        }
    }

    // Audible ringback/ring pulse while ringing (uses STREAM_MUSIC so VOICE_CALL route stays free)
    LaunchedEffect(call.id, call.status) {
        if (call.status == "ringing") {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 28)
                while (true) {
                    toneGen.startTone(ToneGenerator.TONE_SUP_RINGTONE, 900)
                    delay(2500L)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    toneGen?.stopTone()
                    toneGen?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    LaunchedEffect(call.status) {
        if (call.status == "accepted") {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        } else {
            elapsedSeconds = 0
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "call_ring_scale"
    )

    val showRemoteVideo = call.status == "accepted" && hasRemoteVideo
    val showLocalPreview = ((call.callType == "video" && isVideoEnabled && hasCameraPermission) || isScreenSharing) &&
        (isCaller || call.status == "accepted")

    // Batch 4 Calls approved: voice = glowing orb on deep creamy
    // lavender, video = full-screen with bubble controls (neeche).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalSapphireInk)
    ) {
        // Remote WebRTC Video / Screen-Share Stream (attached for both video & voice calls so screen sharing works anytime)
        if (call.status == "accepted") {
            AndroidView(
                factory = { ctx ->
                    TextureViewVideoRenderer(ctx).apply {
                        rtcManager.attachRemoteRenderer(this)
                    }
                },
                onRelease = { renderer ->
                    rtcManager.detachRemoteRenderer(renderer)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("remote_video_view")
            )
        }

        // Waiting/audio gradient overlay drawn above remote view only until remote first frame renders
        if (!showRemoteVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(RoyalSapphireDeep, RoyalSapphireInk, TjSceneFF03140A))
                    )
            )
        } else {
            // Subtle top & bottom HUD legibility scrim over active remote video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                // Batch2 layout: kinare chhote, video/orb ko full jagah.
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = TjPremiumTokens.SpaceSm)
            ) {
                Text(
                    text = when {
                        mediaStatus.phase == CallMediaPhase.FAILED -> strings.callConnectionFailed
                        isIncoming && call.callType == "video" -> strings.incomingVideoCall
                        isIncoming -> strings.incomingVoiceCall
                        call.status == "ringing" -> strings.callingNow
                        mediaStatus.phase == CallMediaPhase.RECONNECTING -> strings.reconnectingMedia
                        mediaStatus.phase != CallMediaPhase.CONNECTED -> strings.connectingMedia
                        else -> strings.connectedTimer.format(elapsedSeconds / 60, elapsedSeconds % 60)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (mediaStatus.phase == CallMediaPhase.FAILED) TjSceneFFFF8A80 else RoyalSapphireSoft
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = partnerName,
                    style = if (showRemoteVideo) MaterialTheme.typography.headlineSmall
                    else MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                val badgeText = when {
                    relayOnlyMode -> "TURN Relay-Only Mode"
                    mediaStatus.hasTurnServer -> "STUN + Authenticated TURN"
                    iceResolution != null -> iceResolution?.statusNote ?: strings.resolvingNetwork
                    else -> strings.resolvingNetwork
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                    )
                }

                if (isScreenSharing) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Surface(
                        color = RoyalSapphire.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, RoyalSapphire.copy(alpha = 0.7f), RoundedCornerShape(50))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ScreenShare,
                                contentDescription = null,
                                tint = RoyalSapphire,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.sharingYourScreen,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.stopLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RoyalSapphire,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                    .clickable { rtcManager.stopScreenShare() }
                                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                    .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceMd)
                                    .testTag("stop_screen_share_pill")
                            )
                        }
                    }
                } else if (isRemoteScreenSharing && showRemoteVideo) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ScreenShare,
                                contentDescription = null,
                                tint = RoyalSapphire,
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.partnerSharingScreen.format(partnerName),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }

                screenShareError?.let { shareErr ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
                    ) {
                        Text(
                            text = shareErr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clickable { screenShareError = null }
                                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                        )
                    }
                }

                if (call.status == "accepted" && mediaStatus.phase != CallMediaPhase.CONNECTED && mediaStatus.errorMessage == null) {
                    val diagText = when {
                        !hasAudioPermission -> strings.waitingMicPermission
                        !isCaller && call.offerSdp.isBlank() -> strings.waitingCaller
                        isCaller && call.answerSdp.isBlank() -> strings.waitingAnswer
                        else -> "ICE candidates: ${remoteIceCandidates.size} • ${if (mediaStatus.hasTurnServer) "TURN active" else "P2P STUN"}"
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = diagText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }

                // In-call missing Camera permission recovery prompt (when mic was granted without camera)
                if (call.callType == "video" &&
                    permissionsResolved &&
                    !hasCameraPermission &&
                    (isCaller || call.status == "accepted")
                ) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.SKY,
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        modifier = Modifier
                            .testTag("grant_camera_permission_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.enableCameraLabel, style = MaterialTheme.typography.labelMedium)
                    }
                } else if (localCameraSlow && !hasLocalVideo) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjGlassButton(tone = TjGlassTone.SKY,
                        onClick = {
                            localCameraSlow = false
                            rtcManager.retryLocalCameraCapture()
                        },
                        modifier = Modifier
                            .testTag("retry_camera_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.retryCamera, style = MaterialTheme.typography.labelMedium)
                    }
                }

                mediaStatus.errorMessage?.let { errMsg ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = strings.connectionError,
                                    tint = TjSceneFFFFB4AB,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = errMsg,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (!hasAudioPermission || (call.callType == "video" && !hasCameraPermission)) {
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                TjGlassButton(tone = TjGlassTone.SKY,
                                    onClick = {
                                        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                                        if (call.callType == "video") {
                                            perms.add(Manifest.permission.CAMERA)
                                        }
                                        permissionLauncher.launch(perms.toTypedArray())
                                    },
                                    modifier = Modifier
                                        .testTag("grant_call_permission_button")
                                ) {
                                    Text(strings.grantPermission, style = MaterialTheme.typography.labelMedium)
                                }
                            } else if (call.status == "accepted") {
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                TjGlassButton(tone = TjGlassTone.SKY,
                                    onClick = { rtcManager.triggerManualReconnect() },
                                    modifier = Modifier
                                        .testTag("retry_call_connection_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(TjPremiumTokens.IconSm))
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Text(strings.retryConnection, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (!showRemoteVideo) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    TjGlowingVoiceOrb(
                        modifier = Modifier.scale(if (call.status == "ringing") pulse else 1f)
                    ) {
                        UserAvatar(
                            displayName = partnerName,
                            avatarUrl = partnerProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = partnerProfile?.avatarBase64.orEmpty(),
                            size = 96.dp
                        )
                    }
                }
            }

            if (isIncoming) {
                // Batch 3: incoming call controls floating dock mein.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceSm)
                        .padding(bottom = TjPremiumTokens.SpaceSm)
                        .tjCallBubbleBar()
                        .padding(vertical = TjPremiumTokens.SpaceSm),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = !actionSubmitted,
                        onClick = {
                            actionSubmitted = true
                            onAccept()
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CallAcceptGreen)
                            .testTag("accept_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = strings.acceptCall,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(
                        enabled = !actionSubmitted,
                        onClick = {
                            actionSubmitted = true
                            onDecline(elapsedSeconds)
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                            .testTag("decline_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = strings.declineCall,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            } else {
                // Batch 3: active call controls floating dock mein —
                // kinaron se hata glass panel, end button andar.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceXs)
                        .padding(bottom = TjPremiumTokens.SpaceSm)
                        .tjCallBubbleBar()
                        .padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceSm)
                ) {
                    if (call.status == "accepted" && (audioState.isBluetoothConnected || audioState.availableRoutes.size > 2)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
                            modifier = Modifier.padding(bottom = TjPremiumTokens.SpaceSm)
                        ) {
                            audioState.availableRoutes.forEach { route ->
                                val selected = route == audioState.activeRoute
                                val chipLabel = if (route == CallAudioRoute.BLUETOOTH && !audioState.bluetoothDeviceName.isNullOrBlank()) {
                                    audioState.bluetoothDeviceName.orEmpty()
                                } else {
                                    route.label
                                }
                                Surface(
                                    color = if (selected) RoyalSapphire else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { audioRouter.selectRoute(route) }
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("audio_route_chip_${route.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm)
                                    ) {
                                        Icon(
                                            imageVector = audioRouteIcon(route),
                                            contentDescription = chipLabel,
                                            tint = if (selected) RoyalSapphireInk else Color.White,
                                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) RoyalSapphireInk else Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallToggleCircle(
                            active = isMuted,
                            icon = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (isMuted) strings.unmuteLabel else strings.muteLabel,
                            testTag = "mute_call_button",
                            onClick = { isMuted = !isMuted }
                        )
                        if (call.callType == "video") {
                            CallToggleCircle(
                                active = !isVideoEnabled && !isScreenSharing,
                                icon = if (isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                label = if (isVideoEnabled) strings.callCameraOn else strings.callCameraOff,
                                testTag = "camera_toggle_button",
                                onClick = {
                                    if (!hasCameraPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                        )
                                    } else if (isScreenSharing) {
                                        isVideoEnabled = true
                                        rtcManager.stopScreenShare()
                                    } else {
                                        isVideoEnabled = !isVideoEnabled
                                    }
                                }
                            )
                            CallToggleCircle(
                                active = !useFrontCamera,
                                enabled = !isScreenSharing,
                                icon = Icons.Filled.Cameraswitch,
                                label = strings.flipLabel,
                                testTag = "flip_camera_button",
                                onClick = {
                                    if (hasCameraPermission && isVideoEnabled && !isScreenSharing) {
                                        rtcManager.switchCamera()
                                    }
                                }
                            )
                        }
                        if (call.status == "accepted") {
                            CallToggleCircle(
                                active = isScreenSharing,
                                enabled = !screenShareStarting,
                                icon = if (isScreenSharing) Icons.AutoMirrored.Filled.StopScreenShare else Icons.AutoMirrored.Filled.ScreenShare,
                                label = if (isScreenSharing) strings.stopLabel else strings.shareScreenLabel,
                                testTag = "screen_share_button",
                                onClick = {
                                    if (isScreenSharing) {
                                        rtcManager.stopScreenShare()
                                    } else {
                                        // Privacy warning first: whole screen (notifications/OTP/other apps) is visible.
                                        showScreenShareWarning = true
                                    }
                                }
                            )
                        }
                        CallToggleCircle(
                            active = audioState.activeRoute == CallAudioRoute.SPEAKER ||
                                audioState.activeRoute == CallAudioRoute.BLUETOOTH ||
                                audioState.activeRoute == CallAudioRoute.WIRED_HEADSET,
                            icon = audioRouteIcon(audioState.activeRoute),
                            label = audioState.activeRoute.label,
                            testTag = "call_audio_route_button",
                            onClick = { audioRouter.cycleRoute() }
                        )
                        // Batch2 layout: End bhi isi row mein — alag
                        // bari row video ki jagah kha rahi thi.
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                enabled = !actionSubmitted,
                                onClick = {
                                    actionSubmitted = true
                                    ScreenShareForegroundService.stop(context)
                                    onEnd(elapsedSeconds)
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(CallDeclineRed)
                                    .testTag("end_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = strings.endCall,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                            Text(
                                text = strings.endCall,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 56.dp, max = 80.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showScreenShareWarning) {
            AlertDialog(
                containerColor = tjSheetColor(TjScreenColours.ScreenShare),
                onDismissRequest = { showScreenShareWarning = false },
                modifier = Modifier.testTag("screen_share_privacy_warning"),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = { Text(strings.screenShareWarningTitle) },
                text = { Text(strings.screenShareWarningBody) },
                confirmButton = {
                    TjGlassButton(
                        tone = TjGlassTone.SKY,
                        compact = true,
                        modifier = Modifier.testTag("screen_share_confirm_button"),
                        onClick = {
                            showScreenShareWarning = false
                            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                            if (mpm != null) {
                                screenShareError = null
                                screenCaptureLauncher.launch(mpm.createScreenCaptureIntent())
                            } else {
                                screenShareError = strings.screenShareUnsupported
                            }
                        }
                    ) { Text(strings.screenShareStartAnyway) }
                },
                dismissButton = {
                    TjGlassButton(
                        tone = TjGlassTone.NEUTRAL,
                        compact = true,
                        modifier = Modifier.testTag("screen_share_cancel_button"),
                        onClick = { showScreenShareWarning = false }
                    ) { Text(strings.cancel) }
                }
            )
        }

        // Local WebRTC Camera PiP placed LAST in Box so it always renders cleanly above backdrops & remote video
        if (showLocalPreview) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    // Batch2 harden: PiP header ke neeche — naam/status
                    // ke upar nahi chadhta.
                    .padding(top = 104.dp, end = TjPremiumTokens.SpaceSm)
                    .size(width = 96.dp, height = 140.dp)
                    .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(2.dp, TjGold, RoundedCornerShape(TjPremiumTokens.RadiusMd))
                    .testTag("local_camera_pip"),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        TextureViewVideoRenderer(ctx).apply {
                            rtcManager.attachLocalRenderer(this)
                        }
                    },
                    onRelease = { renderer ->
                        rtcManager.detachLocalRenderer(renderer)
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (!hasLocalVideo) {
                    CircularProgressIndicator(
                        color = RoyalSapphire,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(TjPremiumTokens.IconLg)
                    )
                }
            }
        }
    }
}

private fun audioRouteIcon(route: CallAudioRoute): androidx.compose.ui.graphics.vector.ImageVector {
    return when (route) {
        CallAudioRoute.BLUETOOTH -> Icons.Filled.BluetoothAudio
        CallAudioRoute.WIRED_HEADSET -> Icons.Filled.HeadsetMic
        CallAudioRoute.EARPIECE -> Icons.Filled.PhoneInTalk
        CallAudioRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
    }
}

@Composable
private fun CallToggleCircle(
    active: Boolean,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    // Batch2: ek hi gol button (gol ke andar gol nahi), label wrap.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(min = 56.dp, max = 80.dp)
    ) {
        TjGlassIconButton(
            enabled = enabled,
            onClick = onClick,
            tone = TjGlassTone.SKY,
            size = 48.dp,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> Color.White.copy(alpha = 0.4f)
                    active -> RoyalSapphireInk
                    else -> Color.White
                }
            )
        }
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = if (enabled) 0.85f else 0.45f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Dedicated Green & Aqua Calls Hub for instant Voice/Video calling and call alert history.
 */
@Composable
fun CallsHubScreen(
    currentUserId: String,
    isOffline: Boolean,
    profiles: List<PublicProfile>,
    acceptedFriendIds: Set<String>,
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onVoiceCall: (PublicProfile) -> Unit,
    onVideoCall: (PublicProfile) -> Unit,
    onAuthorClick: (String) -> Unit,
    showHeader: Boolean = true
) {
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    val otherUsers = remember(profiles, currentUserId, acceptedFriendIds) {
        profiles.filter { it.userId != currentUserId }
            .sortedWith(
                compareByDescending<PublicProfile> { it.userId in acceptedFriendIds }
                    .thenByDescending { it.isReallyOnline() }
                    .thenBy { it.displayName.lowercase() }
            )
    }
    val callAlerts = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data
            ?.filter { it.type == "call" }
            .orEmpty()
    }
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }

    // Batch 4: list creamy lavender (approved Calls set).
    Column(modifier = Modifier.fillMaxSize().then(tjCreamyBackdrop(TjScreenColour.ROYAL_SAPPHIRE))) {
        if (showHeader) EmeraldHeaderBar(
            title = strings.tabCalls,
            subtitle = strings.callsHubSubtitle,
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.CALLS,
            colour = TjScreenColour.ROYAL_SAPPHIRE,
            actions = {
                OnlineSyncPill(isOffline = isOffline)
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(TjPremiumTokens.SpaceSm),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            // Batch2 distill: stat band hata — counts section
            // headers mein hain, list ko full jagah.
            if (callAlerts.isNotEmpty()) {
                item {
                    TjSectionHeader(
                        title = strings.recentCallActivity,
                        accent = RoyalSapphireDeep,
                        count = callAlerts.size
                    )
                }
                itemsIndexed(
                    callAlerts,
                    key = { _, notif -> "call_alert_${notif.id.ifBlank { "c" }}" }
                ) { _, alert ->
                    val partner = profileById[alert.targetId]
                    // Recent call activity: aqua bubbles (approved).
                    TjGlassBubbleCard(colour = TjScreenColour.ROYAL_SAPPHIRE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(RoyalSapphireSoft, RoyalSapphire, RoyalSapphireDeep)))
                                    .border(1.2.dp, TjGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneInTalk,
                                    contentDescription = alert.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                                )
                            }
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alert.title.ifBlank { strings.callAlert },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${alert.body} • ${formatRelativeTime(alert.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (partner != null) {
                                TjGlassIconButton(onClick = {
                                    onVoiceCall(partner)
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = strings.callBack,
                                        tint = RoyalSapphireDeep
                                    )
                                }
                                TjGlassIconButton(onClick = {
                                    onVideoCall(partner)
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = strings.videoCallBack,
                                        tint = RoyalSapphireDeep
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                TjSectionHeader(
                    title = strings.quickDial,
                    accent = RoyalSapphireDeep,
                    count = otherUsers.size
                )
            }

            if (otherUsers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Call,
                        title = strings.noContactsCall,
                        description = strings.noContactsCallDesc,
                        accentColor = RoyalSapphireDeep
                    )
                }
            } else {
                itemsIndexed(
                    otherUsers,
                    key = { _, user -> "call_contact_${user.userId.ifBlank { "u" }}" }
                ) { _, user ->
                    val isFriend = user.userId in acceptedFriendIds
                    TjGlassBubbleCard(
                        colour = TjScreenColour.ROYAL_SAPPHIRE,
                        onClick = { onAuthorClick(user.userId) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                displayName = user.displayName,
                                avatarUrl = user.avatarUrl,
                                avatarBase64 = user.avatarBase64,
                                size = TjPremiumTokens.AvatarMd,
                                isOnline = user.isReallyOnline(),
                                showVerifiedBadge = user.verifiedBadge
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = buildString {
                                        append(if (user.isReallyOnline()) strings.online else strings.offlineQueued.substringBefore(" •"))
                                        if (isFriend) append(" • Friend")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (user.isReallyOnline()) RoyalSapphireDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TjGlassIconButton(
                                onClick = { onVoiceCall(user) },
                                tone = TjGlassTone.SKY,
                                modifier = Modifier.testTag("calls_hub_voice_${user.userId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = "${strings.voiceCall} ${user.displayName}",
                                    tint = RoyalSapphireDeep
                                )
                            }
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
                            TjGlassIconButton(
                                onClick = { onVideoCall(user) },
                                tone = TjGlassTone.SKY,
                                modifier = Modifier.testTag("calls_hub_video_${user.userId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "${strings.videoCall} ${user.displayName}",
                                    tint = RoyalSapphireDeep
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

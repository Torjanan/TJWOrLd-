package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.ToneGenerator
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.call.CallMediaPhase
import com.example.call.CallMediaStatus
import com.example.call.IceResolution
import com.example.call.TextureViewVideoRenderer
import com.example.call.TurnCredentialProvider
import com.example.call.WebRtcCallManager
import com.example.core.AudioNotePlayer
import com.example.data.model.CallSession
import com.example.data.model.IceCandidateDoc
import com.example.data.model.PublicProfile
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CallAcceptGreen
import com.example.ui.theme.CallDeclineRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import kotlinx.coroutines.delay

/**
 * Full-screen incoming and active Voice / Video Call overlay with Firestore SDP/ICE signaling,
 * authenticated TURN + STUN ICE configuration, TextureView WebRTC video rendering, and live media.
 */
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
    val isCaller = call.callerId == currentUserId
    val isIncoming = call.calleeId == currentUserId && call.status == "ringing"
    val partnerName = if (isCaller) call.calleeName else call.callerName

    var isMuted by remember(call.id) { mutableStateOf(false) }
    var isSpeakerOn by remember(call.id) { mutableStateOf(call.callType == "video") }
    var isVideoEnabled by remember(call.id) { mutableStateOf(call.callType == "video") }
    var useFrontCamera by remember(call.id) { mutableStateOf(true) }
    var elapsedSeconds by remember(call.id) { mutableIntStateOf(0) }
    var hasRemoteVideo by remember(call.id) { mutableStateOf(false) }
    var hasLocalVideo by remember(call.id) { mutableStateOf(false) }
    var localCameraSlow by remember(call.id) { mutableStateOf(false) }
    var actionSubmitted by remember(call.id, call.status) { mutableStateOf(false) }
    var iceResolution by remember(call.id) { mutableStateOf<IceResolution?>(null) }
    var mediaStatus by remember(call.id) {
        mutableStateOf(CallMediaStatus(relayOnlyMode = relayOnlyMode))
    }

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
    var permissionsResolved by remember(call.id) {
        mutableStateOf(
            hasAudioPermission && (call.callType != "video" || hasCameraPermission)
        )
    }
    var permissionPromptLaunched by remember(call.id) { mutableStateOf(false) }

    // Keep system back from navigating NavHost behind the full-screen call overlay
    BackHandler(enabled = true) {
        // Users finish/decline active calls explicitly via the call controls.
    }

    val latestOnSendOffer by rememberUpdatedState(onSendOffer)
    val latestOnSendAnswer by rememberUpdatedState(onSendAnswer)
    val latestOnSendIceCandidate by rememberUpdatedState(onSendIceCandidate)
    val latestOnMissed by rememberUpdatedState(onMissed)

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
            onCameraFacingChanged = { isFront -> useFrontCamera = isFront }
        )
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
        permissionsResolved = true
    }

    // Request mic/camera immediately for caller, or after callee taps Accept (never interrupt incoming ringing)
    LaunchedEffect(call.id, call.callType, isCaller, call.status) {
        if (!permissionsResolved && !permissionPromptLaunched && (isCaller || call.status == "accepted")) {
            permissionPromptLaunched = true
            val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (call.callType == "video") {
                perms.add(Manifest.permission.CAMERA)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    // Fetch authenticated ephemeral TURN credentials + STUN servers before WebRTC start
    LaunchedEffect(call.id) {
        iceResolution = TurnCredentialProvider.resolveIceServers()
    }

    // Stop any playing voice note and manage Android AudioManager routing + WebRTC teardown
    DisposableEffect(call.id) {
        AudioNotePlayer.stop()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val previousMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        @Suppress("DEPRECATION")
        val previousSpeaker = audioManager?.isSpeakerphoneOn ?: false
        val previousMute = audioManager?.isMicrophoneMute ?: false

        onDispose {
            rtcManager.dispose()
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    audioManager?.clearCommunicationDevice()
                }
                audioManager?.isMicrophoneMute = previousMute
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = previousSpeaker
                audioManager?.mode = previousMode
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(call.id, call.status, isMuted, isSpeakerOn, mediaStatus.phase) {
        rtcManager.setMuted(isMuted)
        if (call.status == "accepted") {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            applyCallAudioRouting(audioManager = audioManager, isSpeakerOn = isSpeakerOn, isMuted = isMuted)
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

    val showRemoteVideo = call.callType == "video" && call.status == "accepted" && hasRemoteVideo
    val showLocalPreview = call.callType == "video" && isVideoEnabled && hasCameraPermission &&
        (isCaller || call.status == "accepted")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep)
    ) {
        // Remote WebRTC Video Stream (TextureView renders inside Compose hierarchy without SurfaceView occlusion)
        if (call.callType == "video" && call.status == "accepted") {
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
                        Brush.verticalGradient(listOf(EmeraldDeep, EmeraldDark, Color(0xFF03140A)))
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = if (showRemoteVideo) 16.dp else 36.dp)
            ) {
                Text(
                    text = when {
                        mediaStatus.phase == CallMediaPhase.FAILED -> "Connection Failed"
                        isIncoming && call.callType == "video" -> "Incoming Video Call"
                        isIncoming -> "Incoming Voice Call"
                        call.status == "ringing" -> "Calling..."
                        mediaStatus.phase == CallMediaPhase.RECONNECTING -> "Reconnecting media..."
                        mediaStatus.phase != CallMediaPhase.CONNECTED -> "Connecting media..."
                        else -> "Connected • %02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (mediaStatus.phase == CallMediaPhase.FAILED) Color(0xFFFF8A80) else EmeraldNeon
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = partnerName,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                val badgeText = when {
                    relayOnlyMode -> "TURN Relay-Only Mode"
                    mediaStatus.hasTurnServer -> "STUN + Authenticated TURN"
                    iceResolution != null -> iceResolution!!.statusNote
                    else -> "Resolving network..."
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (call.status == "accepted" && mediaStatus.phase != CallMediaPhase.CONNECTED && mediaStatus.errorMessage == null) {
                    val diagText = when {
                        !hasAudioPermission -> "Waiting for Microphone permission..."
                        !isCaller && call.offerSdp.isBlank() -> "Waiting for caller offer SDP..."
                        isCaller && call.answerSdp.isBlank() -> "Waiting for answer SDP..."
                        else -> "ICE candidates: ${remoteIceCandidates.size} • ${if (mediaStatus.hasTurnServer) "TURN active" else "P2P STUN"}"
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldNeon,
                            contentColor = EmeraldDeep
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("grant_camera_permission_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable Camera", style = MaterialTheme.typography.labelMedium)
                    }
                } else if (localCameraSlow && !hasLocalVideo) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            localCameraSlow = false
                            rtcManager.retryLocalCameraCapture()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("retry_camera_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Camera", style = MaterialTheme.typography.labelMedium)
                    }
                }

                mediaStatus.errorMessage?.let { errMsg ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Connection error",
                                    tint = Color(0xFFFFB4AB),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = errMsg,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (!hasAudioPermission || (call.callType == "video" && !hasCameraPermission)) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                                        if (call.callType == "video") {
                                            perms.add(Manifest.permission.CAMERA)
                                        }
                                        permissionLauncher.launch(perms.toTypedArray())
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = EmeraldDeep),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("grant_call_permission_button")
                                ) {
                                    Text("Grant Permission", style = MaterialTheme.typography.labelMedium)
                                }
                            } else if (call.status == "accepted") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { rtcManager.triggerManualReconnect() },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = EmeraldDeep),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("retry_call_connection_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Connection", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (!showRemoteVideo) {
                    Spacer(modifier = Modifier.height(28.dp))
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .scale(if (call.status == "ringing") pulse else 1f)
                            .border(3.dp, EmeraldNeon.copy(alpha = 0.7f), CircleShape)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            displayName = partnerName,
                            avatarUrl = partnerProfile?.avatarUrl.orEmpty(),
                            avatarBase64 = partnerProfile?.avatarBase64.orEmpty(),
                            size = 116.dp
                        )
                    }
                }
            }

            if (isIncoming) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        enabled = !actionSubmitted,
                        onClick = {
                            actionSubmitted = true
                            onAccept()
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CallAcceptGreen)
                            .testTag("accept_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Accept call",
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
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                            .testTag("decline_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = "Decline call",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 28.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallToggleCircle(
                            active = isMuted,
                            icon = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (isMuted) "Unmute" else "Mute",
                            onClick = { isMuted = !isMuted }
                        )
                        if (call.callType == "video") {
                            CallToggleCircle(
                                active = !isVideoEnabled,
                                icon = if (isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                label = if (isVideoEnabled) "Camera" else "Cam Off",
                                onClick = {
                                    if (!hasCameraPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                        )
                                    } else {
                                        isVideoEnabled = !isVideoEnabled
                                    }
                                }
                            )
                            CallToggleCircle(
                                active = !useFrontCamera,
                                icon = Icons.Filled.Cameraswitch,
                                label = "Flip",
                                onClick = {
                                    if (hasCameraPermission && isVideoEnabled) {
                                        rtcManager.switchCamera()
                                    }
                                }
                            )
                        }
                        CallToggleCircle(
                            active = isSpeakerOn,
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Speaker",
                            onClick = { isSpeakerOn = !isSpeakerOn }
                        )
                    }
                    Spacer(modifier = Modifier.height(26.dp))
                    IconButton(
                        enabled = !actionSubmitted,
                        onClick = {
                            actionSubmitted = true
                            onEnd(elapsedSeconds)
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CallDeclineRed)
                            .testTag("end_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = "End call",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        // Local WebRTC Camera PiP placed LAST in Box so it always renders cleanly above backdrops & remote video
        if (showLocalPreview) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(width = 114.dp, height = 166.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(2.dp, EmeraldNeon, RoundedCornerShape(16.dp))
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
                        color = EmeraldNeon,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

private fun applyCallAudioRouting(
    audioManager: AudioManager?,
    isSpeakerOn: Boolean,
    isMuted: Boolean
) {
    if (audioManager == null) return
    try {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isMicrophoneMute = isMuted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val devices = audioManager.availableCommunicationDevices
            val targetDevice = if (isSpeakerOn) {
                devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            } else {
                devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                }
            }
            if (targetDevice != null) {
                audioManager.setCommunicationDevice(targetDevice)
            }
        }
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = isSpeakerOn
    } catch (_: Exception) {
    }
}

@Composable
private fun CallToggleCircle(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
            shape = CircleShape,
            modifier = Modifier.size(56.dp)
        ) {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) EmeraldDeep else Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

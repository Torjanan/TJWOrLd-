package com.torjanan.tjchatt.call

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.torjanan.tjchatt.data.model.IceCandidateDoc
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraEnumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.AudioDeviceModule
import org.webrtc.audio.JavaAudioDeviceModule
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class CallMediaPhase {
    INITIALIZING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    FAILED
}

data class CallMediaStatus(
    val phase: CallMediaPhase = CallMediaPhase.INITIALIZING,
    val hasTurnServer: Boolean = false,
    val relayOnlyMode: Boolean = false,
    val transportNote: String = "",
    val errorMessage: String? = null
)

/**
 * Manages full-duplex two-way WebRTC audio & video streaming with:
 * - Main-thread TextureViewVideoRenderer init/bind/release lifecycle (never occluded in Compose)
 * - Guarded EGL initialization & native Throwable safety
 * - Unified Plan video transceiver guarantee (SEND_RECV / RECV_ONLY) & safe track-to-sink binding
 * - STUN + authenticated time-limited TURN ICE server support & Relay-Only test mode
 * - ICE connection monitoring & automatic ICE-restart reconnection
 */
class WebRtcCallManager(
    context: Context,
    private val isVideoCall: Boolean,
    private val isCaller: Boolean,
    private val relayOnlyMode: Boolean,
    private val onLocalOffer: (String) -> Unit,
    private val onLocalAnswer: (String) -> Unit,
    private val onLocalIceCandidate: (sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
    private val onMediaStatusChanged: (CallMediaStatus) -> Unit,
    private val onRemoteVideoAvailable: (Boolean) -> Unit,
    private val onLocalVideoAvailable: (Boolean) -> Unit = {},
    private val onCameraFacingChanged: (Boolean) -> Unit = {},
    private val onScreenShareChanged: (Boolean) -> Unit = {},
    private val onRemoteScreenShareChanged: (Boolean) -> Unit = {},
    private val onScreenShareError: (String) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val eglBase: EglBase? by lazy {
        try {
            EglBase.create()
        } catch (t: Throwable) {
            Log.e(TAG, "EglBase.create failed", t)
            null
        }
    }

    private var audioDeviceModule: AudioDeviceModule? = null
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null

    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var cameraCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var screenCapturer: ScreenCapturerAndroid? = null
    private var screenSurfaceTextureHelper: SurfaceTextureHelper? = null
    private var screenVideoSource: VideoSource? = null
    private var localScreenTrack: VideoTrack? = null
    private var controlDataChannel: DataChannel? = null
    private var latestControlMessage: String? = null

    // All renderer & sink references below are accessed strictly on the Main Thread
    private var localRenderer: TextureViewVideoRenderer? = null
    private var remoteRenderer: TextureViewVideoRenderer? = null
    private val initializedRenderers: MutableSet<TextureViewVideoRenderer> =
        Collections.newSetFromMap(IdentityHashMap())
    private var activeLocalSink: TextureViewVideoRenderer? = null
    private var activeLocalSinkTrack: VideoTrack? = null
    private var activeRemoteSink: TextureViewVideoRenderer? = null
    private var activeRemoteSinkTrack: VideoTrack? = null
    private var mainThreadLocalTrack: VideoTrack? = null
    private var mainThreadRemoteTrack: VideoTrack? = null
    private var mainThreadLocalScreenMode = false
    private var mainThreadRemoteScreenMode = false

    private var isFrontCamera = true
    private var isScreenSharing = false
    private var isCameraEnabledDesired = isVideoCall
    private var started = false
    @Volatile
    private var disposed = false
    private var offerStarted = false
    private var negotiationInProgress = false
    private var renegotiationPending = false
    private var mediaConfigVersion = 0L
    private var lastOfferedMediaVersion = -1L
    private var lastAppliedOfferSdp: String? = null
    private var lastAppliedAnswerSdp: String? = null
    private var remoteDescriptionSet = false
    private var hasTurnConfigured = false
    private var transportNote = ""
    private var reconnectAttempts = 0
    // Remote renegotiate flood lock: only touched on the WebRTC
    // executor, so a flooding peer cannot race the counters.
    private var lastRemoteRenegotiateAcceptedAtMs = 0L
    private var remoteRestartCount = 0
    private var disconnectMonitorRunnable: Runnable? = null
    private var connectingWatchdogRunnable: Runnable? = null

    private val seenCandidateIds = mutableSetOf<String>()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()

    private fun runOnWebRtc(block: () -> Unit) {
        if (disposed || executor.isShutdown) return
        try {
            executor.execute {
                if (!disposed) {
                    try {
                        block()
                    } catch (t: Throwable) {
                        Log.w(TAG, "WebRTC operation error: ${t.message}", t)
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun postMain(block: () -> Unit) {
        if (disposed) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            try {
                if (!disposed) block()
            } catch (t: Throwable) {
                Log.w(TAG, "Main thread call error: ${t.message}", t)
            }
        } else {
            mainHandler.post {
                try {
                    if (!disposed) block()
                } catch (t: Throwable) {
                    Log.w(TAG, "Main thread call error: ${t.message}", t)
                }
            }
        }
    }

    private fun publishStatus(phase: CallMediaPhase, errorMessage: String? = null) {
        val status = CallMediaStatus(
            phase = phase,
            hasTurnServer = hasTurnConfigured,
            relayOnlyMode = relayOnlyMode,
            transportNote = transportNote,
            errorMessage = errorMessage
        )
        postMain { onMediaStatusChanged(status) }
    }

    fun start(
        iceResolution: IceResolution,
        hasAudioPermission: Boolean,
        hasCameraPermission: Boolean
    ) {
        runOnWebRtc {
            if (started || disposed) return@runOnWebRtc
            hasTurnConfigured = iceResolution.hasTurn
            transportNote = iceResolution.statusNote
            Log.d(
                TAG,
                "start() isVideoCall=$isVideoCall isCaller=$isCaller relayOnly=$relayOnlyMode " +
                    "audioPerm=$hasAudioPermission camPerm=$hasCameraPermission " +
                    "iceServers=${iceResolution.iceServers.size} hasTurn=$hasTurnConfigured"
            )

            if (relayOnlyMode && !iceResolution.hasTurn) {
                publishStatus(
                    CallMediaPhase.FAILED,
                    "TURN Relay-Only Test failed: No TURN server is configured. " +
                        "Deploy backend/turn-token-service and set TURN_CREDENTIALS_ENDPOINT first."
                )
                return@runOnWebRtc
            }

            if (!hasAudioPermission) {
                publishStatus(
                    CallMediaPhase.FAILED,
                    "Microphone permission is required for live voice/video calls."
                )
                return@runOnWebRtc
            }

            try {
                started = true
                publishStatus(CallMediaPhase.CONNECTING)

                ensureFactoryInitialized(appContext)

                val adm = JavaAudioDeviceModule.builder(appContext)
                    .setUseHardwareAcousticEchoCanceler(true)
                    .setUseHardwareNoiseSuppressor(true)
                    .createAudioDeviceModule()
                audioDeviceModule = adm

                val factoryBuilder = PeerConnectionFactory.builder()
                    .setAudioDeviceModule(adm)
                val eglCtx = eglBase?.eglBaseContext
                if (eglCtx != null) {
                    factoryBuilder
                        .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglCtx, true, true))
                        .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglCtx))
                } else {
                    Log.w(TAG, "EglBase context is null; hardware video codecs/rendering unavailable")
                }
                val factory = factoryBuilder.createPeerConnectionFactory()
                peerConnectionFactory = factory

                val rtcConfig = PeerConnection.RTCConfiguration(iceResolution.iceServers).apply {
                    sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                    continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
                    bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
                    rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
                    tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
                    iceCandidatePoolSize = 2
                    iceTransportsType = if (relayOnlyMode) {
                        PeerConnection.IceTransportsType.RELAY
                    } else {
                        PeerConnection.IceTransportsType.ALL
                    }
                }

                val pc = factory.createPeerConnection(rtcConfig, createPeerObserver())
                peerConnection = pc
                if (pc == null) {
                    Log.e(TAG, "Failed to create PeerConnection")
                    publishStatus(CallMediaPhase.FAILED, "Could not initialize WebRTC media engine.")
                    return@runOnWebRtc
                }

                val aSource = factory.createAudioSource(MediaConstraints())
                val aTrack = factory.createAudioTrack("tj_audio_track", aSource).apply {
                    setEnabled(true)
                }
                audioSource = aSource
                localAudioTrack = aTrack
                pc.addTrack(aTrack, listOf("tj_media_stream"))

                if (isCaller) {
                    try {
                        val dc = pc.createDataChannel("tj_control", DataChannel.Init())
                        attachControlDataChannel(dc)
                    } catch (t: Throwable) {
                        Log.w(TAG, "createDataChannel(tj_control) failed: ${t.message}")
                    }
                }

                if (isVideoCall) {
                    if (hasCameraPermission && eglCtx != null) {
                        val captured = startLocalVideoCapture(factory, pc, eglCtx)
                        if (!captured) {
                            Log.w(TAG, "Initial camera capture failed; keeping RECV_ONLY video transceiver and retry capability")
                        }
                    } else {
                        Log.w(
                            TAG,
                            "Local video capture skipped on start (camPerm=$hasCameraPermission eglCtx=${eglCtx != null}); ensuring video transceiver"
                        )
                    }
                }
                ensureVideoTransceiverConfigured(pc)
            } catch (t: Throwable) {
                Log.e(TAG, "WebRTC start failed", t)
                publishStatus(
                    CallMediaPhase.FAILED,
                    "Call media initialization failed on this device: ${t.localizedMessage ?: t.javaClass.simpleName}"
                )
            }
        }
    }

    /**
     * If Camera permission is granted mid-call (or retrying after a transient capture failure),
     * spin up local camera capture, attach it to the video transceiver, and trigger safe
     * SDP renegotiation when permitted.
     */
    fun enableLocalVideoIfPermitted(hasCameraPermission: Boolean) {
        if (!isVideoCall || !hasCameraPermission) return
        runOnWebRtc {
            if (!started || disposed || localVideoTrack != null || isScreenSharing) return@runOnWebRtc
            val factory = peerConnectionFactory ?: return@runOnWebRtc
            val pc = peerConnection ?: return@runOnWebRtc
            val eglCtx = eglBase?.eglBaseContext ?: return@runOnWebRtc
            Log.d(TAG, "enableLocalVideoIfPermitted() starting camera capture")
            val captured = startLocalVideoCapture(factory, pc, eglCtx)
            if (!captured) {
                Log.w(TAG, "enableLocalVideoIfPermitted() capture failed; camera remains retryable")
                ensureVideoTransceiverConfigured(pc)
                return@runOnWebRtc
            }
            ensureVideoTransceiverConfigured(pc)
            if (isCaller) {
                requestRenegotiation("enableLocalVideoIfPermitted")
            } else {
                sendControlMessage(CONTROL_RENEGOTIATE_REQUEST)
            }
        }
    }

    /**
     * Retries camera initialization during an active video call if a previous capture attempt failed.
     */
    fun retryLocalCameraCapture() {
        enableLocalVideoIfPermitted(hasCameraPermission = true)
    }

    private fun startLocalVideoCapture(
        factory: PeerConnectionFactory,
        pc: PeerConnection,
        eglCtx: EglBase.Context
    ): Boolean {
        val enumerators = buildList<Pair<String, CameraEnumerator>> {
            if (Camera2Enumerator.isSupported(appContext)) {
                add("Camera2" to Camera2Enumerator(appContext))
            }
            add("Camera1" to Camera1Enumerator(false))
        }

        for ((enumName, enumerator) in enumerators) {
            val devices = try {
                enumerator.deviceNames.toList()
            } catch (t: Throwable) {
                Log.w(TAG, "$enumName deviceNames failed: ${t.message}")
                emptyList()
            }
            if (devices.isEmpty()) {
                Log.w(TAG, "$enumName found 0 camera devices")
                continue
            }

            // Try front-facing cameras first, then back/external cameras
            val orderedDevices = devices.sortedByDescending { name ->
                try {
                    enumerator.isFrontFacing(name)
                } catch (_: Throwable) {
                    false
                }
            }

            for (deviceName in orderedDevices) {
                cleanupLocalCameraCaptureResources()
                try {
                    val frontFacing = try {
                        enumerator.isFrontFacing(deviceName)
                    } catch (_: Throwable) {
                        false
                    }
                    val capturer = enumerator.createCapturer(deviceName, null)
                    if (capturer == null) {
                        Log.w(TAG, "$enumName createCapturer returned null for device=$deviceName")
                        continue
                    }
                    cameraCapturer = capturer

                    val textureHelper = SurfaceTextureHelper.create("TjCaptureThread", eglCtx)
                    surfaceTextureHelper = textureHelper

                    val vSource = factory.createVideoSource(capturer.isScreencast)
                    videoSource = vSource
                    capturer.initialize(textureHelper, appContext, vSource.capturerObserver)

                    val captureStarted = startCaptureWithFallback(enumerator, deviceName, capturer)
                    if (!captureStarted) {
                        Log.w(
                            TAG,
                            "$enumName startCapture failed for all candidate formats on device=$deviceName"
                        )
                        cleanupLocalCameraCaptureResources()
                        continue
                    }

                    isFrontCamera = frontFacing
                    Log.d(
                        TAG,
                        "Camera capture initialized via $enumName device=$deviceName front=$isFrontCamera"
                    )

                    val vTrack = factory.createVideoTrack("tj_video_track", vSource).apply {
                        setEnabled(isCameraEnabledDesired)
                    }
                    localVideoTrack = vTrack

                    if (!isScreenSharing) {
                        val existingVideoTransceiver = pc.transceivers.firstOrNull {
                            it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
                        }
                        if (existingVideoTransceiver != null) {
                            if (existingVideoTransceiver.sender.track() == null) {
                                existingVideoTransceiver.sender.setTrack(vTrack, false)
                            }
                            existingVideoTransceiver.direction = RtpTransceiver.RtpTransceiverDirection.SEND_RECV
                            mediaConfigVersion++
                            Log.d(TAG, "Attached localVideoTrack to existing video transceiver mid=${existingVideoTransceiver.mid}")
                        } else {
                            pc.addTrack(vTrack, listOf("tj_media_stream"))
                            mediaConfigVersion++
                            Log.d(TAG, "Added localVideoTrack via pc.addTrack")
                        }

                        postMain {
                            onCameraFacingChanged(frontFacing)
                            mainThreadLocalScreenMode = false
                            mainThreadLocalTrack = vTrack
                            bindLocalRendererOnMain()
                        }
                    }
                    return true
                } catch (t: Throwable) {
                    Log.w(TAG, "$enumName capture failed on device=$deviceName: ${t.message}", t)
                    cleanupLocalCameraCaptureResources()
                }
            }
        }
        return false
    }

    private fun cleanupLocalCameraCaptureResources() {
        try {
            cameraCapturer?.stopCapture()
        } catch (_: Throwable) {
        }
        try {
            cameraCapturer?.dispose()
        } catch (_: Throwable) {
        }
        cameraCapturer = null
        try {
            surfaceTextureHelper?.dispose()
        } catch (_: Throwable) {
        }
        surfaceTextureHelper = null
        try {
            videoSource?.dispose()
        } catch (_: Throwable) {
        }
        videoSource = null
    }

    private fun startCaptureWithFallback(
        enumerator: CameraEnumerator,
        deviceName: String,
        capturer: CameraVideoCapturer
    ): Boolean {
        val supportedSpecs = try {
            enumerator.getSupportedFormats(deviceName).orEmpty().map { fmt ->
                CaptureFormatSpec(
                    width = fmt.width,
                    height = fmt.height,
                    maxFps = (fmt.framerate.max / 1000).coerceIn(10, 30)
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
        val candidates = selectPreferredCaptureFormats(supportedSpecs)
        for ((w, h, fps) in candidates) {
            try {
                capturer.startCapture(w, h, fps)
                Log.d(TAG, "Camera startCapture succeeded at ${w}x${h}@${fps}fps")
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "Camera startCapture failed at ${w}x${h}@${fps}fps: ${e.message}")
            }
        }
        return false
    }

    /**
     * Guarantees Unified Plan SDP negotiation includes a bidirectional video transceiver
     * in both video calls (camera/screen) and voice calls (screen sharing on demand).
     */
    private fun ensureVideoTransceiverConfigured(pc: PeerConnection) {
        val activeSendTrack = localScreenTrack ?: localVideoTrack
        val desiredDirection = if (isVideoCall) {
            desiredVideoTransceiverDirection(
                isVideoCall = true,
                hasLocalVideoTrack = activeSendTrack != null
            )
        } else {
            RtpTransceiver.RtpTransceiverDirection.SEND_RECV
        }
        val videoTransceivers = pc.transceivers.filter {
            it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
        }
        if (videoTransceivers.isEmpty()) {
            try {
                val init = RtpTransceiver.RtpTransceiverInit(desiredDirection, listOf("tj_media_stream"))
                val added = pc.addTransceiver(MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO, init)
                mediaConfigVersion++
                Log.d(TAG, "Added video transceiver direction=$desiredDirection mid=${added?.mid}")
            } catch (t: Throwable) {
                Log.w(TAG, "addTransceiver(VIDEO) failed: ${t.message}", t)
            }
        } else {
            videoTransceivers.forEach { transceiver ->
                try {
                    if (activeSendTrack != null && transceiver.sender.track() == null) {
                        transceiver.sender.setTrack(activeSendTrack, false)
                        mediaConfigVersion++
                    }
                    if (transceiver.direction != desiredDirection) {
                        transceiver.direction = desiredDirection
                        mediaConfigVersion++
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed updating video transceiver direction: ${t.message}")
                }
            }
        }
        logTransceiversState("ensureVideoTransceiverConfigured", pc)
    }

    private fun logTransceiversState(contextLabel: String, pc: PeerConnection) {
        try {
            val summary = pc.transceivers.joinToString(" | ") { t ->
                val rxTrack = t.receiver?.track()
                val txTrack = t.sender?.track()
                "mid=${t.mid},type=${t.mediaType},dir=${t.direction},cur=${t.currentDirection}," +
                    "tx=${txTrack?.id()}(${txTrack?.enabled()}),rx=${rxTrack?.id()}(${rxTrack?.enabled()})"
            }
            Log.d(TAG, "[$contextLabel] transceivers(${pc.transceivers.size}): $summary")
        } catch (t: Throwable) {
            Log.w(TAG, "[$contextLabel] transceiver log error: ${t.message}")
        }
    }

    private fun syncRemoteVideoTrackFromTransceivers(contextLabel: String, pc: PeerConnection) {
        logTransceiversState(contextLabel, pc)
        val videoRxTrack = pc.transceivers
            .asSequence()
            .filter { it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO }
            .mapNotNull { it.receiver?.track() as? VideoTrack }
            .firstOrNull()
        if (videoRxTrack != null) {
            handleRemoteTrackReceived(videoRxTrack, source = "transceiver_sync:$contextLabel")
        } else if (isVideoCall) {
            Log.w(TAG, "[$contextLabel] No remote VideoTrack found on transceivers yet")
        }
    }

    private fun handleRemoteTrackReceived(track: MediaStreamTrack, source: String) {
        when (track) {
            is AudioTrack -> {
                track.setEnabled(true)
                Log.d(TAG, "Remote AudioTrack received ($source): id=${track.id()} enabled=${track.enabled()}")
            }
            is VideoTrack -> {
                track.setEnabled(true)
                remoteVideoTrack = track
                Log.d(
                    TAG,
                    "Remote VideoTrack received ($source): id=${track.id()} state=${track.state()} enabled=${track.enabled()}"
                )
                postMain {
                    mainThreadRemoteTrack = track
                    bindRemoteRendererOnMain()
                }
            }
        }
    }

    fun attachLocalRenderer(renderer: TextureViewVideoRenderer) {
        postMain {
            if (disposed) return@postMain
            val eglCtx = eglBase?.eglBaseContext
            if (eglCtx == null) {
                Log.e(TAG, "attachLocalRenderer aborted: eglCtx is null")
                return@postMain
            }
            val previous = localRenderer
            if (previous != null && previous !== renderer) {
                releaseRendererOnMain(previous)
            }
            localRenderer = renderer
            if (renderer !in initializedRenderers) {
                try {
                    renderer.init(eglCtx, object : RendererCommon.RendererEvents {
                        override fun onFirstFrameRendered() {
                            Log.d(TAG, "Local TextureViewVideoRenderer first frame rendered")
                            postMain { onLocalVideoAvailable(true) }
                        }

                        override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) {
                            Log.d(TAG, "Local video resolution: ${videoWidth}x${videoHeight} rot=$rotation")
                        }
                    })
                    renderer.setScalingType(
                        if (mainThreadLocalScreenMode) {
                            RendererCommon.ScalingType.SCALE_ASPECT_FIT
                        } else {
                            RendererCommon.ScalingType.SCALE_ASPECT_FILL
                        }
                    )
                    renderer.setMirror(!mainThreadLocalScreenMode && isFrontCamera)
                    initializedRenderers.add(renderer)
                    Log.d(TAG, "Local TextureViewVideoRenderer initialized")
                } catch (t: Throwable) {
                    Log.w(TAG, "attachLocalRenderer init failed: ${t.message}", t)
                    return@postMain
                }
            }
            bindLocalRendererOnMain()
        }
    }

    fun detachLocalRenderer(renderer: TextureViewVideoRenderer) {
        postMain {
            if (localRenderer === renderer) {
                localRenderer = null
            }
            releaseRendererOnMain(renderer)
        }
    }

    fun attachRemoteRenderer(renderer: TextureViewVideoRenderer) {
        postMain {
            if (disposed) return@postMain
            val eglCtx = eglBase?.eglBaseContext
            if (eglCtx == null) {
                Log.e(TAG, "attachRemoteRenderer aborted: eglCtx is null")
                return@postMain
            }
            val previous = remoteRenderer
            if (previous != null && previous !== renderer) {
                releaseRendererOnMain(previous)
            }
            remoteRenderer = renderer
            if (renderer !in initializedRenderers) {
                try {
                    renderer.init(eglCtx, object : RendererCommon.RendererEvents {
                        override fun onFirstFrameRendered() {
                            Log.d(TAG, "Remote TextureViewVideoRenderer FIRST FRAME rendered!")
                            postMain { onRemoteVideoAvailable(true) }
                        }

                        override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) {
                            Log.d(TAG, "Remote video resolution: ${videoWidth}x${videoHeight} rot=$rotation")
                        }
                    })
                    renderer.setScalingType(
                        if (mainThreadRemoteScreenMode) {
                            RendererCommon.ScalingType.SCALE_ASPECT_FIT
                        } else {
                            RendererCommon.ScalingType.SCALE_ASPECT_FILL
                        }
                    )
                    renderer.setMirror(false)
                    initializedRenderers.add(renderer)
                    Log.d(TAG, "Remote TextureViewVideoRenderer initialized")
                } catch (t: Throwable) {
                    Log.w(TAG, "attachRemoteRenderer init failed: ${t.message}", t)
                    return@postMain
                }
            }
            bindRemoteRendererOnMain()
        }
    }

    fun detachRemoteRenderer(renderer: TextureViewVideoRenderer) {
        postMain {
            if (remoteRenderer === renderer) {
                remoteRenderer = null
            }
            releaseRendererOnMain(renderer)
        }
    }

    /** Must run on Main Thread only. Never sets activeLocalSink unless addSink actually succeeded on a non-null track. */
    private fun bindLocalRendererOnMain(forceRebind: Boolean = false) {
        if (disposed) return
        val renderer = localRenderer ?: return
        val track = mainThreadLocalTrack ?: return
        if (renderer !in initializedRenderers) return
        if (!forceRebind && !shouldBindSink(activeLocalSink, activeLocalSinkTrack, renderer, track)) {
            renderer.setScalingType(
                if (mainThreadLocalScreenMode) {
                    RendererCommon.ScalingType.SCALE_ASPECT_FIT
                } else {
                    RendererCommon.ScalingType.SCALE_ASPECT_FILL
                }
            )
            renderer.setMirror(!mainThreadLocalScreenMode && isFrontCamera)
            return
        }

        try {
            activeLocalSink?.let { oldSink ->
                activeLocalSinkTrack?.removeSink(oldSink)
            }
        } catch (_: Throwable) {
        }
        try {
            renderer.setScalingType(
                if (mainThreadLocalScreenMode) {
                    RendererCommon.ScalingType.SCALE_ASPECT_FIT
                } else {
                    RendererCommon.ScalingType.SCALE_ASPECT_FILL
                }
            )
            renderer.setMirror(!mainThreadLocalScreenMode && isFrontCamera)
            track.addSink(renderer)
            activeLocalSink = renderer
            activeLocalSinkTrack = track
            Log.d(TAG, "Bound local VideoTrack(${track.id()}) to TextureViewVideoRenderer (screen=$mainThreadLocalScreenMode)")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to bind local VideoTrack to renderer: ${t.message}", t)
        }
    }

    /** Must run on Main Thread only. Never sets activeRemoteSink unless addSink actually succeeded on a non-null track. */
    private fun bindRemoteRendererOnMain() {
        if (disposed) return
        val renderer = remoteRenderer
        val track = mainThreadRemoteTrack
        if (renderer == null || track == null) {
            Log.d(
                TAG,
                "bindRemoteRendererOnMain deferred (rendererReady=${renderer != null}, trackReady=${track != null})"
            )
            return
        }
        if (renderer !in initializedRenderers) {
            Log.w(TAG, "bindRemoteRendererOnMain skipped: renderer not initialized")
            return
        }
        if (!shouldBindSink(activeRemoteSink, activeRemoteSinkTrack, renderer, track)) {
            renderer.setScalingType(
                if (mainThreadRemoteScreenMode) {
                    RendererCommon.ScalingType.SCALE_ASPECT_FIT
                } else {
                    RendererCommon.ScalingType.SCALE_ASPECT_FILL
                }
            )
            return
        }

        try {
            activeRemoteSink?.let { oldSink ->
                activeRemoteSinkTrack?.removeSink(oldSink)
            }
        } catch (_: Throwable) {
        }
        try {
            renderer.setScalingType(
                if (mainThreadRemoteScreenMode) {
                    RendererCommon.ScalingType.SCALE_ASPECT_FIT
                } else {
                    RendererCommon.ScalingType.SCALE_ASPECT_FILL
                }
            )
            track.setEnabled(true)
            track.addSink(renderer)
            activeRemoteSink = renderer
            activeRemoteSinkTrack = track
            Log.d(TAG, "Bound remote VideoTrack(${track.id()}) to TextureViewVideoRenderer")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to bind remote VideoTrack to renderer: ${t.message}", t)
        }
    }

    private fun releaseRendererOnMain(renderer: TextureViewVideoRenderer) {
        if (activeLocalSink === renderer) {
            try {
                activeLocalSinkTrack?.removeSink(renderer)
            } catch (_: Throwable) {
            }
            activeLocalSink = null
            activeLocalSinkTrack = null
            onLocalVideoAvailable(false)
        }
        if (activeRemoteSink === renderer) {
            try {
                activeRemoteSinkTrack?.removeSink(renderer)
            } catch (_: Throwable) {
            }
            activeRemoteSink = null
            activeRemoteSinkTrack = null
            onRemoteVideoAvailable(false)
        }
        if (initializedRenderers.remove(renderer)) {
            try {
                renderer.release()
                Log.d(TAG, "Released TextureViewVideoRenderer")
            } catch (_: Throwable) {
            }
        }
    }

    fun createAndSendOffer() {
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (offerStarted || disposed || negotiationInProgress) return@runOnWebRtc
            offerStarted = true
            createOfferInternal(pc, iceRestart = false)
        }
    }

    fun triggerManualReconnect() {
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (disposed) return@runOnWebRtc
            reconnectAttempts = 0
            renegotiationPending = false
            negotiationInProgress = false
            publishStatus(CallMediaPhase.RECONNECTING)
            scheduleConnectingWatchdog()
            if (isCaller) {
                offerStarted = true
                createOfferInternal(pc, iceRestart = true)
            } else {
                // Callee never re-applies the stale offer (glare with
                // caller's ICE-restart offer). Ask caller over the
                // control channel; if data channel is dead, caller's
                // own ICE watchdog restarts and the new offer arrives
                // through Firestore signaling.
                sendControlMessage(CONTROL_RENEGOTIATE_REQUEST)
            }
        }
    }

    private fun requestRenegotiation(reason: String, fromObserver: Boolean = false) {
        val pc = peerConnection ?: return
        val signalingState = try {
            pc.signalingState()
        } catch (_: Throwable) {
            null
        }
        val isStable = signalingState == PeerConnection.SignalingState.STABLE

        if (fromObserver && negotiationInProgress && lastOfferedMediaVersion == mediaConfigVersion) {
            Log.d(
                TAG,
                "Ignoring duplicate onRenegotiationNeeded echo during active offer (reason=$reason, ver=$mediaConfigVersion)"
            )
            return
        }

        val action = evaluateRenegotiationAction(
            disposed = disposed,
            started = started,
            isCaller = isCaller,
            offerStarted = offerStarted,
            remoteDescriptionSet = remoteDescriptionSet,
            negotiationInProgress = negotiationInProgress,
            isSignalingStable = isStable
        )
        Log.d(
            TAG,
            "requestRenegotiation($reason) action=$action isCaller=$isCaller offerStarted=$offerStarted " +
                "remoteSet=$remoteDescriptionSet inFlight=$negotiationInProgress signaling=$signalingState " +
                "mediaVer=$mediaConfigVersion offeredVer=$lastOfferedMediaVersion"
        )
        when (action) {
            NegotiationAction.IGNORE -> {
                if (!isCaller && isVideoCall) {
                    Log.d(TAG, "Callee transceiver updated; awaiting caller offer under single-offerer Firestore signaling")
                }
            }
            NegotiationAction.DEFER_TO_INITIAL_OFFER -> {
                // Initial createAndSendOffer() has not executed yet and will pick up current transceivers
            }
            NegotiationAction.QUEUE_PENDING -> {
                renegotiationPending = true
            }
            NegotiationAction.START_OFFER -> {
                renegotiationPending = false
                createOfferInternal(pc, iceRestart = false)
            }
        }
    }

    private fun createOfferInternal(pc: PeerConnection, iceRestart: Boolean) {
        if (isVideoCall) {
            ensureVideoTransceiverConfigured(pc)
        }
        negotiationInProgress = true
        lastOfferedMediaVersion = mediaConfigVersion
        val constraints = buildSdpConstraints(iceRestart)
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                val sdp = desc ?: run {
                    runOnWebRtc { negotiationInProgress = false }
                    return
                }
                Log.d(
                    TAG,
                    "createOffer success (iceRestart=$iceRestart, hasVideo=${hasVideoMediaSection(sdp.description)}, len=${sdp.description.length})"
                )
                runOnWebRtc {
                    val activePc = peerConnection
                    if (activePc == null || disposed) {
                        negotiationInProgress = false
                        return@runOnWebRtc
                    }
                    activePc.setLocalDescription(object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            Log.d(TAG, "setLocalDescription(offer) success")
                            postMain { onLocalOffer(sdp.description) }
                        }

                        override fun onSetFailure(error: String?) {
                            Log.w(TAG, "setLocalDescription(offer) failed: $error")
                            runOnWebRtc {
                                negotiationInProgress = false
                                renegotiationPending = false
                            }
                            publishStatus(CallMediaPhase.FAILED, "Failed to prepare call media session.")
                        }
                    }, sdp)
                }
            }

            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createOffer failed: $error")
                runOnWebRtc {
                    negotiationInProgress = false
                    renegotiationPending = false
                }
                publishStatus(CallMediaPhase.FAILED, "Could not create call offer: ${error ?: "unknown error"}")
            }
        }, constraints)
    }

    fun applyRemoteOfferAndCreateAnswer(offerSdp: String) {
        if (offerSdp.isBlank()) return
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (offerSdp == lastAppliedOfferSdp || disposed) return@runOnWebRtc
            lastAppliedOfferSdp = offerSdp
            negotiationInProgress = true
            Log.d(
                TAG,
                "Applying remote offer SDP (hasVideo=${hasVideoMediaSection(offerSdp)}, len=${offerSdp.length})"
            )

            val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    runOnWebRtc {
                        val activePc = peerConnection
                        if (activePc == null || disposed) {
                            negotiationInProgress = false
                            return@runOnWebRtc
                        }
                        Log.d(TAG, "setRemoteDescription(offer) success")
                        remoteDescriptionSet = true
                        flushPendingIceCandidates()
                        scheduleConnectingWatchdog()
                        ensureVideoTransceiverConfigured(activePc)
                        syncRemoteVideoTrackFromTransceivers("afterSetRemoteOffer", activePc)
                        val constraints = buildSdpConstraints(iceRestart = false)
                        activePc.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(answerDesc: SessionDescription?) {
                                val sdp = answerDesc ?: run {
                                    runOnWebRtc { negotiationInProgress = false }
                                    return
                                }
                                Log.d(
                                    TAG,
                                    "createAnswer success (hasVideo=${hasVideoMediaSection(sdp.description)}, len=${sdp.description.length})"
                                )
                                runOnWebRtc {
                                    val answerPc = peerConnection
                                    if (answerPc == null || disposed) {
                                        negotiationInProgress = false
                                        return@runOnWebRtc
                                    }
                                    answerPc.setLocalDescription(object : SimpleSdpObserver() {
                                        override fun onSetSuccess() {
                                            Log.d(TAG, "setLocalDescription(answer) success")
                                            runOnWebRtc { negotiationInProgress = false }
                                            postMain { onLocalAnswer(sdp.description) }
                                        }

                                        override fun onSetFailure(error: String?) {
                                            Log.w(TAG, "setLocalDescription(answer) failed: $error")
                                            runOnWebRtc { negotiationInProgress = false }
                                            publishStatus(CallMediaPhase.FAILED, "Failed to prepare call answer.")
                                        }
                                    }, sdp)
                                }
                            }

                            override fun onCreateFailure(error: String?) {
                                Log.w(TAG, "createAnswer failed: $error")
                                runOnWebRtc { negotiationInProgress = false }
                                publishStatus(CallMediaPhase.FAILED, "Could not answer call media stream.")
                            }
                        }, constraints)
                    }
                }

                override fun onSetFailure(error: String?) {
                    runOnWebRtc {
                        lastAppliedOfferSdp = null
                        negotiationInProgress = false
                    }
                    Log.w(TAG, "setRemoteDescription(offer) failed: $error")
                }
            }, remoteDesc)
        }
    }

    fun applyRemoteAnswer(answerSdp: String) {
        if (answerSdp.isBlank()) return
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (answerSdp == lastAppliedAnswerSdp || disposed) return@runOnWebRtc
            lastAppliedAnswerSdp = answerSdp
            Log.d(
                TAG,
                "Applying remote answer SDP (hasVideo=${hasVideoMediaSection(answerSdp)}, len=${answerSdp.length})"
            )

            val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    runOnWebRtc {
                        val activePc = peerConnection
                        if (activePc == null || disposed) {
                            negotiationInProgress = false
                            return@runOnWebRtc
                        }
                        Log.d(TAG, "setRemoteDescription(answer) success")
                        remoteDescriptionSet = true
                        negotiationInProgress = false
                        flushPendingIceCandidates()
                        scheduleConnectingWatchdog()
                        syncRemoteVideoTrackFromTransceivers("afterSetRemoteAnswer", activePc)
                        if (renegotiationPending) {
                            renegotiationPending = false
                            requestRenegotiation("pendingAfterAnswer")
                        }
                    }
                }

                override fun onSetFailure(error: String?) {
                    runOnWebRtc {
                        lastAppliedAnswerSdp = null
                        negotiationInProgress = false
                    }
                    Log.w(TAG, "setRemoteDescription(answer) failed: $error")
                }
            }, remoteDesc)
        }
    }

    fun addRemoteIceCandidates(candidates: List<IceCandidateDoc>) {
        if (candidates.isEmpty()) return
        runOnWebRtc {
            var addedNow = 0
            var queued = 0
            candidates.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id in seenCandidateIds) return@forEach
                if (doc.id.isNotBlank()) seenCandidateIds.add(doc.id)
                val ice = IceCandidate(doc.sdpMid, doc.sdpMLineIndex, doc.candidate)
                if (remoteDescriptionSet) {
                    val ok = peerConnection?.addIceCandidate(ice) ?: false
                    if (ok) addedNow++ else Log.w(TAG, "addIceCandidate returned false for mid=${doc.sdpMid}")
                } else {
                    pendingRemoteCandidates.add(ice)
                    queued++
                }
            }
            if (addedNow > 0 || queued > 0) {
                Log.d(TAG, "Remote ICE candidates processed: added=$addedNow queued=$queued")
            }
        }
    }

    private fun flushPendingIceCandidates() {
        val pc = peerConnection ?: return
        var flushed = 0
        val iter = pendingRemoteCandidates.iterator()
        while (iter.hasNext()) {
            val ok = pc.addIceCandidate(iter.next())
            if (ok) flushed++
            iter.remove()
        }
        if (flushed > 0) {
            Log.d(TAG, "Flushed $flushed queued remote ICE candidates")
        }
    }

    fun setMuted(muted: Boolean) {
        runOnWebRtc {
            localAudioTrack?.setEnabled(!muted)
            try {
                audioDeviceModule?.setMicrophoneMute(muted)
            } catch (_: Throwable) {
            }
        }
    }

    fun setVideoEnabled(enabled: Boolean) {
        runOnWebRtc {
            isCameraEnabledDesired = enabled
            if (!isScreenSharing) {
                localVideoTrack?.setEnabled(enabled)
                if (isVideoCall) {
                    sendControlMessage(if (enabled) CONTROL_VIDEO_CAMERA else CONTROL_VIDEO_OFF)
                }
            }
        }
    }

    fun switchCamera() {
        runOnWebRtc {
            if (isScreenSharing) return@runOnWebRtc
            cameraCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    isFrontCamera = isFront
                    postMain {
                        onCameraFacingChanged(isFront)
                        try {
                            localRenderer?.let { r ->
                                if (r in initializedRenderers) r.setMirror(!mainThreadLocalScreenMode && isFront)
                            }
                        } catch (_: Throwable) {
                        }
                    }
                }

                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(TAG, "switchCamera error: $errorDescription")
                }
            })
        }
    }

    /**
     * Starts live screen capture using MediaProjection consent data.
     * Caller MUST ensure ScreenShareForegroundService (mediaProjection type) is already active.
     */
    fun startScreenShare(
        mediaProjectionData: Intent,
        displayWidth: Int,
        displayHeight: Int
    ) {
        runOnWebRtc {
            if (disposed || !started) {
                ScreenShareForegroundService.stop(appContext)
                postMain { onScreenShareError("Start an active call before sharing your screen.") }
                return@runOnWebRtc
            }
            val factory = peerConnectionFactory
            val pc = peerConnection
            val eglCtx = eglBase?.eglBaseContext
            if (factory == null || pc == null || eglCtx == null) {
                ScreenShareForegroundService.stop(appContext)
                postMain { onScreenShareError("Video engine is not ready for screen sharing yet.") }
                return@runOnWebRtc
            }

            if (isScreenSharing) {
                stopScreenShareInternal(resumeCamera = false, notifyUi = false)
            }

            try {
                try {
                    cameraCapturer?.stopCapture()
                } catch (_: Throwable) {
                }

                val projectionCallback = object : MediaProjection.Callback() {
                    override fun onStop() {
                        Log.d(TAG, "MediaProjection system stop callback fired")
                        runOnWebRtc {
                            if (isScreenSharing && !disposed) {
                                stopScreenShareInternal(
                                    resumeCamera = isVideoCall && isCameraEnabledDesired,
                                    notifyUi = true
                                )
                            }
                        }
                    }
                }

                val capturer = ScreenCapturerAndroid(mediaProjectionData, projectionCallback)
                val textureHelper = SurfaceTextureHelper.create("TjScreenCaptureThread", eglCtx)
                val vSource = factory.createVideoSource(true)
                capturer.initialize(textureHelper, appContext, vSource.capturerObserver)

                val (capW, capH) = computeScreenShareCaptureSize(displayWidth, displayHeight)
                capturer.startCapture(capW, capH, SCREEN_SHARE_FPS)

                val sTrack = factory.createVideoTrack("tj_screen_track", vSource).apply {
                    setEnabled(true)
                }

                screenCapturer = capturer
                screenSurfaceTextureHelper = textureHelper
                screenVideoSource = vSource
                localScreenTrack = sTrack
                isScreenSharing = true

                val existingVideoTransceiver = pc.transceivers.firstOrNull {
                    it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
                }
                if (existingVideoTransceiver != null) {
                    existingVideoTransceiver.sender.setTrack(sTrack, false)
                    if (existingVideoTransceiver.direction != RtpTransceiver.RtpTransceiverDirection.SEND_RECV) {
                        existingVideoTransceiver.direction = RtpTransceiver.RtpTransceiverDirection.SEND_RECV
                        mediaConfigVersion++
                        requestRenegotiation("startScreenShare_direction")
                    }
                } else {
                    pc.addTrack(sTrack, listOf("tj_media_stream"))
                    mediaConfigVersion++
                    requestRenegotiation("startScreenShare_addTrack")
                }

                sendControlMessage(CONTROL_VIDEO_SCREEN)
                Log.d(TAG, "Screen sharing started at ${capW}x${capH}@${SCREEN_SHARE_FPS}fps")
                postMain {
                    onScreenShareChanged(true)
                    mainThreadLocalScreenMode = true
                    mainThreadLocalTrack = sTrack
                    bindLocalRendererOnMain(forceRebind = true)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to start screen share", t)
                cleanupScreenShareResources()
                isScreenSharing = false
                ScreenShareForegroundService.stop(appContext)
                if (isVideoCall && isCameraEnabledDesired) {
                    resumeCameraAfterScreenShare(factory, pc, eglCtx)
                }
                postMain {
                    onScreenShareChanged(false)
                    onScreenShareError(
                        "Screen sharing could not start: ${t.localizedMessage ?: t.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    fun stopScreenShare() {
        runOnWebRtc {
            if (!isScreenSharing) {
                ScreenShareForegroundService.stop(appContext)
                return@runOnWebRtc
            }
            stopScreenShareInternal(
                resumeCamera = isVideoCall && isCameraEnabledDesired,
                notifyUi = true
            )
        }
    }

    private fun stopScreenShareInternal(resumeCamera: Boolean, notifyUi: Boolean) {
        val pc = peerConnection
        val factory = peerConnectionFactory
        val eglCtx = eglBase?.eglBaseContext

        isScreenSharing = false
        val videoTransceiver = pc?.transceivers?.firstOrNull {
            it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
        }
        try {
            if (resumeCamera && localVideoTrack != null) {
                videoTransceiver?.sender?.setTrack(localVideoTrack, false)
            } else {
                videoTransceiver?.sender?.setTrack(null, false)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Error detaching screen share sender track: ${t.message}")
        }

        cleanupScreenShareResources()
        ScreenShareForegroundService.stop(appContext)

        if (resumeCamera && factory != null && pc != null && eglCtx != null) {
            resumeCameraAfterScreenShare(factory, pc, eglCtx)
            sendControlMessage(CONTROL_VIDEO_CAMERA)
        } else {
            sendControlMessage(CONTROL_VIDEO_OFF)
            if (notifyUi) {
                postMain {
                    onScreenShareChanged(false)
                    mainThreadLocalScreenMode = false
                    mainThreadLocalTrack = null
                    activeLocalSink?.let { sink ->
                        try {
                            activeLocalSinkTrack?.removeSink(sink)
                        } catch (_: Throwable) {
                        }
                        try {
                            sink.clearImage()
                        } catch (_: Throwable) {
                        }
                    }
                    activeLocalSink = null
                    activeLocalSinkTrack = null
                    onLocalVideoAvailable(false)
                }
            }
        }
    }

    private fun resumeCameraAfterScreenShare(
        factory: PeerConnectionFactory,
        pc: PeerConnection,
        eglCtx: EglBase.Context
    ) {
        var resumed = false
        val existingTrack = localVideoTrack
        val existingCapturer = cameraCapturer
        if (existingTrack != null && existingCapturer != null) {
            try {
                existingCapturer.startCapture(640, 480, 24)
                existingTrack.setEnabled(isCameraEnabledDesired)
                val transceiver = pc.transceivers.firstOrNull {
                    it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
                }
                transceiver?.sender?.setTrack(existingTrack, false)
                resumed = true
                postMain {
                    onScreenShareChanged(false)
                    mainThreadLocalScreenMode = false
                    mainThreadLocalTrack = existingTrack
                    bindLocalRendererOnMain(forceRebind = true)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Fast camera resume failed (${t.message}); recreating camera capturer")
                try {
                    existingTrack.dispose()
                } catch (_: Throwable) {
                }
                localVideoTrack = null
                cleanupLocalCameraCaptureResources()
            }
        }

        if (!resumed) {
            val startedCam = startLocalVideoCapture(factory, pc, eglCtx)
            postMain {
                onScreenShareChanged(false)
                if (!startedCam) {
                    mainThreadLocalScreenMode = false
                    mainThreadLocalTrack = null
                    onLocalVideoAvailable(false)
                }
            }
        }
    }

    private fun cleanupScreenShareResources() {
        try {
            screenCapturer?.stopCapture()
        } catch (_: Throwable) {
        }
        try {
            screenCapturer?.dispose()
        } catch (_: Throwable) {
        }
        screenCapturer = null
        try {
            screenSurfaceTextureHelper?.dispose()
        } catch (_: Throwable) {
        }
        screenSurfaceTextureHelper = null
        try {
            localScreenTrack?.dispose()
        } catch (_: Throwable) {
        }
        localScreenTrack = null
        try {
            screenVideoSource?.dispose()
        } catch (_: Throwable) {
        }
        screenVideoSource = null
    }

    private fun attachControlDataChannel(dc: DataChannel?) {
        if (dc == null) return
        controlDataChannel = dc
        dc.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) {}

            override fun onStateChange() {
                if (dc.state() == DataChannel.State.OPEN) {
                    runOnWebRtc {
                        val msg = latestControlMessage
                        if (msg != null) {
                            sendControlMessage(msg)
                        } else if (isScreenSharing) {
                            sendControlMessage(CONTROL_VIDEO_SCREEN)
                        } else if (isVideoCall && isCameraEnabledDesired) {
                            sendControlMessage(CONTROL_VIDEO_CAMERA)
                        }
                    }
                }
            }

            override fun onMessage(buffer: DataChannel.Buffer?) {
                val raw = buffer?.data ?: return
                // Control messages are tiny fixed strings. Anything
                // bigger is dropped silently: no allocation, no log,
                // so a flooding peer cannot burn memory or log quota.
                if (isControlMessageOversized(raw.remaining())) return
                val bytes = ByteArray(raw.remaining())
                raw.get(bytes)
                val msg = String(bytes, StandardCharsets.UTF_8).trim()
                handleControlMessage(msg)
            }
        })
    }

    private fun sendControlMessage(message: String) {
        latestControlMessage = message
        val dc = controlDataChannel ?: return
        if (dc.state() != DataChannel.State.OPEN) return
        try {
            val bytes = message.toByteArray(StandardCharsets.UTF_8)
            dc.send(DataChannel.Buffer(ByteBuffer.wrap(bytes), false))
        } catch (t: Throwable) {
            Log.w(TAG, "sendControlMessage($message) failed: ${t.message}")
        }
    }

    private fun handleControlMessage(message: String) {
        // Defence in depth if a caller ever bypasses onMessage.
        if (isControlMessageOversized(message.toByteArray(StandardCharsets.UTF_8).size)) return
        Log.d(TAG, "Received remote control message: $message")
        when (message) {
            CONTROL_RENEGOTIATE_REQUEST -> {
                // Callee asked for a fresh offer (ICE trouble / late
                // camera). Only the caller offers, so no glare.
                // Flood lock: 10s cooldown, max 10 remote restarts
                // per call, never while a negotiation is running or
                // signaling is not stable. reconnectAttempts is NOT
                // reset here — a remote peer must not be able to
                // refill the local automatic-restart budget.
                if (isCaller) {
                    runOnWebRtc {
                        val pc = peerConnection ?: return@runOnWebRtc
                        val isStable = try {
                            pc.signalingState() == PeerConnection.SignalingState.STABLE
                        } catch (_: Throwable) {
                            false
                        }
                        val nowMs = SystemClock.elapsedRealtime()
                        if (!shouldAcceptRemoteRenegotiate(
                                nowMs = nowMs,
                                lastAcceptedAtMs = lastRemoteRenegotiateAcceptedAtMs,
                                acceptedCount = remoteRestartCount,
                                disposed = disposed,
                                isCaller = isCaller,
                                negotiationInProgress = negotiationInProgress,
                                isSignalingStable = isStable
                            )
                        ) {
                            Log.d(TAG, "Remote renegotiate ignored (flood lock)")
                            return@runOnWebRtc
                        }
                        lastRemoteRenegotiateAcceptedAtMs = nowMs
                        remoteRestartCount++
                        publishStatus(CallMediaPhase.RECONNECTING)
                        scheduleConnectingWatchdog()
                        createOfferInternal(pc, iceRestart = true)
                    }
                }
            }
            CONTROL_VIDEO_SCREEN -> {
                postMain {
                    mainThreadRemoteScreenMode = true
                    onRemoteScreenShareChanged(true)
                    remoteRenderer?.let { r ->
                        if (r in initializedRenderers) {
                            r.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
                        }
                    }
                }
            }
            CONTROL_VIDEO_CAMERA -> {
                postMain {
                    mainThreadRemoteScreenMode = false
                    onRemoteScreenShareChanged(false)
                    remoteRenderer?.let { r ->
                        if (r in initializedRenderers) {
                            r.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                        }
                    }
                }
            }
            CONTROL_VIDEO_OFF -> {
                postMain {
                    mainThreadRemoteScreenMode = false
                    onRemoteScreenShareChanged(false)
                    remoteRenderer?.let { r ->
                        if (r in initializedRenderers) {
                            r.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                            r.clearImage()
                        }
                    }
                    onRemoteVideoAvailable(false)
                }
            }
        }
    }

    private fun scheduleConnectingWatchdog() {
        cancelConnectingWatchdog()
        val runnable = Runnable {
            runOnWebRtc {
                if (disposed || !remoteDescriptionSet) return@runOnWebRtc
                val state = peerConnection?.iceConnectionState()
                if (state == null ||
                    state == PeerConnection.IceConnectionState.NEW ||
                    state == PeerConnection.IceConnectionState.CHECKING
                ) {
                    Log.w(TAG, "ICE connecting watchdog triggered in state=$state")
                    attemptIceRestartOrFail()
                }
            }
        }
        connectingWatchdogRunnable = runnable
        mainHandler.postDelayed(runnable, CONNECTING_STALL_TIMEOUT_MS)
    }

    private fun cancelConnectingWatchdog() {
        connectingWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        connectingWatchdogRunnable = null
    }

    private fun scheduleIceRestartIfNeeded() {
        cancelDisconnectMonitor()
        val runnable = Runnable {
            runOnWebRtc {
                if (disposed) return@runOnWebRtc
                val state = peerConnection?.iceConnectionState()
                if (state == PeerConnection.IceConnectionState.DISCONNECTED ||
                    state == PeerConnection.IceConnectionState.FAILED
                ) {
                    attemptIceRestartOrFail()
                }
            }
        }
        disconnectMonitorRunnable = runnable
        mainHandler.postDelayed(runnable, 3500L)
    }

    private fun cancelDisconnectMonitor() {
        disconnectMonitorRunnable?.let { mainHandler.removeCallbacks(it) }
        disconnectMonitorRunnable = null
    }

    private fun attemptIceRestartOrFail() {
        val pc = peerConnection ?: return
        if (isCaller && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
            reconnectAttempts++
            Log.d(TAG, "Attempting automatic ICE restart #$reconnectAttempts")
            publishStatus(CallMediaPhase.RECONNECTING)
            scheduleConnectingWatchdog()
            createOfferInternal(pc, iceRestart = true)
        } else if (!isCaller && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
            // Callee waits in RECONNECTING for caller's restart offer
            // instead of flashing FAILED while caller is recovering.
            reconnectAttempts++
            Log.d(TAG, "Callee waiting for caller ICE restart #$reconnectAttempts")
            publishStatus(CallMediaPhase.RECONNECTING)
            sendControlMessage(CONTROL_RENEGOTIATE_REQUEST)
            scheduleConnectingWatchdog()
        } else {
            cancelConnectingWatchdog()
            val detail = when {
                relayOnlyMode ->
                    "TURN Relay-Only connection failed. Verify your TURN server credentials, firewall ports (3478/443), and network."
                !hasTurnConfigured ->
                    "Direct peer-to-peer call could not cross this NAT or mobile firewall because no TURN relay server is configured."
                else ->
                    "Call media connection lost. Check internet connectivity on both phones and tap Retry."
            }
            publishStatus(CallMediaPhase.FAILED, detail)
        }
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        Log.d(TAG, "dispose() called")
        cancelDisconnectMonitor()
        cancelConnectingWatchdog()

        // Release TextureViewVideoRenderers safely on the Main Thread before shutting down EGL
        val renderersReleasedLatch = CountDownLatch(1)
        val releaseUiRenderers = Runnable {
            try {
                localRenderer?.let { releaseRendererOnMain(it) }
                remoteRenderer?.let { releaseRendererOnMain(it) }
                localRenderer = null
                remoteRenderer = null
                activeLocalSink = null
                activeLocalSinkTrack = null
                activeRemoteSink = null
                activeRemoteSinkTrack = null
                mainThreadLocalTrack = null
                mainThreadRemoteTrack = null
                initializedRenderers.clear()
            } finally {
                renderersReleasedLatch.countDown()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            releaseUiRenderers.run()
        } else {
            mainHandler.post(releaseUiRenderers)
        }

        try {
            executor.execute {
                try {
                    renderersReleasedLatch.await(350L, TimeUnit.MILLISECONDS)
                } catch (_: Throwable) {
                }
                try {
                    cameraCapturer?.stopCapture()
                } catch (_: Throwable) {
                }
                try {
                    cameraCapturer?.dispose()
                } catch (_: Throwable) {
                }
                cleanupScreenShareResources()
                ScreenShareForegroundService.stop(appContext)
                try {
                    controlDataChannel?.unregisterObserver()
                    controlDataChannel?.dispose()
                } catch (_: Throwable) {
                }
                controlDataChannel = null
                try {
                    surfaceTextureHelper?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    localAudioTrack?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    localVideoTrack?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    audioSource?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    videoSource?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    peerConnection?.close()
                    peerConnection?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    audioDeviceModule?.release()
                } catch (_: Throwable) {
                }
                try {
                    peerConnectionFactory?.dispose()
                } catch (_: Throwable) {
                }
                try {
                    eglBase?.release()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        } finally {
            executor.shutdown()
        }
    }

    private fun buildSdpConstraints(iceRestart: Boolean): MediaConstraints {
        return MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
    }

    private fun createPeerObserver() = object : PeerConnection.Observer {
        override fun onIceCandidate(candidate: IceCandidate?) {
            val c = candidate ?: return
            postMain {
                onLocalIceCandidate(c.sdpMid ?: "0", c.sdpMLineIndex, c.sdp)
            }
        }

        override fun onTrack(transceiver: RtpTransceiver?) {
            val track = transceiver?.receiver?.track()
            if (track == null) {
                Log.w(TAG, "onTrack fired with null track (mid=${transceiver?.mid})")
                return
            }
            Log.d(
                TAG,
                "onTrack fired: mid=${transceiver.mid} mediaType=${transceiver.mediaType} " +
                    "dir=${transceiver.direction} trackKind=${track.kind()} trackId=${track.id()}"
            )
            runOnWebRtc {
                handleRemoteTrackReceived(track, source = "onTrack")
            }
        }

        override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
            val track = receiver?.track() ?: return
            Log.d(
                TAG,
                "onAddTrack fired: trackKind=${track.kind()} trackId=${track.id()} streams=${mediaStreams?.size ?: 0}"
            )
            runOnWebRtc {
                handleRemoteTrackReceived(track, source = "onAddTrack")
            }
        }

        override fun onAddStream(stream: MediaStream?) {
            val videoTrack = stream?.videoTracks?.firstOrNull() ?: return
            Log.d(TAG, "onAddStream fired with videoTrack id=${videoTrack.id()}")
            runOnWebRtc {
                handleRemoteTrackReceived(videoTrack, source = "onAddStream")
            }
        }

        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
            runOnWebRtc {
                Log.d(TAG, "ICE connection state: $newState")
                when (newState) {
                    PeerConnection.IceConnectionState.CHECKING -> {
                        publishStatus(CallMediaPhase.CONNECTING)
                        if (remoteDescriptionSet) {
                            scheduleConnectingWatchdog()
                        }
                    }
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        reconnectAttempts = 0
                        cancelDisconnectMonitor()
                        cancelConnectingWatchdog()
                        publishStatus(CallMediaPhase.CONNECTED)
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        publishStatus(CallMediaPhase.RECONNECTING)
                        scheduleIceRestartIfNeeded()
                    }
                    PeerConnection.IceConnectionState.FAILED -> {
                        cancelConnectingWatchdog()
                        attemptIceRestartOrFail()
                    }
                    else -> {}
                }
            }
        }

        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
            runOnWebRtc {
                Log.d(TAG, "PeerConnection state: $newState")
                when (newState) {
                    PeerConnection.PeerConnectionState.CONNECTED -> {
                        reconnectAttempts = 0
                        cancelDisconnectMonitor()
                        cancelConnectingWatchdog()
                        publishStatus(CallMediaPhase.CONNECTED)
                    }
                    PeerConnection.PeerConnectionState.DISCONNECTED -> {
                        publishStatus(CallMediaPhase.RECONNECTING)
                        scheduleIceRestartIfNeeded()
                    }
                    PeerConnection.PeerConnectionState.FAILED -> {
                        cancelConnectingWatchdog()
                        attemptIceRestartOrFail()
                    }
                    else -> {}
                }
            }
        }

        override fun onSignalingChange(newState: PeerConnection.SignalingState?) {
            Log.d(TAG, "Signaling state: $newState")
        }
        override fun onIceConnectionReceivingChange(receiving: Boolean) {
            Log.d(TAG, "ICE receiving change: $receiving")
        }
        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {
            Log.d(TAG, "ICE gathering state: $newState")
        }
        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
        override fun onRemoveStream(stream: MediaStream?) {}
        override fun onDataChannel(dataChannel: DataChannel?) {
            Log.d(TAG, "onDataChannel received: ${dataChannel?.label()}")
            runOnWebRtc {
                if (dataChannel?.label() == "tj_control") {
                    attachControlDataChannel(dataChannel)
                }
            }
        }
        override fun onRenegotiationNeeded() {
            Log.d(TAG, "PeerConnection onRenegotiationNeeded")
            runOnWebRtc {
                requestRenegotiation("onRenegotiationNeeded", fromObserver = true)
            }
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    internal enum class NegotiationAction {
        IGNORE,
        DEFER_TO_INITIAL_OFFER,
        QUEUE_PENDING,
        START_OFFER
    }

    internal data class CaptureFormatSpec(
        val width: Int,
        val height: Int,
        val maxFps: Int
    )

    internal companion object {
        const val TAG = "WebRtcCallManager"
        const val MAX_RECONNECT_ATTEMPTS = 2
        internal const val REMOTE_RENEGOTIATE_COOLDOWN_MS = 10_000L
        internal const val MAX_REMOTE_RESTARTS_PER_CALL = 10
        internal const val MAX_CONTROL_MESSAGE_BYTES = 256
        const val CONNECTING_STALL_TIMEOUT_MS = 20_000L
        private const val SCREEN_SHARE_FPS = 20
        private const val CONTROL_VIDEO_SCREEN = "video_mode:screen"
        private const val CONTROL_VIDEO_CAMERA = "video_mode:camera"
        private const val CONTROL_VIDEO_OFF = "video_mode:off"
        private const val CONTROL_RENEGOTIATE_REQUEST = "renegotiate:request"
        val factoryInitialized = AtomicBoolean(false)

        fun ensureFactoryInitialized(context: Context) {
            if (factoryInitialized.compareAndSet(false, true)) {
                val options = PeerConnectionFactory.InitializationOptions.builder(context)
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(options)
            }
        }

        /**
         * Scales screen dimensions cleanly within 1280px max edge and rounds both width & height
         * to multiples of 16 so hardware VP8/H264 encoders never reject odd screen sizes.
         */
        internal fun computeScreenShareCaptureSize(
            displayWidth: Int,
            displayHeight: Int
        ): Pair<Int, Int> {
            val safeW = displayWidth.coerceAtLeast(320)
            val safeH = displayHeight.coerceAtLeast(320)
            val maxEdge = max(safeW, safeH)
            val scale = if (maxEdge > 1280) 1280f / maxEdge.toFloat() else 1f
            val scaledW = (safeW * scale).roundToInt().coerceAtLeast(320)
            val scaledH = (safeH * scale).roundToInt().coerceAtLeast(320)
            val alignedW = ((scaledW + 8) / 16 * 16).coerceIn(320, 1280)
            val alignedH = ((scaledH + 8) / 16 * 16).coerceIn(320, 1280)
            return alignedW to alignedH
        }

        internal fun isControlMessageOversized(byteCount: Int): Boolean =
            byteCount > MAX_CONTROL_MESSAGE_BYTES

        /**
         * Remote renegotiate flood gate. Pure so unit tests can pin
         * every lock: caller-only, stable signaling, no negotiation
         * already running, 10s between accepted restarts, and a hard
         * cap of 10 accepted remote restarts for the whole call.
         */
        internal fun shouldAcceptRemoteRenegotiate(
            nowMs: Long,
            lastAcceptedAtMs: Long,
            acceptedCount: Int,
            disposed: Boolean,
            isCaller: Boolean,
            negotiationInProgress: Boolean,
            isSignalingStable: Boolean
        ): Boolean = when {
            disposed || !isCaller -> false
            negotiationInProgress || !isSignalingStable -> false
            acceptedCount >= MAX_REMOTE_RESTARTS_PER_CALL -> false
            lastAcceptedAtMs > 0L &&
                nowMs - lastAcceptedAtMs < REMOTE_RENEGOTIATE_COOLDOWN_MS -> false
            else -> true
        }

        internal fun hasVideoMediaSection(sdp: String): Boolean =
            sdp.lineSequence().any { it.trim().startsWith("m=video ") }

        internal fun desiredVideoTransceiverDirection(
            isVideoCall: Boolean,
            hasLocalVideoTrack: Boolean
        ): RtpTransceiver.RtpTransceiverDirection = when {
            !isVideoCall -> RtpTransceiver.RtpTransceiverDirection.INACTIVE
            // Always SEND_RECV on a video call: if camera permission /
            // capture arrives late, the track can attach without a
            // renegotiation the callee is not allowed to start.
            else -> RtpTransceiver.RtpTransceiverDirection.SEND_RECV
        }

        internal fun evaluateRenegotiationAction(
            disposed: Boolean,
            started: Boolean,
            isCaller: Boolean,
            offerStarted: Boolean,
            remoteDescriptionSet: Boolean,
            negotiationInProgress: Boolean,
            isSignalingStable: Boolean
        ): NegotiationAction = when {
            disposed || !started -> NegotiationAction.IGNORE
            !isCaller -> NegotiationAction.IGNORE
            !offerStarted -> NegotiationAction.DEFER_TO_INITIAL_OFFER
            negotiationInProgress || !remoteDescriptionSet || !isSignalingStable -> NegotiationAction.QUEUE_PENDING
            else -> NegotiationAction.START_OFFER
        }

        /**
         * Ranks hardware-supported camera capture formats preferring standard 640x480 / <=1280x720
         * dimensions so Camera2/Camera1 and VP8/H264 hardware encoders never stall or fail at 4K/exotic sizes.
         */
        internal fun selectPreferredCaptureFormats(
            supportedFormats: List<CaptureFormatSpec>
        ): List<Triple<Int, Int, Int>> {
            val rankedSupported = supportedFormats
                .filter { it.width in 320..1280 && it.height in 240..720 }
                .distinctBy { it.width to it.height }
                .sortedWith(
                    compareBy<CaptureFormatSpec>(
                        { !(it.width == 640 && it.height == 480) },
                        { abs(it.width * it.height - 640 * 480) },
                        { -it.maxFps }
                    )
                )
                .take(4)
                .map { Triple(it.width, it.height, it.maxFps.coerceIn(10, 30)) }

            val defaults = listOf(
                Triple(640, 480, 24),
                Triple(640, 480, 15),
                Triple(1280, 720, 20),
                Triple(480, 360, 20)
            )
            return (rankedSupported + defaults).distinctBy { Triple(it.first, it.second, it.third) }
        }

        internal fun <S, T> shouldBindSink(
            currentSink: S?,
            currentTrack: T?,
            targetRenderer: S?,
            targetTrack: T?
        ): Boolean {
            if (targetRenderer == null || targetTrack == null) return false
            return currentSink !== targetRenderer || currentTrack !== targetTrack
        }
    }
}


package com.example.call

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.data.model.IceCandidateDoc
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.AudioDeviceModule
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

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
 * - Main-thread SurfaceViewRenderer init/release lifecycle (never violating WebRTC ThreadUtils)
 * - Guarded EGL initialization & native Throwable safety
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
    private val onRemoteVideoAvailable: (Boolean) -> Unit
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

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null
    private val initializedRenderers: MutableSet<SurfaceViewRenderer> =
        Collections.newSetFromMap(IdentityHashMap())

    private var isFrontCamera = true
    private var started = false
    @Volatile
    private var disposed = false
    private var offerStarted = false
    private var lastAppliedOfferSdp: String? = null
    private var lastAppliedAnswerSdp: String? = null
    private var remoteDescriptionSet = false
    private var hasTurnConfigured = false
    private var transportNote = ""
    private var reconnectAttempts = 0
    private var disconnectMonitorRunnable: Runnable? = null
    private var connectingWatchdogRunnable: Runnable? = null
    private var activeLocalSink: SurfaceViewRenderer? = null
    private var activeRemoteSink: SurfaceViewRenderer? = null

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

                if (isVideoCall && hasCameraPermission && eglCtx != null) {
                    startLocalVideoCapture(factory, pc, eglCtx)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "WebRTC start failed", t)
                publishStatus(
                    CallMediaPhase.FAILED,
                    "Call media initialization failed on this device: ${t.localizedMessage ?: t.javaClass.simpleName}"
                )
            }
        }
    }

    private fun startLocalVideoCapture(
        factory: PeerConnectionFactory,
        pc: PeerConnection,
        eglCtx: EglBase.Context
    ) {
        try {
            val enumerator = Camera2Enumerator(appContext)
            val devices = enumerator.deviceNames
            val frontName = devices.firstOrNull { enumerator.isFrontFacing(it) }
            val fallbackName = devices.firstOrNull()
            val chosen = frontName ?: fallbackName ?: return
            isFrontCamera = chosen == frontName

            val capturer = enumerator.createCapturer(chosen, null) ?: return
            cameraCapturer = capturer

            val textureHelper = SurfaceTextureHelper.create("TjCaptureThread", eglCtx)
            surfaceTextureHelper = textureHelper

            val vSource = factory.createVideoSource(capturer.isScreencast)
            videoSource = vSource
            capturer.initialize(textureHelper, appContext, vSource.capturerObserver)
            try {
                // Optimized 480x360 @ 20fps for reliable performance on low-end Android phones & mobile data
                capturer.startCapture(480, 360, 20)
            } catch (e: Throwable) {
                Log.w(TAG, "startCapture failed: ${e.message}")
            }

            val vTrack = factory.createVideoTrack("tj_video_track", vSource).apply {
                setEnabled(true)
            }
            localVideoTrack = vTrack
            pc.addTrack(vTrack, listOf("tj_media_stream"))

            postMain {
                if (disposed) return@postMain
                localRenderer?.let { renderer ->
                    if (renderer in initializedRenderers && activeLocalSink !== renderer) {
                        try {
                            renderer.setMirror(isFrontCamera)
                            vTrack.addSink(renderer)
                            activeLocalSink = renderer
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Local video capture unavailable: ${t.message}", t)
        }
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        postMain {
            if (disposed) return@postMain
            val eglCtx = eglBase?.eglBaseContext ?: return@postMain
            val previous = localRenderer
            if (previous != null && previous !== renderer) {
                releaseRendererOnMain(previous, localVideoTrack)
            }
            localRenderer = renderer
            if (renderer !in initializedRenderers) {
                try {
                    renderer.init(eglCtx, null)
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    renderer.setEnableHardwareScaler(true)
                    renderer.setMirror(isFrontCamera)
                    initializedRenderers.add(renderer)
                } catch (t: Throwable) {
                    Log.w(TAG, "attachLocalRenderer init failed: ${t.message}")
                    return@postMain
                }
            }
            runOnWebRtc {
                if (disposed) return@runOnWebRtc
                try {
                    if (activeLocalSink !== renderer) {
                        localVideoTrack?.addSink(renderer)
                        activeLocalSink = renderer
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun detachLocalRenderer(renderer: SurfaceViewRenderer) {
        postMain {
            if (localRenderer === renderer) {
                localRenderer = null
            }
            if (activeLocalSink === renderer) {
                activeLocalSink = null
            }
            releaseRendererOnMain(renderer, localVideoTrack)
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        postMain {
            if (disposed) return@postMain
            val eglCtx = eglBase?.eglBaseContext ?: return@postMain
            val previous = remoteRenderer
            if (previous != null && previous !== renderer) {
                releaseRendererOnMain(previous, remoteVideoTrack)
            }
            remoteRenderer = renderer
            if (renderer !in initializedRenderers) {
                try {
                    renderer.init(eglCtx, null)
                    renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    renderer.setEnableHardwareScaler(true)
                    renderer.setMirror(false)
                    initializedRenderers.add(renderer)
                } catch (t: Throwable) {
                    Log.w(TAG, "attachRemoteRenderer init failed: ${t.message}")
                    return@postMain
                }
            }
            runOnWebRtc {
                if (disposed) return@runOnWebRtc
                try {
                    if (activeRemoteSink !== renderer) {
                        remoteVideoTrack?.addSink(renderer)
                        activeRemoteSink = renderer
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun detachRemoteRenderer(renderer: SurfaceViewRenderer) {
        postMain {
            if (remoteRenderer === renderer) {
                remoteRenderer = null
            }
            if (activeRemoteSink === renderer) {
                activeRemoteSink = null
            }
            releaseRendererOnMain(renderer, remoteVideoTrack)
        }
    }

    private fun releaseRendererOnMain(renderer: SurfaceViewRenderer, track: VideoTrack?) {
        try {
            track?.removeSink(renderer)
        } catch (_: Throwable) {
        }
        if (activeLocalSink === renderer) activeLocalSink = null
        if (activeRemoteSink === renderer) activeRemoteSink = null
        if (initializedRenderers.remove(renderer)) {
            try {
                renderer.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun createAndSendOffer() {
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (offerStarted || disposed) return@runOnWebRtc
            offerStarted = true
            createOfferInternal(pc, iceRestart = false)
        }
    }

    fun triggerManualReconnect() {
        runOnWebRtc {
            val pc = peerConnection ?: return@runOnWebRtc
            if (disposed) return@runOnWebRtc
            reconnectAttempts = 0
            publishStatus(CallMediaPhase.RECONNECTING)
            scheduleConnectingWatchdog()
            if (isCaller) {
                createOfferInternal(pc, iceRestart = true)
            } else {
                val offer = lastAppliedOfferSdp
                if (!offer.isNullOrBlank()) {
                    lastAppliedOfferSdp = null
                    applyRemoteOfferAndCreateAnswer(offer)
                }
            }
        }
    }

    private fun createOfferInternal(pc: PeerConnection, iceRestart: Boolean) {
        val constraints = buildSdpConstraints(iceRestart)
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                val sdp = desc ?: return
                runOnWebRtc {
                    peerConnection?.setLocalDescription(object : SimpleSdpObserver() {
                        override fun onSetSuccess() {
                            postMain { onLocalOffer(sdp.description) }
                        }

                        override fun onSetFailure(error: String?) {
                            Log.w(TAG, "setLocalDescription(offer) failed: $error")
                            publishStatus(CallMediaPhase.FAILED, "Failed to prepare call media session.")
                        }
                    }, sdp)
                }
            }

            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createOffer failed: $error")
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

            val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    runOnWebRtc {
                        remoteDescriptionSet = true
                        flushPendingIceCandidates()
                        scheduleConnectingWatchdog()
                        val constraints = buildSdpConstraints(iceRestart = false)
                        peerConnection?.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(answerDesc: SessionDescription?) {
                                val sdp = answerDesc ?: return
                                runOnWebRtc {
                                    peerConnection?.setLocalDescription(object : SimpleSdpObserver() {
                                        override fun onSetSuccess() {
                                            postMain { onLocalAnswer(sdp.description) }
                                        }

                                        override fun onSetFailure(error: String?) {
                                            Log.w(TAG, "setLocalDescription(answer) failed: $error")
                                            publishStatus(CallMediaPhase.FAILED, "Failed to prepare call answer.")
                                        }
                                    }, sdp)
                                }
                            }

                            override fun onCreateFailure(error: String?) {
                                Log.w(TAG, "createAnswer failed: $error")
                                publishStatus(CallMediaPhase.FAILED, "Could not answer call media stream.")
                            }
                        }, constraints)
                    }
                }

                override fun onSetFailure(error: String?) {
                    lastAppliedOfferSdp = null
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

            val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    runOnWebRtc {
                        remoteDescriptionSet = true
                        flushPendingIceCandidates()
                        scheduleConnectingWatchdog()
                    }
                }

                override fun onSetFailure(error: String?) {
                    lastAppliedAnswerSdp = null
                    Log.w(TAG, "setRemoteDescription(answer) failed: $error")
                }
            }, remoteDesc)
        }
    }

    fun addRemoteIceCandidates(candidates: List<IceCandidateDoc>) {
        if (candidates.isEmpty()) return
        runOnWebRtc {
            candidates.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id in seenCandidateIds) return@forEach
                if (doc.id.isNotBlank()) seenCandidateIds.add(doc.id)
                val ice = IceCandidate(doc.sdpMid, doc.sdpMLineIndex, doc.candidate)
                if (remoteDescriptionSet) {
                    peerConnection?.addIceCandidate(ice)
                } else {
                    pendingRemoteCandidates.add(ice)
                }
            }
        }
    }

    private fun flushPendingIceCandidates() {
        val pc = peerConnection ?: return
        val iter = pendingRemoteCandidates.iterator()
        while (iter.hasNext()) {
            pc.addIceCandidate(iter.next())
            iter.remove()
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
            localVideoTrack?.setEnabled(enabled)
        }
    }

    fun switchCamera() {
        runOnWebRtc {
            cameraCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    isFrontCamera = isFront
                    postMain {
                        try {
                            localRenderer?.let { r ->
                                if (r in initializedRenderers) r.setMirror(isFront)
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
        cancelDisconnectMonitor()
        cancelConnectingWatchdog()

        // Release SurfaceViewRenderers safely on the Main Thread first
        val releaseUiRenderers = Runnable {
            localRenderer?.let { releaseRendererOnMain(it, localVideoTrack) }
            remoteRenderer?.let { releaseRendererOnMain(it, remoteVideoTrack) }
            localRenderer = null
            remoteRenderer = null
            initializedRenderers.clear()
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            releaseUiRenderers.run()
        } else {
            mainHandler.post(releaseUiRenderers)
        }

        try {
            executor.execute {
                try {
                    cameraCapturer?.stopCapture()
                } catch (_: Throwable) {
                }
                try {
                    cameraCapturer?.dispose()
                } catch (_: Throwable) {
                }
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
            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "OfferToReceiveVideo",
                    if (isVideoCall) "true" else "false"
                )
            )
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
            val track = transceiver?.receiver?.track() ?: return
            runOnWebRtc {
                when (track) {
                    is AudioTrack -> track.setEnabled(true)
                    is VideoTrack -> {
                        track.setEnabled(true)
                        remoteVideoTrack = track
                        postMain {
                            if (disposed) return@postMain
                            remoteRenderer?.let { r ->
                                if (r in initializedRenderers && activeRemoteSink !== r) {
                                    try {
                                        track.addSink(r)
                                        activeRemoteSink = r
                                    } catch (_: Throwable) {
                                    }
                                }
                            }
                            onRemoteVideoAvailable(true)
                        }
                    }
                }
            }
        }

        override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
            val track = receiver?.track() ?: return
            runOnWebRtc {
                if (track is VideoTrack) {
                    track.setEnabled(true)
                    remoteVideoTrack = track
                    postMain {
                        if (disposed) return@postMain
                        remoteRenderer?.let { r ->
                            if (r in initializedRenderers && activeRemoteSink !== r) {
                                try {
                                    track.addSink(r)
                                    activeRemoteSink = r
                                } catch (_: Throwable) {
                                }
                            }
                        }
                        onRemoteVideoAvailable(true)
                    }
                } else if (track is AudioTrack) {
                    track.setEnabled(true)
                }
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
        override fun onIceConnectionReceivingChange(receiving: Boolean) {}
        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {
            Log.d(TAG, "ICE gathering state: $newState")
        }
        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
        override fun onAddStream(stream: MediaStream?) {}
        override fun onRemoveStream(stream: MediaStream?) {}
        override fun onDataChannel(dataChannel: DataChannel?) {}
        override fun onRenegotiationNeeded() {}
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    private companion object {
        const val TAG = "WebRtcCallManager"
        const val MAX_RECONNECT_ATTEMPTS = 2
        const val CONNECTING_STALL_TIMEOUT_MS = 20_000L
        val factoryInitialized = AtomicBoolean(false)

        fun ensureFactoryInitialized(context: Context) {
            if (factoryInitialized.compareAndSet(false, true)) {
                val options = PeerConnectionFactory.InitializationOptions.builder(context)
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(options)
            }
        }
    }
}

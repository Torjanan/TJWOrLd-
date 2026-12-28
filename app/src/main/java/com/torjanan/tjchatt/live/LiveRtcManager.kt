package com.torjanan.tjchatt.live

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.torjanan.tjchatt.call.TextureViewVideoRenderer
import com.torjanan.tjchatt.call.WebRtcCallManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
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
import org.webrtc.RtpSender
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.AudioDeviceModule
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class LiveRtcRole { HOST, VIEWER }

enum class LiveRtcPhase {
    IDLE,
    CONNECTING,
    /** Viewer only: host has not published yet, retrying quietly. */
    WAITING_FOR_HOST,
    LIVE,
    /** Video unavailable; the room continues as a chat room. Never a crash. */
    FALLBACK
}

data class LiveRtcStatus(
    val phase: LiveRtcPhase = LiveRtcPhase.IDLE,
    val errorCode: String? = null,
    val message: String? = null,
    val hasVideoFrame: Boolean = false
)

/**
 * Real LIVE video over the Cloudflare Realtime SFU, driven through the
 * TJ CHATT Worker (see [LiveWorkerClient] for the contract).
 *
 * - HOST: camera + mic, SEND_ONLY transceivers, one non-trickle offer
 *   (ICE gathering is awaited, with a timeout, before the SDP is sent).
 *   Local preview renders from the WebRTC track itself, so the room never
 *   runs CameraX and the capturer at the same time.
 * - VIEWER: RECV_ONLY via the SFU offer from /live/subscribe; the answer
 *   (again non-trickle) goes back through /live/renegotiate. While the host
 *   has not published yet the subscribe is retried for a few minutes, then
 *   the room honestly falls back to cover + chat.
 *
 * Every failure lands in [LiveRtcPhase.FALLBACK] with an honest message;
 * chat, roses, gifts and moderation keep working regardless. The 1-1 call
 * stack ([WebRtcCallManager]) is untouched — only its factory/renderer
 * patterns are reused here.
 */
class LiveRtcManager(
    context: Context,
    private val streamId: String,
    private val role: LiveRtcRole,
    private val client: LiveWorkerClient = LiveWorkerClient(),
    private val onStatusChanged: (LiveRtcStatus) -> Unit,
    private val onCameraFacingChanged: (Boolean) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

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
    private var videoSource: VideoSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var cameraCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var sessionId: String? = null
    private var publishedMids: List<String> = emptyList()
    private var iceGatheringDeferred: CompletableDeferred<Unit>? = null

    // Renderer state is touched on the main thread only.
    private var renderer: TextureViewVideoRenderer? = null
    private var initializedRenderer: TextureViewVideoRenderer? = null
    private var boundTrack: VideoTrack? = null

    @Volatile
    private var disposed = false
    private var started = false
    private var isFrontCamera = true
    private var cameraEnabledDesired = true
    private var micEnabledDesired = true
    private var hasVideoFrame = false
    private var currentStatus = LiveRtcStatus()

    // ------------------------------------------------------------------ API

    /**
     * Starts publishing (host) or subscribing (viewer). Host permissions are
     * per-track: missing camera still publishes audio and vice versa; missing
     * both is an honest fallback. Viewer needs no permissions.
     */
    fun start(
        hasCameraPermission: Boolean,
        hasMicPermission: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        frontCamera: Boolean = true
    ) {
        if (started || disposed) return
        started = true
        cameraEnabledDesired = cameraEnabled
        micEnabledDesired = micEnabled
        isFrontCamera = frontCamera
        publishStatus(LiveRtcPhase.CONNECTING)
        scope.launch {
            try {
                when (role) {
                    LiveRtcRole.HOST -> runHost(hasCameraPermission, hasMicPermission)
                    LiveRtcRole.VIEWER -> runViewer()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "LIVE RTC start failed", t)
                if (!disposed) {
                    publishStatus(
                        LiveRtcPhase.FALLBACK,
                        message = fallbackMessage(null, role)
                    )
                }
            }
        }
    }

    /** Host camera toggle on the real track (SFU keeps the track, frames mute). */
    fun setCameraEnabled(enabled: Boolean) {
        cameraEnabledDesired = enabled
        try {
            localVideoTrack?.setEnabled(enabled)
        } catch (_: Throwable) {
        }
    }

    /** Host mic toggle on the real track plus the audio device module. */
    fun setMicEnabled(enabled: Boolean) {
        micEnabledDesired = enabled
        try {
            localAudioTrack?.setEnabled(enabled)
        } catch (_: Throwable) {
        }
        try {
            audioDeviceModule?.setMicrophoneMute(!enabled)
        } catch (_: Throwable) {
        }
    }

    fun switchCamera() {
        if (role != LiveRtcRole.HOST || disposed) return
        try {
            cameraCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    isFrontCamera = isFront
                    postMain {
                        onCameraFacingChanged(isFront)
                        try {
                            if (initializedRenderer != null) renderer?.setMirror(isFront)
                        } catch (_: Throwable) {
                        }
                    }
                }

                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(TAG, "switchCamera error: $errorDescription")
                }
            })
        } catch (t: Throwable) {
            Log.w(TAG, "switchCamera failed: ${t.message}")
        }
    }

    /** Main thread only (AndroidView factory). Safe before tracks exist. */
    fun attachRenderer(newRenderer: TextureViewVideoRenderer) {
        if (disposed) return
        val previous = renderer
        if (previous != null && previous !== newRenderer) {
            releaseRendererOnMain(previous)
        }
        renderer = newRenderer
        val eglCtx = eglBase?.eglBaseContext
        if (eglCtx == null) {
            Log.e(TAG, "attachRenderer aborted: EglBase context is null")
            return
        }
        if (initializedRenderer !== newRenderer) {
            try {
                newRenderer.init(eglCtx, object : RendererCommon.RendererEvents {
                    override fun onFirstFrameRendered() {
                        Log.d(TAG, "LIVE renderer first frame ($role)")
                        hasVideoFrame = true
                        if (role == LiveRtcRole.VIEWER && currentStatus.phase != LiveRtcPhase.LIVE) {
                            publishStatus(LiveRtcPhase.LIVE)
                        } else {
                            publishStatus(currentStatus.phase, currentStatus.errorCode, currentStatus.message)
                        }
                    }

                    override fun onFrameResolutionChanged(
                        videoWidth: Int,
                        videoHeight: Int,
                        rotation: Int
                    ) {
                        Log.d(TAG, "LIVE frame ${videoWidth}x$videoHeight rot=$rotation")
                    }
                })
                newRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                newRenderer.setMirror(role == LiveRtcRole.HOST && isFrontCamera)
                initializedRenderer = newRenderer
            } catch (t: Throwable) {
                Log.w(TAG, "attachRenderer init failed: ${t.message}", t)
                return
            }
        }
        bindRendererOnMain()
    }

    /** Main thread only (AndroidView onRelease). */
    fun detachRenderer(oldRenderer: TextureViewVideoRenderer) {
        if (renderer === oldRenderer) {
            renderer = null
        }
        releaseRendererOnMain(oldRenderer)
    }

    /**
     * Idempotent teardown: best-effort /live/close to the Worker, capturer
     * stop, PeerConnection close, renderer/factory/EGL release. The close
     * call runs on its own IO scope so leaving the room never waits on it.
     */
    fun dispose() {
        if (disposed) return
        disposed = true
        Log.d(TAG, "dispose() role=$role streamId=$streamId")

        val closingSessionId = sessionId
        val closingMids = publishedMids
        sessionId = null
        publishedMids = emptyList()
        if (!closingSessionId.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                client.closeQuietly(streamId, closingSessionId, closingMids)
            }
        }

        scope.cancel()

        val renderersReleased = CountDownLatch(1)
        val releaseUi = Runnable {
            try {
                renderer?.let { releaseRendererOnMain(it) }
                renderer = null
            } finally {
                renderersReleased.countDown()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            releaseUi.run()
        } else {
            mainHandler.post(releaseUi)
        }

        Thread {
            try {
                renderersReleased.await(350L, TimeUnit.MILLISECONDS)
            } catch (_: Throwable) {
            }
            cleanupMediaResources()
        }.start()
    }

    // ------------------------------------------------------------- HOST flow

    private suspend fun runHost(hasCameraPermission: Boolean, hasMicPermission: Boolean) {
        if (!hasCameraPermission && !hasMicPermission) {
            publishStatus(
                LiveRtcPhase.FALLBACK,
                errorCode = CODE_PERMISSION,
                message = "Camera/mic permission nahi hai — LIVE chat chal raha hai."
            )
            return
        }
        val factory = ensureFactory() ?: run {
            publishStatus(LiveRtcPhase.FALLBACK, message = fallbackMessage(null, role))
            return
        }

        // Preview first: capturer + sources exist before any network call, so
        // the host sees themselves even if publishing then fails.
        var cameraReady = false
        if (hasCameraPermission) {
            cameraReady = startCameraCapture(factory)
            if (!cameraReady) {
                Log.w(TAG, "Camera capture unavailable; publishing audio-only if possible")
            }
        }
        if (hasMicPermission) {
            try {
                audioSource = factory.createAudioSource(MediaConstraints())
            } catch (t: Throwable) {
                Log.w(TAG, "createAudioSource failed: ${t.message}")
                audioSource = null
            }
        }
        if (!cameraReady && audioSource == null) {
            publishStatus(
                LiveRtcPhase.FALLBACK,
                errorCode = CODE_PERMISSION,
                message = "Camera/mic start nahi ho saka — LIVE chat chal raha hai."
            )
            return
        }
        val partialNote = when {
            !cameraReady -> "Camera nahi chal raha — sirf awaz LIVE jayegi."
            audioSource == null -> "Mic nahi chal raha — viewers ko awaz nahi jayegi."
            else -> null
        }

        var attempt = 0
        while (!disposed) {
            attempt++
            var attemptSessionId: String? = null
            var attemptMids: List<String> = emptyList()
            try {
                val session = client.createSession(streamId, ROLE_HOST)
                attemptSessionId = session.sessionId
                // Record immediately so dispose() can close even an
                // in-flight publish session.
                sessionId = session.sessionId
                if (disposed) return
                val pc = createPeerConnection(factory, session.iceServers)
                    ?: throw LiveWorkerException(
                        0, LiveWorkerException.CODE_BAD_RESPONSE,
                        "Video engine start nahi ho saka."
                    )
                peerConnection = pc

                val tracks = mutableListOf<LiveTrackRef>()
                if (cameraReady) {
                    val vTrack = factory.createVideoTrack(HOST_VIDEO_TRACK_NAME, videoSource)
                    vTrack.setEnabled(cameraEnabledDesired)
                    localVideoTrack = vTrack
                    addSendOnlyTrack(pc, vTrack, isVideo = true)
                    postMain { bindRendererOnMain() }
                }
                val aSource = audioSource
                if (aSource != null) {
                    val aTrack = factory.createAudioTrack(HOST_AUDIO_TRACK_NAME, aSource)
                    aTrack.setEnabled(micEnabledDesired)
                    localAudioTrack = aTrack
                    addSendOnlyTrack(pc, aTrack, isVideo = false)
                }
                try {
                    audioDeviceModule?.setMicrophoneMute(!micEnabledDesired)
                } catch (_: Throwable) {
                }

                val offer = createOffer(pc)
                iceGatheringDeferred = CompletableDeferred()
                setLocalDescription(pc, offer)
                awaitIceGathering(pc)

                val localSdp = pc.localDescription?.description
                    ?: throw LiveWorkerException(
                        0, LiveWorkerException.CODE_BAD_RESPONSE,
                        "LIVE offer tayyar nahi ho saka."
                    )
                for (transceiver in pc.transceivers) {
                    val mid = transceiver.mid ?: continue
                    when (transceiver.mediaType) {
                        MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO ->
                            if (cameraReady) tracks.add(LiveTrackRef(mid, HOST_VIDEO_TRACK_NAME))
                        MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO ->
                            if (aSource != null) tracks.add(LiveTrackRef(mid, HOST_AUDIO_TRACK_NAME))
                        else -> Unit
                    }
                }
                if (tracks.isEmpty()) {
                    throw LiveWorkerException(
                        0, LiveWorkerException.CODE_BAD_RESPONSE,
                        "LIVE tracks tayyar nahi ho sake."
                    )
                }
                attemptMids = tracks.map { it.mid }
                publishedMids = attemptMids

                val answer = client.publish(streamId, session.sessionId, localSdp, tracks)
                setRemoteDescription(pc, answer, SessionDescription.Type.ANSWER)

                sessionId = session.sessionId
                publishedMids = attemptMids
                Log.d(TAG, "Host publishing: session=${session.sessionId} tracks=$tracks")
                publishStatus(LiveRtcPhase.LIVE, message = partialNote)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: LiveWorkerException) {
                Log.w(TAG, "Host publish attempt $attempt failed: ${e.code}/${e.statusCode} ${e.message}")
                teardownAttemptPeerConnection()
                if (!attemptSessionId.isNullOrBlank()) {
                    val sid = attemptSessionId
                    val mids = attemptMids
                    CoroutineScope(Dispatchers.IO).launch {
                        client.closeQuietly(streamId, sid, mids)
                    }
                }
                if (disposed) return
                if (isRetryable(e) && attempt < MAX_HOST_ATTEMPTS) {
                    publishStatus(LiveRtcPhase.CONNECTING)
                    delay(HOST_RETRY_DELAY_MS)
                    continue
                }
                // Publishing failed, but the host still sees their own preview
                // and the chat room keeps running.
                if (cameraReady) {
                    videoSource?.let { source ->
                        try {
                            val previewTrack =
                                factory.createVideoTrack(HOST_VIDEO_TRACK_NAME, source)
                            previewTrack.setEnabled(cameraEnabledDesired)
                            localVideoTrack = previewTrack
                            postMain { bindRendererOnMain() }
                        } catch (t: Throwable) {
                            Log.w(TAG, "Preview track recreate failed: ${t.message}")
                        }
                    }
                }
                publishStatus(
                    LiveRtcPhase.FALLBACK,
                    errorCode = e.code.ifBlank { null },
                    message = fallbackMessage(e, role)
                )
                return
            }
        }
    }

    // ----------------------------------------------------------- VIEWER flow

    private suspend fun runViewer() {
        var notPublishingAttempt = 0
        var networkAttempt = 0
        while (!disposed) {
            var attemptSessionId: String? = null
            try {
                val session = client.createSession(streamId, ROLE_VIEWER)
                attemptSessionId = session.sessionId
                // Record immediately so dispose() can close even an
                // in-flight subscribe session.
                sessionId = session.sessionId
                if (disposed) return
                val subscribed = client.subscribe(streamId, session.sessionId)
                Log.d(TAG, "Viewer subscribed: tracks=${subscribed.tracks}")

                val factory = ensureFactory() ?: run {
                    CoroutineScope(Dispatchers.IO).launch {
                        client.closeQuietly(streamId, session.sessionId, emptyList())
                    }
                    publishStatus(LiveRtcPhase.FALLBACK, message = fallbackMessage(null, role))
                    return
                }
                val pc = createPeerConnection(factory, session.iceServers)
                    ?: throw LiveWorkerException(
                        0, LiveWorkerException.CODE_BAD_RESPONSE,
                        "Video engine start nahi ho saka."
                    )
                peerConnection = pc

                setRemoteDescription(pc, subscribed.description, SessionDescription.Type.OFFER)
                publishedMids = pc.transceivers.mapNotNull { it.mid }
                // Tracks may already be on the transceivers before onTrack fires.
                syncRemoteVideoTrack(pc)
                val answer = createAnswer(pc)
                iceGatheringDeferred = CompletableDeferred()
                setLocalDescription(pc, answer)
                awaitIceGathering(pc)
                val localSdp = pc.localDescription?.description
                    ?: throw LiveWorkerException(
                        0, LiveWorkerException.CODE_BAD_RESPONSE,
                        "LIVE jawab tayyar nahi ho saka."
                    )
                client.renegotiate(streamId, session.sessionId, localSdp)

                sessionId = session.sessionId
                publishedMids = pc.transceivers.mapNotNull { it.mid }
                publishStatus(LiveRtcPhase.CONNECTING)
                startFirstFrameWatchdog()
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: LiveWorkerException) {
                if (disposed) return
                when {
                    e.isNotPublishing -> {
                        val attemptMids =
                            peerConnection?.transceivers?.mapNotNull { it.mid }.orEmpty()
                        teardownAttemptPeerConnection()
                        // Close the attempt session too: each retry mints
                        // a new SFU session against the daily cap, and
                        // an unclosed one leaks its viewer slot.
                        if (!attemptSessionId.isNullOrBlank()) {
                            val sid = attemptSessionId
                            CoroutineScope(Dispatchers.IO).launch {
                                client.closeQuietly(streamId, sid, attemptMids)
                            }
                        }
                        val retryDelay = viewerRetryDelayMs(notPublishingAttempt)
                        notPublishingAttempt++
                        if (retryDelay == null) {
                            Log.w(TAG, "Host still not publishing after retries; chat-room fallback")
                            publishStatus(
                                LiveRtcPhase.FALLBACK,
                                errorCode = e.code,
                                message = fallbackMessage(e, role)
                            )
                            return
                        }
                        publishStatus(
                            LiveRtcPhase.WAITING_FOR_HOST,
                            errorCode = e.code,
                            message = "Host video aa raha hai…"
                        )
                        delay(retryDelay)
                    }
                    isRetryable(e) && networkAttempt < MAX_VIEWER_NETWORK_RETRIES -> {
                        networkAttempt++
                        Log.w(TAG, "Viewer subscribe retry $networkAttempt: ${e.code}/${e.statusCode}")
                        val attemptMids =
                            peerConnection?.transceivers?.mapNotNull { it.mid }.orEmpty()
                        teardownAttemptPeerConnection()
                        if (!attemptSessionId.isNullOrBlank()) {
                            val sid = attemptSessionId
                            CoroutineScope(Dispatchers.IO).launch {
                                client.closeQuietly(streamId, sid, attemptMids)
                            }
                        }
                        publishStatus(LiveRtcPhase.CONNECTING)
                        delay(VIEWER_NETWORK_RETRY_DELAY_MS * networkAttempt)
                    }
                    else -> {
                        Log.w(TAG, "Viewer subscribe failed: ${e.code}/${e.statusCode} ${e.message}")
                        val attemptMids =
                            peerConnection?.transceivers?.mapNotNull { it.mid }.orEmpty()
                        teardownAttemptPeerConnection()
                        if (!attemptSessionId.isNullOrBlank()) {
                            val sid = attemptSessionId
                            CoroutineScope(Dispatchers.IO).launch {
                                client.closeQuietly(streamId, sid, attemptMids)
                            }
                        }
                        publishStatus(
                            LiveRtcPhase.FALLBACK,
                            errorCode = e.code.ifBlank { null },
                            message = fallbackMessage(e, role)
                        )
                        return
                    }
                }
            }
        }
    }

    /** If no frame arrives after subscribing, say so honestly but keep the PC. */
    private fun startFirstFrameWatchdog() {
        scope.launch {
            delay(FIRST_FRAME_TIMEOUT_MS)
            if (!disposed && !hasVideoFrame && currentStatus.phase == LiveRtcPhase.CONNECTING) {
                publishStatus(
                    LiveRtcPhase.FALLBACK,
                    message = "Host video nahi aa raha — LIVE chat chal raha hai."
                )
            }
        }
    }

    // ------------------------------------------------------------ WebRTC core

    private fun ensureFactory(): PeerConnectionFactory? {
        peerConnectionFactory?.let { return it }
        val eglCtx = eglBase?.eglBaseContext ?: return null
        return try {
            WebRtcCallManager.ensureFactoryInitialized(appContext)
            val adm = JavaAudioDeviceModule.builder(appContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            audioDeviceModule = adm
            val factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglCtx, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglCtx))
                .createPeerConnectionFactory()
            peerConnectionFactory = factory
            factory
        } catch (t: Throwable) {
            Log.e(TAG, "PeerConnectionFactory creation failed", t)
            null
        }
    }

    private fun createPeerConnection(
        factory: PeerConnectionFactory,
        iceServers: List<LiveIceServer>
    ): PeerConnection? {
        val rtcIceServers = iceServers.mapNotNull { server ->
            try {
                val builder = PeerConnection.IceServer.builder(server.urls)
                if (!server.username.isNullOrBlank()) builder.setUsername(server.username)
                if (!server.credential.isNullOrBlank()) builder.setPassword(server.credential)
                builder.createIceServer()
            } catch (t: Throwable) {
                Log.w(TAG, "Skipping bad ICE server ${server.urls}: ${t.message}")
                null
            }
        }
        val config = PeerConnection.RTCConfiguration(rtcIceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            // Non-trickle contract: gather once, send the complete SDP.
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
            tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
            iceTransportsType = PeerConnection.IceTransportsType.ALL
        }
        return factory.createPeerConnection(config, createPeerObserver())
    }

    private fun addSendOnlyTrack(pc: PeerConnection, track: MediaStreamTrack, isVideo: Boolean) {
        val sender = pc.addTrack(track, listOf(MEDIA_STREAM_ID))
        val transceiver = pc.transceivers.firstOrNull { it.sender?.track()?.id() == track.id() }
        try {
            transceiver?.direction = RtpTransceiver.RtpTransceiverDirection.SEND_ONLY
        } catch (t: Throwable) {
            Log.w(TAG, "Setting SEND_ONLY failed: ${t.message}")
        }
        val effectiveSender = sender ?: transceiver?.sender
        if (effectiveSender != null) {
            applySenderCaps(effectiveSender, isVideo)
        }
    }

    /** 720p-era budget caps: ~1.2 Mbps video, 64 kbps audio, 30 fps max. */
    private fun applySenderCaps(sender: RtpSender, isVideo: Boolean) {
        try {
            val params = sender.getParameters() ?: return
            params.encodings?.forEach { encoding ->
                encoding.maxBitrateBps =
                    if (isVideo) VIDEO_MAX_BITRATE_BPS else AUDIO_MAX_BITRATE_BPS
                if (isVideo) {
                    encoding.maxFramerate = MAX_CAPTURE_FPS
                }
            }
            sender.setParameters(params)
        } catch (t: Throwable) {
            Log.w(TAG, "applySenderCaps failed: ${t.message}")
        }
    }

    private fun startCameraCapture(factory: PeerConnectionFactory): Boolean {
        val eglCtx = eglBase?.eglBaseContext ?: return false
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
            if (devices.isEmpty()) continue
            val orderedDevices = devices.sortedByDescending { name ->
                try {
                    val front = enumerator.isFrontFacing(name)
                    if (isFrontCamera) front else !front
                } catch (_: Throwable) {
                    false
                }
            }
            for (deviceName in orderedDevices) {
                cleanupCameraCaptureResources()
                try {
                    val frontFacing = try {
                        enumerator.isFrontFacing(deviceName)
                    } catch (_: Throwable) {
                        false
                    }
                    val capturer = enumerator.createCapturer(deviceName, null) ?: continue
                    cameraCapturer = capturer
                    val textureHelper = SurfaceTextureHelper.create("TjLiveCaptureThread", eglCtx)
                    surfaceTextureHelper = textureHelper
                    val source = factory.createVideoSource(capturer.isScreencast)
                    videoSource = source
                    capturer.initialize(textureHelper, appContext, source.capturerObserver)
                    if (!startCaptureWithFallback(enumerator, deviceName, capturer)) {
                        Log.w(TAG, "$enumName startCapture failed on $deviceName")
                        cleanupCameraCaptureResources()
                        continue
                    }
                    isFrontCamera = frontFacing
                    postMain {
                        onCameraFacingChanged(frontFacing)
                        try {
                            if (initializedRenderer != null) renderer?.setMirror(frontFacing)
                        } catch (_: Throwable) {
                        }
                    }
                    Log.d(TAG, "LIVE camera capture via $enumName device=$deviceName front=$frontFacing")
                    return true
                } catch (t: Throwable) {
                    Log.w(TAG, "$enumName LIVE capture failed on $deviceName: ${t.message}")
                    cleanupCameraCaptureResources()
                }
            }
        }
        return false
    }

    private fun startCaptureWithFallback(
        enumerator: CameraEnumerator,
        deviceName: String,
        capturer: CameraVideoCapturer
    ): Boolean {
        val supportedSpecs = try {
            enumerator.getSupportedFormats(deviceName).orEmpty().map { fmt ->
                LiveCaptureFormatSpec(
                    width = fmt.width,
                    height = fmt.height,
                    maxFps = (fmt.framerate.max / 1000).coerceIn(10, MAX_CAPTURE_FPS)
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
        for ((width, height, fps) in selectLiveCaptureFormats(supportedSpecs)) {
            try {
                capturer.startCapture(width, height, fps)
                Log.d(TAG, "LIVE startCapture ${width}x$height@${fps}fps")
                return true
            } catch (e: Throwable) {
                Log.w(TAG, "LIVE startCapture ${width}x$height@$fps failed: ${e.message}")
            }
        }
        return false
    }

    private fun cleanupCameraCaptureResources() {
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

    private fun syncRemoteVideoTrack(pc: PeerConnection) {
        val videoRxTrack = try {
            pc.transceivers
                .asSequence()
                .filter { it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO }
                .mapNotNull { it.receiver?.track() as? VideoTrack }
                .firstOrNull()
        } catch (_: Throwable) {
            null
        }
        if (videoRxTrack != null) {
            handleRemoteTrack(videoRxTrack)
        }
    }

    private fun handleRemoteTrack(track: MediaStreamTrack) {
        when (track) {
            is AudioTrack -> {
                try {
                    track.setEnabled(true)
                } catch (_: Throwable) {
                }
                Log.d(TAG, "Remote LIVE audio track ${track.id()}")
            }
            is VideoTrack -> {
                try {
                    track.setEnabled(true)
                } catch (_: Throwable) {
                }
                if (remoteVideoTrack !== track) {
                    remoteVideoTrack = track
                    Log.d(TAG, "Remote LIVE video track ${track.id()}")
                    postMain { bindRendererOnMain() }
                }
            }
        }
    }

    private fun createPeerObserver() = object : PeerConnection.Observer {
        override fun onIceCandidate(candidate: IceCandidate?) {
            // Non-trickle: candidates ride inside the SDP we already sent.
        }

        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {
            Log.d(TAG, "ICE gathering: $newState")
            if (newState == PeerConnection.IceGatheringState.COMPLETE) {
                iceGatheringDeferred?.complete(Unit)
            }
        }

        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
            Log.d(TAG, "ICE connection: $newState")
            if (disposed) return
            when (newState) {
                PeerConnection.IceConnectionState.CONNECTED,
                PeerConnection.IceConnectionState.COMPLETED -> {
                    // Host: CONNECTING -> LIVE keeps any partial-media note;
                    // an ICE-failure FALLBACK (no error code) can recover.
                    if (role == LiveRtcRole.HOST && sessionId != null &&
                        (currentStatus.phase == LiveRtcPhase.CONNECTING ||
                            (currentStatus.phase == LiveRtcPhase.FALLBACK &&
                                currentStatus.errorCode == null))
                    ) {
                        publishStatus(
                            LiveRtcPhase.LIVE,
                            message = if (currentStatus.phase == LiveRtcPhase.CONNECTING) {
                                currentStatus.message
                            } else {
                                null
                            }
                        )
                    }
                }
                PeerConnection.IceConnectionState.FAILED -> {
                    if (currentStatus.phase == LiveRtcPhase.LIVE ||
                        currentStatus.phase == LiveRtcPhase.CONNECTING
                    ) {
                        publishStatus(
                            LiveRtcPhase.FALLBACK,
                            message = if (role == LiveRtcRole.HOST) {
                                "Video publish ruk gaya — LIVE chat chal raha hai."
                            } else {
                                "Host video nahi aa raha — LIVE chat chal raha hai."
                            }
                        )
                    }
                }
                else -> Unit
            }
        }

        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
            Log.d(TAG, "PeerConnection state: $newState")
            if (!disposed && newState == PeerConnection.PeerConnectionState.FAILED &&
                (currentStatus.phase == LiveRtcPhase.LIVE ||
                    currentStatus.phase == LiveRtcPhase.CONNECTING)
            ) {
                publishStatus(
                    LiveRtcPhase.FALLBACK,
                    message = if (role == LiveRtcRole.HOST) {
                        "Video publish ruk gaya — LIVE chat chal raha hai."
                    } else {
                        "Host video nahi aa raha — LIVE chat chal raha hai."
                    }
                )
            }
        }

        override fun onTrack(transceiver: RtpTransceiver?) {
            val track = transceiver?.receiver?.track() ?: return
            Log.d(TAG, "onTrack mid=${transceiver.mid} kind=${track.kind()}")
            handleRemoteTrack(track)
        }

        override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
            val track = receiver?.track() ?: return
            handleRemoteTrack(track)
        }

        override fun onAddStream(stream: MediaStream?) {
            stream?.videoTracks?.firstOrNull()?.let { handleRemoteTrack(it) }
        }

        override fun onSignalingChange(newState: PeerConnection.SignalingState?) {
            Log.d(TAG, "Signaling state: $newState")
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) {}
        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
        override fun onRemoveStream(stream: MediaStream?) {}
        override fun onDataChannel(dataChannel: DataChannel?) {}
        override fun onRenegotiationNeeded() {
            // The Worker contract drives negotiation; nothing to do here.
        }
    }

    // ------------------------------------------------------------ SDP helpers

    private suspend fun createOffer(pc: PeerConnection): SessionDescription =
        suspendCancellableCoroutine { cont ->
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
            }
            pc.createOffer(object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) {
                    if (!cont.isActive) return
                    if (desc == null) {
                        cont.resumeWithException(LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, "Offer khali aya."))
                    } else {
                        cont.resume(desc)
                    }
                }

                override fun onCreateFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(
                            LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, error ?: "Offer nahi ban saka.")
                        )
                    }
                }

                override fun onSetSuccess() {}
                override fun onSetFailure(error: String?) {}
            }, constraints)
        }

    private suspend fun createAnswer(pc: PeerConnection): SessionDescription =
        suspendCancellableCoroutine { cont ->
            pc.createAnswer(object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) {
                    if (!cont.isActive) return
                    if (desc == null) {
                        cont.resumeWithException(LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, "Jawab khali aya."))
                    } else {
                        cont.resume(desc)
                    }
                }

                override fun onCreateFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(
                            LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, error ?: "Jawab nahi ban saka.")
                        )
                    }
                }

                override fun onSetSuccess() {}
                override fun onSetFailure(error: String?) {}
            }, MediaConstraints())
        }

    private suspend fun setLocalDescription(pc: PeerConnection, desc: SessionDescription) {
        suspendCancellableCoroutine<Unit> { cont ->
            pc.setLocalDescription(object : SdpObserver {
                override fun onSetSuccess() {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onSetFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(
                            LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, error ?: "Local description set nahi hui.")
                        )
                    }
                }

                override fun onCreateSuccess(desc: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
            }, desc)
        }
    }

    private suspend fun setRemoteDescription(
        pc: PeerConnection,
        remote: LiveRemoteDescription,
        fallbackType: SessionDescription.Type
    ) {
        val type = runCatching {
            SessionDescription.Type.fromCanonicalForm(remote.type)
        }.getOrDefault(fallbackType)
        val desc = SessionDescription(type, remote.sdp)
        suspendCancellableCoroutine<Unit> { cont ->
            pc.setRemoteDescription(object : SdpObserver {
                override fun onSetSuccess() {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onSetFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(
                            LiveWorkerException(0, LiveWorkerException.CODE_BAD_RESPONSE, error ?: "Remote description set nahi hui.")
                        )
                    }
                }

                override fun onCreateSuccess(desc: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
            }, desc)
        }
    }

    /** Non-trickle wait: complete SDP, but never hang the room on gathering. */
    private suspend fun awaitIceGathering(pc: PeerConnection) {
        if (pc.iceGatheringState() == PeerConnection.IceGatheringState.COMPLETE) return
        val deferred = iceGatheringDeferred ?: return
        val completed = withTimeoutOrNull(ICE_GATHERING_TIMEOUT_MS) { deferred.await() }
        if (completed == null) {
            Log.w(TAG, "ICE gathering timed out; sending SDP with candidates so far")
        }
    }

    // -------------------------------------------------------------- teardown

    /** Closes only the PeerConnection + per-attempt tracks; sources/capturer stay. */
    private fun teardownAttemptPeerConnection() {
        try {
            peerConnection?.close()
            peerConnection?.dispose()
        } catch (_: Throwable) {
        }
        peerConnection = null
        try {
            localVideoTrack?.dispose()
        } catch (_: Throwable) {
        }
        localVideoTrack = null
        try {
            localAudioTrack?.dispose()
        } catch (_: Throwable) {
        }
        localAudioTrack = null
        remoteVideoTrack = null
        postMain {
            boundTrack?.let { track ->
                try {
                    renderer?.let { track.removeSink(it) }
                } catch (_: Throwable) {
                }
            }
            boundTrack = null
        }
    }

    private fun cleanupMediaResources() {
        teardownAttemptPeerConnection()
        cleanupCameraCaptureResources()
        try {
            audioSource?.dispose()
        } catch (_: Throwable) {
        }
        audioSource = null
        try {
            audioDeviceModule?.release()
        } catch (_: Throwable) {
        }
        audioDeviceModule = null
        try {
            peerConnectionFactory?.dispose()
        } catch (_: Throwable) {
        }
        peerConnectionFactory = null
        try {
            eglBase?.release()
        } catch (_: Throwable) {
        }
    }

    // --------------------------------------------------------------- renderer

    /** Main thread only. */
    private fun bindRendererOnMain() {
        if (disposed) return
        val targetRenderer = renderer ?: return
        if (initializedRenderer !== targetRenderer) return
        val track = if (role == LiveRtcRole.HOST) localVideoTrack else remoteVideoTrack
        if (track == null || boundTrack === track) return
        try {
            boundTrack?.removeSink(targetRenderer)
        } catch (_: Throwable) {
        }
        try {
            targetRenderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            targetRenderer.setMirror(role == LiveRtcRole.HOST && isFrontCamera)
            track.addSink(targetRenderer)
            boundTrack = track
            Log.d(TAG, "Bound LIVE ${track.kind()} track to renderer")
        } catch (t: Throwable) {
            Log.w(TAG, "Binding LIVE track to renderer failed: ${t.message}")
        }
    }

    /** Main thread only. */
    private fun releaseRendererOnMain(target: TextureViewVideoRenderer) {
        if (boundTrack != null) {
            try {
                boundTrack?.removeSink(target)
            } catch (_: Throwable) {
            }
            boundTrack = null
        }
        if (initializedRenderer === target) {
            initializedRenderer = null
        }
        try {
            target.release()
        } catch (_: Throwable) {
        }
    }

    // ---------------------------------------------------------------- status

    private fun publishStatus(
        phase: LiveRtcPhase,
        errorCode: String? = null,
        message: String? = null
    ) {
        val status = LiveRtcStatus(
            phase = phase,
            errorCode = errorCode,
            message = message,
            hasVideoFrame = hasVideoFrame
        )
        currentStatus = status
        postMain { onStatusChanged(status) }
    }

    private fun postMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            try {
                block()
            } catch (t: Throwable) {
                Log.w(TAG, "Main thread LIVE error: ${t.message}")
            }
        } else {
            mainHandler.post {
                try {
                    block()
                } catch (t: Throwable) {
                    Log.w(TAG, "Main thread LIVE error: ${t.message}")
                }
            }
        }
    }

    internal data class LiveCaptureFormatSpec(
        val width: Int,
        val height: Int,
        val maxFps: Int
    )

    internal companion object {
        const val TAG = "LiveRtcManager"
        const val ROLE_HOST = "host"
        const val ROLE_VIEWER = "viewer"
        const val HOST_VIDEO_TRACK_NAME = "video"
        const val HOST_AUDIO_TRACK_NAME = "audio"
        const val CODE_PERMISSION = "LIVE_PERMISSION"

        /** 720p cap for capture; sender bitrate/fps caps below keep data sane. */
        const val MAX_CAPTURE_WIDTH = 1280
        const val MAX_CAPTURE_HEIGHT = 720
        const val MAX_CAPTURE_FPS = 30
        const val VIDEO_MAX_BITRATE_BPS = 1_200_000
        const val AUDIO_MAX_BITRATE_BPS = 64_000

        const val ICE_GATHERING_TIMEOUT_MS = 4_000L
        const val FIRST_FRAME_TIMEOUT_MS = 20_000L
        const val MAX_HOST_ATTEMPTS = 2
        const val HOST_RETRY_DELAY_MS = 3_000L
        const val MAX_VIEWER_NETWORK_RETRIES = 3
        const val VIEWER_NETWORK_RETRY_DELAY_MS = 3_000L

        private const val MEDIA_STREAM_ID = "tj_live_stream"

        /**
         * Viewer subscribe retry schedule while the host has not published:
         * fast retries first (host is probably seconds behind), then slow
         * ones for a few minutes, then honest chat-room fallback.
         * Returns null when retries are exhausted.
         */
        internal fun viewerRetryDelayMs(attempt: Int): Long? = when {
            attempt < 6 -> 3_000L
            attempt < 15 -> 20_000L
            else -> null
        }

        /** Only transient failures earn a retry; budget/config/429 never do. */
        internal fun isRetryable(error: LiveWorkerException): Boolean =
            !error.isTerminalFallback &&
                (error.code == LiveWorkerException.CODE_NETWORK || error.statusCode >= 500)

        /** Honest Roman Urdu fallback text; the room itself never closes. */
        internal fun fallbackMessage(error: LiveWorkerException?, role: LiveRtcRole): String {
            val chatNote = "LIVE chat chal raha hai."
            return when {
                error == null ->
                    if (role == LiveRtcRole.HOST) {
                        "Video publish nahi ho raha — $chatNote"
                    } else {
                        "Host video nahi aa raha — $chatNote"
                    }
                error.code == LiveWorkerException.CODE_NOT_CONFIGURED ->
                    "Host video abhi available nahi hai — $chatNote"
                error.code == LiveWorkerException.CODE_BUDGET_EXHAUSTED ->
                    "Is waqt LIVE video ki free limit khatam hai — $chatNote"
                error.statusCode == 429 ->
                    "Bohat zyada requests ho gayi hain — host video abhi nahi aa raha, $chatNote"
                error.isNotPublishing ->
                    "Host video abhi start nahi hua — $chatNote"
                error.code == LiveWorkerException.CODE_NETWORK ->
                    "Network ki wajah se host video nahi aa raha — $chatNote"
                role == LiveRtcRole.HOST ->
                    "Video publish nahi ho raha — $chatNote"
                else ->
                    "Host video nahi aa raha — $chatNote"
            }
        }

        /**
         * Capture candidates capped at 1280x720 / 30 fps, preferring the
         * largest supported format inside the cap, with safe defaults behind.
         */
        internal fun selectLiveCaptureFormats(
            supportedFormats: List<LiveCaptureFormatSpec>
        ): List<Triple<Int, Int, Int>> {
            val rankedSupported = supportedFormats
                .filter { it.width in 320..MAX_CAPTURE_WIDTH && it.height in 240..MAX_CAPTURE_HEIGHT }
                .distinctBy { it.width to it.height }
                .sortedWith(
                    compareByDescending<LiveCaptureFormatSpec> { it.width * it.height }
                        .thenByDescending { it.maxFps }
                )
                .take(4)
                .map { Triple(it.width, it.height, it.maxFps.coerceIn(15, MAX_CAPTURE_FPS)) }
            val defaults = listOf(
                Triple(1280, 720, 30),
                Triple(960, 540, 30),
                Triple(640, 480, 30),
                Triple(640, 360, 24)
            )
            return (rankedSupported + defaults).distinct()
        }
    }
}

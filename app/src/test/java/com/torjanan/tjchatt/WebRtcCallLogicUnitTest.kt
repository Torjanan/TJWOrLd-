package com.torjanan.tjchatt

import com.torjanan.tjchatt.call.WebRtcCallManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.webrtc.RtpTransceiver

class WebRtcCallLogicUnitTest {

    @Test
    fun shouldBindSink_bindsWhenRendererAttachedBeforeTrackArrives() {
        val renderer = "remote_renderer_instance"
        val track1 = "remote_video_track_1"
        val track2 = "remote_video_track_2"

        // Before track arrives: never binds (and activeSink stays null)
        assertFalse(WebRtcCallManager.shouldBindSink(null, null, renderer, null))

        // When track arrives later for the same renderer: MUST bind!
        assertTrue(WebRtcCallManager.shouldBindSink(null, null, renderer, track1))

        // Already bound to the exact same renderer & track: skip duplicate addSink
        assertFalse(WebRtcCallManager.shouldBindSink(renderer, track1, renderer, track1))

        // Track replaced (e.g., renegotiation / ICE restart): MUST rebind!
        assertTrue(WebRtcCallManager.shouldBindSink(renderer, track1, renderer, track2))

        // Renderer recreated (e.g., AndroidView recreated): MUST rebind!
        val renderer2 = "remote_renderer_instance_2"
        assertTrue(WebRtcCallManager.shouldBindSink(renderer, track1, renderer2, track1))
    }

    @Test
    fun desiredVideoTransceiverDirection_handlesSendRecvAndRecvOnlyFallback() {
        assertEquals(
            RtpTransceiver.RtpTransceiverDirection.SEND_RECV,
            WebRtcCallManager.desiredVideoTransceiverDirection(
                isVideoCall = true,
                hasLocalVideoTrack = true
            )
        )
        // Video call without a track yet is still SEND_RECV so a late
        // camera can attach without callee-started renegotiation.
        assertEquals(
            RtpTransceiver.RtpTransceiverDirection.SEND_RECV,
            WebRtcCallManager.desiredVideoTransceiverDirection(
                isVideoCall = true,
                hasLocalVideoTrack = false
            )
        )
        assertEquals(
            RtpTransceiver.RtpTransceiverDirection.INACTIVE,
            WebRtcCallManager.desiredVideoTransceiverDirection(
                isVideoCall = false,
                hasLocalVideoTrack = false
            )
        )
    }

    @Test
    fun hasVideoMediaSection_detectsVideoMediaLineInSdp() {
        val videoOfferSdp = """
            v=0
            o=- 12345 2 IN IP4 127.0.0.1
            s=-
            t=0 0
            m=audio 9 UDP/TLS/RTP/SAVPF 111
            m=video 9 UDP/TLS/RTP/SAVPF 96
            a=sendrecv
        """.trimIndent()
        val audioOnlySdp = """
            v=0
            o=- 12345 2 IN IP4 127.0.0.1
            s=-
            t=0 0
            m=audio 9 UDP/TLS/RTP/SAVPF 111
            a=sendrecv
        """.trimIndent()

        assertTrue(WebRtcCallManager.hasVideoMediaSection(videoOfferSdp))
        assertFalse(WebRtcCallManager.hasVideoMediaSection(audioOnlySdp))
    }

    @Test
    fun evaluateRenegotiationAction_preventsDuplicateOrConflictingNegotiations() {
        // Not started or disposed -> ignore
        assertEquals(
            WebRtcCallManager.NegotiationAction.IGNORE,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = false,
                isCaller = true,
                offerStarted = false,
                remoteDescriptionSet = false,
                negotiationInProgress = false,
                isSignalingStable = true
            )
        )
        assertEquals(
            WebRtcCallManager.NegotiationAction.IGNORE,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = true,
                started = true,
                isCaller = true,
                offerStarted = true,
                remoteDescriptionSet = true,
                negotiationInProgress = false,
                isSignalingStable = true
            )
        )

        // Callee should never emit conflicting offerSdp writes under single-offerer signaling
        assertEquals(
            WebRtcCallManager.NegotiationAction.IGNORE,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = true,
                isCaller = false,
                offerStarted = false,
                remoteDescriptionSet = true,
                negotiationInProgress = false,
                isSignalingStable = true
            )
        )

        // Caller before initial createAndSendOffer() -> defer to initial offer
        assertEquals(
            WebRtcCallManager.NegotiationAction.DEFER_TO_INITIAL_OFFER,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = true,
                isCaller = true,
                offerStarted = false,
                remoteDescriptionSet = false,
                negotiationInProgress = false,
                isSignalingStable = true
            )
        )

        // Caller while another SDP negotiation is in progress / not stable -> queue single pending offer
        assertEquals(
            WebRtcCallManager.NegotiationAction.QUEUE_PENDING,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = true,
                isCaller = true,
                offerStarted = true,
                remoteDescriptionSet = true,
                negotiationInProgress = true,
                isSignalingStable = true
            )
        )
        assertEquals(
            WebRtcCallManager.NegotiationAction.QUEUE_PENDING,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = true,
                isCaller = true,
                offerStarted = true,
                remoteDescriptionSet = false,
                negotiationInProgress = false,
                isSignalingStable = false
            )
        )

        // Caller in stable post-answer state -> safely start renegotiation offer
        assertEquals(
            WebRtcCallManager.NegotiationAction.START_OFFER,
            WebRtcCallManager.evaluateRenegotiationAction(
                disposed = false,
                started = true,
                isCaller = true,
                offerStarted = true,
                remoteDescriptionSet = true,
                negotiationInProgress = false,
                isSignalingStable = true
            )
        )
    }

    @Test
    fun selectPreferredCaptureFormats_ranksVgaAndHdFirstAndExcludes4k() {
        val supported = listOf(
            WebRtcCallManager.CaptureFormatSpec(3840, 2160, 30),
            WebRtcCallManager.CaptureFormatSpec(1920, 1080, 30),
            WebRtcCallManager.CaptureFormatSpec(1280, 720, 30),
            WebRtcCallManager.CaptureFormatSpec(640, 480, 30),
            WebRtcCallManager.CaptureFormatSpec(176, 144, 15)
        )
        val ranked = WebRtcCallManager.selectPreferredCaptureFormats(supported)
        assertEquals(Triple(640, 480, 30), ranked.first())
        assertTrue(ranked.any { it.first == 1280 && it.second == 720 })
        assertFalse(ranked.any { it.first > 1280 || it.heightExceeds(720) })

        // Empty hardware format query still falls back to safe standard formats
        val fallbackOnly = WebRtcCallManager.selectPreferredCaptureFormats(emptyList())
        assertTrue(fallbackOnly.isNotEmpty())
        assertEquals(Triple(640, 480, 24), fallbackOnly.first())
    }

    @Test
    fun formatCallSummaryText_formatsMissedDeclinedCompletedAndCancelled() {
        assertEquals(
            "📹 Video Call • Missed",
            com.torjanan.tjchatt.data.repository.ChatAndCallRepository.formatCallSummaryText("video", "missed", 0)
        )
        assertEquals(
            "📞 Voice Call • Declined",
            com.torjanan.tjchatt.data.repository.ChatAndCallRepository.formatCallSummaryText("voice", "declined", 0)
        )
        assertEquals(
            "📹 Video Call • 01:05",
            com.torjanan.tjchatt.data.repository.ChatAndCallRepository.formatCallSummaryText("video", "ended", 65)
        )
        assertEquals(
            "📞 Voice Call • Cancelled",
            com.torjanan.tjchatt.data.repository.ChatAndCallRepository.formatCallSummaryText("voice", "ended", 0)
        )
    }

    @Test
    fun localizedCallLogText_rendersReaderLanguageAndPassesUnknownThrough() {
        val urdu = com.torjanan.tjchatt.core.stringsForLanguage("Urdu")
        assertEquals(
            "📹 ویڈیو کال • مسڈ",
            com.torjanan.tjchatt.core.localizedCallLogText("📹 Video Call • Missed", urdu)
        )
        assertEquals(
            "📞 وائس کال • 01:05",
            com.torjanan.tjchatt.core.localizedCallLogText("📞 Voice Call • 01:05", urdu)
        )
        assertEquals(
            "hello",
            com.torjanan.tjchatt.core.localizedCallLogText("hello", urdu)
        )
        // New notification/call-log strings exist in all five languages.
        for (lang in listOf("English", "Urdu", "Pashto", "Arabic", "Spanish")) {
            val strings = com.torjanan.tjchatt.core.stringsForLanguage(lang)
            assertTrue(strings.notifBodySentMessage.contains("%s"))
            assertTrue(strings.replySendFailedToast.isNotBlank())
            assertTrue(strings.callLogMissed.isNotBlank())
        }
    }

    private fun Triple<Int, Int, Int>.heightExceeds(maxHeight: Int): Boolean = second > maxHeight

    private fun acceptRemote(
        nowMs: Long = 100_000L,
        lastAcceptedAtMs: Long = 0L,
        acceptedCount: Int = 0,
        disposed: Boolean = false,
        isCaller: Boolean = true,
        negotiationInProgress: Boolean = false,
        isSignalingStable: Boolean = true
    ): Boolean = WebRtcCallManager.shouldAcceptRemoteRenegotiate(
        nowMs = nowMs,
        lastAcceptedAtMs = lastAcceptedAtMs,
        acceptedCount = acceptedCount,
        disposed = disposed,
        isCaller = isCaller,
        negotiationInProgress = negotiationInProgress,
        isSignalingStable = isSignalingStable
    )

    @Test
    fun remoteRenegotiate_firstRequestAcceptedThenCooldownLocks() {
        assertTrue(acceptRemote())
        // Inside the 10s cooldown: ignored, even 1ms before it ends.
        assertFalse(acceptRemote(nowMs = 100_000L, lastAcceptedAtMs = 100_000L))
        assertFalse(acceptRemote(nowMs = 109_999L, lastAcceptedAtMs = 100_000L))
        // Exactly at 10s the next restart may be accepted again.
        assertTrue(acceptRemote(nowMs = 110_000L, lastAcceptedAtMs = 100_000L))
    }

    @Test
    fun remoteRenegotiate_hardCapTenPerCall() {
        assertTrue(acceptRemote(acceptedCount = 9))
        assertFalse(acceptRemote(acceptedCount = 10))
        assertFalse(acceptRemote(acceptedCount = 25))
    }

    @Test
    fun remoteRenegotiate_ignoredWhileNegotiatingOrUnstableOrNotCaller() {
        assertFalse(acceptRemote(negotiationInProgress = true))
        assertFalse(acceptRemote(isSignalingStable = false))
        assertFalse(acceptRemote(isCaller = false))
        assertFalse(acceptRemote(disposed = true))
    }

    @Test
    fun controlMessage_oversizedPast256BytesOnly() {
        assertFalse(WebRtcCallManager.isControlMessageOversized(0))
        assertFalse(WebRtcCallManager.isControlMessageOversized(256))
        assertTrue(WebRtcCallManager.isControlMessageOversized(257))
        assertTrue(WebRtcCallManager.isControlMessageOversized(100_000))
    }
}

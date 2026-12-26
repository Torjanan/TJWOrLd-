package com.torjanan.tjchatt

import com.torjanan.tjchatt.live.LiveRtcManager
import com.torjanan.tjchatt.live.LiveRtcRole
import com.torjanan.tjchatt.live.LiveTrackRef
import com.torjanan.tjchatt.live.LiveWorkerClient
import com.torjanan.tjchatt.live.LiveWorkerException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * LIVE SFU client contract + RTC policy logic. Robolectric runner because
 * org.json parsing needs the real Android implementation, not the stub jar.
 */
@RunWith(RobolectricTestRunner::class)
class LiveRtcLogicUnitTest {

    // ------------------------------------------------------------ URL derive

    @Test
    fun deriveLiveUrl_buildsWorkerLiveRoutesFromTurnEndpoint() {
        val turnEndpoint = "https://tj-chatt.example.workers.dev/turn-credentials"
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/session",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_SESSION)
        )
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/publish",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_PUBLISH)
        )
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/subscribe",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_SUBSCRIBE)
        )
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/renegotiate",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_RENEGOTIATE)
        )
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/close",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_CLOSE)
        )
        assertEquals(
            "https://tj-chatt.example.workers.dev/live/kick",
            LiveWorkerClient.deriveLiveUrl(turnEndpoint, LiveWorkerClient.PATH_KICK)
        )
    }

    @Test
    fun deriveLiveUrl_blankOrInvalidEndpointStaysBlank() {
        assertEquals("", LiveWorkerClient.deriveLiveUrl("", LiveWorkerClient.PATH_SESSION))
        assertEquals(
            "",
            LiveWorkerClient.deriveLiveUrl("not a url", LiveWorkerClient.PATH_SESSION)
        )
    }

    // -------------------------------------------------------------- payloads

    @Test
    fun buildPublishPayload_carriesStreamSessionSdpAndTracks() {
        val sdp = "v=0\r\no=- 1 2 IN IP4 127.0.0.1\r\nm=video 9 UDP/TLS/RTP/SAVPF 96\r\n"
        val payload = LiveWorkerClient.buildPublishPayload(
            streamId = "stream123",
            sessionId = "sess456",
            sdp = sdp,
            tracks = listOf(
                LiveTrackRef(mid = "0", trackName = LiveRtcManager.HOST_VIDEO_TRACK_NAME),
                LiveTrackRef(mid = "1", trackName = LiveRtcManager.HOST_AUDIO_TRACK_NAME)
            )
        )
        // Round-trip through JSON text exactly like the HTTP body would.
        val parsed = JSONObject(payload.toString())
        assertEquals("stream123", parsed.getString("streamId"))
        assertEquals("sess456", parsed.getString("sessionId"))
        assertEquals(sdp, parsed.getString("sdp"))
        val tracks = parsed.getJSONArray("tracks")
        assertEquals(2, tracks.length())
        assertEquals("0", tracks.getJSONObject(0).getString("mid"))
        assertEquals("video", tracks.getJSONObject(0).getString("trackName"))
        assertEquals("1", tracks.getJSONObject(1).getString("mid"))
        assertEquals("audio", tracks.getJSONObject(1).getString("trackName"))
    }

    @Test
    fun buildKickPayload_carriesStreamAndTargetUidOnly() {
        val parsed = JSONObject(
            LiveWorkerClient.buildKickPayload(
                streamId = "stream123",
                targetUid = "viewer456"
            ).toString()
        )
        assertEquals("stream123", parsed.getString("streamId"))
        assertEquals("viewer456", parsed.getString("targetUid"))
        assertEquals(2, parsed.length())
    }

    // --------------------------------------------------------------- parsing

    @Test
    fun parseSession_readsSessionIdAndIceServersArrayUrls() {
        val session = LiveWorkerClient.parseSession(
            """
            {
              "sessionId": "abc123",
              "iceServers": [
                {"urls": ["stun:stun.cloudflare.com:3478"]},
                {"urls": ["turn:turn.cloudflare.com:3478"], "username": "u1", "credential": "c1"}
              ]
            }
            """.trimIndent()
        )
        assertEquals("abc123", session.sessionId)
        assertEquals(2, session.iceServers.size)
        assertEquals(listOf("stun:stun.cloudflare.com:3478"), session.iceServers[0].urls)
        assertNull(session.iceServers[0].username)
        assertEquals("u1", session.iceServers[1].username)
        assertEquals("c1", session.iceServers[1].credential)
    }

    @Test
    fun parseSession_acceptsStringUrlsAndMissingIceServers() {
        val stringUrls = LiveWorkerClient.parseSession(
            """{"sessionId":"s1","iceServers":[{"urls":"stun:stun.example.com:3478"}]}"""
        )
        assertEquals(listOf("stun:stun.example.com:3478"), stringUrls.iceServers[0].urls)

        val noIce = LiveWorkerClient.parseSession("""{"sessionId":"s2"}""")
        assertEquals("s2", noIce.sessionId)
        assertTrue(noIce.iceServers.isEmpty())
    }

    @Test
    fun parseSession_missingSessionIdIsTypedBadResponse() {
        try {
            LiveWorkerClient.parseSession("""{"iceServers":[]}""")
            fail("Expected LiveWorkerException")
        } catch (e: LiveWorkerException) {
            assertEquals(LiveWorkerException.CODE_BAD_RESPONSE, e.code)
        }
    }

    @Test
    fun parseSessionDescription_readsPublishAnswer() {
        val answer = LiveWorkerClient.parseSessionDescription(
            """{"sessionDescription":{"type":"answer","sdp":"v=0\r\nm=video 9\r\n"}}"""
        )
        assertEquals("answer", answer.type)
        assertTrue(answer.sdp.startsWith("v=0"))
    }

    @Test
    fun parseSubscribe_readsOfferAndTracks() {
        val result = LiveWorkerClient.parseSubscribe(
            """
            {
              "sessionDescription": {"type": "offer", "sdp": "v=0\r\nm=video 9\r\nm=audio 9\r\n"},
              "tracks": [
                {"mid": "0", "trackName": "video"},
                {"mid": "1", "trackName": "audio"}
              ]
            }
            """.trimIndent()
        )
        assertEquals("offer", result.description.type)
        assertEquals(2, result.tracks.size)
        assertEquals(LiveTrackRef("0", "video"), result.tracks[0])
        assertEquals(LiveTrackRef("1", "audio"), result.tracks[1])
    }

    @Test
    fun parseError_preservesWorkerCodeAndMessage() {
        val notPublishing = LiveWorkerClient.parseError(
            409,
            """{"code":"LIVE_NOT_PUBLISHING","error":"Host is not publishing yet"}"""
        )
        assertEquals(409, notPublishing.statusCode)
        assertEquals("LIVE_NOT_PUBLISHING", notPublishing.code)
        assertTrue(notPublishing.isNotPublishing)
        assertFalse(notPublishing.isTerminalFallback)

        val budget = LiveWorkerClient.parseError(
            403,
            """{"code":"LIVE_BUDGET_EXHAUSTED","error":"Free LIVE budget exhausted"}"""
        )
        assertTrue(budget.isTerminalFallback)

        val rateLimited = LiveWorkerClient.parseError(429, """{"error":"slow down"}""")
        assertEquals("", rateLimited.code)
        assertTrue(rateLimited.isTerminalFallback)

        val garbage = LiveWorkerClient.parseError(500, "<html>oops</html>")
        assertEquals(500, garbage.statusCode)
        assertEquals("", garbage.code)
        assertTrue(garbage.message.orEmpty().isNotBlank())
    }

    // ---------------------------------------------------------- retry policy

    @Test
    fun viewerRetryDelay_fastThenSlowThenStops() {
        assertEquals(3_000L, LiveRtcManager.viewerRetryDelayMs(0))
        assertEquals(3_000L, LiveRtcManager.viewerRetryDelayMs(5))
        assertEquals(20_000L, LiveRtcManager.viewerRetryDelayMs(6))
        assertEquals(20_000L, LiveRtcManager.viewerRetryDelayMs(14))
        assertNull(LiveRtcManager.viewerRetryDelayMs(15))
        assertNull(LiveRtcManager.viewerRetryDelayMs(100))
    }

    @Test
    fun isRetryable_onlyTransientFailuresRetry() {
        assertTrue(
            LiveRtcManager.isRetryable(
                LiveWorkerException(0, LiveWorkerException.CODE_NETWORK, "offline")
            )
        )
        assertTrue(LiveRtcManager.isRetryable(LiveWorkerException(502, "", "bad gateway")))
        assertFalse(
            LiveRtcManager.isRetryable(
                LiveWorkerException(503, LiveWorkerException.CODE_NOT_CONFIGURED, "nope")
            )
        )
        assertFalse(
            LiveRtcManager.isRetryable(
                LiveWorkerException(403, LiveWorkerException.CODE_BUDGET_EXHAUSTED, "nope")
            )
        )
        assertFalse(LiveRtcManager.isRetryable(LiveWorkerException(429, "", "slow down")))
        assertFalse(
            LiveRtcManager.isRetryable(
                LiveWorkerException(409, LiveWorkerException.CODE_NOT_PUBLISHING, "wait")
            )
        )
    }

    @Test
    fun fallbackMessage_isHonestAndKeepsChatRoom() {
        val codes = listOf(
            LiveWorkerException(503, LiveWorkerException.CODE_NOT_CONFIGURED, "x"),
            LiveWorkerException(403, LiveWorkerException.CODE_BUDGET_EXHAUSTED, "x"),
            LiveWorkerException(429, "", "x"),
            LiveWorkerException(409, LiveWorkerException.CODE_NOT_PUBLISHING, "x"),
            LiveWorkerException(0, LiveWorkerException.CODE_NETWORK, "x"),
            null
        )
        for (role in LiveRtcRole.entries) {
            for (error in codes) {
                val message = LiveRtcManager.fallbackMessage(error, role)
                assertTrue(message.isNotBlank())
                assertTrue("chat room note missing: $message", message.contains("chat"))
                assertFalse(message.contains("coming soon", ignoreCase = true))
            }
        }
    }

    // ------------------------------------------------------------- media caps

    @Test
    fun mediaCaps_stayInside720pBudget() {
        assertEquals(1280, LiveRtcManager.MAX_CAPTURE_WIDTH)
        assertEquals(720, LiveRtcManager.MAX_CAPTURE_HEIGHT)
        assertTrue(LiveRtcManager.MAX_CAPTURE_FPS <= 30)
        assertTrue(LiveRtcManager.VIDEO_MAX_BITRATE_BPS <= 1_200_000)
        assertTrue(LiveRtcManager.AUDIO_MAX_BITRATE_BPS in 16_000..128_000)
        assertTrue(LiveRtcManager.ICE_GATHERING_TIMEOUT_MS in 1_000L..10_000L)
    }

    @Test
    fun selectLiveCaptureFormats_capsAt720pAndPrefersLargest() {
        val formats = LiveRtcManager.selectLiveCaptureFormats(
            listOf(
                LiveRtcManager.LiveCaptureFormatSpec(1920, 1080, 30),
                LiveRtcManager.LiveCaptureFormatSpec(1280, 720, 30),
                LiveRtcManager.LiveCaptureFormatSpec(640, 480, 30),
                LiveRtcManager.LiveCaptureFormatSpec(3840, 2160, 60)
            )
        )
        assertTrue(formats.isNotEmpty())
        assertEquals(Triple(1280, 720, 30), formats.first())
        formats.forEach { (width, height, fps) ->
            assertTrue("width cap: $width", width <= LiveRtcManager.MAX_CAPTURE_WIDTH)
            assertTrue("height cap: $height", height <= LiveRtcManager.MAX_CAPTURE_HEIGHT)
            assertTrue("fps cap: $fps", fps <= LiveRtcManager.MAX_CAPTURE_FPS)
        }
    }

    @Test
    fun selectLiveCaptureFormats_emptySupportedStillHasSafeDefaults() {
        val formats = LiveRtcManager.selectLiveCaptureFormats(emptyList())
        assertTrue(formats.isNotEmpty())
        assertTrue(formats.all { it.first <= 1280 && it.second <= 720 && it.third <= 30 })
    }
}

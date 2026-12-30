package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.TjNotificationHelper
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.core.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaHdAndInboxUnitTest {

    @Test
    fun `hd photo encoding profile increases dimension and quality for cloudinary`() {
        val standard = ImageUtils.encodingProfile(hd = false)
        val hd = ImageUtils.encodingProfile(hd = true)

        assertFalse(standard.hd)
        assertTrue(hd.hd)
        assertEquals(1080, standard.maxDimensionPx)
        assertEquals(1600, hd.maxDimensionPx)
        assertTrue(hd.startQuality > standard.startQuality)
    }

    @Test
    fun `legacy media share reuses url reuploads base64 and skips empty`() {
        val url = "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/u1/a.jpg"
        assertEquals(
            com.torjanan.tjchatt.core.LegacyMediaAction.USE_URL,
            ImageUtils.legacyMediaAction(url, "aGVsbG8=")
        )
        assertEquals(
            com.torjanan.tjchatt.core.LegacyMediaAction.REUPLOAD_BASE64,
            ImageUtils.legacyMediaAction("", "aGVsbG8=")
        )
        assertEquals(
            com.torjanan.tjchatt.core.LegacyMediaAction.REUPLOAD_BASE64,
            ImageUtils.legacyMediaAction("not a url", "aGVsbG8=")
        )
        assertEquals(
            com.torjanan.tjchatt.core.LegacyMediaAction.NONE,
            ImageUtils.legacyMediaAction("", "")
        )
        assertEquals(
            com.torjanan.tjchatt.core.LegacyMediaAction.NONE,
            ImageUtils.legacyMediaAction(null, null)
        )
    }

    @Test
    fun `cloudinary image url lock accepts only tj chatt images shape`() {
        assertTrue(
            ImageUtils.isCloudinaryImageUrl(
                "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/u1/a.jpg"
            )
        )
        assertFalse(ImageUtils.isCloudinaryImageUrl("https://evil.example.com/a.jpg"))
        assertFalse(
            ImageUtils.isCloudinaryImageUrl(
                "https://res.cloudinary.com/demo/image/upload/v1/other/a.jpg"
            )
        )
        assertFalse(
            ImageUtils.isCloudinaryImageUrl(
                "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/images/u1/a.jpg"
            )
        )
        assertFalse(ImageUtils.isCloudinaryImageUrl(""))
        assertFalse(ImageUtils.isCloudinaryImageUrl(null))
    }

    @Test
    fun `chat video payload round-trips cleanly and sanitizes pipe delimiters`() {
        // Real shape: signed upload under tj_chatt/videos/<uid>/..., with
        // the derived so_1,f_jpg thumbnail frame.
        val videoUrl =
            "https://res.cloudinary.com/demo/video/upload/v123/tj_chatt/videos/u1/cmsg_1/video.mp4"
        val thumbUrl =
            "https://res.cloudinary.com/demo/video/upload/so_1,f_jpg/v123/tj_chatt/videos/u1/cmsg_1/video.jpg"
        val encoded = VideoUtils.encodeChatVideoText(
            videoUrl = videoUrl,
            thumbnailUrl = thumbUrl,
            durationMs = 45_000L,
            hd = true,
            caption = "Check | this\nHD clip"
        )

        assertTrue(encoded.length <= 2000)
        val parsed = VideoUtils.parseChatVideoText(encoded)
        assertNotNull(parsed)
        assertTrue(parsed!!.hd)
        assertEquals(45_000L, parsed.durationMs)
        assertEquals(videoUrl, parsed.videoUrl)
        assertEquals(thumbUrl, parsed.thumbnailUrl)
        assertEquals("Check / this HD clip", parsed.caption)
    }

    @Test
    fun `chat video parser rejects plain text and non-https urls`() {
        assertNull(VideoUtils.parseChatVideoText("Hello there!"))
        assertNull(
            VideoUtils.parseChatVideoText("[TJ_VIDEO]|1|1000|https://img|http://insecure.mp4|test")
        )
    }

    @Test
    fun `chat video parser treats foreign host payload as plain text`() {
        val realVideo =
            "https://res.cloudinary.com/demo/video/upload/v123/tj_chatt/videos/u1/cmsg_1/video.mp4"
        // Foreign video host: no card, no thumbnail load.
        assertNull(
            VideoUtils.parseChatVideoText(
                "[TJ_VIDEO]|1|1000|https://evil.example/thumb.jpg|https://evil.example/video.mp4|hi"
            )
        )
        // Foreign thumbnail host with a real video: still no card.
        assertNull(
            VideoUtils.parseChatVideoText(
                "[TJ_VIDEO]|1|1000|https://evil.example/thumb.jpg|$realVideo|hi"
            )
        )
        // Cloudinary host but outside tj_chatt/videos/: no card.
        assertNull(
            VideoUtils.parseChatVideoText(
                "[TJ_VIDEO]|1|1000||https://res.cloudinary.com/demo/video/upload/v123/other/video.mp4|hi"
            )
        )
        // Host-suffix trick: no card.
        assertNull(
            VideoUtils.parseChatVideoText(
                "[TJ_VIDEO]|1|1000||https://res.cloudinary.com.evil.example/demo/video/upload/v123/tj_chatt/videos/u1/x/video.mp4|hi"
            )
        )
        // Real payload with empty thumbnail still parses.
        assertNotNull(
            VideoUtils.parseChatVideoText("[TJ_VIDEO]|0|1000||$realVideo|hi")
        )
    }

    @Test
    fun `resolution formatter labels 4k 1080p 720p and standard dimensions`() {
        assertEquals("4K (3840×2160)", VideoUtils.formatResolution(3840, 2160))
        assertEquals("1080p HD", VideoUtils.formatResolution(1080, 1920))
        assertEquals("720p HD", VideoUtils.formatResolution(1280, 720))
        assertEquals("640×480", VideoUtils.formatResolution(640, 480))
        assertEquals("", VideoUtils.formatResolution(0, 1080))
    }

    @Test
    fun `forged call accept action without intent token is dropped`() {
        val callLink = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "call",
                "call_id" to "call_123",
                "notif_target" to "caller_1",
                "recipient_id" to "callee_2",
                "call_action" to "accept"
            )
        )
        assertNotNull(callLink)
        assertEquals("call", callLink!!.type)
        assertEquals("call_123", callLink.callId)
        assertEquals("caller_1", callLink.targetId)
        assertEquals("callee_2", callLink.recipientId)
        assertEquals("", callLink.action) // no stamped token = untrusted
    }

    @Test
    fun `localized strings provide inbox and universe labels across languages`() {
        assertEquals("Inbox", stringsForLanguage("English").tabInbox)
        assertEquals("Citizens", stringsForLanguage("English").tabExplore)
        assertEquals("Create", stringsForLanguage("English").tabCreate)
        assertEquals("Calls", stringsForLanguage("English").tabCalls)
        assertEquals("Favourites", stringsForLanguage("English").savedPosts)

        assertEquals("ان باکس", stringsForLanguage("Urdu").tabInbox)
        assertTrue(stringsForLanguage("Urdu").tabExplore.isNotBlank())
        assertEquals("انباکس", stringsForLanguage("Pashto").tabInbox)
        assertTrue(stringsForLanguage("Pashto").tabExplore.isNotBlank())
        assertEquals("الوارد", stringsForLanguage("Arabic").tabInbox)
        assertTrue(stringsForLanguage("Arabic").tabExplore.isNotBlank())
        assertEquals("Buzón", stringsForLanguage("Spanish").tabInbox)
        assertTrue(stringsForLanguage("Spanish").tabExplore.isNotBlank())
    }
}

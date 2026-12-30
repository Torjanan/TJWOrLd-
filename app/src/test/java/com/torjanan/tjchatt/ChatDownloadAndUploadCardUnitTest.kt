package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.ui.components.chatMessageDownloadRequest
import com.torjanan.tjchatt.ui.components.tjUploadBytesLabel
import com.torjanan.tjchatt.ui.components.tjUploadEasyStage
import com.torjanan.tjchatt.ui.components.tjUploadPercent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatDownloadAndUploadCardUnitTest {

    // ---- Chat download: visible pill for exactly the media shown ----

    @Test
    fun `chat video message offers a video download`() {
        val text = VideoUtils.encodeChatVideoText(
            videoUrl = "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/u1/x/video.mp4",
            thumbnailUrl = "https://res.cloudinary.com/demo/video/upload/so_1,f_jpg/v1/tj_chatt/videos/u1/x/video.jpg",
            durationMs = 12_000L,
            caption = "hello"
        )
        val request = chatMessageDownloadRequest(
            ChatMessage(senderName = "Abdul", text = text, messageType = "text")
        )
        assertEquals(TjDownloadKind.VIDEO, request?.kind)
        assertEquals(
            "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/u1/x/video.mp4",
            request?.url
        )
        assertEquals("TJCHATT_Abdul_video", request?.suggestedName)
    }

    @Test
    fun `chat photo and voice messages offer their own downloads`() {
        val photo = chatMessageDownloadRequest(
            ChatMessage(
                senderName = "Abdul",
                messageType = "text",
                photoUrl = "https://res.cloudinary.com/demo/image/upload/v1/a.jpg"
            )
        )
        assertEquals(TjDownloadKind.IMAGE, photo?.kind)

        val voice = chatMessageDownloadRequest(
            ChatMessage(
                senderName = "Abdul",
                messageType = "voice_note",
                audioUrl = "https://res.cloudinary.com/demo/video/upload/v1/a.m4a"
            )
        )
        assertEquals(TjDownloadKind.AUDIO, voice?.kind)
        assertEquals("TJCHATT_Abdul_voice", voice?.suggestedName)
    }

    @Test
    fun `plain text call log and empty media offer no download`() {
        assertNull(
            chatMessageDownloadRequest(
                ChatMessage(senderName = "Abdul", text = "salam", messageType = "text")
            )
        )
        assertNull(
            chatMessageDownloadRequest(
                ChatMessage(senderName = "Abdul", text = "Missed call", messageType = "call_log")
            )
        )
        assertNull(
            chatMessageDownloadRequest(
                ChatMessage(senderName = "Abdul", messageType = "voice_note")
            )
        )
        // A video payload smuggled into a non-text type is not shown as a
        // video in the bubble, so it must not gain a download either.
        val smuggled = VideoUtils.encodeChatVideoText(
            videoUrl = "https://res.cloudinary.com/demo/video/upload/v1/a.mp4"
        )
        assertNull(
            chatMessageDownloadRequest(
                ChatMessage(senderName = "Abdul", text = smuggled, messageType = "call_log")
            )
        )
    }

    // ---- Premium uploading card labels ----

    @Test
    fun `upload percent is clamped for the big number`() {
        assertEquals(0, tjUploadPercent(-0.5f))
        assertEquals(0, tjUploadPercent(0f))
        assertEquals(42, tjUploadPercent(0.42f))
        assertEquals(100, tjUploadPercent(1f))
        assertEquals(100, tjUploadPercent(1.4f))
    }

    @Test
    fun `upload stage label is easy and never blank`() {
        assertEquals(
            "Uploading HD video",
            tjUploadEasyStage("Uploading HD video...", "Uploading your video")
        )
        assertEquals(
            "Uploading your Reel",
            tjUploadEasyStage("", "Uploading your Reel")
        )
        assertEquals(
            "Uploading your Story",
            tjUploadEasyStage(null, "Uploading your Story")
        )
    }

    @Test
    fun `upload bytes label shows sent of total`() {
        assertEquals("", tjUploadBytesLabel(10L, 0L))
        assertEquals(
            "5.0 MB of 10.0 MB",
            tjUploadBytesLabel(5L * 1024 * 1024, 10L * 1024 * 1024)
        )
        // A lying counter can never show more sent than the total.
        assertEquals(
            "10.0 MB of 10.0 MB",
            tjUploadBytesLabel(99L * 1024 * 1024, 10L * 1024 * 1024)
        )
    }
}

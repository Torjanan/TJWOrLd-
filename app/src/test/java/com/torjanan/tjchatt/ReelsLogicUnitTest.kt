package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.TjNotificationHelper
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.LikedReel
import com.torjanan.tjchatt.data.model.ReelComment
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.repository.ReelsRepository
import com.torjanan.tjchatt.ui.screens.formatCompactCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReelsLogicUnitTest {

    @Test
    fun validateReelMetadata_enforcesSizeAndThreeMinuteDurationCap() {
        assertNotNull(VideoUtils.validateReelMetadata(fileSizeBytes = 0L, durationMs = 10_000L))
        assertNotNull(VideoUtils.validateReelMetadata(fileSizeBytes = -5L, durationMs = 10_000L))
        assertNotNull(
            VideoUtils.validateReelMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES + 1L,
                durationMs = 10_000L
            )
        )
        assertNotNull(VideoUtils.validateReelMetadata(fileSizeBytes = 2_048L, durationMs = -1L))
        assertNotNull(
            VideoUtils.validateReelMetadata(
                fileSizeBytes = 2_048L,
                durationMs = VideoUtils.MAX_REEL_DURATION_MS + 1L
            )
        )

        assertNull(
            VideoUtils.validateReelMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES,
                durationMs = VideoUtils.MAX_REEL_DURATION_MS
            )
        )
        assertNull(
            VideoUtils.validateReelMetadata(
                fileSizeBytes = 3_145_728L,
                durationMs = 45_000L
            )
        )
    }

    @Test
    fun validateReelVideoSelection_acceptsVideoMimeAndRejectsNonVideoFiles() {
        assertNull(VideoUtils.validateReelVideoSelection("video/mp4", "clip.mp4"))
        assertNull(VideoUtils.validateReelVideoSelection("video/quicktime", "reel.mov"))
        assertNull(VideoUtils.validateReelVideoSelection("video/webm", "clip.webm"))
        assertNull(VideoUtils.validateReelVideoSelection("video/x-matroska", "clip.mkv"))
        assertNull(VideoUtils.validateReelVideoSelection("video/3gpp", "clip.3gp"))
        assertNull(VideoUtils.validateReelVideoSelection("application/octet-stream", "download.mp4"))
        assertNull(VideoUtils.validateReelVideoSelection(null, "camera_clip.mov"))
        assertNull(VideoUtils.validateReelVideoSelection(null, "document_uri_without_extension"))

        assertNotNull(VideoUtils.validateReelVideoSelection("image/jpeg", "photo.jpg"))
        assertNotNull(VideoUtils.validateReelVideoSelection("image/png", "cover.png"))
        assertNotNull(VideoUtils.validateReelVideoSelection("audio/mpeg", "song.mp3"))
        assertNotNull(VideoUtils.validateReelVideoSelection("application/pdf", "notes.pdf"))
        assertNotNull(VideoUtils.validateReelVideoSelection("application/octet-stream", "notes.pdf"))
        assertNotNull(VideoUtils.validateReelVideoSelection(null, "photo.jpg"))
    }

    @Test
    fun formatMusicLabel_handlesTrackArtistTitleOnlyAndOriginalAudioFallback() {
        val withBoth = ReelItem(
            authorName = "Tariq Jan",
            musicTitle = "Emerald Breeze",
            musicArtist = "TJ Studio"
        )
        assertEquals("Emerald Breeze — TJ Studio", ReelsRepository.formatMusicLabel(withBoth))

        val titleOnly = ReelItem(
            authorName = "Tariq Jan",
            musicTitle = "Midnight Drive"
        )
        assertEquals("Midnight Drive • Tariq Jan", ReelsRepository.formatMusicLabel(titleOnly))

        val original = ReelItem(authorName = "Amina")
        assertEquals("Original Audio • Amina", ReelsRepository.formatMusicLabel(original))

        val blankAuthor = ReelItem()
        assertEquals("Original Audio • TJ Creator", ReelsRepository.formatMusicLabel(blankAuthor))
    }

    @Test
    fun reelModelsAndCompactCount_retainExpectedDefaultsAndFormatting() {
        val reel = ReelItem(
            id = "reel_abc123",
            authorId = "uid_1",
            authorName = "Tariq Jan",
            authorHandle = "@tariq",
            caption = "Evening reel #tj",
            musicTitle = "Horizon",
            musicArtist = "Vibe",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/uid_1/reel_abc123/video.mp4",
            durationMs = 30_000L,
            likesCount = 1_500L,
            commentsCount = 42L,
            sharesCount = 9L
        )
        val comment = ReelComment(
            id = "rcmt_1",
            reelId = reel.id,
            authorId = "uid_2",
            authorName = "Sara",
            authorHandle = "@sara",
            text = "Clean transitions!"
        )
        val liked = LikedReel(reelId = reel.id)

        assertEquals("Evening reel #tj", reel.caption)
        assertEquals("Horizon", reel.musicTitle)
        assertEquals("Vibe", reel.musicArtist)
        assertEquals("rcmt_1", comment.id)
        assertEquals(reel.id, liked.reelId)

        assertEquals("0", formatCompactCount(0L))
        assertEquals("999", formatCompactCount(999L))
        assertEquals("1.5K", formatCompactCount(1_500L))
        assertEquals("2.3M", formatCompactCount(2_300_000L))
    }

    @Test
    fun parseNotificationExtras_handlesReelLikeAndReelCommentDeepLinks() {
        val likeLink = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "type" to "reel_like",
                "targetId" to "reel_789",
                "recipient_id" to "uid_creator"
            )
        )
        assertEquals("reel_like", likeLink?.type)
        assertEquals("reel_789", likeLink?.targetId)
        assertEquals("uid_creator", likeLink?.recipientId)

        val commentLink = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "reel_comment",
                "notif_target" to "reel_999",
                "recipientId" to "uid_creator_2"
            )
        )
        assertEquals("reel_comment", commentLink?.type)
        assertEquals("reel_999", commentLink?.targetId)
        assertEquals("uid_creator_2", commentLink?.recipientId)
    }
}

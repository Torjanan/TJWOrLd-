package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.Story
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StoriesLogicUnitTest {

    @Test
    fun validateStoryVideoMetadata_enforcesSizeAndThreeMinuteDurationCap() {
        assertNotNull(VideoUtils.validateStoryVideoMetadata(fileSizeBytes = 0L, durationMs = 10_000L))
        assertNotNull(VideoUtils.validateStoryVideoMetadata(fileSizeBytes = -1L, durationMs = 10_000L))
        assertNotNull(
            VideoUtils.validateStoryVideoMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES + 1L,
                durationMs = 10_000L
            )
        )
        assertNotNull(VideoUtils.validateStoryVideoMetadata(fileSizeBytes = 4_096L, durationMs = -1L))
        assertNotNull(
            VideoUtils.validateStoryVideoMetadata(
                fileSizeBytes = 4_096L,
                durationMs = VideoUtils.MAX_STORY_DURATION_MS + 1L
            )
        )

        assertNull(
            VideoUtils.validateStoryVideoMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES,
                durationMs = VideoUtils.MAX_STORY_DURATION_MS
            )
        )
        assertNull(
            VideoUtils.validateStoryVideoMetadata(
                fileSizeBytes = 2_097_152L,
                durationMs = 15_000L
            )
        )
    }

    @Test
    fun storyModel_preservesVideoAndLegacyFields() {
        val videoStory = Story(
            id = "story_vid123",
            authorId = "uid_1",
            authorName = "Alice Khan",
            caption = "",
            backgroundHex = "#0E9F4C",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/uid_1/story_vid123/video.mp4",
            thumbnailUrl = "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/videos/uid_1/story_vid123/thumbnail.jpg",
            storagePath = "tj_chatt/videos/uid_1/story_vid123/video",
            mimeType = "video/mp4",
            fileSizeBytes = 1_048_576L,
            durationMs = 12_500L,
            visibility = "public",
            viewersCount = 3L
        )
        assertEquals("story_vid123", videoStory.id)
        assertEquals("video/mp4", videoStory.mimeType)
        assertEquals(12_500L, videoStory.durationMs)
        assertEquals(3L, videoStory.viewersCount)

        val textStory = Story(
            id = "story_txt1",
            authorId = "uid_1",
            authorName = "Alice Khan",
            caption = "Sunny morning!"
        )
        assertEquals("", textStory.videoUrl)
        assertEquals("", textStory.photoBase64)
        assertEquals(0L, textStory.durationMs)
    }
}

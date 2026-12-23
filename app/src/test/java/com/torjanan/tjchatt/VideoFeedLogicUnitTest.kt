package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.TjNotificationHelper
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.LikedVideo
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import com.torjanan.tjchatt.data.repository.XkiroAiClient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStream

class VideoFeedLogicUnitTest {

    @Test
    fun mapMimeTypeToExtension_supportsAllowedTypesAndFallsBackToMp4() {
        assertEquals("video/mp4" to "mp4", VideoUtils.mapMimeTypeToExtension("video/mp4"))
        assertEquals("video/mp4" to "mp4", VideoUtils.mapMimeTypeToExtension(" VIDEO/MP4 "))
        assertEquals("video/quicktime" to "mov", VideoUtils.mapMimeTypeToExtension("video/quicktime"))
        assertEquals("video/webm" to "webm", VideoUtils.mapMimeTypeToExtension("video/webm"))
        assertEquals("video/x-matroska" to "mkv", VideoUtils.mapMimeTypeToExtension("video/x-matroska"))
        assertEquals("video/x-matroska" to "mkv", VideoUtils.mapMimeTypeToExtension("video/mkv"))
        assertEquals("video/3gpp" to "3gp", VideoUtils.mapMimeTypeToExtension("video/3gpp"))
        assertEquals("video/x-m4v" to "m4v", VideoUtils.mapMimeTypeToExtension("video/x-m4v"))
        assertEquals("video/mp4" to "mp4", VideoUtils.mapMimeTypeToExtension(null))
        assertEquals("video/mp4" to "mp4", VideoUtils.mapMimeTypeToExtension("application/octet-stream"))
    }

    @Test
    fun validateVideoMetadata_enforcesSizeAndDurationLimits() {
        assertNotNull(VideoUtils.validateVideoMetadata(fileSizeBytes = 0L, durationMs = 5_000L))
        assertNotNull(VideoUtils.validateVideoMetadata(fileSizeBytes = -1L, durationMs = 5_000L))
        assertNotNull(
            VideoUtils.validateVideoMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES + 1L,
                durationMs = 5_000L
            )
        )

        assertNull(
            VideoUtils.validateVideoMetadata(
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES,
                durationMs = VideoUtils.MAX_VIDEO_DURATION_MS
            )
        )

        assertNotNull(VideoUtils.validateVideoMetadata(fileSizeBytes = 1_024L, durationMs = -10L))
        assertNotNull(
            VideoUtils.validateVideoMetadata(
                fileSizeBytes = 1_024L,
                durationMs = VideoUtils.MAX_VIDEO_DURATION_MS + 1L
            )
        )
    }

    @Test
    fun formatVideoDuration_formatsSecondsMinutesAndHours() {
        assertEquals("0:00", VideoUtils.formatVideoDuration(0L))
        assertEquals("0:00", VideoUtils.formatVideoDuration(-500L))
        assertEquals("0:42", VideoUtils.formatVideoDuration(42_000L))
        assertEquals("1:05:10", VideoUtils.formatVideoDuration(3_910_000L))
    }

    @Test
    fun formatFileSizeMb_formatsHumanReadableMegabytes() {
        assertEquals("0.0 MB", VideoUtils.formatFileSizeMb(0L))
        assertEquals("1.0 MB", VideoUtils.formatFileSizeMb(1_048_576L))
        assertEquals("100.0 MB", VideoUtils.formatFileSizeMb(104_857_600L))
    }

    @Test
    fun parseNotificationExtras_handlesVideoLikeAndVideoCommentDeepLinks() {
        val likeLink = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "type" to "video_like",
                "targetId" to "vid_123",
                "recipient_id" to "uid_creator"
            )
        )
        assertEquals("video_like", likeLink?.type)
        assertEquals("vid_123", likeLink?.targetId)
        assertEquals("uid_creator", likeLink?.recipientId)

        val commentLink = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "video_comment",
                "notif_target" to "vid_456",
                "recipientId" to "uid_creator_2"
            )
        )
        assertEquals("video_comment", commentLink?.type)
        assertEquals("vid_456", commentLink?.targetId)
        assertEquals("uid_creator_2", commentLink?.recipientId)
    }

    @Test
    fun videoModelsAndUploadState_retainExpectedDefaultsAndProgress() {
        val post = VideoPost(
            id = "vid_abc",
            authorId = "uid_1",
            authorName = "Tariq Jan",
            authorHandle = "tariq_jan",
            caption = "Evening mountain sunset",
            description = "Recorded near Swat valley",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/uid_1/vid_abc/video.mp4",
            mimeType = "video/mp4",
            likesCount = 12L,
            commentsCount = 3L,
            sharesCount = 2L
        )
        val comment = VideoComment(
            id = "cmt_1",
            videoId = post.id,
            authorId = "uid_2",
            authorName = "Amina",
            authorHandle = "amina",
            text = "Awesome clip!"
        )
        val liked = LikedVideo(videoId = post.id)

        assertEquals("Evening mountain sunset", post.caption)
        assertEquals(12L, post.likesCount)
        assertEquals("cmt_1", comment.id)
        assertEquals(post.id, liked.videoId)

        val uploading: VideoUploadState = VideoUploadState.Uploading(
            progress = 0.5f,
            bytesTransferred = 5_242_880L,
            totalBytes = 10_485_760L,
            stageLabel = "Uploading video"
        )
        assertEquals(0.5f, (uploading as VideoUploadState.Uploading).progress, 0.0001f)
        assertEquals("Uploading video", uploading.stageLabel)
    }

    @Test
    fun cloudinaryUrls_deriveFromExistingTurnWorkerEndpointSafely() {
        assertEquals(
            "https://tj-chatt-turn-service.vikitj4.workers.dev/cloudinary/sign-upload",
            CloudinaryUploadClient.deriveCloudinarySignUploadUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)
        )
        assertEquals(
            "https://tj-chatt-turn-service.vikitj4.workers.dev/cloudinary/delete",
            CloudinaryUploadClient.deriveCloudinaryDeleteUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)
        )
        assertEquals(
            "https://worker.example.workers.dev/cloudinary/sign-upload",
            CloudinaryUploadClient.deriveCloudinarySignUploadUrl("https://worker.example.workers.dev/")
        )
        assertEquals("", CloudinaryUploadClient.deriveCloudinarySignUploadUrl(""))
        assertEquals("", CloudinaryUploadClient.deriveCloudinaryDeleteUrl("ftp://invalid"))
        assertEquals(
            "https://tj-chatt-turn-service.vikitj4.workers.dev/ai/chat",
            XkiroAiClient.deriveAiChatUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)
        )
        assertEquals("", XkiroAiClient.deriveAiChatUrl(""))
    }

    @Test
    fun cloudinaryResponses_parseSignedGrantsAndAssetUrlsAndRejectInsecureOrIncompletePayloads() {
        val grantJson = """
            {
              "cloudName": "tj_cloud",
              "apiKey": "123456",
              "timestamp": 1765000000,
              "signature": "0123456789abcdef0123456789abcdef01234567",
              "publicId": "tj_chatt/videos/uid_1/vid_1/video",
              "resourceType": "video",
              "uploadUrl": "https://api.cloudinary.com/v1_1/tj_cloud/video/upload",
              "maxVideoBytes": 104857600,
              "maxImageBytes": 10485760
            }
        """.trimIndent()

        val grant = CloudinaryUploadClient.parseSignedUploadResponse(grantJson)
        assertEquals("tj_cloud", grant.cloudName)
        assertEquals("123456", grant.apiKey)
        assertEquals(1765000000L, grant.timestamp)
        assertEquals("tj_chatt/videos/uid_1/vid_1/video", grant.publicId)
        assertEquals("https://api.cloudinary.com/v1_1/tj_cloud/video/upload", grant.uploadUrl)

        assertThrows(IllegalArgumentException::class.java) {
            CloudinaryUploadClient.parseSignedUploadResponse(
                """{"cloudName":"a","apiKey":"b","timestamp":10,"signature":"sig","publicId":"p","resourceType":"video","uploadUrl":"http://api.cloudinary.com/v1_1/a/video/upload"}"""
            )
        }

        val uploadJson = """
            {
              "public_id": "tj_chatt/videos/uid_1/vid_1/video",
              "secure_url": "https://res.cloudinary.com/tj_cloud/video/upload/v1765000001/tj_chatt/videos/uid_1/vid_1/video.mp4",
              "bytes": 4194304,
              "duration": 18.4
            }
        """.trimIndent()
        val asset = CloudinaryUploadClient.parseCloudinaryUploadResponse(uploadJson)
        assertEquals("tj_chatt/videos/uid_1/vid_1/video", asset.publicId)
        assertTrue(asset.secureUrl.startsWith("https://res.cloudinary.com/"))
        assertEquals(4194304L, asset.bytes)
        assertEquals(18.4, asset.durationSec, 0.001)

        assertEquals(
            "https://res.cloudinary.com/tj_cloud/video/upload/so_1,f_jpg/v1765000001/tj_chatt/videos/uid_1/vid_1/video.jpg",
            CloudinaryUploadClient.buildFallbackVideoThumbnailUrl(asset.secureUrl)
        )
        assertFalse(
            CloudinaryUploadClient.buildFallbackVideoThumbnailUrl("https://example.com/not-cloudinary.mp4")
                .isNotEmpty()
        )
    }

    @Test
    fun cloudinaryHttpFailures_mapQuotaSizeAuthAndConfigErrorsClearly() {
        val signAuthMsg = CloudinaryUploadClient.mapHttpFailure(401, """{"error":"Unauthorized"}""", "signing")
        assertTrue(signAuthMsg.contains("sign in", ignoreCase = true))
        assertTrue(signAuthMsg.contains("uploading", ignoreCase = true))

        val uploadAuthMsg = CloudinaryUploadClient.mapHttpFailure(401, """{"error":"Unauthorized"}""", "upload")
        assertTrue(uploadAuthMsg.contains("sign in", ignoreCase = true))
        assertTrue(uploadAuthMsg.contains("uploading", ignoreCase = true))

        val deleteAuthMsg = CloudinaryUploadClient.mapHttpFailure(401, """{"error":"Unauthorized"}""", "delete")
        assertTrue(deleteAuthMsg.contains("sign in", ignoreCase = true))
        assertTrue(deleteAuthMsg.contains("deleting", ignoreCase = true))
        assertFalse(deleteAuthMsg.contains("uploading", ignoreCase = true))

        assertTrue(
            CloudinaryUploadClient.mapHttpFailure(413, "", "upload")
                .contains("100 MB", ignoreCase = true)
        )
        assertTrue(
            CloudinaryUploadClient.mapHttpFailure(420, "", "upload")
                .contains("Cloudinary Free", ignoreCase = true)
        )
        assertTrue(
            CloudinaryUploadClient.mapHttpFailure(
                503,
                """{"error":"Cloudinary Worker secrets are not configured."}""",
                "signing"
            ).contains("Cloudinary", ignoreCase = true)
        )
    }

    @Test
    fun cloudinaryUploadUrlValidation_enforcesHttpsExactHostPathAndResourceTypes() {
        // Valid video & image upload URLs (including percent-encoded cloudName)
        assertTrue(
            CloudinaryUploadClient.isValidCloudinaryUploadUrl(
                "https://api.cloudinary.com/v1_1/tj_cloud/video/upload",
                cloudName = "tj_cloud",
                resourceType = "video"
            )
        )
        assertTrue(
            CloudinaryUploadClient.isValidCloudinaryUploadUrl(
                "https://api.cloudinary.com/v1_1/tj_cloud/image/upload",
                cloudName = "tj_cloud",
                resourceType = "image"
            )
        )
        assertTrue(
            CloudinaryUploadClient.isValidCloudinaryUploadUrl(
                "https://api.cloudinary.com/v1_1/tj%20cloud/video/upload",
                cloudName = "tj cloud",
                resourceType = "video"
            )
        )

        // Rejected cases: non-HTTPS, wrong host, userinfo, custom port, query, fragment, wrong path/type
        val invalidCases = listOf(
            Triple("http://api.cloudinary.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://evil.example.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com.evil.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://res.cloudinary.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://user@api.cloudinary.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com@evil.com/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com:8443/v1_1/tj_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/video/upload?foo=bar", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/video/upload#frag", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/other_cloud/video/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/image/upload", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/raw/upload", "tj_cloud", "raw"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/video/destroy", "tj_cloud", "video"),
            Triple("https://api.cloudinary.com/v1_1/tj_cloud/video/upload/extra", "tj_cloud", "video")
        )
        for ((url, cloud, type) in invalidCases) {
            assertFalse("Expected URL to be rejected: $url", CloudinaryUploadClient.isValidCloudinaryUploadUrl(url, cloud, type))
        }

        // parseSignedUploadResponse rejects disallowed resourceType and host spoofing
        assertThrows(IllegalArgumentException::class.java) {
            CloudinaryUploadClient.parseSignedUploadResponse(
                """{"cloudName":"tj_cloud","apiKey":"123","timestamp":1765000000,"signature":"sig","publicId":"p","resourceType":"raw","uploadUrl":"https://api.cloudinary.com/v1_1/tj_cloud/raw/upload"}"""
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            CloudinaryUploadClient.parseSignedUploadResponse(
                """{"cloudName":"tj_cloud","apiKey":"123","timestamp":1765000000,"signature":"sig","publicId":"p","resourceType":"video","uploadUrl":"https://evil.example.com/v1_1/tj_cloud/video/upload"}"""
            )
        }
    }

    @Test
    fun countStreamBytesBounded_stopsImmediatelyAfter100MbWithoutBufferingInRam() {
        val exactCap = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES
        val smallStream = object : InputStream() {
            private var remaining = 150_000L
            override fun read(): Int = if (remaining-- > 0) 0 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0L) return -1
                val chunk = minOf(len.toLong(), remaining).toInt()
                remaining -= chunk
                return chunk
            }
        }
        assertEquals(150_000L, VideoUtils.countStreamBytesBounded(smallStream, exactCap))

        // Simulate a 200 MB stream and verify counting aborts right at 104,857,601 bytes
        var bytesReadFromStream = 0L
        val oversizedStream = object : InputStream() {
            private var remaining = 200L * 1024L * 1024L
            override fun read(): Int = -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0L) return -1
                val chunk = minOf(len.toLong(), remaining).toInt()
                remaining -= chunk
                bytesReadFromStream += chunk
                return chunk
            }
        }
        val counted = VideoUtils.countStreamBytesBounded(oversizedStream, exactCap)
        assertEquals(exactCap + 1L, counted)
        assertEquals(exactCap + 1L, bytesReadFromStream)
    }

    @Test
    fun signUploadPayloadAndGrant_includeFileSizeAndInformationalWorkerFlagAndRejectOver100MbBeforeNetwork() = runTest {
        assertEquals(
            """{"videoId":"vid_123","resourceType":"video","fileSizeBytes":4096}""",
            CloudinaryUploadClient.buildSignUploadPayloadJson("vid_123", "video", 4096L)
        )
        assertEquals(
            """{"videoId":"vid_123","resourceType":"image"}""",
            CloudinaryUploadClient.buildSignUploadPayloadJson("vid_123", "image", null)
        )

        val grantWithFlag = CloudinaryUploadClient.parseSignedUploadResponse(
            """
            {
              "cloudName": "tj_cloud",
              "apiKey": "123456",
              "timestamp": 1765000000,
              "signature": "0123456789abcdef0123456789abcdef01234567",
              "publicId": "tj_chatt/videos/uid_1/vid_1/video",
              "resourceType": "video",
              "uploadUrl": "https://api.cloudinary.com/v1_1/tj_cloud/video/upload",
              "maxVideoBytes": 104857600,
              "maxImageBytes": 10485760,
              "sizeLimitEnforcedByWorker": false
            }
            """.trimIndent()
        )
        assertFalse(grantWithFlag.sizeLimitEnforcedByWorker)

        // Must reject >100 MB locally BEFORE attempting to contact the Worker signing endpoint
        var endpointQueried = false
        val client = CloudinaryUploadClient(
            endpointProvider = {
                endpointQueried = true
                "https://tj-chatt-turn-service.vikitj4.workers.dev/turn-credentials"
            }
        )
        var thrown: Throwable? = null
        try {
            client.requestUploadSignature(
                firebaseIdToken = "dummy_token",
                videoId = "vid_too_big",
                resourceType = "video",
                fileSizeBytes = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES + 1L
            )
        } catch (t: Throwable) {
            thrown = t
        }
        assertTrue(thrown is IllegalArgumentException)
        assertFalse(endpointQueried)
    }
}

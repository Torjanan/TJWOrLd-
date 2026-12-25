package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.ImageSourceKind
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.ui.components.DreamEntryPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamEntryAndPhotoLogicUnitTest {

    // ---- Dream entry variant planner ----

    @Test
    fun dreamVariant_isDeterministicForSeed() {
        assertEquals(DreamEntryPlanner.plan(42L), DreamEntryPlanner.plan(42L))
    }

    @Test
    fun dreamVariant_differsAcrossSeeds() {
        val variants = (1L..40L).map { DreamEntryPlanner.plan(it * 7919L) }
        assertTrue("expected varied palettes", variants.map { it.palette }.distinct().size > 1)
        assertTrue(
            "expected varied shooting stars",
            variants.map { it.shootingStar }.distinct().size > 20
        )
        assertTrue(
            "expected varied fireflies",
            variants.map { it.fireflies }.distinct().size > 20
        )
        assertTrue(
            "expected varied portal timing",
            variants.map { it.portalDurationMs }.distinct().size > 10
        )
    }

    @Test
    fun dreamVariant_alwaysInsideSplashBudget() {
        for (seed in 0L..500L) {
            val v = DreamEntryPlanner.plan(seed * 104729L + 13L)
            assertTrue(v.portalDurationMs in 1000..DreamEntryPlanner.SPLASH_BUDGET_MS - 200)
            assertTrue(v.portalStartScale in 0.7f..0.95f)
            assertTrue(
                v.shootingStar.startDelayMs + v.shootingStar.durationMs <=
                    DreamEntryPlanner.SPLASH_BUDGET_MS
            )
            assertTrue(v.shootingStar.startDelayMs >= 0)
            assertTrue(v.fireflies.size in 6..10)
            v.fireflies.forEach { fly ->
                assertTrue(fly.xFraction in 0f..1f)
                assertTrue(fly.yFraction in 0f..1f)
                assertTrue(fly.colorSlot in 0..2)
                assertTrue(fly.scale in 0.6f..1.5f)
            }
            assertTrue(v.auroraTiltDegrees in -20f..20f)
            assertTrue(v.pulsePeriodMs in 1200..2000)
        }
    }

    // ---- Image URL preference ----

    @Test
    fun resolveImageSource_prefersUrlOverBase64() {
        val resolved = ImageUtils.resolveImageSource(
            "https://res.cloudinary.com/demo/image/upload/tj_chatt/images/u1/a.jpg",
            "aGVsbG8="
        )
        assertEquals(ImageSourceKind.URL, resolved.kind)
        assertTrue(resolved.value.startsWith("https://"))
    }

    @Test
    fun resolveImageSource_fallsBackToBase64() {
        assertEquals(
            ImageSourceKind.BASE64,
            ImageUtils.resolveImageSource("", "aGVsbG8=").kind
        )
        assertEquals(
            ImageSourceKind.BASE64,
            ImageUtils.resolveImageSource(null, "aGVsbG8=").kind
        )
        // Garbage URL must not shadow a usable legacy photo.
        assertEquals(
            ImageSourceKind.BASE64,
            ImageUtils.resolveImageSource("not-a-url", "aGVsbG8=").kind
        )
    }

    @Test
    fun resolveImageSource_noneWhenBothEmpty() {
        assertEquals(ImageSourceKind.NONE, ImageUtils.resolveImageSource("", "").kind)
        assertEquals(ImageSourceKind.NONE, ImageUtils.resolveImageSource(null, null).kind)
        assertEquals(ImageSourceKind.NONE, ImageUtils.resolveImageSource("  ", "  ").kind)
    }

    @Test
    fun base64DecodeCap_rejectsOversizeAndBlank() {
        assertTrue(ImageUtils.isBase64WithinDecodeCap("aGVsbG8="))
        assertTrue(ImageUtils.isBase64WithinDecodeCap("data:image/jpeg;base64,aGVsbG8="))
        assertFalse(ImageUtils.isBase64WithinDecodeCap(null))
        assertFalse(ImageUtils.isBase64WithinDecodeCap(""))
        assertFalse(ImageUtils.isBase64WithinDecodeCap("a".repeat(ImageUtils.MAX_BASE64_DECODE_CHARS + 1)))
        assertTrue(ImageUtils.isBase64WithinDecodeCap("a".repeat(ImageUtils.MAX_BASE64_DECODE_CHARS)))
    }

    // ---- Cloudinary photo sign payload / push payload ----

    @Test
    fun imageSignPayload_distinguishesPhotoFromVideoThumbnail() {
        val json = CloudinaryUploadClient.buildImageSignUploadPayloadJson(
            imageId = "img-123",
            fileSizeBytes = 456_789L
        )
        assertEquals(
            "{\"imageId\":\"img-123\",\"resourceType\":\"image\",\"fileSizeBytes\":456789}",
            json
        )
        assertTrue("photo sign request must not carry videoId", !json.contains("videoId"))
    }

    @Test
    fun videoSignPayload_unchanged() {
        val json = CloudinaryUploadClient.buildSignUploadPayloadJson(
            videoId = "vid-1",
            resourceType = "video",
            fileSizeBytes = 1000L
        )
        assertEquals(
            "{\"videoId\":\"vid-1\",\"resourceType\":\"video\",\"fileSizeBytes\":1000}",
            json
        )
    }

    @Test
    fun pushPayload_shapeAndPreviewCap() {
        assertEquals(
            "{\"recipientUid\":\"u2\",\"eventType\":\"message\",\"preview\":\"hi\"}",
            PushNotifyClient.buildPushPayloadJson("u2", "message", "hi")
        )
        assertEquals(
            "{\"recipientUid\":\"u2\",\"eventType\":\"call\"}",
            PushNotifyClient.buildPushPayloadJson("u2", "call", null)
        )
        val long = PushNotifyClient.buildPushPayloadJson("u2", "message", "x".repeat(500))
        assertTrue(long.length < 220)
    }

    @Test
    fun pushUrl_derivedFromWorkerBase() {
        assertEquals(
            "https://worker.example.com/push/send",
            CloudinaryUploadClient.derivePushSendUrl(
                "https://worker.example.com/turn-credentials"
            )
        )
        assertEquals("", CloudinaryUploadClient.derivePushSendUrl(""))
    }
}

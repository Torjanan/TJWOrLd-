package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.MediaDownloadHelper
import com.torjanan.tjchatt.core.stringsForLanguage
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.TjNotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadAndNotificationUnitTest {

    // ---------------- Download SSRF allowlist ----------------

    @Test
    fun `download url allowlist accepts only cloudinary delivery and google photos`() {
        assertTrue(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/u1/a.jpg"
            )
        )
        assertTrue(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/u1/a.mp4"
            )
        )
        assertTrue(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://lh3.googleusercontent.com/a/ACg8ocK=s96-c"
            )
        )
        // http downgrade, other hosts, lookalike hosts, userinfo, odd ports
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "http://res.cloudinary.com/demo/image/upload/a.jpg"
            )
        )
        assertFalse(MediaDownloadHelper.isAllowedDownloadUrl("https://evil.example.com/a.jpg"))
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://res.cloudinary.com.evil.example.com/a.jpg"
            )
        )
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://api.cloudinary.com/v1_1/demo/image/upload"
            )
        )
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://user:pass@res.cloudinary.com/demo/a.jpg"
            )
        )
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://res.cloudinary.com:8443/demo/a.jpg"
            )
        )
        assertFalse(MediaDownloadHelper.isAllowedDownloadUrl("https://169.254.169.254/latest"))
        assertFalse(MediaDownloadHelper.isAllowedDownloadUrl(""))
        assertFalse(MediaDownloadHelper.isAllowedDownloadUrl(null))
        assertFalse(
            MediaDownloadHelper.isAllowedDownloadUrl(
                "https://res.cloudinary.com/demo/a b.jpg"
            )
        )
    }

    @Test
    fun `download filename sanitize strips paths and spoofed extensions`() {
        assertEquals(
            "TJCHATT_Abdul_photo.jpg",
            MediaDownloadHelper.sanitizeFileName("TJCHATT_Abdul_photo", "jpg")
        )
        assertEquals(
            "passwd.jpg",
            MediaDownloadHelper.sanitizeFileName("../../etc/passwd", "jpg")
        )
        assertEquals(
            "photo.jpg",
            MediaDownloadHelper.sanitizeFileName("photo.exe", "jpg")
        )
        assertEquals(
            "TJCHATT.mp4",
            MediaDownloadHelper.sanitizeFileName("...hidden", "mp4")
        )
        assertEquals(
            "TJCHATT.jpg",
            MediaDownloadHelper.sanitizeFileName("///", "jpg")
        )
        assertEquals(
            "TJCHATT.jpg",
            MediaDownloadHelper.sanitizeFileName(null, "jpg")
        )
        val long = MediaDownloadHelper.sanitizeFileName("a".repeat(200), "mp4")
        assertTrue(long.length <= 64)
        assertTrue(long.endsWith(".mp4"))
    }

    @Test
    fun `download extension follows content type then url then kind default`() {
        assertEquals(
            "png",
            MediaDownloadHelper.extensionFor(
                TjDownloadKind.IMAGE, "image/png", "https://res.cloudinary.com/x/a.jpg"
            )
        )
        assertEquals(
            "webp",
            MediaDownloadHelper.extensionFor(
                TjDownloadKind.IMAGE, null, "https://res.cloudinary.com/x/a.webp?f=1"
            )
        )
        assertEquals(
            "mp4",
            MediaDownloadHelper.extensionFor(
                TjDownloadKind.VIDEO, "application/octet-stream",
                "https://res.cloudinary.com/x/a.exe"
            )
        )
        assertEquals(
            "m4a",
            MediaDownloadHelper.extensionFor(TjDownloadKind.AUDIO, "audio/mp4", null)
        )
    }

    @Test
    fun `download content type must match kind`() {
        assertTrue(
            MediaDownloadHelper.contentTypeMatches(TjDownloadKind.IMAGE, "image/jpeg")
        )
        assertFalse(
            MediaDownloadHelper.contentTypeMatches(TjDownloadKind.IMAGE, "text/html")
        )
        assertFalse(
            MediaDownloadHelper.contentTypeMatches(TjDownloadKind.VIDEO, "image/jpeg")
        )
        assertTrue(
            MediaDownloadHelper.contentTypeMatches(TjDownloadKind.AUDIO, "audio/x-m4a")
        )
        assertTrue(
            MediaDownloadHelper.contentTypeMatches(TjDownloadKind.VIDEO, null)
        )
    }

    @Test
    fun `legacy base64 sniff accepts real media and refuses unknown payloads`() {
        val jpeg = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
            0, 0, 0, 0, 0, 0, 0, 0
        )
        assertEquals("jpg", MediaDownloadHelper.sniffExtension(TjDownloadKind.IMAGE, jpeg))
        val mp4 = "....ftypisom".toByteArray()
        assertEquals("mp4", MediaDownloadHelper.sniffExtension(TjDownloadKind.VIDEO, mp4))
        assertEquals("m4a", MediaDownloadHelper.sniffExtension(TjDownloadKind.AUDIO, mp4))
        val html = "<html>evil!</html>".toByteArray()
        assertNull(MediaDownloadHelper.sniffExtension(TjDownloadKind.IMAGE, html))
        assertNull(MediaDownloadHelper.sniffExtension(TjDownloadKind.VIDEO, jpeg))
    }

    // ---------------- Notification canonical dedup key ----------------

    @Test
    fun `canonical dedup key is one key per event across sources`() {
        // FCM data.dedupKey, realtime listener and in-app stream all derive
        // the in-app notification doc id for the same real event.
        assertEquals(
            "n_message_msg_1",
            TjNotificationHelper.canonicalDedupKey("message", "msg_1", "sender1")
        )
        assertEquals(
            "n_call_call_9",
            TjNotificationHelper.canonicalDedupKey("call", "call_9", "caller1")
        )
        assertEquals(
            "n_friend_request_a_b",
            TjNotificationHelper.canonicalDedupKey("friend_request", "a_b", "a")
        )
        assertEquals(
            "n_comment_c1",
            TjNotificationHelper.canonicalDedupKey("comment", "c1", "sender1")
        )
        // Likes: doc id alone is shared by every liker, sender separates.
        assertEquals(
            "n_like_post1_sender1",
            TjNotificationHelper.canonicalDedupKey("like", "post1", "sender1")
        )
        assertEquals(
            "n_reel_like_reel1_sender2",
            TjNotificationHelper.canonicalDedupKey("reel_like", "reel1", "sender2")
        )
        // No event id: fall back to the doc id, never a shared blank key.
        assertEquals(
            "notif_legacy1",
            TjNotificationHelper.canonicalDedupKey("message", "", "sender1", "notif_legacy1")
        )
        assertEquals("", TjNotificationHelper.canonicalDedupKey("message", "", "sender1"))
    }

    // ---------------- Download-tap owner lock re-check ----------------

    @Test
    fun `recheck fails dont-share and private for non-owner`() {
        // Owner locked it after the screen/fullscreen opened: fail.
        assertFalse(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = true, allowShare = false,
                visibility = "public", docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
        assertFalse(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = true, allowShare = true,
                visibility = "private", docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
        // Deleted doc and author mismatch also fail closed.
        assertFalse(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = false, allowShare = true,
                visibility = "public", docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
        assertFalse(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = true, allowShare = true,
                visibility = "public", docAuthorId = "someoneElse",
                expectedOwnerId = "owner1"
            )
        )
    }

    @Test
    fun `recheck allows owner and unlocked or legacy content`() {
        // Owner can always save their own media, even private/don't-share.
        assertTrue(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = true, docExists = true, allowShare = false,
                visibility = "private", docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
        // Public/friends + allowShare passes for non-owners.
        assertTrue(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = true, allowShare = true,
                visibility = "friends", docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
        // Legacy doc without allowShare/visibility: model default is
        // allowShare=true, so it still passes.
        assertTrue(
            MediaDownloadHelper.recheckAllowsDownload(
                isOwner = false, docExists = true, allowShare = null,
                visibility = null, docAuthorId = "owner1",
                expectedOwnerId = "owner1"
            )
        )
    }

    @Test
    fun `recheck collection allowlist is only lock-carrying content`() {
        assertTrue(MediaDownloadHelper.isRecheckableCollection("posts"))
        assertTrue(MediaDownloadHelper.isRecheckableCollection("videos"))
        assertTrue(MediaDownloadHelper.isRecheckableCollection("reels"))
        assertTrue(MediaDownloadHelper.isRecheckableCollection("stories"))
        assertFalse(MediaDownloadHelper.isRecheckableCollection("users"))
        assertFalse(MediaDownloadHelper.isRecheckableCollection("conversations"))
        assertFalse(MediaDownloadHelper.isRecheckableCollection(null))
        assertFalse(MediaDownloadHelper.isRecheckableCollection(""))
    }

    @Test
    fun avatarSampleSize_bariTasveerChhotiDecode() {
        // 16000x16000 wali chhoti PNG poori decode nahi hogi.
        assertTrue(TjNotificationHelper.avatarSampleSize(16000, 16000) >= 16)
        assertEquals(1, TjNotificationHelper.avatarSampleSize(512, 512))
        assertTrue(TjNotificationHelper.avatarSampleSize(1280, 1280) >= 2)
    }

    @Test
    fun `legacy file uri tap kabhi crash nahi`() {
        // API 24-28: file:// in a notification tap throws
        // FileUriExposedException; only content:// (FileProvider /
        // MediaStore) may be handed to another app.
        assertFalse(MediaDownloadHelper.isSafeViewScheme("file"))
        assertFalse(MediaDownloadHelper.isSafeViewScheme(null))
        assertTrue(MediaDownloadHelper.isSafeViewScheme("content"))
    }

    @Test
    fun downloadMessages_paanchZuban() {
        val langs = listOf("English", "Urdu", "Pashto", "Arabic", "Spanish")
        val failed = langs.map { stringsForLanguage(it).downloadFailed }
        assertEquals(5, failed.toSet().size)
        langs.forEach {
            val st = stringsForLanguage(it)
            assertTrue(st.downloadLocked.isNotBlank())
            assertTrue(st.downloadServerFail.contains("%s"))
            assertTrue(st.downloadSaved.contains("%s"))
        }
    }
}

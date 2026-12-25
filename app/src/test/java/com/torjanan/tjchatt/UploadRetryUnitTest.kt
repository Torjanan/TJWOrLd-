package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.CloudinaryHttpException
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLHandshakeException

class UploadRetryUnitTest {

    @Test
    fun transientNetworkErrors_areRetryable() {
        // Abdul phone-test 2026-12-25: SSL handshake timeout / connection reset.
        assertTrue(CloudinaryUploadClient.isRetryableUploadError(SSLHandshakeException("timed out")))
        assertTrue(CloudinaryUploadClient.isRetryableUploadError(SocketTimeoutException("timeout")))
        assertTrue(CloudinaryUploadClient.isRetryableUploadError(IOException("Connection reset by peer")))
        assertTrue(CloudinaryUploadClient.isRetryableUploadError(CloudinaryHttpException(503, "busy")))
        assertTrue(CloudinaryUploadClient.isRetryableUploadError(CloudinaryHttpException(408, "timeout")))
    }

    @Test
    fun permanentErrors_areNotRetryable() {
        assertFalse(CloudinaryUploadClient.isRetryableUploadError(CloudinaryHttpException(401, "auth")))
        assertFalse(CloudinaryUploadClient.isRetryableUploadError(CloudinaryHttpException(413, "too large")))
        assertFalse(CloudinaryUploadClient.isRetryableUploadError(CloudinaryHttpException(429, "quota")))
        assertFalse(CloudinaryUploadClient.isRetryableUploadError(IllegalArgumentException("bad file")))
        assertFalse(CloudinaryUploadClient.isRetryableUploadError(CancellationException("cancelled")))
    }

    @Test
    fun retryBudget_isBoundedWithBackoff() {
        assertEquals(3, CloudinaryUploadClient.MAX_UPLOAD_ATTEMPTS)
        assertEquals(listOf(1_500L, 4_000L), CloudinaryUploadClient.UPLOAD_RETRY_DELAYS_MS)
    }

    @Test
    fun friendlyError_hidesRawSslText() {
        val msg = CloudinaryUploadClient.friendlyNetworkErrorMessage(
            IOException("ssl=0x7cb11b4248: I/O error during system call")
        )
        assertTrue(msg.contains("Internet connection toot gaya"))
        assertFalse(msg.contains("ssl="))
    }
}

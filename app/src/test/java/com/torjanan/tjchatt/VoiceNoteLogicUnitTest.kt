package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.AudioNoteRecorder
import com.torjanan.tjchatt.core.VoicePlaybackSource
import com.torjanan.tjchatt.core.voicePlaybackSource
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceNoteLogicUnitTest {

    @Test
    fun playbackSource_prefersCloudinaryUrlOverLegacyBase64() {
        val url = "https://res.cloudinary.com/tj_cloud/video/upload/v1/tj_chatt/voice/u1/v1.m4a"
        assertEquals(
            VoicePlaybackSource.RemoteUrl(url),
            voicePlaybackSource(url, "AAAAIGZ0eXBNNEEg")
        )
    }

    @Test
    fun playbackSource_legacyBase64StillPlaysWithoutUrl() {
        assertEquals(
            VoicePlaybackSource.LegacyBase64("AAAAIGZ0eXBNNEEg"),
            voicePlaybackSource("", "AAAAIGZ0eXBNNEEg")
        )
        // A malformed/non-https URL never wins over a playable legacy note.
        assertEquals(
            VoicePlaybackSource.LegacyBase64("AAAAIGZ0eXBNNEEg"),
            voicePlaybackSource("http://evil.example/x.m4a", "AAAAIGZ0eXBNNEEg")
        )
        assertEquals(
            VoicePlaybackSource.LegacyBase64("AAAAIGZ0eXBNNEEg"),
            voicePlaybackSource("https://exa mple.com/x.m4a", "AAAAIGZ0eXBNNEEg")
        )
    }

    @Test
    fun playbackSource_noneWhenNothingPlayable() {
        assertEquals(VoicePlaybackSource.None, voicePlaybackSource("", ""))
        assertEquals(VoicePlaybackSource.None, voicePlaybackSource("  ", " "))
    }

    @Test
    fun hasPlayableVoice_coversUrlAndLegacy() {
        assertTrue(ChatMessage(audioUrl = "https://res.cloudinary.com/x.m4a").hasPlayableVoice)
        assertTrue(ChatMessage(audioBase64 = "AAAA").hasPlayableVoice)
        assertFalse(ChatMessage().hasPlayableVoice)
    }

    @Test
    fun voiceSignPayload_declaresPurposeFormatAndSize() {
        val json = CloudinaryUploadClient.buildVoiceSignUploadPayloadJson(
            voiceId = "voice_abc123",
            fileSizeBytes = 75_000L
        )
        assertEquals(
            "{\"purpose\":\"voice\",\"voiceId\":\"voice_abc123\"," +
                "\"resourceType\":\"video\",\"format\":\"m4a\",\"fileSizeBytes\":75000}",
            json
        )
    }

    @Test
    fun voiceSizeCap_matchesWorker() {
        assertEquals(2_097_152L, CloudinaryUploadClient.MAX_VOICE_NOTE_BYTES)
        assertEquals(2_097_152L, AudioNoteRecorder.MAX_VOICE_NOTE_BYTES)
    }

    @Test
    fun voiceFailureMessages_areHonestRomanUrdu() {
        val limit = CloudinaryUploadClient.mapHttpFailure(
            429,
            "{\"error\":\"Daily voice note limit reached.\"}",
            stage = "voice-sign"
        )
        assertTrue(limit.contains("limit khatam"))
        val tooLarge = CloudinaryUploadClient.mapHttpFailure(413, "", stage = "voice-upload")
        assertTrue(tooLarge.contains("bohat bari"))
        val untrusted = CloudinaryUploadClient.mapHttpFailure(
            403,
            "{\"error\":\"Ye account abhi naya ya unverified hai\"}",
            stage = "voice-sign"
        )
        assertTrue(untrusted.contains("unverified"))
        val server = CloudinaryUploadClient.mapHttpFailure(503, "", stage = "voice-sign")
        assertTrue(server.contains("dobara try"))
    }
}

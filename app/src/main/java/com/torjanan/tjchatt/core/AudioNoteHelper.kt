package com.torjanan.tjchatt.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import java.io.File

/**
 * Result of recording a real voice note (M4A/AAC file in cache).
 *
 * The file is uploaded to Cloudinary through the Worker's signed
 * purpose:"voice" grant and only the returned URL is stored on the chat
 * message (audioUrl). Voice notes are never stored as Firestore base64
 * anymore; legacy base64 playback below exists only so old messages sent
 * before this change keep playing. The caller owns [file] and must delete
 * it after the upload attempt, success or failure.
 */
data class RecordedAudioNote(
    val file: File,
    val durationSec: Long,
    val sizeBytes: Long
)

/** Where a voice note's audio comes from: Cloudinary URL first, legacy base64 second. */
sealed interface VoicePlaybackSource {
    data class RemoteUrl(val url: String) : VoicePlaybackSource
    data class LegacyBase64(val base64: String) : VoicePlaybackSource
    data object None : VoicePlaybackSource
}

/**
 * Pure source selection (unit-tested): a valid https [audioUrl] always wins;
 * old messages without a URL fall back to their stored [audioBase64].
 */
internal fun voicePlaybackSource(audioUrl: String, audioBase64: String): VoicePlaybackSource {
    val url = audioUrl.trim()
    if (url.length in 9..2048 && url.startsWith("https://") && !url.any { it.isWhitespace() }) {
        return VoicePlaybackSource.RemoteUrl(url)
    }
    if (audioBase64.isNotBlank()) return VoicePlaybackSource.LegacyBase64(audioBase64)
    return VoicePlaybackSource.None
}

/**
 * Handles real microphone voice note recording (MediaRecorder) and playback
 * (MediaPlayer). New notes upload to Cloudinary; playback streams the URL,
 * with legacy base64 notes decoded to a temp file as before.
 */
class AudioNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        return try {
            stopAndRelease()
            val file = File(context.cacheDir, "tj_voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(24_000)
                setAudioSamplingRate(16_000)
                setAudioChannels(1)
                setMaxDuration(25_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to start audio recording", e)
            stopAndRelease()
            false
        }
    }

    fun stopRecording(): RecordedAudioNote? {
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            if (file == null || !file.exists() || file.length() <= 0L) {
                file?.delete()
                outputFile = null
                return null
            }
            val sizeBytes = file.length()
            outputFile = null
            if (sizeBytes > MAX_VOICE_NOTE_BYTES) {
                Log.w(TAG, "Recorded voice note exceeded size cap ($sizeBytes bytes)")
                file.delete()
                null
            } else {
                RecordedAudioNote(file = file, durationSec = elapsedSec, sizeBytes = sizeBytes)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to finalize audio recording", e)
            stopAndRelease()
            null
        }
    }

    fun cancelRecording() {
        stopAndRelease()
    }

    private fun stopAndRelease() {
        try {
            recorder?.release()
        } catch (_: Throwable) {
        }
        recorder = null
        try {
            outputFile?.delete()
        } catch (_: Throwable) {
        }
        outputFile = null
    }

    companion object {
        private const val TAG = "AudioNoteRecorder"
        /** Matches the Worker voice sign cap (2 MB declared size). */
        const val MAX_VOICE_NOTE_BYTES = 2_097_152L
    }
}

/**
 * Shared singleton audio player so only one voice note plays at a time.
 * Cloudinary URL notes stream with prepareAsync; legacy base64 notes keep
 * the old temp-file path.
 */
object AudioNotePlayer {
    private const val TAG = "AudioNotePlayer"
    private var mediaPlayer: MediaPlayer? = null
    private var currentMessageId: String? = null
    private var onStoppedCallback: (() -> Unit)? = null

    fun togglePlay(
        context: Context,
        messageId: String,
        audioUrl: String,
        audioBase64: String,
        onPlaybackChanged: (playingId: String?) -> Unit
    ) {
        if (currentMessageId == messageId && mediaPlayer != null) {
            // Covers both playing and still-buffering (prepareAsync) states.
            stop()
            onPlaybackChanged(null)
            return
        }

        stop()
        val source = voicePlaybackSource(audioUrl, audioBase64)
        if (source is VoicePlaybackSource.None) {
            onPlaybackChanged(null)
            return
        }

        try {
            val player = MediaPlayer()
            mediaPlayer = player
            currentMessageId = messageId
            onStoppedCallback = { onPlaybackChanged(null) }
            player.setOnCompletionListener {
                if (currentMessageId == messageId) {
                    stop()
                    onPlaybackChanged(null)
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (currentMessageId == messageId) {
                    stop()
                    onPlaybackChanged(null)
                }
                true
            }
            when (source) {
                is VoicePlaybackSource.RemoteUrl -> {
                    player.setDataSource(source.url)
                    player.setOnPreparedListener { prepared ->
                        // User may have tapped stop/another note while buffering.
                        if (currentMessageId == messageId && mediaPlayer === prepared) {
                            prepared.start()
                        }
                    }
                    player.prepareAsync()
                    // Show the playing state while buffering so the tap is
                    // visibly acknowledged and a second tap stops it.
                    onPlaybackChanged(messageId)
                }
                is VoicePlaybackSource.LegacyBase64 -> {
                    val bytes = Base64.decode(source.base64, Base64.DEFAULT)
                    val safeId = messageId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        .ifBlank { "note" }
                    val tempFile = File(context.cacheDir, "tj_play_$safeId.m4a")
                    tempFile.writeBytes(bytes)
                    player.setDataSource(tempFile.absolutePath)
                    player.prepare()
                    player.start()
                    onPlaybackChanged(messageId)
                }
                VoicePlaybackSource.None -> onPlaybackChanged(null)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to play voice note", e)
            stop()
            onPlaybackChanged(null)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        currentMessageId = null
        onStoppedCallback = null
    }
}

package com.torjanan.tjchatt.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import java.io.File

/**
 * Result of recording a real voice note in M4A/AAC format encoded as compact Base64.
 */
data class RecordedAudioNote(
    val base64: String,
    val durationSec: Long
)

/**
 * Handles real microphone voice note recording (MediaRecorder) and playback (MediaPlayer)
 * so voice messages work seamlessly across devices via Firestore.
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
                return null
            }
            val bytes = file.readBytes()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            file.delete()
            outputFile = null
            if (encoded.length > MAX_AUDIO_BASE64_CHARS) {
                Log.w(TAG, "Recorded audio exceeded max Base64 budget (${encoded.length})")
                null
            } else {
                RecordedAudioNote(base64 = encoded, durationSec = elapsedSec)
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

    private companion object {
        const val TAG = "AudioNoteRecorder"
        const val MAX_AUDIO_BASE64_CHARS = 155_000
    }
}

/**
 * Shared singleton audio player so only one voice note plays at a time.
 */
object AudioNotePlayer {
    private const val TAG = "AudioNotePlayer"
    private var mediaPlayer: MediaPlayer? = null
    private var currentMessageId: String? = null
    private var onStoppedCallback: (() -> Unit)? = null

    fun togglePlay(
        context: Context,
        messageId: String,
        audioBase64: String,
        onPlaybackChanged: (playingId: String?) -> Unit
    ) {
        if (currentMessageId == messageId && mediaPlayer?.isPlaying == true) {
            stop()
            onPlaybackChanged(null)
            return
        }

        stop()
        if (audioBase64.isBlank()) {
            onPlaybackChanged(null)
            return
        }

        try {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val safeId = messageId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "note" }
            val tempFile = File(context.cacheDir, "tj_play_$safeId.m4a")
            tempFile.writeBytes(bytes)

            val player = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    stop()
                    onPlaybackChanged(null)
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onPlaybackChanged(null)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            currentMessageId = messageId
            onStoppedCallback = { onPlaybackChanged(null) }
            onPlaybackChanged(messageId)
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

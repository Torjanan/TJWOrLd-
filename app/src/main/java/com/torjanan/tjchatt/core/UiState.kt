package com.torjanan.tjchatt.core

/**
 * Represents standard async UI loading, success, and error states.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/**
 * Tracks video preparation and Firebase Storage upload lifecycle.
 */
sealed interface VideoUploadState {
    data object Idle : VideoUploadState
    data object Preparing : VideoUploadState
    data class Uploading(
        val progress: Float,
        val bytesTransferred: Long,
        val totalBytes: Long,
        val stageLabel: String
    ) : VideoUploadState
    data class Success(val videoId: String) : VideoUploadState
    data class Error(val message: String) : VideoUploadState
}


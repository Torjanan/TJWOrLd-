package com.torjanan.tjchatt.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.torjanan.tjchatt.core.MediaDownloadHelper
import com.torjanan.tjchatt.core.TjDownloadKind

/** One download request from a menu / viewer button. */
data class TjDownloadRequest(
    val url: String?,
    val base64: String?,
    val kind: TjDownloadKind,
    val suggestedName: String? = null
)

/**
 * Returns a download starter for composables. Android 10+ saves through
 * MediaStore with no permission; Android 9 and below asks for the legacy
 * storage permission first and only then starts the pending download.
 * Progress/result arrive via toast + the Downloads notification channel.
 */
@Composable
fun rememberTjMediaDownloader(): (TjDownloadRequest) -> Unit {
    val context = LocalContext.current
    var pendingRequest by remember { mutableStateOf<TjDownloadRequest?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val request = pendingRequest
        pendingRequest = null
        if (request != null) {
            if (granted) {
                MediaDownloadHelper.downloadInBackground(
                    context = context,
                    url = request.url,
                    base64 = request.base64,
                    kind = request.kind,
                    suggestedName = request.suggestedName
                )
            } else {
                Toast.makeText(
                    context,
                    "Storage permission is needed to save downloads.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    return remember(context) {
        { request: TjDownloadRequest ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                MediaDownloadHelper.needsLegacyStoragePermission(context)
            ) {
                pendingRequest = request
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                MediaDownloadHelper.downloadInBackground(
                    context = context,
                    url = request.url,
                    base64 = request.base64,
                    kind = request.kind,
                    suggestedName = request.suggestedName
                )
            }
        }
    }
}

/** Standard "Download" row for post/video/reel overflow menus. */
@Composable
fun TjDownloadMenuItem(
    label: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            Icon(imageVector = Icons.Filled.Download, contentDescription = null)
        },
        onClick = onClick
    )
}

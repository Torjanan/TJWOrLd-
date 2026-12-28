package com.torjanan.tjchatt.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.MediaDownloadHelper
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.ui.theme.CreamSoft
import com.torjanan.tjchatt.ui.theme.GoldSoft
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft

/** One download request from a menu / viewer button. */
data class TjDownloadRequest(
    val url: String?,
    val base64: String?,
    val kind: TjDownloadKind,
    val suggestedName: String? = null,
    // Source content for the fresh don't-share/privacy re-check at
    // download tap (owner may have locked it after screen loaded).
    val sourceCollection: String? = null,
    val sourceId: String? = null,
    val sourceOwnerId: String? = null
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

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember(context) {
        { request: TjDownloadRequest ->
            fun start() {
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
            val collection = request.sourceCollection
            val sourceId = request.sourceId
            if (collection.isNullOrBlank() || sourceId.isNullOrBlank()) {
                start()
            } else {
                scope.launch {
                    val allowed = try {
                        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                        val uid = auth.currentUser?.uid.orEmpty()
                        if (uid.isNotBlank() && uid == request.sourceOwnerId) {
                            true
                        } else {
                            val doc = com.google.firebase.firestore.FirebaseFirestore
                                .getInstance().collection(collection)
                                .document(sourceId).get()
                                .let { task ->
                                    kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                                        task.addOnSuccessListener { cont.resume(it) }
                                        task.addOnFailureListener { cont.resume(null) }
                                    }
                                }
                            doc != null && doc.exists() &&
                                doc.getBoolean("allowShare") != false &&
                                doc.getString("visibility") != "private"
                        }
                    } catch (_: Throwable) {
                        false
                    }
                    if (allowed) {
                        start()
                    } else {
                        Toast.makeText(
                            context,
                            "Owner ne download band kar diya hai.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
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

/**
 * Download request for a chat message, or null when the message carries
 * no downloadable media. Only media this chat already shows the user is
 * offered (photo / chat video / voice note); the actual save still goes
 * through [MediaDownloadHelper]'s https + CDN-host allowlist, so a
 * blocked/private item that is not shown here never gains a download.
 */
fun chatMessageDownloadRequest(message: ChatMessage): TjDownloadRequest? {
    val chatVideo = if (message.messageType == "text" || message.messageType.isBlank()) {
        VideoUtils.parseChatVideoText(message.text)
    } else {
        null
    }
    return when {
        chatVideo != null && chatVideo.videoUrl.isNotBlank() -> TjDownloadRequest(
            url = chatVideo.videoUrl,
            base64 = null,
            kind = TjDownloadKind.VIDEO,
            suggestedName = "TJCHATT_${message.senderName}_video"
        )
        message.photoUrl.isNotBlank() || message.photoBase64.isNotBlank() ->
            TjDownloadRequest(
                url = message.photoUrl,
                base64 = message.photoBase64,
                kind = TjDownloadKind.IMAGE,
                suggestedName = "TJCHATT_${message.senderName}_photo"
            )
        message.messageType == "voice_note" &&
            (message.audioUrl.isNotBlank() || message.audioBase64.isNotBlank()) ->
            TjDownloadRequest(
                url = message.audioUrl,
                base64 = message.audioBase64,
                kind = TjDownloadKind.AUDIO,
                suggestedName = "TJCHATT_${message.senderName}_voice"
            )
        else -> null
    }
}

/**
 * Always-visible creamy rose "Download" pill (Abdul: chat video par
 * download option nazar nahi aata tha — sirf long-press ke peeche tha).
 * Sits on the media itself / in the viewer, label + icon, dark writing
 * on cream so it reads over any photo or video frame.
 */
@Composable
fun TjDownloadPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Download",
    testTag: String? = null
) {
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .shadow(8.dp, RoundedCornerShape(50), ambientColor = RosePrimary, spotColor = RosePrimary)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(CreamSoft, RoseSoft, GoldSoft)))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = label,
            tint = RoseDeep,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3A1F28)
        )
    }
}

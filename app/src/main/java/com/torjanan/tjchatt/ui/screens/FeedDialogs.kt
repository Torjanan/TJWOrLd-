package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjLengthCounter
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.core.graphics.toColorInt
import coil.compose.AsyncImage
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.AudioNotePlayer
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoMediaMetadata
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.Story
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.ui.components.ShimmerFeedSkeletonList
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.TjDownloadRequest
import com.torjanan.tjchatt.ui.components.TjUploadProgressCard
import com.torjanan.tjchatt.ui.components.rememberTjMediaDownloader
import com.torjanan.tjchatt.ui.components.HdQualityToggleChip
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.PrivacyChoiceSection
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.formatRelativeTime
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.FriendsIndigo
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.SunsetOrangeOnLight
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush

@Composable
internal fun CreatePostDialog(
    defaultVisibility: String = ContentVisibility.PUBLIC,
    onDismiss: () -> Unit,
    onPublish: (String, Uri?, Boolean, String?, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var content by rememberSaveable { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var sendInHd by remember { mutableStateOf(false) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoUploadError by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(TjPremiumTokens.SpaceLg)
            ) {
                Text(
                    text = strings.createPostLabel,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text(strings.shareUpdateHint) },
                    // Orphan-photo lock: had (rules/repo 2000) pehle dikhe,
                    // Post disabled ho, text mehfooz rahe — photo upload
                    // validation ke BAAD hi hota hai.
                    isError = content.trim().length > 2000,
                    supportingText = { TjLengthCounter(content.trim().length, 2000) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_post_input")
                )
                selectedUri?.let { uri ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = strings.selectedPostPhotoDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        )
                        IconButton(
                            onClick = { selectedUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(TjPremiumTokens.SpaceSm)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.removePhotoDesc,
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        testTag = "post_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                photoUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = strings.pickPhotoDesc)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.photo)
                    }
                    Row {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.cancel) }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = {
                                // Validation upload se pehle: had se zyada
                                // text par photo kabhi upload nahi hoti,
                                // warna orphan photo Cloudinary par reh jati.
                                if (content.trim().length > 2000) return@TjGlassButton
                                val uri = selectedUri
                                if (uri == null) {
                                    onPublish(content, null, sendInHd, null, visibility, allowShare)
                                } else if (!isUploadingPhoto) {
                                    // Cloudinary first; honest error + retry, no base64 fallback.
                                    isUploadingPhoto = true
                                    photoUploadError = null
                                    scope.launch {
                                        tjUploadPhoto(context, uri, hd = sendInHd).fold(
                                            onSuccess = { photoUrl ->
                                                isUploadingPhoto = false
                                                onPublish(content, uri, sendInHd, photoUrl, visibility, allowShare)
                                            },
                                            onFailure = { err ->
                                                isUploadingPhoto = false
                                                photoUploadError =
                                                    (err.localizedMessage ?: "Photo upload failed.") +
                                                        " Tap Post to retry."
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = (content.isNotBlank() || selectedUri != null) && content.trim().length <= 2000 && !isUploadingPhoto,
                            loading = isUploadingPhoto,
                            modifier = Modifier.testTag("publish_post_button")
                        ) {
                            Text(if (isUploadingPhoto) strings.uploadingPhoto else strings.postLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CreateStoryDialog(
    defaultVisibility: String = ContentVisibility.PUBLIC,
    uploadState: VideoUploadState,
    onDismiss: () -> Unit,
    onCancelUpload: () -> Unit,
    onResetUploadState: () -> Unit,
    onPublishTextOrPhoto: (String, String, Uri?, Boolean, String?, String, Boolean) -> Unit,
    onPublishVideo: (Uri, String, String, VideoMediaMetadata?, Boolean, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = listOf("#0E9F4C", "#073A1E", "#1D4ED8", "#9333EA", "#BE123C")
    var caption by rememberSaveable { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(palette.first()) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedVideoMeta by remember { mutableStateOf<VideoMediaMetadata?>(null) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var isInspecting by remember { mutableStateOf(false) }
    var sendInHd by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoUploadError by remember { mutableStateOf<String?>(null) }
    var visibility by remember(defaultVisibility) { mutableStateOf(defaultVisibility) }
    var allowShare by remember { mutableStateOf(true) }

    val inFlight = uploadState is VideoUploadState.Preparing || uploadState is VideoUploadState.Uploading

    LaunchedEffect(uploadState) {
        if (uploadState is VideoUploadState.Success) {
            onDismiss()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onResetUploadState()
            selectedPhotoUri = uri
            selectedVideoUri = null
            inspectedVideoMeta = null
            inspectError = null
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onResetUploadState()
            selectedPhotoUri = null
            selectedVideoUri = uri
            inspectedVideoMeta = null
            inspectError = null
            isInspecting = true
            scope.launch {
                val res = VideoUtils.inspectStoryVideo(context.applicationContext, uri)
                isInspecting = false
                res.fold(
                    onSuccess = { meta -> inspectedVideoMeta = meta },
                    onFailure = { err ->
                        inspectedVideoMeta = null
                        inspectError = err.message ?: "Unsupported or unreadable Story video."
                    }
                )
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!inFlight) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(TjPremiumTokens.ScreenPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(TjPremiumTokens.SpaceLg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.addStatusStory, style = MaterialTheme.typography.titleLarge)
                    TjGlassIconButton(
                        onClick = onDismiss,
                        enabled = !inFlight
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeStoryDialogDesc)
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 300) caption = it },
                    placeholder = { Text(strings.goodVibesHint) },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !inFlight,
                    isError = caption.trim().length > 300,
                    supportingText = { TjLengthCounter(caption.trim().length, 300) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_caption_input")
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Row(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                    palette.forEach { hex ->
                        val color = Color(hex.toColorInt())
                        // 48dp touch target, 32dp premium colour dot inside.
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(enabled = !inFlight) { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selectedHex == hex) 3.dp else 1.dp,
                                        color = if (selectedHex == hex) EmeraldNeon else Color.Gray,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                selectedPhotoUri?.let { uri ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = strings.storyPhotoPreviewDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        )
                        IconButton(
                            onClick = { selectedPhotoUri = null },
                            enabled = !inFlight,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(TjPremiumTokens.SpaceSm)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.removePhotoDesc,
                                tint = Color.White
                            )
                        }
                    }
                }

                if (selectedVideoUri != null) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Surface(
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(TjPremiumTokens.SpaceMd),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                            ) {
                                val thumbBitmap = remember(inspectedVideoMeta?.thumbnailBytes) {
                                    inspectedVideoMeta?.thumbnailBytes?.let { bytes ->
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    }
                                }
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap,
                                        contentDescription = strings.selectedStoryVideoPreviewDesc,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.VideoLibrary,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                if (isInspecting) {
                                    CircularProgressIndicator(
                                        color = EmeraldPrimary,
                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                    )
                                    Text(strings.inspectingVideo, style = MaterialTheme.typography.bodySmall)
                                } else inspectedVideoMeta?.let { meta ->
                                    Text(
                                        text = "${meta.displayName} • ${VideoUtils.formatVideoDuration(meta.durationMs)} • ${VideoUtils.formatFileSizeMb(meta.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                            if (!inFlight) {
                                IconButton(
                                    onClick = {
                                        selectedVideoUri = null
                                        inspectedVideoMeta = null
                                        inspectError = null
                                        onResetUploadState()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(TjPremiumTokens.SpaceSm)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = strings.removeVideoDesc,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                inspectError?.let { err ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Surface(
                        color = CallDeclineRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = CallDeclineRed,
                            modifier = Modifier.padding(TjPremiumTokens.SpaceSm)
                        )
                    }
                }

                if (uploadState is VideoUploadState.Preparing ||
                    uploadState is VideoUploadState.Uploading ||
                    uploadState is VideoUploadState.Error
                ) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    TjUploadProgressCard(
                        state = uploadState,
                        title = strings.uploadingStory,
                        onCancel = {
                            if (inFlight) onCancelUpload()
                            else {
                                onResetUploadState()
                                onDismiss()
                            }
                        },
                        onRetry = {
                            val uri = selectedVideoUri
                            if (uri != null && inspectedVideoMeta != null && inspectError == null && !isInspecting) {
                                onPublishVideo(
                                    uri, caption.trim(), selectedHex, inspectedVideoMeta, sendInHd,
                                    visibility, allowShare
                                )
                            }
                        },
                        cancelTestTag = "story_cancel_upload_button",
                        retryTestTag = "story_retry_upload_button",
                        progressTestTag = "story_upload_progress"
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_pick_photo_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = strings.pickStoryPhotoDesc, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.photo)
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !inFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_pick_video_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = strings.pickStoryVideoDesc, modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(strings.video)
                    }
                }
                Text(
                    text = strings.storyVideoSupport,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )

                if (selectedPhotoUri != null || selectedVideoUri != null) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    HdQualityToggleChip(
                        hdEnabled = sendInHd,
                        onToggle = { sendInHd = it },
                        enabled = !inFlight,
                        detailText = inspectedVideoMeta?.let {
                            VideoUtils.formatResolution(it.widthPx, it.heightPx).takeIf { r -> r.isNotBlank() }
                        },
                        testTag = "story_hd_toggle",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                photoUploadError?.let { error ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (inFlight || uploadState is VideoUploadState.Error) {
                        // Cancel / Retry are on the uploading card above.
                    } else {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.cancel) }
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        val canShare = if (selectedVideoUri != null) {
                            inspectedVideoMeta != null && inspectError == null && !isInspecting
                        } else {
                            caption.trim().isNotEmpty() || selectedPhotoUri != null
                        }
                        TjGlassButton(tone = TjGlassTone.PRIMARY,
                            onClick = {
                                val videoUri = selectedVideoUri
                                val photoUri = selectedPhotoUri
                                when {
                                    videoUri != null -> onPublishVideo(
                                        videoUri, caption.trim(), selectedHex, inspectedVideoMeta, sendInHd,
                                        visibility, allowShare
                                    )
                                    photoUri == null -> onPublishTextOrPhoto(
                                        caption.trim(), selectedHex, null, sendInHd, null,
                                        visibility, allowShare
                                    )
                                    !isUploadingPhoto -> {
                                        // Cloudinary first; honest error + retry, no base64 fallback.
                                        isUploadingPhoto = true
                                        photoUploadError = null
                                        scope.launch {
                                            tjUploadPhoto(context, photoUri, hd = sendInHd).fold(
                                                onSuccess = { photoUrl ->
                                                    isUploadingPhoto = false
                                                    onPublishTextOrPhoto(
                                                        caption.trim(), selectedHex, photoUri, sendInHd, photoUrl,
                                                        visibility, allowShare
                                                    )
                                                },
                                                onFailure = { err ->
                                                    isUploadingPhoto = false
                                                    photoUploadError =
                                                        (err.localizedMessage ?: "Photo upload failed.") +
                                                            " Tap Share to retry."
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            enabled = canShare && caption.trim().length <= 300 && !isUploadingPhoto,
                            loading = isUploadingPhoto,
                            modifier = Modifier.testTag("story_share_button")
                        ) {
                            Text(
                                when {
                                    isUploadingPhoto -> strings.uploadingPhoto
                                    selectedVideoUri != null -> strings.uploadShareLabel
                                    else -> strings.shareLabel
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun StoryViewerDialog(
    story: Story,
    isOwner: Boolean,
    onAuthorClick: (String) -> Unit = {},
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val downloadMedia = rememberTjMediaDownloader()
    val isVideoStory = story.videoUrl.isNotBlank()

    val bgColor = remember(story.backgroundHex) {
        try {
            Color(story.backgroundHex.toColorInt())
        } catch (_: Exception) {
            EmeraldDark
        }
    }

    var isMuted by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var showTapFeedback by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(story.id) {
        if (isVideoStory) {
            AudioNotePlayer.stop()
        }
    }

    LaunchedEffect(showTapFeedback, userPaused) {
        if (showTapFeedback) {
            delay(850L)
            showTapFeedback = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isVideoStory) {
                        Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(listOf(bgColor, Color.Black))
                    }
                )
        ) {
            if (isVideoStory) {
                var isBuffering by remember(story.videoUrl) { mutableStateOf(true) }
                var hasRenderedFirstFrame by remember(story.videoUrl) { mutableStateOf(false) }
                var playbackError by remember(story.videoUrl) { mutableStateOf<String?>(null) }
                var retryNonce by remember { mutableLongStateOf(0L) }

                val exoPlayer = remember(story.videoUrl, retryNonce) {
                    ExoPlayer.Builder(context).build().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(C.USAGE_MEDIA)
                                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                                .build(),
                            true
                        )
                        setHandleAudioBecomingNoisy(true)
                        repeatMode = Player.REPEAT_MODE_ONE
                        setMediaItem(MediaItem.fromUri(story.videoUrl))
                        playWhenReady = true
                        prepare()
                    }
                }

                LaunchedEffect(exoPlayer, isMuted) {
                    exoPlayer.volume = if (isMuted) 0f else 1f
                }

                LaunchedEffect(exoPlayer, userPaused, showDeleteConfirm) {
                    val shouldPlay = !userPaused && !showDeleteConfirm
                    exoPlayer.playWhenReady = shouldPlay
                    if (shouldPlay && exoPlayer.playbackState == Player.STATE_READY) {
                        exoPlayer.play()
                    } else if (!shouldPlay) {
                        exoPlayer.pause()
                    }
                }

                DisposableEffect(exoPlayer) {
                    val listener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            isBuffering = playbackState == Player.STATE_BUFFERING
                            if (playbackState == Player.STATE_READY) {
                                playbackError = null
                            }
                        }

                        override fun onRenderedFirstFrame() {
                            hasRenderedFirstFrame = true
                            isBuffering = false
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            isBuffering = false
                            playbackError = error.localizedMessage ?: "Unable to play story video."
                        }
                    }
                    exoPlayer.addListener(listener)
                    onDispose {
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }

                DisposableEffect(lifecycleOwner, exoPlayer) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                            Lifecycle.Event.ON_RESUME -> if (!userPaused && !showDeleteConfirm) {
                                exoPlayer.play()
                            }
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val view = LayoutInflater.from(ctx)
                            .inflate(R.layout.view_reel_player, FrameLayout(ctx), false) as PlayerView
                        view.apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(exoPlayer) {
                            detectTapGestures(
                                onTap = {
                                    userPaused = !userPaused
                                    showTapFeedback = true
                                }
                            )
                        }
                )

                if (!hasRenderedFirstFrame && story.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = story.thumbnailUrl,
                        contentDescription = strings.storyVideoThumbnailDesc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isBuffering && playbackError == null) {
                    CircularProgressIndicator(
                        color = EmeraldNeon,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                if (showTapFeedback && playbackError == null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (userPaused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (userPaused) strings.pausedLabel else strings.playingLabel,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                playbackError?.let { err ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(TjPremiumTokens.SpaceXl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = strings.playbackError,
                            tint = CallDeclineRed,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                        Text(
                            text = err,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                playbackError = null
                                isBuffering = true
                                hasRenderedFirstFrame = false
                                retryNonce += 1L
                            }
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = EmeraldNeon)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(strings.retry, color = EmeraldNeon)
                        }
                    }
                }
            } else if (story.photoUrl.isNotBlank() || story.photoBase64.isNotBlank()) {
                TjPhotoImage(
                    photoUrl = story.photoUrl,
                    photoBase64 = story.photoBase64,
                    contentDescription = strings.storyImageDesc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(TjPremiumTokens.SpaceLg)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
                    )
                    .padding(horizontal = TjPremiumTokens.SpaceLg, vertical = TjPremiumTokens.SpaceMd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = story.authorId.isNotBlank()) {
                            onDismiss()
                            onAuthorClick(story.authorId)
                        }
                        .testTag("story_author_profile")
                ) {
                    UserAvatar(
                        displayName = story.authorName,
                        avatarUrl = story.authorAvatarUrl,
                        size = TjPremiumTokens.AvatarMd
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Column {
                        Text(
                            text = story.authorName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatRelativeTime(story.createdAt),
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (isVideoStory) {
                    TjGlassIconButton(onClick = { isMuted = !isMuted }) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (isMuted) strings.unmuteStoryLabel else strings.muteStoryLabel,
                            tint = LocalContentColor.current
                        )
                    }
                }
                if ((isOwner || story.allowShare) &&
                    (isVideoStory || story.photoUrl.isNotBlank() ||
                        story.photoBase64.isNotBlank())
                ) {
                    TjGlassIconButton(
                        onClick = {
                            downloadMedia(
                                if (isVideoStory) {
                                    TjDownloadRequest(
                                        url = story.videoUrl,
                                        base64 = null,
                                        kind = TjDownloadKind.VIDEO,
                                        suggestedName = "TJCHATT_${story.authorName}_story",
                                        sourceCollection = "stories",
                                        sourceId = story.id,
                                        sourceOwnerId = story.authorId
                                    )
                                } else {
                                    TjDownloadRequest(
                                        url = story.photoUrl,
                                        base64 = story.photoBase64,
                                        kind = TjDownloadKind.IMAGE,
                                        suggestedName = "TJCHATT_${story.authorName}_story",
                                        sourceCollection = "stories",
                                        sourceId = story.id,
                                        sourceOwnerId = story.authorId
                                    )
                                }
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = strings.downloadStoryDesc,
                            tint = Color.White
                        )
                    }
                }
                if (isOwner && onChangePrivacy != null) {
                    TjGlassIconButton(onClick = { showPrivacyDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = strings.changePrivacyDesc,
                            tint = LocalContentColor.current
                        )
                    }
                }
                if (!isOwner) {
                    com.torjanan.tjchatt.ui.components.ReportIconButton(
                        target = com.torjanan.tjchatt.data.repository.ReportTarget(
                            targetType = "story",
                            targetId = story.id,
                            reportedUserId = story.authorId,
                            label = story.authorName
                        )
                    )
                }
                if (isOwner) {
                    TjGlassIconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.deleteStoryDesc,
                            tint = LocalContentColor.current
                        )
                    }
                }
                TjGlassIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.closeStoryDesc,
                        tint = LocalContentColor.current
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                    )
                    .padding(horizontal = TjPremiumTokens.SpaceLg, vertical = TjPremiumTokens.SpaceLg)
            ) {
                if (story.caption.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd)
                    ) {
                        Text(
                            text = story.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(TjPremiumTokens.SpaceMd)
                        )
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                if (isOwner) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = strings.viewersDesc,
                        tint = EmeraldNeon,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.viewersLabel.format(story.viewersCount),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    if (showPrivacyDialog && onChangePrivacy != null) {
        com.torjanan.tjchatt.ui.components.ChangePrivacyDialog(
            initialVisibility = story.visibility,
            initialAllowShare = story.allowShare,
            onDismiss = { showPrivacyDialog = false },
            onSave = { visibility, allowShare ->
                onChangePrivacy("stories", story.id, visibility, allowShare)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteStoryTitle) },
            text = { Text(strings.deleteStoryBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(strings.delete, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

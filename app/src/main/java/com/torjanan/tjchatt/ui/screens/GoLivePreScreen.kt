package com.torjanan.tjchatt.ui.screens
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

import com.torjanan.tjchatt.ui.components.tjLiveCreamyBackdrop
import com.torjanan.tjchatt.ui.components.tjSapphireTopScrim
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireInk
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.LIVE_BROADCAST_CATEGORIES
import com.torjanan.tjchatt.data.model.LiveFilterPreset
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.CameraXPreviewBox
import com.torjanan.tjchatt.ui.components.TjCreateHeartOrb
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.TjGlassTone

@Composable
fun GoLivePreScreen(
    currentUser: PublicProfile?,
    isPausedByCall: Boolean,
    onClose: () -> Unit,
    onStartLive: (
        title: String,
        category: String,
        coverUri: Uri?,
        filterPreset: LiveFilterPreset,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        slowModeSeconds: Int,
        bannedWordsEnabled: Boolean,
        bannedWords: List<String>,
        visibility: String,
        allowShare: Boolean,
        onFinished: () -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    BackHandler { onClose() }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPerm = result[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasMicPerm = result[Manifest.permission.RECORD_AUDIO] ?: hasMicPerm
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm || !hasMicPerm) {
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Chat") }
    var selectedFilter by remember { mutableStateOf(LiveFilterPreset.STUDIO_GLOW) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var cameraEnabled by remember { mutableStateOf(true) }
    var micEnabled by remember { mutableStateOf(true) }
    var isFrontCamera by remember { mutableStateOf(true) }
    var slowModeSeconds by remember { mutableIntStateOf(0) }
    var bannedWordsEnabled by remember { mutableStateOf(true) }
    var bannedWordsRaw by remember { mutableStateOf("spam, scam") }
    var showModerationAdvanced by remember { mutableStateOf(false) }
    // Seedha camera-first screen: categories/filters/moderation sirf
    // "More options" kholne par; default mein title+privacy+Go Live.
    var showMoreOptions by remember { mutableStateOf(false) }
    var isStarting by remember { mutableStateOf(false) }
    var visibility by remember(currentUser?.visibility) {
        mutableStateOf(ContentVisibility.normalize(currentUser?.visibility))
    }
    var allowShare by remember { mutableStateOf(true) }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coverUri = uri
    }

    // Design 13: camera full-screen, creamy bunyad, sapphire top.
    Box(modifier = Modifier.fillMaxSize().then(tjLiveCreamyBackdrop())) {
        CameraXPreviewBox(
            hasCameraPermission = hasCameraPerm,
            cameraEnabled = cameraEnabled,
            isFrontCamera = isFrontCamera,
            filterPreset = selectedFilter,
            isPausedByOverlay = isPausedByCall,
            hostName = currentUser?.displayName.orEmpty(),
            hostAvatarUrl = currentUser?.avatarUrl.orEmpty()
        )

        // Create 3 heart: camera full-screen pehchan orb (sajawat;
        // saare camera/live controls maujooda hi hain).
        TjCreateHeartOrb(
            size = 54.dp,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.CenterEnd)
                .padding(end = TjPremiumTokens.ScreenPadding)
        )

        // Top studio controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tjSapphireTopScrim()
                .statusBarsPadding()
                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = RoyalSapphireInk.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_go_live_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = strings.closeGoLive, tint = Color.White)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                StudioCircleToggle(
                    icon = Icons.Default.Cameraswitch,
                    contentDescription = strings.flipCamera,
                    active = true,
                    onClick = { isFrontCamera = !isFrontCamera },
                    testTag = "flip_camera_button"
                )
                StudioCircleToggle(
                    icon = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    contentDescription = if (cameraEnabled) strings.turnCameraOff else strings.turnCameraOn,
                    active = cameraEnabled,
                    onClick = { cameraEnabled = !cameraEnabled },
                    testTag = "toggle_prelive_camera"
                )
                StudioCircleToggle(
                    icon = if (micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = if (micEnabled) strings.muteMicrophone else strings.unmuteMicrophone,
                    active = micEnabled,
                    onClick = { micEnabled = !micEnabled },
                    testTag = "toggle_prelive_mic"
                )
            }
        }

        // Bottom frosted setup studio card
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = UniverseGlassDark.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = TjPremiumTokens.SpaceLg, vertical = TjPremiumTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
            ) {
                // VVIP branding: rose-gold bar + studio mark.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TjPremiumTokens.SpaceXs)
                        .background(
                            Brush.horizontalGradient(listOf(RoyalSapphireDeep, TjGold, RoyalSapphire)),
                            RoundedCornerShape(TjPremiumTokens.RadiusPill)
                        )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sensors, contentDescription = null, tint = RoyalSapphireSoft, modifier = Modifier.size(TjPremiumTokens.IconMd))
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.liveStudioTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                if (!hasCameraPerm || !hasMicPerm) {
                    Surface(
                        onClick = {
                            permissionsLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = LiveCrimson.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, LiveCrimson)
                    ) {
                        Text(
                            text = strings.cameraPreviewPhoneOnly,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                        )
                    }
                }

                // Batch 2 structure: studio sections tartib se —
                // cover/title, privacy, phir more options.
                TjSectionHeader(title = strings.liveCover, accent = LiveRose, darkSurface = true)
                // Cover picker + Title row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                ) {
                    Surface(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("pick_live_cover_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (coverUri != null) {
                                AsyncImage(
                                    model = coverUri,
                                    contentDescription = strings.liveCoverDesc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = strings.addCover,
                                        tint = Color.White,
                                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                                    )
                                    Text(
                                        text = strings.liveCover,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        placeholder = { Text(strings.liveTitleHint, color = Color.White.copy(alpha = 0.55f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = LiveRose,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_title_input")
                    )
                }

                TjSectionHeader(title = strings.privacySecurity, accent = LiveRose, darkSurface = true)
                // Privacy: ek chhoti line, text kabhi tootta nahi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple(ContentVisibility.PUBLIC, strings.visPublic, Icons.Default.Public),
                        Triple(ContentVisibility.FRIENDS, strings.visFriends, Icons.Default.People),
                        Triple(ContentVisibility.PRIVATE, strings.visPrivate, Icons.Default.Lock)
                    ).forEach { (value, label, icon) ->
                        TjGlassButton(
                            tone = if (visibility == value) TjGlassTone.DANGER else TjGlassTone.NEUTRAL,
                            compact = true,
                            selected = visibility == value,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            onClick = { visibility = value },
                            modifier = Modifier.weight(1f).testTag("visibility_$value")
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (allowShare) strings.shareDownloadAllowed else strings.dontShareLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Switch(
                        checked = allowShare,
                        onCheckedChange = { allowShare = it },
                        modifier = Modifier.testTag("allow_share_toggle")
                    )
                }

                // More options: category, filter, moderation (band default)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                        .clickable { showMoreOptions = !showMoreOptions }
                        .padding(vertical = TjPremiumTokens.SpaceXs)
                        .testTag("live_more_options"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.size(TjPremiumTokens.IconSm))
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = "$selectedCategory • ${selectedFilter.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = if (showMoreOptions) strings.hideLabel else strings.moreOptions,
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveRose,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showMoreOptions) {
                    TjSectionHeader(title = strings.moreOptions, accent = LiveRose, darkSurface = true)
                    // Categories
                    LazyRow(
                        contentPadding = PaddingValues(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        items(LIVE_BROADCAST_CATEGORIES) { cat ->
                            TjGlassButton(
                                tone = if (selectedCategory == cat) TjGlassTone.DANGER else TjGlassTone.NEUTRAL,
                                compact = true,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            ) {
                                Text(cat)
                            }
                        }
                    }

                    // Beauty / Filter options
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LiveGold,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = strings.beautyFilters,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        items(LiveFilterPreset.entries) { preset ->
                            val active = selectedFilter == preset
                            Surface(
                                onClick = { selectedFilter = preset },
                                shape = RoundedCornerShape(50),
                                color = if (active) LiveGold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) LiveGold else Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier.testTag("prelive_filter_${preset.id}")
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) LiveGold else Color.White,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                                )
                            }
                        }
                    }

                    // Moderation toggle header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
                            .clickable { showModerationAdvanced = !showModerationAdvanced }
                            .padding(vertical = TjPremiumTokens.SpaceXs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(TjPremiumTokens.IconSm)
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(
                                text = strings.moderationSlowFilterLine.format(
                                    if (slowModeSeconds == 0) strings.offLabel else "${slowModeSeconds}s",
                                    if (bannedWordsEnabled) strings.onLabel else strings.offLabel
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = if (showModerationAdvanced) strings.hideLabel else strings.configureLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = LiveRose,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (showModerationAdvanced) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            listOf(0, 5, 15, 30).forEach { sec ->
                                TjGlassButton(
                                    tone = if (slowModeSeconds == sec) TjGlassTone.DANGER else TjGlassTone.NEUTRAL,
                                    compact = true,
                                    selected = slowModeSeconds == sec,
                                    onClick = { slowModeSeconds = sec }
                                ) {
                                    Text(if (sec == 0) strings.noSlow else "${sec}s")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.autoBlockWords,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Switch(
                                checked = bannedWordsEnabled,
                                onCheckedChange = { bannedWordsEnabled = it }
                            )
                        }
                        if (bannedWordsEnabled) {
                            OutlinedTextField(
                                value = bannedWordsRaw,
                                onValueChange = { bannedWordsRaw = it },
                                label = { Text(strings.bannedWordsHint, color = Color.White.copy(alpha = 0.7f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = LiveRose,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                TjGlassButton(tone = TjGlassTone.NEUTRAL,
                    onClick = {
                        if (isStarting) return@TjGlassButton
                        isStarting = true
                        onStartLive(
                            title,
                            selectedCategory,
                            coverUri,
                            selectedFilter,
                            cameraEnabled,
                            micEnabled,
                            slowModeSeconds,
                            bannedWordsEnabled,
                            LiveModerationUtils.parseBannedWordsInput(bannedWordsRaw),
                            visibility,
                            allowShare
                        ) {
                            isStarting = false
                            // Live push: recipientUid = host; Worker fans out to friends/followers.
                            currentUser?.userId?.let { hostId ->
                                TjPush.notify(
                                    hostId,
                                    PushNotifyClient.EVENT_LIVE,
                                    title.ifBlank { "TJ CHATT LIVE" }
                                )
                            }
                        }
                    },
                    enabled = !isStarting && currentUser != null,
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_live_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(RoyalSapphireDeep, RoyalSapphire))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isStarting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(TjPremiumTokens.IconLg)
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = strings.goLive,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioCircleToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) RoyalSapphireInk.copy(alpha = 0.62f) else LiveCrimson.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, TjGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(TjPremiumTokens.IconMd))
        }
    }
}

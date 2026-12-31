package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjOptionColors
import com.google.firebase.auth.auth
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.ProfileContentLogic
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.OnlineSyncPill
import com.torjanan.tjchatt.ui.components.PostCard
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.components.TjSegmentedTabs
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.components.VisibilityPicker
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveRose
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.EmeraldDark
import com.torjanan.tjchatt.ui.theme.EmeraldDeep
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.EmeraldTeal
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.ProfileIndigo
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.components.TjPhotoImage
import com.torjanan.tjchatt.ui.components.rememberBase64Bitmap
import com.torjanan.tjchatt.ui.components.FullScreenPhotoUrlDialog
import com.torjanan.tjchatt.ui.components.tjUploadPhoto
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.TjPush

@Composable
fun SettingsScreen(
    email: String?,
    localPrefs: LocalAppPreferences,
    privateAccount: PrivateAccount?,
    allProfiles: List<PublicProfile>,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleTurnRelayOnly: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleBlockUser: (String, List<String>) -> Unit,
    onLogout: () -> Unit,
    accountVisibility: String = ContentVisibility.PUBLIC,
    onAccountVisibilityChange: (String) -> Unit = {},
    onToggleUniverseLiteMode: (Boolean) -> Unit = {},
    onToggleHideLockscreen: (Boolean) -> Unit = {},
    onToggleHideOnline: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var deleteAccountStep by remember { mutableStateOf<String?>(null) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }
    var deleteAccountDone by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    val hasPasswordProvider = com.google.firebase.Firebase.auth.currentUser
        ?.providerData?.any { it.providerId == "password" } == true
    var appCheckDiag by remember { mutableStateOf<com.torjanan.tjchatt.core.AppCheckDiagnostic?>(null) }
    var lastCrashReport by remember {
        mutableStateOf(com.torjanan.tjchatt.core.CrashReporter.getLastCrashReport(context))
    }
    var osNotificationsAllowed by remember {
        mutableStateOf(com.torjanan.tjchatt.core.TjNotificationHelper.canPostNotifications(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                osNotificationsAllowed = com.torjanan.tjchatt.core.TjNotificationHelper.canPostNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = strings.headerSettings,
            subtitle = "Account, Theme & Digital Universe",
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.SETTINGS
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            item {
                val isDark = MaterialTheme.colorScheme.background.red < 0.2f
                Card(
                    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                    border = BorderStroke(
                        0.9.dp,
                        Brush.verticalGradient(
                            if (isDark) listOf(SpecularWhiteHigh, SpecularWhiteLow)
                            else listOf(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        )
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Filled.Person,
                            title = strings.account,
                            subtitle = email ?: "Signed in with Google",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = strings.privacySecurity,
                            subtitle = "Zero-trust rules & offline persistence active",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Notifications,
                            title = strings.headerNotifications,
                            subtitle = "Calls, messages & friend requests (in-app + background)",
                            checked = localPrefs.notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = "Online status chhupao",
                            subtitle = "Doosron ko online/last-active nahi dikhega",
                            checked = localPrefs.hideOnlineStatus,
                            onCheckedChange = onToggleHideOnline,
                            testTag = "hide_online_switch"
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = "Hide on lock screen",
                            subtitle = "Message name/preview lock screen par nahi dikhega",
                            checked = localPrefs.hideLockscreenPreview,
                            onCheckedChange = onToggleHideLockscreen,
                            testTag = "hide_lockscreen_switch"
                        )
                        if (!osNotificationsAllowed) {
                            HorizontalDivider()
                            SettingsActionRow(
                                icon = Icons.Filled.Notifications,
                                title = "OS Notifications Blocked",
                                subtitle = "Tap to allow TJ CHATT notifications in Android Settings",
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    } else {
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                }
                            )
                        }
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.DarkMode,
                            title = strings.appearance,
                            subtitle = if (localPrefs.darkMode) "Warm Plum active" else "Creamy Light active",
                            checked = localPrefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            testTag = "dark_mode_switch"
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Explore,
                            title = "3D Universe Eco Mode (2D)",
                            subtitle = if (localPrefs.universeLiteMode) "Lightweight 2D battery saver enabled" else "Interactive 3D orbital canvas active",
                            checked = localPrefs.universeLiteMode,
                            onCheckedChange = onToggleUniverseLiteMode,
                            testTag = "universe_eco_mode_switch"
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Language,
                            title = strings.language,
                            subtitle = localPrefs.language,
                            onClick = { showLanguageDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Block,
                            title = strings.blockedUsers,
                            subtitle = "${privateAccount?.blockedUserIds?.size ?: 0} blocked",
                            onClick = { showBlockedDialog = true }
                        )
                        if (com.torjanan.tjchatt.BuildConfig.DEBUG) {
                        HorizontalDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.WifiTethering,
                            title = "TURN Relay-Only Test Mode",
                            subtitle = if (com.torjanan.tjchatt.call.TurnCredentialProvider.isTurnEndpointConfigured()) {
                                "Force WebRTC calls through TURN relay only"
                            } else {
                                "TURN endpoint not configured yet (STUN active)"
                            },
                            checked = localPrefs.turnRelayOnlyTest,
                            onCheckedChange = onToggleTurnRelayOnly,
                            testTag = "turn_relay_only_switch"
                        )
                        }
                        if (com.torjanan.tjchatt.BuildConfig.DEBUG) {
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.BugReport,
                            title = "App Check & Call Diagnostics",
                            subtitle = if (lastCrashReport.isNullOrBlank()) {
                                "Verify TURN, App Check & device crash logs"
                            } else {
                                "Previous crash log saved • Tap to view or copy"
                            },
                            onClick = {
                                lastCrashReport = com.torjanan.tjchatt.core.CrashReporter.getLastCrashReport(context)
                                showDiagnosticsDialog = true
                                scope.launch {
                                    appCheckDiag = com.torjanan.tjchatt.core.diagnoseAppCheck(context, forceRefresh = false)
                                }
                            }
                        )
                        }
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = strings.privacyPolicy,
                            subtitle = strings.termsOfUse,
                            onClick = { showPolicyDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = strings.helpSync,
                            subtitle = "Multi-device cloud sync & offline queue",
                            onClick = { showAboutDialog = true }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Info,
                            title = strings.aboutApp,
                            subtitle = "Version ${com.torjanan.tjchatt.BuildConfig.VERSION_NAME} • By TOR JANAN",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }

            item {
                // Email verification resend (pentest P1): unverified
                // password accounts cannot post/chat/LIVE until verified.
                val authUser = com.google.firebase.Firebase.auth.currentUser
                if (authUser?.email != null && !authUser.isEmailVerified) {
                    var verifyMsg by remember { mutableStateOf<String?>(null) }
                    TjGlassButton(tone = TjGlassTone.PRIMARY,
                        onClick = {
                            scope.launch {
                                val r = com.torjanan.tjchatt.data.auth.resendEmailVerification()
                                verifyMsg = if (r.isSuccess) {
                                    "Verification link bhej diya, email check karo 🌸"
                                } else {
                                    r.exceptionOrNull()?.message ?: "Dobara koshish karo"
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("resend_verification_button")
                    ) {
                        Text(
                            verifyMsg ?: "Email verify karo — link dobara bhejo",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                TjGlassButton(tone = TjGlassTone.DANGER,
                    onClick = { showDeleteAccountConfirm = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_account_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteForever,
                        contentDescription = "Account delete karo",
                        tint = CallDeclineRed
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        "Account delete karo",
                        style = MaterialTheme.typography.titleSmall,
                        color = CallDeclineRed
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                TjGlassButton(tone = TjGlassTone.DANGER,
                    onClick = { showLogoutConfirm = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.logout, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = {
                if (deleteAccountStep == null) showDeleteAccountConfirm = false
            },
            title = { Text(strings.accountDeleteTitle, color = CallDeclineRed) },
            text = {
                Column {
                    if (hasPasswordProvider && !deleteAccountDone) {
                        androidx.compose.material3.OutlinedTextField(
                            value = deletePassword,
                            onValueChange = { deletePassword = it },
                            label = { Text(strings.enterYourPassword) },
                            singleLine = true,
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                                .testTag("delete_account_password")
                        )
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    }
                    val step = deleteAccountStep
                    val error = deleteAccountError
                    when {
                        deleteAccountDone -> Text(
                            "Account delete ho gaya hai. Ab tum login screen par jaoge."
                        )
                        error != null -> Text(error)
                        step != null -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(TjPremiumTokens.IconMd),
                                    strokeWidth = 2.dp,
                                    color = CallDeclineRed
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(strings.deletingStep.format(step))
                            }
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Text(
                                "App band mat karo. Agar beech mein ruk jaye to " +
                                    "dobara login karke yahi se phir delete kar sakte ho.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> Text(
                            "Ye wapas nahi aayega. Tumhari profile, handle, posts, " +
                                "videos, reels, stories, media files, dostiyan, follows " +
                                "aur private data hamesha ke liye delete ho jayega.\n\n" +
                                "Pehle dobara Google sign-in karna hoga taake pakka ho " +
                                "ke account tumhara hi hai. Dusre ka data kabhi nahi mitega."
                        )
                    }
                }
            },
            confirmButton = {
                when {
                    deleteAccountDone -> TjGlassButton(
                        tone = TjGlassTone.PRIMARY,
                        compact = true,
                        onClick = {
                            showDeleteAccountConfirm = false
                            onLogout()
                        }
                    ) { Text(strings.okay) }
                    deleteAccountStep != null -> {}
                    else -> TjGlassButton(
                        tone = TjGlassTone.DANGER,
                        compact = true,
                        onClick = {
                            deleteAccountError = null
                            deleteAccountStep = "Sign-in verify"
                            scope.launch {
                                val reauth = if (hasPasswordProvider) {
                                    com.torjanan.tjchatt.data.auth
                                        .reauthenticateWithEmail(deletePassword)
                                } else {
                                    val credentialManager =
                                        androidx.credentials.CredentialManager.create(context)
                                    com.torjanan.tjchatt.data.auth
                                        .reauthenticateWithGoogle(context, credentialManager)
                                }
                                if (reauth.isFailure) {
                                    deleteAccountStep = null
                                    deleteAccountError = reauth.exceptionOrNull()?.message
                                        ?: "Google sign-in verify nahi hua. Kuch delete nahi hua."
                                    return@launch
                                }
                                try {
                                    val repository =
                                        com.torjanan.tjchatt.data.repository.AccountDeleteRepository(
                                            com.google.firebase.firestore.FirebaseFirestore.getInstance(
                                                context.getString(
                                                    com.torjanan.tjchatt.R.string.firestore_database_id
                                                )
                                            )
                                        )
                                    repository.deleteAccountData { step ->
                                        deleteAccountStep = step
                                    }
                                    deleteAccountStep = null
                                    deleteAccountDone = true
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    deleteAccountStep = null
                                    deleteAccountError = e.message
                                        ?: "Account pura delete nahi hua. Dobara try karo."
                                }
                            }
                        },
                        modifier = Modifier.testTag("delete_account_confirm")
                    ) {
                        Text(
                            if (deleteAccountError != null) "Dobara try karo"
                            else if (hasPasswordProvider) "Password se verify karke delete karo" else "Google se verify karke delete karo",
                            color = CallDeclineRed
                        )
                    }
                }
            },
            dismissButton = {
                if (deleteAccountStep == null && !deleteAccountDone) {
                    TjGlassButton(
                        tone = TjGlassTone.NEUTRAL,
                        compact = true,
                        onClick = { showDeleteAccountConfirm = false }
                    ) { Text(strings.cancel) }
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logout) },
            text = { Text(strings.signInAgainBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.DANGER, compact = true,
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text(strings.logout, color = CallDeclineRed)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showLogoutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "Urdu", "Pashto", "Arabic", "Spanish")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.selectLanguage) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = TjPremiumTokens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = localPrefs.language == lang,
                                onClick = {
                                    onChangeLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Text(lang)
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showLanguageDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showBlockedDialog) {
        val blockedIds = privateAccount?.blockedUserIds.orEmpty()
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text(strings.blockedUsers) },
            text = {
                if (blockedIds.isEmpty()) {
                    Text(strings.noBlockedBody)
                } else {
                    Column {
                        blockedIds.forEach { uid ->
                            val user = allProfiles.firstOrNull { it.userId == uid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = TjPremiumTokens.SpaceSm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(user?.displayName ?: uid)
                                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { onToggleBlockUser(uid, blockedIds) }) {
                                    Text(strings.unblock)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showBlockedDialog = false }) { Text(strings.done) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacySecurity) },
            text = {
                Column {
                    VisibilityPicker(
                        visibility = ContentVisibility.normalize(accountVisibility),
                        onVisibilityChange = onAccountVisibilityChange,
                        label = "Account privacy"
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        "Ye setting tumhari profile aur nayi post / photo / video / reel / story / LIVE ka default hai. " +
                            "Purani content ki privacy is se nahi badlegi. Private account search mein nahi ayega aur nayi friend request bhi nahi le sakega. " +
                            "Your account is secured via Google Sign-In and Firebase App Check."
                    )
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showPrivacyDialog = false }) { Text(strings.okay) }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    Text(
                        "TJ CHATT tumhara data sirf app chalane ke liye istemal karta hai: " +
                            "Google sign-in, profile, posts, chat, calls, LIVE aur notifications. " +
                            "Private/friends content sirf unhi logon ko dikhta hai jin ko tum ijazat do. " +
                            "Don't-share lock wali cheez doosre download/share nahi kar sakte. " +
                            "TJ AI ko bheja gaya text/image jawab banane ke liye AI service ko jata hai; " +
                            "password, CNIC ya bank detail TJ AI ko mat bhejo. " +
                            "Coins/gifts sirf app ke andar score hain, cash ka koi promise nahi.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(strings.termsOfUse, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Doosron ko tang karna, fake account, spam, ghalat/abusive content aur " +
                            "kisi ki private cheez baghair ijazat share karna mana hai. " +
                            "Aisa content report/block/delete ho sakta hai. " +
                            "Apna account aur phone apni zimmedari hai; password kisi ko mat do.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Sawal ya masla ho to app ke andar Feedback se bhejo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showPolicyDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showDiagnosticsDialog && com.torjanan.tjchatt.BuildConfig.DEBUG) {
        val turnConfigured = com.torjanan.tjchatt.call.TurnCredentialProvider.isTurnEndpointConfigured()
        val diag = appCheckDiag
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Network & Crash Diagnostics") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    Text(
                        text = if (turnConfigured) {
                            "• WebRTC TURN Broker: Configured"
                        } else {
                            "• WebRTC TURN Broker: NOT CONFIGURED (using STUN only). Deploy backend/turn-token-service and set TURN_CREDENTIALS_ENDPOINT in Secrets/.env."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• TURN Relay-Only Test Mode: ${if (localPrefs.turnRelayOnlyTest) "ENABLED (RELAY)" else "OFF (ALL)"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (diag == null) {
                            "• Firebase App Check: Checking..."
                        } else {
                            "• Firebase App Check (${diag.providerName}): ${diag.statusMessage}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (diag != null) {
                        Text(
                            text = "• Firebase Project: ${diag.firebaseProjectId}\n• Android App ID: ${diag.firebaseAppId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!diag?.debugTokenUuid.isNullOrBlank()) {
                        Text(
                            text = "Debug Token UUID: ${diag?.debugTokenUuid}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "• Last Recorded Crash:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = lastCrashReport ?: "No crashes recorded on this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lastCrashReport == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                        onClick = {
                            scope.launch {
                                appCheckDiag = com.torjanan.tjchatt.core.diagnoseAppCheck(context, forceRefresh = true)
                            }
                        }
                    ) { Text("Verify") }
                    if (!lastCrashReport.isNullOrBlank()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                try {
                                    com.torjanan.tjchatt.core.copySensitiveText(
                                        context, "TJ CHATT Crash Log", lastCrashReport
                                    )
                                    android.widget.Toast.makeText(context, strings.copied, android.widget.Toast.LENGTH_SHORT).show()
                                } catch (_: Throwable) {
                                }
                            }
                        ) { Text("Copy Crash") }
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                com.torjanan.tjchatt.core.CrashReporter.clearLastCrashReport(context)
                                lastCrashReport = null
                            }
                        ) { Text("Clear Log") }
                    } else if (!diag?.debugTokenUuid.isNullOrBlank()) {
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                try {
                                    com.torjanan.tjchatt.core.copySensitiveText(
                                        context, "App Check Debug Token", diag?.debugTokenUuid
                                    )
                                    android.widget.Toast.makeText(context, strings.copied, android.widget.Toast.LENGTH_SHORT).show()
                                } catch (_: Throwable) {
                                }
                            }
                        ) { Text("Copy Token") }
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDiagnosticsDialog = false }) { Text(strings.close) }
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("🌸 TJ CHATT by TOR JANAN", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Connect • Chat • Share\n\n" +
                        "• Creamy-rose VVIP design, asan istemal, har screen premium.\n" +
                        "• Chat, group, voice note, call, LIVE, reels aur stories ek hi jagah.\n" +
                        "• TJ AI assistant app ke andar, privacy aur safety locks ke sath.\n" +
                        "• Internet band ho to message queue mein mehfooz, wapas ane par khud jata hai."
                )
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showAboutDialog = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                .background(TjOptionColors.forTitle(title).copy(alpha = 0.28f))
                .border(1.2.dp, TjOptionColors.forTitle(title).copy(alpha = 0.65f), RoundedCornerShape(TjPremiumTokens.RadiusSm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = TjOptionColors.forTitle(title),
                modifier = Modifier.size(TjPremiumTokens.IconMd)
            )
        }
        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(TjPremiumTokens.RadiusSm))
                .background(TjOptionColors.forTitle(title).copy(alpha = 0.28f))
                .border(1.2.dp, TjOptionColors.forTitle(title).copy(alpha = 0.65f), RoundedCornerShape(TjPremiumTokens.RadiusSm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = TjOptionColors.forTitle(title),
                modifier = Modifier.size(TjPremiumTokens.IconMd)
            )
        }
        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

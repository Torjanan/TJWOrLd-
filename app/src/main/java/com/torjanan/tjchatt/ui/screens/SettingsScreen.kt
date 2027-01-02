package com.torjanan.tjchatt.ui.screens
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import com.google.firebase.auth.auth
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.PrivateAccount
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.TjGlassBubbleCard
import com.torjanan.tjchatt.ui.components.TjDockPanel
import com.torjanan.tjchatt.ui.components.TjSectionHeader
import com.torjanan.tjchatt.ui.components.tjCreamyBackdrop
import com.torjanan.tjchatt.ui.components.VisibilityPicker
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.TjUniverseSection
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone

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

    // Batch 4 Settings 3+4: sapphire top, pearl cards, creamy base.
    Column(modifier = Modifier.fillMaxSize().then(tjCreamyBackdrop(TjScreenColour.PEARL_LAVENDER))) {
        EmeraldHeaderBar(
            title = strings.headerSettings,
            subtitle = strings.settingsSubtitle,
            showBack = true,
            onBack = onBack,
            section = TjUniverseSection.SETTINGS,
            colour = TjScreenColour.ROYAL_SAPPHIRE
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            // Batch 2 structure: ek lamba card khatam — ab grouped
            // sections, har group ka apna header + glass panel.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                TjSectionHeader(title = strings.account, accent = PearlLavenderDeep)
                TjDockPanel(accent = PearlLavenderDeep, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Filled.Person,
                            title = strings.account,
                            subtitle = email ?: strings.signedInWithGoogle,
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = strings.privacySecurity,
                            subtitle = strings.zeroTrustSubtitle,
                            onClick = { showPrivacyDialog = true }
                        )
                    }
                }
                TjSectionHeader(title = strings.headerNotifications, accent = PearlLavenderDeep)
                TjDockPanel(accent = PearlLavenderDeep, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsToggleRow(
                            icon = Icons.Filled.Notifications,
                            title = strings.headerNotifications,
                            subtitle = strings.notifCallsMessagesSubtitle,
                            checked = localPrefs.notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = strings.hideOnlineStatusTitle,
                            subtitle = strings.hideOnlineStatusSubtitle,
                            checked = localPrefs.hideOnlineStatus,
                            onCheckedChange = onToggleHideOnline,
                            testTag = "hide_online_switch"
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            title = strings.hideLockScreenTitle,
                            subtitle = strings.hideLockScreenSubtitle,
                            checked = localPrefs.hideLockscreenPreview,
                            onCheckedChange = onToggleHideLockscreen,
                            testTag = "hide_lockscreen_switch"
                        )
                        if (!osNotificationsAllowed) {
                            HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                            SettingsActionRow(
                                icon = Icons.Filled.Notifications,
                                title = strings.osNotificationsBlockedTitle,
                                subtitle = strings.osNotificationsBlockedSubtitle,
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
                    }
                }
                TjSectionHeader(title = strings.appearance, accent = PearlLavenderDeep)
                TjDockPanel(accent = PearlLavenderDeep, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsToggleRow(
                            icon = Icons.Filled.DarkMode,
                            title = strings.appearance,
                            subtitle = if (localPrefs.darkMode) strings.warmPlumActive else strings.creamyLightActive,
                            checked = localPrefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            testTag = "dark_mode_switch"
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsToggleRow(
                            icon = Icons.Filled.Explore,
                            title = strings.ecoModeTitle,
                            subtitle = if (localPrefs.universeLiteMode) strings.ecoModeOnSubtitle else strings.ecoModeOffSubtitle,
                            checked = localPrefs.universeLiteMode,
                            onCheckedChange = onToggleUniverseLiteMode,
                            testTag = "universe_eco_mode_switch"
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Filled.Language,
                            title = strings.language,
                            subtitle = localPrefs.language,
                            onClick = { showLanguageDialog = true }
                        )
                    }
                }
                TjSectionHeader(title = strings.helpSync, accent = PearlLavenderDeep)
                TjDockPanel(accent = PearlLavenderDeep, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Filled.Block,
                            title = strings.blockedUsers,
                            subtitle = strings.blockedCount.format(privateAccount?.blockedUserIds?.size ?: 0),
                            onClick = { showBlockedDialog = true }
                        )
                        if (com.torjanan.tjchatt.BuildConfig.DEBUG) {
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsToggleRow(
                            icon = Icons.Filled.WifiTethering,
                            title = strings.turnRelayTitle,
                            subtitle = if (com.torjanan.tjchatt.call.TurnCredentialProvider.isTurnEndpointConfigured()) {
                                strings.turnRelayOnSubtitle
                            } else {
                                strings.turnRelayOffSubtitle
                            },
                            checked = localPrefs.turnRelayOnlyTest,
                            onCheckedChange = onToggleTurnRelayOnly,
                            testTag = "turn_relay_only_switch"
                        )
                        }
                        if (com.torjanan.tjchatt.BuildConfig.DEBUG) {
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Filled.BugReport,
                            title = strings.appCheckDiagnosticsTitle,
                            subtitle = if (lastCrashReport.isNullOrBlank()) {
                                strings.appCheckDiagnosticsSubtitle
                            } else {
                                strings.appCheckCrashSavedSubtitle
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
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Filled.Lock,
                            title = strings.privacyPolicy,
                            subtitle = strings.termsOfUse,
                            onClick = { showPolicyDialog = true }
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = strings.helpSync,
                            subtitle = strings.multiDeviceSyncSubtitle,
                            onClick = { showAboutDialog = true }
                        )
                        HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Filled.Info,
                            title = strings.aboutApp,
                            subtitle = strings.versionByLabel.format(com.torjanan.tjchatt.BuildConfig.VERSION_NAME),
                            onClick = { showAboutDialog = true }
                        )
                    }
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
                                    strings.verificationLinkSent
                                } else {
                                    r.exceptionOrNull()?.message ?: strings.retry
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
                            verifyMsg ?: strings.emailVerifyResend,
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
                        contentDescription = strings.deleteAccountLabel,
                        tint = CallDeclineRed
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(
                        strings.deleteAccountLabel,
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
            containerColor = tjSheetColor(TjScreenColours.AccountDelete),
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
                            strings.accountDeletedBody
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
                                strings.deleteInProgressWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> Text(
                            strings.deleteAccountWarning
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
                            deleteAccountStep = strings.signInVerifyStep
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
                                        ?: strings.googleVerifyFailed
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
                                        ?: strings.accountDeleteFailed
                                }
                            }
                        },
                        modifier = Modifier.testTag("delete_account_confirm")
                    ) {
                        Text(
                            if (deleteAccountError != null) strings.retry
                            else if (hasPasswordProvider) strings.passwordVerifyDeleteButton else strings.googleVerifyDeleteButton,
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
            containerColor = tjSheetColor(TjScreenColours.HelpAbout),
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
            containerColor = tjSheetColor(TjScreenColours.Language),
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
                                colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                    selectedColor = RoyalSapphireDeep,
                                    unselectedColor = PearlLavenderDeep
                                ),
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
            containerColor = tjSheetColor(TjScreenColours.Blocked),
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
            containerColor = tjSheetColor(TjScreenColours.Privacy),
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacySecurity) },
            text = {
                Column {
                    VisibilityPicker(
                        visibility = ContentVisibility.normalize(accountVisibility),
                        onVisibilityChange = onAccountVisibilityChange,
                        label = strings.accountPrivacyLabel
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
Text(strings.accountPrivacyNote)
                }
            },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showPrivacyDialog = false }) { Text(strings.okay) }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.TermsPolicy),
            onDismissRequest = { showPolicyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    Text(
                        strings.privacyPolicyBody,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(strings.termsOfUse, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        strings.termsOfUseBody,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        strings.policyFeedbackNote,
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
            containerColor = tjSheetColor(TjScreenColours.Diagnostics),
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text(strings.diagnosticsTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                    Text(
                        text = if (turnConfigured) {
                            strings.turnBrokerConfigured
                        } else {
                            strings.turnBrokerNotConfigured
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = strings.turnRelayTestMode.format(if (localPrefs.turnRelayOnlyTest) strings.turnRelayEnabled else strings.turnRelayOff),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (diag == null) {
                            strings.firebaseAppCheckChecking
                        } else {
                            strings.firebaseAppCheckStatus.format(diag.providerName, diag.statusMessage)
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (diag != null) {
                        Text(
                            text = "• " + strings.firebaseProjectLabel.format(diag.firebaseProjectId) + "\n• " + strings.androidAppIdLabel.format(diag.firebaseAppId),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val debugToken = diag?.debugTokenUuid
                    if (!debugToken.isNullOrBlank()) {
                        Text(
                            text = strings.debugTokenUuidLabel.format(debugToken),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    HorizontalDivider(color = PearlLavender.copy(alpha = 0.45f))
                    Text(
                        text = strings.lastRecordedCrash,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = lastCrashReport ?: strings.noCrashesRecorded,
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
                    ) { Text(strings.verifyAction) }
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
                        ) { Text(strings.copyCrash) }
                        TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                            onClick = {
                                com.torjanan.tjchatt.core.CrashReporter.clearLastCrashReport(context)
                                lastCrashReport = null
                            }
                        ) { Text(strings.clearLog) }
                    } else {
                        val debugToken = diag?.debugTokenUuid
                        if (!debugToken.isNullOrBlank()) {
                            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                                onClick = {
                                    try {
                                        com.torjanan.tjchatt.core.copySensitiveText(
                                            context, "App Check Debug Token", debugToken
                                        )
                                        android.widget.Toast.makeText(context, strings.copied, android.widget.Toast.LENGTH_SHORT).show()
                                    } catch (_: Throwable) {
                                    }
                                }
                            ) { Text(strings.copyToken) }
                        }
                    }
                    TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showDiagnosticsDialog = false }) { Text(strings.close) }
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.HelpAbout),
            onDismissRequest = { showAboutDialog = false },
            title = { Text("🌸 TJ CHATT by TOR JANAN", fontWeight = FontWeight.Bold) },
            text = {
                Text(strings.aboutBody)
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
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(RoyalSapphireSoft, PearlLavender.copy(alpha = 0.75f))
                    )
                )
                .border(1.2.dp, TjGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = RoyalSapphireDeep,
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
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(RoyalSapphireSoft, PearlLavender.copy(alpha = 0.75f))
                    )
                )
                .border(1.2.dp, TjGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = RoyalSapphireDeep,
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
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = RoyalSapphireDeep,
                checkedBorderColor = TjGold,
                uncheckedThumbColor = PearlLavenderDeep,
                uncheckedTrackColor = RoyalSapphireSoft,
                uncheckedBorderColor = PearlLavender
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

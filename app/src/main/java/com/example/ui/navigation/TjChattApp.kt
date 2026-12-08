package com.example.ui.navigation

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.R
import com.example.core.AppStrings
import com.example.core.LocalAppPreferences
import com.example.core.LocalAppStrings
import com.example.core.NotificationDeepLink
import com.example.core.PreferencesManager
import com.example.core.TjNotificationHelper
import com.example.core.UiState
import com.example.core.stringsForLanguage
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.signOut
import com.example.data.repository.ChatAndCallRepository
import com.example.data.repository.ReelsRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.VideoFeedRepository
import com.example.ui.components.OfflineBanner
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MessagesListScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.TJChattTheme
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object TjRoutes {
    const val FEED = "feed"
    const val CHATS = "chats"
    const val FRIENDS = "friends"
    const val AI = "ai"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val REELS = "reels"
    const val CHAT_DETAIL = "chat/{conversationId}"
    const val USER_PROFILE = "user/{userId}"
    fun chatDetail(conversationId: String) = "chat/${Uri.encode(conversationId)}"
    fun userProfile(userId: String) = "user/${Uri.encode(userId)}"
}

private data class BottomNavTab(
    val route: String,
    val labelFor: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    BottomNavTab(TjRoutes.FEED, { it.tabFeed }, Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed, "nav_feed"),
    BottomNavTab(TjRoutes.CHATS, { it.tabChats }, Icons.AutoMirrored.Filled.Chat, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    BottomNavTab(TjRoutes.FRIENDS, { it.tabFriends }, Icons.Filled.Group, Icons.Outlined.Group, "nav_friends"),
    BottomNavTab(TjRoutes.AI, { it.tabAi }, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
    BottomNavTab(TjRoutes.PROFILE, { it.tabProfile }, Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

/**
 * Root TJ CHATT application entry handling Splash, silent/interactive Google Sign-In,
 * UID-keyed state teardown, localization, and Dark/Light theme switching.
 */
@Composable
fun TjChattRoot(
    preferencesManager: PreferencesManager,
    pendingDeepLink: NotificationDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs by preferencesManager.preferences.collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var splashComplete by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
        delay(900L)
        splashComplete = true
    }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(localPrefs.language)) {
        TJChattTheme(darkTheme = localPrefs.darkMode) {
            if (!splashComplete) {
                SplashScreen()
            } else {
                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                } else {
                    key(user.uid) {
                        val userStoreOwner = remember(user.uid) {
                            object : ViewModelStoreOwner {
                                override val viewModelStore = ViewModelStore()
                            }
                        }
                        DisposableEffect(user.uid) {
                            onDispose {
                                userStoreOwner.viewModelStore.clear()
                            }
                        }
                        CompositionLocalProvider(LocalViewModelStoreOwner provides userStoreOwner) {
                            AuthenticatedTjShell(
                                currentUserId = user.uid,
                                userEmail = user.email,
                                userDisplayName = user.displayName,
                                userPhotoUrl = user.photoUrl?.toString(),
                                preferencesManager = preferencesManager,
                                pendingDeepLink = pendingDeepLink,
                                onDeepLinkConsumed = onDeepLinkConsumed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedTjShell(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    userPhotoUrl: String?,
    preferencesManager: PreferencesManager,
    pendingDeepLink: NotificationDeepLink?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val accountPrefs by preferencesManager.preferencesFor(currentUserId).collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                try {
                    db.firestoreSettings = firestoreSettings {
                        setLocalCacheSettings(persistentCacheSettings {})
                    }
                } catch (_: Throwable) {
                    // Firestore settings already locked after first access
                }
                val socialRepo = SocialRepository(db)
                val chatRepo = ChatAndCallRepository(db, socialRepository = socialRepo)
                val videoRepo = VideoFeedRepository(
                    db = db,
                    socialRepository = socialRepo
                )
                val reelsRepo = ReelsRepository(
                    db = db,
                    socialRepository = socialRepo
                )
                MainViewModel(
                    socialRepository = socialRepo,
                    chatAndCallRepository = chatRepo,
                    videoFeedRepository = videoRepo,
                    reelsRepository = reelsRepo,
                    preferencesManager = preferencesManager,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { AiAssistantViewModel() }
        }
    )

    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val publicProfilesState by mainViewModel.publicProfilesState.collectAsStateWithLifecycle()
    val postsState by mainViewModel.postsState.collectAsStateWithLifecycle()
    val likedPostIdsState by mainViewModel.likedPostIdsState.collectAsStateWithLifecycle()
    val storiesState by mainViewModel.storiesState.collectAsStateWithLifecycle()
    val friendshipsState by mainViewModel.friendshipsState.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversationsState.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notificationsState.collectAsStateWithLifecycle()
    val activeCallsState by mainViewModel.activeCallsState.collectAsStateWithLifecycle()
    val activeCallCandidates by mainViewModel.activeCallCandidatesState.collectAsStateWithLifecycle()
    val privateAccountState by mainViewModel.privateAccountState.collectAsStateWithLifecycle()
    val activeMessagesState by mainViewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeCommentsState by mainViewModel.activeCommentsState.collectAsStateWithLifecycle()
    val videosState by mainViewModel.videosState.collectAsStateWithLifecycle()
    val likedVideoIdsState by mainViewModel.likedVideoIdsState.collectAsStateWithLifecycle()
    val activeVideoCommentsState by mainViewModel.activeVideoCommentsState.collectAsStateWithLifecycle()
    val videoUploadState by mainViewModel.videoUploadState.collectAsStateWithLifecycle()
    val reelsState by mainViewModel.reelsState.collectAsStateWithLifecycle()
    val likedReelIdsState by mainViewModel.likedReelIdsState.collectAsStateWithLifecycle()
    val activeReelCommentsState by mainViewModel.activeReelCommentsState.collectAsStateWithLifecycle()
    val reelUploadState by mainViewModel.reelUploadState.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val isRefreshingDirectory by mainViewModel.isRefreshingDirectory.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val isOffline = rememberNetworkOfflineState(context)

    // Real foreground/background presence tracking
    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mainViewModel.setOnlineStatus(true)
                Lifecycle.Event.ON_STOP -> mainViewModel.setOnlineStatus(false)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearStatusMessage()
        }
    }

    val myProfile = (myProfileState as? UiState.Success)?.data
    val effectiveMyProfile = remember(myProfile, currentUserId, userDisplayName, userEmail, userPhotoUrl) {
        myProfile ?: SocialRepository.buildDefaultProfile(
            uid = currentUserId,
            displayName = userDisplayName,
            email = userEmail,
            photoUrl = userPhotoUrl
        )
    }
    val rawProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val rawPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val likedIds = (likedPostIdsState as? UiState.Success)?.data.orEmpty()
    val rawVideos = (videosState as? UiState.Success)?.data.orEmpty()
    val likedVideoIds = (likedVideoIdsState as? UiState.Success)?.data.orEmpty()
    val likedReelIds = (likedReelIdsState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val activeCall = (activeCallsState as? UiState.Success)?.data?.firstOrNull()
    val privateAccount = (privateAccountState as? UiState.Success)?.data
    val blockedSet = remember(privateAccount) { privateAccount?.blockedUserIds.orEmpty().toSet() }
    var requestedFeedTab by remember { mutableStateOf<Int?>(null) }
    var requestedReelId by remember { mutableStateOf<String?>(null) }

    val visibleProfiles = remember(rawProfiles, blockedSet) {
        rawProfiles.filter { it.userId !in blockedSet }
    }
    val visiblePostsState = remember(postsState, blockedSet) {
        when (val s = postsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visiblePosts = (visiblePostsState as? UiState.Success)?.data.orEmpty()
    val visibleVideosState = remember(videosState, blockedSet) {
        when (val s = videosState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleVideos = (visibleVideosState as? UiState.Success)?.data.orEmpty()
    val visibleReelsState = remember(reelsState, blockedSet) {
        when (val s = reelsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleStoriesState = remember(storiesState, blockedSet) {
        when (val s = storiesState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleProfilesState = remember(publicProfilesState, visibleProfiles) {
        when (val s = publicProfilesState) {
            is UiState.Success -> UiState.Success(visibleProfiles)
            else -> s
        }
    }

    val unreadNotifications = remember(notifications) { notifications.count { !it.read } }
    val pendingRequestsCount = remember(friendships, currentUserId) {
        friendships.count { it.status == "pending" && it.recipientId == currentUserId }
    }
    val acceptedFriendsCount = remember(friendships) {
        friendships.count { it.status == "accepted" }
    }
    val acceptedFriendIds = remember(friendships, currentUserId) {
        friendships.asSequence()
            .filter { it.status == "accepted" }
            .flatMap { it.participantUids.asSequence() }
            .filter { it != currentUserId }
            .toSet()
    }

    LaunchedEffect(acceptedFriendsCount, myProfile?.userId) {
        mainViewModel.syncFriendsCount(acceptedFriendsCount)
    }

    LaunchedEffect(
        privateAccount?.userId,
        privateAccount?.darkMode,
        privateAccount?.notificationsEnabled,
        privateAccount?.language
    ) {
        privateAccount?.let { account ->
            mainViewModel.syncPreferencesFromAccount(account)
        }
    }

    // Register this device's FCM token under the authenticated user's isolated subcollection
    LaunchedEffect(currentUserId) {
        try {
            val fcmToken = Firebase.messaging.token.await()
            if (fcmToken.isNotBlank()) {
                mainViewModel.registerDeviceFcmToken(fcmToken, BuildConfig.VERSION_NAME)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    // Request Android 13+ runtime notification permission once when signed in
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    var notifPermissionRequested by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(currentUserId, accountPrefs.notificationsEnabled) {
        TjNotificationHelper.ensureChannels(appContext)
        if (
            accountPrefs.notificationsEnabled &&
            !notifPermissionRequested &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !TjNotificationHelper.canPostNotifications(appContext)
        ) {
            notifPermissionRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // In-app snackbar + OS notification banner when a new unread notification arrives while app is open
    var lastAlertedNotifId by remember { mutableStateOf<String?>(null) }
    var notificationsPrimed by remember { mutableStateOf(false) }
    LaunchedEffect(notifications, accountPrefs.notificationsEnabled) {
        val newestUnread = notifications.firstOrNull { !it.read }
        if (!notificationsPrimed) {
            notificationsPrimed = true
            lastAlertedNotifId = newestUnread?.id
        } else if (
            accountPrefs.notificationsEnabled &&
            newestUnread != null &&
            newestUnread.id != lastAlertedNotifId
        ) {
            lastAlertedNotifId = newestUnread.id
            TjNotificationHelper.showActivityNotification(appContext, newestUnread)
            snackbarHostState.showSnackbar("${newestUnread.title}: ${newestUnread.body}")
        }
    }

    // High-priority Android notification for incoming ringing calls
    var lastCallNotifId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeCall?.id, activeCall?.status, accountPrefs.notificationsEnabled) {
        val call = activeCall
        if (call != null &&
            call.calleeId == currentUserId &&
            call.status == "ringing" &&
            accountPrefs.notificationsEnabled
        ) {
            if (call.id != lastCallNotifId) {
                lastCallNotifId = call.id
                TjNotificationHelper.showIncomingCallNotification(appContext, call)
            }
        } else {
            lastCallNotifId = null
            TjNotificationHelper.cancelIncomingCallNotification(appContext)
        }
    }

    val navigateToAuthorProfile: (String) -> Unit = { uid ->
        val cleanUid = uid.trim()
        if (cleanUid == currentUserId) {
            navController.navigate(TjRoutes.PROFILE) { launchSingleTop = true }
        } else if (cleanUid.isNotBlank()) {
            navController.navigate(TjRoutes.userProfile(cleanUid)) { launchSingleTop = true }
        }
    }
    val openChatById: (String) -> Unit = { convId ->
        val cleanId = convId.trim()
        if (cleanId.isNotBlank()) {
            mainViewModel.selectConversation(cleanId)
            navController.navigate(TjRoutes.chatDetail(cleanId)) { launchSingleTop = true }
        }
    }

    val currentActiveCall by rememberUpdatedState(activeCall)
    LaunchedEffect(pendingDeepLink, currentUserId) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (link.recipientId.isNotBlank() && link.recipientId != currentUserId) {
            onDeepLinkConsumed()
            return@LaunchedEffect
        }
        when (link.type) {
            "message" -> {
                val convId = link.conversationId.ifBlank { link.targetId }
                if (convId.isNotBlank()) {
                    openChatById(convId)
                } else {
                    navController.navigate(TjRoutes.CHATS) { launchSingleTop = true }
                }
            }
            "friend_request" -> {
                navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
            }
            "friend_accepted" -> {
                if (link.targetId.isNotBlank()) {
                    navigateToAuthorProfile(link.targetId)
                } else {
                    navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
                }
            }
            "call" -> {
                val ringing = currentActiveCall
                val callAlreadyVisible = ringing != null &&
                    (link.callId.isBlank() || ringing.id == link.callId)
                if (!callAlreadyVisible && link.targetId.isNotBlank()) {
                    mainViewModel.openDirectChat(link.targetId, openChatById)
                }
            }
            "like", "comment" -> {
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "video_like", "video_comment" -> {
                requestedFeedTab = 2
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "reel_like", "reel_comment" -> {
                requestedReelId = link.targetId.takeIf { it.isNotBlank() }
                navController.navigate(TjRoutes.REELS) {
                    launchSingleTop = true
                }
            }
        }
        onDeepLinkConsumed()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showPrimaryNav = currentRoute in primaryTabs.map { it.route }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(accountPrefs.language)) {
        TJChattTheme(darkTheme = accountPrefs.darkMode) {
            val strings = LocalAppStrings.current
            Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && showPrimaryNav) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    primaryTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = tab.labelFor(strings)
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(TjRoutes.FEED) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                TabIconWithBadge(tab, label, selected, pendingRequestsCount)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (currentRoute == TjRoutes.REELS) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                bottomBar = {
                    if (!isWideScreen && showPrimaryNav) {
                        NavigationBar {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = tab.labelFor(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(TjRoutes.FEED) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        TabIconWithBadge(tab, label, selected, pendingRequestsCount)
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    OfflineBanner(isOffline = isOffline)
                    NavHost(
                        navController = navController,
                        startDestination = TjRoutes.FEED,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(TjRoutes.FEED) {
                            HomeFeedScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                myProfile = effectiveMyProfile,
                                profiles = visibleProfiles,
                                acceptedFriendIds = acceptedFriendIds,
                                conversations = conversations,
                                postsState = visiblePostsState,
                                likedPostIds = likedIds,
                                storiesState = visibleStoriesState,
                                commentsState = activeCommentsState,
                                videosState = visibleVideosState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = activeVideoCommentsState,
                                videoUploadState = videoUploadState,
                                requestedFeedTab = requestedFeedTab,
                                onFeedTabRequestConsumed = { requestedFeedTab = null },
                                unreadNotificationCount = unreadNotifications,
                                onRefreshFeed = { mainViewModel.refreshDirectory() },
                                onOpenFriends = {
                                    navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
                                },
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) { launchSingleTop = true }
                                },
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onOpenNotifications = { navController.navigate(TjRoutes.NOTIFICATIONS) },
                                onCreatePost = { text, uri -> mainViewModel.createPost(context, text, uri) },
                                onToggleLike = { post, liked -> mainViewModel.toggleLike(post, liked) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text -> mainViewModel.addComment(post, text) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onUploadVideo = { videoUri, caption, desc, customThumbUri, cachedMeta ->
                                    mainViewModel.uploadVideo(
                                        context = context,
                                        videoUri = videoUri,
                                        caption = caption,
                                        description = desc,
                                        customThumbnailUri = customThumbUri,
                                        cachedMetadata = cachedMeta
                                    )
                                },
                                onCancelVideoUpload = { mainViewModel.cancelVideoUpload() },
                                onResetVideoUploadState = { mainViewModel.resetVideoUploadState() },
                                onToggleVideoLike = { video, liked -> mainViewModel.toggleVideoLike(video, liked) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text -> mainViewModel.addVideoComment(video, text) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile,
                                onCreateStory = { cap, hex, uri -> mainViewModel.createStory(context, cap, hex, uri) },
                                onMarkStoryViewed = { storyId -> mainViewModel.markStoryViewed(storyId) }
                            )
                        }

                        composable(TjRoutes.CHATS) {
                            MessagesListScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                conversationsState = conversationsState,
                                profiles = rawProfiles,
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onOpenConversation = openChatById,
                                onOpenSavedMessages = {
                                    mainViewModel.openSavedMessages(openChatById)
                                },
                                onStartDirectChat = { partnerUid ->
                                    mainViewModel.openDirectChat(partnerUid, openChatById)
                                },
                                onCreateGroup = { title, memberIds ->
                                    mainViewModel.createGroupChat(title, memberIds, openChatById)
                                }
                            )
                        }

                        composable(TjRoutes.FRIENDS) {
                            FriendsScreen(
                                currentUserId = currentUserId,
                                myProfile = effectiveMyProfile,
                                isOffline = isOffline,
                                isRefreshingDirectory = isRefreshingDirectory,
                                profilesState = visibleProfilesState,
                                friendshipsState = friendshipsState,
                                onRefreshDirectory = { mainViewModel.refreshDirectory() },
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onSendRequest = { target -> mainViewModel.sendFriendRequest(target) },
                                onAcceptRequest = { req -> mainViewModel.acceptFriendRequest(req) },
                                onRemoveFriendship = { id -> mainViewModel.removeFriendship(id) },
                                onMessageFriend = { friend ->
                                    mainViewModel.openDirectChat(friend.userId, openChatById)
                                },
                                onVoiceCall = { friend -> mainViewModel.startCall(friend, "voice") },
                                onVideoCall = { friend -> mainViewModel.startCall(friend, "video") },
                                onAuthorClick = navigateToAuthorProfile,
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                }
                            )
                        }

                        composable(TjRoutes.AI) {
                            AiAssistantScreen(
                                messages = aiMessages,
                                uiState = aiUiState,
                                onSendPrompt = { aiViewModel.sendPrompt(context, it) },
                                onRetryFailed = { aiViewModel.retryLastFailed(context) },
                                onCancel = { aiViewModel.cancelGeneration() },
                                onDismissError = { aiViewModel.clearError() }
                            )
                        }

                        composable(TjRoutes.PROFILE) {
                            val myPosts = remember(rawPosts, currentUserId) {
                                rawPosts.filter { it.authorId == currentUserId }
                            }
                            val myVideos = remember(rawVideos, currentUserId) {
                                rawVideos.filter { it.authorId == currentUserId }
                            }
                            val storiesCount = remember(storiesState, currentUserId) {
                                (storiesState as? UiState.Success)?.data?.count { it.authorId == currentUserId } ?: 0
                            }
                            ProfileScreen(
                                currentUserId = currentUserId,
                                userEmail = userEmail,
                                isOffline = isOffline,
                                profile = effectiveMyProfile,
                                allProfiles = rawProfiles,
                                conversations = conversations,
                                myPosts = myPosts,
                                likedPostIds = likedIds,
                                commentsState = activeCommentsState,
                                myVideos = myVideos,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = activeVideoCommentsState,
                                friendsCount = acceptedFriendsCount,
                                storiesCount = storiesCount,
                                onOpenSettings = { navController.navigate(TjRoutes.SETTINGS) },
                                onUpdateProfile = { name, handle, bio, uri ->
                                    mainViewModel.updateProfile(context, name, handle, bio, uri)
                                },
                                onUseCreatorPhoto = { name, handle, bio ->
                                    mainViewModel.updateProfileWithDrawable(
                                        context = context,
                                        displayName = name,
                                        handle = handle,
                                        bio = bio,
                                        drawableResId = R.drawable.tj_creator_photo
                                    )
                                },
                                onToggleLike = { post, liked -> mainViewModel.toggleLike(post, liked) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text -> mainViewModel.addComment(post, text) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onToggleVideoLike = { video, liked -> mainViewModel.toggleVideoLike(video, liked) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text -> mainViewModel.addVideoComment(video, text) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.SEARCH) {
                            SearchScreen(
                                currentUserId = currentUserId,
                                myProfile = effectiveMyProfile,
                                profilesState = visibleProfilesState,
                                profiles = visibleProfiles,
                                posts = visiblePosts,
                                videos = visibleVideos,
                                conversations = conversations,
                                friendships = friendships,
                                likedPostIds = likedIds,
                                commentsState = activeCommentsState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = activeVideoCommentsState,
                                isRefreshingDirectory = isRefreshingDirectory,
                                onRefreshDirectory = { mainViewModel.refreshDirectory() },
                                onBack = { navController.popBackStack() },
                                onAddFriend = { mainViewModel.sendFriendRequest(it) },
                                onAcceptRequest = { mainViewModel.acceptFriendRequest(it) },
                                onRemoveFriendship = { mainViewModel.removeFriendship(it) },
                                onMessageUser = { target ->
                                    mainViewModel.openDirectChat(target.userId, openChatById)
                                },
                                onOpenGroup = openChatById,
                                onToggleLike = { post, liked -> mainViewModel.toggleLike(post, liked) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text -> mainViewModel.addComment(post, text) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onToggleVideoLike = { video, liked -> mainViewModel.toggleVideoLike(video, liked) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text -> mainViewModel.addVideoComment(video, text) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onMarkAllRead = { mainViewModel.markAllNotificationsRead(it) },
                                onNotificationClick = { notif ->
                                    when (notif.type) {
                                        "friend_request" -> navController.navigate(TjRoutes.FRIENDS)
                                        "friend_accepted" -> if (notif.targetId.isNotBlank()) {
                                            navigateToAuthorProfile(notif.targetId)
                                        } else {
                                            navController.navigate(TjRoutes.FRIENDS)
                                        }
                                        "message" -> if (notif.targetId.isNotBlank()) {
                                            openChatById(notif.targetId)
                                        }
                                        "call" -> if (notif.targetId.isNotBlank()) {
                                            mainViewModel.openDirectChat(notif.targetId, openChatById)
                                        }
                                        "like", "comment" -> navController.navigate(TjRoutes.FEED) {
                                            popUpTo(TjRoutes.FEED) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                        "video_like", "video_comment" -> {
                                            requestedFeedTab = 2
                                            navController.navigate(TjRoutes.FEED) {
                                                popUpTo(TjRoutes.FEED) { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        }
                                        "reel_like", "reel_comment" -> {
                                            requestedReelId = notif.targetId.takeIf { it.isNotBlank() }
                                            navController.navigate(TjRoutes.REELS) {
                                                launchSingleTop = true
                                            }
                                        }
                                        else -> navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(TjRoutes.REELS) {
                            ReelsScreen(
                                currentUserId = currentUserId,
                                profiles = visibleProfiles,
                                conversations = conversations,
                                reelsState = visibleReelsState,
                                likedReelIds = likedReelIds,
                                reelCommentsState = activeReelCommentsState,
                                reelUploadState = reelUploadState,
                                initialReelId = requestedReelId,
                                isPausedByOverlay = activeCall != null,
                                onInitialReelConsumed = { requestedReelId = null },
                                onBack = { navController.popBackStack() },
                                onUploadReel = { uri, caption, musicTitle, musicArtist, thumbUri, meta ->
                                    mainViewModel.uploadReel(
                                        context = context,
                                        videoUri = uri,
                                        caption = caption,
                                        musicTitle = musicTitle,
                                        musicArtist = musicArtist,
                                        customThumbnailUri = thumbUri,
                                        cachedMetadata = meta
                                    )
                                },
                                onCancelReelUpload = { mainViewModel.cancelReelUpload() },
                                onResetReelUploadState = { mainViewModel.resetReelUploadState() },
                                onToggleReelLike = { reel, liked -> mainViewModel.toggleReelLike(reel, liked) },
                                onOpenReelComments = { reel -> mainViewModel.selectReelForComments(reel.id) },
                                onCloseReelComments = { mainViewModel.selectReelForComments(null) },
                                onAddReelComment = { reel, text -> mainViewModel.addReelComment(reel, text) },
                                onDeleteReelComment = { reel, commentId ->
                                    mainViewModel.deleteReelComment(reel, commentId)
                                },
                                onShareReelExternal = { reel -> mainViewModel.incrementReelShare(reel.id) },
                                onShareReelToChat = { reel, conv -> mainViewModel.shareReelToConversation(reel, conv) },
                                onDeleteReel = { reel -> mainViewModel.deleteReel(reel) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(
                            route = TjRoutes.CHAT_DETAIL,
                            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                        ) { entry ->
                            val convId = entry.arguments?.getString("conversationId").orEmpty()
                            LaunchedEffect(convId) {
                                mainViewModel.selectConversation(convId)
                            }
                            val conversation = conversations.firstOrNull { it.id == convId }
                            val partnerId = conversation?.participantUids?.firstOrNull { it != currentUserId }
                            val partner = partnerId?.let { id -> rawProfiles.firstOrNull { it.userId == id } }
                            ChatDetailScreen(
                                currentUserId = currentUserId,
                                conversation = conversation,
                                partner = partner,
                                allProfiles = visibleProfiles,
                                messagesState = activeMessagesState,
                                onBack = {
                                    mainViewModel.selectConversation(null)
                                    navController.popBackStack()
                                },
                                onSendMessage = { text, uri ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatMessage(context, conversation, text, uri)
                                    }
                                },
                                onSendVoiceNote = { audioBase64, durationSec ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatMessage(
                                            context = context,
                                            conversation = conversation,
                                            text = "Voice Message (0:%02d)".format(durationSec),
                                            messageType = "voice_note",
                                            audioBase64 = audioBase64,
                                            durationSec = durationSec
                                        )
                                    }
                                },
                                onTypingChanged = { isTyping ->
                                    if (conversation != null) {
                                        mainViewModel.setTypingStatus(conversation, isTyping)
                                    }
                                },
                                onDeleteMessage = { msgId ->
                                    mainViewModel.deleteMessage(convId, msgId)
                                },
                                onMarkMessagesSeen = { msgs ->
                                    mainViewModel.markConversationMessagesSeen(convId, msgs)
                                },
                                onAddGroupMembers = { conv, memberIds ->
                                    mainViewModel.addGroupMembers(conv, memberIds)
                                },
                                onAuthorClick = navigateToAuthorProfile,
                                onVoiceCall = { target -> mainViewModel.startCall(target, "voice") },
                                onVideoCall = { target -> mainViewModel.startCall(target, "video") }
                            )
                        }

                        composable(
                            route = TjRoutes.USER_PROFILE,
                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                        ) { entry ->
                            val targetUid = entry.arguments?.getString("userId").orEmpty()
                            val targetProfile = rawProfiles.firstOrNull { it.userId == targetUid }
                            val userPosts = remember(rawPosts, targetUid) {
                                rawPosts.filter { it.authorId == targetUid }
                            }
                            val userVideos = remember(rawVideos, targetUid) {
                                rawVideos.filter { it.authorId == targetUid }
                            }
                            val rel = remember(friendships, targetUid) {
                                friendships.firstOrNull { targetUid in it.participantUids }
                            }
                            UserProfileScreen(
                                currentUserId = currentUserId,
                                targetUserId = targetUid,
                                targetProfile = targetProfile,
                                allProfiles = rawProfiles,
                                userPosts = userPosts,
                                userVideos = userVideos,
                                conversations = conversations,
                                friendship = rel,
                                likedPostIds = likedIds,
                                commentsState = activeCommentsState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = activeVideoCommentsState,
                                isBlocked = targetUid in blockedSet,
                                onBack = { navController.popBackStack() },
                                onMessageUser = { target ->
                                    mainViewModel.openDirectChat(target.userId, openChatById)
                                },
                                onVoiceCall = { target -> mainViewModel.startCall(target, "voice") },
                                onVideoCall = { target -> mainViewModel.startCall(target, "video") },
                                onSendFriendRequest = { target -> mainViewModel.sendFriendRequest(target) },
                                onAcceptRequest = { req -> mainViewModel.acceptFriendRequest(req) },
                                onRemoveFriendship = { id -> mainViewModel.removeFriendship(id) },
                                onToggleBlock = { mainViewModel.toggleBlockUser(targetUid, blockedSet.toList()) },
                                onToggleLike = { post, liked -> mainViewModel.toggleLike(post, liked) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text -> mainViewModel.addComment(post, text) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onToggleVideoLike = { video, liked -> mainViewModel.toggleVideoLike(video, liked) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text -> mainViewModel.addVideoComment(video, text) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.SETTINGS) {
                            SettingsScreen(
                                email = userEmail,
                                localPrefs = accountPrefs,
                                privateAccount = privateAccount,
                                allProfiles = rawProfiles,
                                onBack = { navController.popBackStack() },
                                onToggleDarkMode = { mainViewModel.setDarkMode(it) },
                                onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) },
                                onToggleTurnRelayOnly = { mainViewModel.setTurnRelayOnlyTest(it) },
                                onChangeLanguage = { mainViewModel.setLanguage(it) },
                                onToggleBlockUser = { uid, current -> mainViewModel.toggleBlockUser(uid, current) },
                                onLogout = {
                                    val credManager = CredentialManager.create(context)
                                    val logoutUid = currentUserId
                                    signOut(
                                        credentialManager = credManager,
                                        scope = scope,
                                        onBeforeFirebaseSignOut = {
                                            try {
                                                val token = withTimeoutOrNull(500L) {
                                                    Firebase.messaging.token.await()
                                                }.orEmpty()
                                                if (token.isNotBlank() && Firebase.auth.currentUser?.uid == logoutUid) {
                                                    withTimeoutOrNull(600L) {
                                                        mainViewModel.unregisterDeviceFcmToken(token)
                                                    }
                                                }
                                            } catch (_: Throwable) {
                                            }
                                            try {
                                                withTimeoutOrNull(500L) {
                                                    mainViewModel.setOfflineBeforeSignOut()
                                                }
                                            } catch (_: Throwable) {
                                            }
                                        },
                                        onSignOutComplete = {
                                            delay(180L)
                                            try {
                                                val db = FirebaseFirestore.getInstance(
                                                    appContext.getString(R.string.firestore_database_id)
                                                )
                                                withTimeoutOrNull(1200L) { db.terminate().await() }
                                                withTimeoutOrNull(1200L) { db.clearPersistence().await() }
                                            } catch (_: Throwable) {
                                            }
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Real-time Incoming / Active Call Overlay with WebRTC peer-to-peer media
        activeCall?.let { call ->
            key(call.id) {
                val partnerId = if (call.callerId == currentUserId) call.calleeId else call.callerId
                val partnerProfile = rawProfiles.firstOrNull { it.userId == partnerId }
                ActiveCallScreen(
                    call = call,
                    currentUserId = currentUserId,
                    partnerProfile = partnerProfile,
                    remoteIceCandidates = activeCallCandidates,
                    relayOnlyMode = accountPrefs.turnRelayOnlyTest,
                    onSendOffer = { sdp -> mainViewModel.sendCallOffer(call.id, sdp) },
                    onSendAnswer = { sdp -> mainViewModel.sendCallAnswer(call.id, sdp) },
                    onSendIceCandidate = { sdpMid, index, candidate ->
                        mainViewModel.sendIceCandidate(call, sdpMid, index, candidate)
                    },
                    onAccept = { mainViewModel.updateCallStatus(call, "accepted") },
                    onDecline = { elapsed -> mainViewModel.updateCallStatus(call, "declined", elapsed) },
                    onEnd = { elapsed -> mainViewModel.updateCallStatus(call, "ended", elapsed) },
                    onMissed = { mainViewModel.updateCallStatus(call, "missed", 0) }
                )
            }
        }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: BottomNavTab,
    label: String,
    selected: Boolean,
    pendingRequestsCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.route == TjRoutes.FRIENDS && pendingRequestsCount > 0) {
        BadgedBox(badge = { Badge { Text("$pendingRequestsCount") } }) {
            Icon(icon, contentDescription = label)
        }
    } else {
        Icon(icon, contentDescription = label)
    }
}

@Composable
private fun rememberNetworkOfflineState(context: Context): Boolean {
    var isOffline by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val mainHandler = Handler(Looper.getMainLooper())
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        fun computeOffline(): Boolean {
            return try {
                val active = cm?.activeNetwork
                val caps = cm?.getNetworkCapabilities(active)
                caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } catch (_: Throwable) {
                false
            }
        }
        fun updateCurrentOnMain() {
            val offline = computeOffline()
            if (Looper.myLooper() == Looper.getMainLooper()) {
                isOffline = offline
            } else {
                mainHandler.post { isOffline = offline }
            }
        }
        updateCurrentOnMain()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post { isOffline = false }
            }

            override fun onLost(network: Network) {
                updateCurrentOnMain()
            }
        }
        try {
            cm?.registerDefaultNetworkCallback(callback)
        } catch (_: Throwable) {
            // Fallback gracefully if network callback registration fails
        }
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            try {
                cm?.unregisterNetworkCallback(callback)
            } catch (_: Throwable) {
            }
        }
    }
    return isOffline
}

package com.torjanan.tjchatt.ui.navigation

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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.AppStrings
import com.torjanan.tjchatt.core.LocalAppPreferences
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.NotificationDeepLink
import com.torjanan.tjchatt.core.PreferencesManager
import com.torjanan.tjchatt.core.TjNotificationHelper
import com.torjanan.tjchatt.core.TjRealtimeNotificationService
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.stringsForLanguage
import com.torjanan.tjchatt.data.auth.attemptAutoSignIn
import com.torjanan.tjchatt.data.auth.signOut
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.repository.ChatAndCallRepository
import com.torjanan.tjchatt.data.repository.LiveRepository
import com.torjanan.tjchatt.data.repository.ReelsRepository
import com.torjanan.tjchatt.data.repository.SocialRepository
import com.torjanan.tjchatt.data.repository.VideoFeedRepository
import com.torjanan.tjchatt.ui.components.OfflineBanner
import com.torjanan.tjchatt.ui.components.SpatialBackdrop
import com.torjanan.tjchatt.ui.screens.ActiveCallScreen
import com.torjanan.tjchatt.ui.screens.AiAssistantScreen
import com.torjanan.tjchatt.ui.screens.AuthScreen
import com.torjanan.tjchatt.ui.screens.CallsHubScreen
import com.torjanan.tjchatt.ui.screens.ChatDetailScreen
import com.torjanan.tjchatt.ui.screens.ExploreUniverseScreen
import com.torjanan.tjchatt.ui.screens.FriendsScreen
import com.torjanan.tjchatt.ui.screens.GoLivePreScreen
import com.torjanan.tjchatt.ui.screens.HomeFeedScreen
import com.torjanan.tjchatt.ui.screens.InboxScreen
import com.torjanan.tjchatt.ui.screens.LiveFeedScreen
import com.torjanan.tjchatt.ui.screens.LiveRoomScreen
import com.torjanan.tjchatt.ui.screens.LiveSummaryScreen
import com.torjanan.tjchatt.ui.screens.NotificationsScreen
import com.torjanan.tjchatt.ui.screens.ProfileScreen
import com.torjanan.tjchatt.ui.screens.ReelsScreen
import com.torjanan.tjchatt.ui.screens.SearchScreen
import com.torjanan.tjchatt.ui.screens.SettingsScreen
import com.torjanan.tjchatt.ui.screens.SplashScreen
import com.torjanan.tjchatt.ui.screens.UserProfileScreen
import com.torjanan.tjchatt.ui.theme.AquaTeal
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.FriendsIndigo
import com.torjanan.tjchatt.ui.theme.GoldenAmber
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.NeonCyan
import com.torjanan.tjchatt.ui.theme.ProfileIndigo
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TJChattTheme
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.viewmodel.AiAssistantViewModel
import com.torjanan.tjchatt.ui.viewmodel.AiWorkspaceMode
import com.torjanan.tjchatt.ui.viewmodel.LiveViewModel
import com.torjanan.tjchatt.ui.viewmodel.MainViewModel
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
    const val INBOX = "inbox"
    const val CHATS = "chats"
    const val EXPLORE = "explore"
    const val CALLS = "calls"
    const val FRIENDS = "friends"
    const val AI = "ai"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val REELS = "reels"
    const val LIVE_FEED = "live_feed"
    const val GO_LIVE = "go_live"
    const val LIVE_ROOM = "live_room/{streamId}"
    const val LIVE_SUMMARY = "live_summary/{streamId}"
    const val CHAT_DETAIL = "chat/{conversationId}"
    const val USER_PROFILE = "user/{userId}"
    fun chatDetail(conversationId: String) = "chat/${Uri.encode(conversationId)}"
    fun userProfile(userId: String) = "user/${Uri.encode(userId)}"
    fun liveRoom(streamId: String) = "live_room/${Uri.encode(streamId)}"
    fun liveSummary(streamId: String) = "live_summary/${Uri.encode(streamId)}"
}

private data class BottomNavTab(
    val route: String,
    val labelFor: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val activeColor: Color,
    val testTag: String
)

private val primaryTabs = listOf(
    BottomNavTab(TjRoutes.FEED, { it.tabFeed }, Icons.Filled.Home, Icons.Outlined.Home, EmeraldPrimary, "nav_feed"),
    BottomNavTab(TjRoutes.INBOX, { it.tabChats }, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, ElectricBlue, "nav_inbox"),
    BottomNavTab(TjRoutes.LIVE_FEED, { it.tabLive }, Icons.Filled.Sensors, Icons.Outlined.Sensors, LiveCrimson, "nav_live"),
    BottomNavTab(TjRoutes.REELS, { it.openReels }, Icons.Filled.Movie, Icons.Outlined.Movie, CosmicPink, "nav_reels"),
    BottomNavTab(TjRoutes.EXPLORE, { it.tabExplore }, Icons.Filled.Explore, Icons.Outlined.Explore, SkyCyan, "nav_explore")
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

@OptIn(ExperimentalMaterial3Api::class)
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

    val liveViewModel: LiveViewModel = viewModel(
        key = "live_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LiveViewModel(
                    liveRepository = LiveRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val liveStreamsState by liveViewModel.liveStreamsState.collectAsStateWithLifecycle()
    val followingIdsUiState by liveViewModel.followingIdsState.collectAsStateWithLifecycle()
    val followingIdsState = (followingIdsUiState as? UiState.Success)?.data.orEmpty()
    val activeLiveStreamState by liveViewModel.activeStreamState.collectAsStateWithLifecycle()
    val liveCommentsState by liveViewModel.activeCommentsState.collectAsStateWithLifecycle()
    val liveGuestRequestsState by liveViewModel.activeGuestRequestsState.collectAsStateWithLifecycle()
    val liveViewersState by liveViewModel.activeViewersState.collectAsStateWithLifecycle()
    val liveFloatingGift by liveViewModel.floatingGift.collectAsStateWithLifecycle()
    val liveLastCommentEpochMs by liveViewModel.lastCommentEpochMs.collectAsStateWithLifecycle()
    val liveStatusMessage by liveViewModel.statusMessage.collectAsStateWithLifecycle()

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
    val storyUploadState by mainViewModel.storyUploadState.collectAsStateWithLifecycle()
    val chatVideoUploadState by mainViewModel.chatVideoUploadState.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val isRefreshingDirectory by mainViewModel.isRefreshingDirectory.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val aiSelectedMode by aiViewModel.selectedMode.collectAsStateWithLifecycle()
    val aiImageGenState by aiViewModel.imageGenState.collectAsStateWithLifecycle()
    val aiAppCheckDiagnostic by aiViewModel.appCheckDiagnostic.collectAsStateWithLifecycle()
    val aiAttachedDoc by aiViewModel.attachedDocument.collectAsStateWithLifecycle()
    val aiDocMessages by aiViewModel.docMessages.collectAsStateWithLifecycle()
    val aiDocUiState by aiViewModel.docUiState.collectAsStateWithLifecycle()
    val aiDocExtractionState by aiViewModel.docExtractionState.collectAsStateWithLifecycle()
    val aiLiveState by aiViewModel.liveState.collectAsStateWithLifecycle()
    val aiSelectedLiveVoice by aiViewModel.selectedLiveVoice.collectAsStateWithLifecycle()
    val aiLiveTranscripts by aiViewModel.liveTranscripts.collectAsStateWithLifecycle()

    var showCreateHubSheet by remember { mutableStateOf(false) }
    var externalFeedCreateTrigger by remember { mutableIntStateOf(0) }
    var externalFeedCreateAction by remember { mutableStateOf<String?>(null) }
    var externalReelCreateTrigger by remember { mutableIntStateOf(0) }

    val isOffline = rememberNetworkOfflineState(context)
    var hasNotificationPermission by remember {
        mutableStateOf(TjNotificationHelper.canPostNotifications(appContext))
    }

    // Real foreground/background presence tracking & runtime notification permission check
    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mainViewModel.setOnlineStatus(true)
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = TjNotificationHelper.canPostNotifications(appContext)
                }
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

    LaunchedEffect(liveStatusMessage) {
        val msg = liveStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            liveViewModel.clearStatusMessage()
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
    var requestedInboxTab by remember { mutableStateOf<Int?>(null) }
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
    val visibleReels = (visibleReelsState as? UiState.Success)?.data.orEmpty()
    val visibleStoriesState = remember(storiesState, blockedSet) {
        when (val s = storiesState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val rawLiveStreams = (liveStreamsState as? UiState.Success)?.data.orEmpty()
    val visibleLiveStreams = remember(rawLiveStreams, blockedSet) {
        rawLiveStreams.filter { it.hostId !in blockedSet }
    }
    val visibleLiveStreamsState = remember(liveStreamsState, visibleLiveStreams) {
        when (val s = liveStreamsState) {
            is UiState.Success -> UiState.Success(visibleLiveStreams)
            else -> s
        }
    }
    val activeLiveStreams = remember(visibleLiveStreams) {
        visibleLiveStreams.filter { it.status == "live" }
    }
    val liveStreamsByHost = remember(activeLiveStreams) {
        activeLiveStreams.associateBy { it.hostId }
    }
    val visibleProfilesState = remember(publicProfilesState, visibleProfiles) {
        when (val s = publicProfilesState) {
            is UiState.Success -> UiState.Success(visibleProfiles)
            else -> s
        }
    }

    val unreadNotifications = remember(notifications) { notifications.count { !it.read } }
    val unreadMessageNotifications = remember(notifications) {
        notifications.count { !it.read && it.type == "message" }
    }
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
    ) { granted ->
        hasNotificationPermission = granted || TjNotificationHelper.canPostNotifications(appContext)
    }
    var notifPermissionRequested by remember(currentUserId) { mutableStateOf(false) }
    var showNotifRationale by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(currentUserId, accountPrefs.notificationsEnabled) {
        TjNotificationHelper.ensureChannels(appContext)
        hasNotificationPermission = TjNotificationHelper.canPostNotifications(appContext)
        if (
            accountPrefs.notificationsEnabled &&
            !notifPermissionRequested &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission
        ) {
            // Explain first; the system prompt only fires if the user taps Continue.
            notifPermissionRequested = true
            showNotifRationale = true
        }
    }

    if (showNotifRationale) {
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text("Turn on notifications?") },
            text = {
                Text(
                    "TJ CHATT uses notifications for new messages, calls, friend requests, " +
                        "likes and comments, so you do not miss anything while the app is closed. " +
                        "You can change this anytime in Settings."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotifRationale = false
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifRationale = false }) { Text("Not now") }
            }
        )
    }

    // Keep lightweight background listener active when notifications are enabled so alerts & calls ring when minimized
    LaunchedEffect(currentUserId, accountPrefs.notificationsEnabled, hasNotificationPermission) {
        if (accountPrefs.notificationsEnabled && hasNotificationPermission) {
            TjRealtimeNotificationService.start(appContext, currentUserId)
        } else {
            TjRealtimeNotificationService.stop(appContext)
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
    LaunchedEffect(activeCallsState, accountPrefs.notificationsEnabled) {
        val callsState = activeCallsState
        val call = (callsState as? UiState.Success)?.data?.firstOrNull()
        if (call != null &&
            call.calleeId == currentUserId &&
            call.status == "ringing" &&
            accountPrefs.notificationsEnabled
        ) {
            if (call.id != lastCallNotifId) {
                lastCallNotifId = call.id
                TjNotificationHelper.showIncomingCallNotification(appContext, call)
            }
        } else if (callsState is UiState.Success) {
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
    val openLiveRoom: (String) -> Unit = { streamId ->
        val cleanId = streamId.trim()
        if (cleanId.isNotBlank()) {
            navController.navigate(TjRoutes.liveRoom(cleanId)) { launchSingleTop = true }
        }
    }
    val openChatById: (String) -> Unit = { convId ->
        val cleanId = convId.trim()
        if (cleanId.isNotBlank()) {
            mainViewModel.selectConversation(cleanId)
            mainViewModel.markConversationNotificationsRead(cleanId)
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
                    requestedInboxTab = 0
                    navController.navigate(TjRoutes.INBOX) { launchSingleTop = true }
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
                if (callAlreadyVisible && link.action == "accept" && ringing!!.status == "ringing") {
                    mainViewModel.updateCallStatus(ringing, "accepted")
                } else if (!callAlreadyVisible && link.targetId.isNotBlank()) {
                    mainViewModel.openDirectChat(link.targetId, openChatById)
                }
            }
            "notifications" -> {
                navController.navigate(TjRoutes.NOTIFICATIONS) {
                    launchSingleTop = true
                }
            }
            "inbox" -> {
                requestedInboxTab = 0
                navController.navigate(TjRoutes.INBOX) {
                    popUpTo(TjRoutes.FEED) { saveState = true }
                    launchSingleTop = true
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
            "live_started", "live_cohost" -> {
                if (link.targetId.isNotBlank()) {
                    openLiveRoom(link.targetId)
                } else {
                    navController.navigate(TjRoutes.LIVE_FEED) { launchSingleTop = true }
                }
            }
        }
        onDeepLinkConsumed()
    }

    val handleNotificationClick: (AppNotification) -> Unit = { notif ->
        mainViewModel.markNotificationRead(notif)
        when (notif.type) {
            "friend_request" -> navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
            "friend_accepted" -> if (notif.targetId.isNotBlank()) {
                navigateToAuthorProfile(notif.targetId)
            } else {
                navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
            }
            "message" -> if (notif.targetId.isNotBlank()) {
                openChatById(notif.targetId)
            }
            "call" -> if (notif.targetId.isNotBlank()) {
                mainViewModel.openDirectChat(notif.targetId, openChatById)
            } else {
                navController.navigate(TjRoutes.CALLS) { launchSingleTop = true }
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
            "live_started", "live_cohost" -> {
                if (notif.targetId.isNotBlank()) {
                    openLiveRoom(notif.targetId)
                } else {
                    navController.navigate(TjRoutes.LIVE_FEED) { launchSingleTop = true }
                }
            }
            else -> {}
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showPrimaryNav = currentRoute in primaryTabs.map { it.route }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(accountPrefs.language)) {
        TJChattTheme(darkTheme = accountPrefs.darkMode) {
            val strings = LocalAppStrings.current
            SpatialBackdrop(isDark = accountPrefs.darkMode) {
            Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && showPrimaryNav) {
                NavigationRail(
                    containerColor = if (accountPrefs.darkMode) Color(0xCC090E1E) else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    header = {
                        FloatingActionButton(
                            onClick = { showCreateHubSheet = true },
                            containerColor = RoyalPurple,
                            contentColor = Color.White,
                            elevation = FloatingActionButtonDefaults.elevation(4.dp),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 6.dp)
                                .testTag("nav_create")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = strings.tabCreate)
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                ) {
                    primaryTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = tab.labelFor(strings)
                        val activeTint by animateColorAsState(
                            targetValue = if (selected) tab.activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "rail_tint_${tab.route}"
                        )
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
                                TabIconWithBadge(
                                    tab = tab,
                                    label = label,
                                    selected = selected,
                                    pendingRequestsCount = pendingRequestsCount,
                                    unreadNotificationsCount = unreadMessageNotifications,
                                    activeLiveCount = activeLiveStreams.size
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = activeTint,
                                selectedTextColor = activeTint,
                                indicatorColor = tab.activeColor.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true } },
                        icon = {
                            if (pendingRequestsCount > 0) {
                                BadgedBox(badge = { Badge { Text("$pendingRequestsCount") } }) {
                                    Icon(Icons.Filled.Group, contentDescription = strings.tabFriends)
                                }
                            } else {
                                Icon(Icons.Filled.Group, contentDescription = strings.tabFriends)
                            }
                        },
                        label = { Text(strings.tabFriends, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = FriendsIndigo,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_friends")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.CALLS) { launchSingleTop = true } },
                        icon = { Icon(Icons.Filled.Call, contentDescription = strings.tabCalls) },
                        label = { Text(strings.tabCalls, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = AquaTeal,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_calls")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.AI) { launchSingleTop = true } },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = "TJ AI") },
                        label = { Text("TJ AI", maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = VioletNeon,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_ai")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.NOTIFICATIONS) { launchSingleTop = true } },
                        icon = {
                            if (unreadNotifications > 0) {
                                BadgedBox(badge = { Badge { Text("$unreadNotifications") } }) {
                                    Icon(Icons.Filled.Notifications, contentDescription = strings.headerNotifications)
                                }
                            } else {
                                Icon(Icons.Filled.Notifications, contentDescription = strings.headerNotifications)
                            }
                        },
                        label = { Text(strings.headerNotifications, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = SunsetOrange,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_notifications")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.PROFILE) { launchSingleTop = true } },
                        icon = { Icon(Icons.Filled.Person, contentDescription = strings.tabProfile) },
                        label = { Text(strings.tabProfile, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = ProfileIndigo,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_profile")
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                bottomBar = {
                    if (!isWideScreen && showPrimaryNav) {
                        val isDarkTheme = accountPrefs.darkMode
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(32.dp),
                                color = if (isDarkTheme) Color(0xDC0B1124) else Color(0xF0FFFFFF),
                                border = BorderStroke(
                                    width = 0.95.dp,
                                    brush = Brush.verticalGradient(
                                        if (isDarkTheme) {
                                            listOf(
                                                SpecularWhiteHigh,
                                                SkyCyan.copy(alpha = 0.30f),
                                                SpecularWhiteLow
                                            )
                                        } else {
                                            listOf(
                                                Color.White,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            )
                                        }
                                    )
                                ),
                                shadowElevation = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    // Left 2 tabs: Home | Chats
                                    primaryTabs.take(2).forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        val label = tab.labelFor(strings)
                                        FloatingDockNavItem(
                                            tab = tab,
                                            label = label,
                                            selected = selected,
                                            pendingRequestsCount = pendingRequestsCount,
                                            unreadNotificationsCount = unreadMessageNotifications,
                                            activeLiveCount = activeLiveStreams.size,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(TjRoutes.FEED) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Center Floating Cosmic Create Orb
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.weight(0.92f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .shadow(10.dp, CircleShape)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            EmeraldPrimary,
                                                            ElectricBlue,
                                                            RoyalPurple,
                                                            CosmicPink
                                                        )
                                                    )
                                                )
                                                .border(
                                                    1.2.dp,
                                                    Color.White.copy(alpha = 0.72f),
                                                    CircleShape
                                                )
                                                .clickable { showCreateHubSheet = true }
                                                .testTag("nav_create")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = strings.tabCreate,
                                                tint = Color.White,
                                                modifier = Modifier.size(25.dp)
                                            )
                                        }
                                    }

                                    // Right tabs: LIVE | Reels | Explore
                                    primaryTabs.drop(2).forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        val label = tab.labelFor(strings)
                                        FloatingDockNavItem(
                                            tab = tab,
                                            label = label,
                                            selected = selected,
                                            pendingRequestsCount = pendingRequestsCount,
                                            unreadNotificationsCount = unreadMessageNotifications,
                                            activeLiveCount = activeLiveStreams.size,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(TjRoutes.FEED) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    OfflineBanner(isOffline = isOffline)
                    NavHost(
                        navController = navController,
                        startDestination = TjRoutes.FEED,
                        modifier = Modifier.weight(1f),
                        enterTransition = { fadeIn(tween(210)) },
                        exitTransition = { fadeOut(tween(170)) },
                        popEnterTransition = { fadeIn(tween(210)) },
                        popExitTransition = { fadeOut(tween(170)) }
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
                                onRefreshFeed = { mainViewModel.retryStreams(); mainViewModel.refreshDirectory() },
                                onRetryFeed = { mainViewModel.retryStreams() },
                                onOpenFriends = {
                                    navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
                                },
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenAi = {
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                onOpenLiveAi = {
                                    aiViewModel.selectMode(AiWorkspaceMode.LIVE)
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                onOpenDocsAi = {
                                    aiViewModel.selectMode(AiWorkspaceMode.DOCS)
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                activeLiveStreams = activeLiveStreams,
                                onWatchLive = openLiveRoom,
                                onGoLive = {
                                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                                },
                                onOpenExplore = {
                                    navController.navigate(TjRoutes.EXPLORE) { launchSingleTop = true }
                                },
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onCreatePost = { text, uri, hd -> mainViewModel.createPost(context, text, uri, hd) },
                                onToggleLike = { post, liked -> mainViewModel.toggleLike(post, liked) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text -> mainViewModel.addComment(post, text) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onUploadVideo = { videoUri, caption, desc, customThumbUri, cachedMeta, hd ->
                                    mainViewModel.uploadVideo(
                                        context = context,
                                        videoUri = videoUri,
                                        caption = caption,
                                        description = desc,
                                        customThumbnailUri = customThumbUri,
                                        cachedMetadata = cachedMeta,
                                        hd = hd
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
                                storyUploadState = storyUploadState,
                                onCreateStory = { cap, hex, uri, hd -> mainViewModel.createStory(context, cap, hex, uri, hd) },
                                onCreateVideoStory = { videoUri, cap, hex, cachedMeta, hd ->
                                    mainViewModel.uploadStoryVideo(
                                        context = context,
                                        videoUri = videoUri,
                                        caption = cap,
                                        backgroundHex = hex,
                                        cachedMetadata = cachedMeta,
                                        hd = hd
                                    )
                                },
                                onCancelStoryUpload = { mainViewModel.cancelStoryUpload() },
                                onResetStoryUploadState = { mainViewModel.resetStoryUploadState() },
                                onDeleteStory = { story -> mainViewModel.deleteStory(story) },
                                onMarkStoryViewed = { storyId -> mainViewModel.markStoryViewed(storyId) },
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { postId -> mainViewModel.toggleSavedPost(postId) },
                                onOpenNotifications = {
                                    navController.navigate(TjRoutes.NOTIFICATIONS) { launchSingleTop = true }
                                },
                                onOpenCalls = {
                                    navController.navigate(TjRoutes.CALLS) { launchSingleTop = true }
                                },
                                onOpenProfile = {
                                    navController.navigate(TjRoutes.PROFILE) { launchSingleTop = true }
                                },
                                unreadNotificationsCount = unreadNotifications,
                                externalCreateTrigger = externalFeedCreateTrigger,
                                externalCreateAction = externalFeedCreateAction,
                                onExternalCreateConsumed = {
                                    externalFeedCreateTrigger = 0
                                    externalFeedCreateAction = null
                                }
                            )
                        }

                        composable(TjRoutes.EXPLORE) {
                            ExploreUniverseScreen(
                                currentUserId = currentUserId,
                                profiles = visibleProfiles,
                                conversations = conversations,
                                posts = visiblePosts,
                                reels = visibleReels,
                                isLiteMode = accountPrefs.universeLiteMode,
                                onToggleLiteMode = { mainViewModel.setUniverseLiteMode(it) },
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onOpenFriends = {
                                    navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
                                },
                                onOpenGroups = {
                                    requestedInboxTab = 1
                                    navController.navigate(TjRoutes.INBOX) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenAi = {
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                onOpenCalls = {
                                    navController.navigate(TjRoutes.CALLS) { launchSingleTop = true }
                                },
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenVideos = {
                                    requestedFeedTab = 2
                                    navController.navigate(TjRoutes.FEED) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenNotifications = {
                                    navController.navigate(TjRoutes.NOTIFICATIONS) { launchSingleTop = true }
                                },
                                onOpenProfile = navigateToAuthorProfile,
                                onOpenConversation = { conv -> openChatById(conv.id) },
                                onOpenLiveAi = {
                                    aiViewModel.selectMode(AiWorkspaceMode.LIVE)
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                onOpenDocsAi = {
                                    aiViewModel.selectMode(AiWorkspaceMode.DOCS)
                                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                                },
                                onVoiceCall = { friend -> mainViewModel.startCall(friend, "voice") },
                                onVideoCall = { friend -> mainViewModel.startCall(friend, "video") },
                                liveCount = activeLiveStreams.size,
                                onOpenLive = {
                                    navController.navigate(TjRoutes.LIVE_FEED) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable(TjRoutes.CALLS) {
                            CallsHubScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                profiles = visibleProfiles,
                                acceptedFriendIds = acceptedFriendIds,
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onVoiceCall = { friend -> mainViewModel.startCall(friend, "voice") },
                                onVideoCall = { friend -> mainViewModel.startCall(friend, "video") },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.INBOX) {
                            InboxScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                conversationsState = conversationsState,
                                notificationsState = notificationsState,
                                profiles = rawProfiles,
                                requestedTab = requestedInboxTab,
                                onTabRequestConsumed = { requestedInboxTab = null },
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
                                },
                                onMarkAllNotificationsRead = { mainViewModel.markAllNotificationsRead(it) },
                                onNotificationClick = handleNotificationClick,
                                onRefresh = { mainViewModel.refreshDirectory() }
                            )
                        }

                        composable(TjRoutes.CHATS) {
                            InboxScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                conversationsState = conversationsState,
                                notificationsState = notificationsState,
                                profiles = rawProfiles,
                                requestedTab = 0,
                                onTabRequestConsumed = {},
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
                                },
                                onMarkAllNotificationsRead = { mainViewModel.markAllNotificationsRead(it) },
                                onNotificationClick = handleNotificationClick,
                                onRefresh = { mainViewModel.refreshDirectory() }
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
                                },
                                showBack = true,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(TjRoutes.AI) {
                            AiAssistantScreen(
                                messages = aiMessages,
                                uiState = aiUiState,
                                selectedMode = aiSelectedMode,
                                imageGenState = aiImageGenState,
                                appCheckDiagnostic = aiAppCheckDiagnostic,
                                attachedDoc = aiAttachedDoc,
                                docMessages = aiDocMessages,
                                docUiState = aiDocUiState,
                                docExtractionState = aiDocExtractionState,
                                liveState = aiLiveState,
                                selectedLiveVoice = aiSelectedLiveVoice,
                                liveTranscripts = aiLiveTranscripts,
                                onSelectMode = { aiViewModel.selectMode(it) },
                                onBack = {
                                    aiViewModel.stopLiveSession()
                                    navController.popBackStack()
                                },
                                onSendPrompt = { aiViewModel.sendPrompt(context, it) },
                                onGenerateImage = { aiViewModel.generateAiImage(context, it) },
                                onRetryFailed = { aiViewModel.retryLastFailed(context) },
                                onRetryImageFailed = { aiViewModel.retryFailedImage(context) },
                                onVerifyAppCheck = { aiViewModel.refreshAppCheckDiagnostic(context, forceRefresh = true) },
                                onCancel = { aiViewModel.cancelGeneration() },
                                onCancelImage = { aiViewModel.cancelImageGeneration() },
                                onAttachDocumentUri = { aiViewModel.attachDocumentFromUri(context, it) },
                                onClearDocument = { aiViewModel.clearAttachedDocument() },
                                onAskAboutDoc = { aiViewModel.askAboutDocument(context, it) },
                                onExtractDocData = { aiViewModel.extractStructuredDataFromDocument(context) },
                                onSelectLiveVoice = { aiViewModel.selectLiveVoice(it) },
                                onStartLive = { aiViewModel.startLiveSession(context) },
                                onStopLive = { aiViewModel.stopLiveSession() },
                                onSendLiveText = { aiViewModel.sendLiveTextMessage(context, it) },
                                onClearLiveTranscripts = { aiViewModel.clearLiveTranscripts() },
                                onRetryDocFailed = { aiViewModel.retryFailedDoc(context) },
                                onCancelDoc = { aiViewModel.cancelDocAnalysis() },
                                onDismissError = { aiViewModel.clearError() },
                                onDismissImageError = { aiViewModel.clearImageError() },
                                onDismissDocError = { aiViewModel.clearDocError() },
                                onDismissDocExtractionError = { aiViewModel.clearDocExtractionError() },
                                onDismissLiveError = { aiViewModel.clearLiveError() }
                            )
                        }

                        composable(TjRoutes.PROFILE) {
                            val myPosts = remember(rawPosts, currentUserId) {
                                rawPosts.filter { it.authorId == currentUserId }
                            }
                            val myVideos = remember(rawVideos, currentUserId) {
                                rawVideos.filter { it.authorId == currentUserId }
                            }
                            val myReels = remember(visibleReels, currentUserId) {
                                visibleReels.filter { it.authorId == currentUserId }
                            }
                            val savedPosts = remember(visiblePosts, accountPrefs.savedPostIds) {
                                visiblePosts.filter { it.id in accountPrefs.savedPostIds }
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
                                onAuthorClick = navigateToAuthorProfile,
                                myReels = myReels,
                                savedPosts = savedPosts,
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { postId -> mainViewModel.toggleSavedPost(postId) },
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onRefresh = { mainViewModel.refreshDirectory() },
                                activeLiveStream = liveStreamsByHost[currentUserId],
                                onWatchLive = openLiveRoom,
                                onGoLive = {
                                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                                }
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
                                onAuthorClick = navigateToAuthorProfile,
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { postId -> mainViewModel.toggleSavedPost(postId) }
                            )
                        }

                        composable(TjRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onMarkAllRead = { mainViewModel.markAllNotificationsRead(it) },
                                onNotificationClick = handleNotificationClick,
                                onRefresh = { mainViewModel.refreshDirectory() }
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
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(TjRoutes.FEED) {
                                            popUpTo(TjRoutes.FEED) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onUploadReel = { uri, caption, musicTitle, musicArtist, thumbUri, meta, hd ->
                                    mainViewModel.uploadReel(
                                        context = context,
                                        videoUri = uri,
                                        caption = caption,
                                        musicTitle = musicTitle,
                                        musicArtist = musicArtist,
                                        customThumbnailUri = thumbUri,
                                        cachedMetadata = meta,
                                        hd = hd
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
                                onAuthorClick = navigateToAuthorProfile,
                                externalCreateTrigger = externalReelCreateTrigger,
                                onExternalCreateConsumed = { externalReelCreateTrigger = 0 },
                                onRetryReels = { mainViewModel.retryStreams() }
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
                                chatVideoUploadState = chatVideoUploadState,
                                allConversations = conversations,
                                onForwardMessage = { msg, targetConv ->
                                    mainViewModel.forwardChatMessageToConversation(msg, targetConv)
                                },
                                onBack = {
                                    mainViewModel.selectConversation(null)
                                    navController.popBackStack()
                                },
                                onSendMessage = { text, uri, hd ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatMessage(context, conversation, text, uri, hd = hd)
                                    }
                                },
                                onSendVideoMessage = { videoUri, caption, hd, meta ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatVideo(context, conversation, videoUri, caption, hd, meta)
                                    }
                                },
                                onCancelVideoUpload = { mainViewModel.cancelChatVideoUpload() },
                                onResetVideoUploadState = { mainViewModel.resetChatVideoUploadState() },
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
                                onAuthorClick = navigateToAuthorProfile,
                                activeLiveStream = liveStreamsByHost[targetUid],
                                isFollowing = targetUid in followingIdsState,
                                onToggleFollow = {
                                    targetProfile?.let { prof ->
                                        liveViewModel.toggleFollow(effectiveMyProfile, prof.userId, prof.displayName)
                                    }
                                },
                                onWatchLive = openLiveRoom
                            )
                        }

                        composable(TjRoutes.LIVE_FEED) {
                            LiveFeedScreen(
                                liveStreamsState = visibleLiveStreamsState,
                                followingIds = followingIdsState,
                                onGoLive = {
                                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                                },
                                onWatchLive = openLiveRoom,
                                onViewSummary = { sid ->
                                    navController.navigate(TjRoutes.liveSummary(sid)) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(TjRoutes.GO_LIVE) {
                            GoLivePreScreen(
                                currentUser = effectiveMyProfile,
                                isPausedByCall = activeCall != null,
                                onClose = { navController.popBackStack() },
                                onStartLive = { title, category, coverUri, filter, camOn, micOn, slowMode, bannedEnabled, bannedWords, onFinished ->
                                    liveViewModel.startLiveStream(
                                        context = context,
                                        host = effectiveMyProfile,
                                        title = title,
                                        category = category,
                                        coverUri = coverUri,
                                        filterPreset = filter,
                                        cameraEnabled = camOn,
                                        micEnabled = micOn,
                                        slowModeSeconds = slowMode,
                                        bannedWordsEnabled = bannedEnabled,
                                        bannedWords = bannedWords
                                    ) { streamId ->
                                        onFinished()
                                        navController.navigate(TjRoutes.liveRoom(streamId)) {
                                            popUpTo(TjRoutes.GO_LIVE) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = TjRoutes.LIVE_ROOM,
                            arguments = listOf(navArgument("streamId") { type = NavType.StringType })
                        ) { entry ->
                            val streamId = entry.arguments?.getString("streamId").orEmpty()
                            LiveRoomScreen(
                                streamId = streamId,
                                streamState = activeLiveStreamState,
                                commentsState = liveCommentsState,
                                guestRequestsState = liveGuestRequestsState,
                                viewersState = liveViewersState,
                                currentUser = effectiveMyProfile,
                                followingIds = followingIdsState,
                                blockedUserIds = blockedSet.toList(),
                                floatingGift = liveFloatingGift,
                                lastCommentEpochMs = liveLastCommentEpochMs,
                                isPausedByCall = activeCall != null,
                                onEnterRoom = { sid, user -> liveViewModel.openStream(sid, user) },
                                onLeaveRoom = { sid -> liveViewModel.closeStream(sid) },
                                onEndLive = { sid ->
                                    liveViewModel.endLiveStream(sid) {
                                        navController.navigate(TjRoutes.liveSummary(sid)) {
                                            popUpTo(TjRoutes.liveRoom(sid)) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNavigateSummary = { sid ->
                                    navController.navigate(TjRoutes.liveSummary(sid)) {
                                        popUpTo(TjRoutes.liveRoom(sid)) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onUpdateHostMedia = { sid, cam, mic, filter ->
                                    liveViewModel.updateHostMedia(sid, cam, mic, filter)
                                },
                                onSendComment = { stream, sender, text, onSent ->
                                    liveViewModel.sendComment(stream, sender, text, onSent)
                                },
                                onSendHeart = { sid -> liveViewModel.sendHeartLike(sid) },
                                onSendGift = { stream, sender, gift -> liveViewModel.sendGift(stream, sender, gift) },
                                onPinComment = { sid, cmt -> liveViewModel.pinComment(sid, cmt) },
                                onUpdateModeration = { sid, slow, enabled, words ->
                                    liveViewModel.updateModeration(sid, slow, enabled, words)
                                },
                                onToggleMuteViewer = { stream, uid, name ->
                                    liveViewModel.toggleMuteViewer(stream, uid, name)
                                },
                                onKickViewer = { stream, uid, name ->
                                    liveViewModel.kickViewer(stream, uid, name)
                                },
                                onRequestJoin = { stream, requester ->
                                    liveViewModel.requestToJoin(stream, requester)
                                },
                                onRespondGuest = { stream, req, accept ->
                                    liveViewModel.respondToGuestRequest(stream, req, accept)
                                },
                                onRemoveGuest = { stream, uid ->
                                    liveViewModel.removeGuest(stream, uid)
                                },
                                onToggleGuestMic = { sid, uid, currentlyMuted ->
                                    liveViewModel.toggleGuestMic(sid, uid, currentlyMuted)
                                },
                                onToggleFollow = { me, targetId, targetName ->
                                    liveViewModel.toggleFollow(me, targetId, targetName)
                                },
                                onSubmitReport = { sid, hostId, reason, details ->
                                    liveViewModel.reportLiveStream(sid, hostId, reason, details)
                                },
                                onToggleBlockHost = { hostId ->
                                    mainViewModel.toggleBlockUser(hostId, blockedSet.toList())
                                },
                                onExitToFeed = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(TjRoutes.LIVE_FEED) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = TjRoutes.LIVE_SUMMARY,
                            arguments = listOf(navArgument("streamId") { type = NavType.StringType })
                        ) { entry ->
                            val streamId = entry.arguments?.getString("streamId").orEmpty()
                            LiveSummaryScreen(
                                streamId = streamId,
                                streamState = activeLiveStreamState,
                                currentUser = effectiveMyProfile,
                                onLoadStream = { sid -> liveViewModel.openStream(sid, null) },
                                onShareReplayToFeed = { stream, host, caption, onDone ->
                                    liveViewModel.shareReplayToFeed(stream, host, caption) { postId ->
                                        onDone(postId)
                                    }
                                },
                                onDone = {
                                    navController.navigate(TjRoutes.LIVE_FEED) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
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
                                onToggleUniverseLiteMode = { mainViewModel.setUniverseLiteMode(it) },
                                onLogout = {
                                    val credManager = CredentialManager.create(context)
                                    val logoutUid = currentUserId
                                    signOut(
                                        credentialManager = credManager,
                                        scope = scope,
                                        onBeforeFirebaseSignOut = {
                                            TjRealtimeNotificationService.stop(appContext)
                                            TjNotificationHelper.clearSessionNotificationState()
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

        // Cosmic Create Universe Modal Bottom Sheet
        if (showCreateHubSheet) {
            CreateUniverseBottomSheet(
                onDismiss = { showCreateHubSheet = false },
                onCreatePost = {
                    showCreateHubSheet = false
                    externalFeedCreateAction = "post"
                    externalFeedCreateTrigger++
                    navController.navigate(TjRoutes.FEED) {
                        popUpTo(TjRoutes.FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onCreateStory = {
                    showCreateHubSheet = false
                    externalFeedCreateAction = "story"
                    externalFeedCreateTrigger++
                    navController.navigate(TjRoutes.FEED) {
                        popUpTo(TjRoutes.FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onUploadVideo = {
                    showCreateHubSheet = false
                    externalFeedCreateAction = "video"
                    externalFeedCreateTrigger++
                    navController.navigate(TjRoutes.FEED) {
                        popUpTo(TjRoutes.FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onCreateReel = {
                    showCreateHubSheet = false
                    externalReelCreateTrigger++
                    navController.navigate(TjRoutes.REELS) {
                        popUpTo(TjRoutes.FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onOpenAiStudio = {
                    showCreateHubSheet = false
                    aiViewModel.selectMode(AiWorkspaceMode.IMAGE_GEN)
                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                },
                onGoLive = {
                    showCreateHubSheet = false
                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                },
                onOpenLiveAi = {
                    showCreateHubSheet = false
                    aiViewModel.selectMode(AiWorkspaceMode.LIVE)
                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                },
                onOpenDocsAi = {
                    showCreateHubSheet = false
                    aiViewModel.selectMode(AiWorkspaceMode.DOCS)
                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                }
            )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUniverseBottomSheet(
    onDismiss: () -> Unit,
    onCreatePost: () -> Unit,
    onCreateStory: () -> Unit,
    onUploadVideo: () -> Unit,
    onCreateReel: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onGoLive: () -> Unit,
    onOpenLiveAi: () -> Unit,
    onOpenDocsAi: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xF50B1124) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Create in TJ Universe",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Go LIVE, share HD stories, posts, reels, videos, live voice AI, or analyze docs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            CreateHubActionTile(
                title = "Go LIVE Broadcast",
                subtitle = "Start a TikTok-style live stream with filters, gifts & co-hosts",
                icon = Icons.Filled.Sensors,
                accentColor = LiveCrimson,
                testTag = "create_hub_go_live",
                onClick = onGoLive
            )
            CreateHubActionTile(
                title = "TJ Live AI Voice",
                subtitle = "Start a real-time Gemini Live voice session with live captions",
                icon = Icons.Filled.GraphicEq,
                accentColor = EmeraldPrimary,
                testTag = "create_hub_live_ai",
                onClick = onOpenLiveAi
            )
            CreateHubActionTile(
                title = "Analyze Docs & Files",
                subtitle = "Upload PDF, Word, Excel, or PowerPoint for summaries & Q&A",
                icon = Icons.Filled.Description,
                accentColor = SkyCyan,
                testTag = "create_hub_docs_ai",
                onClick = onOpenDocsAi
            )
            CreateHubActionTile(
                title = "Create Post",
                subtitle = "Write an update or share an HD photo to your feed",
                icon = Icons.Filled.PostAdd,
                accentColor = EmeraldPrimary,
                testTag = "create_hub_post",
                onClick = onCreatePost
            )
            CreateHubActionTile(
                title = "Create Story",
                subtitle = "24-hour gradient photo or video story",
                icon = Icons.Filled.AutoStories,
                accentColor = SunsetOrange,
                testTag = "create_hub_story",
                onClick = onCreateStory
            )
            CreateHubActionTile(
                title = "Upload Video",
                subtitle = "Share HD horizontal or long-form video",
                icon = Icons.Filled.Videocam,
                accentColor = ElectricBlue,
                testTag = "create_hub_video",
                onClick = onUploadVideo
            )
            CreateHubActionTile(
                title = "Create Reel",
                subtitle = "Publish a full-screen vertical reel with music",
                icon = Icons.Filled.Movie,
                accentColor = CosmicPink,
                testTag = "create_hub_reel",
                onClick = onCreateReel
            )
            CreateHubActionTile(
                title = "TJ AI Image & Creative Studio",
                subtitle = "Generate artwork or chat with TJ AI",
                icon = Icons.Filled.AutoAwesome,
                accentColor = RoyalPurple,
                testTag = "create_hub_ai",
                onClick = onOpenAiStudio
            )
        }
    }
}

@Composable
private fun CreateHubActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.09f)
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FloatingDockNavItem(
    tab: BottomNavTab,
    label: String,
    selected: Boolean,
    pendingRequestsCount: Int,
    unreadNotificationsCount: Int,
    activeLiveCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTint by animateColorAsState(
        targetValue = if (selected) tab.activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dock_tint_${tab.route}"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(tab.activeColor.copy(alpha = 0.16f))
                        .border(0.8.dp, tab.activeColor.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(tab.testTag)
    ) {
        TabIconWithBadge(
            tab = tab,
            label = label,
            selected = selected,
            pendingRequestsCount = pendingRequestsCount,
            unreadNotificationsCount = unreadNotificationsCount,
            activeLiveCount = activeLiveCount,
            tint = activeTint
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = activeTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: BottomNavTab,
    label: String,
    selected: Boolean,
    pendingRequestsCount: Int,
    unreadNotificationsCount: Int,
    activeLiveCount: Int = 0,
    tint: Color = Color.Unspecified
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val badgeCount = when (tab.route) {
        TjRoutes.FRIENDS -> pendingRequestsCount
        TjRoutes.INBOX -> unreadNotificationsCount
        TjRoutes.LIVE_FEED -> activeLiveCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (tab.route == TjRoutes.LIVE_FEED) LiveCrimson else MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ) {
                    Text("${badgeCount.coerceAtMost(99)}")
                }
            }
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        }
    } else {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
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

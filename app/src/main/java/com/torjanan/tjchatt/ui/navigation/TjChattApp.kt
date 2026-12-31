package com.torjanan.tjchatt.ui.navigation

import com.torjanan.tjchatt.ui.components.TjPremiumTokens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneInTalk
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.torjanan.tjchatt.core.BlockedVisibilityLogic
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
import com.torjanan.tjchatt.data.model.ContentVisibility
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
import com.torjanan.tjchatt.ui.screens.CitizensScreen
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
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.TJChattTheme
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.theme.Cream
import com.torjanan.tjchatt.ui.theme.DarkBackground
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.viewmodel.AiAssistantViewModel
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
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassIconButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.theme.GlassViolet
import com.torjanan.tjchatt.ui.theme.TjSceneCC2B1A20
import com.torjanan.tjchatt.ui.theme.TjSceneF2FFFBF2
import com.torjanan.tjchatt.ui.theme.TjSceneF52E1D24

object TjRoutes {
    const val FEED = "feed"
    const val INBOX = "inbox"
    const val CHATS = "chats"
    const val CITIZENS = "citizens"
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
    BottomNavTab(TjRoutes.FEED, { it.tabFeed }, Icons.Filled.DynamicFeed, Icons.Filled.DynamicFeed, CosmicPink, "nav_feed"),
    BottomNavTab(TjRoutes.INBOX, { it.tabChats }, Icons.Filled.Forum, Icons.Filled.Forum, AquaTeal, "nav_inbox"),
    BottomNavTab(TjRoutes.REELS, { it.openReels }, Icons.Filled.SmartDisplay, Icons.Filled.SmartDisplay, RoyalPurple, "nav_reels"),
    BottomNavTab(TjRoutes.CITIZENS, { it.tabExplore }, Icons.Filled.People, Icons.Filled.People, SunsetOrange, "nav_citizens")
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
    // Null until DataStore emits: creamy splash holds meanwhile, so a stored
    // dark choice never flashes light and the creamy default never flashes dark.
    val localPrefsLoaded by preferencesManager.preferences.collectAsStateWithLifecycle(
        initialValue = null
    )
    val localPrefs = localPrefsLoaded ?: LocalAppPreferences()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var splashComplete by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(pendingDeepLink?.type) {
        // Incoming-call tap must not wait behind the 3.3s splash.
        if (pendingDeepLink?.type == "call") splashComplete = true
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
        delay(3300L) // Splash 3.3s (Abdul, 2026-12-27: 1.5s barhaya); tap se skip
        splashComplete = true
    }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(localPrefs.language)) {
        TJChattTheme(darkTheme = localPrefs.darkMode) {
            if (!splashComplete || localPrefsLoaded == null) {
                SplashScreen(onSkip = { splashComplete = true })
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
    val accountPrefsLoaded by preferencesManager.preferencesFor(currentUserId).collectAsStateWithLifecycle(
        initialValue = null
    )
    val accountPrefs = accountPrefsLoaded ?: LocalAppPreferences()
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
                    liveRepository = LiveRepository(db, socialRepository = socialRepo),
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
    val liveGiftWalletBalance by liveViewModel.giftWalletBalance.collectAsStateWithLifecycle()
    val liveLastCommentEpochMs by liveViewModel.lastCommentEpochMs.collectAsStateWithLifecycle()
    val liveStatusMessage by liveViewModel.statusMessage.collectAsStateWithLifecycle()

    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val publicProfilesState by mainViewModel.publicProfilesState.collectAsStateWithLifecycle()
    val postsState by mainViewModel.postsState.collectAsStateWithLifecycle()
    val sharedPreviews by mainViewModel.sharedPreviews.collectAsStateWithLifecycle()
    val profileHasMore by mainViewModel.profileHasMore.collectAsStateWithLifecycle()
    val profileLoadingMore by mainViewModel.profileLoadingMore.collectAsStateWithLifecycle()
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
    val profileContentState by mainViewModel.profileContentState.collectAsStateWithLifecycle()
    val likedReelIdsState by mainViewModel.likedReelIdsState.collectAsStateWithLifecycle()
    val activeReelCommentsState by mainViewModel.activeReelCommentsState.collectAsStateWithLifecycle()
    val reelUploadState by mainViewModel.reelUploadState.collectAsStateWithLifecycle()
    val storyUploadState by mainViewModel.storyUploadState.collectAsStateWithLifecycle()
    val chatVideoUploadState by mainViewModel.chatVideoUploadState.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val pendingVoiceNotes by mainViewModel.pendingVoiceNotes.collectAsStateWithLifecycle()
    val friendCounts by mainViewModel.friendCounts.collectAsStateWithLifecycle()
    val fetchedProfiles by mainViewModel.fetchedProfiles.collectAsStateWithLifecycle()
    val searchResults by mainViewModel.searchResults.collectAsStateWithLifecycle()
    val searchPosts by mainViewModel.searchPosts.collectAsStateWithLifecycle()
    val searchVideos by mainViewModel.searchVideos.collectAsStateWithLifecycle()
    val searchReels by mainViewModel.searchReels.collectAsStateWithLifecycle()
    val isRefreshingDirectory by mainViewModel.isRefreshingDirectory.collectAsStateWithLifecycle()
    val focusedPost by mainViewModel.focusedPost.collectAsStateWithLifecycle()
    val focusedVideo by mainViewModel.focusedVideo.collectAsStateWithLifecycle()
    val focusedReel by mainViewModel.focusedReel.collectAsStateWithLifecycle()
    val savedPostsFetched by mainViewModel.savedPosts.collectAsStateWithLifecycle()
    val favouriteVideosFetched by mainViewModel.favouriteVideos.collectAsStateWithLifecycle()
    val favouriteReelsFetched by mainViewModel.favouriteReels.collectAsStateWithLifecycle()
    val fetchedConversation by mainViewModel.fetchedConversation.collectAsStateWithLifecycle()
    val postsLoadingMore by mainViewModel.postsLoadingMore.collectAsStateWithLifecycle()
    val postsLoadMoreError by mainViewModel.postsLoadMoreError.collectAsStateWithLifecycle()
    val videosLoadingMore by mainViewModel.videosLoadingMore.collectAsStateWithLifecycle()
    val videosLoadMoreError by mainViewModel.videosLoadMoreError.collectAsStateWithLifecycle()
    val notificationsLoadingMore by mainViewModel.notificationsLoadingMore.collectAsStateWithLifecycle()
    val notificationsLoadMoreError by mainViewModel.notificationsLoadMoreError.collectAsStateWithLifecycle()
    val conversationsLoadingMore by mainViewModel.conversationsLoadingMore.collectAsStateWithLifecycle()
    val conversationsLoadMoreError by mainViewModel.conversationsLoadMoreError.collectAsStateWithLifecycle()
    val friendshipsLoadingMore by mainViewModel.friendshipsLoadingMore.collectAsStateWithLifecycle()
    val friendshipsLoadMoreError by mainViewModel.friendshipsLoadMoreError.collectAsStateWithLifecycle()
    val profilesLoadingMore by mainViewModel.profilesLoadingMore.collectAsStateWithLifecycle()
    val profilesLoadMoreError by mainViewModel.profilesLoadMoreError.collectAsStateWithLifecycle()
    val messagesLoadingMore by mainViewModel.messagesLoadingMore.collectAsStateWithLifecycle()
    val messagesLoadMoreError by mainViewModel.messagesLoadMoreError.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val aiAppCheckDiagnostic by aiViewModel.appCheckDiagnostic.collectAsStateWithLifecycle()
    val aiAttachedDoc by aiViewModel.attachedDocument.collectAsStateWithLifecycle()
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

    // Real foreground/background presence: ON_START/ON_STOP plus a 120s
    // heartbeat while foreground, so a killed app stops showing online
    // (isReallyOnline freshness window) instead of staying online forever.
    var isForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isForeground = true
                    mainViewModel.setOnlineStatus(true)
                }
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = TjNotificationHelper.canPostNotifications(appContext)
                }
                Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    // A live accepted call keeps presence online even
                    // when the app backgrounds for the call.
                    val inAcceptedCall =
                        (mainViewModel.activeCallsState.value as? UiState.Success)
                            ?.data?.any { it.status == "accepted" } == true
                    if (!inAcceptedCall) {
                        mainViewModel.setOnlineStatus(false)
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(currentUserId, isForeground) {
        if (currentUserId.isBlank() || !isForeground) return@LaunchedEffect
        while (true) {
            delay(120_000L)
            mainViewModel.setOnlineStatus(true)
        }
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
    val activeCall = (activeCallsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == "accepted" }
        ?: (activeCallsState as? UiState.Success)?.data?.firstOrNull()
    val privateAccount = (privateAccountState as? UiState.Success)?.data
    val blockedSet = remember(privateAccount) { privateAccount?.blockedUserIds.orEmpty().toSet() }
    var requestedFeedTab by remember { mutableStateOf<Int?>(null) }
    var requestedInboxTab by remember { mutableStateOf<Int?>(null) }
    var requestedReelId by remember { mutableStateOf<String?>(null) }
    var requestedPostId by remember { mutableStateOf<String?>(null) }
    var requestedVideoId by remember { mutableStateOf<String?>(null) }
    // Feedback push tap: TJ AI khule aur admin feedback inbox sheet bhi.
    var requestedFeedbackInbox by remember { mutableStateOf(false) }

    // Saved posts are fetched by id (older saved posts included),
    // not filtered from whichever feed page happens to be loaded.
    LaunchedEffect(accountPrefs.savedPostIds) {
        mainViewModel.loadSavedPosts(accountPrefs.savedPostIds)
    }

    // Unfiltered directory+search for conversation rows only: a blocked
    // partner's old DM keeps its real name/photo instead of "TJ Friend".
    val conversationProfiles = remember(rawProfiles, searchResults) {
        (rawProfiles + searchResults).distinctBy { it.userId }
    }
    val visibleProfiles = remember(rawProfiles, searchResults, blockedSet) {
        // Directory (first 100) merged with server-side search results so
        // people beyond the directory page can still be found/opened.
        (rawProfiles + searchResults)
            .distinctBy { it.userId }
            .filter { it.userId !in blockedSet }
    }
    val visiblePostsState = remember(postsState, blockedSet) {
        when (val s = postsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visiblePosts = (visiblePostsState as? UiState.Success)?.data.orEmpty()
    // Server public-search hits obey the same blocked-author filter
    // as every other content list before reaching the search screen.
    val visibleSearchPosts = remember(searchPosts, blockedSet) {
        searchPosts.filter { it.authorId !in blockedSet }
    }
    val visibleSearchVideos = remember(searchVideos, blockedSet) {
        searchVideos.filter { it.authorId !in blockedSet }
    }
    val visibleSearchReels = remember(searchReels, blockedSet) {
        searchReels.filter { it.authorId !in blockedSet }
    }
    val visibleVideosState = remember(videosState, blockedSet) {
        when (val s = videosState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleVideos = (visibleVideosState as? UiState.Success)?.data.orEmpty()
    val visibleReelsState = remember(reelsState, blockedSet, focusedReel) {
        when (val s = reelsState) {
            is UiState.Success -> {
                val visible = s.data.filter { it.authorId !in blockedSet }
                val focused = focusedReel?.takeIf {
                    it.authorId !in blockedSet && visible.none { reel -> reel.id == it.id }
                }
                UiState.Success(if (focused != null) listOf(focused) + visible else visible)
            }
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

    // Blocked authors' comments never reach any comment sheet.
    val visibleCommentsState = remember(activeCommentsState, blockedSet) {
        when (val s = activeCommentsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleVideoCommentsState = remember(activeVideoCommentsState, blockedSet) {
        when (val s = activeVideoCommentsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    val visibleReelCommentsState = remember(activeReelCommentsState, blockedSet) {
        when (val s = activeReelCommentsState) {
            is UiState.Success -> UiState.Success(s.data.filter { it.authorId !in blockedSet })
            else -> s
        }
    }
    // Blocked sender ki purani notification list/badge/tap kahin nahi:
    // doc delete nahi hota, unblock par wapas dikh jayegi. Sender-less
    // (feedback/system) notification hamesha rehti hai.
    val visibleNotifications = remember(notifications, blockedSet) {
        BlockedVisibilityLogic.visibleNotifications(notifications, blockedSet)
    }
    val visibleNotificationsState = remember(notificationsState, visibleNotifications) {
        when (val s = notificationsState) {
            is UiState.Success -> UiState.Success(visibleNotifications)
            else -> s
        }
    }
    val unreadNotifications = remember(visibleNotifications) {
        visibleNotifications.count { !it.read }
    }
    val unreadMessageNotifications = remember(visibleNotifications) {
        visibleNotifications.count { !it.read && it.type == "message" }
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

    LaunchedEffect(acceptedFriendIds) {
        liveViewModel.updateAcceptedFriendIds(acceptedFriendIds)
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
            accountPrefsLoaded != null &&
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
        val strings = LocalAppStrings.current
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text(strings.turnOnNotifications) },
            text = { Text(strings.notifRationaleBody) },
            confirmButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true,
                    onClick = {
                        showNotifRationale = false
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                ) {
                    Text(strings.continueLabel)
                }
            },
            dismissButton = {
                TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = { showNotifRationale = false }) { Text(strings.notNow) }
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

    // In-app snackbar + OS notification banner when new unread
    // notifications arrive while the app is open. Every fresh event is
    // handed to the helper (its canonical dedup key prevents doubles
    // with FCM / the realtime listener, and open-chat suppression stops
    // alerts for the chat on screen); the snackbar shows only the
    // newest one and never for the open chat.
    val alertedNotifIds = remember { mutableSetOf<String>() }
    var notificationsPrimed by remember { mutableStateOf(false) }
    LaunchedEffect(notifications, accountPrefs.notificationsEnabled) {
        if (!notificationsPrimed) {
            notificationsPrimed = true
            notifications.forEach { if (it.id.isNotBlank()) alertedNotifIds.add(it.id) }
        } else {
            val fresh = notifications
                .filter { !it.read && it.id.isNotBlank() && it.id !in alertedNotifIds }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            notifications.forEach { if (it.id.isNotBlank()) alertedNotifIds.add(it.id) }
            if (alertedNotifIds.size > 300) {
                val keep = notifications.map { it.id }.toSet()
                alertedNotifIds.retainAll(keep)
            }
            if (accountPrefs.notificationsEnabled && fresh.isNotEmpty()) {
                fresh.forEach { notif ->
                    TjNotificationHelper.showActivityNotification(appContext, notif)
                }
                val newest = fresh.last()
                val isOpenChatMessage = newest.type == "message" &&
                    TjNotificationHelper.isConversationOpenInForeground(newest.targetId)
                if (!isOpenChatMessage) {
                    snackbarHostState.showSnackbar("${newest.title}: ${newest.body}")
                }
            }
        }
    }

    // High-priority Android notification for incoming ringing calls
    var lastCallNotifId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeCallsState, accountPrefs.notificationsEnabled) {
        val callsState = activeCallsState
        val allCalls = (callsState as? UiState.Success)?.data.orEmpty()
        val call = allCalls.firstOrNull {
            it.status == "ringing" && it.calleeId == currentUserId
        }
        if (call != null &&
            allCalls.none { it.status == "accepted" } &&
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
            // Opening the chat clears its tray notification + summary.
            TjNotificationHelper.cancelConversationNotification(appContext, cleanId)
            navController.navigate(TjRoutes.chatDetail(cleanId)) { launchSingleTop = true }
        }
    }

    val currentActiveCall by rememberUpdatedState(activeCall)
    LaunchedEffect(pendingDeepLink, currentUserId, activeCall?.id, activeCall?.status) {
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
            "friend_accepted", "follow" -> {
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
                if (callAlreadyVisible && link.action == "accept" && ringing?.status == "ringing") {
                    mainViewModel.updateCallStatus(ringing, "accepted")
                } else if (link.action == "accept" && !callAlreadyVisible) {
                    // Cold start: listener has not emitted yet. Keep the
                    // link pending; this effect re-runs when the call
                    // arrives instead of losing the Answer tap.
                    return@LaunchedEffect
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
                requestedPostId = link.targetId.takeIf { it.isNotBlank() }
                requestedPostId?.let { mainViewModel.loadFocusedPost(it) }
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "video_like", "video_comment" -> {
                requestedVideoId = link.targetId.takeIf { it.isNotBlank() }
                requestedVideoId?.let { mainViewModel.loadFocusedVideo(it) }
                requestedFeedTab = 2
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "reel_like", "reel_comment" -> {
                requestedReelId = link.targetId.takeIf { it.isNotBlank() }
                requestedReelId?.let { mainViewModel.loadFocusedReel(it) }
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
            "feedback" -> {
                requestedFeedbackInbox = true
                navController.navigate(TjRoutes.AI) { launchSingleTop = true }
            }
            else -> {
                // Unknown type: land somewhere useful, never nowhere.
                navController.navigate(TjRoutes.NOTIFICATIONS) { launchSingleTop = true }
            }
        }
        onDeepLinkConsumed()
    }

    val handleNotificationClick: (AppNotification) -> Unit = handleClick@{ notif ->
        // Blocked sender ki purani notification tap se chat/profile/LIVE
        // kabhi na khule (list se chhupi hai, ye doosra lock hai).
        if (BlockedVisibilityLogic.isBlockedSender(notif.senderId, blockedSet)) {
            return@handleClick
        }
        mainViewModel.markNotificationRead(notif)
        when (notif.type) {
            "friend_request" -> navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
            "friend_accepted", "follow" -> if (notif.targetId.isNotBlank()) {
                navigateToAuthorProfile(notif.targetId)
            } else {
                navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true }
            }
            "message" -> if (notif.targetId.isNotBlank()) {
                openChatById(notif.targetId)
            } else {
                requestedInboxTab = 0
                navController.navigate(TjRoutes.INBOX) { launchSingleTop = true }
            }
            "call" -> if (notif.targetId.isNotBlank()) {
                mainViewModel.openDirectChat(notif.targetId, openChatById)
            } else {
                navController.navigate(TjRoutes.CALLS) { launchSingleTop = true }
            }
            "like", "comment" -> {
                requestedPostId = notif.targetId.takeIf { it.isNotBlank() }
                requestedPostId?.let { mainViewModel.loadFocusedPost(it) }
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "video_like", "video_comment" -> {
                requestedVideoId = notif.targetId.takeIf { it.isNotBlank() }
                requestedVideoId?.let { mainViewModel.loadFocusedVideo(it) }
                requestedFeedTab = 2
                navController.navigate(TjRoutes.FEED) {
                    popUpTo(TjRoutes.FEED) { inclusive = false }
                    launchSingleTop = true
                }
            }
            "reel_like", "reel_comment" -> {
                requestedReelId = notif.targetId.takeIf { it.isNotBlank() }
                requestedReelId?.let { mainViewModel.loadFocusedReel(it) }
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
            "feedback" -> {
                requestedFeedbackInbox = true
                navController.navigate(TjRoutes.AI) { launchSingleTop = true }
            }
            else -> {
                // Unknown type: sender profile if we have one, else feed.
                if (notif.senderId.isNotBlank()) {
                    navigateToAuthorProfile(notif.senderId)
                } else {
                    navController.navigate(TjRoutes.FEED) {
                        popUpTo(TjRoutes.FEED) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showPrimaryNav = currentRoute in primaryTabs.map { it.route }

    // Har jagah back: pichli screen par jao; stack khaali ho (deep link)
    // to app band honay ke bajaye Home khul jaye. Screen/dialog ke apne
    // BackHandler baad mein register hotay hain, is liye woh pehle chaltay
    // hain (call, LIVE room, reels, sheets apna kaam pehle karte hain).
    val navigateBackOrHome: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigate(TjRoutes.FEED) {
                popUpTo(TjRoutes.FEED) { inclusive = false }
                launchSingleTop = true
            }
        }
    }
    BackHandler(
        enabled = currentRoute != null && currentRoute != TjRoutes.FEED &&
            activeCall == null && !showCreateHubSheet
    ) { navigateBackOrHome() }

    if (accountPrefsLoaded == null) {
        // Creamy branded holding screen until the stored theme choice
        // loads: the shell never paints in the wrong mode first, and the
        // wait reads as the same rose splash as startup — never a blank
        // white/cream frame with only a spinner.
        TJChattTheme(darkTheme = false) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("prefs_loading_splash"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.rose_full),
                        contentDescription = null,
                        modifier = Modifier
                            .width(150.dp)
                            .height(248.dp)
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Text(
                        text = "TJ CHATT",
                        fontWeight = FontWeight.Bold,
                        color = RoseDeep
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceLg))
                    CircularProgressIndicator(color = RosePrimary)
                }
            }
        }
        return
    }

    CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(accountPrefs.language)) {
        TJChattTheme(darkTheme = accountPrefs.darkMode) {
            // System bars follow the chosen theme: creamy by default, warm
            // plum-brown (never a cream strip) when the user picks dark.
            val shellView = LocalView.current
            val shellDark = accountPrefs.darkMode
            SideEffect {
                val window = (shellView.context as? Activity)?.window ?: return@SideEffect
                val barColor = if (shellDark) DarkBackground else Cream
                window.statusBarColor = barColor.toArgb()
                window.navigationBarColor = barColor.toArgb()
                val controller = WindowCompat.getInsetsController(window, shellView)
                controller.isAppearanceLightStatusBars = !shellDark
                controller.isAppearanceLightNavigationBars = !shellDark
            }
            val strings = LocalAppStrings.current
            SpatialBackdrop(isDark = accountPrefs.darkMode) {
            Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && showPrimaryNav) {
                NavigationRail(
                    containerColor = if (accountPrefs.darkMode) TjSceneCC2B1A20 else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    header = {
                        TjGlassIconButton(
                            icon = Icons.Filled.Add,
                            contentDescription = strings.tabCreate,
                            onClick = { showCreateHubSheet = true },
                            tone = TjGlassTone.PRIMARY,
                            size = TjPremiumTokens.AvatarLg,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 6.dp)
                                .testTag("nav_create")
                        )
                    },
                    modifier = Modifier.fillMaxHeight()
                ) {
                    primaryTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = tab.labelFor(strings)
                        val activeTint by animateColorAsState(
                            targetValue = if (selected) tab.activeColor else tab.activeColor.copy(alpha = 0.62f),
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
                                    fontWeight = FontWeight.Bold,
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
                            .padding(vertical = TjPremiumTokens.SpaceSm, horizontal = TjPremiumTokens.SpaceMd),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.FRIENDS) { launchSingleTop = true } },
                        icon = {
                            if (pendingRequestsCount > 0) {
                                BadgedBox(badge = { Badge { Text("$pendingRequestsCount") } }) {
                                    Icon(Icons.Filled.People, contentDescription = strings.tabFriends)
                                }
                            } else {
                                Icon(Icons.Filled.People, contentDescription = strings.tabFriends)
                            }
                        },
                        label = { Text(strings.tabFriends, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_friends")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.CALLS) { launchSingleTop = true } },
                        icon = { Icon(Icons.Filled.PhoneInTalk, contentDescription = strings.tabCalls) },
                        label = { Text(strings.tabCalls, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("rail_calls")
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(TjRoutes.AI) { launchSingleTop = true } },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = "TJ AI") },
                        label = { Text(strings.tabAi, maxLines = 1) },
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
                // TJ AI floating icon (Abdul 2026-12-31 wapas): dock ke
                // UPAR safe margin mein, Chats par new-chat pill ke upar
                // stack — Chats/dock/message box kuch nahi chhupta.
                floatingActionButton = {
                    if (!isWideScreen && showPrimaryNav &&
                        currentRoute != TjRoutes.REELS && currentRoute != TjRoutes.AI
                    ) {
                        val aboveNewChat = currentRoute == TjRoutes.INBOX ||
                            currentRoute == TjRoutes.CHATS
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(
                                    end = 2.dp,
                                    bottom = if (aboveNewChat) 72.dp else 6.dp
                                )
                                .size(54.dp)
                                .shadow(16.dp, CircleShape)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(RosePrimary, GlassViolet, GoldenAmber)
                                    )
                                )
                                .border(1.2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                                .clickable {
                                    navController.navigate(TjRoutes.AI) {
                                        launchSingleTop = true
                                    }
                                }
                                .testTag("tj_ai_floating")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = strings.openTjAi,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "TJ AI",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isWideScreen && showPrimaryNav) {
                        val isDarkTheme = accountPrefs.darkMode
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                                color = if (isDarkTheme) UniverseGlassDark else TjSceneF2FFFBF2,
                                border = BorderStroke(
                                    width = 0.95.dp,
                                    brush = Brush.verticalGradient(
                                        if (isDarkTheme) {
                                            listOf(
                                                SpecularWhiteHigh,
                                                RoseSoft.copy(alpha = 0.35f),
                                                SpecularWhiteLow
                                            )
                                        } else {
                                            listOf(
                                                RoseSoft.copy(alpha = 0.65f),
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            )
                                        }
                                    )
                                ),
                                shadowElevation = 18.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .padding(horizontal = TjPremiumTokens.SpaceSm),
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

                                    // Center Floating Cosmic Create Orb:
                                    // sirf + hai, uploading/create yahin se
                                    // khulta hai jaisa pehle tha. TJ AI is
                                    // dock mein nahi, woh screen par floating
                                    // button hai (upar floatingActionButton).
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.weight(0.92f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .shadow(14.dp, CircleShape)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            GoldenAmber,
                                                            RosePrimary,
                                                            GlassViolet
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
                                                modifier = Modifier.size(TjPremiumTokens.IconMd)
                                            )
                                        }
                                    }

                                    // Right tabs: Reels | Citizens (LIVE sirf centre + se)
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
                                onLoadMorePosts = { mainViewModel.loadMorePosts() },
                                onLoadMoreVideos = { mainViewModel.loadMoreVideos() },
                                onLoadMoreComments = { mainViewModel.loadMoreComments() },
                                onLoadMoreVideoComments = { mainViewModel.loadMoreVideoComments() },
                                onLoadMoreStories = { mainViewModel.loadMoreStories() },
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                myProfile = effectiveMyProfile,
                                profiles = visibleProfiles,
                                acceptedFriendIds = acceptedFriendIds,
                                conversations = conversations,
                                postsState = visiblePostsState,
                                likedPostIds = likedIds,
                                storiesState = visibleStoriesState,
                                commentsState = visibleCommentsState,
                                videosState = visibleVideosState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = visibleVideoCommentsState,
                                videoUploadState = videoUploadState,
                                requestedFeedTab = requestedFeedTab,
                                onFeedTabRequestConsumed = { requestedFeedTab = null },
                                requestedPostId = requestedPostId,
                                onRequestedPostConsumed = { requestedPostId = null },
                                requestedVideoId = requestedVideoId,
                                onRequestedVideoConsumed = { requestedVideoId = null },
                                focusedPost = focusedPost?.takeIf { it.authorId !in blockedSet },
                                focusedVideo = focusedVideo?.takeIf { it.authorId !in blockedSet },
                                savedPostsFetched = savedPostsFetched.filter {
                                    it.authorId !in blockedSet
                                },
                                onDeletePostComment = { post, commentId ->
                                    mainViewModel.deletePostComment(post.id, commentId)
                                },
                                postsLoadingMore = postsLoadingMore,
                                postsLoadMoreFailed = postsLoadMoreError,
                                onRetryLoadMorePosts = { mainViewModel.retryLoadMorePosts() },
                                videosLoadingMore = videosLoadingMore,
                                videosLoadMoreFailed = videosLoadMoreError,
                                onRetryLoadMoreVideos = { mainViewModel.retryLoadMoreVideos() },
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
                                activeLiveStreams = activeLiveStreams,
                                onWatchLive = openLiveRoom,
                                onGoLive = {
                                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                                },
                                onOpenExplore = {
                                    navController.navigate(TjRoutes.CITIZENS) { launchSingleTop = true }
                                },
                                onOpenSearch = { navController.navigate(TjRoutes.SEARCH) },
                                onCreatePost = { text, uri, hd, photoUrl, visibility, allowShare ->
                                    mainViewModel.createPost(context, text, uri, hd, photoUrl, visibility, allowShare)
                                },
                                onToggleLike = { post, current, target -> mainViewModel.reactToPost(post, current, target) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text, onResult -> mainViewModel.addComment(post, text, onResult) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onChangePrivacy = { collection, id, visibility, allowShare -> mainViewModel.changeContentPrivacy(collection, id, visibility, allowShare) },
                                onUploadVideo = { videoUri, caption, desc, customThumbUri, cachedMeta, hd, visibility, allowShare ->
                                    mainViewModel.uploadVideo(
                                        context = context,
                                        videoUri = videoUri,
                                        caption = caption,
                                        description = desc,
                                        customThumbnailUri = customThumbUri,
                                        cachedMetadata = cachedMeta,
                                        hd = hd,
                                        visibility = visibility,
                                        allowShare = allowShare
                                    )
                                },
                                onCancelVideoUpload = { mainViewModel.cancelVideoUpload() },
                                onResetVideoUploadState = { mainViewModel.resetVideoUploadState() },
                                onToggleVideoLike = { video, current, target -> mainViewModel.reactToVideo(video, current, target) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text, onResult -> mainViewModel.addVideoComment(video, text, onResult) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile,
                                storyUploadState = storyUploadState,
                                onCreateStory = { cap, hex, uri, hd, photoUrl, visibility, allowShare ->
                                    mainViewModel.createStory(context, cap, hex, uri, hd, photoUrl, visibility, allowShare)
                                },
                                onCreateVideoStory = { videoUri, cap, hex, cachedMeta, hd, visibility, allowShare ->
                                    mainViewModel.uploadStoryVideo(
                                        context = context,
                                        videoUri = videoUri,
                                        caption = cap,
                                        backgroundHex = hex,
                                        cachedMetadata = cachedMeta,
                                        hd = hd,
                                        visibility = visibility,
                                        allowShare = allowShare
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
                                onOpenChats = {
                                    navController.navigate(TjRoutes.INBOX) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenLive = {
                                    navController.navigate(TjRoutes.LIVE_FEED) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenSettings = {
                                    navController.navigate(TjRoutes.SETTINGS) { launchSingleTop = true }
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

                        composable(TjRoutes.CITIZENS) {
                            CitizensScreen(
                                currentUserId = currentUserId,
                                profiles = visibleProfiles,
                                isLiteMode = accountPrefs.universeLiteMode,
                                onToggleLiteMode = { mainViewModel.setUniverseLiteMode(it) },
                                onOpenProfile = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.CALLS) {
                            CallsHubScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                profiles = visibleProfiles,
                                acceptedFriendIds = acceptedFriendIds,
                                notificationsState = visibleNotificationsState,
                                onBack = { navigateBackOrHome() },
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
                                notificationsState = visibleNotificationsState,
                                profiles = visibleProfiles,
                                conversationProfiles = conversationProfiles,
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
                                onMarkAllNotificationsRead = {
                                    mainViewModel.markAllNotificationsRead(it)
                                    TjNotificationHelper.cancelSocialNotifications(appContext)
                                    TjNotificationHelper.cancelAllMessageNotifications(appContext)
                                },
                                onNotificationClick = handleNotificationClick,
                                onAuthorClick = navigateToAuthorProfile,
                                onRefresh = { mainViewModel.refreshDirectory() },
                                onLoadMoreConversations = { mainViewModel.loadMoreConversations() },
                                isLoadingMoreConversations = conversationsLoadingMore,
                                loadMoreConversationsFailed = conversationsLoadMoreError,
                                onRetryLoadMoreConversations = {
                                    mainViewModel.retryLoadMoreConversations()
                                },
                                acceptedFriendIds = acceptedFriendIds,
                                onVoiceCall = { friend -> mainViewModel.startCall(friend, "voice") },
                                onVideoCall = { friend -> mainViewModel.startCall(friend, "video") }
                            )
                        }

                        composable(TjRoutes.CHATS) {
                            InboxScreen(
                                currentUserId = currentUserId,
                                isOffline = isOffline,
                                conversationsState = conversationsState,
                                notificationsState = visibleNotificationsState,
                                profiles = visibleProfiles,
                                conversationProfiles = conversationProfiles,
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
                                onMarkAllNotificationsRead = {
                                    mainViewModel.markAllNotificationsRead(it)
                                    TjNotificationHelper.cancelSocialNotifications(appContext)
                                    TjNotificationHelper.cancelAllMessageNotifications(appContext)
                                },
                                onNotificationClick = handleNotificationClick,
                                onAuthorClick = navigateToAuthorProfile,
                                onRefresh = { mainViewModel.refreshDirectory() },
                                onLoadMoreConversations = { mainViewModel.loadMoreConversations() },
                                isLoadingMoreConversations = conversationsLoadingMore,
                                loadMoreConversationsFailed = conversationsLoadMoreError,
                                onRetryLoadMoreConversations = {
                                    mainViewModel.retryLoadMoreConversations()
                                },
                                acceptedFriendIds = acceptedFriendIds,
                                onVoiceCall = { friend -> mainViewModel.startCall(friend, "voice") },
                                onVideoCall = { friend -> mainViewModel.startCall(friend, "video") }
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
                                onBack = { navigateBackOrHome() },
                                onLoadMoreFriendships = { mainViewModel.loadMoreFriendships() },
                                onLoadMoreProfiles = { mainViewModel.loadMoreProfiles() },
                                onRetry = {
                                    mainViewModel.retryStreams()
                                    mainViewModel.refreshDirectory()
                                },
                                isLoadingMore = friendshipsLoadingMore || profilesLoadingMore,
                                loadMoreFailed = friendshipsLoadMoreError || profilesLoadMoreError,
                                onRetryLoadMore = {
                                    if (friendshipsLoadMoreError) {
                                        mainViewModel.retryLoadMoreFriendships()
                                    }
                                    if (profilesLoadMoreError) {
                                        mainViewModel.retryLoadMoreProfiles()
                                    }
                                }
                            )
                        }

                        composable(TjRoutes.AI) {
                            AiAssistantScreen(
                                messages = aiMessages,
                                uiState = aiUiState,
                                attachedDoc = aiAttachedDoc,
                                liveState = aiLiveState,
                                selectedLiveVoice = aiSelectedLiveVoice,
                                liveTranscripts = aiLiveTranscripts,
                                appCheckDiagnostic = aiAppCheckDiagnostic,
                                onBack = {
                                    aiViewModel.stopLiveSession()
                                    navigateBackOrHome()
                                },
                                onSendPrompt = { prompt, forceImage ->
                                    aiViewModel.sendPrompt(context, prompt, forceImage = forceImage)
                                },
                                onAttachDocumentUri = { aiViewModel.attachDocumentFromUri(context, it) },
                                onClearDocument = { aiViewModel.clearAttachedDocument() },
                                onExtractDocData = { aiViewModel.extractStructuredDataFromDocument(context) },
                                onSelectLiveVoice = { aiViewModel.selectLiveVoice(it) },
                                onStartLive = { aiViewModel.startLiveSession(context) },
                                onStopLive = { aiViewModel.stopLiveSession() },
                                onClearLiveTranscripts = { aiViewModel.clearLiveTranscripts() },
                                onRetryFailed = { aiViewModel.retryLastFailed(context) },
                                onVerifyAppCheck = { aiViewModel.refreshAppCheckDiagnostic(context, forceRefresh = true) },
                                onCancel = { aiViewModel.cancelGeneration() },
                                onDismissError = { aiViewModel.clearError() },
                                onDismissLiveError = { aiViewModel.clearLiveError() },
                                openFeedbackInbox = requestedFeedbackInbox,
                                onFeedbackInboxConsumed = { requestedFeedbackInbox = false }
                            )
                        }

                        composable(TjRoutes.PROFILE) {
                            // Author server queries (authorId/hostId), merged
                            // with any global-feed copies so the profile is
                            // never limited to the feed's first page and
                            // still shows instantly while queries load.
                            LaunchedEffect(currentUserId) {
                                mainViewModel.loadProfileContent(currentUserId)
                            }
                            DisposableEffect(currentUserId) {
                                onDispose { mainViewModel.clearProfileContent(currentUserId) }
                            }
                            val authorContent = (profileContentState as? UiState.Success)
                                ?.data?.takeIf { it.authorUid == currentUserId }
                            val myPosts = remember(rawPosts, authorContent, currentUserId) {
                                (authorContent?.posts.orEmpty() +
                                    rawPosts.filter { it.authorId == currentUserId })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val myVideos = remember(rawVideos, authorContent, currentUserId) {
                                (authorContent?.videos.orEmpty() +
                                    rawVideos.filter { it.authorId == currentUserId })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val myReels = remember(visibleReels, authorContent, currentUserId) {
                                (authorContent?.reels.orEmpty() +
                                    visibleReels.filter { it.authorId == currentUserId })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val savedPosts = remember(
                                visiblePosts, savedPostsFetched, accountPrefs.savedPostIds, blockedSet
                            ) {
                                (savedPostsFetched.filter { it.authorId !in blockedSet } +
                                    visiblePosts.filter { it.id in accountPrefs.savedPostIds })
                                    .distinctBy { it.id }
                            }
                            val storiesCount = remember(storiesState, authorContent, currentUserId) {
                                val globalIds = (storiesState as? UiState.Success)?.data
                                    ?.filter { it.authorId == currentUserId }
                                    ?.map { it.id }.orEmpty()
                                (authorContent?.stories?.map { it.id }.orEmpty() + globalIds)
                                    .distinct().size
                            }
                            val myActiveLive = authorContent?.liveStreams
                                ?.firstOrNull { it.status == "live" }
                                ?: liveStreamsByHost[currentUserId]
                            ProfileScreen(
                                profileHasMore = profileHasMore,
                                profileLoadingMore = profileLoadingMore,
                                onLoadMoreProfileContent = { mainViewModel.loadMoreProfileContent() },
                                onLoadMoreComments = { mainViewModel.loadMoreComments() },
                                onLoadMoreVideoComments = { mainViewModel.loadMoreVideoComments() },
                                currentUserId = currentUserId,
                                userEmail = userEmail,
                                isOffline = isOffline,
                                profile = effectiveMyProfile,
                                allProfiles = rawProfiles,
                                conversations = conversations,
                                myPosts = myPosts,
                                likedPostIds = likedIds,
                                commentsState = visibleCommentsState,
                                myVideos = myVideos,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = visibleVideoCommentsState,
                                friendsCount = acceptedFriendsCount,
                                storiesCount = storiesCount,
                                onOpenSettings = { navController.navigate(TjRoutes.SETTINGS) },
                                onUpdateProfile = { name, handle, bio, uri, avatarUrl ->
                                    mainViewModel.updateProfile(context, name, handle, bio, uri, avatarUrl)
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
                                onToggleLike = { post, current, target -> mainViewModel.reactToPost(post, current, target) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text, onResult -> mainViewModel.addComment(post, text, onResult) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onChangePrivacy = { collection, id, visibility, allowShare -> mainViewModel.changeContentPrivacy(collection, id, visibility, allowShare) },
                                onToggleVideoLike = { video, current, target -> mainViewModel.reactToVideo(video, current, target) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text, onResult -> mainViewModel.addVideoComment(video, text, onResult) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onDeletePostComment = { post, cmtId -> mainViewModel.deletePostComment(post.id, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onAuthorClick = navigateToAuthorProfile,
                                myReels = myReels,
                                savedPosts = savedPosts,
                                favouriteVideos = (favouriteVideosFetched + visibleVideos)
                                    .filter { "video:${it.id}" in accountPrefs.savedPostIds && it.authorId !in blockedSet }
                                    .distinctBy { it.id },
                                favouriteReels = (favouriteReelsFetched + visibleReels)
                                    .filter { "reel:${it.id}" in accountPrefs.savedPostIds && it.authorId !in blockedSet }
                                    .distinctBy { it.id },
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { postId -> mainViewModel.toggleSavedPost(postId) },
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) {
                                        popUpTo(TjRoutes.FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenReel = { reelId ->
                                    requestedReelId = reelId.takeIf { it.isNotBlank() }
                                    requestedReelId?.let { mainViewModel.loadFocusedReel(it) }
                                    navController.navigate(TjRoutes.REELS) { launchSingleTop = true }
                                },
                                onRefresh = { mainViewModel.refreshDirectory() },
                                activeLiveStream = myActiveLive,
                                onWatchLive = openLiveRoom,
                                onGoLive = {
                                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(TjRoutes.SEARCH) {
                            SearchScreen(
                                onLoadMoreProfiles = { mainViewModel.loadMoreProfiles() },
                                onLoadMoreComments = { mainViewModel.loadMoreComments() },
                                onLoadMoreVideoComments = { mainViewModel.loadMoreVideoComments() },
                                currentUserId = currentUserId,
                                myProfile = effectiveMyProfile,
                                profilesState = visibleProfilesState,
                                profiles = visibleProfiles,
                                posts = visiblePosts,
                                videos = visibleVideos,
                                conversations = conversations,
                                friendships = friendships,
                                likedPostIds = likedIds,
                                commentsState = visibleCommentsState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = visibleVideoCommentsState,
                                isRefreshingDirectory = isRefreshingDirectory,
                                onRefreshDirectory = { mainViewModel.refreshDirectory() },
                                onQueryChange = { mainViewModel.searchProfiles(it) },
                                onBack = { navigateBackOrHome() },
                                onAddFriend = { mainViewModel.sendFriendRequest(it) },
                                onAcceptRequest = { mainViewModel.acceptFriendRequest(it) },
                                onRemoveFriendship = { mainViewModel.removeFriendship(it) },
                                onMessageUser = { target ->
                                    mainViewModel.openDirectChat(target.userId, openChatById)
                                },
                                onOpenGroup = openChatById,
                                onToggleLike = { post, current, target -> mainViewModel.reactToPost(post, current, target) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text, onResult -> mainViewModel.addComment(post, text, onResult) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onChangePrivacy = { collection, id, visibility, allowShare -> mainViewModel.changeContentPrivacy(collection, id, visibility, allowShare) },
                                onToggleVideoLike = { video, current, target -> mainViewModel.reactToVideo(video, current, target) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text, onResult -> mainViewModel.addVideoComment(video, text, onResult) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onDeletePostComment = { post, cmtId -> mainViewModel.deletePostComment(post.id, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile,
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { postId -> mainViewModel.toggleSavedPost(postId) },
                                reels = visibleReels,
                                serverPosts = visibleSearchPosts,
                                serverVideos = visibleSearchVideos,
                                serverReels = visibleSearchReels,
                                onOpenReel = { reelId ->
                                    requestedReelId = reelId.takeIf { it.isNotBlank() }
                                    requestedReelId?.let { mainViewModel.loadFocusedReel(it) }
                                    navController.navigate(TjRoutes.REELS) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(TjRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                onLoadMoreNotifications = { mainViewModel.loadMoreNotifications() },
                                notificationsState = visibleNotificationsState,
                                onBack = { navigateBackOrHome() },
                                onMarkAllRead = {
                                    mainViewModel.markAllNotificationsRead(it)
                                    TjNotificationHelper.cancelSocialNotifications(appContext)
                                    TjNotificationHelper.cancelAllMessageNotifications(appContext)
                                },
                                onNotificationClick = handleNotificationClick,
                                onAuthorClick = navigateToAuthorProfile,
                                profiles = visibleProfiles,
                                onRefresh = { mainViewModel.refreshDirectory() },
                                isLoadingMore = notificationsLoadingMore,
                                loadMoreFailed = notificationsLoadMoreError,
                                onRetryLoadMore = { mainViewModel.retryLoadMoreNotifications() },
                                onRetry = { mainViewModel.retryStreams() }
                            )
                        }

                        composable(TjRoutes.REELS) {
                            ReelsScreen(
                                onLoadMoreReels = { mainViewModel.loadMoreReels() },
                                onLoadMoreReelComments = { mainViewModel.loadMoreReelComments() },
                                currentUserId = currentUserId,
                                profiles = visibleProfiles,
                                conversations = conversations,
                                reelsState = visibleReelsState,
                                likedReelIds = likedReelIds,
                                reelCommentsState = visibleReelCommentsState,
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
                                defaultVisibility = ContentVisibility.normalize(effectiveMyProfile.visibility),
                                onUploadReel = { uri, caption, musicTitle, musicArtist, thumbUri, meta, hd, visibility, allowShare ->
                                    mainViewModel.uploadReel(
                                        context = context,
                                        videoUri = uri,
                                        caption = caption,
                                        musicTitle = musicTitle,
                                        musicArtist = musicArtist,
                                        customThumbnailUri = thumbUri,
                                        cachedMetadata = meta,
                                        hd = hd,
                                        visibility = visibility,
                                        allowShare = allowShare
                                    )
                                },
                                onCancelReelUpload = { mainViewModel.cancelReelUpload() },
                                onResetReelUploadState = { mainViewModel.resetReelUploadState() },
                                onToggleReelLike = { reel, current, target -> mainViewModel.reactToReel(reel, current, target) },
                                onOpenReelComments = { reel -> mainViewModel.selectReelForComments(reel.id) },
                                onCloseReelComments = { mainViewModel.selectReelForComments(null) },
                                onAddReelComment = { reel, text, onResult -> mainViewModel.addReelComment(reel, text, onResult) },
                                onDeleteReelComment = { reel, commentId ->
                                    mainViewModel.deleteReelComment(reel, commentId)
                                },
                                onShareReelExternal = { reel -> mainViewModel.incrementReelShare(reel.id) },
                                onShareReelToChat = { reel, conv -> mainViewModel.shareReelToConversation(reel, conv) },
                                onDeleteReel = { reel -> mainViewModel.deleteReel(reel) },
                                onChangePrivacy = { collection, id, visibility, allowShare -> mainViewModel.changeContentPrivacy(collection, id, visibility, allowShare) },
                                onBlockUser = { targetUid ->
                                    mainViewModel.toggleBlockUser(targetUid, blockedSet.toList())
                                },
                                onAuthorClick = navigateToAuthorProfile,
                                externalCreateTrigger = externalReelCreateTrigger,
                                onExternalCreateConsumed = { externalReelCreateTrigger = 0 },
                                onRetryReels = { mainViewModel.retryStreams() },
                                favouriteIds = accountPrefs.savedPostIds,
                                onToggleFavourite = { id -> mainViewModel.toggleSavedPost(id) }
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
                            // WhatsApp rule: while this chat is open it
                            // never alerts, its tray notification is
                            // cancelled, and arrivals mark read at once
                            // so the badge never counts the open chat.
                            DisposableEffect(convId) {
                                TjNotificationHelper.setOpenConversation(convId)
                                TjNotificationHelper.cancelConversationNotification(
                                    appContext,
                                    convId
                                )
                                onDispose {
                                    TjNotificationHelper.setOpenConversation(null)
                                }
                            }
                            LaunchedEffect(convId, notifications) {
                                if (notifications.any {
                                        !it.read && it.type == "message" &&
                                            it.targetId == convId
                                    }
                                ) {
                                    mainViewModel.markConversationNotificationsRead(convId)
                                }
                            }
                            // Old chat beyond the inbox's loaded pages:
                            // fetch it by id from the server.
                            LaunchedEffect(convId, conversations) {
                                if (conversations.none { it.id == convId }) {
                                    mainViewModel.loadConversationById(convId)
                                }
                            }
                            val conversation = conversations.firstOrNull { it.id == convId }
                                ?: fetchedConversation?.takeIf { it.id == convId }
                            val partnerId = conversation?.participantUids?.firstOrNull { it != currentUserId }
                            val partner = partnerId?.let { id -> rawProfiles.firstOrNull { it.userId == id } }
                            ChatDetailScreen(
                                conversationId = convId,
                                onLeaveGroup = { conv, onDone ->
                                    mainViewModel.leaveGroup(conv, onDone)
                                },
                                onDeleteGroup = { conv, onDone ->
                                    mainViewModel.deleteGroup(conv, onDone)
                                },
                                blockedUserIds = blockedSet,
                                isLoadingMoreMessages = messagesLoadingMore,
                                loadMoreMessagesFailed = messagesLoadMoreError,
                                onRetryLoadMoreMessages = {
                                    mainViewModel.retryLoadMoreMessages()
                                },
                                onRetryMessages = { mainViewModel.retryStreams() },
                                sharedPreviews = sharedPreviews,
                                onLoadSharedPreview = { type, id -> mainViewModel.loadSharedPreview(type, id) },
                                onOpenSharedContent = { type, id ->
                                    // Fresh privacy re-check in the ViewModel;
                                    // navigation happens only if it passes.
                                    mainViewModel.openSharedContent(type, id, blockedSet) { openType, openId ->
                                        when (openType) {
                                            "post" -> {
                                                requestedPostId = openId
                                                navController.navigate(TjRoutes.FEED) {
                                                    popUpTo(TjRoutes.FEED) { inclusive = false }
                                                    launchSingleTop = true
                                                }
                                            }
                                            "video" -> {
                                                requestedVideoId = openId
                                                requestedFeedTab = 2
                                                navController.navigate(TjRoutes.FEED) {
                                                    popUpTo(TjRoutes.FEED) { inclusive = false }
                                                    launchSingleTop = true
                                                }
                                            }
                                            "reel" -> {
                                                requestedReelId = openId
                                                navController.navigate(TjRoutes.REELS) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    }
                                },
                                onLoadMoreMessages = { mainViewModel.loadMoreMessages() },
                                currentUserId = currentUserId,
                                conversation = conversation,
                                partner = partner,
                                allProfiles = visibleProfiles,
                                messagesState = activeMessagesState,
                                chatVideoUploadState = chatVideoUploadState,
                                pendingVoiceDurations = pendingVoiceNotes[convId].orEmpty(),
                                allConversations = conversations,
                                onForwardMessage = { msg, targetConv ->
                                    mainViewModel.forwardChatMessageToConversation(msg, targetConv)
                                },
                                onBack = {
                                    mainViewModel.selectConversation(null)
                                    navigateBackOrHome()
                                },
                                onSendMessage = { text, uri, hd, photoUrl, onResult ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatMessage(
                                            context, conversation, text, uri,
                                            hd = hd, photoUrl = photoUrl,
                                            onResult = onResult
                                        )
                                    } else {
                                        onResult(false)
                                    }
                                },
                                onSendVideoMessage = { videoUri, caption, hd, meta ->
                                    if (conversation != null) {
                                        mainViewModel.sendChatVideo(context, conversation, videoUri, caption, hd, meta)
                                    }
                                },
                                onCancelVideoUpload = { mainViewModel.cancelChatVideoUpload() },
                                onResetVideoUploadState = { mainViewModel.resetChatVideoUploadState() },
                                onSendVoiceNote = { note ->
                                    if (conversation != null) {
                                        mainViewModel.sendVoiceNote(conversation, note)
                                    } else {
                                        note.file.delete()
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
                                onPinMessage = { msgId ->
                                    mainViewModel.setPinnedMessage(convId, msgId)
                                },
                                onReactMessage = { msgId, reaction ->
                                    mainViewModel.toggleMessageReaction(convId, msgId, reaction)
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
                            LaunchedEffect(targetUid) {
                                mainViewModel.loadFriendCount(targetUid)
                                mainViewModel.loadPublicProfile(targetUid)
                                mainViewModel.loadProfileContent(targetUid)
                            }
                            DisposableEffect(targetUid) {
                                onDispose { mainViewModel.clearProfileContent(targetUid) }
                            }
                            val baseTargetProfile = rawProfiles.firstOrNull { it.userId == targetUid }
                                ?: fetchedProfiles[targetUid]
                                ?: searchResults.firstOrNull { it.userId == targetUid }
                            // Honest accepted-friends count from the server
                            // aggregate; until it loads (or if it fails) the
                            // fallback is 0, or 1 when this viewer is an
                            // accepted friend (the legacy stored field is
                            // always 0 and is not a real count).
                            val relForCount = friendships.firstOrNull {
                                targetUid in it.participantUids
                            }
                            val targetProfile = baseTargetProfile?.let { profile ->
                                val count = friendCounts[targetUid]
                                    ?: if (relForCount?.status == "accepted") {
                                        maxOf(profile.friendsCount, 1L)
                                    } else {
                                        profile.friendsCount
                                    }
                                profile.copy(friendsCount = count)
                            }
                            // Author server queries merged with global-feed
                            // copies (see own profile). Blocked-user hiding
                            // in feeds/search is unchanged.
                            val authorContent = (profileContentState as? UiState.Success)
                                ?.data?.takeIf { it.authorUid == targetUid }
                            val userPosts = remember(rawPosts, authorContent, targetUid) {
                                (authorContent?.posts.orEmpty() +
                                    rawPosts.filter { it.authorId == targetUid })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val userVideos = remember(rawVideos, authorContent, targetUid) {
                                (authorContent?.videos.orEmpty() +
                                    rawVideos.filter { it.authorId == targetUid })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val userReels = remember(visibleReels, authorContent, targetUid) {
                                (authorContent?.reels.orEmpty() +
                                    visibleReels.filter { it.authorId == targetUid })
                                    .distinctBy { it.id }
                                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                            }
                            val userActiveLive = authorContent?.liveStreams
                                ?.firstOrNull { it.status == "live" }
                                ?: liveStreamsByHost[targetUid]
                            val rel = remember(friendships, targetUid) {
                                friendships.firstOrNull { targetUid in it.participantUids }
                            }
                            UserProfileScreen(
                                profileHasMore = profileHasMore,
                                profileLoadingMore = profileLoadingMore,
                                onLoadMoreProfileContent = { mainViewModel.loadMoreProfileContent() },
                                onLoadMoreComments = { mainViewModel.loadMoreComments() },
                                onLoadMoreVideoComments = { mainViewModel.loadMoreVideoComments() },
                                currentUserId = currentUserId,
                                targetUserId = targetUid,
                                targetProfile = targetProfile,
                                allProfiles = rawProfiles,
                                userPosts = userPosts,
                                userVideos = userVideos,
                                conversations = conversations,
                                friendship = rel,
                                likedPostIds = likedIds,
                                commentsState = visibleCommentsState,
                                likedVideoIds = likedVideoIds,
                                videoCommentsState = visibleVideoCommentsState,
                                isBlocked = targetUid in blockedSet,
                                onBack = { navigateBackOrHome() },
                                onMessageUser = { target ->
                                    mainViewModel.openDirectChat(target.userId, openChatById)
                                },
                                onVoiceCall = { target -> mainViewModel.startCall(target, "voice") },
                                onVideoCall = { target -> mainViewModel.startCall(target, "video") },
                                onSendFriendRequest = { target -> mainViewModel.sendFriendRequest(target) },
                                onAcceptRequest = { req -> mainViewModel.acceptFriendRequest(req) },
                                onRemoveFriendship = { id -> mainViewModel.removeFriendship(id) },
                                onToggleBlock = { mainViewModel.toggleBlockUser(targetUid, blockedSet.toList()) },
                                onToggleLike = { post, current, target -> mainViewModel.reactToPost(post, current, target) },
                                onOpenComments = { post -> mainViewModel.selectPostForComments(post.id) },
                                onCloseComments = { mainViewModel.selectPostForComments(null) },
                                onAddComment = { post, text, onResult -> mainViewModel.addComment(post, text, onResult) },
                                onShareExternal = { post -> mainViewModel.incrementShare(post.id) },
                                onShareToChat = { post, conv -> mainViewModel.sharePostToConversation(post, conv) },
                                onDeletePost = { postId -> mainViewModel.deletePost(postId) },
                                onChangePrivacy = { collection, id, visibility, allowShare -> mainViewModel.changeContentPrivacy(collection, id, visibility, allowShare) },
                                onToggleVideoLike = { video, current, target -> mainViewModel.reactToVideo(video, current, target) },
                                onOpenVideoComments = { video -> mainViewModel.selectVideoForComments(video.id) },
                                onCloseVideoComments = { mainViewModel.selectVideoForComments(null) },
                                onAddVideoComment = { video, text, onResult -> mainViewModel.addVideoComment(video, text, onResult) },
                                onDeleteVideoComment = { video, cmtId -> mainViewModel.deleteVideoComment(video, cmtId) },
                                onDeletePostComment = { post, cmtId -> mainViewModel.deletePostComment(post.id, cmtId) },
                                onShareVideoExternal = { video -> mainViewModel.incrementVideoShare(video.id) },
                                onShareVideoToChat = { video, conv -> mainViewModel.shareVideoToConversation(video, conv) },
                                onDeleteVideo = { video -> mainViewModel.deleteVideo(video) },
                                onAuthorClick = navigateToAuthorProfile,
                                activeLiveStream = userActiveLive,
                                isFollowing = targetUid in followingIdsState,
                                onToggleFollow = {
                                    targetProfile?.let { prof ->
                                        liveViewModel.toggleFollow(effectiveMyProfile, prof.userId, prof.displayName)
                                    }
                                },
                                onWatchLive = openLiveRoom,
                                userReels = userReels,
                                savedPostIds = accountPrefs.savedPostIds,
                                onToggleSavePost = { id -> mainViewModel.toggleSavedPost(id) },
                                knownAuthorName = userPosts.firstOrNull()?.authorName
                                    ?: userVideos.firstOrNull()?.authorName
                                    ?: userReels.firstOrNull()?.authorName
                                    ?: "",
                                knownAuthorHandle = userPosts.firstOrNull()?.authorHandle
                                    ?: userVideos.firstOrNull()?.authorHandle
                                    ?: userReels.firstOrNull()?.authorHandle
                                    ?: "",
                                onOpenReels = {
                                    navController.navigate(TjRoutes.REELS) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenReel = { reelId ->
                                    requestedReelId = reelId.takeIf { it.isNotBlank() }
                                    requestedReelId?.let { mainViewModel.loadFocusedReel(it) }
                                    navController.navigate(TjRoutes.REELS) { launchSingleTop = true }
                                }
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
                                },
                                onAuthorClick = navigateToAuthorProfile
                            )
                        }

                        composable(TjRoutes.GO_LIVE) {
                            GoLivePreScreen(
                                currentUser = effectiveMyProfile,
                                isPausedByCall = activeCall != null,
                                onClose = { navigateBackOrHome() },
                                onStartLive = { title, category, coverUri, filter, camOn, micOn, slowMode, bannedEnabled, bannedWords, visibility, allowShare, onFinished ->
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
                                        bannedWords = bannedWords,
                                        visibility = visibility,
                                        allowShare = allowShare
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
                                giftWalletBalance = liveGiftWalletBalance,
                                onRefreshGiftWallet = { liveViewModel.refreshGiftWalletBalance() },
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
                                onAuthorClick = navigateToAuthorProfile,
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
                                onBack = { navigateBackOrHome() },
                                onToggleDarkMode = { mainViewModel.setDarkMode(it) },
                                onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) },
                                onToggleTurnRelayOnly = { mainViewModel.setTurnRelayOnlyTest(it) },
                                onChangeLanguage = { mainViewModel.setLanguage(it) },
                                onToggleBlockUser = { uid, current -> mainViewModel.toggleBlockUser(uid, current) },
                                accountVisibility = ContentVisibility.normalize(effectiveMyProfile.visibility),
                                onAccountVisibilityChange = { mainViewModel.setAccountVisibility(it) },
                                onToggleUniverseLiteMode = { mainViewModel.setUniverseLiteMode(it) },
                                onToggleHideLockscreen = { mainViewModel.setHideLockscreenPreview(it) },
                                onToggleHideOnline = { mainViewModel.setHideOnlineStatus(it) },
                                onLogout = {
                                    val credManager = CredentialManager.create(context)
                                    val logoutUid = currentUserId
                                    signOut(
                                        credentialManager = credManager,
                                        scope = scope,
                                        onBeforeFirebaseSignOut = {
                                            TjRealtimeNotificationService.stop(appContext)
                                            TjNotificationHelper.clearSessionNotificationState(appContext)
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

        // Shared content/user report dialog (every menu's Report row).
        val reportRepository = remember(currentUserId) {
            com.torjanan.tjchatt.data.repository.ReportRepository(
                FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
            )
        }
        com.torjanan.tjchatt.ui.components.ReportHost(reportRepository)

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
                onOpenAi = {
                    showCreateHubSheet = false
                    navController.navigate(TjRoutes.AI) { launchSingleTop = true }
                },
                onGoLive = {
                    showCreateHubSheet = false
                    navController.navigate(TjRoutes.GO_LIVE) { launchSingleTop = true }
                },
                onWatchLive = {
                    showCreateHubSheet = false
                    navController.navigate(TjRoutes.LIVE_FEED) {
                        popUpTo(TjRoutes.FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                activeLiveCount = activeLiveStreams.size,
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
    onOpenAi: () -> Unit,
    onGoLive: () -> Unit,
    onWatchLive: () -> Unit = {},
    activeLiveCount: Int = 0
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) TjSceneF52E1D24 else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceLg)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            Text(
                text = "Create in TJ Universe",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Go LIVE, share HD stories, posts, reels, videos, or chat with TJ AI",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))

            CreateHubActionTile(
                title = "Go LIVE Broadcast",
                subtitle = "Start a TikTok-style live stream with filters, gifts & co-hosts",
                icon = Icons.Filled.WifiTethering,
                accentColor = LiveCrimson,
                testTag = "create_hub_go_live",
                onClick = onGoLive
            )
            CreateHubActionTile(
                title = if (activeLiveCount > 0) "Watch LIVE ($activeLiveCount)" else "Watch LIVE",
                subtitle = "Live streams dekho, gift bhejo",
                icon = Icons.Filled.Sensors,
                accentColor = LiveCrimson,
                testTag = "create_hub_watch_live",
                onClick = onWatchLive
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
                icon = Icons.Filled.SmartDisplay,
                accentColor = CosmicPink,
                testTag = "create_hub_reel",
                onClick = onCreateReel
            )
            CreateHubActionTile(
                title = "TJ AI",
                subtitle = "Ek hi chat — image, document, voice sab yahin",
                icon = Icons.Filled.AutoAwesome,
                accentColor = RoyalPurple,
                testTag = "create_hub_ai",
                onClick = onOpenAi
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
        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.22f)
        ),
        border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceSm, vertical = TjPremiumTokens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                    )
                }
            }
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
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
    // Har option hamesha apne rang mein (grey nahi): select ho to
    // rang gehra + pill, na ho to bhi rang saaf nazar aye.
    val activeTint by animateColorAsState(
        targetValue = tab.activeColor,
        label = "dock_tint_${tab.route}"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    tab.activeColor.copy(alpha = 0.34f),
                                    tab.activeColor.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .border(1.2.dp, tab.activeColor.copy(alpha = 0.75f), RoundedCornerShape(TjPremiumTokens.RadiusLg))
                } else {
                    Modifier.background(tab.activeColor.copy(alpha = 0.12f))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = TjPremiumTokens.SpaceXs, vertical = TjPremiumTokens.SpaceXs)
            .testTag(tab.testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (selected) 30.dp else 27.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(tab.activeColor.copy(alpha = if (selected) 0.45f else 0.26f), tab.activeColor.copy(alpha = if (selected) 0.25f else 0.14f))))
                .border(
                    1.dp,
                    tab.activeColor.copy(alpha = if (selected) 0.85f else 0.45f),
                    CircleShape
                )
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
        }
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
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(TjPremiumTokens.IconMd))
        }
    } else {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(TjPremiumTokens.IconMd))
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

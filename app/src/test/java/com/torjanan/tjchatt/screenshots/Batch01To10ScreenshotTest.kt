package com.torjanan.tjchatt.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.ui.components.PearlPostCard
import com.torjanan.tjchatt.ui.screens.AuthScreen
import com.torjanan.tjchatt.ui.screens.CreateStoryDialog
import com.torjanan.tjchatt.ui.screens.HomeFeedScreen
import com.torjanan.tjchatt.ui.screens.SplashScreen
import com.torjanan.tjchatt.ui.screens.StoryViewerDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = ScreenshotTestSupport.PHONE_QUALIFIERS)
class Batch01To10ScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun s01_splash_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "01_splash_phone", advanceMs = 1200L) {
            SplashScreen()
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s01_splash_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "01_splash_narrow_largefont",
            fontScale = 1.3f,
            advanceMs = 1200L
        ) {
            SplashScreen()
        }
    }

    @Test
    fun s02_auth_welcome_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "02_auth_welcome_phone") {
            AuthScreen(onAuthSuccess = {})
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s02_auth_welcome_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "02_auth_welcome_narrow_largefont",
            fontScale = 1.3f
        ) {
            AuthScreen(onAuthSuccess = {})
        }
    }

    // Screens #3 (Create profile), #4 (Forgot password), #5 (Email verification)
    // do not have standalone composables in this Studio-local Google-only AuthScreen build.
    // Documented in docs/86-screens-screenshot-map.md (no fake screens invented).

    @Composable
    private fun FakeHomeFeed() {
        HomeFeedScreen(
            currentUserId = ScreenshotFixtures.MY_UID,
            isOffline = false,
            myProfile = ScreenshotFixtures.myProfile,
            profiles = ScreenshotFixtures.profiles,
            acceptedFriendIds = setOf(ScreenshotFixtures.friendAlice.userId),
            conversations = ScreenshotFixtures.conversations,
            postsState = UiState.Success(ScreenshotFixtures.posts),
            likedPostIds = ScreenshotFixtures.likedPosts,
            storiesState = UiState.Success(ScreenshotFixtures.stories),
            commentsState = UiState.Success(ScreenshotFixtures.postComments),
            videosState = UiState.Success(listOf(ScreenshotFixtures.sampleVideo)),
            likedVideoIds = emptyMap(),
            videoCommentsState = UiState.Success(ScreenshotFixtures.videoComments),
            videoUploadState = VideoUploadState.Idle,
            onRefreshFeed = {},
            onOpenFriends = {},
            onOpenSearch = {},
            onCreatePost = { _, _, _, _, _, _ -> },
            onToggleLike = { _, _, _ -> },
            onOpenComments = {},
            onCloseComments = {},
            onAddComment = { _, _, _ -> },
            onShareExternal = {},
            onShareToChat = { _, _ -> },
            onDeletePost = {},
            onUploadVideo = { _, _, _, _, _, _, _, _ -> },
            onCancelVideoUpload = {},
            onResetVideoUploadState = {},
            onToggleVideoLike = { _, _, _ -> },
            onOpenVideoComments = {},
            onCloseVideoComments = {},
            onAddVideoComment = { _, _, _ -> },
            onDeleteVideoComment = { _, _ -> },
            onShareVideoExternal = {},
            onShareVideoToChat = { _, _ -> },
            onDeleteVideo = {},
            onBlockUser = {},
            onAuthorClick = {},
            onCreateStory = { _, _, _, _, _, _, _ -> },
            onMarkStoryViewed = {},
            activeLiveStreams = listOf(ScreenshotFixtures.sampleLiveStream)
        )
    }

    @Test
    fun s06_07_home_feed_and_stories_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "06_home_feed_phone") {
            FakeHomeFeed()
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s06_07_home_feed_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "06_home_feed_narrow_largefont",
            fontScale = 1.3f
        ) {
            FakeHomeFeed()
        }
    }

    @Test
    fun s08_story_viewer_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "08_story_viewer_phone",
            preferDialogRoot = true
        ) {
            StoryViewerDialog(
                story = ScreenshotFixtures.story1,
                isOwner = false,
                onDelete = {},
                onDismiss = {}
            )
        }
    }

    @Test
    fun s09_story_create_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "09_story_create_phone",
            preferDialogRoot = true
        ) {
            CreateStoryDialog(
                defaultVisibility = ContentVisibility.PUBLIC,
                uploadState = VideoUploadState.Idle,
                onDismiss = {},
                onCancelUpload = {},
                onResetUploadState = {},
                onPublishTextOrPhoto = { _, _, _, _, _, _, _ -> },
                onPublishVideo = { _, _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    fun s10_post_card_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "10_post_card_phone") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                PearlPostCard(
                    post = ScreenshotFixtures.samplePost,
                    isFeatured = true,
                    isLiked = true,
                    currentReaction = HeartReaction.RED,
                    onReact = {},
                    isOwnPost = false,
                    authorProfile = ScreenshotFixtures.friendAlice,
                    likedPreviewProfiles = listOf(ScreenshotFixtures.myProfile, ScreenshotFixtures.friendBilal),
                    onCommentClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onAuthorClick = {},
                    onSaveClick = {}
                )
            }
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s10_post_card_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "10_post_card_narrow_largefont",
            fontScale = 1.3f
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                PearlPostCard(
                    post = ScreenshotFixtures.samplePost,
                    isFeatured = true,
                    isLiked = true,
                    currentReaction = HeartReaction.RED,
                    onReact = {},
                    isOwnPost = false,
                    authorProfile = ScreenshotFixtures.friendAlice,
                    likedPreviewProfiles = listOf(ScreenshotFixtures.myProfile, ScreenshotFixtures.friendBilal),
                    onCommentClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onAuthorClick = {},
                    onSaveClick = {}
                )
            }
        }
    }
}

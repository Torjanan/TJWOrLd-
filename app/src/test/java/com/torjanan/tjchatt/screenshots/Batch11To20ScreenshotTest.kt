package com.torjanan.tjchatt.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.UiState
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.ui.components.FullScreenPhotoDialog
import com.torjanan.tjchatt.ui.components.SharePostDialog
import com.torjanan.tjchatt.ui.screens.CreatePostDialog
import com.torjanan.tjchatt.ui.screens.FullScreenVideoPlayerDialog
import com.torjanan.tjchatt.ui.screens.PostCommentsBottomSheet
import com.torjanan.tjchatt.ui.screens.ReelsScreen
import com.torjanan.tjchatt.ui.screens.ShareVideoDialog
import com.torjanan.tjchatt.ui.screens.UploadVideoDialog
import com.torjanan.tjchatt.ui.screens.VideoCommentsBottomSheet
import com.torjanan.tjchatt.ui.screens.VideoFeedCard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = ScreenshotTestSupport.PHONE_QUALIFIERS)
class Batch11To20ScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun deterministicSampleBitmap(): androidx.compose.ui.graphics.ImageBitmap {
        val bmp = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 640f, 480f,
                intArrayOf(0xFF0F766E.toInt(), 0xFFD99A6C.toInt(), 0xFF6B21A8.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 640f, 480f, paint)
        val textPaint = Paint().apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 42f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("TJ CHATT Photo", 320f, 250f, textPaint)
        return bmp.asImageBitmap()
    }

    @Test
    fun s11_post_comments_sheet_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "11_post_comments_sheet_phone",
            preferDialogRoot = true
        ) {
            PostCommentsBottomSheet(
                post = ScreenshotFixtures.samplePost,
                commentsState = UiState.Success(ScreenshotFixtures.postComments),
                profileById = ScreenshotFixtures.profileById,
                onDismiss = {},
                onAddComment = { _, _ -> },
                onAuthorClick = {},
                currentUserId = ScreenshotFixtures.MY_UID
            )
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s11_post_comments_sheet_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "11_post_comments_sheet_narrow_largefont",
            fontScale = 1.3f,
            preferDialogRoot = true
        ) {
            PostCommentsBottomSheet(
                post = ScreenshotFixtures.samplePost,
                commentsState = UiState.Success(ScreenshotFixtures.postComments),
                profileById = ScreenshotFixtures.profileById,
                onDismiss = {},
                onAddComment = { _, _ -> },
                onAuthorClick = {},
                currentUserId = ScreenshotFixtures.MY_UID
            )
        }
    }

    @Test
    fun s12_share_post_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "12_share_post_phone",
            preferDialogRoot = true
        ) {
            SharePostDialog(
                post = ScreenshotFixtures.samplePost,
                currentUserId = ScreenshotFixtures.MY_UID,
                conversations = ScreenshotFixtures.conversations,
                profiles = ScreenshotFixtures.profiles,
                onDismiss = {},
                onShareToChat = {},
                onExternalShareDone = {},
                launchExternalShare = { _, _ -> }
            )
        }
    }

    @Test
    fun s13_create_post_editor_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "13_create_post_editor_phone",
            preferDialogRoot = true
        ) {
            CreatePostDialog(
                defaultVisibility = ContentVisibility.PUBLIC,
                onDismiss = {},
                onPublish = { _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s13_create_post_editor_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "13_create_post_editor_narrow_largefont",
            fontScale = 1.3f,
            preferDialogRoot = true
        ) {
            CreatePostDialog(
                defaultVisibility = ContentVisibility.PUBLIC,
                onDismiss = {},
                onPublish = { _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    fun s14_upload_video_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "14_upload_video_phone",
            preferDialogRoot = true
        ) {
            UploadVideoDialog(
                uploadState = VideoUploadState.Idle,
                onDismiss = {},
                onCancelUpload = {},
                onResetUploadState = {},
                defaultVisibility = ContentVisibility.PUBLIC,
                onUpload = { _, _, _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s14_upload_video_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "14_upload_video_narrow_largefont",
            fontScale = 1.3f,
            preferDialogRoot = true
        ) {
            UploadVideoDialog(
                uploadState = VideoUploadState.Idle,
                onDismiss = {},
                onCancelUpload = {},
                onResetUploadState = {},
                defaultVisibility = ContentVisibility.PUBLIC,
                onUpload = { _, _, _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    fun s15_video_feed_card_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "15_video_feed_card_phone") {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                VideoFeedCard(
                    video = ScreenshotFixtures.sampleVideo,
                    isLiked = true,
                    currentReaction = HeartReaction.RED,
                    onReact = {},
                    isOwnVideo = false,
                    isActivePlayer = false,
                    authorProfile = ScreenshotFixtures.friendBilal,
                    onPlayInline = {},
                    onOpenFullScreen = {},
                    onCommentClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onAuthorClick = {},
                    isFavourite = true,
                    onFavouriteClick = {}
                )
            }
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s15_video_feed_card_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "15_video_feed_card_narrow_largefont",
            fontScale = 1.3f
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                VideoFeedCard(
                    video = ScreenshotFixtures.sampleVideo,
                    isLiked = true,
                    currentReaction = HeartReaction.RED,
                    onReact = {},
                    isOwnVideo = false,
                    isActivePlayer = false,
                    authorProfile = ScreenshotFixtures.friendBilal,
                    onPlayInline = {},
                    onOpenFullScreen = {},
                    onCommentClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onAuthorClick = {},
                    isFavourite = true,
                    onFavouriteClick = {}
                )
            }
        }
    }

    @Test
    fun s16_video_comments_sheet_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "16_video_comments_sheet_phone",
            preferDialogRoot = true
        ) {
            VideoCommentsBottomSheet(
                video = ScreenshotFixtures.sampleVideo,
                currentUserId = ScreenshotFixtures.MY_UID,
                commentsState = UiState.Success(ScreenshotFixtures.videoComments),
                profileById = ScreenshotFixtures.profileById,
                onDismiss = {},
                onAddComment = { _, _ -> },
                onDeleteComment = {},
                onAuthorClick = {}
            )
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s16_video_comments_sheet_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "16_video_comments_sheet_narrow_largefont",
            fontScale = 1.3f,
            preferDialogRoot = true
        ) {
            VideoCommentsBottomSheet(
                video = ScreenshotFixtures.sampleVideo,
                currentUserId = ScreenshotFixtures.MY_UID,
                commentsState = UiState.Success(ScreenshotFixtures.videoComments),
                profileById = ScreenshotFixtures.profileById,
                onDismiss = {},
                onAddComment = { _, _ -> },
                onDeleteComment = {},
                onAuthorClick = {}
            )
        }
    }

    @Test
    fun s17_share_video_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "17_share_video_phone",
            preferDialogRoot = true
        ) {
            ShareVideoDialog(
                video = ScreenshotFixtures.sampleVideo,
                currentUserId = ScreenshotFixtures.MY_UID,
                conversations = ScreenshotFixtures.conversations,
                profiles = ScreenshotFixtures.profiles,
                onDismiss = {},
                onShareToChat = {},
                onExternalShareDone = {},
                launchExternalShare = { _, _ -> }
            )
        }
    }

    @Test
    fun s18_fullscreen_video_player_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "18_fullscreen_video_player_phone",
            preferDialogRoot = true
        ) {
            FullScreenVideoPlayerDialog(
                video = ScreenshotFixtures.sampleVideo.copy(videoUrl = ""),
                authorProfile = ScreenshotFixtures.friendBilal,
                isLiked = true,
                isOwnVideo = false,
                currentReaction = HeartReaction.RED,
                onReact = {},
                onDismiss = {},
                onCommentClick = {},
                onShareClick = {},
                onAuthorClick = {}
            )
        }
    }

    @Test
    fun s19_fullscreen_photo_viewer_phone() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "19_fullscreen_photo_viewer_phone",
            preferDialogRoot = true
        ) {
            FullScreenPhotoDialog(
                bitmap = deterministicSampleBitmap(),
                title = "Photo by Ayesha Siddiqui",
                onDismiss = {},
                canDownload = true
            )
        }
    }

    @Test
    fun s20_reels_phone() {
        ScreenshotTestSupport.captureScreen(composeRule, "20_reels_phone") {
            ReelsScreen(
                currentUserId = ScreenshotFixtures.MY_UID,
                profiles = ScreenshotFixtures.profiles,
                conversations = ScreenshotFixtures.conversations,
                reelsState = UiState.Success(listOf(ScreenshotFixtures.sampleReel.copy(videoUrl = ""))),
                likedReelIds = mapOf(ScreenshotFixtures.sampleReel.id to HeartReaction.RED),
                reelCommentsState = UiState.Success(emptyList()),
                reelUploadState = VideoUploadState.Idle,
                onBack = {},
                onUploadReel = { _, _, _, _, _, _, _, _, _ -> },
                onCancelReelUpload = {},
                onResetReelUploadState = {},
                onToggleReelLike = { _, _, _ -> },
                onOpenReelComments = {},
                onCloseReelComments = {},
                onAddReelComment = { _, _, _ -> },
                onDeleteReelComment = { _, _ -> },
                onShareReelExternal = {},
                onShareReelToChat = { _, _ -> },
                onDeleteReel = {},
                onBlockUser = {},
                onAuthorClick = {},
                favouriteIds = setOf(ScreenshotFixtures.sampleReel.id),
                onToggleFavourite = {}
            )
        }
    }

    @Test
    @Config(qualifiers = ScreenshotTestSupport.NARROW_QUALIFIERS)
    fun s20_reels_narrow_largefont() {
        ScreenshotTestSupport.captureScreen(
            composeRule,
            "20_reels_narrow_largefont",
            fontScale = 1.3f
        ) {
            ReelsScreen(
                currentUserId = ScreenshotFixtures.MY_UID,
                profiles = ScreenshotFixtures.profiles,
                conversations = ScreenshotFixtures.conversations,
                reelsState = UiState.Success(listOf(ScreenshotFixtures.sampleReel.copy(videoUrl = ""))),
                likedReelIds = mapOf(ScreenshotFixtures.sampleReel.id to HeartReaction.RED),
                reelCommentsState = UiState.Success(emptyList()),
                reelUploadState = VideoUploadState.Idle,
                onBack = {},
                onUploadReel = { _, _, _, _, _, _, _, _, _ -> },
                onCancelReelUpload = {},
                onResetReelUploadState = {},
                onToggleReelLike = { _, _, _ -> },
                onOpenReelComments = {},
                onCloseReelComments = {},
                onAddReelComment = { _, _, _ -> },
                onDeleteReelComment = { _, _ -> },
                onShareReelExternal = {},
                onShareReelToChat = { _, _ -> },
                onDeleteReel = {},
                onBlockUser = {},
                onAuthorClick = {},
                favouriteIds = setOf(ScreenshotFixtures.sampleReel.id),
                onToggleFavourite = {}
            )
        }
    }
}

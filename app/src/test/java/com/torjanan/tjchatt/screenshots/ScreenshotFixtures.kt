package com.torjanan.tjchatt.screenshots

import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.CallSession
import com.torjanan.tjchatt.data.model.ChatMessage
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.model.Friendship
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.LiveComment
import com.torjanan.tjchatt.data.model.LiveGuestRequest
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.LiveViewer
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PostComment
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.model.ReelItem
import com.torjanan.tjchatt.data.model.Story
import com.torjanan.tjchatt.data.model.VideoComment
import com.torjanan.tjchatt.data.model.VideoPost
import java.util.Date

/**
 * 100% deterministic fake fixtures for screenshot testing.
 * Fixed epoch timestamps, no network, no Firebase, no randomness.
 */
object ScreenshotFixtures {
    const val FIXED_EPOCH_MS = 1_767_360_000_000L // 2026-01-02T13:20:00Z
    val FIXED_TS = Timestamp(Date(FIXED_EPOCH_MS))
    val EARLIER_TS = Timestamp(Date(FIXED_EPOCH_MS - 3_600_000L))
    val OLDER_TS = Timestamp(Date(FIXED_EPOCH_MS - 86_400_000L))

    const val MY_UID = "user_abdul_01"

    val myProfile = PublicProfile(
        id = MY_UID,
        userId = MY_UID,
        displayName = "Abdul Rehman",
        handle = "@abdulrehman",
        handleLower = "@abdulrehman",
        nameLower = "abdul rehman",
        bio = "Creator of TJ CHATT • Connecting friends across Pakistan & beyond",
        visibility = ContentVisibility.PUBLIC,
        verifiedBadge = true,
        onlineStatus = "online",
        friendsCount = 42L,
        createdAt = OLDER_TS,
        updatedAt = FIXED_TS
    )

    val friendAlice = PublicProfile(
        id = "user_ayesha_02",
        userId = "user_ayesha_02",
        displayName = "Ayesha Siddiqui",
        handle = "@ayesha_studio",
        handleLower = "@ayesha_studio",
        nameLower = "ayesha siddiqui",
        bio = "Digital artist & chai lover in Lahore",
        visibility = ContentVisibility.PUBLIC,
        verifiedBadge = true,
        onlineStatus = "online",
        friendsCount = 128L,
        createdAt = OLDER_TS,
        updatedAt = FIXED_TS
    )

    val friendBilal = PublicProfile(
        id = "user_bilal_03",
        userId = "user_bilal_03",
        displayName = "Bilal Ahmed Khan",
        handle = "@bilal_travels",
        handleLower = "@bilal_travels",
        nameLower = "bilal ahmed khan",
        bio = "Northern Pakistan photography & mountain vlogs",
        visibility = ContentVisibility.FRIENDS,
        verifiedBadge = false,
        onlineStatus = "offline",
        friendsCount = 87L,
        createdAt = OLDER_TS,
        updatedAt = EARLIER_TS
    )

    val friendZainab = PublicProfile(
        id = "user_zainab_04",
        userId = "user_zainab_04",
        displayName = "Zainab Noor",
        handle = "@zainabnoor",
        handleLower = "@zainabnoor",
        nameLower = "zainab noor",
        bio = "Singing, cooking & late night LIVE chats",
        visibility = ContentVisibility.PRIVATE,
        verifiedBadge = false,
        onlineStatus = "online",
        friendsCount = 64L,
        createdAt = OLDER_TS,
        updatedAt = FIXED_TS
    )

    val profiles = listOf(myProfile, friendAlice, friendBilal, friendZainab)
    val profileById = profiles.associateBy { it.userId }

    val story1 = Story(
        id = "story_1",
        authorId = friendAlice.userId,
        authorName = friendAlice.displayName,
        caption = "Morning sunlight over Badshahi Mosque & warm cardamom chai!",
        backgroundHex = "#0F766E",
        visibility = ContentVisibility.PUBLIC,
        viewersCount = 24L,
        createdAt = EARLIER_TS
    )

    val story2 = Story(
        id = "story_2",
        authorId = friendBilal.userId,
        authorName = friendBilal.displayName,
        caption = "Hunza valley view today",
        backgroundHex = "#2456C8",
        visibility = ContentVisibility.PUBLIC,
        viewersCount = 18L,
        createdAt = EARLIER_TS
    )

    val story3 = Story(
        id = "story_3",
        authorId = MY_UID,
        authorName = myProfile.displayName,
        caption = "New TJ CHATT Pearl Glass update is live!",
        backgroundHex = "#BE3E2B",
        visibility = ContentVisibility.PUBLIC,
        viewersCount = 52L,
        createdAt = FIXED_TS
    )

    val stories = listOf(story3, story1, story2)

    val samplePost = Post(
        id = "post_1",
        authorId = friendAlice.userId,
        authorName = friendAlice.displayName,
        authorHandle = friendAlice.handle,
        content = "Assalam-o-Alaikum everyone! Testing the fresh Pearl Glass & Aqua Mint design on TJ CHATT. #TJCHATT #Community #PearlDesign",
        visibility = ContentVisibility.PUBLIC,
        allowShare = true,
        likesCount = 148L,
        reactionCounts = mapOf("red" to 112L, "yellow" to 36L),
        commentsCount = 19L,
        sharesCount = 7L,
        createdAt = EARLIER_TS,
        updatedAt = EARLIER_TS
    )

    val samplePostOwn = Post(
        id = "post_2",
        authorId = MY_UID,
        authorName = myProfile.displayName,
        authorHandle = myProfile.handle,
        content = "Welcome to the updated Home feed with crisp crystal orb buttons and open readable cards.",
        visibility = ContentVisibility.FRIENDS,
        allowShare = true,
        likesCount = 86L,
        reactionCounts = mapOf("red" to 70L, "bandaged" to 16L),
        commentsCount = 12L,
        sharesCount = 4L,
        createdAt = FIXED_TS,
        updatedAt = FIXED_TS
    )

    val posts = listOf(samplePost, samplePostOwn)

    val postComments = listOf(
        PostComment(
            id = "pc_1",
            postId = samplePost.id,
            authorId = friendBilal.userId,
            authorName = friendBilal.displayName,
            authorHandle = friendBilal.handle,
            text = "Mashallah this Pearl Glass look is super clean and readable!",
            createdAt = FIXED_TS
        ),
        PostComment(
            id = "pc_2",
            postId = samplePost.id,
            authorId = MY_UID,
            authorName = myProfile.displayName,
            authorHandle = myProfile.handle,
            text = "Shukriya! Every button is a crisp orb now.",
            createdAt = FIXED_TS
        )
    )

    val sampleVideo = VideoPost(
        id = "video_1",
        authorId = friendBilal.userId,
        authorName = friendBilal.displayName,
        authorHandle = friendBilal.handle,
        caption = "Evening drive through Margalla Hills, Islamabad",
        description = "Sunset golden light over the hills recorded in full HD.",
        fileSizeBytes = 14_200_000L,
        durationMs = 48_000L,
        visibility = ContentVisibility.PUBLIC,
        allowShare = true,
        likesCount = 92L,
        reactionCounts = mapOf("red" to 80L, "yellow" to 12L),
        commentsCount = 14L,
        sharesCount = 6L,
        createdAt = EARLIER_TS
    )

    val videoComments = listOf(
        VideoComment(
            id = "vc_1",
            videoId = sampleVideo.id,
            authorId = friendAlice.userId,
            authorName = friendAlice.displayName,
            authorHandle = friendAlice.handle,
            text = "What a peaceful sunset view!",
            createdAt = FIXED_TS
        )
    )

    val sampleReel = ReelItem(
        id = "reel_1",
        authorId = friendZainab.userId,
        authorName = friendZainab.displayName,
        authorHandle = friendZainab.handle,
        caption = "Late night acoustic session • Drop your favourite song below!",
        musicTitle = "Original Sound — Zainab Noor",
        fileSizeBytes = 8_500_000L,
        durationMs = 24_000L,
        visibility = ContentVisibility.PUBLIC,
        allowShare = true,
        likesCount = 1240L,
        reactionCounts = mapOf("red" to 980L, "yellow" to 260L),
        commentsCount = 86L,
        sharesCount = 41L,
        createdAt = EARLIER_TS
    )

    val sampleDirectConv = Conversation(
        id = "conv_direct_1",
        title = friendAlice.displayName,
        groupChat = false,
        participantUids = listOf(MY_UID, friendAlice.userId),
        createdBy = MY_UID,
        lastMessageText = "Assalam-o-Alaikum! New design ready ho gaya?",
        lastMessageSenderId = friendAlice.userId,
        lastMessageAt = FIXED_TS,
        updatedAt = FIXED_TS
    )

    val sampleGroupConv = Conversation(
        id = "conv_group_1",
        title = "TJ Creators Official Group",
        groupChat = true,
        participantUids = listOf(MY_UID, friendAlice.userId, friendBilal.userId, friendZainab.userId),
        createdBy = MY_UID,
        lastMessageText = "Bilal: Evening LIVE at 8pm today!",
        lastMessageSenderId = friendBilal.userId,
        lastMessageAt = EARLIER_TS,
        updatedAt = EARLIER_TS
    )

    val savedMessagesConv = Conversation(
        id = "conv_saved_$MY_UID",
        title = "Saved Messages",
        groupChat = false,
        participantUids = listOf(MY_UID),
        createdBy = MY_UID,
        lastMessageText = "Checklist: verify all 86 screens",
        lastMessageSenderId = MY_UID,
        lastMessageAt = OLDER_TS,
        updatedAt = OLDER_TS
    )

    val conversations = listOf(sampleDirectConv, sampleGroupConv)

    val sampleMessages = listOf(
        ChatMessage(
            id = "msg_1",
            conversationId = sampleDirectConv.id,
            senderId = friendAlice.userId,
            senderName = friendAlice.displayName,
            text = "Assalam-o-Alaikum Abdul! The Pearl Lavender chat bubbles look gorgeous.",
            participantUids = listOf(MY_UID, friendAlice.userId),
            seenBy = listOf(MY_UID, friendAlice.userId),
            reactions = mapOf(MY_UID to "❤️"),
            createdAt = EARLIER_TS
        ),
        ChatMessage(
            id = "msg_2",
            conversationId = sampleDirectConv.id,
            senderId = MY_UID,
            senderName = myProfile.displayName,
            text = "Wa Alaikum Assalam! Checking every label on narrow phones now.",
            participantUids = listOf(MY_UID, friendAlice.userId),
            seenBy = listOf(MY_UID, friendAlice.userId),
            createdAt = FIXED_TS
        )
    )

    val sampleFriendshipAccepted = Friendship(
        id = "fr_1",
        participantUids = listOf(MY_UID, friendAlice.userId),
        requesterId = MY_UID,
        requesterName = myProfile.displayName,
        requesterHandle = myProfile.handle,
        recipientId = friendAlice.userId,
        recipientName = friendAlice.displayName,
        recipientHandle = friendAlice.handle,
        status = "accepted",
        createdAt = OLDER_TS
    )

    val sampleFriendshipPending = Friendship(
        id = "fr_2",
        participantUids = listOf(MY_UID, friendBilal.userId),
        requesterId = friendBilal.userId,
        requesterName = friendBilal.displayName,
        requesterHandle = friendBilal.handle,
        recipientId = MY_UID,
        recipientName = myProfile.displayName,
        recipientHandle = myProfile.handle,
        status = "pending",
        createdAt = EARLIER_TS
    )

    val sampleNotifications = listOf(
        AppNotification(
            id = "notif_1",
            recipientId = MY_UID,
            senderId = friendAlice.userId,
            senderName = friendAlice.displayName,
            type = "like",
            title = "New reaction",
            body = "${friendAlice.displayName} reacted with a pink flower on your post.",
            targetId = samplePostOwn.id,
            read = false,
            createdAt = FIXED_TS
        ),
        AppNotification(
            id = "notif_2",
            recipientId = MY_UID,
            senderId = friendBilal.userId,
            senderName = friendBilal.displayName,
            type = "friend_request",
            title = "Friend request",
            body = "${friendBilal.displayName} sent you a friend request.",
            targetId = friendBilal.userId,
            read = false,
            createdAt = EARLIER_TS
        )
    )

    val sampleLiveStream = LiveStream(
        id = "live_1",
        hostId = friendZainab.userId,
        hostName = friendZainab.displayName,
        hostHandle = friendZainab.handle,
        title = "Late Night Chai & Q&A with Friends",
        category = "Chat",
        viewerCount = 342L,
        peakViewerCount = 510L,
        likesCount = 2480L,
        giftsCount = 38L,
        giftsCoins = 1240L,
        status = "live",
        visibility = ContentVisibility.PUBLIC,
        createdAt = EARLIER_TS,
        updatedAt = FIXED_TS,
        hostHeartbeatAt = FIXED_TS
    )

    val sampleLiveStreamEnded = sampleLiveStream.copy(
        id = "live_ended_1",
        hostId = MY_UID,
        hostName = myProfile.displayName,
        hostHandle = myProfile.handle,
        status = "ended",
        endedAt = FIXED_TS
    )

    val liveComments = listOf(
        LiveComment(
            id = "lc_1",
            streamId = sampleLiveStream.id,
            authorId = friendAlice.userId,
            authorName = friendAlice.displayName,
            authorHandle = friendAlice.handle,
            text = "Assalam-o-Alaikum everyone in the room!",
            createdAt = FIXED_TS
        ),
        LiveComment(
            id = "lc_2",
            streamId = sampleLiveStream.id,
            authorId = friendBilal.userId,
            authorName = friendBilal.displayName,
            authorHandle = friendBilal.handle,
            text = "Sent a Gulab gift!",
            commentType = "gift",
            giftId = "gulab",
            giftName = "Gulab",
            giftCoins = 1,
            createdAt = FIXED_TS
        )
    )

    val liveViewers = listOf(
        LiveViewer(
            id = "lv_1",
            streamId = sampleLiveStream.id,
            userId = friendAlice.userId,
            displayName = friendAlice.displayName,
            handle = friendAlice.handle
        ),
        LiveViewer(
            id = "lv_2",
            streamId = sampleLiveStream.id,
            userId = friendBilal.userId,
            displayName = friendBilal.displayName,
            handle = friendBilal.handle
        )
    )

    val liveGuestRequests = listOf(
        LiveGuestRequest(
            id = "lgr_1",
            streamId = sampleLiveStream.id,
            hostId = MY_UID,
            requesterId = friendAlice.userId,
            requesterName = friendAlice.displayName,
            requesterHandle = friendAlice.handle,
            status = "pending"
        )
    )

    val sampleVoiceCall = CallSession(
        id = "call_voice_1",
        callerId = friendAlice.userId,
        callerName = friendAlice.displayName,
        calleeId = MY_UID,
        calleeName = myProfile.displayName,
        participantUids = listOf(friendAlice.userId, MY_UID),
        callType = "voice",
        status = "accepted",
        createdAt = EARLIER_TS,
        updatedAt = FIXED_TS
    )

    val sampleVideoCall = sampleVoiceCall.copy(
        id = "call_video_1",
        callType = "video"
    )

    val likedPosts = mapOf(samplePost.id to HeartReaction.RED)
}

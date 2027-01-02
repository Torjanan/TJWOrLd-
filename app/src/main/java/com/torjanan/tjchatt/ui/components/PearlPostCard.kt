package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.torjanan.tjchatt.core.ImageSourceKind
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.core.TjDownloadKind
import com.torjanan.tjchatt.data.model.HeartReaction
import com.torjanan.tjchatt.data.model.Post
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.ReportTarget
import com.torjanan.tjchatt.data.repository.TjPush
import com.torjanan.tjchatt.ui.theme.AquaLinkTeal
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.CoralHeartWarm
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.OutfitFontFamily
import com.torjanan.tjchatt.ui.theme.PearlGlassBlushTint
import com.torjanan.tjchatt.ui.theme.PearlGlassFill
import com.torjanan.tjchatt.ui.theme.PearlGlassMintTint
import com.torjanan.tjchatt.ui.theme.PlusJakartaFontFamily
import com.torjanan.tjchatt.ui.theme.RoyalGold
import com.torjanan.tjchatt.ui.theme.RoyalGoldDeep
import com.torjanan.tjchatt.ui.theme.RoyalGoldLight
import com.torjanan.tjchatt.ui.theme.RoyalNavyDeep
import com.torjanan.tjchatt.ui.theme.RoyalNavyMuted
import com.torjanan.tjchatt.ui.theme.VerifiedBlue
import com.torjanan.tjchatt.ui.theme.isDark
import java.util.Locale

/**
 * Glass-effect Home Screen post card matching the TJ CHATT pearl glass reference:
 * translucent pearl/aqua-mint/blush frosted panel, metallic Royal Gold border,
 * white inner bevel, verified author header, formatted heading + hashtags,
 * rounded photo, coral heart / navy comment / navy share / gold bookmark, and
 * overlapping liked-by summary row using real data only.
 */
@Composable
fun PearlPostCard(
    post: Post,
    isFeatured: Boolean,
    isLiked: Boolean,
    currentReaction: HeartReaction?,
    onReact: (HeartReaction?) -> Unit,
    isOwnPost: Boolean,
    authorProfile: PublicProfile?,
    likedPreviewProfiles: List<PublicProfile> = emptyList(),
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onBlockAuthorClick: (() -> Unit)? = null,
    isSaved: Boolean = false,
    onSaveClick: (() -> Unit)? = null,
    isAuthorLive: Boolean = false,
    onLiveBadgeClick: (() -> Unit)? = null,
    canDownloadMedia: Boolean = true,
    onChangePrivacy: ((String, String, String, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val downloadMedia = rememberTjMediaDownloader()
    val isDark = MaterialTheme.colorScheme.isDark
    val canSharePost = post.allowShare || isOwnPost
    val hasDownloadablePhoto = canDownloadMedia && canSharePost &&
        (post.photoUrl.isNotBlank() || post.photoBase64.isNotBlank())

    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showFullScreenUrlPhoto by remember { mutableStateOf(false) }
    var showFullScreenBitmapPhoto by remember { mutableStateOf(false) }

    val photoBitmap = rememberBase64Bitmap(post.photoUrl, post.photoBase64)
    val photoSource = remember(post.photoUrl, post.photoBase64) {
        ImageUtils.resolveImageSource(post.photoUrl, post.photoBase64)
    }

    val resolvedName = authorProfile?.displayName?.ifBlank { post.authorName } ?: post.authorName
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { post.authorAvatarUrl } ?: post.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()
    val isOfficial = resolvedName.contains("TJ Official", ignoreCase = true) ||
        post.authorHandle.equals("@tjofficial", ignoreCase = true)

    val titleColor = if (isDark) Color(0xFFF6EFE6) else RoyalNavyDeep
    val subtitleColor = if (isDark) Color(0xFFCFC6B8) else RoyalNavyMuted
    val cardShape = RoundedCornerShape(26.dp)

    val cardBgBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                listOf(Color(0xD8272133), Color(0xCC212C33), Color(0xD82E202C))
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color(0xD4FDF9F3),
                    PearlGlassMintTint.copy(alpha = 0.72f),
                    PearlGlassFill,
                    PearlGlassBlushTint.copy(alpha = 0.65f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = cardShape,
                ambientColor = RoyalGold.copy(alpha = 0.22f),
                spotColor = Color(0xFF426265).copy(alpha = 0.16f)
            )
            .clip(cardShape)
            .background(cardBgBrush)
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.35f else 0.96f),
                        RoyalGoldLight.copy(alpha = 0.9f),
                        RoyalGold.copy(alpha = 0.72f),
                        Color.White.copy(alpha = if (isDark) 0.25f else 0.90f)
                    )
                ),
                shape = cardShape
            )
            .tjCardPressDepth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp)
        ) {
            // Author Header Row
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onAuthorClick() }
                        .padding(vertical = 2.dp)
                ) {
                    Box(modifier = Modifier.size(48.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(
                                        if (isAuthorLive) listOf(LiveCrimson, RoyalGoldLight)
                                        else listOf(RoyalGoldLight, RoyalGold, RoyalGoldDeep)
                                    ),
                                    shape = CircleShape
                                )
                                .padding(2.dp)
                                .background(Color.White, CircleShape)
                                .padding(1.5.dp)
                        ) {
                            UserAvatar(
                                displayName = resolvedName,
                                avatarUrl = resolvedAvatarUrl,
                                avatarBase64 = resolvedAvatarBase64,
                                size = 39.dp,
                                ringColors = listOf(Color.Transparent, Color.Transparent)
                            )
                        }
                        if (isOfficial) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(VerifiedBlue)
                                    .border(1.4.dp, Color.White, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Verified",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = resolvedName,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isOfficial) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(VerifiedBlue)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Verified account",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                            if (isAuthorLive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    onClick = { onLiveBadgeClick?.invoke() },
                                    shape = RoundedCornerShape(50),
                                    color = LiveCrimson,
                                    modifier = Modifier.testTag("post_author_live_badge_${post.authorId}")
                                ) {
                                    Text(
                                        text = "LIVE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val subtitle = if (isOfficial) {
                                "Official Community • ${formatRelativeTime(post.createdAt)}"
                            } else {
                                "${post.authorHandle.ifBlank { "@member" }} • ${formatRelativeTime(post.createdAt)}"
                            }
                            Text(
                                text = subtitle,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = when (post.visibility) {
                                    "friends" -> Icons.Outlined.People
                                    "private" -> Icons.Outlined.Lock
                                    else -> Icons.Filled.Public
                                },
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                // Overflow & optional Featured pill
                Column(horizontalAlignment = Alignment.End) {
                    if (isOwnPost || onBlockAuthorClick != null || onSaveClick != null || hasDownloadablePhoto) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = "Post options",
                                    tint = if (isDark) RoyalGoldLight else Color(0xFF6B5B53),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (hasDownloadablePhoto) {
                                    TjDownloadMenuItem(label = "Download Photo") {
                                        menuExpanded = false
                                        downloadMedia(
                                            TjDownloadRequest(
                                                url = post.photoUrl,
                                                base64 = post.photoBase64,
                                                kind = TjDownloadKind.IMAGE,
                                                suggestedName = "TJCHATT_${resolvedName}_photo",
                                                sourceCollection = "posts",
                                                sourceId = post.id,
                                                sourceOwnerId = post.authorId
                                            )
                                        )
                                    }
                                }
                                if (onSaveClick != null) {
                                    DropdownMenuItem(
                                        text = { Text(if (isSaved) "Remove Bookmark" else "Bookmark Post") },
                                        onClick = {
                                            menuExpanded = false
                                            onSaveClick()
                                        }
                                    )
                                }
                                if (isOwnPost && onChangePrivacy != null) {
                                    DropdownMenuItem(
                                        text = { Text("Privacy badlo") },
                                        onClick = {
                                            menuExpanded = false
                                            showPrivacyDialog = true
                                        }
                                    )
                                }
                                if (isOwnPost) {
                                    DropdownMenuItem(
                                        text = { Text("Delete Post") },
                                        onClick = {
                                            menuExpanded = false
                                            showDeleteConfirm = true
                                        }
                                    )
                                } else if (onBlockAuthorClick != null) {
                                    ReportMenuItem(
                                        target = ReportTarget(
                                            targetType = "post",
                                            targetId = post.id,
                                            reportedUserId = post.authorId,
                                            label = resolvedName
                                        )
                                    ) { menuExpanded = false }
                                    DropdownMenuItem(
                                        text = { Text("Block $resolvedName") },
                                        onClick = {
                                            menuExpanded = false
                                            showBlockConfirm = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (isFeatured) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0x664A3D2C) else Color(0xCCFCF4E8),
                            border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.50f)),
                            modifier = Modifier.offset(y = (-6).dp)
                        ) {
                            Text(
                                text = "Featured",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = if (isDark) RoyalGoldLight else Color(0xFF8B6B40),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Styled Post Text (first line bold heading when multi-line, Aqua Teal #hashtags)
            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = rememberFormattedPostText(
                        raw = post.content,
                        baseColor = titleColor,
                        hashtagColor = if (isDark) Color(0xFF6CE5DC) else AquaLinkTeal
                    ),
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 20.5.sp
                )
            }

            // Post Image
            if (photoSource.kind != ImageSourceKind.NONE) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            0.8.dp,
                            Color.White.copy(alpha = 0.65f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            if (photoSource.kind == ImageSourceKind.URL) {
                                showFullScreenUrlPhoto = true
                            } else if (photoBitmap != null) {
                                showFullScreenBitmapPhoto = true
                            }
                        }
                ) {
                    TjPhotoImage(
                        photoUrl = post.photoUrl,
                        photoBase64 = post.photoBase64,
                        contentDescription = "Post photo by $resolvedName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(236.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Engagement Row: Coral Heart, Navy Comment, Navy Paper-Plane Share, Gold Bookmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Heart / Reaction Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            val target = if (currentReaction != null || isLiked) null else HeartReaction.RED
                            onReact(target)
                            if (target != null && !isOwnPost) {
                                TjPush.notify(
                                    recipientUid = post.authorId,
                                    eventType = PushNotifyClient.EVENT_REACTION,
                                    preview = "${target.flowerEmoji} on your post"
                                )
                            }
                        }
                        .padding(end = 14.dp, start = 2.dp)
                        .testTag("pearl_post_like_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked || currentReaction != null) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = if (isLiked) "Unlike post" else "Like post",
                        tint = CoralHeartWarm,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.likesCount),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = titleColor
                    )
                }

                // Comment Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onCommentClick)
                        .padding(horizontal = 10.dp)
                        .testTag("pearl_post_comment_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment on post",
                        tint = titleColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactCount(post.commentsCount),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = titleColor
                    )
                }

                // Share Button (paper plane)
                if (canSharePost) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onShareClick)
                            .padding(horizontal = 10.dp)
                            .testTag("pearl_post_share_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = "Share post",
                            tint = titleColor,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(-24f)
                                .offset(y = (-1).dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatCompactCount(post.sharesCount),
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = titleColor
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bookmark Icon in Royal Gold
                if (onSaveClick != null) {
                    IconButton(
                        onClick = onSaveClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pearl_post_bookmark_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove bookmark" else "Bookmark post",
                            tint = RoyalGoldDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Liked-by summary row (renders only when real likes exist)
            if (post.likesCount > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 0.dp, bottom = 2.dp)
                ) {
                    val avatars = likedPreviewProfiles.take(3)
                    if (avatars.isNotEmpty()) {
                        Box(modifier = Modifier.width((20 + (avatars.size - 1) * 14).dp).height(24.dp)) {
                            avatars.forEachIndexed { idx, profile ->
                                Box(
                                    modifier = Modifier
                                        .offset(x = (idx * 14).dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .border(1.4.dp, Color.White, CircleShape)
                                ) {
                                    UserAvatar(
                                        displayName = profile.displayName,
                                        avatarUrl = profile.avatarUrl,
                                        avatarBase64 = profile.avatarBase64,
                                        size = 24.dp,
                                        ringColors = listOf(Color.Transparent, Color.Transparent)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    val likedText = when {
                        avatars.size >= 2 && post.likesCount > 2L ->
                            "Liked by ${avatars[0].displayName.substringBefore(" ")}, ${avatars[1].displayName.substringBefore(" ")} and ${post.likesCount - 2} others"
                        avatars.size == 1 && post.likesCount > 1L ->
                            "Liked by ${avatars[0].displayName.substringBefore(" ")} and ${post.likesCount - 1} others"
                        avatars.size == 1 ->
                            "Liked by ${avatars[0].displayName.substringBefore(" ")}"
                        post.likesCount == 1L -> "1 like"
                        else -> "${formatCompactCount(post.likesCount)} likes"
                    }
                    Text(
                        text = likedText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (isDark) Color(0xFFDCD3C8) else RoyalNavyDeep.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showFullScreenUrlPhoto) {
        FullScreenPhotoUrlDialog(
            photoUrl = post.photoUrl,
            photoBase64 = post.photoBase64,
            canDownload = canDownloadMedia && (isOwnPost || post.allowShare),
            title = "Photo by $resolvedName",
            sourceCollection = "posts",
            sourceId = post.id,
            sourceOwnerId = post.authorId,
            onDismiss = { showFullScreenUrlPhoto = false }
        )
    }

    if (showFullScreenBitmapPhoto && photoBitmap != null) {
        FullScreenPhotoDialog(
            bitmap = photoBitmap,
            title = "Photo by $resolvedName",
            downloadUrl = post.photoUrl,
            downloadBase64 = post.photoBase64,
            canDownload = canDownloadMedia && (isOwnPost || post.allowShare),
            sourceCollection = "posts",
            sourceId = post.id,
            sourceOwnerId = post.authorId,
            onDismiss = { showFullScreenBitmapPhoto = false }
        )
    }

    if (showPrivacyDialog && onChangePrivacy != null) {
        ChangePrivacyDialog(
            initialVisibility = post.visibility,
            initialAllowShare = post.allowShare,
            onDismiss = { showPrivacyDialog = false },
            onSave = { visibility, allowShare ->
                onChangePrivacy("posts", post.id, visibility, allowShare)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Post") },
            text = { Text("Permanently delete this post? This cannot be undone.") },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick()
                    }
                ) { Text(strings.delete, color = CallDeclineRed) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { showDeleteConfirm = false }
                ) { Text(strings.cancel) }
            }
        )
    }

    if (showBlockConfirm && onBlockAuthorClick != null) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            title = { Text("Block $resolvedName?") },
            text = { Text("You won't see posts or messages from $resolvedName.") },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        showBlockConfirm = false
                        onBlockAuthorClick()
                    }
                ) { Text("Block", color = CallDeclineRed) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { showBlockConfirm = false }
                ) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun rememberFormattedPostText(
    raw: String,
    baseColor: Color,
    hashtagColor: Color
): AnnotatedString = remember(raw, baseColor, hashtagColor) {
    val firstBreak = raw.indexOf('\n')
    buildAnnotatedString {
        append(raw)
        if (firstBreak in 1..72) {
            addStyle(
                style = SpanStyle(
                    color = baseColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                ),
                start = 0,
                end = firstBreak
            )
            addStyle(
                style = SpanStyle(color = baseColor.copy(alpha = 0.90f)),
                start = firstBreak,
                end = raw.length
            )
        } else {
            addStyle(
                style = SpanStyle(color = baseColor),
                start = 0,
                end = raw.length
            )
        }
        Regex("#[A-Za-z0-9_]+").findAll(raw).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = hashtagColor,
                    fontWeight = FontWeight.Medium
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
    }
}

private fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format(Locale.US, "%.1fm", count / 1_000_000.0)
    count >= 1_000L -> String.format(Locale.US, "%.1fk", count / 1_000.0)
    else -> count.toString()
}

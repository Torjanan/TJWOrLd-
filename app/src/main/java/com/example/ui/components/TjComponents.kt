package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ImageUtils
import com.example.core.LocalAppStrings
import com.example.data.model.Conversation
import com.example.data.model.Post
import com.example.data.model.PublicProfile
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OutfitFontFamily
import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit

/**
 * Branded glowing emerald TJ orb featuring the creator portrait and bold TJ emblem,
 * shown on Splash, Auth, and app headers.
 */
@Composable
fun TjBrandOrb(
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val photoSize = size * 0.82f
    val badgeHeight = (size.value * 0.30f).dp.coerceAtLeast(14.dp)
    val badgeFontSize = (size.value * 0.16f).coerceAtLeast(8.5f).sp
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldNeon.copy(alpha = 0.52f),
                        EmeraldPrimary.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(EmeraldNeon, EmeraldPrimary)
                ),
                radius = radius * 0.86f,
                center = center,
                style = Stroke(width = (size.toPx() * 0.045f).coerceAtLeast(2.5f))
            )
        }
        Image(
            painter = painterResource(id = R.drawable.tj_creator_photo),
            contentDescription = "TJ CHATT creator emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(photoSize)
                .clip(CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(50))
                .background(EmeraldDeep)
                .border(1.5.dp, EmeraldNeon, RoundedCornerShape(50))
                .padding(horizontal = (size.value * 0.06f).dp.coerceAtLeast(4.dp), vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "TJ",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = badgeFontSize,
                lineHeight = badgeFontSize,
                modifier = Modifier.padding(vertical = if (badgeHeight > 20.dp) 1.dp else 0.dp)
            )
        }
    }
}

/**
 * Reusable emerald gradient top bar matching the TJ CHATT header style.
 * Always displays the TJ portrait emblem in the heading unless explicitly disabled.
 */
@Composable
fun EmeraldHeaderBar(
    title: String,
    subtitle: String? = null,
    showBack: Boolean = false,
    showLogo: Boolean = true,
    onBack: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(EmeraldDeep, EmeraldDark, Color(0xFF0A4D27))
                )
            )
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }
            if (showLogo) {
                TjBrandOrb(size = if (showBack) 34.dp else 40.dp)
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldNeon,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/**
 * Displays user avatar from Base64, remote URL, or emerald initials with optional online indicator.
 */
@Composable
fun UserAvatar(
    displayName: String,
    avatarUrl: String = "",
    avatarBase64: String = "",
    size: Dp = 44.dp,
    isOnline: Boolean = false,
    showVerifiedBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(avatarBase64) {
        ImageUtils.decodeBase64ToBitmap(avatarBase64)?.asImageBitmap()
    }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDark))
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                avatarUrl.isNotBlank() -> {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    val initials = displayName
                        .trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "TJ" }
                    Text(
                        text = initials,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp
                    )
                }
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).dp.coerceAtLeast(10.dp))
                    .clip(CircleShape)
                    .background(EmeraldNeon)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
        if (showVerifiedBadge) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Verified",
                tint = EmeraldBright,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.30f).dp.coerceAtLeast(14.dp))
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun OfflineBanner(isOffline: Boolean) {
    if (!isOffline) return
    val strings = LocalAppStrings.current
    Surface(
        color = EmeraldDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = strings.offlineQueued,
                tint = EmeraldNeon,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.offlineQueued,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

@Composable
fun OnlineSyncPill(
    isOffline: Boolean,
    isSyncing: Boolean = false
) {
    val strings = LocalAppStrings.current
    val (icon, text, tint) = when {
        isOffline -> Triple(Icons.Filled.CloudOff, strings.offlineQueued, Color(0xFFFBBF24))
        isSyncing -> Triple(Icons.Filled.CloudSync, strings.syncingNow, EmeraldNeon)
        else -> Triple(Icons.Filled.CloudDone, strings.onlineSynced, EmeraldNeon)
    }
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    isLiked: Boolean,
    isOwnPost: Boolean,
    authorProfile: PublicProfile? = null,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAuthorClick: () -> Unit = {},
    onPhotoClick: (ImageBitmap) -> Unit = {},
    onBlockAuthorClick: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val photoBitmap = remember(post.photoBase64) {
        ImageUtils.decodeBase64ToBitmap(post.photoBase64)?.asImageBitmap()
    }
    val resolvedName = authorProfile?.displayName?.ifBlank { post.authorName } ?: post.authorName
    val resolvedAvatarUrl = authorProfile?.avatarUrl?.ifBlank { post.authorAvatarUrl } ?: post.authorAvatarUrl
    val resolvedAvatarBase64 = authorProfile?.avatarBase64.orEmpty()
    val isOnline = authorProfile?.onlineStatus == "online"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        displayName = resolvedName,
                        avatarUrl = resolvedAvatarUrl,
                        avatarBase64 = resolvedAvatarBase64,
                        size = 42.dp,
                        isOnline = isOnline
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${post.authorHandle} • ${formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isOwnPost || onBlockAuthorClick != null) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Post options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (isOwnPost) {
                                DropdownMenuItem(
                                    text = { Text("Delete Post") },
                                    onClick = {
                                        menuExpanded = false
                                        onDeleteClick()
                                    }
                                )
                            } else if (onBlockAuthorClick != null) {
                                DropdownMenuItem(
                                    text = { Text("Block $resolvedName") },
                                    onClick = {
                                        menuExpanded = false
                                        onBlockAuthorClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (post.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (photoBitmap != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Post photo by $resolvedName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPhotoClick(photoBitmap) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onLikeClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = if (isLiked) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.likesCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLiked) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCommentClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment on post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.commentsCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onShareClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (post.sharesCount > 0) "Share (${post.sharesCount})" else "Share",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenPhotoDialog(
    bitmap: ImageBitmap,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp)
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun SharePostDialog(
    post: Post,
    currentUserId: String,
    conversations: List<Conversation>,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onShareToChat: (Conversation) -> Unit,
    onExternalShareDone: () -> Unit
) {
    val context = LocalContext.current
    val profileById = remember(profiles) { profiles.associateBy { it.userId } }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Share Post", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${post.authorName} on TJ CHATT:\n${post.content.ifBlank { "Shared a photo on TJ CHATT" }}"
                            )
                        }
                        try {
                            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                        } catch (_: Throwable) {
                        }
                        onExternalShareDone()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share outside app")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share to Another App")
                }

                if (conversations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Send to TJ CHATT", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        itemsIndexed(conversations, key = { index, conv -> "${conv.id.ifBlank { "conv" }}_$index" }) { _, conv ->
                            val isSelf = conv.participantUids.size == 1 && conv.participantUids.first() == currentUserId
                            val partnerId = conv.participantUids.firstOrNull { it != currentUserId }
                            val partner = partnerId?.let { profileById[it] }
                            val name = when {
                                isSelf -> "Saved Messages"
                                conv.groupChat -> conv.title.ifBlank { "Group Chat" }
                                partner != null -> partner.displayName
                                else -> "TJ Chat"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onShareToChat(conv)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (conv.groupChat) {
                                    Icon(Icons.Filled.Group, contentDescription = name, tint = EmeraldPrimary)
                                } else {
                                    UserAvatar(
                                        displayName = name,
                                        avatarUrl = partner?.avatarUrl.orEmpty(),
                                        avatarBase64 = partner?.avatarBase64.orEmpty(),
                                        size = 34.dp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}

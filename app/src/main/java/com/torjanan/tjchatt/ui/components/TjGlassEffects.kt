package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.core.LinearEasing
import com.torjanan.tjchatt.ui.theme.Creamy
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.torjanan.tjchatt.core.ImageSourceKind
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.theme.CreamDeep
import com.torjanan.tjchatt.ui.theme.CreamSoft
import com.torjanan.tjchatt.ui.theme.UniverseNebula
import com.torjanan.tjchatt.ui.theme.TjSceneFF45303A

/**
 * Legacy base64 bitmap for display/fullscreen-click, decoded off the main
 * thread. A real [photoUrl] wins and base64 is not decoded at all (no
 * double decode next to TjPhotoImage's Coil load). Null while decoding.
 */
@Composable
fun rememberBase64Bitmap(photoUrl: String?, photoBase64: String?): ImageBitmap? {
    val source = remember(photoUrl, photoBase64) {
        ImageUtils.resolveImageSource(photoUrl, photoBase64)
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, source) {
        value = if (source.kind == ImageSourceKind.BASE64) {
            ImageUtils.decodeBase64ToBitmapAsync(source.value)?.asImageBitmap()
        } else {
            null
        }
    }
    return bitmap
}

@Composable
fun Base64Image(
    base64: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bmp = rememberBase64Bitmap(photoUrl = null, photoBase64 = base64)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/**
 * Photo/avatar renderer for the Cloudinary migration: prefers the remote
 * [photoUrl] (Coil), falls back to legacy Firestore [photoBase64] so old
 * posts/stories/messages keep rendering. Renders nothing when both empty.
 */
@Composable
fun TjPhotoImage(
    photoUrl: String?,
    photoBase64: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val source = remember(photoUrl, photoBase64) {
        ImageUtils.resolveImageSource(photoUrl, photoBase64)
    }
    when (source.kind) {
        ImageSourceKind.URL -> AsyncImage(
            model = source.value,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        ImageSourceKind.BASE64 -> Base64Image(
            base64 = source.value,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
        ImageSourceKind.NONE -> Unit
    }
}

@Composable
fun tjGlassContainerColor(
    isDark: Boolean = MaterialTheme.colorScheme.isDark,
    lightFallback: Color = MaterialTheme.colorScheme.surface
): Color = if (isDark) UniverseGlassDark else lightFallback

@Composable
fun tjGlassBorder(
    isDark: Boolean = MaterialTheme.colorScheme.isDark,
    accentColor: Color = RoseSoft,
    width: Dp = 0.9.dp
): BorderStroke {
    val colors = if (isDark) {
        listOf(
            SpecularWhiteHigh,
            accentColor.copy(alpha = 0.28f),
            SpecularWhiteLow
        )
    } else {
        listOf(
            MaterialTheme.colorScheme.outline.copy(alpha = 0.50f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
        )
    }
    return BorderStroke(width = width, brush = Brush.verticalGradient(colors))
}

@Composable
fun rememberShimmerBrush(): Brush {
    val isDark = MaterialTheme.colorScheme.isDark
    val transition = rememberInfiniteTransition(label = "tj_shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tj_shimmer_offset"
    )
    // Creamy shimmer (warm plum-brown in dark), never blue-grey.
    val base = if (isDark) UniverseNebula else CreamDeep
    val highlight = if (isDark) TjSceneFF45303A else CreamSoft
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 280f, 0f),
        end = Offset(translate, 240f)
    )
}

@Composable
fun ShimmerBox(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(TjPremiumTokens.RadiusSm)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

/**
 * Spatial glass post/video skeleton list used while initial feed/video streams connect.
 */
@Composable
fun ShimmerFeedSkeletonList(
    itemCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.isDark
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
    ) {
        repeat(itemCount) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
                colors = CardDefaults.cardColors(containerColor = tjGlassContainerColor(isDark)),
                border = tjGlassBorder(isDark)
            ) {
                Column(modifier = Modifier.padding(TjPremiumTokens.ScreenPadding)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShimmerBox(brush, Modifier.size(44.dp), CircleShape)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            ShimmerBox(brush, Modifier.fillMaxWidth(0.62f).height(13.dp))
                            ShimmerBox(brush, Modifier.fillMaxWidth(0.42f).height(10.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    ShimmerBox(brush, Modifier.fillMaxWidth(0.92f).height(12.dp))
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    ShimmerBox(brush, Modifier.fillMaxWidth(0.68f).height(12.dp))
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    ShimmerBox(brush, Modifier.fillMaxWidth().height(168.dp), RoundedCornerShape(TjPremiumTokens.RadiusMd))
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Row(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                        ShimmerBox(brush, Modifier.width(74.dp).height(30.dp), RoundedCornerShape(50))
                        ShimmerBox(brush, Modifier.width(74.dp).height(30.dp), RoundedCornerShape(50))
                        Spacer(modifier = Modifier.weight(1f))
                        ShimmerBox(brush, Modifier.width(68.dp).height(30.dp), RoundedCornerShape(50))
                    }
                }
            }
        }
    }
}

/**
 * Compact spatial glass skeleton rows for Chats, Notifications, Friends, and Search directory.
 */
@Composable
fun ShimmerCompactList(
    itemCount: Int = 5,
    accentColor: Color = RoseSoft,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.isDark
    val brush = rememberShimmerBrush()
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
        userScrollEnabled = false
    ) {
        items(itemCount) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                colors = CardDefaults.cardColors(containerColor = tjGlassContainerColor(isDark)),
                border = tjGlassBorder(isDark, accentColor = accentColor)
            ) {
                Row(
                    modifier = Modifier.padding(TjPremiumTokens.SpaceMd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBox(brush, Modifier.size(48.dp), CircleShape)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                    ) {
                        ShimmerBox(brush, Modifier.fillMaxWidth(0.55f).height(13.dp))
                        ShimmerBox(brush, Modifier.fillMaxWidth(0.82f).height(11.dp))
                    }
                }
            }
        }
    }
}

/**
 * Computes whether the chat list should animate to the newest visible message.
 * Prevents jumping out of bounds when search filters are active or yanking scroll
 * away from older messages unless the user is near the bottom or just sent a message.
 */
internal fun shouldAutoScrollChat(
    displayedCount: Int,
    previousLastId: String?,
    currentLastId: String?,
    lastItemIsMine: Boolean,
    lastVisibleItemIndex: Int
): Boolean {
    if (displayedCount <= 0 || currentLastId.isNullOrBlank()) return false
    if (previousLastId == null) return true
    if (currentLastId == previousLastId) return false
    val nearBottom = lastVisibleItemIndex >= (displayedCount - 3).coerceAtLeast(0)
    return isMineOrNearBottom(lastItemIsMine, nearBottom)
}

private fun isMineOrNearBottom(isMine: Boolean, nearBottom: Boolean): Boolean = isMine || nearBottom

internal fun toggleGroupMemberSelection(
    selected: Set<String>,
    uid: String,
    maxSelectable: Int = 49
): Set<String> {
    val clean = uid.trim()
    if (clean.isBlank()) return selected
    return if (clean in selected) {
        selected - clean
    } else if (selected.size < maxSelectable) {
        selected + clean
    } else {
        selected
    }
}

internal fun selectAllGroupMembers(
    selected: Set<String>,
    candidateUids: List<String>,
    maxSelectable: Int = 49
): Set<String> {
    val cleanCandidates = candidateUids.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (cleanCandidates.isEmpty()) return selected
    val allSelected = cleanCandidates.all { it in selected }
    return if (allSelected) {
        selected - cleanCandidates.toSet()
    } else {
        val next = selected.toMutableSet()
        for (uid in cleanCandidates) {
            if (next.size >= maxSelectable) break
            next.add(uid)
        }
        next
    }
}

internal fun filterGroupCandidateProfiles(
    profiles: List<PublicProfile>,
    currentUserId: String,
    excludedUids: Set<String> = emptySet(),
    query: String = ""
): List<PublicProfile> {
    val trimmedQuery = query.trim()
    return profiles
        .asSequence()
        .filter { profile ->
            val uid = profile.userId.trim()
            uid.isNotBlank() && uid != currentUserId && uid !in excludedUids
        }
        .distinctBy { it.userId.trim() }
        .filter { profile ->
            trimmedQuery.isBlank() ||
                profile.displayName.contains(trimmedQuery, ignoreCase = true) ||
                profile.handle.contains(trimmedQuery, ignoreCase = true)
        }
        .toList()
}

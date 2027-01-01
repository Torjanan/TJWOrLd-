package com.torjanan.tjchatt.ui.components
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.components.tjSheetColor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.data.model.ContentVisibility
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaMintInk
import com.torjanan.tjchatt.ui.theme.AquaMintSoft
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.isDark

/**
 * Who-can-see picker used at every create surface (post / photo /
 * video / reel / story / LIVE) and for the account setting.
 * [visibility] starts at the account default; the choice here is
 * stored on the content doc and enforced by firestore.rules, this
 * picker only mirrors it.
 */
@Composable
fun VisibilityPicker(
    visibility: String,
    onVisibilityChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val strings = LocalAppStrings.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label ?: strings.whoCanSee,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
        ) {
            VisibilityChip(
                text = strings.visPublic,
                icon = Icons.Filled.Public,
                selected = visibility == ContentVisibility.PUBLIC,
                testTag = "visibility_public",
                modifier = Modifier.weight(1f)
            ) { onVisibilityChange(ContentVisibility.PUBLIC) }
            VisibilityChip(
                text = strings.visFriends,
                icon = Icons.Filled.People,
                selected = visibility == ContentVisibility.FRIENDS,
                testTag = "visibility_friends",
                modifier = Modifier.weight(1f)
            ) { onVisibilityChange(ContentVisibility.FRIENDS) }
            VisibilityChip(
                text = strings.visPrivate,
                icon = Icons.Filled.Lock,
                selected = visibility == ContentVisibility.PRIVATE,
                testTag = "visibility_private",
                modifier = Modifier.weight(1f)
            ) { onVisibilityChange(ContentVisibility.PRIVATE) }
        }
        Text(
            text = when (ContentVisibility.normalize(visibility)) {
                ContentVisibility.FRIENDS ->
                    strings.visFriendsNote
                ContentVisibility.PRIVATE ->
                    strings.visPrivateNote
                else -> strings.visPublicNote
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun VisibilityChip(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // Batch 4 create privacy: selected coral, baqi aqua option
    // cards jaisi shakl; public/friends/private kaam/testTag wohi.
    val dark = MaterialTheme.colorScheme.isDark
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        // Batch2: selected coral, baqi neutral — do rang nahi.
        color = when {
            selected -> SunsetCoralDeep
            dark -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            1.1.dp,
            if (selected) TjGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shadowElevation = if (selected) 8.dp else 3.dp,
        modifier = modifier.heightIn(min = 48.dp).testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            // Batch2 harden: lamba label cut nahi, do line wrap.
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Don't-share toggle: when off, other users get no share / forward /
 * download buttons and rules block the share counter + chat forward.
 */
@Composable
fun AllowShareToggle(
    allowShare: Boolean,
    onAllowShareChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.allowShareLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (allowShare) {
                    strings.allowShareOnNote
                } else {
                    strings.allowShareOffNote
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = allowShare,
            onCheckedChange = onAllowShareChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = SunsetCoralDeep,
                checkedBorderColor = TjGold,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.testTag("allow_share_toggle")
        )
    }
}

/** Combined create-surface privacy block: visibility + don't-share. */
@Composable
fun PrivacyChoiceSection(
    visibility: String,
    onVisibilityChange: (String) -> Unit,
    allowShare: Boolean,
    onAllowShareChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        VisibilityPicker(
            visibility = visibility,
            onVisibilityChange = onVisibilityChange
        )
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        AllowShareToggle(
            allowShare = allowShare,
            onAllowShareChange = onAllowShareChange
        )
    }
}

/**
 * Change-privacy dialog for already-published own content
 * (post/video/reel/story). Owner-only in the UI; firestore.rules
 * re-checks ownership + valid visibility, so this can never loosen
 * someone else's content. Tightening takes effect immediately,
 * including for existing comments (rules read the live parent).
 */
@Composable
fun ChangePrivacyDialog(
    initialVisibility: String,
    initialAllowShare: Boolean,
    onDismiss: () -> Unit,
    onSave: (visibility: String, allowShare: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var visibility by remember {
        mutableStateOf(ContentVisibility.normalize(initialVisibility))
    }
    var allowShare by remember {
        mutableStateOf(initialAllowShare)
    }
    androidx.compose.material3.AlertDialog(
    containerColor = tjSheetColor(TjScreenColours.Privacy),
        onDismissRequest = onDismiss,
        title = { Text(strings.privacyChange) },
        text = {
            Column(modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                PrivacyChoiceSection(
                    visibility = visibility,
                    onVisibilityChange = { visibility = it },
                    allowShare = allowShare,
                    onAllowShareChange = { allowShare = it }
                )
            }
        },
        confirmButton = {
            TjGlassButton(
                tone = TjGlassTone.PRIMARY,
                compact = true,
                onClick = {
                    onSave(visibility, allowShare)
                    onDismiss()
                },
                modifier = Modifier.testTag("change_privacy_save")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

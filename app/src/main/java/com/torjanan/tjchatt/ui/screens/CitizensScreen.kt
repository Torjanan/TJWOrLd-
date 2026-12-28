package com.torjanan.tjchatt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.model.PublicProfile
import com.torjanan.tjchatt.ui.components.EmeraldHeaderBar
import com.torjanan.tjchatt.ui.components.EmptyStateCard
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.ui.components.UserAvatar
import com.torjanan.tjchatt.ui.theme.EmeraldBright
import com.torjanan.tjchatt.ui.theme.TjUniverseSection

/**
 * Citizens: TJ CHATT ke tamam log ek jagah (pehle Explore ke andar tha).
 * Profile tap karo, seedha us ki profile khulegi.
 */
@Composable
fun CitizensScreen(
    currentUserId: String,
    profiles: List<PublicProfile>,
    onOpenProfile: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val citizens = remember(profiles, currentUserId, query) {
        val q = query.trim().lowercase()
        profiles
            .filter { it.userId != currentUserId && it.userId.isNotBlank() }
            .filter {
                q.isEmpty() || it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<PublicProfile> { it.isReallyOnline() }
                    .thenBy { it.displayName.lowercase() }
            )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EmeraldHeaderBar(
            title = strings.tabExplore,
            subtitle = "${citizens.size} Citizens • Profile tap karo",
            section = TjUniverseSection.EXPLORE
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.headerSearch) },
            placeholder = { Text(strings.headerSearch) },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                .testTag("citizens_search")
        )
        if (citizens.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.People,
                title = "No citizens yet",
                description = "Log yahan nazar ayenge jab woh TJ CHATT join karenge."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = TjPremiumTokens.SpaceMd,
                    end = TjPremiumTokens.SpaceMd,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
            ) {
                items(citizens, key = { it.userId }) { profile ->
                    Surface(
                        onClick = { onOpenProfile(profile.userId) },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().testTag("citizen_${profile.userId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = TjPremiumTokens.SpaceSm,
                                vertical = TjPremiumTokens.SpaceXs
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                displayName = profile.displayName,
                                avatarUrl = profile.avatarUrl,
                                avatarBase64 = profile.avatarBase64,
                                size = TjPremiumTokens.AvatarSm,
                                isOnline = profile.isReallyOnline(),
                                showVerifiedBadge = profile.verifiedBadge
                            )
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName.ifBlank { "TJ User" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (profile.isReallyOnline()) "Online Now" else profile.handle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.isReallyOnline()) EmeraldBright
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(TjPremiumTokens.IconSm)
                            )
                        }
                    }
                }
            }
        }
    }
}

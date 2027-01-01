package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.TjGold

/**
 * BARA STRUCTURE REDESIGN Batch 1 (Abdul, 2027-01-01): main structure
 * hi naya — sirf rang/alfaaz nahi. Ye shared structure pieces chaaron
 * main screens (Home/Chats/Reels/Citizens) ko ek nayi composition
 * dete hain: hero panel, section header tartib, quick-action tiles,
 * summary strip. Creamy-rose VVIP glass, theme tokens only, koi
 * hardcoded rang nahi, har button asal callback se juda hai.
 */

/** Nayi section tartib ka header: rose-gold bar + title + count pill. */
@Composable
fun TjSectionHeader(
    title: String,
    accent: Color,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = TjPremiumTokens.ScreenPadding,
                vertical = TjPremiumTokens.SpaceXs
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(RosePrimary, TjGold)))
        )
        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = count.coerceAtLeast(0).toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(
                        horizontal = TjPremiumTokens.SpaceSm,
                        vertical = 2.dp
                    )
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onAction() }
                    .padding(
                        horizontal = TjPremiumTokens.SpaceSm,
                        vertical = TjPremiumTokens.SpaceXs
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = actionLabel,
                    tint = accent,
                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                )
            }
        }
    }
}

/** Hero/quick row ka ek tile: gol glass icon upar, label neeche. */
@Composable
fun TjQuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
        modifier = modifier
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
            .clickable { onClick() }
            .padding(vertical = TjPremiumTokens.SpaceXs, horizontal = 2.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accent, accent.copy(alpha = 0.72f), RosePrimary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(TjPremiumTokens.IconMd)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Creamy glass panel: hero/summary sections ki nayi bunyad. */
@Composable
fun TjGlassPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        color = CreamySoft.copy(alpha = 0.92f),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                listOf(RosePrimary.copy(alpha = 0.55f), TjGold.copy(alpha = 0.7f), accent.copy(alpha = 0.5f))
            )
        ),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.14f),
                        Color.Transparent,
                        RosePrimary.copy(alpha = 0.10f)
                    )
                )
            )
        ) {
            content()
        }
    }
}

/** Summary strip ka ek hissa: bara number + chota label.
 *  compact (5+ stats wali band): number ek darja chhota aur
 *  side padding kam, taake chhoti screen par bhi har label
 *  poora dikhe, alfaaz katein nahi (Abdul order). */
@Composable
fun TjSummaryStat(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(
            vertical = TjPremiumTokens.SpaceXs,
            horizontal = if (compact) 1.dp else 2.dp
        )
    ) {
        Text(
            text = value,
            style = if (compact) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Rose-deep pill label (LIVE/online jaisi halat ke liye). */
@Composable
fun TjStatePill(
    text: String,
    accent: Color = RoseDeep,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = TjPremiumTokens.SpaceSm,
                vertical = 2.dp
            )
        )
    }
}

/**
 * BARA STRUCTURE REDESIGN Batch 2 (Abdul, 2027-01-01):
 * Profile/Settings/LIVE/TJ AI+Live Voice inner screens ki asal
 * tartib nayi — stats band, action dock, grouped sections.
 * Sirf rang nahi, composition nayi hai. Theme tokens only,
 * koi naya text nahi (AppStrings purane alfaaz), har button
 * asal callback se juda rehta hai.
 */

/** Stats ki ek band: glass panel mein number+label, beech mein
 *  rose-gold divider — profile/summary ki nayi tartib. */
@Composable
fun TjStatBand(
    stats: List<Triple<String, String, Color>>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    // 5 ya zyada stats: band compact ho jati hai (kam side
    // padding, chhota number) taake chhoti screen par bhi
    // saare counts aur alfaaz poore dikhen. 3-4 stats wali
    // screens pehle jaisi hi rehti hain.
    val compact = stats.size >= 5
    TjGlassPanel(accent = accent, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) TjPremiumTokens.SpaceXs
                    else TjPremiumTokens.SpaceSm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stats.forEachIndexed { index, (value, label, statAccent) ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        TjGold.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                TjSummaryStat(
                    value = value,
                    label = label,
                    accent = statAccent,
                    modifier = Modifier.weight(1f),
                    compact = compact
                )
            }
        }
    }
}

/** Action dock: buttons ka glass panel — profile actions,
 *  settings groups, AI tools ki nayi bunyad. */
@Composable
fun TjDockPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    TjGlassPanel(accent = accent, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TjPremiumTokens.SpaceSm),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
        ) {
            content()
        }
    }
}

/**
 * BARA STRUCTURE REDESIGN Batch 3 (Abdul, 2027-01-01):
 * chat detail/call/create/search/friends/notifications inner
 * screens ki asal tartib nayi — floating glass header/composer,
 * control dock, hero search panel, accent-bar rows. Sirf rang
 * nahi, composition nayi. Theme tokens only, koi naya text
 * nahi, har button asal callback se juda rehta hai.
 */

/** Floating glass panel: kinaron se hata hua 3D panel —
 *  chat header/composer, call controls, search hero ki bunyad. */
@Composable
fun TjFloatingPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg),
        color = if (dark) PearlLavenderInk.copy(alpha = 0.82f)
        else CreamySoft.copy(alpha = 0.95f),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                listOf(
                    RosePrimary.copy(alpha = 0.6f),
                    TjGold.copy(alpha = 0.75f),
                    accent.copy(alpha = 0.55f)
                )
            )
        ),
        shadowElevation = 12.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = if (dark) 0.20f else 0.13f),
                        Color.Transparent,
                        RosePrimary.copy(alpha = if (dark) 0.16f else 0.10f)
                    )
                )
            )
        ) {
            content()
        }
    }
}

/** Row ke kinare rose-gold accent bar — unread/online halat
 *  ek nazar mein, card ki nayi tartib ka hissa. */
@Composable
fun TjAccentBar(
    accent: Color,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(4.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (highlighted) {
                    Brush.verticalGradient(listOf(RosePrimary, TjGold))
                } else {
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.18f))
                    )
                }
            )
    )
}

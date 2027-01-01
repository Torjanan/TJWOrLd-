package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.BorderStroke
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.ui.theme.AquaMint
import com.torjanan.tjchatt.ui.theme.AquaMintDeep
import com.torjanan.tjchatt.ui.theme.AquaMintInk
import com.torjanan.tjchatt.ui.theme.AquaMintSoft
import com.torjanan.tjchatt.ui.theme.Creamy
import com.torjanan.tjchatt.ui.theme.CreamySoft
import com.torjanan.tjchatt.ui.theme.PearlLavender
import com.torjanan.tjchatt.ui.theme.PearlLavenderDeep
import com.torjanan.tjchatt.ui.theme.PearlLavenderInk
import com.torjanan.tjchatt.ui.theme.PearlLavenderSoft
import com.torjanan.tjchatt.ui.theme.RoyalSapphire
import com.torjanan.tjchatt.ui.theme.RoyalSapphireDeep
import com.torjanan.tjchatt.ui.theme.RoyalSapphireInk
import com.torjanan.tjchatt.ui.theme.RoyalSapphireSoft
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetCoral
import com.torjanan.tjchatt.ui.theme.SunsetCoralDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.SunsetCoralInk
import com.torjanan.tjchatt.ui.theme.SunsetCoralSoft
import com.torjanan.tjchatt.ui.theme.TjBrandFontFamily
import com.torjanan.tjchatt.ui.theme.TjColourFamily
import com.torjanan.tjchatt.ui.theme.TjDarkRoyalBottom
import com.torjanan.tjchatt.ui.theme.TjDarkRoyalMid
import com.torjanan.tjchatt.ui.theme.TjDarkRoyalTop
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjGoldInk
import com.torjanan.tjchatt.ui.theme.TjGoldSoft
import com.torjanan.tjchatt.ui.theme.TjScreenColour
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.isDark

/**
 * Redesign 2027-01-01 shared branding + glass system (Batch 1).
 *
 * Branding Design 2 Dark Royal Gold se: TJ CHATT wordmark, TJ AI
 * logo/orb aur top TJ — gold, elegant serif (Cinzel) writing.
 * Baqi screens (Batch 2+) yahi components istemal karengi:
 * [TjGlassTopBar], [TjGlassBubbleCard], [TjOrbDock], [TjAiOrb].
 * Rang hamesha [TjScreenColour] family tokens se, screen mein
 * scattered literal rang nahi.
 */

/** Gold gradient jo wordmark / TJ harf par lagta hai. */
val TjGoldBrush: Brush
    get() = Brush.horizontalGradient(listOf(TjGoldDeep, TjGold, TjGoldSoft, TjGoldDeep))

/**
 * Top TJ mark: gold ring wala naram pearl/aqua orb, beech mein
 * serif "TJ". Header, splash aur dock centre ka pehchan nishan.
 */
@Composable
fun TjTopMark(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(CreamySoft, PearlLavenderSoft, AquaMintSoft)
                )
            )
            .border(1.4.dp, TjGoldBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "TJ",
            style = TextStyle(
                brush = TjGoldBrush,
                fontFamily = TjBrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp,
                letterSpacing = 0.5.sp
            )
        )
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = TjGoldDeep,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 3.dp)
                .size((size.value * 0.22f).dp)
        )
    }
}

/**
 * TJ CHATT wordmark (Design 2 gold serif). [subtitle] caller ki
 * maujooda line hai (naam/handle ya screen subtitle) — naya text
 * yahan invent nahi hota.
 */
@Composable
fun TjWordmark(
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    showMark: Boolean = true
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (showMark) {
            TjTopMark(size = 32.dp)
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
        }
        Column {
            Text(
                text = "TJ CHATT",
                style = TextStyle(
                    brush = TjGoldBrush,
                    fontFamily = TjBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 1.4.sp
                ),
                maxLines = 2
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

/**
 * TJ AI logo/orb: Design 16 wala chamakta bubble orb — pearl/aqua
 * glass, gold ring, beech mein gold serif TJ. Tap ka kaam caller
 * ka hai; ye sirf pehchan hai, naya feature nahi.
 */
@Composable
fun TjAiOrb(
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val desc = contentDescription ?: LocalAppStrings.current.openTjAi
    Box(
        modifier = modifier
            .size(size)
            .shadow(16.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(CreamySoft, PearlLavenderSoft, AquaMint.copy(alpha = 0.55f))
                )
            )
            .border(1.5.dp, TjGoldBrush, CircleShape)
            .semantics { this.contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Orb ki chamak: upar-bayein safed roshni (3D glass feel).
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(this.size.minDimension * 0.34f, this.size.minDimension * 0.28f),
                    radius = this.size.minDimension * 0.42f
                ),
                radius = this.size.minDimension * 0.42f,
                center = Offset(this.size.minDimension * 0.34f, this.size.minDimension * 0.28f)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TJ",
                style = TextStyle(
                    brush = TjGoldBrush,
                    fontFamily = TjBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp,
                    letterSpacing = 0.5.sp,
                    lineHeight = (size.value * 0.36f).sp
                )
            )
            Text(
                text = "AI",
                style = TextStyle(
                    color = TjGoldInk,
                    fontFamily = TjBrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.17f).sp,
                    letterSpacing = 1.6.sp,
                    lineHeight = (size.value * 0.19f).sp
                )
            )
        }
    }
}

/**
 * Glass bubble card (Design 16 bubbles): screen ke rang ki naram
 * glass, gold kinari, bara gol kona. Home composer, Chats rows aur
 * aane wale batches ki cards isi par banengi.
 */
@Composable
fun TjGlassBubbleCard(
    colour: TjScreenColour,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val family = colour.family()
    val dark = MaterialTheme.colorScheme.isDark
    val shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
    val border = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            if (dark) {
                listOf(SpecularWhiteHigh, family.main.copy(alpha = 0.45f), SpecularWhiteLow)
            } else {
                listOf(family.main.copy(alpha = 0.55f), TjGold.copy(alpha = 0.45f), family.soft)
            }
        )
    )
    val container = if (dark) UniverseGlassDark else family.soft.copy(alpha = 0.55f)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = container,
            border = border,
            shadowElevation = 6.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = container,
            border = border,
            shadowElevation = 6.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

/**
 * Glass top bar: screen rang ki naram glass patti, gold kinari line
 * neeche. Title "TJ CHATT" ho to gold wordmark, warna serif heading
 * screen ke ink rang mein.
 */
@Composable
fun TjGlassTopBar(
    title: String,
    subtitle: String? = null,
    colour: TjScreenColour,
    showBack: Boolean = false,
    showLogo: Boolean = true,
    onBack: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val family: TjColourFamily = colour.family()
    val dark = MaterialTheme.colorScheme.isDark
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    if (dark) {
                        listOf(TjDarkRoyalTop, TjDarkRoyalMid, TjDarkRoyalBottom)
                    } else {
                        listOf(
                            family.soft.copy(alpha = 0.96f),
                            CreamySoft.copy(alpha = 0.96f),
                            family.soft.copy(alpha = 0.88f)
                        )
                    }
                )
            )
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                TjGlassIconButton(
                    onClick = onBack,
                    size = TjPremiumTokens.AvatarMd,
                    modifier = Modifier.testTag("top_bar_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = LocalAppStrings.current.backLabel,
                        tint = if (dark) CreamySoft else family.ink,
                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                    )
                }
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (title == "TJ CHATT") {
                    TjWordmark(subtitle = subtitle, showMark = showLogo)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showLogo) {
                            TjTopMark(size = if (showBack) 28.dp else 32.dp)
                            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        }
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (dark) CreamySoft else family.ink,
                                maxLines = 2
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs),
                content = actions
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            family.main.copy(alpha = 0.55f),
                            TjGold.copy(alpha = 0.75f),
                            family.main.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/** Orb dock ka ek button (Design 16 floating orb buttons system). */
data class TjOrbDockItem(
    val label: String,
    val icon: ImageVector,
    val colour: TjScreenColour,
    val selected: Boolean,
    val badgeCount: Int = 0,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Bottom orb dock (Design 16): tairti creamy glass patti, har tab
 * apne rang ka gol orb, beech mein utha hua gold TJ orb (Create).
 * Maujooda tabs/badges/testTags caller waisay hi deta hai — jagah
 * aur shakl badli hai, feature koi kam nahi.
 */
@Composable
fun TjOrbDock(
    leftItems: List<TjOrbDockItem>,
    rightItems: List<TjOrbDockItem>,
    centreContentDescription: String,
    centreTestTag: String,
    onCentreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.SpaceMd),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = if (dark) UniverseGlassDark else CreamySoft.copy(alpha = 0.96f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(PearlLavender.copy(alpha = 0.6f), TjGold.copy(alpha = 0.55f), AquaMint.copy(alpha = 0.6f))
                )
            ),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = TjPremiumTokens.SpaceSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                leftItems.forEach { item ->
                    TjOrbDockButton(item, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.weight(0.92f))
                rightItems.forEach { item ->
                    TjOrbDockButton(item, Modifier.weight(1f))
                }
            }
        }
        // Centre gold TJ orb (Create) — patti se upar utha hua.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(CreamySoft, PearlLavenderSoft, AquaMint.copy(alpha = 0.6f))
                    )
                )
                .border(1.6.dp, TjGoldBrush, CircleShape)
                .clickable(role = Role.Button) { onCentreClick() }
                .semantics { contentDescription = centreContentDescription }
                .testTag(centreTestTag)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "TJ",
                    style = TextStyle(
                        brush = TjGoldBrush,
                        fontFamily = TjBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 0.5.sp,
                        lineHeight = 15.sp
                    )
                )
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = TjGoldDeep,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun TjOrbDockButton(item: TjOrbDockItem, modifier: Modifier = Modifier) {
    val family = item.colour.family()
    val dark = MaterialTheme.colorScheme.isDark
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
            .then(
                if (item.selected) {
                    Modifier.background(family.soft.copy(alpha = if (dark) 0.35f else 0.95f))
                } else {
                    Modifier
                }
            )
            .clickable(role = Role.Tab) { item.onClick() }
            .semantics { contentDescription = item.label }
            .testTag(item.testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (item.selected) 28.dp else 26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                family.soft,
                                family.main.copy(alpha = if (item.selected) 0.85f else 0.5f)
                            )
                        )
                    )
                    .border(
                        1.1.dp,
                        if (item.selected) family.deep else family.main.copy(alpha = 0.65f),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = if (dark && !item.selected) family.soft else family.deep,
                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                )
            }
            if (item.badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 7.dp, y = (-5).dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(SunsetCoralDeep)
                        .border(1.dp, CreamySoft, CircleShape)
                ) {
                    Text(
                        text = "${item.badgeCount.coerceAtMost(99)}",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                item.selected -> if (dark) family.soft else family.deep
                dark -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> family.ink.copy(alpha = 0.78f)
            },
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2
        )
    }
}

/**
 * Creamy bunyad (Design 1) screen ke pehchan rang ki naram chamak
 * ke saath — Batch 2 screens (chat/group/TJ AI/notifications) ki
 * pas-e-manzar. Dark mein Design 2 dark royal gold (garam).
 */
@Composable
fun tjCreamyBackdrop(colour: TjScreenColour): Modifier {
    val family = colour.family()
    val dark = MaterialTheme.colorScheme.isDark
    return Modifier.background(
        Brush.verticalGradient(
            if (dark) {
                listOf(TjDarkRoyalTop, TjDarkRoyalMid, TjDarkRoyalBottom)
            } else {
                listOf(CreamySoft, family.soft.copy(alpha = 0.55f), CreamySoft)
            }
        )
    )
}

/**
 * Group ka naya logo/nishan (Batch 2 group colour/logo designs):
 * pearl lavender glass orb, gold ring, beech mein group icon aur
 * chhota gold TJ harf — har group jagah (list, chat header, info,
 * create, forward) ek hi pehchan.
 */
@Composable
fun TjGroupMark(
    size: Dp = 50.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(CreamySoft, PearlLavenderSoft, PearlLavender.copy(alpha = 0.65f))
                )
            )
            .border(1.4.dp, TjGoldBrush, CircleShape)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Group,
            contentDescription = null,
            tint = PearlLavenderDeep,
            modifier = Modifier.size((size.value * 0.52f).dp)
        )
        Text(
            text = "TJ",
            style = TextStyle(
                brush = TjGoldBrush,
                fontFamily = TjBrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.2f).sp,
                letterSpacing = 0.4.sp
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (size.value * 0.04f).dp)
        )
    }
}

/** Radial orb menu ka ek option (Design 16 attachment menu). */
data class TjRadialOrbItem(
    val label: String,
    val icon: ImageVector,
    val colour: TjScreenColour,
    val testTag: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Radial orb menu (Design 16): composer ke upar qaus (arc) mein
 * tairte glass orb, har orb apne rang mein, gold kinari, neeche
 * label. Sirf maujooda attach kaam yahan ate hain — naya feature
 * Abdul ki ijazat ke baghair nahi.
 */
@Composable
fun TjRadialOrbMenu(
    items: List<TjRadialOrbItem>,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        items.forEachIndexed { index, item ->
            val family = item.colour.family()
            // Qaus: beech wala orb sab se upar, kinare wale neeche.
            val lift = when {
                items.size <= 1 -> 0.dp
                index == 0 || index == items.lastIndex -> 0.dp
                else -> 14.dp
            }
            // Batch2 harden: har orb weight(1f) — 4 orb 360dp phone par
            // bhi kinaron se bahar nahi jate, label wrap hota hai.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(bottom = lift)
                    .weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    CreamySoft,
                                    family.soft,
                                    family.main.copy(alpha = if (item.enabled) 0.75f else 0.3f)
                                )
                            )
                        )
                        .border(1.3.dp, TjGoldBrush, CircleShape)
                        .clickable(enabled = item.enabled, role = Role.Button) { item.onClick() }
                        .semantics { contentDescription = item.label }
                        .testTag(item.testTag)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (item.enabled) family.deep
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(TjPremiumTokens.IconLg)
                    )
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dark) CreamySoft else family.ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceXs)
                )
            }
        }
    }
}

/**
 * Prompt bubble (TJ AI Design 16): pearl glass gubbara, gold
 * kinari — TJ AI suggestion chips isi shakl mein.
 */
@Composable
fun TjPromptBubble(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val family = TjScreenColour.PEARL_LAVENDER.family()
    val dark = MaterialTheme.colorScheme.isDark
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = if (dark) UniverseGlassDark else family.soft.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(family.main.copy(alpha = 0.6f), TjGold.copy(alpha = 0.55f))
            )
        ),
        shadowElevation = 5.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .padding(
                    horizontal = TjPremiumTokens.SpaceMd,
                    vertical = TjPremiumTokens.SpaceSm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = TjGoldDeep,
                modifier = Modifier.size(TjPremiumTokens.IconSm)
            )
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceXs))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (dark) CreamySoft else family.ink
            )
        }
    }
}

/** Sapphire top wali screens (Chats Mix 1 / LIVE) ka rang shortcut. */
val TjSapphireTop: TjScreenColour = TjScreenColour.ROYAL_SAPPHIRE

/** Deep sapphire — top bar actions ki writing/icon ke liye. */
val TjSapphireDeep: Color = RoyalSapphireDeep

/**
 * BATCH 3 (2027-01-01) shared shaklein — Profile/Post/Citizens
 * (Design 15 grid, Sunset Coral), LIVE (Design 13, sapphire top,
 * creamy bg), Reels (Reels 4 creamy frame orb), Comments (mix 4+1:
 * pearl glass sheet + sapphire top, threaded). Sirf shakl/rang;
 * caller ke features/testTags/locks waisay hi rehte hain.
 */

/** Design 15 grid tile kinari: sunset coral + gold, gol konay. */
fun Modifier.tjCoralGridTile(): Modifier = this.border(
    width = 1.2.dp,
    brush = Brush.linearGradient(
        listOf(SunsetCoral.copy(alpha = 0.75f), TjGold.copy(alpha = 0.65f), SunsetCoralSoft)
    ),
    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd)
)

/** LIVE creamy bunyad (Design 1) sapphire chamak ke saath; video
 *  full-screen is ke upar chalta hai, khaali jagah creamy dikhti hai. */
@Composable
fun tjLiveCreamyBackdrop(): Modifier {
    val dark = MaterialTheme.colorScheme.isDark
    return Modifier.background(
        Brush.verticalGradient(
            if (dark) {
                listOf(TjDarkRoyalTop, TjDarkRoyalMid, TjDarkRoyalBottom)
            } else {
                listOf(RoyalSapphireSoft, Creamy, CreamySoft)
            }
        )
    )
}

/** LIVE / comments ka sapphire top (Design 10): gehra sapphire
 *  upar se naram hota hua, gold kinari line neeche wali shakl
 *  [TjSapphireSheetTop] mein hai. */
fun Modifier.tjSapphireTopScrim(): Modifier = this.background(
    Brush.verticalGradient(
        listOf(
            RoyalSapphireDeep.copy(alpha = 0.88f),
            RoyalSapphire.copy(alpha = 0.45f),
            Color.Transparent
        )
    )
)

/** Reels 4 creamy frame: video ke gird creamy + gold gol frame. */
fun Modifier.tjCreamyOrbFrame(): Modifier = this
    .padding(6.dp)
    .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
    .border(
        width = 2.dp,
        brush = Brush.linearGradient(
            listOf(CreamySoft, TjGold.copy(alpha = 0.85f), Creamy, TjGoldSoft)
        ),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
    )

/** Comments mix 4+1: pearl glass sheet ka container rang. */
@Composable
fun tjPearlSheetColor(): Color =
    if (MaterialTheme.colorScheme.isDark) UniverseGlassDark
    else PearlLavenderSoft.copy(alpha = 0.92f)

/**
 * Comments mix 4+1 ka sapphire top: gehra sapphire patti, safed
 * serif title, gold kinari line — pearl glass sheet ke upar.
 */
@Composable
fun TjSapphireSheetTop(
    title: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
            .background(
                Brush.horizontalGradient(
                    listOf(RoyalSapphireInk, RoyalSapphireDeep, RoyalSapphire)
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = TjPremiumTokens.SpaceMd,
                vertical = TjPremiumTokens.SpaceSm
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TjTopMark(size = 30.dp)
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, TjGold, Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Threaded comments ki rail (mix 4+1): sapphire nuqta + pearl
 * lakeer avatar ke saath, taake har comment ek dhagay mein bandha
 * lage. Sirf sajawat hai — tap/avatar ka kaam caller ka hi hai.
 */
@Composable
fun TjThreadRail(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.width(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(RoyalSapphireSoft, RoyalSapphireDeep))
                )
                .border(1.dp, TjGold.copy(alpha = 0.7f), CircleShape)
        )
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(44.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            RoyalSapphire.copy(alpha = 0.65f),
                            PearlLavender.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * BATCH 4 (2027-01-01) shared shaklein — Calls approved set (list
 * creamy lavender, video full-screen bubble controls, recent aqua
 * bubbles, voice glowing orb), Create approved (radial orb menu,
 * post editor coral, camera Create 3 heart, option cards aqua),
 * Search aqua, Friends coral, Settings 3+4 (sapphire top toggles +
 * pearl cards), Login/Create/Welcome/Forgot original 4 (gold +
 * creamy; colour-swapped versions REJECTED, istemal nahi).
 * Sirf shakl/rang; caller ke features/testTags/locks waisay hi.
 */

/** Video/voice call controls ka tairta bubble bar: gehra pearl
 *  glass, gold kinari — full-screen video par safed icon parhe
 *  jate hain, creamy lavender list se pehchan milti hai. */
fun Modifier.tjCallBubbleBar(): Modifier = this
    .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
    .background(
        Brush.verticalGradient(
            listOf(
                PearlLavenderInk.copy(alpha = 0.78f),
                PearlLavenderDeep.copy(alpha = 0.72f)
            )
        )
    )
    .border(
        width = 1.2.dp,
        brush = Brush.linearGradient(
            listOf(PearlLavender.copy(alpha = 0.8f), TjGold.copy(alpha = 0.75f), AquaMint.copy(alpha = 0.7f))
        ),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
    )
    .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceMd)

/** Voice call glowing orb: avatar ke gird pearl/aqua chamak aur
 *  gold ring (approved voice design). Content caller ka avatar hai. */
@Composable
fun TjGlowingVoiceOrb(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.size(172.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(172.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            AquaMint.copy(alpha = 0.38f),
                            PearlLavender.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(148.dp)
                .shadow(18.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(CreamySoft, PearlLavenderSoft, PearlLavender.copy(alpha = 0.75f))
                    )
                )
                .border(1.8.dp, TjGoldBrush, CircleShape)
                .padding(TjPremiumTokens.SpaceSm),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/** Create 3 heart orb: coral/rose dil, gold ring — Create hub aur
 *  camera (Go Live) full-screen ki pehchan. Sajawat hai, tap ka
 *  kaam caller ke maujooda button ka hi rehta hai. */
@Composable
fun TjCreateHeartOrb(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(14.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(CreamySoft, SunsetCoralSoft, SunsetCoral.copy(alpha = 0.85f))
                )
            )
            .border(1.6.dp, TjGoldBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = RoseDeep,
            modifier = Modifier.size((size.value * 0.52f).dp)
        )
        Text(
            text = "TJ",
            style = TextStyle(
                brush = TjGoldBrush,
                fontFamily = TjBrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.2f).sp,
                letterSpacing = 0.4.sp
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (size.value * 0.05f).dp)
        )
    }
}

/** Create option cards aqua (approved): aqua glass, gold kinari. */
@Composable
fun tjAquaSheetColor(): Color =
    if (MaterialTheme.colorScheme.isDark) UniverseGlassDark
    else AquaMintSoft.copy(alpha = 0.92f)

/** Post editor coral (approved): coral glass container. */
@Composable
fun tjCoralSheetColor(): Color =
    if (MaterialTheme.colorScheme.isDark) UniverseGlassDark
    else SunsetCoralSoft.copy(alpha = 0.88f)

/** Settings pearl cards (Design 4) container. */
@Composable
fun tjPearlCardColor(): Color =
    if (MaterialTheme.colorScheme.isDark) UniverseGlassDark
    else PearlLavenderSoft.copy(alpha = 0.62f)

/** Friends coral bubble kinari (approved Friends design). */
fun Modifier.tjCoralBubbleBorder(): Modifier = this.border(
    width = 1.1.dp,
    brush = Brush.linearGradient(
        listOf(SunsetCoral.copy(alpha = 0.7f), TjGold.copy(alpha = 0.6f), SunsetCoralSoft)
    ),
    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
)

/** Search aqua bubble kinari (approved Search design). */
fun Modifier.tjAquaBubbleBorder(): Modifier = this.border(
    width = 1.1.dp,
    brush = Brush.linearGradient(
        listOf(AquaMint.copy(alpha = 0.8f), TjGold.copy(alpha = 0.55f), AquaMintSoft)
    ),
    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
)

/** Auth original 4 gold frame: creamy card, gold kinari. Rang
 *  swapped wala design rejected hai — ye original gold/creamy hai. */
fun Modifier.tjAuthGoldFrame(): Modifier = this.border(
    width = 1.4.dp,
    brush = Brush.linearGradient(
        listOf(TjGoldDeep, TjGold, TjGoldSoft, TjGoldDeep)
    ),
    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
)

/** Sapphire top (Settings Design 3) ke rang shortcut. */
val TjSettingsSapphire: TjScreenColour = TjScreenColour.ROYAL_SAPPHIRE

/** Coral ink — post editor heading writing. */
val TjCoralInk: Color = SunsetCoralInk

/** Aqua deep/ink — search/create option writing. */
val TjAquaDeep: Color = AquaMintDeep
val TjAquaInk: Color = AquaMintInk


/**
 * BATCH 5 FINAL (2027-01-01) inner screens/sheets/dialogs shared
 * shaklein. Har inner screen ka EK rang ([TjScreenColours] map);
 * creamy bunyad + gold kinari branding har jagah. Sirf shakl/rang —
 * caller ke features, testTags, locks aur back kaam waisay hi.
 */

/** Inner sheet/dialog ka container rang: screen ke rang ki naram
 *  glass tint (gehri writing parhi jati hai), dark mein dark royal. */
@Composable
fun tjSheetColor(colour: TjScreenColour): Color =
    if (MaterialTheme.colorScheme.isDark) UniverseGlassDark
    else colour.family().soft.copy(alpha = 0.94f)

/** Inner bubble card kinari: screen rang + gold (smaller options). */
fun Modifier.tjInnerBubbleBorder(colour: TjScreenColour): Modifier = this.border(
    width = 1.1.dp,
    brush = Brush.linearGradient(
        listOf(colour.family().main.copy(alpha = 0.75f), TjGold.copy(alpha = 0.55f), colour.family().soft)
    ),
    shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
)

/** Inner sheet/dialog ka top: screen rang ki gehri patti, safed
 *  serif title, gold TJ nishan + gold kinari line. */
@Composable
fun TjInnerSheetTop(
    colour: TjScreenColour,
    title: String,
    modifier: Modifier = Modifier
) {
    val family = colour.family()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TjPremiumTokens.RadiusMd))
            .background(
                Brush.horizontalGradient(listOf(family.ink, family.deep, family.main))
            )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = TjPremiumTokens.SpaceMd,
                vertical = TjPremiumTokens.SpaceSm
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TjTopMark(size = 30.dp)
            Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, TjGold, Color.Transparent)
                    )
                )
        )
    }
}

/** Story 3 tray bubbles: aqua glass bubble, gold kinari — har story
 *  gol bubble mein (Design 3; Story 1 rejected, istemal nahi). */
@Composable
fun Modifier.tjStoryTrayBubble(): Modifier {
    val dark = MaterialTheme.colorScheme.isDark
    return this
        .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
        .background(
            Brush.verticalGradient(
                if (dark) {
                    listOf(AquaMintDeep.copy(alpha = 0.35f), TjDarkRoyalMid)
                } else {
                    listOf(CreamySoft, AquaMintSoft.copy(alpha = 0.75f))
                }
            )
        )
        .border(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                listOf(AquaMint.copy(alpha = 0.8f), TjGold.copy(alpha = 0.55f), AquaMintSoft)
            ),
            shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
        )
}

/** Story 4 sapphire frame viewer: full-screen story ke gird royal
 *  sapphire frame, gold kinari line andar. Media waisa hi. */
fun Modifier.tjSapphireViewerFrame(): Modifier = this
    .padding(6.dp)
    .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
    .border(
        width = 2.5.dp,
        brush = Brush.linearGradient(
            listOf(RoyalSapphireInk, RoyalSapphire, TjGold.copy(alpha = 0.85f), RoyalSapphireDeep)
        ),
        shape = RoundedCornerShape(TjPremiumTokens.RadiusLg)
    )

package com.torjanan.tjchatt.ui.theme

import androidx.compose.ui.graphics.Color

// TJ CHATT Brand Emerald & Obsidian Palette (Home Identity)
val EmeraldDeep = Color(0xFF041E12)
val EmeraldDark = Color(0xFF07341E)
val EmeraldPrimary = Color(0xFF0E9F57)
val EmeraldBright = Color(0xFF14C96C)
val EmeraldNeon = Color(0xFF28EC85)
val EmeraldTeal = Color(0xFF0D9488)
val EmeraldSoft = Color(0xFFE6F7EE)
val EmeraldSoftDark = Color(0xFF11291E)

// TJ CHATT DIGITAL UNIVERSE — Cosmic & Multicolor Identities
val UniverseVoid = Color(0xFF04060E)
val UniverseMidnight = Color(0xFF080D1E)
val UniverseNebula = Color(0xFF101834)
val UniverseGlassDark = Color(0xB80E1428)
val UniverseGlassLight = Color(0xECFFFFFF)
val SpecularWhiteHigh = Color(0x38FFFFFF)
val SpecularWhiteLow = Color(0x0DFFFFFF)

// Royal Purple & Violet (TJ AI & Reels)
val VioletDeep = Color(0xFF1E083D)
val RoyalPurple = Color(0xFF7C3AED)
val VioletNeon = Color(0xFFB366FF)
val VioletSoft = Color(0xFFEDE9FE)

// Electric Blue & Neon Cyan (Chats & Universe)
val ElectricBlueDeep = Color(0xFF061534)
val ElectricBlue = Color(0xFF2563EB)
val NeonCyan = Color(0xFF06B6D4)
val SkyCyan = Color(0xFF38BDF8)

// Reels (Purple, Pink & Gold)
val ReelsDeep = Color(0xFF240736)
val CosmicPink = Color(0xFFEC4899)
val MagentaGlow = Color(0xFFF472B6)

// Yellow Heart & Golden Highlights
val YellowHeartGold = Color(0xFFFACC15)
val GoldenAmber = Color(0xFFF59E0B)
val GoldenDeep = Color(0xFF78350F)

// Calls (Green & Aqua)
val CallsDeep = Color(0xFF032321)
val AquaTeal = Color(0xFF14B8A6)
val AquaMint = Color(0xFF2DD4BF)

// Notifications (Sunset Orange & Coral)
val SunsetDeep = Color(0xFF310E08)
val SunsetOrange = Color(0xFFF97316)
val CoralWarm = Color(0xFFFB7185)

// Profile & Friends (Blue, Violet, Gold & Indigo)
val ProfileDeep = Color(0xFF0E0C2E)
val ProfileIndigo = Color(0xFF5B52F0)
val FriendsDeep = Color(0xFF091732)
val FriendsIndigo = Color(0xFF6366F1)

// Light Mode Surfaces (Clean Editorial Glass)
val LightBackground = Color(0xFFF1F5FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF6)
val LightOnSurface = Color(0xFF0B1320)
val LightOnSurfaceMuted = Color(0xFF526277)
val LightOutline = Color(0xFFD0DCE9)

// Dark Mode Surfaces (Next-Gen Midnight Obsidian Spatial Void)
val DarkBackground = Color(0xFF050711)
val DarkSurface = Color(0xCC0D1326)
val DarkSurfaceVariant = Color(0xCC16203D)
val DarkOnSurface = Color(0xFFF5F7FC)
val DarkOnSurfaceMuted = Color(0xFF9FB0CC)
val DarkOutline = Color(0xFF2B395E)

// Accessible variants for text-bearing surfaces with white text (WCAG >= 4.5:1).
// The bright tokens above stay for icons/accents on dark headers, where they pass;
// these darker variants are for light-mode primary/error and pill gradients.
// Ratios vs white: Emerald 5.42, Teal 5.47, Cyan 5.36, Pink 6.04, Orange 5.18,
// Coral 6.29, Amber 5.02, Indigo 6.29, Violet 7.10, DeclineRed 6.47.
val EmeraldPrimaryOnLight = Color(0xFF0B7A42)
val EmeraldTealOnLight = Color(0xFF0F766E)
val NeonCyanOnLight = Color(0xFF0E7490)
val CosmicPinkOnLight = Color(0xFFBE185D)
val SunsetOrangeOnLight = Color(0xFFC2410C)
val CoralWarmOnLight = Color(0xFFBE123C)
val GoldenAmberOnLight = Color(0xFFB45309)
val FriendsIndigoOnLight = Color(0xFF4F46E5)
val VioletOnLight = Color(0xFF6D28D9)
val CallDeclineRedOnLight = Color(0xFFB91C1C)

// Semantic Colors
val LiveCrimson = Color(0xFFFF1744)
val LiveRose = Color(0xFFFF4D6D)
val LiveGold = Color(0xFFFFD166)
val LiveCrimsonOnLight = Color(0xFFB71C1C) // white text on LIVE pills
val CallAcceptGreen = Color(0xFF16A34A)
val CallDeclineRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val InfoBlue = Color(0xFF3B82F6)

/**
 * Per-domain color identity across TJ CHATT DIGITAL UNIVERSE so every major section
 * carries a distinct, balanced chromatic signature while staying cohesive.
 */
enum class TjUniverseSection {
    HOME,
    CHATS,
    REELS,
    CALLS,
    AI,
    EXPLORE,
    NOTIFICATIONS,
    PROFILE,
    FRIENDS,
    SETTINGS,
    LIVE
}

data class TjSectionAccent(
    val headerGradient: List<Color>,
    val accent: Color,
    val accentSecondary: Color,
    val pillGradient: List<Color>,
    val onAccent: Color = Color.White
)

fun TjUniverseSection.accent(): TjSectionAccent = when (this) {
    TjUniverseSection.HOME -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB051314), Color(0xDF07231C), Color(0xD90A2D2B)),
        accent = EmeraldPrimary,
        accentSecondary = EmeraldTeal,
        pillGradient = listOf(EmeraldPrimaryOnLight, EmeraldTealOnLight)
    )
    TjUniverseSection.CHATS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB050C22), Color(0xDF0B1E47), Color(0xD90A324D)),
        accent = ElectricBlue,
        accentSecondary = SkyCyan,
        pillGradient = listOf(ElectricBlue, NeonCyanOnLight)
    )
    TjUniverseSection.REELS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB150626), Color(0xDF2D0C42), Color(0xD9470D3B)),
        accent = CosmicPink,
        accentSecondary = YellowHeartGold,
        pillGradient = listOf(RoyalPurple, CosmicPinkOnLight)
    )
    TjUniverseSection.CALLS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB041819), Color(0xDF062E2A), Color(0xD9093F39)),
        accent = AquaTeal,
        accentSecondary = AquaMint,
        pillGradient = listOf(EmeraldPrimaryOnLight, EmeraldTealOnLight)
    )
    TjUniverseSection.AI -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB100728), Color(0xDF210E4B), Color(0xD92F1466)),
        accent = RoyalPurple,
        accentSecondary = VioletNeon,
        pillGradient = listOf(RoyalPurple, VioletOnLight)
    )
    TjUniverseSection.EXPLORE -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB050816), Color(0xDF0C1333), Color(0xD91A1242)),
        accent = SkyCyan,
        accentSecondary = VioletNeon,
        pillGradient = listOf(ElectricBlue, RoyalPurple, CosmicPinkOnLight)
    )
    TjUniverseSection.NOTIFICATIONS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB1F0A07), Color(0xDF38130D), Color(0xD9471822)),
        accent = SunsetOrange,
        accentSecondary = CoralWarm,
        pillGradient = listOf(SunsetOrangeOnLight, CoralWarmOnLight)
    )
    TjUniverseSection.PROFILE -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB0A0922), Color(0xDF181447), Color(0xD9281A56)),
        accent = ProfileIndigo,
        accentSecondary = GoldenAmber,
        pillGradient = listOf(ElectricBlue, RoyalPurple, GoldenAmberOnLight)
    )
    TjUniverseSection.FRIENDS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB071026), Color(0xDF10204A), Color(0xD90C3340)),
        accent = FriendsIndigo,
        accentSecondary = AquaTeal,
        pillGradient = listOf(FriendsIndigoOnLight, EmeraldTealOnLight)
    )
    TjUniverseSection.LIVE -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB220512), Color(0xDF3B071C), Color(0xD94D0B2B)),
        accent = LiveCrimson,
        accentSecondary = LiveGold,
        pillGradient = listOf(LiveCrimsonOnLight, CoralWarmOnLight, CosmicPinkOnLight)
    )
    TjUniverseSection.SETTINGS -> TjSectionAccent(
        headerGradient = listOf(Color(0xEB080E1E), Color(0xDF111B33), Color(0xD9182542)),
        accent = SkyCyan,
        accentSecondary = EmeraldBright,
        pillGradient = listOf(ElectricBlue, EmeraldTealOnLight)
    )
}

package com.torjanan.tjchatt.ui.theme

import androidx.compose.ui.graphics.Color

// TJ CHATT premium violet & obsidian palette (single identity, phase-2 redo)
val EmeraldDeep = Color(0xFF14092E)
val EmeraldDark = Color(0xFF1E1042)
val EmeraldPrimary = Color(0xFF7C3AED)
val EmeraldBright = Color(0xFFA78BFA)
val EmeraldNeon = Color(0xFFC4B5FD)
val EmeraldTeal = Color(0xFF6D28D9)
val EmeraldSoft = Color(0xFFEDE9FE)
val EmeraldSoftDark = Color(0xFF2A1B52)

// TJ CHATT DIGITAL UNIVERSE — warm plum-brown dark identity (no blue void;
// creamy light is the default, dark stays soft and warm to match).
val UniverseVoid = Color(0xFF1D1216)
val UniverseMidnight = Color(0xFF26181E)
val UniverseNebula = Color(0xFF33202A)
val UniverseGlassDark = Color(0xE62E1D24)
val UniverseGlassLight = Color(0xF5FFF6E8)
val SpecularWhiteHigh = Color(0x38FFFFFF)
val SpecularWhiteLow = Color(0x0DFFFFFF)

// Royal Purple & Violet (TJ AI & Reels)
val VioletDeep = Color(0xFF1B0B38)
val RoyalPurple = Color(0xFF7C3AED)
val VioletNeon = Color(0xFFB79CFF)
val VioletSoft = Color(0xFFEDE9FE)

// Electric Blue & Neon Cyan (Chats & Universe)
val ElectricBlueDeep = Color(0xFF120B33)
val ElectricBlue = Color(0xFF6366F1)
val NeonCyan = Color(0xFF818CF8)
val SkyCyan = Color(0xFFA5B4FC)

// Reels (Purple, Pink & Gold)
val ReelsDeep = Color(0xFF1D0B33)
val CosmicPink = Color(0xFFC026D3)
val MagentaGlow = Color(0xFFE879F9)

// Yellow Heart & Golden Highlights
val YellowHeartGold = Color(0xFFFACC15)
val GoldenAmber = Color(0xFFF59E0B)
val GoldenDeep = Color(0xFF78350F)

// Calls (Green & Aqua)
val CallsDeep = Color(0xFF0B1F24)
val AquaTeal = Color(0xFF2DD4BF)
val AquaMint = Color(0xFF5EEAD4)

// Notifications (Sunset Orange & Coral)
val SunsetDeep = Color(0xFF241126)
val SunsetOrange = Color(0xFFF59E0B)
val CoralWarm = Color(0xFFFB7185)

// Profile & Friends (Blue, Violet, Gold & Indigo)
val ProfileDeep = Color(0xFF150E33)
val ProfileIndigo = Color(0xFF7C6CF0)
val FriendsDeep = Color(0xFF120E30)
val FriendsIndigo = Color(0xFF818CF8)

// Creamy premium tones (Abdul, 2026-12-25: more creamy colours, readable
// writing over glass). Cream surfaces carry dark text at high contrast.
val Cream = Color(0xFFFFF6E8)
val CreamSoft = Color(0xFFFFFBF2)
val CreamDeep = Color(0xFFF3E3C8)
val CreamAccent = Color(0xFFF7D9A8)
val CreamOnDark = Color(0xFFFFEFD5)

// Rose & gold accents (Abdul's rose identity): soft fills for glass, deep
// variants where white text sits on top (RoseDeep vs white = 5.49:1,
// GoldDeep vs white = 5.39:1, RoseDeep on Cream = 5.13:1).
val RoseSoft = Color(0xFFF6B8C6)
val RosePrimary = Color(0xFFE35D8C)
val RoseDeep = Color(0xFFB83A63)
val GoldSoft = Color(0xFFF2C078)
val GoldWarm = Color(0xFFD9A05B)
val GoldDeep = Color(0xFF9C5A1E)
val DustyRose = Color(0xFFC97B84)

// Light Mode Surfaces (creamy editorial glass)
val LightBackground = Cream
val LightSurface = CreamSoft
val LightSurfaceVariant = Color(0xFFF6EAD8)
val LightOnSurface = Color(0xFF221A12)
val LightOnSurfaceMuted = Color(0xFF57493A)
val LightOutline = Color(0xFFE4D3B8)

// Dark Mode Surfaces (soft warm plum-brown, never a blue void)
val DarkBackground = Color(0xFF211417)
val DarkSurface = Color(0xFF2E1D22)
val DarkSurfaceVariant = Color(0xFF3D2930)
val DarkOnSurface = Cream
val DarkOnSurfaceMuted = Color(0xFFD8CBB8)
val DarkOutline = Color(0xFF5C424C)

// Accessible variants for text-bearing surfaces with white text (WCAG >= 4.5:1).
// The bright tokens above stay for icons/accents on dark headers, where they pass;
// these darker variants are for light-mode primary/error and pill gradients.
// Ratios vs white: Emerald 5.42, Teal 5.47, Cyan 5.36, Pink 6.04, Orange 5.18,
// Coral 6.29, Amber 5.02, Indigo 6.29, Violet 7.10, DeclineRed 6.47.
val EmeraldPrimaryOnLight = Color(0xFF6D28D9)
val EmeraldTealOnLight = Color(0xFF5B21B6)
val NeonCyanOnLight = Color(0xFF4338CA)
val CosmicPinkOnLight = Color(0xFFA21CAF)
val SunsetOrangeOnLight = Color(0xFFB45309)
val CoralWarmOnLight = Color(0xFFBE123C)
val GoldenAmberOnLight = Color(0xFFB45309)
val FriendsIndigoOnLight = Color(0xFF4F46E5)
val VioletOnLight = Color(0xFF6D28D9)
val CallDeclineRedOnLight = Color(0xFFB91C1C)

// Colourised glass tone stops (one token home for the whole glass family;
// selected chips pair these with a stronger creamy scrim so writing stays
// readable in light and dark — VVIP polish, Abdul 2026-12-31).
val GlassSuccessLight = Color(0xFF7FCB9B)
val GlassSuccessDeep = Color(0xFF2E9E6B)
val GlassGoldLight = Color(0xFFFDE68A)
val GlassGoldDeep = Color(0xFFB45309)
val GlassSkyLight = Color(0xFF7DD3FC)
val GlassSky = Color(0xFF0EA5E9)
val GlassSkyDeep = Color(0xFF0369A1)
val GlassVioletLight = Color(0xFFC4B5FD)
val GlassViolet = Color(0xFF8B5CF6)
val GlassVioletDeep = Color(0xFF6D28D9)
val GlassTealLight = Color(0xFF5EEAD4)
val GlassTeal = Color(0xFF14B8A6)
val GlassTealDeep = Color(0xFF0F766E)
val GlassOrangeLight = Color(0xFFFDBA74)
val GlassOrange = Color(0xFFF97316)
val GlassOrangeDeep = Color(0xFFC2410C)
val GlassPinkLight = Color(0xFFF9A8D4)
val GlassPink = Color(0xFFEC4899)
val GlassPinkDeep = Color(0xFFBE185D)

// Per-option identity colours (Abdul: har option apne rang mein). Bright
// stops are for icons/accents; Deep stops carry white selected-chip text
// at WCAG AA contrast.
val OptionHome = Color(0xFFEC4899)
val OptionHomeDeep = Color(0xFFBE185D)
val OptionChats = Color(0xFF14B8A6)
val OptionChatsDeep = Color(0xFF0F766E)
val OptionReels = Color(0xFF8B5CF6)
val OptionReelsDeep = Color(0xFF6D28D9)
val OptionCitizens = Color(0xFFF97316)
val OptionCitizensDeep = Color(0xFFC2410C)
val OptionComment = Color(0xFF0EA5E9)
val OptionCommentDeep = Color(0xFF0369A1)
val OptionShare = Color(0xFFFF4D8D)
val OptionFavourite = Color(0xFFF59E0B)
val OptionFavouriteDeep = Color(0xFFB45309)
val OptionSound = Color(0xFF2DD4BF)
val OptionMore = Color(0xFFA78BFA)
val OptionAi = Color(0xFF7C3AED)
val OptionAiDeep = Color(0xFF5B21B6)
val OptionFriends = Color(0xFF6366F1)
val OptionSearch = Color(0xFF38BDF8)
val OptionSettings = Color(0xFF64748B)
val OptionCalls = Color(0xFF22C55E)
val OptionCallsDeep = Color(0xFF15803D)
val OptionNotifications = Color(0xFFF97316)
val ReportOrange = Color(0xFFF97316)
val DownloadInk = Color(0xFF3A1F28)
val BrandBrown = Color(0xFF6B3A14)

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

fun TjUniverseSection.accent(isDark: Boolean = false): TjSectionAccent {
    // One creamy rose/gold identity across every section (Abdul rejected the
    // old rainbow per-section colours and the dark violet/blue look). Light
    // headers are creamy soft with dark writing; dark headers are warm
    // plum-brown with cream writing. LIVE keeps a crimson accent only.
    val isLive = this == TjUniverseSection.LIVE
    return TjSectionAccent(
        headerGradient = if (isDark) {
            listOf(Color(0xF22B1A20), Color(0xF23A222B), Color(0xE64A2C36))
        } else {
            listOf(Color(0xF2FFFBF2), Color(0xF2FFE9D6), Color(0xE6F9DCC4))
        },
        accent = when {
            isLive -> LiveCrimson
            isDark -> RoseSoft
            else -> RoseDeep
        },
        accentSecondary = when {
            isLive -> LiveRose
            isDark -> GoldSoft
            else -> GoldDeep
        },
        pillGradient = if (isLive) {
            listOf(LiveCrimsonOnLight, CoralWarmOnLight)
        } else {
            listOf(RoseDeep, Color(0xFFA62B52))
        }
    )
}

// Scene accent tokens (VVIP design system: har rang ek hi ghar mein,
// screens mein scattered Color(0x..) nahi — Abdul 2026-12-31).
val TjScene0AFFF6E8 = Color(0x0AFFF6E8)
val TjScene12F97316 = Color(0x12F97316)
val TjScene14FFF6E8 = Color(0x14FFF6E8)
val TjScene16F472B6 = Color(0x16F472B6)
val TjScene181E293B = Color(0x181E293B)
val TjScene26FFF3E0 = Color(0x26FFF3E0)
val TjScene28FFF3E0 = Color(0x28FFF3E0)
val TjScene3304060E = Color(0x3304060E)
val TjScene331E1205 = Color(0x331E1205)
val TjScene38090B1A = Color(0x38090B1A)
val TjScene4D04060E = Color(0x4D04060E)
val TjScene73FFEFDB = Color(0x73FFEFDB)
val TjScene8CFFF6E8 = Color(0x8CFFF6E8)
val TjScene90101730 = Color(0x90101730)
val TjSceneCC2B1A20 = Color(0xCC2B1A20)
val TjSceneD9FFF3E0 = Color(0xD9FFF3E0)
val TjSceneD9FFFBF2 = Color(0xD9FFFBF2)
val TjSceneDC0B1124 = Color(0xDC0B1124)
val TjSceneF2FDE8EC = Color(0xF2FDE8EC)
val TjSceneF2FFFBF2 = Color(0xF2FFFBF2)
val TjSceneF52E1D24 = Color(0xF52E1D24)
val TjSceneF7FFFBF2 = Color(0xF7FFFBF2)
val TjSceneFF0096C7 = Color(0xFF0096C7)
val TjSceneFF03140A = Color(0xFF03140A)
val TjSceneFF0A2A66 = Color(0xFF0A2A66)
val TjSceneFF0E1428 = Color(0xFF0E1428)
val TjSceneFF1A0812 = Color(0xFF1A0812)
val TjSceneFF1A1424 = Color(0xFF1A1424)
val TjSceneFF1D071D = Color(0xFF1D071D)
val TjSceneFF2A1020 = Color(0xFF2A1020)
val TjSceneFF2C1909 = Color(0xFF2C1909)
val TjSceneFF33061F = Color(0xFF33061F)
val TjSceneFF33231A = Color(0xFF33231A)
val TjSceneFF34A853 = Color(0xFF34A853)
val TjSceneFF34D399 = Color(0xFF34D399)
val TjSceneFF3A222B = Color(0xFF3A222B)
val TjSceneFF3E0A2F = Color(0xFF3E0A2F)
val TjSceneFF4285F4 = Color(0xFF4285F4)
val TjSceneFF45303A = Color(0xFF45303A)
val TjSceneFF4A2C36 = Color(0xFF4A2C36)
val TjSceneFF6E4A55 = Color(0xFF6E4A55)
val TjSceneFF8C5B28 = Color(0xFF8C5B28)
val TjSceneFFC98A2D = Color(0xFFC98A2D)
val TjSceneFFD6336C = Color(0xFFD6336C)
val TjSceneFFD99E52 = Color(0xFFD99E52)
val TjSceneFFEA4335 = Color(0xFFEA4335)
val TjSceneFFF472B6 = Color(0xFFF472B6)
val TjSceneFFFB923C = Color(0xFFFB923C)
val TjSceneFFFBBC05 = Color(0xFFFBBC05)
val TjSceneFFFBBF24 = Color(0xFFFBBF24)
val TjSceneFFFF8A80 = Color(0xFFFF8A80)
val TjSceneFFFFB4AB = Color(0xFFFFB4AB)
val TjSceneFFFFD9C9 = Color(0xFFFFD9C9)
val TjSceneFFFFE3EC = Color(0xFFFFE3EC)
val TjSceneFFFFE49E = Color(0xFFFFE49E)
val TjSceneFFFFF3E0 = Color(0xFFFFF3E0)
val TjSceneFFFFF3E4 = Color(0xFFFFF3E4)

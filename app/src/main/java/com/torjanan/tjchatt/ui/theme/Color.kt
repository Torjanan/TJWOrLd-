package com.torjanan.tjchatt.ui.theme

import androidx.compose.ui.graphics.Color

// TJ CHATT premium violet & obsidian palette (single identity, phase-2 redo)
val EmeraldDeep = Color(0xFF14092E)
val EmeraldDark = Color(0xFF1E1042)
val EmeraldPrimary = Color(0xFF1C3273)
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
val RoyalPurple = Color(0xFF6B56A6)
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

// Semantic Colors
val LiveCrimson = Color(0xFFFF1744)
val LiveRose = Color(0xFFFF4D6D)
val LiveGold = Color(0xFFFFD166)
val LiveCrimsonOnLight = Color(0xFFB71C1C) // white text on LIVE pills
val CallAcceptGreen = Color(0xFF16A34A)
val CallDeclineRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val InfoBlue = Color(0xFF3B82F6)

// Home Screen Pearl Glass Reference Palette (exact visual match)
val PearlCream = Color(0xFFFBF5EE)
val PearlCreamWarm = Color(0xFFF7ECE1)
val PearlAquaMint = Color(0xFFCDEAE3)
val PearlAquaMintDeep = Color(0xFFA8D9CF)
val PearlBlushPink = Color(0xFFF5D8DC)
val PearlBlushSoft = Color(0xFFF8E5E7)
val PearlGlassFill = Color(0xBFFFFDF9)
val PearlGlassMintTint = Color(0x52BBE3DA)
val PearlGlassBlushTint = Color(0x47F4D2D8)
val RoyalNavyDeep = Color(0xFF1A275A)
val RoyalNavySapphire = Color(0xFF101E4E)
val RoyalNavyBright = Color(0xFF283C85)
val RoyalNavyMuted = Color(0xFF566082)
val RoyalGoldLight = Color(0xFFF9E6AD)
val RoyalGold = Color(0xFFD5A94E)
val RoyalGoldDeep = Color(0xFFA37322)
val AquaLinkTeal = Color(0xFF1B8F8A)
val AquaOrbTint = Color(0xFF8CD5CA)
val VerifiedBlue = Color(0xFF2B84F0)
val CoralHeartWarm = Color(0xFFE77E75)
val BadgeRose = Color(0xFFF0557A)
val PearlDarkBase = Color(0xFF1A1424)
val PearlDarkMint = Color(0xFF1B2B30)
val PearlDarkBlush = Color(0xFF2E1A26)
val PearlLavender = Color(0xFFECE4F6)
val PearlLavenderSoft = Color(0xFFF3EEFA)
val PearlLavenderDeep = Color(0xFF6B56A6)
val SunsetCoral = Color(0xFFF4958A)
val SunsetCoralDeep = Color(0xFFD65E58)
val RoyalSapphire = Color(0xFF233A7E)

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
    // Cohesive Pearl Glass & Royal Gold identity using approved hues:
    // Creamy Pearl, Aqua Mint, Pearl Lavender, Sunset Coral, Royal Sapphire & Gold.
    // Light headers stay bright/creamy (luminance > 0.6f); dark headers stay warm (red > blue).
    val isLive = this == TjUniverseSection.LIVE
    val headerGradient = if (isDark) {
        when (this) {
            TjUniverseSection.LIVE -> listOf(Color(0xF233151B), Color(0xF2441C26), Color(0xE6361922))
            TjUniverseSection.AI -> listOf(Color(0xF22B1C2E), Color(0xF23A243C), Color(0xE6322030))
            else -> listOf(Color(0xF22B1A20), Color(0xF23A222B), Color(0xE64A2C36))
        }
    } else {
        when (this) {
            TjUniverseSection.CHATS, TjUniverseSection.CALLS ->
                listOf(Color(0xF5FDF9F3), Color(0xF2EBF7F4), Color(0xE6FBF3EB))
            TjUniverseSection.AI, TjUniverseSection.REELS ->
                listOf(Color(0xF5FDF9F3), Color(0xF2F1EBF8), Color(0xE6F9EDF0))
            TjUniverseSection.NOTIFICATIONS, TjUniverseSection.LIVE ->
                listOf(Color(0xF5FDF9F3), Color(0xF2FCEEEB), Color(0xE6FAF1E6))
            else ->
                listOf(Color(0xF5FFFDF8), Color(0xF2F5F4F0), Color(0xE6FBF0E4))
        }
    }
    return TjSectionAccent(
        headerGradient = headerGradient,
        accent = when {
            isLive -> LiveCrimson
            isDark -> RoyalGoldLight
            this == TjUniverseSection.CHATS || this == TjUniverseSection.CALLS -> AquaLinkTeal
            this == TjUniverseSection.AI || this == TjUniverseSection.REELS -> PearlLavenderDeep
            this == TjUniverseSection.NOTIFICATIONS -> SunsetCoralDeep
            else -> RoyalNavyDeep
        },
        accentSecondary = when {
            isLive -> SunsetCoral
            isDark -> PearlBlushPink
            else -> RoyalGold
        },
        pillGradient = when {
            isLive -> listOf(LiveCrimsonOnLight, SunsetCoralDeep)
            else -> listOf(RoyalNavyDeep, RoyalSapphire)
        }
    )
}

// ---------------------------------------------------------------------------
// Merged GitHub Batch 1-5 redesign tokens (6 approved families + Gold).
// Appended without modifying existing Studio tokens above so both sides of
// the Studio/GitHub merge compile cleanly together.
// ---------------------------------------------------------------------------

// Creamy (Design 1 foundation)
val Creamy = Color(0xFFFFF6E8)
val CreamySoft = Color(0xFFFFFBF2)
val CreamyDeep = Color(0xFF8C6B43)
val CreamyInk = Color(0xFF3A2A1A)

// Aqua Mint (Design 8: Home, Search, Story)
val AquaMintSoft = Color(0xFFD6F2EB)
val AquaMintDeep = Color(0xFF146B60)
val AquaMintInk = Color(0xFF0E4942)

// Sunset Coral (Design 9: Profile, Post, Citizens, Friends, Notifications, Create)
val SunsetCoralSoft = Color(0xFFFDE6E2)
val SunsetCoralInk = Color(0xFF7A2420)

// Pearl Lavender (Design 11: Chats, Groups, Comments, TJ AI)
val PearlLavenderInk = Color(0xFF3B2C66)

// Royal Sapphire (Design 10: LIVE top, Chats top, Calls, Settings top)
val RoyalSapphireSoft = Color(0xFFE1E8F8)
val RoyalSapphireDeep = Color(0xFF1C3273)
val RoyalSapphireInk = Color(0xFF12214F)

// Royal Gold (Design 2: branding, wordmark, TJ AI orb, rims)
val TjGold = Color(0xFFD5A94E)
val TjGoldSoft = Color(0xFFF7E2AE)
val TjGoldDeep = Color(0xFF8A5E14)
val TjGoldDark = Color(0xFF4A310A)
val TjGoldInk = Color(0xFF3F2806)

// Dark Royal Gold backdrop (dark mode)
val TjDarkRoyalTop = Color(0xFF181122)
val TjDarkRoyalMid = Color(0xFF23172B)
val TjDarkRoyalBottom = Color(0xFF16101D)

// Named helper tokens referenced by merged screens/components
val GlassPink = Color(0xFFF8DCE4)
val OptionShare = Color(0xFF233A7E)
val DownloadInk = Color(0xFF1B4F4A)
val ReportOrange = Color(0xFFB45309)

// Scene tint constants referenced by merged screens/components
val TjScene12F97316 = Color(0x12F97316)
val TjScene16F472B6 = Color(0x16F472B6)
val TjScene181E293B = Color(0x181E293B)
val TjScene28FFF3E0 = Color(0x28FFF3E0)
val TjScene3304060E = Color(0x3304060E)
val TjScene331E1205 = Color(0x331E1205)
val TjScene38090B1A = Color(0x38090B1A)
val TjScene4D04060E = Color(0x4D04060E)
val TjScene90101730 = Color(0x90101730)
val TjSceneDC0B1124 = Color(0xDC0B1124)
val TjSceneFF0E1428 = Color(0xFF0E1428)
val TjSceneFF1A0812 = Color(0xFF1A0812)
val TjSceneFF1A1424 = Color(0xFF1A1424)
val TjSceneFF1D071D = Color(0xFF1D071D)
val TjSceneFF33061F = Color(0xFF33061F)
val TjSceneFF45303A = Color(0xFF45303A)
val TjSceneFF6E4A55 = Color(0xFF6E4A55)

/** 4-stop colour family matching Batch 1-5 contract (soft/main/deep/ink). */
data class TjColourFamily(
    val soft: Color,
    val main: Color,
    val deep: Color,
    val ink: Color
)

/** Per-screen single identity colour (6 approved families). */
enum class TjScreenColour {
    CREAMY,
    AQUA_MINT,
    SUNSET_CORAL,
    PEARL_LAVENDER,
    ROYAL_SAPPHIRE,
    GOLD
}

fun TjScreenColour.family(): TjColourFamily = when (this) {
    TjScreenColour.CREAMY -> TjColourFamily(CreamySoft, Creamy, CreamyDeep, CreamyInk)
    TjScreenColour.AQUA_MINT -> TjColourFamily(AquaMintSoft, AquaMint, AquaMintDeep, AquaMintInk)
    TjScreenColour.SUNSET_CORAL -> TjColourFamily(SunsetCoralSoft, SunsetCoral, SunsetCoralDeep, SunsetCoralInk)
    TjScreenColour.PEARL_LAVENDER -> TjColourFamily(PearlLavenderSoft, PearlLavender, PearlLavenderDeep, PearlLavenderInk)
    TjScreenColour.ROYAL_SAPPHIRE -> TjColourFamily(RoyalSapphireSoft, RoyalSapphire, RoyalSapphireDeep, RoyalSapphireInk)
    TjScreenColour.GOLD -> TjColourFamily(TjGoldSoft, TjGold, TjGoldDeep, TjGoldInk)
}

/** Canonical per-screen colour map (Batch 1 & Batch 5 docs). */
object TjScreenColours {
    val Home = TjScreenColour.AQUA_MINT
    val Search = TjScreenColour.AQUA_MINT
    val StoryCreate = TjScreenColour.AQUA_MINT
    val StoryTray = TjScreenColour.AQUA_MINT
    val StoryViewer = TjScreenColour.ROYAL_SAPPHIRE
    val Language = TjScreenColour.AQUA_MINT

    val Chats = TjScreenColour.PEARL_LAVENDER
    val Ai = TjScreenColour.PEARL_LAVENDER
    val TjAiLiveVoice = TjScreenColour.PEARL_LAVENDER
    val Feedback = TjScreenColour.PEARL_LAVENDER
    val NewChat = TjScreenColour.PEARL_LAVENDER

    val Profile = TjScreenColour.SUNSET_CORAL
    val Post = TjScreenColour.SUNSET_CORAL
    val Notifications = TjScreenColour.SUNSET_CORAL
    val EditProfile = TjScreenColour.SUNSET_CORAL
    val Report = TjScreenColour.SUNSET_CORAL
    val AccountDelete = TjScreenColour.SUNSET_CORAL
    val Music = TjScreenColour.SUNSET_CORAL
    val PrivateLocked = TjScreenColour.SUNSET_CORAL
    val FollowRequests = TjScreenColour.SUNSET_CORAL

    val Live = TjScreenColour.ROYAL_SAPPHIRE
    val CoHost = TjScreenColour.ROYAL_SAPPHIRE
    val Blocked = TjScreenColour.ROYAL_SAPPHIRE
    val Privacy = TjScreenColour.ROYAL_SAPPHIRE

    val Reels = TjScreenColour.CREAMY
    val MediaViewer = TjScreenColour.CREAMY
    val HelpAbout = TjScreenColour.CREAMY
    val TermsPolicy = TjScreenColour.CREAMY
    val Diagnostics = TjScreenColour.CREAMY

    val Splash = TjScreenColour.GOLD
    val Favourites = TjScreenColour.GOLD
    val GiftsWallet = TjScreenColour.GOLD
    val CoinPacks = TjScreenColour.GOLD
    val EmailVerification = TjScreenColour.GOLD
}



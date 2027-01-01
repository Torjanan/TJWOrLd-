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

/**
 * REDESIGN 2027-01-01 (Abdul approved designs): exactly six colour
 * families for the whole front end. Har screen ka EK rang
 * ([TjScreenColours]); gold sirf branding ke liye (TJ CHATT wordmark,
 * TJ AI orb, top TJ — Design 2 Dark Royal Gold). Rose ab sirf Like
 * flower / gift pehchan hai, screen rang nahi.
 * Har family: soft = glass tint peeche, main = ring/icon, deep = safed
 * writing wala bhara rang (WCAG AA), ink = soft par gehri writing.
 */
// 1) Pearl Lavender (Design 11 — chatting bubbles / TJ AI)
val PearlLavenderSoft = Color(0xFFE9E2F7)
val PearlLavender = Color(0xFFB7A6E3)
val PearlLavenderDeep = Color(0xFF6D5BA8)
val PearlLavenderInk = Color(0xFF332A52)
// 2) Aqua Mint (Design 8 — Home)
val AquaMintSoft = Color(0xFFD9F5EC)
// AquaMint (0xFF5EEAD4, upar Calls section) isi family ka main rang hai.
val AquaMintDeep = Color(0xFF0F766E)
val AquaMintInk = Color(0xFF0B3B36)
// 3) Sunset Coral (Design 9 — Profile / Post / Citizens)
val SunsetCoralSoft = Color(0xFFFFE3D9)
val SunsetCoral = Color(0xFFFF8A66)
val SunsetCoralDeep = Color(0xFFBE3E2B)
val SunsetCoralInk = Color(0xFF5C2118)
// 4) Royal Sapphire (Design 10 — LIVE top, Chats top, Calls)
val RoyalSapphireSoft = Color(0xFFDCE8FF)
val RoyalSapphire = Color(0xFF5B8DEF)
val RoyalSapphireDeep = Color(0xFF2456C8)
val RoyalSapphireInk = Color(0xFF10275E)
// 5) Creamy (Design 1 — har screen ki bunyad / Reels frame / Settings)
val Creamy = Cream
val CreamySoft = CreamSoft
val CreamyDeep = CreamDeep
val CreamyInk = Color(0xFF4A3820)
// 6) Gold branding (Design 2 Dark Royal Gold — wordmark / TJ AI / top TJ)
val TjGoldSoft = Color(0xFFF6D9A0)
val TjGold = Color(0xFFD9A05B)
val TjGoldDeep = Color(0xFF9C5A1E)
val TjGoldDark = Color(0xFF1B150E) // dark royal surface (warm, blue nahi)
val TjGoldInk = Color(0xFF3A2A10)
// Dark royal header gradient stops (Design 2, garam — neela void nahi).
val TjDarkRoyalTop = Color(0xF21D1710)
val TjDarkRoyalMid = Color(0xF22A2014)
val TjDarkRoyalBottom = Color(0xE63A2C18)

enum class TjScreenColour { PEARL_LAVENDER, AQUA_MINT, SUNSET_CORAL, ROYAL_SAPPHIRE, CREAMY, GOLD }

data class TjColourFamily(
    val soft: Color,
    val main: Color,
    val deep: Color,
    val ink: Color
)

fun TjScreenColour.family(): TjColourFamily = when (this) {
    TjScreenColour.PEARL_LAVENDER ->
        TjColourFamily(PearlLavenderSoft, PearlLavender, PearlLavenderDeep, PearlLavenderInk)
    TjScreenColour.AQUA_MINT ->
        TjColourFamily(AquaMintSoft, AquaMint, AquaMintDeep, AquaMintInk)
    TjScreenColour.SUNSET_CORAL ->
        TjColourFamily(SunsetCoralSoft, SunsetCoral, SunsetCoralDeep, SunsetCoralInk)
    TjScreenColour.ROYAL_SAPPHIRE ->
        TjColourFamily(RoyalSapphireSoft, RoyalSapphire, RoyalSapphireDeep, RoyalSapphireInk)
    TjScreenColour.CREAMY ->
        TjColourFamily(CreamySoft, CreamyDeep, CreamyInk, CreamyInk)
    TjScreenColour.GOLD ->
        TjColourFamily(TjGoldSoft, TjGold, TjGoldDeep, TjGoldInk)
}

/**
 * Per-screen single colour assignment (Abdul 2027-01-01: 86 screens,
 * har screen ek, har screen ka ek rang). Batch 1 mein Home + Chats
 * isi map par bane; baqi screens apne batch mein isi rang par ayengi —
 * map pehle se pakka hai taake koi screen do rangon mein na bante.
 * Creamy bunyad aur gold branding har screen par rehte hain; ye map
 * screen ka PEHCHAN rang hai.
 */
object TjScreenColours {
    val Home = TjScreenColour.AQUA_MINT // Design 1 structure + Design 8 rang
    val Chats = TjScreenColour.PEARL_LAVENDER // Mix 1: creamy bg, pearl bubbles, aqua card, sapphire top
    val ChatDetail = TjScreenColour.PEARL_LAVENDER // Design 16 bubbles
    val Groups = TjScreenColour.PEARL_LAVENDER
    val Comments = TjScreenColour.PEARL_LAVENDER
    val Ai = TjScreenColour.PEARL_LAVENDER // TJ AI orb gold branding ke saath
    val Calls = TjScreenColour.ROYAL_SAPPHIRE
    val Live = TjScreenColour.ROYAL_SAPPHIRE // Design 13, sapphire top, creamy bg
    val Profile = TjScreenColour.SUNSET_CORAL // Design 15 grid
    val Post = TjScreenColour.SUNSET_CORAL
    val Citizens = TjScreenColour.SUNSET_CORAL
    val Friends = TjScreenColour.SUNSET_CORAL
    val Notifications = TjScreenColour.SUNSET_CORAL
    val Create = TjScreenColour.SUNSET_CORAL
    val Search = TjScreenColour.AQUA_MINT
    val Story = TjScreenColour.AQUA_MINT
    val Reels = TjScreenColour.CREAMY // Reels 4 creamy frame orb
    val Settings = TjScreenColour.CREAMY
    val Splash = TjScreenColour.GOLD // Design 2 branding
    val Auth = TjScreenColour.GOLD // Login/Create/Forgot original designs
}

// Light Mode Surfaces (creamy editorial glass)
val LightBackground = Cream
val LightSurface = CreamSoft
val LightSurfaceVariant = Color(0xFFF6EAD8)
val LightOnSurface = Color(0xFF221A12)
val LightOnSurfaceMuted = Color(0xFF57493A)
val LightOutline = Color(0xFFE4D3B8)

// Dark Mode Surfaces (soft warm plum-brown, never a blue void)
val DarkBackground = Color(0xFF1B150E)
val DarkSurface = Color(0xFF2A2114)
val DarkSurfaceVariant = Color(0xFF3A2D1B)
val DarkOnSurface = Cream
val DarkOnSurfaceMuted = Color(0xFFD8CBB8)
val DarkOutline = Color(0xFF5C4A2E)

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

/** Section ka pehchan rang ([TjScreenColours] map se). */
fun TjUniverseSection.screenColour(): TjScreenColour = when (this) {
    TjUniverseSection.HOME -> TjScreenColours.Home
    TjUniverseSection.CHATS -> TjScreenColours.Chats
    TjUniverseSection.REELS -> TjScreenColours.Reels
    TjUniverseSection.CALLS -> TjScreenColours.Calls
    TjUniverseSection.AI -> TjScreenColours.Ai
    TjUniverseSection.EXPLORE -> TjScreenColours.Citizens
    TjUniverseSection.NOTIFICATIONS -> TjScreenColours.Notifications
    TjUniverseSection.PROFILE -> TjScreenColours.Profile
    TjUniverseSection.FRIENDS -> TjScreenColours.Friends
    TjUniverseSection.SETTINGS -> TjScreenColours.Settings
    TjUniverseSection.LIVE -> TjScreenColours.Live
}

fun TjUniverseSection.accent(isDark: Boolean = false): TjSectionAccent {
    // Redesign 2027-01-01: har section apne ek rang mein (Home aqua,
    // Chats pearl, LIVE sapphire top...), creamy bunyad, gold branding
    // doosra rang. Light header = rang ki naram glass tint (gehri
    // writing parhi jati hai); dark header = Design 2 dark royal gold
    // (garam, neela void nahi) rang ki chamak ke saath.
    val family = screenColour().family()
    return TjSectionAccent(
        headerGradient = if (isDark) {
            listOf(TjDarkRoyalTop, TjDarkRoyalMid, TjDarkRoyalBottom)
        } else {
            listOf(
                family.soft.copy(alpha = 0.96f),
                CreamySoft.copy(alpha = 0.96f),
                family.soft.copy(alpha = 0.88f)
            )
        },
        accent = if (isDark) family.main else family.deep,
        accentSecondary = if (isDark) TjGoldSoft else TjGoldDeep,
        pillGradient = listOf(family.deep, family.ink)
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

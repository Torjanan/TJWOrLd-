package com.torjanan.tjchatt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalSapphireDeep, // redesign: sapphire, white text AA
    onPrimary = Color.White,
    primaryContainer = AquaMintSoft,
    onPrimaryContainer = AquaMintInk,
    secondary = GoldDeep, // white text 5.39:1
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnSurface,
    tertiary = SunsetCoralDeep,
    onTertiary = Color.White,
    tertiaryContainer = SunsetCoralSoft,
    onTertiaryContainer = SunsetCoralInk,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.65f),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamDeep,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = CreamAccent,
    surfaceContainerHighest = CreamDeep,
    surfaceBright = Color.White,
    surfaceDim = CreamDeep,
    error = CallDeclineRedOnLight, // white text: 6.47:1 (was 3.76:1)
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = AquaMint,
    onPrimary = AquaMintInk,
    primaryContainer = Color(0xFF143D37),
    onPrimaryContainer = CreamOnDark,
    secondary = TjGoldSoft,
    onSecondary = TjGoldInk,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = PearlLavender,
    onTertiary = PearlLavenderInk,
    tertiaryContainer = Color(0xFF352B52),
    onTertiaryContainer = CreamOnDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.7f),
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF3A2D1B),
    surfaceContainerHighest = Color(0xFF4A3A22),
    surfaceBright = DarkSurfaceVariant,
    surfaceDim = DarkBackground,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val TjShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TJChattTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TjTypography,
        shapes = TjShapes,
        content = content
    )
}

val ColorScheme.isDark: Boolean
    get() = background.luminance() < 0.5f

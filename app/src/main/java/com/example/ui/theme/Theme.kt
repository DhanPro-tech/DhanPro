package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    LIGHT("Terang"),
    DARK("Gelap"),
    SYSTEM("Sistem")
}

@Immutable
data class DhanProExtendedColors(
    val border: Color,
    val subtleSurface: Color,
    val textSecondary: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val gridLine: Color,
    val pastelLavender: Color,
    val pastelPeach: Color,
    val pastelSky: Color,
    val pastelMint: Color,
    val pastelLemon: Color,
    val pastelRose: Color,
    val inkPill: Color,
    val onInkPill: Color,
    val heroCard: Color,
    val onHeroCard: Color,
    val isDark: Boolean
)

val LocalDhanProColors = staticCompositionLocalOf {
    DhanProExtendedColors(
        border = LightBorder,
        subtleSurface = LightSubtleSurface,
        textSecondary = LightTextSecondary,
        success = EmeraldSuccess,
        successContainer = EmeraldContainerLight,
        warning = AmberWarning,
        warningContainer = AmberContainerLight,
        gridLine = Color(0x1416181D),
        pastelLavender = PastelLavenderLight,
        pastelPeach = PastelPeachLight,
        pastelSky = PastelSkyLight,
        pastelMint = PastelMintLight,
        pastelLemon = PastelLemonLight,
        pastelRose = PastelRoseLight,
        inkPill = ObsidianInk,
        onInkPill = Color.White,
        heroCard = DeepTealHero,
        onHeroCard = Color.White,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = IndigoPrimary,
    secondary = EmeraldForest,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = MarigoldAccent,
    onTertiary = Color(0xFF3A1E00),
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF92400E),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF9F1239),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSubtleSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = Color(0xFFD0D4FF),
    secondary = EmeraldSuccess,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = MarigoldAccent,
    onTertiary = Color(0xFF3A1E00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFECDD3),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSubtleSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

val DhanProShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DhanProTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) {
        DhanProExtendedColors(
            border = DarkBorder,
            subtleSurface = DarkSubtleSurface,
            textSecondary = DarkTextSecondary,
            success = EmeraldSuccess,
            successContainer = EmeraldContainerDark,
            warning = AmberWarning,
            warningContainer = AmberContainerDark,
            gridLine = Color(0x14F4F5F7),
            pastelLavender = PastelLavenderDark,
            pastelPeach = PastelPeachDark,
            pastelSky = PastelSkyDark,
            pastelMint = PastelMintDark,
            pastelLemon = PastelLemonDark,
            pastelRose = PastelRoseDark,
            inkPill = Color(0xFFF4F5F7),
            onInkPill = ObsidianInk,
            heroCard = DeepTealHeroDark,
            onHeroCard = Color.White,
            isDark = true
        )
    } else {
        DhanProExtendedColors(
            border = LightBorder,
            subtleSurface = LightSubtleSurface,
            textSecondary = LightTextSecondary,
            success = EmeraldSuccess,
            successContainer = EmeraldContainerLight,
            warning = AmberWarning,
            warningContainer = AmberContainerLight,
            gridLine = Color(0x1416181D),
            pastelLavender = PastelLavenderLight,
            pastelPeach = PastelPeachLight,
            pastelSky = PastelSkyLight,
            pastelMint = PastelMintLight,
            pastelLemon = PastelLemonLight,
            pastelRose = PastelRoseLight,
            inkPill = ObsidianInk,
            onInkPill = Color.White,
            heroCard = DeepTealHero,
            onHeroCard = Color.White,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalDhanProColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DhanProTypography,
            shapes = DhanProShapes,
            content = content
        )
    }
}

object DhanProTheme {
    val colors: DhanProExtendedColors
        @Composable get() = LocalDhanProColors.current
}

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
        gridLine = Color(0x0D0F172A),
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = IndigoPrimary,
    secondary = EmeraldSuccess,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = AmberWarning,
    onTertiary = Color(0xFF451A03),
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
    onPrimaryContainer = Color(0xFFC7D2FE),
    secondary = EmeraldSuccess,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberWarning,
    onTertiary = Color(0xFF451A03),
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
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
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
            gridLine = Color(0x0DF1F5F9), // ~5% crisp architectural dot/grid line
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
            gridLine = Color(0x0D0F172A), // ~5% crisp architectural dot/grid line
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

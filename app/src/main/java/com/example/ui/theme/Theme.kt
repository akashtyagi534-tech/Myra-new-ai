package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.MayraThemeMode

private val MayraDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF041C2E),
    primaryContainer = Color(0xFF14356B),
    onPrimaryContainer = Color(0xFFD9F3FF),
    secondary = ElectricViolet,
    onSecondary = Color(0xFF280547),
    secondaryContainer = Color(0xFF331960),
    onSecondaryContainer = Color(0xFFF0DBFF),
    tertiary = NeonAqua,
    onTertiary = Color(0xFF00242C),
    tertiaryContainer = Color(0xFF0C3B54),
    onTertiaryContainer = Color(0xFFCCF8FF),
    background = CyberVoid,
    onBackground = IceWhiteText,
    surface = CyberMidnight,
    onSurface = IceWhiteText,
    surfaceVariant = CyberGlassCard,
    onSurfaceVariant = MistBlueText,
    surfaceContainerLowest = Color(0xFF040917),
    surfaceContainerLow = CyberMidnight,
    surfaceContainer = CyberSurface,
    surfaceContainerHigh = CyberGlassCard,
    surfaceContainerHighest = CyberGlassHigh,
    outline = CyberBorderGlow,
    outlineVariant = CyberBorderSubtle,
    error = SoftErrorCyber,
    onError = Color(0xFF4A0618),
    errorContainer = SoftErrorContainerCyber,
    onErrorContainer = Color(0xFFFFD6DF),
)

private val MayraLightColorScheme = lightColorScheme(
    primary = SapphirePrimary,
    onPrimary = Color.White,
    primaryContainer = SapphireContainer,
    onPrimaryContainer = Color(0xFF0B2563),
    secondary = IrisSecondary,
    onSecondary = Color.White,
    secondaryContainer = IrisContainer,
    onSecondaryContainer = Color(0xFF350561),
    tertiary = CyanTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = Color(0xFF002B42),
    background = FrostBackground,
    onBackground = InkNavyText,
    surface = FrostSurface,
    onSurface = InkNavyText,
    surfaceVariant = FrostCard,
    onSurfaceVariant = SlateBlueText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = FrostBackground,
    surfaceContainer = FrostCard,
    surfaceContainerHigh = FrostCardHigh,
    surfaceContainerHighest = Color(0xFFC4D7FF),
    outline = FrostOutline,
    outlineVariant = Color(0xFFC9D8F5),
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B),
)

val MayraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MayraTheme(
    themeMode: MayraThemeMode = MayraThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        MayraThemeMode.DARK -> true
        MayraThemeMode.LIGHT -> false
        MayraThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) MayraDarkColorScheme else MayraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MayraTypography,
        shapes = MayraShapes,
        content = content,
    )
}

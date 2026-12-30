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
    primary = SaffronCoral,
    onPrimary = SaffronCoralDark,
    primaryContainer = Color(0xFF4F2418),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = LotusRose,
    onSecondary = LotusRoseDeep,
    secondaryContainer = Color(0xFF3E1F30),
    onSecondaryContainer = Color(0xFFFFD8E6),
    tertiary = AmberAura,
    onTertiary = Color(0xFF452B00),
    tertiaryContainer = Color(0xFF4D3208),
    onTertiaryContainer = Color(0xFFFFE7BE),
    background = VelvetMidnight,
    onBackground = WarmIvoryText,
    surface = DuskPlumSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DuskElevatedCard,
    onSurfaceVariant = MutedSandText,
    surfaceContainerLowest = Color(0xFF0C0911),
    surfaceContainerLow = DuskPlumSurface,
    surfaceContainer = DuskElevatedCard,
    surfaceContainerHigh = DuskHighestCard,
    surfaceContainerHighest = Color(0xFF3D3152),
    outline = DuskOutline,
    outlineVariant = DuskOutlineSubtle,
    error = SoftErrorDark,
    onError = Color(0xFF5A0B14),
    errorContainer = SoftErrorContainerDark,
    onErrorContainer = Color(0xFFFFDADA),
)

private val MayraLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = Color(0xFF3E1004),
    secondary = RoseSecondary,
    onSecondary = Color.White,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = Color(0xFF3B071E),
    tertiary = MarigoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = Color(0xFF3A1E00),
    background = IvoryBackground,
    onBackground = PlumInkText,
    surface = IvorySurface,
    onSurface = PlumInkText,
    surfaceVariant = IvoryCard,
    onSurfaceVariant = WarmTaupeText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = IvoryCard,
    surfaceContainerHigh = IvoryCardHigh,
    surfaceContainerHighest = Color(0xFFE4D5C7),
    outline = IvoryOutline,
    outlineVariant = Color(0xFFE6D9CC),
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B),
)

val MayraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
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

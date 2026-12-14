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
import com.example.domain.model.ThemeMode

@Immutable
data class KaloExtendedColors(
    val isDark: Boolean,
    val secondarySurface: Color,
    val secondaryAccent: Color,
    val calories: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val warning: Color,
    val danger: Color,
    val lightGreenWash: Color,
    val cardBorder: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val ringTrack: Color,
    val ringActive: Color,
    val ringGlow: Color,
    val beamGlow: Color,
    val backgroundGlow: Color,
    val navBarGlass: Color
)

val LocalKaloColors = staticCompositionLocalOf {
    KaloExtendedColors(
        isDark = true,
        secondarySurface = KaloDarkSurfaceVariant,
        secondaryAccent = KaloDarkSecondaryGreen,
        calories = KaloDarkPrimary,
        protein = KaloProteinBlueDark,
        carbs = KaloCarbsAmberDark,
        fat = KaloFatPurpleDark,
        warning = KaloDarkWarning,
        danger = KaloDarkDanger,
        lightGreenWash = KaloDarkPrimaryContainer,
        cardBorder = KaloDarkOutline,
        glassSurface = KaloDarkGlassSurface,
        glassSurfaceElevated = KaloDarkGlassSurfaceElevated,
        glassBorderTop = Color.White.copy(alpha = 0.28f),
        glassBorderBottom = Color.White.copy(alpha = 0.05f),
        ringTrack = KaloDarkRingTrack,
        ringActive = KaloDarkRingActive,
        ringGlow = KaloDarkPrimary,
        beamGlow = KaloDarkBeamGlow,
        backgroundGlow = KaloDarkBackgroundGlow,
        navBarGlass = Color(0xD90A130D)
    )
}

val LightColorScheme = lightColorScheme(
    primary = KaloPrimary,
    onPrimary = Color.White,
    primaryContainer = KaloLightGreen,
    onPrimaryContainer = KaloPrimaryDark,
    secondary = KaloSecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCF2E6),
    onSecondaryContainer = KaloPrimaryDark,
    tertiary = KaloProteinBlueLight,
    onTertiary = Color.White,
    background = KaloBackground,
    onBackground = KaloDarkText,
    surface = KaloSurface,
    onSurface = KaloDarkText,
    surfaceVariant = KaloSoftSurface,
    onSurfaceVariant = KaloMutedText,
    surfaceContainerLowest = KaloSurface,
    surfaceContainerLow = KaloBackground,
    surfaceContainer = KaloSurface,
    surfaceContainerHigh = KaloSoftSurface,
    surfaceContainerHighest = Color(0xFFDFECE4),
    outline = KaloOutline,
    outlineVariant = KaloOutline,
    error = KaloDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF7D1D1D)
)

val DarkColorScheme = darkColorScheme(
    primary = KaloDarkPrimary,
    onPrimary = KaloDarkOnPrimary,
    primaryContainer = KaloDarkPrimaryContainer,
    onPrimaryContainer = KaloDarkPrimary,
    secondary = KaloDarkSecondaryGreen,
    onSecondary = KaloDarkOnPrimary,
    secondaryContainer = Color(0xFF1F382B),
    onSecondaryContainer = KaloDarkPrimary,
    tertiary = KaloProteinBlueDark,
    onTertiary = Color(0xFF062519),
    background = KaloDarkBackground,
    onBackground = KaloDarkOnSurface,
    surface = KaloDarkSurface,
    onSurface = KaloDarkOnSurface,
    surfaceVariant = KaloDarkSurfaceVariant,
    onSurfaceVariant = KaloDarkMutedText,
    surfaceContainerLowest = KaloDarkBackground,
    surfaceContainerLow = KaloDarkSurface,
    surfaceContainer = KaloDarkSurface,
    surfaceContainerHigh = KaloDarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF26382E),
    outline = KaloDarkOutline,
    outlineVariant = KaloDarkOutline,
    error = KaloDarkDanger,
    onError = Color(0xFF420C0C),
    errorContainer = Color(0xFF451C1C),
    onErrorContainer = Color(0xFFFFD8D8)
)

private val KaloShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun KaloTrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean = resolveDarkTheme(themeMode),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        KaloExtendedColors(
            isDark = true,
            secondarySurface = Color(0x991C2B22),
            secondaryAccent = KaloDarkSecondaryGreen,
            calories = KaloDarkPrimary,
            protein = KaloProteinBlueDark,
            carbs = KaloCarbsAmberDark,
            fat = KaloFatPurpleDark,
            warning = KaloDarkWarning,
            danger = KaloDarkDanger,
            lightGreenWash = KaloDarkPrimaryContainer,
            cardBorder = KaloDarkOutline,
            glassSurface = KaloDarkGlassSurface,
            glassSurfaceElevated = KaloDarkGlassSurfaceElevated,
            glassBorderTop = Color.White.copy(alpha = 0.28f),
            glassBorderBottom = Color.White.copy(alpha = 0.05f),
            ringTrack = KaloDarkRingTrack,
            ringActive = KaloDarkRingActive,
            ringGlow = KaloDarkPrimary,
            beamGlow = KaloDarkBeamGlow,
            backgroundGlow = KaloDarkBackgroundGlow,
            navBarGlass = Color(0xE00A120D)
        )
    } else {
        KaloExtendedColors(
            isDark = false,
            secondarySurface = Color(0xB8E7F1EB),
            secondaryAccent = KaloSecondaryAccent,
            calories = KaloPrimary,
            protein = KaloProteinBlueLight,
            carbs = KaloCarbsAmberLight,
            fat = KaloFatPurpleLight,
            warning = KaloWarning,
            danger = KaloDanger,
            lightGreenWash = KaloLightGreen,
            cardBorder = Color(0x3616865B),
            glassSurface = KaloLightGlassSurface,
            glassSurfaceElevated = KaloLightGlassSurfaceElevated,
            glassBorderTop = Color.White.copy(alpha = 0.92f),
            glassBorderBottom = KaloPrimary.copy(alpha = 0.16f),
            ringTrack = KaloLightRingTrack,
            ringActive = KaloPrimary,
            ringGlow = KaloSecondaryAccent,
            beamGlow = KaloLightBeamGlow,
            backgroundGlow = KaloBackgroundGlow,
            navBarGlass = Color(0xEBEDF6F0)
        )
    }

    CompositionLocalProvider(LocalKaloColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KaloTypography,
            shapes = KaloShapes,
            content = content
        )
    }
}

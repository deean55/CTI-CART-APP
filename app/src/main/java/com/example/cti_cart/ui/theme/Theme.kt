package com.example.cti_cart.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightScheme = lightColorScheme(
    primary = Cobalt,
    onPrimary = White,
    primaryContainer = Color(0xFFE3EAFF),
    onPrimaryContainer = CobaltDeep,
    secondary = Emerald,
    onSecondary = White,
    secondaryContainer = Color(0xFFDDF5EC),
    onSecondaryContainer = EmeraldDeep,
    tertiary = CobaltLight,
    background = Paper,
    onBackground = Ink,
    surface = PaperRaised,
    onSurface = Ink,
    surfaceVariant = PaperTint,
    onSurfaceVariant = InkDim,
    surfaceContainerLowest = PaperRaised,
    surfaceContainerLow = PaperRaised,
    surfaceContainer = PaperRaised,
    surfaceContainerHigh = PaperRaised,
    surfaceContainerHighest = PaperTint,
    outline = Color(0xFFD5DCF5),
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = White
)

private val DarkScheme = darkColorScheme(
    primary = CobaltSoft,
    onPrimary = Ink,
    primaryContainer = Color(0xFF1C2A5C),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = EmeraldLight,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF0E3328),
    onSecondaryContainer = Color(0xFFBDF3E0),
    tertiary = CobaltLight,
    background = Night,
    onBackground = Mist,
    surface = NightRaised,
    onSurface = Mist,
    surfaceVariant = NightTint,
    onSurfaceVariant = MistDim,
    surfaceContainerLowest = Night,
    surfaceContainerLow = NightRaised,
    surfaceContainer = NightRaised,
    surfaceContainerHigh = NightTint,
    surfaceContainerHighest = NightTint,
    outline = Color(0xFF34436A),
    outlineVariant = NightHairline,
    error = ErrorRedDark,
    onError = Ink
)

val LocalCtiColors = staticCompositionLocalOf { lightCtiColors() }

object CtiTheme {
    val colors: CtiColors
        @Composable @ReadOnlyComposable get() = LocalCtiColors.current
}

@Composable
fun isAppInDarkTheme(): Boolean = when (ThemePrefs.mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * App theme. Brand colours only: dynamic (wallpaper) colour is intentionally off.
 */
@Composable
fun CTICARTTheme(
    darkTheme: Boolean = isAppInDarkTheme(),
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    CompositionLocalProvider(
        LocalCtiColors provides if (darkTheme) darkCtiColors() else lightCtiColors(),
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

/** Swap the accent to the role colour (emerald for suppliers, cobalt for buyers). */
@Composable
fun RoleTheme(supplier: Boolean, content: @Composable () -> Unit) {
    val base = LocalCtiColors.current
    val colors = if (base.isDark) darkCtiColors(supplier) else lightCtiColors(supplier)
    CompositionLocalProvider(LocalCtiColors provides colors, content = content)
}

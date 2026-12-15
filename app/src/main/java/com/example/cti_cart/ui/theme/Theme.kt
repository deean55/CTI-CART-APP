package com.example.cti_cart.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Material scheme for the "Dark glass + gold" look (the app is always dark). */
private val GlassScheme = darkColorScheme(
    primary = Gold,
    onPrimary = OnGold,
    primaryContainer = Color(0xFF3A2F17),
    onPrimaryContainer = GoldBright,
    secondary = Teal,
    onSecondary = OnGold,
    secondaryContainer = Color(0xFF123A38),
    onSecondaryContainer = TealLight,
    tertiary = GoldSoft,
    background = NavyMid,
    onBackground = Cream,
    surface = SheetNavy,
    onSurface = Cream,
    surfaceVariant = Color(0xFF222A3D),
    onSurfaceVariant = CreamDim,
    surfaceContainerLowest = NavyMid,
    surfaceContainerLow = SheetNavy,
    surfaceContainer = SheetNavy,
    surfaceContainerHigh = Color(0xFF1B2236),
    surfaceContainerHighest = Color(0xFF222A3D),
    outline = Color(0x80E2BE78),
    outlineVariant = Color(0x40E2BE78),
    error = ErrorRedDark,
    onError = OnGold,
    scrim = Color(0xCC050A16)
)

val LocalCtiColors = staticCompositionLocalOf { glassCtiColors() }

object CtiTheme {
    val colors: CtiColors
        @Composable @ReadOnlyComposable get() = LocalCtiColors.current
}

/**
 * App theme: always "Dark glass + gold". Dynamic (wallpaper) colour is intentionally off.
 */
@Composable
fun CTICARTTheme(content: @Composable () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    CompositionLocalProvider(
        LocalCtiColors provides glassCtiColors(),
        LocalReducedMotion provides reducedMotion,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = Gold,
            backgroundColor = Gold.copy(alpha = 0.30f)
        )
    ) {
        MaterialTheme(
            colorScheme = GlassScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

/**
 * Kept for call-site compatibility: both roles share the gold accent in the glass theme
 * (teal is reserved for status), so this no longer changes any colours.
 */
@Composable
fun RoleTheme(@Suppress("UNUSED_PARAMETER") supplier: Boolean, content: @Composable () -> Unit) {
    content()
}

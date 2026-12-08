package com.example.cti_cart.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * Cobalt Studio palette for CNC Techno Cart.
 * All screen code should read colours from MaterialTheme.colorScheme or
 * CtiTheme.colors; no raw Color(0x...) literals outside ui/theme.
 */

// Brand
val Cobalt = Color(0xFF2447E0)
val CobaltLight = Color(0xFF5B7DFF)
val CobaltDeep = Color(0xFF1B34A8)
val CobaltSoft = Color(0xFF8FA8FF)
/** Pale cobalt for line-art accents drawn on the cobalt gradient. */
val CobaltMist = Color(0xFFBFD0FF)
val Emerald = Color(0xFF0E9F7E)
val EmeraldLight = Color(0xFF34D3A7)
val EmeraldDeep = Color(0xFF0B7A5E)

// Light neutrals
val Ink = Color(0xFF0B1B33)
val InkDim = Color(0xFF51607A)
val InkMute = Color(0xFF7A869C)
val Hairline = Color(0xFFE1E6F0)
val Paper = Color(0xFFF4F6FA)
val PaperRaised = Color(0xFFFFFFFF)
val PaperTint = Color(0xFFEEF2FB)

// Dark neutrals
val Night = Color(0xFF0B1220)
val NightRaised = Color(0xFF131C2E)
val NightTint = Color(0xFF1A2540)
val NightHairline = Color(0xFF24304A)
val Mist = Color(0xFFE8EEFA)
val MistDim = Color(0xFFA9B4CC)
val MistMute = Color(0xFF7F8CA8)

val White = Color(0xFFFFFFFF)
val ErrorRed = Color(0xFFB42323)
val ErrorRedDark = Color(0xFFFF8A8A)

/** Background + content colour pair used by status chips. */
@Immutable
data class ChipTone(val container: Color, val content: Color)

@Immutable
data class StatusTones(
    val pending: ChipTone,
    val accepted: ChipTone,
    val rejected: ChipTone,
    val negotiation: ChipTone,
    val neutral: ChipTone
)

val LightStatusTones = StatusTones(
    pending = ChipTone(Color(0xFFFFF3DB), Color(0xFF9A5B00)),
    accepted = ChipTone(Color(0xFFDDF5EC), Color(0xFF0B7A5E)),
    rejected = ChipTone(Color(0xFFFDE4E4), Color(0xFFB42323)),
    negotiation = ChipTone(Color(0xFFE3EAFF), Color(0xFF2447E0)),
    neutral = ChipTone(Color(0xFFF0F3F9), Color(0xFF51607A))
)

val DarkStatusTones = StatusTones(
    pending = ChipTone(Color(0xFF3A2A0A), Color(0xFFFFC65C)),
    accepted = ChipTone(Color(0xFF0E3328), Color(0xFF5BE0B5)),
    rejected = ChipTone(Color(0xFF3D1717), Color(0xFFFF8A8A)),
    negotiation = ChipTone(Color(0xFF1C2A5C), Color(0xFF9DB3FF)),
    neutral = ChipTone(Color(0xFF1E2A44), Color(0xFFA9B4CC))
)

/** Extra tokens Material's ColorScheme has no slot for. */
@Immutable
data class CtiColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceTint: Color,
    val hairline: Color,
    val ink: Color,
    val inkDim: Color,
    val inkMute: Color,
    /** Role accent (cobalt for buyers, emerald for suppliers). */
    val accent: Color,
    val accentLight: Color,
    val accentDeep: Color,
    /** Accent used for text/icons on surface (lighter in dark mode). */
    val accentOnSurface: Color,
    val brand: Color,
    val brandLight: Color,
    val brandDeep: Color,
    val shadow: Color,
    val status: StatusTones
)

fun lightCtiColors(supplier: Boolean = false) = CtiColors(
    isDark = false,
    background = Paper,
    surface = PaperRaised,
    surfaceTint = PaperTint,
    hairline = Hairline,
    ink = Ink,
    inkDim = InkDim,
    inkMute = InkMute,
    accent = if (supplier) Emerald else Cobalt,
    accentLight = if (supplier) EmeraldLight else CobaltLight,
    accentDeep = if (supplier) EmeraldDeep else CobaltDeep,
    accentOnSurface = if (supplier) EmeraldDeep else Cobalt,
    brand = Cobalt,
    brandLight = CobaltLight,
    brandDeep = CobaltDeep,
    shadow = Cobalt,
    status = LightStatusTones
)

fun darkCtiColors(supplier: Boolean = false) = CtiColors(
    isDark = true,
    background = Night,
    surface = NightRaised,
    surfaceTint = NightTint,
    hairline = NightHairline,
    ink = Mist,
    inkDim = MistDim,
    inkMute = MistMute,
    accent = if (supplier) Emerald else Cobalt,
    accentLight = if (supplier) EmeraldLight else CobaltLight,
    accentDeep = if (supplier) EmeraldDeep else CobaltDeep,
    accentOnSurface = if (supplier) EmeraldLight else CobaltSoft,
    brand = Cobalt,
    brandLight = CobaltLight,
    brandDeep = CobaltDeep,
    shadow = Color(0xFF000000),
    status = DarkStatusTones
)

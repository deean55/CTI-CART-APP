package com.example.cti_cart.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * "Dark glass + gold" palette for CNC Techno Cart.
 * All screen code should read colours from MaterialTheme.colorScheme or
 * CtiTheme.colors; no raw Color(0x...) literals outside ui/theme.
 * The app is always dark: navy-to-charcoal background, frosted glass cards,
 * gold borders / icons / numbers, teal reserved for status.
 */

// Gold
val Gold = Color(0xFFE3BE78)
val GoldBright = Color(0xFFFBEBC0)
val GoldSoft = Color(0xFFEBCB88)
val GoldMid = Color(0xFFE7C57F)
val GoldDeep = Color(0xFFC79A4E)
val GoldDark = Color(0xFFA87B36)
/** Text / icon colour on top of a gold fill. */
val OnGold = Color(0xFF1A1408)

// Teal (status only: Available, Won, Delivered, ...)
val Teal = Color(0xFF2BB39A)
val TealLight = Color(0xFF4FD9BE)

// Background
val NavyTop = Color(0xFF0C1730)
val NavyMid = Color(0xFF0E1424)
val Charcoal = Color(0xFF15171C)
val GlowGold = Color(0xFFD4A853)
val GlowTeal = Color(0xFF267896)
val GlowPurple = Color(0xFF7850AA)
val GlowAmber = Color(0xFFC89646)

// Text
val Cream = Color(0xFFF4F1EA)
val CreamDim = Color(0xFFD2CBBD)
val CreamMute = Color(0xFFAAA392)

/** Opaque deep-glass colour for sheets, menus and dialogs. */
val SheetNavy = Color(0xFF151B2C)

val White = Color(0xFFFFFFFF)
val ErrorRedDark = Color(0xFFFF9A93)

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

val GlassStatusTones = StatusTones(
    pending = ChipTone(Color(0x33F2B84B), Color(0xFFFFD27A)),
    accepted = ChipTone(Color(0x332BB39A), Color(0xFF4FD9BE)),
    rejected = ChipTone(Color(0x33E5534B), Color(0xFFFF9A93)),
    negotiation = ChipTone(Color(0x33907AD6), Color(0xFFCBBCFF)),
    neutral = ChipTone(Color(0x1FFFFFFF), Color(0xFFD2CBBD))
)

/** Extra tokens Material's ColorScheme has no slot for. */
@Immutable
data class CtiColors(
    val isDark: Boolean,
    val background: Color,
    /** Solid fill for menus, sheets and dialogs. Cards use the glass fill instead. */
    val surface: Color,
    /** Translucent light wash for icon tiles, placeholders and skeletons. */
    val surfaceTint: Color,
    /** Thin gold line (dividers, subtle borders). */
    val hairline: Color,
    val ink: Color,
    val inkDim: Color,
    val inkMute: Color,
    /** Gold accent (same for both roles). */
    val accent: Color,
    val accentLight: Color,
    val accentDeep: Color,
    /** Accent used for text/icons on glass. */
    val accentOnSurface: Color,
    /** Content colour on a gold fill. */
    val onAccent: Color,
    val brand: Color,
    val brandLight: Color,
    val brandDeep: Color,
    val shadow: Color,
    val status: StatusTones
)

fun glassCtiColors() = CtiColors(
    isDark = true,
    background = NavyMid,
    surface = SheetNavy,
    surfaceTint = Color(0x1AFFFFFF),
    hairline = Color(0x4DE2BE78),
    ink = Cream,
    inkDim = CreamDim,
    inkMute = CreamMute,
    accent = Gold,
    accentLight = GoldBright,
    accentDeep = GoldDeep,
    accentOnSurface = Gold,
    onAccent = OnGold,
    brand = Gold,
    brandLight = GoldBright,
    brandDeep = GoldDeep,
    shadow = Color(0xFF000000),
    status = GlassStatusTones
)

package com.example.cti_cart.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.cti_cart.R

/** Manrope for UI text (bundled static weights, OFL; see assets/licenses). */
val Manrope = FontFamily(
    Font(R.font.manrope_medium, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
    Font(R.font.manrope_extrabold, FontWeight.Black)
)

/** Inter with tabular figures, for prices, quantities and other numbers. */
val InterNumeric = FontFamily(
    Font(R.font.inter_medium, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private fun manrope(weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

val Typography = Typography(
    displaySmall = manrope(FontWeight.ExtraBold, 34, 40, -1.0),
    headlineLarge = manrope(FontWeight.ExtraBold, 32, 38, -0.9),
    headlineMedium = manrope(FontWeight.ExtraBold, 28, 34, -0.7),
    headlineSmall = manrope(FontWeight.ExtraBold, 24, 30, -0.5),
    titleLarge = manrope(FontWeight.ExtraBold, 22, 28, -0.4),
    titleMedium = manrope(FontWeight.ExtraBold, 17, 24, -0.2),
    titleSmall = manrope(FontWeight.Bold, 15, 20),
    bodyLarge = manrope(FontWeight.Medium, 16, 24),
    bodyMedium = manrope(FontWeight.Medium, 14, 21),
    bodySmall = manrope(FontWeight.Medium, 12, 17),
    labelLarge = manrope(FontWeight.ExtraBold, 15, 20),
    labelMedium = manrope(FontWeight.Bold, 12, 16, 0.1),
    labelSmall = manrope(FontWeight.Bold, 11, 14, 0.2)
)

/** Number styles (tabular figures so columns of prices line up). */
object NumberText {
    val hero = TextStyle(
        fontFamily = InterNumeric, fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    )
    val kpi = TextStyle(
        fontFamily = InterNumeric, fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    )
    val value = TextStyle(
        fontFamily = InterNumeric, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"
    )
    val small = TextStyle(
        fontFamily = InterNumeric, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"
    )
}

package com.example.cti_cart.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

const val BRAND_NAME = "CTC Techno Cart"

/** Text-only wordmark (placeholder until a real logo exists). */
@Composable
fun Wordmark(
    color: Color,
    modifier: Modifier = Modifier,
    size: TextUnit = 18.sp
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("CTC ") }
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Techno Cart") }
            },
            color = color,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = size, letterSpacing = (-0.2).sp)
        )
    }
}

/** Soft radial "cobalt sun" used behind hero areas. */
@Composable
fun HeroGlow(colors: List<Color>, modifier: Modifier = Modifier, center: Offset? = null) {
    Canvas(modifier) {
        val c = center ?: Offset(size.width * 0.4f, size.height * 0.4f)
        drawCircle(
            brush = Brush.radialGradient(colors, center = c, radius = size.maxDimension * 0.75f),
            radius = size.maxDimension * 0.75f,
            center = c
        )
    }
}

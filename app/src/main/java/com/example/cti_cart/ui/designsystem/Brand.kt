package com.example.cti_cart.ui.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.example.cti_cart.R
import com.example.cti_cart.ui.theme.White
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

const val BRAND_NAME = "CNC Techno Cart"

/** Text wordmark "CNC Techno Cart" ("CNC" extra-bold), used on cobalt hero headers and the role picker. */
@Composable
fun Wordmark(
    color: Color,
    modifier: Modifier = Modifier,
    size: TextUnit = 18.sp
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("CNC ") }
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Techno Cart") }
            },
            color = color,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = size, letterSpacing = (-0.2).sp)
        )
    }
}

/**
 * Official "CNC Techno Cart" wordmark (cropped from the brand logo, transparent background),
 * placed on a white rounded chip so the teal/slate lettering stays readable on the cobalt hero
 * in both light and dark themes. The logo itself is never recoloured.
 */
@Composable
fun LogoWordmarkChip(
    modifier: Modifier = Modifier,
    height: Dp = 22.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(White)
            .goldBorder(RoundedCornerShape(12.dp), 1.5.dp, hero = true)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.logo_wordmark),
            contentDescription = BRAND_NAME,
            modifier = Modifier.height(height),
            contentScale = ContentScale.FillHeight
        )
    }
}

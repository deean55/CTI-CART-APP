package com.example.cti_cart.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object CtiShapes {
    val card = RoundedCornerShape(24.dp)
    val tile = RoundedCornerShape(18.dp)
    val field = RoundedCornerShape(16.dp)
    val pill = RoundedCornerShape(50)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val iconChip = RoundedCornerShape(12.dp)
}

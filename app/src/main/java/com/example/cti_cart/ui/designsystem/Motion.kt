package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/** Shimmering skeleton fill (static tint when reduced motion is on). */
fun Modifier.shimmer(shape: Shape = RoundedCornerShape(8.dp)): Modifier = composed {
    val c = CtiTheme.colors
    val reduced = LocalReducedMotion.current
    val base = c.surfaceTint
    val highlight = if (c.isDark) c.hairline else c.background
    if (reduced) {
        this.clip(shape).background(base)
    } else {
        val t = rememberInfiniteTransition(label = "shimmer")
        val x by t.animateFloat(
            initialValue = -400f, targetValue = 1200f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmerX"
        )
        this
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(base, highlight, base),
                    start = Offset(x, 0f),
                    end = Offset(x + 400f, 200f)
                )
            )
    }
}

/**
 * Fade + rise in when first composed. [index] staggers list items (capped so
 * long lists don't wait). No-op with reduced motion.
 */
fun Modifier.enterAnimation(index: Int = 0): Modifier = composed {
    val reduced = LocalReducedMotion.current
    if (reduced) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(6) * 45L))
        progress.animateTo(1f, tween(380))
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24.dp.toPx()
    }
}

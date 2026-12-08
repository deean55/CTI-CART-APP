package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.LocalReducedMotion

/** One stroke of a line-art drawing, in viewport coordinates (SVG path syntax). */
@Immutable
data class ArtPath(val d: String, val accent: Boolean = false, val alpha: Float = 1f, val width: Float = 1f)

@Immutable
data class LineArt(val width: Float, val height: Float, val paths: List<ArtPath>)

private fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

/**
 * Hand-made line drawings (no raster images, no logo). Generic machines and parts,
 * drawn in the "engineering drawing" style used across Cobalt Studio.
 */
object LineArts {
    /** Generic vertical machining centre. */
    val vmc = LineArt(
        300f, 220f, listOf(
            ArtPath("M40 190V70l30-30h160l30 30v120z"),
            ArtPath("M40 190h220M60 190v14M240 190v14"),
            ArtPath("M62 78h176v88H62z", alpha = 0.7f),
            ArtPath("M62 58h176", alpha = 0.5f),
            ArtPath("M140 78v34M150 78v34M160 78v34M140 112h20l-5 14h-10z"),
            ArtPath("M100 150h100v16H100z", alpha = 0.8f),
            ArtPath(circle(150f, 46f, 6f)),
            ArtPath("M212 90h18v40h-18zM216 98h10M216 106h10M216 114h10", alpha = 0.7f),
            ArtPath("M40 208h220M40 203v10M260 203v10", accent = true, width = 0.8f),
            ArtPath("M20 70v120M15 70h10M15 190h10", accent = true, width = 0.8f)
        )
    )

    /** Flanged part, front view with centre lines. */
    val part = LineArt(
        64f, 64f, listOf(
            ArtPath(circle(32f, 32f, 22f)),
            ArtPath(circle(32f, 32f, 8f)),
            ArtPath(circle(32f, 14f, 3f)),
            ArtPath(circle(50f, 32f, 3f)),
            ArtPath(circle(32f, 50f, 3f)),
            ArtPath(circle(14f, 32f, 3f)),
            ArtPath("M4 32h56M32 4v56", accent = true, width = 0.6f)
        )
    )

    /** Engineering drawing sheet with a part and dimension lines (posting an RFQ). */
    val drawing = LineArt(
        300f, 220f, listOf(
            ArtPath("M50 20h170l30 30v150H50z"),
            ArtPath("M220 20v30h30", alpha = 0.7f),
            ArtPath("M50 170h200M170 170v30", alpha = 0.6f),
            ArtPath("M182 180h56M182 190h40", alpha = 0.5f),
            ArtPath(circle(130f, 95f, 42f)),
            ArtPath(circle(130f, 95f, 15f)),
            ArtPath(circle(130f, 60f, 5f)),
            ArtPath(circle(165f, 95f, 5f)),
            ArtPath(circle(130f, 130f, 5f)),
            ArtPath(circle(95f, 95f, 5f)),
            ArtPath("M70 95h120M130 35v120", accent = true, width = 0.7f),
            ArtPath("M88 150h84M88 145v10M172 145v10", accent = true, width = 0.8f),
            ArtPath("M200 53v84M195 53h10M195 137h10", accent = true, width = 0.8f)
        )
    )

    /** Rising bars + trend arrow (grow your business). */
    val growth = LineArt(
        300f, 220f, listOf(
            ArtPath("M40 190h230"),
            ArtPath("M40 30v160", alpha = 0.6f),
            ArtPath("M70 190v-40h28v40", alpha = 0.8f),
            ArtPath("M120 190v-70h28v70", alpha = 0.8f),
            ArtPath("M170 190v-100h28v100", alpha = 0.8f),
            ArtPath("M220 190v-130h28v130", alpha = 0.8f),
            ArtPath("M60 140L110 105L160 115L240 45", accent = true, width = 1.4f),
            ArtPath("M222 45h18v18", accent = true, width = 1.4f),
            ArtPath("M40 70h8M40 110h8M40 150h8", alpha = 0.5f)
        )
    )

    /** Lathe / turning centre (used for "I own machines"). */
    val lathe = LineArt(
        300f, 220f, listOf(
            ArtPath("M30 180h240M50 180v20M250 180v20"),
            ArtPath("M40 180V90h60v90", alpha = 0.9f),
            ArtPath("M100 110h120M100 150h120", alpha = 0.7f),
            ArtPath(circle(100f, 130f, 22f)),
            ArtPath("M122 124h60v12h-60z"),
            ArtPath("M220 100h30v80h-30z", alpha = 0.8f),
            ArtPath("M150 150v-14h20v14", alpha = 0.8f),
            ArtPath("M52 102h36M52 114h24", alpha = 0.5f),
            ArtPath("M80 130h170", accent = true, width = 0.7f)
        )
    )
}

/**
 * Draws a [LineArt] scaled to fit the modifier's size. When [animate] is true the
 * strokes trace in like a toolpath (skipped with reduced motion).
 */
@Composable
fun LineArtImage(
    art: LineArt,
    modifier: Modifier = Modifier,
    stroke: Color,
    accent: Color,
    strokeWidthDp: Float = 1.6f,
    animate: Boolean = false,
    durationMs: Int = 1400
) {
    val reduced = LocalReducedMotion.current
    val progress = remember(art) { Animatable(if (animate && !reduced) 0f else 1f) }
    LaunchedEffect(art, animate) {
        if (animate && !reduced) progress.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    // Split each path into single contours so PathMeasure can trim them individually.
    val contours = remember(art) {
        art.paths.flatMap { p ->
            p.d.split(Regex("(?=M)")).filter { it.isNotBlank() }.map { sub ->
                p to PathParser().parsePathString(sub).toPath()
            }
        }
    }
    Spacer(
        modifier.drawWithCache {
            val scale = minOf(size.width / art.width, size.height / art.height)
            val dx = (size.width - art.width * scale) / 2f
            val dy = (size.height - art.height * scale) / 2f
            val matrix = Matrix().apply { translate(dx, dy); scale(scale, scale) }
            val scaled = contours.map { (meta, path) ->
                val copy = Path().apply { addPath(path); transform(matrix) }
                val pm = PathMeasure().apply { setPath(copy, false) }
                Triple(meta, copy, pm)
            }
            val base = strokeWidthDp.dp.toPx()
            onDrawBehind {
                val p = progress.value
                scaled.forEach { (meta, path, pm) ->
                    val color = (if (meta.accent) accent else stroke).copy(alpha = meta.alpha * (if (meta.accent) 1f else stroke.alpha))
                    val st = Stroke(width = base * meta.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    if (p >= 1f) {
                        drawPath(path, color, style = st)
                    } else {
                        val seg = Path()
                        pm.getSegment(0f, pm.length * p, seg, true)
                        drawPath(seg, color, style = st)
                    }
                }
            }
        }
    )
}

package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// List reveal (first appearance only)
// ---------------------------------------------------------------------------------------------

/**
 * Remembers which list items have already played their entrance, so scrolling back (or returning
 * from a detail screen) never replays it. Create one per list with [rememberRevealSet].
 */
class RevealSet(initial: Collection<String> = emptyList()) {
    private val keys = HashSet<String>(initial)
    private val createdAt = System.currentTimeMillis()
    internal fun add(key: String): Boolean = keys.add(key)
    internal fun toList(): List<String> = keys.toList()
    /** Stagger only applies to the first screenful; items scrolled in later start immediately. */
    internal fun staggerAllowed(): Boolean = System.currentTimeMillis() - createdAt < 700L
}

@Composable
fun rememberRevealSet(): RevealSet = rememberSaveable(
    saver = listSaver(save = { it.toList() }, restore = { RevealSet(it) })
) { RevealSet() }

/** Fade + slide up with a small stagger, once per item key. No-op with reduced motion. */
@Composable
fun Modifier.revealOnce(seen: RevealSet, key: Any, index: Int = 0): Modifier {
    val reduced = LocalReducedMotion.current
    val first = remember { seen.add(key.toString()) && !reduced }
    val delayMs = remember { if (first && seen.staggerAllowed()) index.coerceIn(0, 8) * 55L else 0L }
    val progress = remember { Animatable(if (first) 0f else 1f) }
    LaunchedEffect(first) {
        if (first) {
            delay(delayMs)
            progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 22.dp.toPx()
    }
}

// ---------------------------------------------------------------------------------------------
// Form-error shake + field flash
// ---------------------------------------------------------------------------------------------

/** Call [shake] when validation fails; attach to a button via CtiButton(shake = ...). */
@Stable
class ShakeState {
    internal var tick by mutableIntStateOf(0)
    fun shake() { tick++ }
}

@Composable
fun rememberShakeState(): ShakeState = remember { ShakeState() }

private val ErrorRed = Color(0xFFFF5A5F)

/** Horizontal shake plus a brief red tint over [shape] each time [state].shake() is called. */
@Composable
fun Modifier.shakeOnError(state: ShakeState?, shape: Shape = CtiShapes.pill): Modifier {
    val reduced = LocalReducedMotion.current
    val x = remember { Animatable(0f) }
    val tint = remember { Animatable(0f) }
    val tick = state?.tick ?: 0
    LaunchedEffect(tick) {
        if (tick == 0 || reduced) return@LaunchedEffect
        coroutineScope {
            launch {
                tint.snapTo(0f)
                tint.animateTo(1f, tween(90))
                tint.animateTo(0f, tween(650))
            }
            launch {
                x.snapTo(0f)
                x.animateTo(0f, keyframes {
                    durationMillis = 440
                    -12f at 50
                    11f at 110
                    -9f at 170
                    7f at 230
                    -4f at 300
                    2f at 370
                })
            }
        }
    }
    return this
        .graphicsLayer { translationX = x.value * density }
        .drawWithContent {
            drawContent()
            val a = tint.value
            if (a > 0.01f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val path = Path().apply {
                    when (outline) {
                        is Outline.Rectangle -> addRect(outline.rect)
                        is Outline.Rounded -> addRoundRect(outline.roundRect)
                        is Outline.Generic -> addPath(outline.path)
                    }
                }
                clipPath(path) { drawRect(ErrorRed.copy(alpha = 0.38f * a)) }
            }
        }
}

/**
 * Highlights an invalid field: scrolls it into view, then pulses a red outline.
 * Bump [flashKey] (starting from 0) to trigger.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.errorFlash(flashKey: Int, shape: Shape = CtiShapes.field): Modifier {
    val reduced = LocalReducedMotion.current
    val requester = remember { BringIntoViewRequester() }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(flashKey) {
        if (flashKey == 0) return@LaunchedEffect
        runCatching { requester.bringIntoView() }
        if (reduced) {
            glow.snapTo(1f); delay(1400); glow.snapTo(0f)
        } else {
            repeat(2) {
                glow.animateTo(1f, tween(130))
                glow.animateTo(0.2f, tween(210))
            }
            glow.animateTo(1f, tween(130))
            glow.animateTo(0f, tween(900))
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .drawBehind {
            val a = glow.value
            if (a > 0.01f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val path = Path().apply {
                    when (outline) {
                        is Outline.Rectangle -> addRect(outline.rect)
                        is Outline.Rounded -> addRoundRect(outline.roundRect)
                        is Outline.Generic -> addPath(outline.path)
                    }
                }
                drawPath(path, ErrorRed.copy(alpha = 0.10f * a))
                drawPath(path, ErrorRed.copy(alpha = a), style = Stroke(width = 2.dp.toPx()))
            }
        }
}

// ---------------------------------------------------------------------------------------------
// Gold shine sweep (cards, once per tap)
// ---------------------------------------------------------------------------------------------

@Stable
class ShineState internal constructor(private val scope: CoroutineScope, private val reduced: Boolean) {
    internal val progress = Animatable(0f)
    private var job: Job? = null
    fun play() {
        if (reduced) return
        job?.cancel()
        job = scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
            progress.snapTo(0f)
        }
    }
}

@Composable
fun rememberShine(): ShineState {
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current
    return remember(scope, reduced) { ShineState(scope, reduced) }
}

/** Draws a soft diagonal gold band sweeping across the already-clipped content once per [ShineState.play]. */
fun Modifier.goldShine(state: ShineState?): Modifier =
    if (state == null) this else this.drawWithContent {
        drawContent()
        val p = state.progress.value
        if (p > 0.001f && p < 0.999f) {
            val band = size.width * 0.45f
            val x = -band + (size.width + 2 * band) * p
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.5f to Color(0x40F3D9A4),
                        1f to Color.Transparent
                    ),
                    start = Offset(x, 0f),
                    end = Offset(x + band, band * 0.55f)
                )
            )
        }
    }

// ---------------------------------------------------------------------------------------------
// Success moment (gold check that scales and draws in, with a burst)
// ---------------------------------------------------------------------------------------------

/**
 * Full-screen, non-blocking celebration. Shown while [visible]; calls [onFinished] after ~1.5 s.
 * Skipped entirely (onFinished immediately) with reduced motion.
 */
@Composable
fun SuccessMoment(
    visible: Boolean,
    title: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    if (!visible) return
    val scrim = remember { Animatable(0f) }
    val scale = remember { Animatable(0.4f) }
    val draw = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (reduced) { onFinished(); return@LaunchedEffect }
        coroutineScope {
            launch { scrim.animateTo(1f, tween(200)) }
            launch { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) }
            launch { delay(120); draw.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch { delay(380); burst.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
            launch { delay(300); textAlpha.animateTo(1f, tween(250)) }
        }
        delay(550)
        scrim.animateTo(0f, tween(250))
        onFinished()
    }
    val c = CtiTheme.colors
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = scrim.value }
            .background(Color(0x99060A14)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val b = burst.value
                    if (b > 0f && b < 1f) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val inner = size.minDimension * (0.34f + 0.12f * b)
                        val outer = size.minDimension * (0.40f + 0.10f * b + 0.04f)
                        for (i in 0 until 12) {
                            val ang = Math.toRadians(i * 30.0 + 15.0)
                            val len = outer - inner
                            val a = (1f - b)
                            drawLine(
                                color = Color(0xFFF3D9A4).copy(alpha = a),
                                start = Offset(center.x + cos(ang).toFloat() * (inner + len * b), center.y + sin(ang).toFloat() * (inner + len * b)),
                                end = Offset(center.x + cos(ang).toFloat() * (outer + len * b), center.y + sin(ang).toFloat() * (outer + len * b)),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                Box(
                    Modifier
                        .size(104.dp)
                        .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                        .background(Color(0xE60E1626), CircleShape)
                        .border(2.dp, GlassTokens.GoldBorderBrushHero, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(54.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.12f, size.height * 0.54f)
                            lineTo(size.width * 0.40f, size.height * 0.80f)
                            lineTo(size.width * 0.88f, size.height * 0.24f)
                        }
                        val measure = PathMeasure().apply { setPath(path, false) }
                        val seg = Path()
                        measure.getSegment(0f, measure.length * draw.value, seg, true)
                        drawPath(
                            seg,
                            color = c.accent,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = c.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Unread badge
// ---------------------------------------------------------------------------------------------

private class LastCount { var value = 0 }

/** Gold pill with the unread count. Pops in (spring scale) when it appears; the number rolls when it changes. */
@Composable
fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val c = CtiTheme.colors
    val last = remember { LastCount() }
    if (count > 0) last.value = count
    val display = if (count > 0) count else last.value
    androidx.compose.animation.AnimatedVisibility(
        visible = count > 0,
        modifier = modifier,
        enter = if (reduced) androidx.compose.animation.EnterTransition.None else
            androidx.compose.animation.scaleIn(spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.2f) +
                androidx.compose.animation.fadeIn(tween(120)),
        exit = if (reduced) androidx.compose.animation.ExitTransition.None else
            androidx.compose.animation.scaleOut(tween(150)) + androidx.compose.animation.fadeOut(tween(150))
    ) {
        Box(
            Modifier
                .height(24.dp)
                .androidx_minWidth()
                .background(c.accent, CircleShape)
                .border(1.dp, Color(0x66FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = display,
                transitionSpec = {
                    if (reduced) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    else (androidx.compose.animation.slideInVertically(tween(220)) { it } + androidx.compose.animation.fadeIn(tween(160))) togetherWith
                        (androidx.compose.animation.slideOutVertically(tween(220)) { -it } + androidx.compose.animation.fadeOut(tween(120)))
                },
                label = "unreadCount"
            ) { n ->
                Text(
                    if (n > 9) "9+" else n.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.onAccent,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

private fun Modifier.androidx_minWidth(): Modifier = this.defaultMinSize(minWidth = 24.dp)

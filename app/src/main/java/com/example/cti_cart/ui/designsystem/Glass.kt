package com.example.cti_cart.ui.designsystem

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import kotlin.math.roundToInt

/*
 * "Dark glass + gold" building blocks:
 *   GlassBackground / Modifier.glassScreen()  navy-to-charcoal gradient with gold, teal and purple glows
 *   Modifier.glassSurface()                   frosted card fill + gold gradient border (+ real blur on API 31+)
 *   Modifier.goldBorder()                     the thin gold gradient border on its own
 *   GlassBottomSheet / GlassAlertDialog / GlassDropdownMenu
 */

object GlassTokens {
    /** Real backdrop blur needs RenderEffect, which exists from Android 12 (API 31). */
    val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val BlurRadius = 18.dp

    val GoldBorderBrush: Brush = Brush.linearGradient(
        0f to Color(0xFFF6E3AE),
        0.28f to Color(0xFFC89B4E),
        0.55f to Color(0x59C89B4E),
        0.80f to Color(0xFFE9CB86),
        1f to Color(0xFFA87B36)
    )
    val GoldBorderBrushHero: Brush = Brush.linearGradient(
        0f to Color(0xFFFBEBC0),
        0.35f to Color(0xFFD9AE60),
        0.60f to Color(0xFFB98A40),
        1f to Color(0xFFF3DA9C)
    )

    /** Translucent frosted fill used with real blur (API 31+). */
    val GlassFill: Brush = Brush.verticalGradient(
        0f to Color(0x21FFFFFF),
        0.55f to Color(0x0EFFFFFF),
        1f to Color(0x16FFFFFF)
    )
    /** More opaque fill for devices without backdrop blur (below API 31). */
    val GlassFillOpaque: Brush = Brush.verticalGradient(
        0f to Color(0xEB252C40),
        0.55f to Color(0xEB1B2133),
        1f to Color(0xEB202638)
    )
    val HeroFill: Brush = Brush.verticalGradient(
        0f to Color(0x38E2BE78),
        0.5f to Color(0x14FFFFFF),
        1f to Color(0x1AE2BE78)
    )
    val HeroFillOpaque: Brush = Brush.verticalGradient(
        0f to Color(0xF04A3E26),
        0.5f to Color(0xF01E2234),
        1f to Color(0xF0302A24)
    )
    /** Bold gold gradient for big numbers. */
    val GoldNumberBrush: Brush = Brush.verticalGradient(
        0f to Color(0xFFFBEBC0),
        0.45f to Color(0xFFE7C57F),
        1f to Color(0xFFC79A4E)
    )
    val SheetFill: Brush = Brush.verticalGradient(
        0f to Color(0xFA1B2338),
        1f to Color(0xFA12161F)
    )
}

/** Paints the navy-to-charcoal gradient and the soft gold / teal / purple glow blobs. */
fun DrawScope.drawGlassBackdrop(width: Float = size.width, height: Float = size.height) {
    drawRect(
        brush = Brush.linearGradient(
            0f to com.example.cti_cart.ui.theme.NavyTop,
            0.45f to com.example.cti_cart.ui.theme.NavyMid,
            1f to com.example.cti_cart.ui.theme.Charcoal,
            start = Offset(width * 0.30f, 0f),
            end = Offset(width * 0.70f, height)
        ),
        size = Size(width, height)
    )
    glow(width * 0.08f, height * 0.18f, width * 0.46f, height * 0.30f, com.example.cti_cart.ui.theme.GlowGold.copy(alpha = 0.42f))
    glow(width * 1.00f, height * 0.42f, width * 0.50f, height * 0.32f, com.example.cti_cart.ui.theme.GlowTeal.copy(alpha = 0.50f))
    glow(width * 0.20f, height * 0.92f, width * 0.55f, height * 0.30f, com.example.cti_cart.ui.theme.GlowPurple.copy(alpha = 0.38f))
    glow(width * 0.90f, height * 1.00f, width * 0.40f, height * 0.24f, com.example.cti_cart.ui.theme.GlowAmber.copy(alpha = 0.30f))
}

private fun DrawScope.glow(cx: Float, cy: Float, rx: Float, ry: Float, color: Color) {
    if (rx <= 0f || ry <= 0f) return
    withTransform({
        translate(cx, cy)
        scale(1f, ry / rx, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to color,
                0.7f to color.copy(alpha = 0f),
                1f to color.copy(alpha = 0f),
                center = Offset.Zero,
                radius = rx
            ),
            radius = rx,
            center = Offset.Zero
        )
    }
}

/** Full-screen glass background for a screen's root layout (opaque, so screen transitions stay clean). */
fun Modifier.glassScreen(): Modifier = this.drawBehind { drawGlassBackdrop() }

/** Container that paints the glass background behind its content. */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glassScreen(), content = content)
}

/** Thin gold gradient border. */
fun Modifier.goldBorder(
    shape: Shape = CtiShapes.card,
    width: Dp = 1.2.dp,
    hero: Boolean = false
): Modifier = this.border(
    width,
    if (hero) GlassTokens.GoldBorderBrushHero else GlassTokens.GoldBorderBrush,
    shape
)

/**
 * Frosted glass surface with a gold gradient border.
 *
 * On Android 12+ (API 31) it draws a real blurred copy of the screen background behind itself
 * (RenderEffect). Below that it uses a more opaque fill so text stays readable.
 * [tint] (optional) is painted over the glass, e.g. a translucent gold or red wash.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = CtiShapes.card,
    tint: Color = Color.Unspecified,
    hero: Boolean = false,
    borderWidth: Dp = if (hero) 1.5.dp else 1.2.dp
): Modifier {
    val blur = GlassTokens.blurSupported
    var origin by remember { mutableStateOf(Offset.Zero) }
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val fill = when {
        hero && blur -> GlassTokens.HeroFill
        hero -> GlassTokens.HeroFillOpaque
        blur -> GlassTokens.GlassFill
        else -> GlassTokens.GlassFillOpaque
    }
    var result = this
    if (blur) {
        val layer = rememberGraphicsLayer()
        val radiusPx = with(density) { GlassTokens.BlurRadius.toPx() }
        remember(layer, radiusPx) {
            layer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
            true
        }
        result = result
            .onGloballyPositioned { origin = it.positionInWindow() }
            .clip(shape)
            .drawBehind {
                val w = window.containerSize.width.toFloat()
                val h = window.containerSize.height.toFloat()
                layer.record(this, layoutDirection, IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                    translate(-origin.x, -origin.y) { drawGlassBackdrop(w, h) }
                }
                drawLayer(layer)
            }
    } else {
        result = result.clip(shape)
    }
    result = result.background(fill, shape)
    if (tint != Color.Unspecified) result = result.background(tint, shape)
    return result.goldBorder(shape, borderWidth, hero)
}

// ---------------------------------------------------------------------------------------------
// Sheets, dialogs, menus
// ---------------------------------------------------------------------------------------------

/** Modal bottom sheet on deep glass with a gold top border and gold drag handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded),
        containerColor = Color.Transparent,
        contentColor = CtiTheme.colors.ink,
        scrimColor = Color(0xB3050A16),
        shape = shape,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(GlassTokens.SheetFill, shape)
                .goldBorder(shape, 1.2.dp)
        ) {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GlassTokens.GoldBorderBrush)
            )
            content()
        }
    }
}

/** AlertDialog on deep glass with a gold border. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    val c = CtiTheme.colors
    val shape = RoundedCornerShape(24.dp)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.goldBorder(shape, 1.2.dp),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = c.surface,
        iconContentColor = c.accentOnSurface,
        titleContentColor = c.ink,
        textContentColor = c.inkDim,
        tonalElevation = 0.dp
    )
}

/** Dropdown menu on deep glass with a gold border. */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        containerColor = CtiTheme.colors.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, GlassTokens.GoldBorderBrush),
        content = content
    )
}

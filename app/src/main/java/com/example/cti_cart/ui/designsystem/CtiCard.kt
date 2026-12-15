package com.example.cti_cart.ui.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme

/** Frosted glass surface with a gold border (see [glassSurface]). [color] is an optional tint over the glass. */
@Composable
fun Modifier.ctiSurface(
    shape: Shape = CtiShapes.card,
    color: Color = Color.Unspecified
): Modifier = this.glassSurface(shape = shape, tint = color)

/** The standard card: frosted glass, thin gold gradient border, 24dp corners. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CtiShapes.card,
    color: Color = Color.Unspecified,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shine = if (onClick != null) rememberShine() else null
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction, 0.97f) else Modifier)
            .ctiSurface(shape, color)
            .goldShine(shine)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = { shine?.play(); onClick() }
                ) else Modifier
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides CtiTheme.colors.ink) { content() }
    }
}

/** Kept under its original name so every screen picks up the glass look. */
@Composable
fun CtiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CtiShapes.card,
    color: Color = Color.Unspecified,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) = GlassCard(modifier, onClick, shape, color, contentPadding, content)

/**
 * Hero card: gold-washed glass with a brighter gold border. Content colour defaults to the
 * light text colour. [brush] is accepted for source compatibility and ignored.
 */
@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") brush: Brush? = null,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    contentPadding: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shine = if (onClick != null) rememberShine() else null
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction, 0.97f) else Modifier)
            .glassSurface(shape = shape, hero = true)
            .goldShine(shine)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = { shine?.play(); onClick() }
                ) else Modifier
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides CtiTheme.colors.ink) { content() }
    }
}

package com.example.cti_cart.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.White

/** Soft elevated surface: brand-tinted shadow in light mode, hairline border in dark mode. */
@Composable
fun Modifier.ctiSurface(
    shape: Shape = CtiShapes.card,
    color: Color = CtiTheme.colors.surface,
    elevation: Dp = 14.dp
): Modifier {
    val c = CtiTheme.colors
    return if (c.isDark) {
        this.clip(shape).background(color).border(1.dp, c.hairline, shape)
    } else {
        this
            .shadow(elevation, shape, ambientColor = c.shadow.copy(alpha = 0.05f), spotColor = c.shadow.copy(alpha = 0.10f))
            .clip(shape)
            .background(color)
    }
}

@Composable
fun CtiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CtiShapes.card,
    color: Color = CtiTheme.colors.surface,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction, 0.98f) else Modifier)
            .ctiSurface(shape, color)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides CtiTheme.colors.ink) { content() }
    }
}

/** Hero card filled with the role gradient; content defaults to white. */
@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    brush: Brush = heroBrush(),
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    contentPadding: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = CtiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction, 0.98f) else Modifier)
            .shadow(
                if (c.isDark) 0.dp else 16.dp, shape,
                ambientColor = c.accent.copy(alpha = 0.30f), spotColor = c.accent.copy(alpha = 0.30f)
            )
            .clip(shape)
            .background(brush)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(color = White),
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides White) { content() }
    }
}

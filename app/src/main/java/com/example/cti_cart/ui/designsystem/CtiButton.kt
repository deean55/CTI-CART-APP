package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiMotion
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import com.example.cti_cart.ui.theme.White

enum class CtiButtonStyle { Primary, Secondary, Tonal, Danger, Text }

/** Role-accent gradient used by primary buttons and hero cards. */
@Composable
fun accentBrush(): Brush {
    val c = CtiTheme.colors
    return Brush.linearGradient(listOf(c.accent, c.accentLight))
}

@Composable
fun heroBrush(): Brush {
    val c = CtiTheme.colors
    return Brush.linearGradient(listOf(c.accentDeep, c.accent, c.accentLight))
}

/** Scale-down-on-press feedback (disabled when the user prefers reduced motion). */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val s by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = CtiMotion.pressSpring(),
        label = "pressScale"
    )
    return this.scale(s)
}

/**
 * GradientButton / pill button used across the app.
 */
@Composable
fun CtiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: CtiButtonStyle = CtiButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 56.dp,
    trailingIcon: ImageVector? = null
) {
    val c = CtiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = CtiShapes.pill
    val contentColor: Color
    var base = modifier
        .pressScale(interaction)
        .height(height)

    when (style) {
        CtiButtonStyle.Primary -> {
            contentColor = White
            if (enabled && !c.isDark) {
                base = base.shadow(10.dp, shape, ambientColor = c.accent.copy(alpha = 0.35f), spotColor = c.accent.copy(alpha = 0.35f))
            }
            base = base.clip(shape).background(accentBrush())
        }
        CtiButtonStyle.Secondary -> {
            contentColor = c.accentOnSurface
            base = base.clip(shape).background(c.surface).border(1.5.dp, c.hairline, shape)
        }
        CtiButtonStyle.Tonal -> {
            contentColor = c.accentOnSurface
            base = base.clip(shape).background(c.accent.copy(alpha = if (c.isDark) 0.22f else 0.10f))
        }
        CtiButtonStyle.Danger -> {
            contentColor = c.status.rejected.content
            base = base.clip(shape).background(c.status.rejected.container)
        }
        CtiButtonStyle.Text -> {
            contentColor = c.accentOnSurface
            base = base.clip(shape)
        }
    }

    Box(
        modifier = base
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = contentColor),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = contentColor,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                    if (text.isNotEmpty()) Spacer(Modifier.width(8.dp))
                }
                if (text.isNotEmpty()) {
                    Text(
                        text,
                        color = contentColor,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingIcon != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(trailingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Round 40dp icon button on a raised surface. */
@Composable
fun CtiIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CtiTheme.colors.ink,
    container: Color = CtiTheme.colors.surface,
    size: Dp = 42.dp,
    enabled: Boolean = true
) {
    val c = CtiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction, 0.92f)
            .size(size)
            .then(
                if (!c.isDark && container == c.surface)
                    Modifier.shadow(2.dp, CircleShape, ambientColor = c.shadow.copy(alpha = 0.10f), spotColor = c.shadow.copy(alpha = 0.10f))
                else Modifier
            )
            .clip(CircleShape)
            .background(container)
            .then(if (c.isDark && container == c.surface) Modifier.border(1.dp, c.hairline, CircleShape) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

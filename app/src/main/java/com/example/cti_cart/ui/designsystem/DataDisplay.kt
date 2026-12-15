package com.example.cti_cart.ui.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import com.example.cti_cart.ui.theme.NumberText

/** KPI tile / StatCard: tinted icon, big tabular number that counts up, label. */
@Composable
fun KpiTile(
    value: Int?,
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val reduced = LocalReducedMotion.current
    // Count up from 0 on first load only; coming back to the dashboard (restored state) shows the value straight away.
    var counted by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val anim = remember { Animatable(if (counted) (value ?: 0).toFloat() else 0f) }
    LaunchedEffect(value) {
        if (value == null) return@LaunchedEffect
        if (reduced || (counted && anim.value == 0f)) anim.snapTo(value.toFloat())
        else anim.animateTo(value.toFloat(), tween(800, easing = FastOutSlowInEasing))
        counted = true
    }
    CtiCard(modifier = modifier, onClick = onClick, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), contentPadding = 14.dp) {
        IconBadge(icon, tint, size = 34.dp)
        Spacer(Modifier.height(10.dp))
        if (value == null) {
            Box(
                Modifier
                    .padding(vertical = 4.dp)
                    .width(44.dp)
                    .height(24.dp)
                    .shimmer()
            )
        } else {
            Text(
                anim.value.toInt().toString().padStart(2, '0'),
                style = NumberText.kpi.copy(brush = GlassTokens.GoldNumberBrush)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = CtiTheme.colors.inkDim,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Label / value row with an optional hairline divider. */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    divider: Boolean = true
) {
    val c = CtiTheme.colors
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = c.inkMute)
            Spacer(Modifier.width(16.dp))
            Text(
                value.ifBlank { "—" },
                style = if (numeric) NumberText.value else MaterialTheme.typography.titleSmall,
                color = if (numeric) c.accentOnSurface else c.ink,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (divider) HorizontalDivider(color = c.hairline, thickness = 1.dp)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = CtiTheme.colors.ink)
        if (actionText != null && onAction != null) {
            CtiButton(actionText, onAction, style = CtiButtonStyle.Text, height = 36.dp)
        }
    }
}

/** Friendly empty / error state with line-art illustration. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    art: LineArt = LineArts.part,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = CtiTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .width(140.dp)
                .height(110.dp)
                .background(c.surfaceTint, androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                .goldBorder(androidx.compose.foundation.shape.RoundedCornerShape(28.dp), 1.dp),
            contentAlignment = Alignment.Center
        ) {
            LineArtImage(art, Modifier.width(110.dp).height(84.dp), stroke = c.inkDim, accent = c.accentOnSurface)
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = c.inkDim, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            CtiButton(actionText, onAction, height = 48.dp)
        }
    }
}

/** Skeleton placeholder list shown while data loads. */
@Composable
fun SkeletonList(count: Int = 3, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(count) {
            CtiCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(64.dp).height(64.dp).shimmer(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth(0.6f).height(16.dp).shimmer())
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth(0.9f).height(12.dp).shimmer())
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth(0.4f).height(12.dp).shimmer())
                    }
                }
            }
        }
    }
}

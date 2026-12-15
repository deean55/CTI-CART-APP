package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.ChipTone
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText

data class StatusVisual(val tone: ChipTone, val icon: ImageVector, val label: String)

/** One place that maps a quote / RFQ status to colour + icon + label. */
@Composable
fun statusVisual(status: String): StatusVisual {
    val t = CtiTheme.colors.status
    val label = status.ifBlank { "Pending" }
    return when (status.trim().lowercase()) {
        "accepted" -> StatusVisual(t.accepted, Icons.Filled.CheckCircle, "Accepted")
        "rejected" -> StatusVisual(t.rejected, Icons.Filled.Cancel, "Rejected")
        "negotiation", "negotiating" -> StatusVisual(t.negotiation, Icons.Filled.SwapHoriz, "Negotiation")
        "quoted", "submitted" -> StatusVisual(t.negotiation, Icons.Filled.Description, label)
        "closed" -> StatusVisual(t.neutral, Icons.Filled.Lock, "Closed")
        "open" -> StatusVisual(t.accepted, Icons.Filled.FiberManualRecord, "Open")
        "pending", "" -> StatusVisual(t.pending, Icons.Filled.Schedule, "Pending")
        else -> StatusVisual(t.pending, Icons.Filled.Schedule, label)
    }
}

/** Status chip: icon + label + colour (never colour alone). */
@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val v = statusVisual(status)
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(CtiShapes.pill)
            .background(v.tone.container)
            .border(1.dp, v.tone.content.copy(alpha = 0.40f), CtiShapes.pill)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = "Status: ${v.label}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(v.icon, contentDescription = null, tint = v.tone.content, modifier = Modifier.size(if (v.label == "Open") 8.dp else 13.dp))
        Text(v.label, color = v.tone.content, style = MaterialTheme.typography.labelSmall)
    }
}

/** Small neutral chip for specs such as material, quantity, machine. */
@Composable
fun SpecChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    numeric: Boolean = false,
    tone: ChipTone = CtiTheme.colors.status.neutral
) {
    Row(
        modifier = modifier
            .height(24.dp)
            .clip(CtiShapes.pill)
            .background(tone.container)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = tone.content, modifier = Modifier.size(12.dp))
        Text(
            text,
            color = tone.content,
            style = if (numeric) NumberText.small else MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

/** Pill filter chip; selected = gold fill, otherwise glass with a gold hairline. */
@Composable
fun CtiFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = CtiTheme.colors
    val bg by animateColorAsState(if (selected) c.accent else Color(0x12FFFFFF), label = "chipBg")
    val fg by animateColorAsState(if (selected) c.onAccent else c.inkDim, label = "chipFg")
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CtiShapes.pill)
            .background(bg)
            .then(if (!selected) Modifier.border(1.dp, c.hairline, CtiShapes.pill) else Modifier)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, style = MaterialTheme.typography.labelMedium.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.88f))
    }
}

/** Role badge shown in the top bar: "Machine owner" / "Job provider" (gold on glass). */
@Composable
fun RoleBadge(supplier: Boolean, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    val accent = c.accentOnSurface
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(CtiShapes.pill)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), CtiShapes.pill)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        Text(
            if (supplier) "Machine owner" else "Job provider",
            color = accent,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/** Small round tinted icon container used in tiles and rows. */
@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    container: Color = Color.Unspecified
) {
    val shape = CtiShapes.iconChip
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (container == Color.Unspecified)
                    Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.07f)))
                else Brush.verticalGradient(listOf(container, container)),
                shape
            )
            .border(1.dp, tint.copy(alpha = 0.38f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

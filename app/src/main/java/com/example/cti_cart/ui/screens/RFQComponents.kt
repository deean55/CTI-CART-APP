package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.cti_cart.data.model.RFQ
import com.example.cti_cart.ui.designsystem.LineArtImage
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.SpecChip
import com.example.cti_cart.ui.designsystem.StatusChip
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** RFQ status chip (kept for existing call sites; delegates to the shared StatusChip). */
@Composable
fun RFQStatusBadge(status: String) {
    StatusChip(status)
}

/** Drawing thumbnail tile; tappable when a drawing is attached. */
@Composable
fun RfqThumb(hasDrawing: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceTint)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "View drawing", onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        LineArtImage(
            LineArts.part,
            Modifier.size(52.dp),
            stroke = if (hasDrawing) c.inkDim else c.inkMute.copy(alpha = 0.6f),
            accent = c.accentOnSurface,
            strokeWidthDp = 1.3f
        )
        if (hasDrawing) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Visibility, "View drawing", tint = c.onAccent, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RfqMetaChips(rfq: RFQ) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (rfq.machine.isNotBlank()) SpecChip(rfq.machine, icon = Icons.Filled.Build)
        if (rfq.quantity.isNotBlank()) SpecChip("Qty ${rfq.quantity}", icon = Icons.Filled.Inventory2, numeric = true)
    }
}

/** Days from today until a "d/M/yyyy" date, or null if it can't be parsed. */
fun daysUntil(date: String): Long? = try {
    val p = date.split("/").map { it.trim().toInt() }
    val target = Calendar.getInstance().apply {
        clear(); set(p[2], p[1] - 1, p[0])
    }
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    TimeUnit.MILLISECONDS.toDays(target.timeInMillis - today.timeInMillis)
} catch (e: Exception) {
    null
}

/** "Due 12 Dec, 2026 · 4 days left" row; turns red when due within 2 days. */
@Composable
fun RfqDueRow(requiredBy: String, trailing: String? = null) {
    val c = CtiTheme.colors
    val days = daysUntil(requiredBy)
    val urgent = days != null && days <= 2
    val color = if (urgent) c.status.rejected.content else c.inkMute
    val left = when {
        requiredBy.isBlank() -> "No deadline"
        days == null -> "Due ${formatDate(requiredBy)}"
        days < 0 -> "Overdue · ${formatDate(requiredBy)}"
        days == 0L -> "Due today"
        days == 1L -> "Due tomorrow"
        else -> "Due ${formatDate(requiredBy)} · $days days left"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Event, null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(left, style = NumberText.small, color = color, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = NumberText.small, color = c.inkMute)
        }
    }
}

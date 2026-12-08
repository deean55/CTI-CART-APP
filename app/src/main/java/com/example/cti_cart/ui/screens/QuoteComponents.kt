package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText
import java.util.Locale

/** ₹ amount with grouping, e.g. 1,87,500.00 (follows the device locale). */
fun formatRupees(value: Double): String =
    "₹" + String.format(Locale.getDefault(), "%,.2f", value)

fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.getDefault(), "%.2f", value)

/** Accent-tinted block with the quote total in big tabular numbers. */
@Composable
fun QuoteTotalBlock(
    total: Double,
    quantity: Double,
    unitPrice: Double,
    modifier: Modifier = Modifier
) {
    val c = CtiTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(c.accent.copy(alpha = if (c.isDark) 0.16f else 0.07f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            "Total for ${formatQty(quantity)} pcs",
            style = MaterialTheme.typography.labelMedium,
            color = c.inkMute
        )
        Text(formatRupees(total), style = NumberText.hero.copy(fontSize = NumberText.kpi.fontSize * 1.1f), color = c.accentOnSurface)
        Text(
            "${formatRupees(unitPrice)} per unit",
            style = NumberText.small,
            color = c.inkDim
        )
    }
}

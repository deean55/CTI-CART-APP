package com.example.cti_cart.ui.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.LocalReducedMotion
import com.example.cti_cart.ui.theme.White

private enum class StepState { Done, Current, Upcoming, Failed }

/**
 * Quote journey stepper: RFQ posted > Quote sent > Negotiation > Decision.
 * Only shows stages the app actually records (production/delivery are not tracked yet).
 */
@Composable
fun QuoteJourney(status: String, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    val s = status.trim().lowercase()
    val finalLabel = when (s) { "accepted" -> "Accepted"; "rejected" -> "Rejected"; else -> "Decision" }
    val labels = listOf("RFQ posted", "Quote sent", "Negotiation", finalLabel)
    val states = when (s) {
        "negotiation", "negotiating" -> listOf(StepState.Done, StepState.Done, StepState.Current, StepState.Upcoming)
        "accepted" -> listOf(StepState.Done, StepState.Done, StepState.Done, StepState.Done)
        "rejected" -> listOf(StepState.Done, StepState.Done, StepState.Done, StepState.Failed)
        else -> listOf(StepState.Done, StepState.Current, StepState.Upcoming, StepState.Upcoming)
    }
    val done = c.status.accepted.content
    val failed = c.status.rejected.content
    val reduced = LocalReducedMotion.current
    val pulse = if (reduced) 0.5f else {
        val t = rememberInfiniteTransition(label = "halo")
        val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "haloV")
        v
    }

    Column(modifier.semantics { contentDescription = "Quote progress: $status" }) {
        Box(Modifier.fillMaxWidth().height(30.dp)) {
            Canvas(Modifier.fillMaxWidth().height(30.dp)) {
                val n = labels.size
                val seg = size.width / n
                for (i in 1 until n) {
                    val x0 = seg * (i - 1) + seg / 2
                    val x1 = seg * i + seg / 2
                    val col = if (states[i] == StepState.Done || states[i] == StepState.Failed || states[i] == StepState.Current) done else c.hairline
                    drawLine(col, Offset(x0, size.height / 2), Offset(x1, size.height / 2), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                states.forEach { st ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        val nodeColor: Color = when (st) {
                            StepState.Done -> done
                            StepState.Current -> c.accent
                            StepState.Failed -> failed
                            StepState.Upcoming -> c.hairline
                        }
                        if (st == StepState.Current) {
                            Box(
                                Modifier
                                    .size((26 + 6 * pulse).dp)
                                    .clip(CircleShape)
                                    .background(c.accent.copy(alpha = 0.18f))
                            )
                        }
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(nodeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            when (st) {
                                StepState.Done -> Icon(Icons.Filled.Check, null, tint = c.onAccent, modifier = Modifier.size(13.dp))
                                StepState.Failed -> Icon(Icons.Filled.Close, null, tint = c.onAccent, modifier = Modifier.size(13.dp))
                                StepState.Current -> Box(Modifier.size(8.dp).clip(CircleShape).background(c.onAccent))
                                StepState.Upcoming -> {}
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            labels.forEachIndexed { i, l ->
                Text(
                    l,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.9f),
                    color = when (states[i]) {
                        StepState.Upcoming -> c.inkMute
                        StepState.Failed -> failed
                        else -> c.ink
                    }
                )
            }
        }
    }
}

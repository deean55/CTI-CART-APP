package com.example.cti_cart.ui.screens

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Verified
import com.example.cti_cart.ui.designsystem.GlassAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.example.cti_cart.data.ChatRepository
import com.example.cti_cart.data.OrderRepository
import com.example.cti_cart.model.Order
import com.example.cti_cart.model.OrderStage
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiFilterChip
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.InfoRow
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.ChipTone
import com.example.cti_cart.ui.theme.CtiShapes
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// -------------------- HELPERS --------------------

@Composable
private fun stageTone(stage: String): ChipTone {
    val t = com.example.cti_cart.ui.theme.CtiTheme.colors.status
    return when (stage) {
        OrderStage.IN_PRODUCTION -> t.pending
        OrderStage.SHIPPED -> t.negotiation
        OrderStage.DELIVERED -> t.accepted
        else -> t.neutral
    }
}

private fun stageIcon(stage: String): ImageVector = when (stage) {
    OrderStage.IN_PRODUCTION -> Icons.Filled.Factory
    OrderStage.SHIPPED -> Icons.Filled.LocalShipping
    OrderStage.DELIVERED -> Icons.Filled.Verified
    else -> Icons.Filled.Inventory2
}

fun formatOrderDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(millis))

@Composable
private fun StageChip(stage: String, modifier: Modifier = Modifier) {
    val tone = stageTone(stage)
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(CtiShapes.pill)
            .background(tone.container)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(stageIcon(stage), null, tint = tone.content, modifier = Modifier.size(13.dp))
        Text(stage, color = tone.content, style = MaterialTheme.typography.labelSmall)
    }
}

/** Four thin segments, one per stage. */
@Composable
private fun StageProgress(stage: String, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    val reached = OrderStage.all.indexOf(stage)
    val fill = if (stage == OrderStage.DELIVERED) c.status.accepted.content else c.accent
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OrderStage.all.forEachIndexed { i, _ ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CtiShapes.pill)
                    .background(if (i <= reached) fill else c.hairline)
            )
        }
    }
}

// -------------------- ORDERS LIST --------------------

class OrdersState(val supplier: Boolean) {
    var orders by mutableStateOf<List<Order>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    internal var reloadKey by mutableIntStateOf(0)
    internal var backfilled = false
    fun reload() { reloadKey++ }
}

@Composable
fun rememberMyOrders(supplier: Boolean): OrdersState {
    val state = remember(supplier) { OrdersState(supplier) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.reloadKey) {
        if (state.orders.isEmpty()) state.isLoading = true
        fun load() = OrderRepository.listMyOrders(
            asSupplier = supplier,
            onResult = { state.orders = it; state.error = null; state.isLoading = false },
            onFailure = { state.error = it.message ?: "Couldn't load your orders."; state.isLoading = false }
        )
        load()
        // Buyers: create orders for quotes accepted before this feature existed (once per visit).
        if (!supplier && !state.backfilled) {
            state.backfilled = true
            OrderRepository.backfillAcceptedQuotes { created -> if (created > 0) load() }
        }
    }
    return state
}

@Composable
fun OrdersScreen(navController: NavController, supplier: Boolean) {
    RoleTheme(supplier = supplier) {
        val state = rememberMyOrders(supplier)
        var showDelivered by remember { mutableStateOf(false) }
        OrdersLayout(
            orders = state.orders,
            supplier = supplier,
            showDelivered = showDelivered,
            onFilter = { showDelivered = it },
            isLoading = state.isLoading,
            error = state.error,
            onRetry = { state.reload() },
            onBack = { navController.popBackStack() },
            onOpen = { navController.navigate("order/${it.id}/${if (supplier) "supplier" else "buyer"}") }
        )
    }
}

/** Stateless layout (also used for previews). */
@Composable
fun OrdersLayout(
    orders: List<Order>,
    supplier: Boolean,
    showDelivered: Boolean,
    onFilter: (Boolean) -> Unit,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpen: (Order) -> Unit
) {
    val c = CtiTheme.colors
    val active = orders.filter { !it.isDelivered }
    val delivered = orders.filter { it.isDelivered }
    val shown = if (showDelivered) delivered else active

    Column(Modifier.fillMaxSize().glassScreen()) {
        CtiTopBar(
            title = if (supplier) "My orders" else "Orders",
            subtitle = if (orders.isEmpty()) null else "${active.size} active · ${delivered.size} delivered",
            onBack = onBack
        )
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CtiFilterChip("Active (${active.size})", !showDelivered, { onFilter(false) })
            CtiFilterChip("Delivered (${delivered.size})", showDelivered, { onFilter(true) })
        }
        Spacer(Modifier.height(8.dp))
        when {
            isLoading && orders.isEmpty() -> SkeletonList(count = 3, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            error != null && orders.isEmpty() -> EmptyState(
                title = "Couldn't load orders",
                message = error,
                actionText = "Try again",
                onAction = onRetry
            )
            shown.isEmpty() -> EmptyState(
                title = if (showDelivered) "No delivered orders yet" else "No active orders",
                message = if (supplier) "Orders appear here once a buyer accepts one of your quotes."
                else "When you accept a quote, the order shows up here so you can track it."
            )
            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                itemsIndexed(shown, key = { _, it -> it.id }) { index, order ->
                    OrderCard(order, supplier, Modifier.revealOnce(seen, order.id, index)) { onOpen(order) }
                }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(order: Order, supplier: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = CtiTheme.colors
    val other = (if (supplier) order.buyerName else order.supplierName).ifBlank { if (supplier) "Buyer" else "Supplier" }
    CtiCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    order.partName.ifBlank { "Order" },
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(other, style = MaterialTheme.typography.bodySmall, color = c.inkMute, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            StageChip(order.stage)
        }
        Spacer(Modifier.height(14.dp))
        StageProgress(order.stage)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column {
                Text("${formatQty(order.quantity)} pcs", style = MaterialTheme.typography.bodySmall, color = c.inkDim)
                if (order.deliveryTime.isNotBlank()) {
                    Text("Delivery: ${order.deliveryTime}", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
                }
            }
            Text(formatRupees(order.totalAmount), style = NumberText.value, color = c.ink)
        }
    }
}

// -------------------- ORDER DETAIL --------------------

@Composable
fun OrderDetailScreen(navController: NavController, orderId: String, supplier: Boolean) {
    RoleTheme(supplier = supplier) {
        var order by remember { mutableStateOf<Order?>(null) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var advancing by remember { mutableStateOf(false) }
        var actionError by remember { mutableStateOf<String?>(null) }
        var reloadKey by remember { mutableIntStateOf(0) }

        LaunchedEffect(orderId, reloadKey) {
            OrderRepository.getOrder(
                orderId,
                onResult = {
                    order = it
                    error = if (it == null) "This order no longer exists." else null
                    isLoading = false
                },
                onFailure = { error = it.message ?: "Couldn't load this order."; isLoading = false }
            )
        }

        OrderDetailLayout(
            order = order,
            supplier = supplier,
            isLoading = isLoading,
            error = error,
            advancing = advancing,
            actionError = actionError,
            onRetry = { isLoading = true; reloadKey++ },
            onBack = { navController.popBackStack() },
            onChat = {
                order?.let { o ->
                    ChatRepository.ensureChat(
                        o.chatId, o.rfqId, o.buyerId, o.supplierId, o.partName, o.buyerName, o.supplierName
                    ) { navController.navigate("chat/${o.chatId}") }
                }
            },
            onAdvance = {
                order?.let { o ->
                    advancing = true
                    actionError = null
                    OrderRepository.advanceStage(
                        o,
                        onSuccess = { advancing = false; reloadKey++ },
                        onFailure = { advancing = false; actionError = it.message ?: "Couldn't update the order." }
                    )
                }
            }
        )
    }
}

/** Stateless layout (also used for previews). */
@Composable
fun OrderDetailLayout(
    order: Order?,
    supplier: Boolean,
    isLoading: Boolean,
    error: String?,
    advancing: Boolean,
    actionError: String?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onChat: () -> Unit,
    onAdvance: () -> Unit
) {
    val c = CtiTheme.colors
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().glassScreen()) {
        CtiTopBar(title = "Order", subtitle = order?.partName, onBack = onBack)
        when {
            isLoading && order == null -> SkeletonList(count = 2, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            order == null -> EmptyState(
                title = "Couldn't load order",
                message = error ?: "Something went wrong.",
                actionText = "Try again",
                onAction = onRetry
            )
            else -> {
                val other = (if (supplier) order.buyerName else order.supplierName).ifBlank { if (supplier) "Buyer" else "Supplier" }
                val next = OrderStage.next(order.stage)
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CtiCard(Modifier.fillMaxWidth().enterAnimation(0)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(other)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (supplier) "Buyer" else "Supplier",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.inkMute
                                )
                                Text(other, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StageChip(order.stage)
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Part", order.partName)
                        InfoRow("Quantity", "${formatQty(order.quantity)} pcs", numeric = true)
                        InfoRow("Delivery", order.deliveryTime)
                        InfoRow("Total", formatRupees(order.totalAmount), numeric = true, divider = order.createdAt > 0L)
                        if (order.createdAt > 0L) InfoRow("Ordered", formatOrderDate(order.createdAt), divider = false)
                    }

                    CtiCard(Modifier.fillMaxWidth().enterAnimation(1)) {
                        Text("Progress", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(14.dp))
                        StageTimeline(order)
                    }

                    CtiButton(
                        text = "Message $other",
                        onClick = onChat,
                        style = CtiButtonStyle.Secondary,
                        icon = Icons.AutoMirrored.Filled.Chat,
                        height = 50.dp,
                        modifier = Modifier.fillMaxWidth().enterAnimation(2)
                    )
                    Spacer(Modifier.height(4.dp))
                }

                if (supplier) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(com.example.cti_cart.ui.designsystem.GlassTokens.SheetFill)
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        if (actionError != null) {
                            Text(actionError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                        }
                        if (next != null) {
                            CtiButton(
                                text = "Mark as $next",
                                onClick = { confirm = true },
                                loading = advancing,
                                icon = Icons.Filled.Check,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                "This order has been delivered.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.status.accepted.content,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                if (confirm && next != null) {
                    GlassAlertDialog(
                        onDismissRequest = { confirm = false },
                        title = { Text("Mark as $next?") },
                        text = { Text("${order.buyerName.ifBlank { "The buyer" }} will see this update. You can't go back to an earlier stage.") },
                        confirmButton = {
                            TextButton(onClick = { confirm = false; onAdvance() }) { Text("Confirm", color = c.accentOnSurface) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirm = false }) { Text("Cancel", color = c.inkDim) }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Vertical stage timeline. On first open the rows reveal in sequence, the connector line draws down
 * to the current stage and each completed dot fills as the line reaches it; the current stage then
 * pulses gently. When the order advances, the line draws on to the new stage. All animated values
 * are read in the draw/graphics-layer phase, so nothing recomposes per frame.
 */
@Composable
private fun StageTimeline(order: Order) {
    val c = CtiTheme.colors
    val reduced = com.example.cti_cart.ui.theme.LocalReducedMotion.current
    val count = OrderStage.all.size
    val reached = OrderStage.all.indexOf(order.stage).coerceAtLeast(0)
    val delivered = order.stage == OrderStage.DELIVERED

    // reveal: 0..count, row i is visible when reveal >= i + 1.  line: 0..reached, how far the connector has been drawn.
    val reveal = remember { androidx.compose.animation.core.Animatable(if (reduced) count.toFloat() else 0f) }
    val line = remember { androidx.compose.animation.core.Animatable(if (reduced) reached.toFloat() else 0f) }
    var firstRun by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (!reduced) reveal.animateTo(
            count.toFloat(),
            androidx.compose.animation.core.tween(count * 140, easing = androidx.compose.animation.core.LinearEasing)
        )
    }
    LaunchedEffect(reached) {
        if (reduced) { line.snapTo(reached.toFloat()); return@LaunchedEffect }
        if (firstRun) { kotlinx.coroutines.delay(260); firstRun = false }
        val steps = kotlin.math.abs(reached - line.value).coerceAtLeast(0.5f)
        line.animateTo(
            reached.toFloat(),
            androidx.compose.animation.core.tween((steps * 420).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing)
        )
    }
    val pulse = if (reduced) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "stagePulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "stagePulseValue"
    )

    Column {
        OrderStage.all.forEachIndexed { i, stage ->
            val done = i < reached || delivered && i == reached
            val current = i == reached && !done
            val at = order.enteredAt(stage) ?: if (stage == OrderStage.CONFIRMED && order.createdAt > 0L) order.createdAt else null
            val last = i == OrderStage.all.lastIndex
            // 0..1: has the connector arrived at this dot yet (dot fills during the last 30% of the approach)
            val arrival: () -> Float = {
                if (i == 0) 1f else ((line.value - (i - 1)) - 0.7f).div(0.3f).coerceIn(0f, 1f)
            }
            val rowVisible: () -> Float = { (reveal.value - i).coerceIn(0f, 1f) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(if (last) 44.dp else 62.dp)
                    .graphicsLayer {
                        val p = rowVisible()
                        alpha = p
                        translationY = (1f - p) * 14.dp.toPx()
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(28.dp)) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                // gentle breathing on the current stage once the line has arrived
                                if (current && pulse != null) {
                                    val s = 1f + 0.12f * pulse.value * arrival()
                                    scaleX = s; scaleY = s
                                }
                            }
                            .clip(CircleShape)
                            .drawBehind {
                                val a = arrival()
                                if (done) drawCircle(c.accent.copy(alpha = a))
                                else if (current) drawCircle(c.surfaceTint)
                                else drawCircle(c.surface)
                            }
                            .drawBehind {
                                val a = arrival()
                                val ring = when {
                                    done -> androidx.compose.ui.graphics.lerp(c.hairline, c.accent, a)
                                    current -> c.accent.copy(alpha = 0.35f + 0.65f * a)
                                    else -> c.hairline
                                }
                                drawCircle(ring, radius = size.minDimension / 2f - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            done -> Icon(
                                Icons.Filled.Check, null, tint = c.onAccent,
                                modifier = Modifier.size(16.dp).graphicsLayer {
                                    val a = arrival()
                                    alpha = a
                                    scaleX = 0.4f + 0.6f * a; scaleY = 0.4f + 0.6f * a
                                }
                            )
                            current -> Box(
                                Modifier
                                    .size(10.dp)
                                    .graphicsLayer {
                                        val a = arrival()
                                        alpha = a
                                        scaleX = a; scaleY = a
                                    }
                                    .clip(CircleShape)
                                    .background(c.accent)
                            )
                        }
                        // soft halo ring that expands from the current stage
                        if (current && pulse != null) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .graphicsLayer {
                                        val p = pulse.value
                                        val s = 1f + 0.55f * p
                                        scaleX = s; scaleY = s
                                        alpha = (1f - p) * 0.45f * arrival()
                                    }
                                    .border(2.dp, c.accent, CircleShape)
                            )
                        }
                    }
                    if (!last) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .weight(1f)
                                .drawBehind {
                                    drawRect(c.hairline)
                                    val p = (line.value - i).coerceIn(0f, 1f)
                                    if (p > 0f) drawRect(c.accent, size = androidx.compose.ui.geometry.Size(size.width, size.height * p))
                                }
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        stage,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (done || current) c.ink else c.inkMute
                    )
                    Text(
                        when {
                            at != null && (done || current) -> formatOrderDate(at)
                            current -> "In progress"
                            else -> "Pending"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (current) c.accentOnSurface else c.inkMute
                    )
                }
            }
        }
    }
}

package com.example.cti_cart.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.OrderRepository
import com.example.cti_cart.data.model.Quote
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.InfoRow
import com.example.cti_cart.ui.designsystem.QuoteJourney
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.StatusChip
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.SuccessMoment
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

@Composable
fun QuotesForRFQScreen(
    navController: NavController,
    rfqId: String
) {
    RoleTheme(supplier = false) { QuotesForRFQContent(navController, rfqId) }
}

@Composable
private fun QuotesForRFQContent(
    navController: NavController,
    rfqId: String
) {
    var quotes by remember { mutableStateOf<List<Quote>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    val c = CtiTheme.colors
    var showSuccess by remember { mutableStateOf(false) }

    fun loadQuotes() {
        isLoading = true
        errorMessage = ""
        FirebaseRepository.getQuotesForRFQ(
            rfqId = rfqId,
            onResult = {
                quotes = it
                isLoading = false
            },
            onFailure = {
                errorMessage = it.message ?: "Unable to load quotes."
                isLoading = false
            }
        )
    }

    LaunchedEffect(rfqId) {
        loadQuotes()
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        CtiTopBar(
            title = "Quotes",
            subtitle = quotes.firstOrNull()?.partName?.takeIf { it.isNotBlank() } ?: "RFQ: $rfqId",
            onBack = { navController.popBackStack() }
        )

        when {
            isLoading && quotes.isEmpty() -> SkeletonList(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            errorMessage.isNotEmpty() -> EmptyState(
                title = "Couldn't load quotes",
                message = errorMessage,
                actionText = "Try again",
                onAction = { loadQuotes() }
            )
            quotes.isEmpty() -> EmptyState(
                title = "No quotes received yet.",
                message = "Machine shops near you will send prices here. We'll list them as they arrive."
            )
            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                itemsIndexed(quotes, key = { _, it -> it.id }) { index, quote ->
                    QuoteCard(
                        quote = quote,
                        modifier = Modifier.revealOnce(seen, quote.id, index),
                        onAccepted = { showSuccess = true },
                        onStatusChanged = { loadQuotes() }
                    )
                }
            }
            }
        }
    }
    SuccessMoment(
        visible = showSuccess,
        title = "Quote accepted",
        onFinished = { showSuccess = false }
    )
    }
}

@Composable
private fun QuoteCard(
    quote: Quote,
    modifier: Modifier = Modifier,
    onAccepted: () -> Unit = {},
    onStatusChanged: () -> Unit
) {
    var isUpdating by remember(quote.id, quote.status) { mutableStateOf(false) }
    var actionError by remember(quote.id) { mutableStateOf("") }
    val c = CtiTheme.colors

    fun update(status: String, fallbackError: String) {
        isUpdating = true
        actionError = ""
        val onSuccess = {
            isUpdating = false
            if (status == "Accepted") onAccepted()
            onStatusChanged()
        }
        val onFailure = { e: Exception ->
            isUpdating = false
            actionError = e.message ?: fallbackError
        }
        if (status == "Accepted") {
            // Accepting also creates the order (idempotent per quote).
            OrderRepository.acceptQuote(quote, onSuccess, onFailure)
        } else {
            FirebaseRepository.updateQuoteStatus(
                quoteId = quote.id,
                status = status,
                onSuccess = onSuccess,
                onFailure = onFailure
            )
        }
    }

    CtiCard(modifier = modifier.fillMaxWidth().animateContentSize()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    quote.supplierName.ifBlank { "Supplier" },
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Part: ${quote.partName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMute
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusChip(quote.status)
        }

        Spacer(modifier = Modifier.height(16.dp))
        QuoteJourney(quote.status)
        Spacer(modifier = Modifier.height(16.dp))

        QuoteTotalBlock(total = quote.totalAmount, quantity = quote.quantity, unitPrice = quote.unitPrice)

        Spacer(modifier = Modifier.height(4.dp))
        InfoRow("Quantity", "${formatQty(quote.quantity)} pcs", numeric = true)
        InfoRow("Delivery", quote.deliveryTime)
        InfoRow("Validity", quote.validity)
        InfoRow("Payment", quote.paymentTerms, divider = quote.remarks.isNotBlank())
        if (quote.remarks.isNotBlank()) {
            InfoRow("Remarks", quote.remarks, divider = false)
        }

        if (actionError.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(actionError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (quote.status == "Pending" || quote.status == "Negotiation") {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CtiButton(
                    text = "Accept",
                    icon = if (quote.status == "Pending") null else Icons.Filled.Check,
                    loading = isUpdating,
                    height = 50.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { update("Accepted", "Unable to accept quote.") }
                )

                if (quote.status == "Pending") {
                    CtiButton(
                        text = "Negotiate",
                        style = CtiButtonStyle.Secondary,
                        enabled = !isUpdating,
                        height = 50.dp,
                        modifier = Modifier.weight(1f),
                        onClick = { update("Negotiation", "Unable to start negotiation.") }
                    )
                }

                CtiIconButton(
                    Icons.Filled.Close, "Reject quote",
                    tint = c.status.rejected.content,
                    container = c.status.rejected.container,
                    size = 50.dp,
                    enabled = !isUpdating,
                    onClick = { update("Rejected", "Unable to reject quote.") }
                )
            }
        }
    }
}

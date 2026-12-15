package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.model.Quote
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiFilterChip
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.InfoRow
import com.example.cti_cart.ui.designsystem.QuoteJourney
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.StatusChip
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.google.firebase.firestore.ListenerRegistration

@Composable
fun MyQuotesScreen(navController: NavController) {
    RoleTheme(supplier = true) { MyQuotesContent(navController) }
}

@Composable
private fun MyQuotesContent(navController: NavController) {
    var quotes by remember { mutableStateOf<List<Quote>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("All") }
    val c = CtiTheme.colors

    DisposableEffect(Unit) {
        var listener: ListenerRegistration? = null
        listener = FirebaseRepository.listenToMyQuotes(
            onResult = {
                quotes = it
                isLoading = false
                errorMessage = null
            },
            onFailure = {
                isLoading = false
                errorMessage = it.message ?: "Unable to load submitted quotes."
            }
        )

        onDispose {
            listener?.remove()
        }
    }

    val shown = if (filter == "All") quotes else quotes.filter { it.status.equals(filter, ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        CtiTopBar(
            title = "My Quotes",
            subtitle = if (isLoading) null else "${quotes.size} sent",
            onBack = { navController.popBackStack() }
        )

        if (quotes.isNotEmpty()) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Pending", "Negotiation", "Accepted").forEach { f ->
                    CtiFilterChip(f, filter == f, { filter = f })
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        when {
            isLoading -> SkeletonList(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            quotes.isEmpty() -> EmptyState(
                title = "No submitted quotes yet",
                message = "Open Buyer RFQs and send a price on a job near you.",
                actionText = "Browse RFQs",
                onAction = { navController.navigate("buyer_rfqs") }
            )
            shown.isEmpty() -> EmptyState(
                title = "No $filter quotes",
                message = "Quotes with this status will show up here."
            )
            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.navigationBarsPadding()
            ) {
                itemsIndexed(shown, key = { _, it -> it.id }) { index, quote ->
                    MyQuoteCard(quote, Modifier.revealOnce(seen, quote.id, index))
                }
            }
            }
        }
    }
}

@Composable
private fun MyQuoteCard(quote: Quote, modifier: Modifier = Modifier) {
    val c = CtiTheme.colors
    CtiCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = quote.partName.ifBlank { "Untitled part" },
                style = MaterialTheme.typography.titleMedium,
                color = c.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            StatusChip(quote.status)
        }

        Spacer(modifier = Modifier.height(16.dp))
        QuoteJourney(quote.status)
        Spacer(modifier = Modifier.height(16.dp))

        QuoteTotalBlock(total = quote.totalAmount, quantity = quote.quantity, unitPrice = quote.unitPrice)
        Spacer(modifier = Modifier.height(4.dp))
        InfoRow("Delivery", quote.deliveryTime)
        InfoRow("Validity", quote.validity)
        InfoRow("Payment", quote.paymentTerms, divider = false)
    }
}

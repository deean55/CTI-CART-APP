package com.example.cti_cart.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.model.RFQ
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White

@Composable
fun MyRFQsScreen(navController: NavController) {
    RoleTheme(supplier = false) { MyRFQsContent(navController) }
}

@Composable
private fun MyRFQsContent(navController: NavController) {

    var rfqList by remember { mutableStateOf<List<RFQ>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val c = CtiTheme.colors

    // Fetch RFQs
    LaunchedEffect(Unit) {
        FirebaseRepository.getMyRFQs {
            rfqList = it
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
    ) {

        CtiTopBar(
            title = "My RFQs",
            subtitle = if (isLoading) null else "${rfqList.size} posted",
            onBack = { navController.popBackStack() },
            actions = {
                CtiIconButton(
                    Icons.Filled.Add, "Post new job",
                    onClick = { navController.navigate("post_job") },
                    tint = c.onAccent,
                    container = c.accent
                )
            }
        )

        when {
            isLoading -> {
                SkeletonList(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }

            rfqList.isEmpty() -> {
                EmptyState(
                    title = "No RFQs yet",
                    message = "Post a drawing to start getting quotes from machine shops.",
                    art = LineArts.drawing,
                    actionText = "Post new job",
                    onAction = { navController.navigate("post_job") }
                )
            }

            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    itemsIndexed(rfqList) { index, rfq ->
                        RFQCard(
                            rfq = rfq,
                            navController = navController,
                            modifier = Modifier.revealOnce(seen, rfq.id.ifBlank { index.toString() }, index),
                            onDelete = {
                                FirebaseRepository.getMyRFQs {
                                    rfqList = it
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// -------------------- RFQ CARD --------------------

@Composable
fun RFQCard(
    rfq: RFQ,
    navController: NavController,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit
) {
    val c = CtiTheme.colors
    val viewDrawing: (() -> Unit)? = if (rfq.fileUrl.isNotEmpty()) {
        {
            val encodedUrl = Uri.encode(rfq.fileUrl)
            navController.navigate("viewer/$encodedUrl")
        }
    } else null

    CtiCard(modifier = modifier.fillMaxWidth()) {

        Row {
            RfqThumb(hasDrawing = rfq.fileUrl.isNotEmpty(), onClick = viewDrawing)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = rfq.partName.ifBlank { "Untitled part" },
                        style = MaterialTheme.typography.titleMedium,
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RFQStatusBadge(rfq.status)
                }
                Spacer(modifier = Modifier.height(8.dp))
                RfqMetaChips(rfq)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        RfqDueRow(
            requiredBy = rfq.requiredBy,
            trailing = if (rfq.fileUrl.isEmpty()) "No drawing" else null
        )

        if (rfq.interestedSuppliers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "${rfq.interestedSuppliers.size} shop(s) interested",
                style = MaterialTheme.typography.labelMedium,
                color = c.status.accepted.content
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // View Quotes
            CtiButton(
                text = "View quotes",
                icon = Icons.Filled.RequestQuote,
                height = 44.dp,
                modifier = Modifier.weight(1f),
                onClick = {
                    navController.navigate("rfq_quotes/${Uri.encode(rfq.id)}")
                }
            )

            // View Drawing (in-app)
            if (viewDrawing != null) {
                CtiIconButton(
                    Icons.Filled.Visibility, "View drawing",
                    onClick = viewDrawing,
                    tint = c.accentOnSurface,
                    size = 44.dp
                )
            }

            // Delete
            CtiIconButton(
                Icons.Filled.DeleteOutline, "Delete RFQ",
                tint = c.status.rejected.content,
                container = c.status.rejected.container,
                size = 44.dp,
                onClick = {
                    FirebaseRepository.firestore
                        .collection("rfqs")
                        .document(rfq.id)
                        .delete()
                        .addOnSuccessListener {
                            onDelete()
                        }
                }
            )
        }
    }
}

// -------------------- DATE FORMAT --------------------

fun formatDate(date: String): String {
    return try {
        val parts = date.split("/")
        "${parts[0]} ${getMonth(parts[1].toInt())}, ${parts[2]}"
    } catch (e: Exception) {
        date
    }
}

fun getMonth(month: Int): String {
    return listOf(
        "Jan","Feb","Mar","Apr","May","Jun",
        "Jul","Aug","Sep","Oct","Nov","Dec"
    )[month - 1]
}

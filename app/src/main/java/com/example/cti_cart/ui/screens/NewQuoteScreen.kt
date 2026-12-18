package com.example.cti_cart.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.model.RFQ
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiTextField
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.InfoRow
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

@Composable
fun NewQuoteScreen(
    navController: NavController,
    rfqId: String
) {
    RoleTheme(supplier = true) { NewQuoteContent(navController, rfqId) }
}

@Composable
private fun NewQuoteContent(
    navController: NavController,
    rfqId: String
) {
    var rfq by remember { mutableStateOf<RFQ?>(null) }
    var supplierName by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var quantity by remember { mutableStateOf("") }
    var unitPrice by remember { mutableStateOf("") }
    val sendShake = com.example.cti_cart.ui.designsystem.rememberShakeState()
    var flashQty by remember { mutableIntStateOf(0) }
    var flashPrice by remember { mutableIntStateOf(0) }
    var deliveryTime by remember { mutableStateOf("") }
    var validity by remember { mutableStateOf("") }
    var paymentTerms by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }

    LaunchedEffect(rfqId) {
        val supplierId = FirebaseRepository.auth.currentUser?.uid

        if (supplierId == null) {
            errorMessage = "Please log in again."
            isLoading = false
            return@LaunchedEffect
        }

        FirebaseRepository.firestore
            .collection("rfqs")
            .document(rfqId)
            .get()
            .addOnSuccessListener { document ->
                val loadedRfq = document.toObject(RFQ::class.java)?.copy(id = document.id)

                if (loadedRfq == null) {
                    errorMessage = "RFQ not found."
                } else {
                    rfq = loadedRfq
                    quantity = loadedRfq.quantity
                }

                FirebaseRepository.firestore
                    .collection("users")
                    .document(supplierId)
                    .get()
                    .addOnSuccessListener { userDoc ->
                        supplierName = userDoc.getString("name")
                            ?: userDoc.getString("companyName")
                                    ?: ""
                        isLoading = false
                    }
                    .addOnFailureListener {
                        isLoading = false
                    }
            }
            .addOnFailureListener {
                errorMessage = it.message ?: "Unable to load RFQ."
                isLoading = false
            }
    }

    val totalAmount = (quantity.toDoubleOrNull() ?: 0.0) *
            (unitPrice.toDoubleOrNull() ?: 0.0)

    val c = CtiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .imePadding()
            .navigationBarsPadding()
    ) {
        CtiTopBar(
            title = "New quote",
            subtitle = rfq?.partName,
            onBack = { navController.popBackStack() }
        )

        if (isLoading) {
            SkeletonList(count = 2, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            rfq?.let { currentRfq ->
                // RFQ summary
                CtiCard(Modifier.fillMaxWidth().enterAnimation(0)) {
                    Text("Quote for RFQ", style = MaterialTheme.typography.labelMedium, color = c.inkMute)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        RfqThumb(hasDrawing = currentRfq.fileUrl.isNotEmpty(), onClick = null)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentRfq.partName.ifBlank { "Untitled part" }, style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Spacer(modifier = Modifier.height(8.dp))
                            RfqMetaChips(currentRfq)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    RfqDueRow(requiredBy = currentRfq.requiredBy)
                    if (supplierName.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        InfoRow("Supplier", supplierName, divider = false)
                    }
                }

                // Price
                CtiCard(Modifier.fillMaxWidth().enterAnimation(1), contentPadding = 18.dp) {
                    Text("Your price", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CtiTextField(
                            value = quantity,
                            onValueChange = { quantity = it },
                            label = "Quantity",
                            suffix = "pcs",
                            modifier = Modifier.weight(1f),
                            flashKey = flashQty,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        CtiTextField(
                            value = unitPrice,
                            onValueChange = { unitPrice = it },
                            label = "Unit price",
                            suffix = "₹/pc",
                            modifier = Modifier.weight(1f),
                            flashKey = flashPrice,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    QuoteTotalBlock(
                        total = totalAmount,
                        quantity = quantity.toDoubleOrNull() ?: 0.0,
                        unitPrice = unitPrice.toDoubleOrNull() ?: 0.0
                    )
                }

                // Terms
                CtiCard(Modifier.fillMaxWidth().enterAnimation(2), contentPadding = 18.dp) {
                    Text("Terms", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Spacer(modifier = Modifier.height(14.dp))
                    CtiTextField(
                        value = deliveryTime,
                        onValueChange = { deliveryTime = it },
                        label = "Delivery time",
                        placeholder = "e.g. 15 days",
                        leadingIcon = Icons.Filled.LocalShipping,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CtiTextField(
                        value = validity,
                        onValueChange = { validity = it },
                        label = "Quote validity",
                        placeholder = "e.g. 30 days",
                        leadingIcon = Icons.Filled.Schedule,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CtiTextField(
                        value = paymentTerms,
                        onValueChange = { paymentTerms = it },
                        label = "Payment terms",
                        placeholder = "e.g. 50% advance, balance before dispatch",
                        leadingIcon = Icons.Filled.Payments,
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CtiTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = "Remarks / notes",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            }
        }

        rfq?.let { currentRfq ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CtiButton(
                    text = "Cancel",
                    style = CtiButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                    enabled = !isSaving,
                    onClick = { navController.popBackStack() }
                )

                CtiButton(
                    text = "Send quote",
                    icon = Icons.AutoMirrored.Filled.Send,
                    loading = isSaving,
                    modifier = Modifier.weight(1.4f),
                    enabled = !isSaving,
                    shake = sendShake,
                    dimmed = !(quantity.toDoubleOrNull() != null &&
                            (quantity.toDoubleOrNull() ?: 0.0) > 0 &&
                            unitPrice.toDoubleOrNull() != null &&
                            (unitPrice.toDoubleOrNull() ?: 0.0) >= 0),
                    onClick = {
                        // Same rules as before (quantity > 0, price >= 0); now the tap gives feedback instead of being dead.
                        val qtyOk = quantity.toDoubleOrNull() != null && (quantity.toDoubleOrNull() ?: 0.0) > 0
                        val priceOk = unitPrice.toDoubleOrNull() != null && (unitPrice.toDoubleOrNull() ?: 0.0) >= 0
                        if (!qtyOk || !priceOk) {
                            sendShake.shake()
                            if (!qtyOk) flashQty++ else flashPrice++
                            return@CtiButton
                        }
                        val supplierId =
                            FirebaseRepository.auth.currentUser?.uid ?: return@CtiButton

                        isSaving = true
                        errorMessage = ""

                        val quoteData = hashMapOf<String, Any>(
                            "rfqId" to currentRfq.id,
                            "buyerId" to currentRfq.userId,
                            "supplierId" to supplierId,
                            "supplierName" to supplierName,
                            "partName" to currentRfq.partName,
                            "quantity" to (quantity.toDoubleOrNull() ?: 0.0),
                            "unitPrice" to (unitPrice.toDoubleOrNull() ?: 0.0),
                            "totalAmount" to totalAmount,
                            "deliveryTime" to deliveryTime.trim(),
                            "validity" to validity.trim(),
                            "paymentTerms" to paymentTerms.trim(),
                            "remarks" to remarks.trim(),
                            "status" to "Pending",
                            "createdAt" to System.currentTimeMillis()
                        )

                        FirebaseRepository.saveQuote(
                            quoteData = quoteData,
                            onSuccess = {
                                isSaving = false
                                navController.popBackStack()
                            },
                            onFailure = {
                                isSaving = false
                                errorMessage =
                                    it.message ?: "Unable to send quote."
                            }
                        )
                    }
                )
            }
        }
    }
}

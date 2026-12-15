package com.example.cti_cart.ui.screens

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.CtiFilterChip
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.StatusChip
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import java.util.Locale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.ChatRepository
import com.google.firebase.firestore.SetOptions
import com.example.cti_cart.data.model.RFQ
import com.example.cti_cart.data.model.Quote
import com.google.firebase.firestore.FieldValue



private const val RFQ_RADIUS_KM = 10.0

data class RFQWithDistance(
    val rfq: RFQ,
    val distanceKm: Double
)
@Composable
fun BuyerRFQsScreen(navController: NavController) {
    RoleTheme(supplier = true) { BuyerRFQsContent(navController) }
}

@Composable
private fun BuyerRFQsContent(navController: NavController) {

    var rfqList by remember {
        mutableStateOf<List<RFQWithDistance>>(emptyList())
    }
    var isLoading by remember { mutableStateOf(true) }

    var selectedFilter by remember {
        mutableStateOf("ALL")
    }

    var submittedQuotes by remember {
        mutableStateOf<Map<String, Quote>>(emptyMap())
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    fun loadSubmittedQuotes() {
        val supplierId = FirebaseRepository.auth.currentUser?.uid ?: return

        FirebaseRepository.firestore
            .collection("quotes")
            .whereEqualTo("supplierId", supplierId)
            .get()
            .addOnSuccessListener { result ->
                submittedQuotes = result.documents.mapNotNull { document ->
                    document.toObject(Quote::class.java)?.copy(id = document.id)
                }.associateBy { it.rfqId }
            }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                loadSubmittedQuotes()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        loadSubmittedQuotes()

        val supplierId =
            FirebaseRepository.auth.currentUser?.uid

        if (supplierId == null) {
            isLoading = false
            return@LaunchedEffect
        }

        FirebaseRepository.firestore
            .collection("users")
            .document(supplierId)
            .get()
            .addOnSuccessListener { supplierDoc ->

                val supplierLat =
                    supplierDoc.getDouble("latitude") ?: 0.0

                val supplierLng =
                    supplierDoc.getDouble("longitude") ?: 0.0

                FirebaseRepository.getAllRFQs { allRfqs ->

                    val nearbyRfqs =
                        mutableListOf<RFQWithDistance>()

                    if (allRfqs.isEmpty()) {
                        rfqList = emptyList()
                        isLoading = false
                        return@getAllRFQs
                    }

                    allRfqs.forEach { rfq ->

                        val results = FloatArray(1)

                        android.location.Location.distanceBetween(
                            supplierLat,
                            supplierLng,
                            rfq.latitude,
                            rfq.longitude,
                            results
                        )

                        val distanceKm =
                            results[0] / 1000.0

                        Log.d(
                            "RFQ_DISTANCE",
                            "RFQ=${rfq.partName} Distance=$distanceKm km"
                        )

                        // Load all RFQ's

                        nearbyRfqs.add(
                            RFQWithDistance(
                                rfq = rfq,
                                distanceKm = distanceKm
                            )
                        )

                        Log.d(
                            "RFQ_DISTANCE",
                            "Showing RFQ ${rfq.partName}"
                        )

                    }

                    Log.d(
                        "RFQ_DISTANCE",
                        "Nearby RFQs Count = ${nearbyRfqs.size}"
                    )

                    rfqList = nearbyRfqs
                    isLoading = false
                }
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

//RFQ filter

    val filteredRfqs = when (selectedFilter) {

        "10KM" -> rfqList.filter { it.distanceKm <= 10 }
        "20KM" -> rfqList.filter {  it.distanceKm > 10 && it.distanceKm <= 20 }
        "20PLUS" -> rfqList.filter { it.distanceKm > 20 }
        else -> rfqList
    }.sortedBy { it.distanceKm }



    val c = CtiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
    ) {

        CtiTopBar(
            title = "Buyer RFQs",
            subtitle = if (isLoading) "Finding jobs near you" else "${filteredRfqs.size} jobs · nearest first",
            onBack = { navController.popBackStack() }
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            val filters = listOf(
                "ALL" to "All RFQs",
                "10KM" to "≤ 10 km",
                "20KM" to "10–20 km",
                "20PLUS" to "> 20 km"
            )
            items(filters) { (key, label) ->
                CtiFilterChip(
                    label = label,
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {

            isLoading -> {
                SkeletonList(modifier = Modifier.padding(horizontal = 20.dp))
            }

            rfqList.isEmpty() -> {
                EmptyState(
                    title = "No RFQs available",
                    message = "New jobs from buyers will show up here."
                )
            }

            filteredRfqs.isEmpty() -> {
                EmptyState(
                    title = "Nothing in this range",
                    message = "Try a wider distance filter."
                )
            }

            else -> {

                val seen = rememberRevealSet()
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
                    modifier = Modifier.navigationBarsPadding()
                ) {

                    itemsIndexed(filteredRfqs, key = { _, it -> it.rfq.id.ifBlank { it.hashCode().toString() } }) { index, item ->

                        val rfq = item.rfq
                        val submittedQuote = submittedQuotes[rfq.id]

                        val currentSupplierId =
                            FirebaseRepository.auth.currentUser?.uid ?: ""

                        val isInterested =
                            rfq.interestedSuppliers.contains(currentSupplierId)

                        CtiCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .revealOnce(seen, rfq.id.ifBlank { index.toString() }, index)
                        ) {

                            Row {
                                RfqThumb(
                                    hasDrawing = rfq.fileUrl.isNotEmpty(),
                                    onClick = if (rfq.fileUrl.isNotEmpty()) {
                                        {
                                            val encodedUrl =
                                                Uri.encode(rfq.fileUrl)

                                            navController.navigate(
                                                "viewer/$encodedUrl"
                                            )
                                        }
                                    } else null
                                )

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
                                        if (submittedQuote != null) {
                                            StatusChip(submittedQuote.status)
                                        } else {
                                            RFQStatusBadge(rfq.status)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    RfqMetaChips(rfq)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            RfqDueRow(
                                requiredBy = rfq.requiredBy,
                                trailing = String.format(Locale.getDefault(), "%.1f km", item.distanceKm)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                // INTERESTED
                                CtiButton(
                                    text = if (isInterested) "Interested ✓" else "Interested",
                                    style = CtiButtonStyle.Tonal,
                                    height = 44.dp,
                                    modifier = Modifier.weight(1f),
                                    enabled = !isInterested,
                                    onClick = {

                                        val supplierId =
                                            FirebaseRepository.auth.currentUser?.uid ?: ""

                                        val buyerId = rfq.userId

                                        val chatId = "${rfq.id}_${supplierId}"

                                        Log.d("CHAT_DEBUG", "RFQ ID = ${rfq.id}")
                                        Log.d("CHAT_DEBUG", "Buyer ID = $buyerId")
                                        Log.d("CHAT_DEBUG", "Supplier ID = $supplierId")
                                        Log.d("CHAT_DEBUG", "Chat ID = $chatId")

                                        FirebaseRepository.firestore
                                            .collection("rfqs")
                                            .document(rfq.id)
                                            .update(
                                                "interestedSuppliers",
                                                FieldValue.arrayUnion(currentSupplierId)
                                            )
                                            .addOnSuccessListener {

                                                Log.d("CHAT_DEBUG", "Interested saved")

                                                FirebaseRepository.firestore
                                                    .collection("chats")
                                                    .document(chatId)
                                                    .set(
                                                        HashMap<String, Any>(
                                                            ChatRepository.chatCreateFields(rfq.id, buyerId, supplierId, rfq.partName)
                                                        ).apply { put("createdAt", System.currentTimeMillis()) },
                                                        SetOptions.merge()
                                                    )
                                                    .addOnSuccessListener {
                                                        ChatRepository.saveMyNameOnChat(chatId, "supplier")

                                                        Log.d("CHAT_DEBUG", "Chat created successfully")

                                                        navController.navigate("buyer_rfqs") {
                                                            popUpTo("buyer_rfqs") {
                                                                inclusive = true
                                                            }
                                                        }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        Log.e(
                                                            "CHAT_DEBUG",
                                                            "Chat create failed",
                                                            e
                                                        )
                                                    }
                                            }
                                            .addOnFailureListener { e ->
                                                Log.e(
                                                    "CHAT_DEBUG",
                                                    "Interested save failed",
                                                    e
                                                )
                                            }
                                    }
                                )

                                // CHAT BUYER
                                CtiIconButton(
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Chat",
                                    enabled = isInterested,
                                    tint = c.accentOnSurface,
                                    size = 44.dp,
                                    onClick = {
                                        val supplierId =
                                            FirebaseRepository.auth.currentUser?.uid ?: ""

                                        val chatId = "${rfq.id}_${supplierId}"

                                        navController.navigate(
                                            "chat/$chatId"
                                        )
                                    }
                                )

                                // SEND / VIEW QUOTE
                                CtiButton(
                                    text = if (submittedQuote != null) "View quote" else "Quote",
                                    style = if (submittedQuote != null) CtiButtonStyle.Secondary else CtiButtonStyle.Primary,
                                    height = 44.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (submittedQuote != null) {
                                            navController.navigate("my_quotes")
                                        } else {
                                            navController.navigate("new_quote/${rfq.id}")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

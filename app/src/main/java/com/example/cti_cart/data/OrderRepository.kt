package com.example.cti_cart.data

import android.util.Log
import com.example.cti_cart.model.Order
import com.example.cti_cart.model.OrderStage
import com.example.cti_cart.model.StageEntry
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.example.cti_cart.data.model.Quote

/**
 * orders/{quoteId}: one order per accepted quote (the document id IS the quote id, so creating
 * it twice is harmless).
 * Fields: quoteId, rfqId, buyerId, supplierId, buyerName, supplierName, partName, quantity,
 * totalAmount, deliveryTime, stage, stageHistory[{stage, timestamp}], createdAt, updatedAt.
 */
object OrderRepository {

    private val db get() = FirebaseRepository.firestore
    private val uid get() = FirebaseRepository.auth.currentUser?.uid

    @Suppress("UNCHECKED_CAST")
    fun orderFrom(doc: DocumentSnapshot): Order? {
        if (!doc.exists()) return null
        val history = (doc.get("stageHistory") as? List<Map<String, Any?>>)?.map {
            StageEntry(it["stage"] as? String ?: "", (it["timestamp"] as? Number)?.toLong() ?: 0L)
        } ?: emptyList()
        return Order(
            id = doc.id,
            quoteId = doc.getString("quoteId") ?: doc.id,
            rfqId = doc.getString("rfqId") ?: "",
            buyerId = doc.getString("buyerId") ?: "",
            supplierId = doc.getString("supplierId") ?: "",
            buyerName = doc.getString("buyerName") ?: "",
            supplierName = doc.getString("supplierName") ?: "",
            partName = doc.getString("partName") ?: "",
            quantity = (doc.get("quantity") as? Number)?.toDouble() ?: 0.0,
            totalAmount = (doc.get("totalAmount") as? Number)?.toDouble() ?: 0.0,
            deliveryTime = doc.getString("deliveryTime") ?: "",
            stage = doc.getString("stage") ?: OrderStage.CONFIRMED,
            stageHistory = history,
            createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
        )
    }

    /** Create orders/{quote.id} unless it already exists (transaction, so it is idempotent). */
    fun createOrderForQuote(quote: Quote, buyerName: String, onDone: (Boolean) -> Unit = {}) {
        val ref = db.collection("orders").document(quote.id)
        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            if (tx.get(ref).exists()) {
                false
            } else {
                tx.set(
                    ref,
                    hashMapOf(
                        "quoteId" to quote.id,
                        "rfqId" to quote.rfqId,
                        "buyerId" to quote.buyerId,
                        "supplierId" to quote.supplierId,
                        "buyerName" to buyerName,
                        "supplierName" to quote.supplierName,
                        "partName" to quote.partName,
                        "quantity" to quote.quantity,
                        "totalAmount" to quote.totalAmount,
                        "deliveryTime" to quote.deliveryTime,
                        "stage" to OrderStage.CONFIRMED,
                        "stageHistory" to listOf(mapOf("stage" to OrderStage.CONFIRMED, "timestamp" to now)),
                        "createdAt" to now
                    )
                )
                true
            }
        }
            .addOnSuccessListener { onDone(it) }
            .addOnFailureListener {
                Log.w("OrderRepository", "createOrderForQuote failed", it)
                onDone(false)
            }
    }

    /**
     * Accept a quote: set its status to Accepted (existing behaviour) and then create the order.
     * A failed order write does not fail the accept; the buyer's Orders screen retries it
     * ([backfillAcceptedQuotes]).
     */
    fun acceptQuote(quote: Quote, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        FirebaseRepository.updateQuoteStatus(
            quoteId = quote.id,
            status = "Accepted",
            onSuccess = {
                ChatRepository.loadMyName { name ->
                    createOrderForQuote(quote.copy(buyerId = quote.buyerId.ifBlank { uid ?: "" }), name) { onSuccess() }
                }
            },
            onFailure = onFailure
        )
    }

    /** Orders of the signed-in user, newest first. [asSupplier] picks supplierId / buyerId. */
    fun listMyOrders(asSupplier: Boolean, onResult: (List<Order>) -> Unit, onFailure: (Exception) -> Unit) {
        val me = uid
        if (me == null) { onFailure(Exception("User not logged in")); return }
        db.collection("orders").whereEqualTo(if (asSupplier) "supplierId" else "buyerId", me).get()
            .addOnSuccessListener { snap ->
                onResult(snap.documents.mapNotNull { orderFrom(it) }.sortedByDescending { it.createdAt })
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    fun getOrder(orderId: String, onResult: (Order?) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("orders").document(orderId).get()
            .addOnSuccessListener { onResult(orderFrom(it)) }
            .addOnFailureListener { onFailure(it) }
    }

    /** Supplier moves the order to the next stage (guarded by a transaction on the current stage). */
    fun advanceStage(order: Order, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val next = OrderStage.next(order.stage)
        if (next == null) { onFailure(Exception("This order is already delivered.")); return }
        val ref = db.collection("orders").document(order.id)
        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            val current = tx.get(ref).getString("stage") ?: OrderStage.CONFIRMED
            if (current != order.stage) throw Exception("The order was already updated. Pull to refresh.")
            tx.update(
                ref,
                mapOf(
                    "stage" to next,
                    "stageHistory" to FieldValue.arrayUnion(mapOf("stage" to next, "timestamp" to now)),
                    "updatedAt" to now
                )
            )
            null
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    /**
     * Buyer-side catch-up for quotes accepted before orders existed: creates the missing
     * orders/{quoteId} documents (idempotent). Best effort; calls [onDone] with how many were created.
     */
    fun backfillAcceptedQuotes(onDone: (Int) -> Unit) {
        val me = uid
        if (me == null) { onDone(0); return }
        db.collection("quotes").whereEqualTo("buyerId", me).get()
            .addOnSuccessListener { snap ->
                val accepted = snap.documents.mapNotNull { d ->
                    d.toObject(Quote::class.java)?.copy(id = d.id)
                }.filter { it.status.equals("Accepted", true) }
                if (accepted.isEmpty()) { onDone(0); return@addOnSuccessListener }
                ChatRepository.loadMyName { name ->
                    var left = accepted.size
                    var created = 0
                    accepted.forEach { q ->
                        createOrderForQuote(q, name) { c ->
                            if (c) created++
                            if (--left == 0) onDone(created)
                        }
                    }
                }
            }
            .addOnFailureListener { onDone(0) }
    }
}

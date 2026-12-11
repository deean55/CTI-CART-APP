package com.example.cti_cart.model

object OrderStage {
    const val CONFIRMED = "Confirmed"
    const val IN_PRODUCTION = "In production"
    const val SHIPPED = "Shipped"
    const val DELIVERED = "Delivered"

    val all = listOf(CONFIRMED, IN_PRODUCTION, SHIPPED, DELIVERED)

    fun next(stage: String): String? = all.getOrNull(all.indexOf(stage) + 1)
}

data class StageEntry(val stage: String = "", val timestamp: Long = 0L)

/** orders/{quoteId} — one order per accepted quote. */
data class Order(
    val id: String = "",
    val quoteId: String = "",
    val rfqId: String = "",
    val buyerId: String = "",
    val supplierId: String = "",
    val buyerName: String = "",
    val supplierName: String = "",
    val partName: String = "",
    val quantity: Double = 0.0,
    val totalAmount: Double = 0.0,
    val deliveryTime: String = "",
    val stage: String = OrderStage.CONFIRMED,
    val stageHistory: List<StageEntry> = emptyList(),
    val createdAt: Long = 0L
) {
    /** The existing chat between this buyer and supplier for the RFQ (see BuyerRFQsScreen). */
    val chatId: String get() = "${rfqId}_$supplierId"
    val isDelivered: Boolean get() = stage == OrderStage.DELIVERED
    fun enteredAt(stage: String): Long? = stageHistory.lastOrNull { it.stage == stage }?.timestamp
}

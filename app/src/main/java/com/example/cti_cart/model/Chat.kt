package com.example.cti_cart.model

/** One row of the Messages list (built from a chats/{id} document). */
data class ChatSummary(
    val id: String = "",
    val rfqId: String = "",
    val buyerId: String = "",
    val supplierId: String = "",
    val buyerName: String = "",
    val supplierName: String = "",
    val partName: String = "",
    val lastMessage: String = "",
    /** Epoch millis of the last message; 0 when unknown (legacy chat that has no messages yet). */
    val lastMessageAt: Long = 0L,
    val lastSenderId: String = "",
    /** Epoch millis the current user last opened this chat; 0 = never recorded. */
    val myLastRead: Long = 0L,
    val createdAt: Long = 0L,
    /** True when the chat doc itself lacked lastMessageAt (older chat); unread is then unknown. */
    val legacy: Boolean = false
) {
    fun otherName(myUid: String): String =
        (if (myUid == supplierId) buyerName else supplierName)
            .ifBlank { if (myUid == supplierId) "Buyer" else "Supplier" }

    fun unread(myUid: String): Boolean =
        !legacy && lastMessageAt > 0L && lastSenderId.isNotBlank() &&
            lastSenderId != myUid && lastMessageAt > myLastRead

    val sortTime: Long get() = if (lastMessageAt > 0L) lastMessageAt else createdAt
}

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val message: String = "",
    val timestamp: Long = 0L
)

package com.example.cti_cart.model

/**
 * A supplier certificate / certification.
 * Stored in Firestore at users/{uid}/certificates/{id}.
 * File lives in Storage at companies/{uid}/certificates/{id}_*.
 */
data class Certificate(
    val id: String = "",
    val name: String = "",
    val issuer: String = "",
    /** Expiry as epoch millis (local start of the chosen day); null = no expiry. */
    val expiryMillis: Long? = null,
    val fileUrl: String = "",
    /** "pdf" or "image". */
    val fileType: String = "image",
    val createdAt: Long = 0L
) {
    val isPdf: Boolean
        get() = fileType.equals("pdf", ignoreCase = true) ||
            fileUrl.substringBefore('?').contains(".pdf", ignoreCase = true)
}

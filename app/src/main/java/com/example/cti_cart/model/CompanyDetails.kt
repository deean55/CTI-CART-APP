package com.example.cti_cart.model

/**
 * Company / workshop details of a supplier.
 * Stored in Firestore under users/{uid} as a nested "company" map
 * (companyName is also mirrored top-level for screens that read it there).
 */
data class CompanyDetails(
    val companyName: String = "",
    val location: String = "",
    val address: String = "",
    val contact: String = "",
    val photoUrl: String = "",
    val certificateUrl: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

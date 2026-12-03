
package com.example.finditcampus.data.model

data class CloudClaimRequest(
    val id: String = "",
    val claimantRejected: Boolean = false,
    val finderRejected: Boolean = false,
    // The found-item report being claimed
    val itemReportId: String = "",
    val itemName: String = "",

    // Person who found the item
    val finderId: String = "",
    val finderName: String = "",

    // Person claiming the item
    val claimantId: String = "",
    val claimantName: String = "",

    // College context
    val college: String = "",

    // Claim explanation
    val explanation: String = "",

    // PENDING, APPROVED, REJECTED or COLLECTED
    val status: String = STATUS_PENDING,

    // Two-party confirmation
    val claimantApproved: Boolean = false,
    val finderApproved: Boolean = false,

    // Timestamps
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,

    // Staff information
    val reviewedBy: String? = null,
    val staffNote: String? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
        const val STATUS_COLLECTED = "COLLECTED"
    }
}

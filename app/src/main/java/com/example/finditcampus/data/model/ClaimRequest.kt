package com.example.finditcampus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "claim_requests")
data class ClaimRequest(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // ID of the found item being claimed
    val itemReportId: Long,

    // Student information
    val claimantName: String,
    val claimantEmail: String,

    // Why the student believes the item belongs to them
    val ownershipDescription: String,

    // PENDING, APPROVED or REJECTED
    val status: String = "PENDING",

    val submittedAt: Long = System.currentTimeMillis()
)
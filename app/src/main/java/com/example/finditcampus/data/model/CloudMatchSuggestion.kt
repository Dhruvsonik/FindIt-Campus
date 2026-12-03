
package com.example.finditcampus.data.model

data class CloudMatchSuggestion(
    val id: String = "",
    val userId: String = "",
    val lostReportId: String = "",
    val candidateId: String = "",
    val confidence: Int = 0,
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

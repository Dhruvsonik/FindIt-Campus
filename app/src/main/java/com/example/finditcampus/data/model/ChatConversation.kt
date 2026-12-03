
package com.example.finditcampus.data.model

data class ChatConversation(
    val id: String = "",
    val claimId: String = "",
    val itemReportId: String = "",
    val itemName: String = "",
    val claimantId: String = "",
    val claimantName: String = "",
    val finderId: String = "",
    val finderName: String = "",
    val college: String = "",
    val participants: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageAt: Long = 0L,
    val lastMessageSenderId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)


package com.example.finditcampus.data.model

data class ChatMessage(
    val id: String = "",
    val claimId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "STUDENT",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val readBy: List<String> = emptyList()
)

package com.example.finditcampus.data.model

data class LostItemConversation(
    val id: String = "",
    val reportId: String = "",
    val itemName: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val finderId: String = "",
    val finderName: String = "",
    val college: String = "",
    val participants: List<String> = emptyList(),
    val lastMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastMessageAt: Long = System.currentTimeMillis()
)
package com.example.finditcampus.data.model

data class CloudItemReport(
    val id: String = "",
    val itemName: String = "",
    val category: String = "",
    val description: String = "",
    val location: String = "",
    val date: String = "",
    val imageUrl: String? = null,
    val type: String = "LOST",
    val college: String = "",

    // Ownership and listing origin
    val userId: String = "",
    val ownerName: String = "",
    val source: String = "STUDENT",

    val createdAt: Long = System.currentTimeMillis()
)

package com.example.finditcampus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "item_reports")
data class ItemReport(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val itemName: String,
    val category: String,
    val description: String,
    val location: String,
    val date: String,
    val imageUri: String? = null,
    val type: String,
    val createdAt: Long = System.currentTimeMillis()
)
package com.example.finditcampus.data.remote

import androidx.room.TypeConverter
import com.example.finditcampus.data.model.ItemType

class Converters {

    @TypeConverter
    fun fromItemType(type: ItemType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toItemType(value: String?): ItemType? {
        return value?.let {
            try {
                ItemType.valueOf(it)
            } catch (e: IllegalArgumentException) {
                null
            }
        }
    }
}

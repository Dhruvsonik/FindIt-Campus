package com.example.finditcampus.data.remote

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.finditcampus.data.model.ItemReport

@Database(
    entities = [ItemReport::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FindItDatabase : RoomDatabase() {

    abstract fun itemReportDao(): ItemReportDao

    companion object {

        @Volatile
        private var INSTANCE: FindItDatabase? = null

        fun getDatabase(context: Context): FindItDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FindItDatabase::class.java,
                    "findit_campus_database"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
package com.example.finditcampus.data.remote

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.finditcampus.data.model.ItemReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemReportDao {

    @Insert
    suspend fun insertReport(report: ItemReport)

    @Query("SELECT * FROM item_reports ORDER BY createdAt DESC")
    fun getAllReports(): Flow<List<ItemReport>>

    @Query("SELECT * FROM item_reports WHERE type = :type ORDER BY createdAt DESC")
    fun getReportsByType(type: String): Flow<List<ItemReport>>

    @Query("DELETE FROM item_reports WHERE id = :reportId")
    suspend fun deleteReport(reportId: Long)
}
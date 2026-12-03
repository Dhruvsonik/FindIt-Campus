
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.ItemReport
import com.example.finditcampus.data.remote.ItemReportDao

class ItemReportRepository(
    private val itemReportDao: ItemReportDao
) {
    suspend fun insertReport(report: ItemReport) {
        itemReportDao.insertReport(report)
    }

    fun getAllReports() =
        itemReportDao.getAllReports()

    fun getReportsByType(type: String) =
        itemReportDao.getReportsByType(type)

    suspend fun deleteReport(reportId: Long) {
        itemReportDao.deleteReport(reportId)
    }
}

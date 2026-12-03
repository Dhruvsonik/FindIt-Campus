
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.CloudItemReport

class MatchingCoordinator(
    private val reportRepository: CloudItemReportRepository =
        CloudItemReportRepository(),
    private val aiRepository: AIMatchingRepository =
        AIMatchingRepository()
) {

    suspend fun findMatches(
        lostItem: CloudItemReport
    ): String {

        require(lostItem.type == "LOST") {
            "Only lost-item reports can be matched."
        }

        val candidates =
            reportRepository.getFoundCandidates(lostItem)

        if (candidates.isEmpty()) {
            return """{"matches": []}"""
        }

        return aiRepository.compareReports(
            lostItem = lostItem,
            foundCandidates = candidates
        )
    }
}

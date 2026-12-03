
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.AIMatchResponse
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.data.model.CloudMatchSuggestion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class MatchSuggestionRepository(
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {

    private val suggestions =
        firestore.collection("match_suggestions")

    suspend fun saveSuggestions(
        lostItem: CloudItemReport,
        response: AIMatchResponse,
        validCandidates: List<CloudItemReport>
    ) {
        val currentUserId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        require(lostItem.type == "LOST") {
            "Only LOST reports can have match suggestions."
        }

        require(lostItem.userId == currentUserId) {
            "You can only save matches for your own lost reports."
        }

        val validCandidateIds = validCandidates
            .filter { it.type == "FOUND" }
            .map { it.id }
            .toSet()

        val batch = firestore.batch()

        response.matches
            .filter {
                it.candidateId in validCandidateIds &&
                        it.confidence in 0..100
            }
            .forEach { match ->

                val document = suggestions.document()

                val suggestion = CloudMatchSuggestion(
                    id = document.id,
                    userId = currentUserId,
                    lostReportId = lostItem.id,
                    candidateId = match.candidateId,
                    confidence = match.confidence,
                    reason = match.reason
                )

                batch.set(document, suggestion)
            }

        batch.commit().await()
    }

    suspend fun getSuggestions(
        lostReportId: String
    ): List<CloudMatchSuggestion> {

        val currentUserId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        val snapshot = suggestions
            .whereEqualTo("userId", currentUserId)
            .whereEqualTo("lostReportId", lostReportId)
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(CloudMatchSuggestion::class.java)
                ?.copy(id = document.id)
        }.sortedByDescending { it.confidence }
    }
}

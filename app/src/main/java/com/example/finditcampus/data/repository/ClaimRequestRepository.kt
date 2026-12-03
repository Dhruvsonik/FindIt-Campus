
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.CloudClaimRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ClaimRequestRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val claimsCollection = firestore.collection("claim_requests")
    private val reportsCollection = firestore.collection("item_reports")
    private val usersCollection = firestore.collection("users")

    private suspend fun getCurrentUserCollege(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please log in first.")

        val profile = usersCollection.document(user.uid).get().await()

        return profile.getString("college")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Your college profile is missing.")
    }

    // =====================================================
    // CLAIMANT AND FINDER CONFIRMATION
    // =====================================================

    suspend fun confirmClaim(
        claimId: String,
        approved: Boolean
    ) {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please log in first.")

        val userId = user.uid
        val userProfile = usersCollection.document(userId).get().await()

        if (userProfile.getString("role") != "STUDENT") {
            throw SecurityException(
                "Only the claimant and finder can confirm a claim."
            )
        }

        val userCollege = userProfile.getString("college")
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Your college profile is missing.")

        val claimDocument = claimsCollection.document(claimId)

        firestore.runTransaction { transaction ->

            val snapshot = transaction.get(claimDocument)

            if (!snapshot.exists()) {
                throw IllegalStateException("Claim request not found.")
            }

            if (snapshot.getString("college") != userCollege) {
                throw SecurityException(
                    "This claim belongs to another college."
                )
            }

            if (snapshot.getString("status") != CloudClaimRequest.STATUS_PENDING) {
                throw IllegalStateException(
                    "This claim has already been finalized."
                )
            }

            val claimantId = snapshot.getString("claimantId").orEmpty()
            val finderId = snapshot.getString("finderId").orEmpty()
            val itemReportId = snapshot.getString("itemReportId").orEmpty()

            if (userId != claimantId && userId != finderId) {
                throw SecurityException(
                    "You are not a participant in this claim."
                )
            }

            if (itemReportId.isBlank()) {
                throw IllegalStateException(
                    "The original item report could not be found."
                )
            }

            val reportDocument = reportsCollection.document(itemReportId)
            val reportSnapshot = transaction.get(reportDocument)

            if (!reportSnapshot.exists()) {
                throw IllegalStateException(
                    "The original item report no longer exists."
                )
            }

            if (reportSnapshot.getString("type") != "FOUND") {
                throw IllegalStateException(
                    "This claim is not linked to a found item."
                )
            }
            if (reportSnapshot.getString("listingStatus") == "RESOLVED") {
                throw IllegalStateException(
                    "This item has already been approved for another claim."
                )
            }
            if (reportSnapshot.getString("college") != userCollege) {
                throw SecurityException(
                    "This item belongs to another college."
                )
            }

            val claimantApproved =
                snapshot.getBoolean("claimantApproved") ?: false

            val finderApproved =
                snapshot.getBoolean("finderApproved") ?: false

            val claimantRejected =
                snapshot.getBoolean("claimantRejected") ?: false

            val finderRejected =
                snapshot.getBoolean("finderRejected") ?: false

            if (userId == claimantId) {
                if (claimantApproved || claimantRejected) {
                    throw IllegalStateException(
                        "You have already submitted your decision."
                    )
                }
             }

            if (userId == finderId) {
                if (finderApproved || finderRejected) {
                    throw IllegalStateException(
                        "You have already submitted your decision."
                    )
                }
            }

            val newClaimantApproved =
                if (userId == claimantId) approved else claimantApproved

            val newFinderApproved =
                if (userId == finderId) approved else finderApproved

            val newClaimantRejected =
                if (userId == claimantId) !approved else claimantRejected

            val newFinderRejected =
                if (userId == finderId) !approved else finderRejected

            val newStatus = when {
                !approved -> CloudClaimRequest.STATUS_REJECTED

                newClaimantApproved && newFinderApproved ->
                    CloudClaimRequest.STATUS_APPROVED

                else -> CloudClaimRequest.STATUS_PENDING
            }

            val updates = mutableMapOf<String, Any>(
                "status" to newStatus
            )

            if (userId == claimantId) {
                updates["claimantApproved"] = newClaimantApproved
                updates["claimantRejected"] = newClaimantRejected
            }

            if (userId == finderId) {
                updates["finderApproved"] = newFinderApproved
                updates["finderRejected"] = newFinderRejected
            }

            if (
                newStatus == CloudClaimRequest.STATUS_APPROVED ||
                newStatus == CloudClaimRequest.STATUS_REJECTED
            ) {
                updates["reviewedAt"] = System.currentTimeMillis()
            }

            transaction.update(claimDocument, updates)

            // Hide the found item only after BOTH students approve.
            if (newStatus == CloudClaimRequest.STATUS_APPROVED) {
                transaction.update(
                    reportDocument,
                    mapOf(
                        "listingStatus" to "RESOLVED",
                        "resolvedByClaimId" to claimId
                    )
                )
            }

            null
        }.await()
    }

    // =====================================================
    // SUBMIT A CLAIM
    // =====================================================

    suspend fun submitClaim(
        itemReportId: String,
        explanation: String
    ): String {

        val currentUser = auth.currentUser
            ?: throw IllegalStateException(
                "Please log in before submitting a claim."
            )

        require(itemReportId.isNotBlank()) {
            "Invalid item report."
        }

        val cleanExplanation = explanation.trim()

        require(cleanExplanation.length >= 10) {
            "Please provide at least 10 characters explaining why this item belongs to you."
        }

        require(cleanExplanation.length <= 1000) {
            "Your explanation cannot exceed 1000 characters."
        }

        val userId = currentUser.uid
        val claimId = "${itemReportId}_$userId"

        val claimDocument = claimsCollection.document(claimId)
        val reportDocument = reportsCollection.document(itemReportId)
        val userDocument = usersCollection.document(userId)

        return firestore.runTransaction { transaction ->

            val existingClaim = transaction.get(claimDocument)

            if (existingClaim.exists()) {
                throw IllegalStateException(
                    "You have already submitted a claim for this item."
                )
            }

            val reportSnapshot = transaction.get(reportDocument)

            if (!reportSnapshot.exists()) {
                throw IllegalStateException(
                    "This item report no longer exists."
                )
            }

            if (reportSnapshot.getString("type") != "FOUND") {
                throw IllegalStateException(
                    "You can only claim found items."
                )
            }

            if (reportSnapshot.getString("listingStatus") == "RESOLVED") {
                throw IllegalStateException(
                    "This item has already been approved for another claim."
                )
            }

            val userSnapshot = transaction.get(userDocument)

            if (!userSnapshot.exists()) {
                throw IllegalStateException(
                    "Your student profile could not be found."
                )
            }

            if (userSnapshot.getString("role") != "STUDENT") {
                throw SecurityException(
                    "Only student accounts can submit claims."
                )
            }

            val claimantName = userSnapshot.getString("name")
                ?.takeIf { it.isNotBlank() }
                ?: "Campus student"

            val itemName = reportSnapshot.getString("itemName").orEmpty()
            val finderId = reportSnapshot.getString("userId").orEmpty()

            val finderName = reportSnapshot.getString("ownerName")
                ?.takeIf { it.isNotBlank() }
                ?: "Item Finder"

            val reportCollege = reportSnapshot.getString("college").orEmpty()
            val userCollege = userSnapshot.getString("college").orEmpty()

            if (reportCollege.isBlank() || reportCollege != userCollege) {
                throw SecurityException(
                    "You can only claim items reported in your own college."
                )
            }

            if (finderId == userId) {
                throw IllegalStateException(
                    "You cannot claim an item that you reported yourself."
                )
            }

            val claim = CloudClaimRequest(
                id = claimId,
                itemReportId = itemReportId,
                itemName = itemName,
                finderId = finderId,
                finderName = finderName,
                claimantId = userId,
                claimantName = claimantName,
                college = reportCollege,
                explanation = cleanExplanation,
                status = CloudClaimRequest.STATUS_PENDING,
                claimantApproved = false,
                finderApproved = false,
                claimantRejected = false,
                finderRejected = false,
                createdAt = System.currentTimeMillis()
            )

            transaction.set(claimDocument, claim)

            claimId

        }.await()
    }

    // =====================================================
    // CLAIMS SUBMITTED BY CURRENT STUDENT
    // =====================================================

    suspend fun getMyClaims(): List<CloudClaimRequest> {

        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        val college = getCurrentUserCollege()

        val snapshot = claimsCollection
            .whereEqualTo("claimantId", userId)
            .whereEqualTo("college", college)
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { document ->
                document.toObject(CloudClaimRequest::class.java)
                    ?.copy(id = document.id)
            }
            .filter {
                it.status != CloudClaimRequest.STATUS_REJECTED
            }
            .sortedByDescending { it.createdAt }
    }

    // =====================================================
    // CLAIMS ON ITEMS FOUND BY CURRENT STUDENT
    // =====================================================

    suspend fun getClaimsAsFinder(): List<CloudClaimRequest> {

        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        val college = getCurrentUserCollege()

        val snapshot = claimsCollection
            .whereEqualTo("finderId", userId)
            .whereEqualTo("college", college)
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { document ->
                document.toObject(CloudClaimRequest::class.java)
                    ?.copy(id = document.id)
            }
            .filter {
                it.status != CloudClaimRequest.STATUS_REJECTED
            }
            .sortedByDescending { it.createdAt }
    }

    // =====================================================
    // GET A SINGLE CLAIM
    // =====================================================

    suspend fun getClaim(claimId: String): CloudClaimRequest? {

        val snapshot = claimsCollection
            .document(claimId)
            .get()
            .await()

        if (!snapshot.exists()) return null

        return snapshot.toObject(CloudClaimRequest::class.java)
            ?.copy(id = snapshot.id)
    }

    // =====================================================
    // STAFF: GET CLAIMS FOR A PARTICULAR ITEM
    // =====================================================

    suspend fun getClaimsForItem(
        itemReportId: String
    ): List<CloudClaimRequest> {

        requireStaffAccount()
        val college = getCurrentUserCollege()

        val snapshot = claimsCollection
            .whereEqualTo("itemReportId", itemReportId)
            .whereEqualTo("college", college)
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { document ->
                document.toObject(CloudClaimRequest::class.java)
                    ?.copy(id = document.id)
            }
            .sortedByDescending { it.createdAt }
    }

    // =====================================================
    // STAFF: GET PENDING CLAIMS
    // =====================================================

    suspend fun getPendingClaims(): List<CloudClaimRequest> {

        requireStaffAccount()
        val college = getCurrentUserCollege()

        val snapshot = claimsCollection
            .whereEqualTo("status", CloudClaimRequest.STATUS_PENDING)
            .whereEqualTo("college", college)
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { document ->
                document.toObject(CloudClaimRequest::class.java)
                    ?.copy(id = document.id)
            }
            .sortedByDescending { it.createdAt }
    }

    // =====================================================
    // STAFF: MARK APPROVED CLAIM AS COLLECTED
    // =====================================================

    suspend fun markClaimCollected(claimId: String) {

        val staffUser = requireStaffAccount()
        val staffCollege = getCurrentUserCollege()

        val claimDocument = claimsCollection.document(claimId)

        firestore.runTransaction { transaction ->

            val snapshot = transaction.get(claimDocument)

            if (!snapshot.exists()) {
                throw IllegalStateException("Claim request not found.")
            }

            if (snapshot.getString("college") != staffCollege) {
                throw SecurityException(
                    "This claim belongs to another college."
                )
            }

            if (snapshot.getString("status") != CloudClaimRequest.STATUS_APPROVED) {
                throw IllegalStateException(
                    "Only approved claims can be marked as collected."
                )
            }

            val claimantApproved =
                snapshot.getBoolean("claimantApproved") ?: false

            val finderApproved =
                snapshot.getBoolean("finderApproved") ?: false

            if (!claimantApproved || !finderApproved) {
                throw IllegalStateException(
                    "Both claimant and finder must approve before collection."
                )
            }

            transaction.update(
                claimDocument,
                mapOf(
                    "status" to CloudClaimRequest.STATUS_COLLECTED,
                    "reviewedAt" to System.currentTimeMillis(),
                    "reviewedBy" to staffUser.uid
                )
            )

            null

        }.await()
    }

    // =====================================================
    // STAFF ACCOUNT VALIDATION
    // =====================================================

    private suspend fun requireStaffAccount(): FirebaseUser {

        val user = auth.currentUser
            ?: throw IllegalStateException("Please log in first.")

        val profile = usersCollection.document(user.uid).get().await()

        if (profile.getString("role") != "STAFF") {
            throw SecurityException(
                "Only authorized staff members can perform this action."
            )
        }

        return user
    }
}

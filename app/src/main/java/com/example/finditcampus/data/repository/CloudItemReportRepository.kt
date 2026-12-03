
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.CloudItemReport
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CloudItemReportRepository(
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {

    private val reportsCollection =
        firestore.collection("item_reports")

    private val usersCollection =
        firestore.collection("users")

    // ==========================================
    // GET AUTHENTICATED USER'S COLLEGE
    // ==========================================

    private suspend fun getCurrentUserCollege(): String {

        val user = auth.currentUser
            ?: throw IllegalStateException("User is not logged in.")

        val profile = usersCollection
            .document(user.uid)
            .get()
            .await()

        if (!profile.exists()) {
            throw IllegalStateException(
                "Your campus profile does not exist."
            )
        }

        val college = profile.getString("college")
            ?.trim()
            .orEmpty()

        if (college.isBlank()) {
            throw IllegalStateException(
                "Your college is missing from your profile."
            )
        }

        return college
    }

    // ==========================================
    // SUBMIT LOST / FOUND REPORT
    // ==========================================

    suspend fun submitReport(
        report: CloudItemReport
    ): String {

        val user = auth.currentUser
            ?: throw IllegalStateException("User is not logged in.")

        val profile = usersCollection
            .document(user.uid)
            .get()
            .await()

        if (!profile.exists()) {
            throw IllegalStateException(
                "Campus profile not found."
            )
        }

        val college = profile.getString("college")
            ?.trim()
            .orEmpty()

        val role = profile.getString("role")
            ?.trim()
            .orEmpty()

        val name = profile.getString("name")
            ?.trim()
            .orEmpty()

        if (college.isBlank()) {
            throw IllegalStateException(
                "Your college is missing from your profile."
            )
        }

        // Students can submit LOST and FOUND reports.
        // Staff can submit FOUND reports only.

        if (role != "STUDENT" && role != "STAFF") {
            throw IllegalAccessException(
                "Your account is not authorized to submit reports."
            )
        }

        if (report.type !in listOf("LOST", "FOUND")) {
            throw IllegalArgumentException(
                "Invalid report type."
            )
        }

        if (role == "STAFF" && report.type != "FOUND") {
            throw IllegalAccessException(
                "Staff members can only submit found-item reports."
            )
        }

        val document = reportsCollection.document()

        // Assign source according to authenticated role.
        // Never trust userId, college or source from the screen.

        val reportSource = when (role) {
            "STUDENT" -> "STUDENT"
            "STAFF" -> "STAFF"
            else -> throw IllegalAccessException(
                "Unauthorized account."
            )
        }

        val reportWithId = report.copy(
            id = document.id,
            userId = user.uid,
            ownerName = name,
            college = college,
            source = reportSource,
            createdAt = System.currentTimeMillis()
        )

        document.set(reportWithId).await()

        return document.id
    }

    // ==========================================
    // GET ALL ACTIVE REPORTS FROM MY COLLEGE
    // ==========================================

    suspend fun getAllReports(
        userCollege: String = ""
    ): List<CloudItemReport> {

        val actualCollege = getCurrentUserCollege()

        // Fail closed if a caller supplies a different college.
        if (
            userCollege.isNotBlank() &&
            !userCollege.trim().equals(
                actualCollege,
                ignoreCase = true
            )
        ) {
            throw IllegalAccessException(
                "You cannot access reports from another college."
            )
        }

        val snapshot = reportsCollection
            .whereEqualTo("college", actualCollege)
            .get()
            .await()

        return snapshot.documents
            // Hide found items approved through a claim.
            .filter { document ->
                document.getString("listingStatus") != "RESOLVED"
            }
            .mapNotNull { document ->
                document.toObject(CloudItemReport::class.java)
                    ?.copy(id = document.id)
            }
            .sortedByDescending { it.createdAt }
    }

    // ==========================================
    // GET ACTIVE LOST / FOUND REPORTS BY TYPE
    // ==========================================

    suspend fun getReportsByType(
        type: String,
        userCollege: String = ""
    ): List<CloudItemReport> {

        val actualCollege = getCurrentUserCollege()

        if (
            userCollege.isNotBlank() &&
            !userCollege.trim().equals(
                actualCollege,
                ignoreCase = true
            )
        ) {
            throw IllegalAccessException(
                "You cannot access reports from another college."
            )
        }

        if (type !in listOf("LOST", "FOUND")) {
            throw IllegalArgumentException(
                "Invalid report type."
            )
        }

        val snapshot = reportsCollection
            .whereEqualTo("college", actualCollege)
            .whereEqualTo("type", type)
            .get()
            .await()

        return snapshot.documents
            // Resolved found items must not appear in listings.
            .filter { document ->
                document.getString("listingStatus") != "RESOLVED"
            }
            .mapNotNull { document ->
                document.toObject(CloudItemReport::class.java)
                    ?.copy(id = document.id)
            }
            .sortedByDescending { it.createdAt }
    }

    // ==========================================
    // AI FOUND ITEM MATCHING
    // ==========================================

    suspend fun getFoundCandidates(
        lostItem: CloudItemReport,
        limit: Long = 4
    ): List<CloudItemReport> {

        val actualCollege = getCurrentUserCollege()

        if (
            lostItem.college.isBlank() ||
            !lostItem.college.equals(
                actualCollege,
                ignoreCase = true
            )
        ) {
            throw IllegalAccessException(
                "This lost item does not belong to your college."
            )
        }

        val snapshot = reportsCollection
            .whereEqualTo("college", actualCollege)
            .whereEqualTo("type", "FOUND")
            .limit(50)
            .get()
            .await()

        return snapshot.documents
            // Do not use resolved items as AI match candidates.
            .filter { document ->
                document.getString("listingStatus") != "RESOLVED"
            }
            .mapNotNull { document ->
                document.toObject(CloudItemReport::class.java)
                    ?.copy(id = document.id)
            }
            .filter { candidate ->
                candidate.id != lostItem.id &&
                        candidate.college.equals(
                            actualCollege,
                            ignoreCase = true
                        ) &&
                        candidate.source in listOf(
                    "STUDENT",
                    "STAFF",
                    "DEPARTMENT"
                )
            }
            .sortedByDescending { candidate ->

                var score = 0

                if (
                    candidate.category.equals(
                        lostItem.category,
                        ignoreCase = true
                    )
                ) {
                    score += 3
                }

                if (
                    candidate.location.equals(
                        lostItem.location,
                        ignoreCase = true
                    )
                ) {
                    score += 2
                }

                score
            }
            .take(limit.toInt())
    }
}

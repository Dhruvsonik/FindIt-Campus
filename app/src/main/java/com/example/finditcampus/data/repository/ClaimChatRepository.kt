
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.ChatMessage
import com.example.finditcampus.data.model.CloudClaimRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ClaimChatRepository(
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {

    private val claimsCollection =
        firestore.collection("claim_requests")

    private val messagesCollection =
        firestore.collection("claim_messages")

    private val usersCollection =
        firestore.collection("users")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")
    }

    // ------------------------------------------
    // VERIFY ACCESS TO CLAIM CONVERSATION
    // ------------------------------------------

    private suspend fun verifyClaimAccess(
        claimId: String
    ): CloudClaimRequest {

        val userId = requireUserId()

        require(claimId.isNotBlank()) {
            "Invalid claim ID."
        }

        val claimSnapshot = claimsCollection
            .document(claimId)
            .get()
            .await()

        if (!claimSnapshot.exists()) {
            throw IllegalStateException("Claim not found.")
        }

        val claim = claimSnapshot.toObject(
            CloudClaimRequest::class.java
        )?.copy(id = claimSnapshot.id)
            ?: throw IllegalStateException("Unable to load claim.")

        val userSnapshot = usersCollection
            .document(userId)
            .get()
            .await()

        if (!userSnapshot.exists()) {
            throw SecurityException("User profile not found.")
        }

        val role = userSnapshot.getString("role").orEmpty()
        val userCollege = userSnapshot.getString("college").orEmpty()

        if (
            claim.college.isBlank() ||
            userCollege.isBlank() ||
            claim.college != userCollege
        ) {
            throw SecurityException(
                "You cannot access claims from another college."
            )
        }

        val isParticipant =
            userId == claim.claimantId ||
                    userId == claim.finderId

        val isAuthorizedStaff = role == "STAFF"

        if (!isParticipant && !isAuthorizedStaff) {
            throw SecurityException(
                "You are not authorized to access this conversation."
            )
        }

        return claim
    }

    // ------------------------------------------
    // GET CLAIM
    // ------------------------------------------

    suspend fun getClaim(
        claimId: String
    ): CloudClaimRequest? {

        return verifyClaimAccess(claimId)
    }

    // ------------------------------------------
    // SEND MESSAGE
    // ------------------------------------------

    suspend fun sendMessage(
        claimId: String,
        text: String,
        senderName: String,
        senderRole: String = "STUDENT"
    ) {

        val userId = requireUserId()

        verifyClaimAccess(claimId)

        val trimmed = text.trim()

        require(trimmed.isNotBlank()) {
            "Message cannot be empty."
        }

        require(trimmed.length <= 2000) {
            "Message cannot exceed 2000 characters."
        }

        val profile = usersCollection
            .document(userId)
            .get()
            .await()

        val verifiedName = profile.getString("name")
            .orEmpty()
            .ifBlank { "Campus User" }

        val verifiedRole = profile.getString("role")
            .orEmpty()
            .ifBlank { "STUDENT" }

        val document = messagesCollection.document()

        val message = ChatMessage(
            id = document.id,
            claimId = claimId,
            senderId = userId,
            senderName = verifiedName,
            senderRole = verifiedRole,
            text = trimmed,
            timestamp = System.currentTimeMillis(),
            readBy = listOf(userId)
        )

        document.set(message).await()
    }

    // ------------------------------------------
    // REAL-TIME MESSAGES
    // ------------------------------------------

    fun getMessagesFlow(
        claimId: String
    ): Flow<List<ChatMessage>> = callbackFlow {

        var listener: ListenerRegistration? = null

        val validationJob = launch {

            try {

                verifyClaimAccess(claimId)

                listener = messagesCollection
                    .whereEqualTo("claimId", claimId)
                    .orderBy(
                        "timestamp",
                        Query.Direction.ASCENDING
                    )
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        if (snapshot != null) {

                            val messages =
                                snapshot.documents.mapNotNull { document ->

                                    document.toObject(
                                        ChatMessage::class.java
                                    )?.copy(id = document.id)
                                }

                            trySend(messages)
                        }
                    }

            } catch (e: Exception) {
                close(e)
            }
        }

        awaitClose {
            validationJob.cancel()
            listener?.remove()
        }
    }

    // ------------------------------------------
    // MARK MESSAGES AS READ
    // ------------------------------------------

    suspend fun markMessagesAsRead(
        claimId: String
    ) {

        val userId = requireUserId()

        verifyClaimAccess(claimId)

        val snapshot = messagesCollection
            .whereEqualTo("claimId", claimId)
            .get()
            .await()

        val unreadMessages = snapshot.documents.filter { document ->

            val senderId = document.getString("senderId")
                .orEmpty()

            val readBy = document.get("readBy") as? List<*>
                ?: emptyList<Any>()

            senderId != userId && userId !in readBy
        }

        unreadMessages.chunked(400).forEach { batchDocuments ->

            val batch = firestore.batch()

            batchDocuments.forEach { document ->
                batch.update(
                    document.reference,
                    "readBy",
                    FieldValue.arrayUnion(userId)
                )
            }

            batch.commit().await()
        }
    }
}

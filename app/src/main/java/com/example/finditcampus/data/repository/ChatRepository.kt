
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.ChatConversation
import com.example.finditcampus.data.model.ChatMessage
import com.example.finditcampus.data.model.CloudClaimRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val claimsCollection =
        firestore.collection("claim_requests")

    private val chatsCollection =
        firestore.collection("claim_chats")

    private val usersCollection =
        firestore.collection("users")

    private fun requireCurrentUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")
    }

    // --------------------------------------------------
    // CREATE OR GET A CONVERSATION
    // --------------------------------------------------

    suspend fun getOrCreateConversation(
        claimId: String
    ): ChatConversation {

        val userId = requireCurrentUserId()

        require(claimId.isNotBlank()) {
            "Invalid claim."
        }

        val claimDocument = claimsCollection.document(claimId)
        val chatDocument = chatsCollection.document(claimId)

        return firestore.runTransaction { transaction ->

            val claimSnapshot = transaction.get(claimDocument)

            if (!claimSnapshot.exists()) {
                throw IllegalStateException("Claim request not found.")
            }

            val claim = claimSnapshot.toObject(
                CloudClaimRequest::class.java
            ) ?: throw IllegalStateException("Unable to load claim.")

            if (userId != claim.claimantId && userId != claim.finderId) {
                throw SecurityException(
                    "You are not allowed to access this conversation."
                )
            }

            if (claim.college.isBlank()) {
                throw IllegalStateException(
                    "This claim does not have a valid college."
                )
            }

            val existingSnapshot = transaction.get(chatDocument)

            if (existingSnapshot.exists()) {
                val existing = existingSnapshot.toObject(
                    ChatConversation::class.java
                )?.copy(id = existingSnapshot.id)
                    ?: throw IllegalStateException(
                        "Unable to load conversation."
                    )

                if (
                    userId !in existing.participants ||
                    existing.claimId != claimId ||
                    existing.college != claim.college
                ) {
                    throw SecurityException(
                        "You are not allowed to access this conversation."
                    )
                }

                existing
            } else {
                val conversation = ChatConversation(
                    id = claimId,
                    claimId = claimId,
                    itemReportId = claim.itemReportId,
                    itemName = claim.itemName,
                    claimantId = claim.claimantId,
                    claimantName = claim.claimantName,
                    finderId = claim.finderId,
                    finderName = claim.finderName,
                    college = claim.college,
                    participants = listOf(
                        claim.claimantId,
                        claim.finderId
                    ).distinct(),
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )

                transaction.set(chatDocument, conversation)
                conversation
            }
        }.await()
    }

    // --------------------------------------------------
    // GET A CONVERSATION
    // --------------------------------------------------

    suspend fun getConversation(
        claimId: String
    ): ChatConversation? {

        val userId = requireCurrentUserId()

        val snapshot = chatsCollection
            .document(claimId)
            .get()
            .await()

        if (!snapshot.exists()) return null

        val conversation = snapshot.toObject(
            ChatConversation::class.java
        )?.copy(id = snapshot.id) ?: return null

        if (userId !in conversation.participants) {
            throw SecurityException(
                "You are not allowed to access this conversation."
            )
        }

        return conversation
    }

    // --------------------------------------------------
    // REAL-TIME MESSAGE LISTENER
    // --------------------------------------------------

    fun listenToMessages(
        claimId: String,
        onMessages: (List<ChatMessage>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {

        val userId = requireCurrentUserId()

        return chatsCollection
            .document(claimId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    onMessages(emptyList())
                    return@addSnapshotListener
                }

                val messages = snapshot.documents.mapNotNull { document ->

                    val message = document.toObject(
                        ChatMessage::class.java
                    ) ?: return@mapNotNull null

                    message.copy(id = document.id)
                }

                onMessages(messages)
            }
    }

    // --------------------------------------------------
    // SEND A MESSAGE
    // --------------------------------------------------

    suspend fun sendMessage(
        claimId: String,
        text: String
    ) {

        val userId = requireCurrentUserId()
        val cleanText = text.trim()

        require(cleanText.isNotBlank()) {
            "Message cannot be empty."
        }

        require(cleanText.length <= 2000) {
            "Message cannot exceed 2000 characters."
        }

        // Also verifies that the current user is a claim participant.
        val conversation = getOrCreateConversation(claimId)

        val profileSnapshot = usersCollection
            .document(userId)
            .get()
            .await()

        if (!profileSnapshot.exists()) {
            throw IllegalStateException("User profile not found.")
        }

        val userCollege = profileSnapshot
            .getString("college")
            .orEmpty()

        if (
            userCollege.isBlank() ||
            userCollege != conversation.college
        ) {
            throw SecurityException(
                "You cannot chat outside your college."
            )
        }

        val senderName = profileSnapshot
            .getString("name")
            .orEmpty()
            .ifBlank { "Campus student" }

        val senderRole = profileSnapshot
            .getString("role")
            .orEmpty()
            .ifBlank { "STUDENT" }

        val now = System.currentTimeMillis()

        val messagesCollection = chatsCollection
            .document(claimId)
            .collection("messages")

        val messageDocument = messagesCollection.document()

        val message = ChatMessage(
            id = messageDocument.id,
            claimId = claimId,
            senderId = userId,
            senderName = senderName,
            senderRole = senderRole,
            text = cleanText,
            timestamp = now,
            readBy = listOf(userId)
        )

        messageDocument.set(message).await()

        chatsCollection
            .document(claimId)
            .update(
                mapOf(
                    "lastMessage" to cleanText,
                    "lastMessageAt" to now,
                    "lastMessageSenderId" to userId,
                    "updatedAt" to now
                )
            )
            .await()
    }

    // --------------------------------------------------
    // MARK MESSAGES AS READ
    // --------------------------------------------------

    suspend fun markMessagesAsRead(
        claimId: String
    ) {

        val userId = requireCurrentUserId()

        val conversation = getConversation(claimId)
            ?: throw IllegalStateException("Conversation not found.")

        if (userId !in conversation.participants) {
            throw SecurityException(
                "You are not allowed to access this conversation."
            )
        }

        val messagesSnapshot = chatsCollection
            .document(claimId)
            .collection("messages")
            .get()
            .await()

        for (document in messagesSnapshot.documents) {

            val senderId = document.getString("senderId")
                .orEmpty()

            if (senderId != userId) {
                document.reference.update(
                    "readBy",
                    FieldValue.arrayUnion(userId)
                ).await()
            }
        }
    }
}

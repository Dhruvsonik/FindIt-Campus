package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.data.model.LostItemConversation
import com.example.finditcampus.data.model.LostItemMessage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class LostItemChatRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val usersCollection = firestore.collection("users")
    private val reportsCollection = firestore.collection("item_reports")
    private val conversationsCollection =
        firestore.collection("lost_item_conversations")
    private val messagesCollection =
        firestore.collection("lost_item_messages")

    suspend fun openConversation(report: CloudItemReport): String {

        val currentUser = auth.currentUser
            ?: throw IllegalStateException("Please log in first.")

        require(report.id.isNotBlank()) {
            "Invalid item report."
        }

        require(report.type == "LOST") {
            "This chat is only available for lost items."
        }

        require(report.source == "STUDENT") {
            "Please contact the Lost & Found Department for this item."
        }

        require(report.userId != currentUser.uid) {
            "You cannot start a conversation about your own report."
        }

        val userId = currentUser.uid
        val userDocument = usersCollection.document(userId)
        val reportDocument = reportsCollection.document(report.id)

        val userSnapshot = userDocument.get().await()
        val reportSnapshot = reportDocument.get().await()

        if (!userSnapshot.exists()) {
            throw IllegalStateException("Your user profile was not found.")
        }

        if (!reportSnapshot.exists()) {
            throw IllegalStateException("This lost-item report no longer exists.")
        }

        val actualReporterId = reportSnapshot.getString("userId").orEmpty()
        val actualCollege = reportSnapshot.getString("college").orEmpty()
        val actualType = reportSnapshot.getString("type").orEmpty()

        if (actualType != "LOST") {
            throw IllegalStateException("This item is no longer listed as lost.")
        }

        if (actualReporterId == userId) {
            throw IllegalStateException("You cannot chat about your own item.")
        }

        val finderCollege = userSnapshot.getString("college").orEmpty()

        if (finderCollege.isBlank() || finderCollege != actualCollege) {
            throw SecurityException(
                "You can only contact students from your own college."
            )
        }

        val finderName = userSnapshot.getString("name")
            ?.takeIf { it.isNotBlank() }
            ?: "Campus Student"

        val reporterName = reportSnapshot.getString("ownerName")
            ?.takeIf { it.isNotBlank() }
            ?: "Item Owner"

        val conversationId = "${report.id}_$userId"
        val conversationDocument =
            conversationsCollection.document(conversationId)

        firestore.runTransaction { transaction ->

            val existing = transaction.get(conversationDocument)

            if (!existing.exists()) {

                val conversation = LostItemConversation(
                    id = conversationId,
                    reportId = report.id,
                    itemName = reportSnapshot.getString("itemName").orEmpty(),
                    reporterId = actualReporterId,
                    reporterName = reporterName,
                    finderId = userId,
                    finderName = finderName,
                    college = actualCollege,
                    participants = listOf(actualReporterId, userId)
                )

                transaction.set(conversationDocument, conversation)
            }

            conversationId
        }.await()

        return conversationId
    }

    suspend fun getConversation(
        conversationId: String
    ): LostItemConversation? {

        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        val snapshot = conversationsCollection
            .document(conversationId)
            .get()
            .await()

        if (!snapshot.exists()) return null

        val conversation = snapshot.toObject(
            LostItemConversation::class.java
        )?.copy(id = snapshot.id) ?: return null

        if (userId !in conversation.participants) {
            throw SecurityException("You cannot access this conversation.")
        }

        return conversation
    }

    fun getMessagesFlow(
        conversationId: String
    ): Flow<List<LostItemMessage>> = callbackFlow {

        val userId = auth.currentUser?.uid

        if (userId == null) {
            close(IllegalStateException("Please log in first."))
            return@callbackFlow
        }

        val listener = conversationsCollection
            .document(conversationId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    close(
                        IllegalStateException("Conversation not found.")
                    )
                    return@addSnapshotListener
                }

                val participants = snapshot.get("participants") as? List<*>

                if (participants?.contains(userId) != true) {
                    close(
                        SecurityException("You cannot access this conversation.")
                    )
                }
            }

        val messageListener = messagesCollection
            .whereEqualTo("conversationId", conversationId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.mapNotNull { document ->
                        document.toObject(
                            LostItemMessage::class.java
                        )?.copy(id = document.id)
                    }
                    ?.sortedBy { it.timestamp }
                    ?: emptyList()

                trySend(messages)
            }

        awaitClose {
            listener.remove()
            messageListener.remove()
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        messageText: String
    ) {

        val userId = auth.currentUser?.uid
            ?: throw IllegalStateException("Please log in first.")

        val text = messageText.trim()

        require(text.isNotBlank()) {
            "Message cannot be empty."
        }

        require(text.length <= 2000) {
            "Message cannot exceed 2000 characters."
        }

        val userSnapshot = usersCollection
            .document(userId)
            .get()
            .await()

        if (!userSnapshot.exists()) {
            throw IllegalStateException("Your user profile was not found.")
        }

        val conversationSnapshot = conversationsCollection
            .document(conversationId)
            .get()
            .await()

        if (!conversationSnapshot.exists()) {
            throw IllegalStateException("Conversation not found.")
        }

        val conversation = conversationSnapshot.toObject(
            LostItemConversation::class.java
        ) ?: throw IllegalStateException("Invalid conversation.")

        if (userId !in conversation.participants) {
            throw SecurityException("You cannot send messages here.")
        }

        val senderName = userSnapshot.getString("name")
            ?.takeIf { it.isNotBlank() }
            ?: "Campus Student"

        val timestamp = System.currentTimeMillis()
        val messageDocument = messagesCollection.document()

        val message = LostItemMessage(
            id = messageDocument.id,
            conversationId = conversationId,
            senderId = userId,
            senderName = senderName,
            text = text,
            timestamp = timestamp
        )

        val batch = firestore.batch()

        batch.set(messageDocument, message)

        batch.update(
            conversationsCollection.document(conversationId),
            mapOf(
                "lastMessage" to text,
                "lastMessageAt" to timestamp
            )
        )

        batch.commit().await()
    }
}
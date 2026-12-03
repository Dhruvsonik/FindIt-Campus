
package com.example.finditcampus.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import com.example.finditcampus.data.model.ChatMessage
import com.example.finditcampus.data.model.CloudClaimRequest
import com.example.finditcampus.data.model.UserProfile
import com.example.finditcampus.data.repository.ClaimChatRepository
import com.example.finditcampus.data.repository.ClaimRequestRepository
import com.example.finditcampus.ui.theme.AppColors
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimChatScreen(
    claimId: String,
    currentUserProfile: UserProfile?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val chatRepository = remember {
        ClaimChatRepository()
    }

    val claimRepository = remember {
        ClaimRequestRepository()
    }

    var claim by remember {
        mutableStateOf<CloudClaimRequest?>(null)
    }

    var messages by remember {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }

    var inputText by remember {
        mutableStateOf("")
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var isSending by remember {
        mutableStateOf(false)
    }

    var isProcessingAction by remember {
        mutableStateOf(false)
    }

    var actionError by remember {
        mutableStateOf("")
    }

    val listState = rememberLazyListState()

    // Initial claim loading
    LaunchedEffect(claimId) {
        isLoading = true
        actionError = ""

        try {
            claim = chatRepository.getClaim(claimId)
        } catch (e: Exception) {
            actionError = e.localizedMessage
                ?: "Unable to load claim information."
        }

        isLoading = false
    }

    // Listen for real-time claim updates
    DisposableEffect(claimId) {
        val registration = FirebaseFirestore
            .getInstance()
            .collection("claim_requests")
            .document(claimId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    actionError = error.localizedMessage
                        ?: "Unable to receive claim updates."
                } else if (snapshot != null && snapshot.exists()) {
                    claim = snapshot.toObject(CloudClaimRequest::class.java)
                        ?.copy(id = snapshot.id)
                }
            }

        onDispose {
            registration.remove()
        }
    }

    // Listen for messages and update read receipts
    LaunchedEffect(claimId) {
        try {
            chatRepository.getMessagesFlow(claimId).collect { newMessages ->

                messages = newMessages

                if (newMessages.isNotEmpty()) {
                    listState.animateScrollToItem(newMessages.size - 1)
                }

                val currentUid = currentUserProfile?.uid.orEmpty()

                val hasUnreadMessages = currentUid.isNotBlank() &&
                        newMessages.any { message ->
                            message.senderId != currentUid &&
                                    currentUid !in message.readBy
                        }

                if (hasUnreadMessages) {
                    try {
                        chatRepository.markMessagesAsRead(claimId)
                    } catch (_: Exception) {
                        // Keep chat working if read receipts fail.
                    }
                }
            }
        } catch (e: Exception) {
            actionError = e.localizedMessage
                ?: "Unable to load chat messages."
        }
    }

    // Perform claim actions
    fun performClaimAction(action: suspend () -> Unit) {
        if (isProcessingAction) return

        scope.launch {
            isProcessingAction = true
            actionError = ""

            try {
                action()
                claim = claimRepository.getClaim(claimId)
            } catch (e: Exception) {
                actionError = e.localizedMessage
                    ?: "Unable to complete the claim action."
            } finally {
                isProcessingAction = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {

        // HEADER
        Surface(
            color = AppColors.Surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 20.dp,
                    vertical = 14.dp
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← Back",
                        color = AppColors.Secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            onBack()
                        }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    claim?.let {
                        StatusChip(status = it.status)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                claim?.let { c ->
                    Text(
                        text = "Claim Verification: ${c.itemName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "Claimant: ${c.claimantName} • College: ${c.college.ifBlank { "Campus" }}",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )

                    Text(
                        text = "Finder: ${c.finderName}",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                } ?: Text(
                    text = "Claim Chat Verification",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
            }
        }

        if (isLoading) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = AppColors.Secondary
                )
            }

        } else {

            // CLAIM EXPLANATION
            claim?.let { c ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 16.dp,
                            vertical = 10.dp
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = AppColors.Surface
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Claim Explanation",
                            color = AppColors.Secondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = c.explanation,
                            color = AppColors.TextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            // ROLE-BASED VERIFICATION PANEL
            claim?.let { c ->

                val currentUid = currentUserProfile?.uid.orEmpty()
                val isStaff = currentUserProfile?.role == "STAFF"

                val isClaimant = currentUid == c.claimantId
                val isFinder = currentUid == c.finderId

                if (isStaff) {

                    StaffVerificationPanel(
                        claim = c,
                        isProcessing = isProcessingAction,
                        onCollect = {
                            performClaimAction {
                                claimRepository.markClaimCollected(c.id)
                            }
                        }
                    )

                } else if (isClaimant || isFinder) {

                    ParticipantConfirmationPanel(
                        claim = c,
                        isClaimant = isClaimant,
                        isProcessing = isProcessingAction,
                        onApprove = {
                            performClaimAction {
                                claimRepository.confirmClaim(
                                    claimId = c.id,
                                    approved = true
                                )
                            }
                        },
                        onReject = {
                            performClaimAction {
                                claimRepository.confirmClaim(
                                    claimId = c.id,
                                    approved = false
                                )
                            }
                        }
                    )
                }
            }

            // CHAT MESSAGES
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {

                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("💬", fontSize = 32.sp)

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "No messages yet.\nAsk questions or share details to confirm ownership!",
                                    color = AppColors.TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                items(
                    messages,
                    key = { it.id }
                ) { msg ->

                    val isMe = msg.senderId == currentUserProfile?.uid

                    val isRead = isMe &&
                            msg.readBy.any { it != msg.senderId }

                    EnhancedMessageBubble(
                        message = msg,
                        isMe = isMe,
                        isRead = isRead
                    )
                }
            }

            // ERROR MESSAGE
            if (actionError.isNotEmpty()) {
                Text(
                    text = actionError,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 4.dp
                    )
                )
            }

            // MESSAGE INPUT
            val canChat = claim != null &&
                    claim?.status != CloudClaimRequest.STATUS_REJECTED &&
                    claim?.status != CloudClaimRequest.STATUS_COLLECTED

            Surface(
                color = AppColors.Surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                        },
                        modifier = Modifier.weight(1f),
                        enabled = canChat,
                        placeholder = {
                            Text(
                                if (canChat) {
                                    "Type a message to verify item..."
                                } else {
                                    "Chat is closed for this claim."
                                },
                                fontSize = 13.sp
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.Secondary,
                            unfocusedBorderColor = AppColors.Border,
                            focusedContainerColor = AppColors.Background,
                            unfocusedContainerColor = AppColors.Background
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            val text = inputText.trim()

                            if (
                                text.isNotEmpty() &&
                                !isSending &&
                                canChat
                            ) {
                                scope.launch {
                                    isSending = true
                                    actionError = ""

                                    try {
                                        chatRepository.sendMessage(
                                            claimId = claimId,
                                            text = text,
                                            senderName = currentUserProfile?.name
                                                ?: "Campus User",
                                            senderRole = currentUserProfile?.role
                                                ?: "STUDENT"
                                        )

                                        inputText = ""

                                    } catch (e: Exception) {
                                        actionError = e.localizedMessage
                                            ?: "Failed to send message."
                                    } finally {
                                        isSending = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                AppColors.Secondary,
                                CircleShape
                            ),
                        enabled = inputText.trim().isNotEmpty() &&
                                !isSending &&
                                canChat
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "➔",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================================
// PARTICIPANT CONFIRMATION PANEL
// =====================================================

@Composable
private fun ParticipantConfirmationPanel(
    claim: CloudClaimRequest,
    isClaimant: Boolean,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val myApproved = if (isClaimant) {
        claim.claimantApproved
    } else {
        claim.finderApproved
    }

    val myRejected = if (isClaimant) {
        claim.claimantRejected
    } else {
        claim.finderRejected
    }

    val otherApproved = if (isClaimant) {
        claim.finderApproved
    } else {
        claim.claimantApproved
    }

    val otherName = if (isClaimant) {
        claim.finderName
    } else {
        claim.claimantName
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 6.dp
            )
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = "Ownership Confirmation",
                color = AppColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            DecisionRow(
                title = if (isClaimant) "Your decision" else "Claimant",
                approved = claim.claimantApproved,
                rejected = claim.claimantRejected
            )

            Spacer(modifier = Modifier.height(8.dp))

            DecisionRow(
                title = if (isClaimant) "Finder" else "Your decision",
                approved = claim.finderApproved,
                rejected = claim.finderRejected
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (claim.status) {

                CloudClaimRequest.STATUS_APPROVED -> {
                    Text(
                        text = "Both participants approved this claim. Staff can now mark the item as collected.",
                        color = AppColors.Sage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                CloudClaimRequest.STATUS_REJECTED -> {
                    Text(
                        text = "This claim has been rejected. No further decisions can be submitted.",
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                CloudClaimRequest.STATUS_COLLECTED -> {
                    Text(
                        text = "This item has been collected successfully.",
                        color = AppColors.Secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                else -> {

                    if (myRejected) {
                        Text(
                            text = "You rejected this claim.",
                            color = Color(0xFFC62828),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                    } else if (myApproved) {
                        Text(
                            text = if (otherApproved) {
                                "Both participants have approved. Finalizing claim..."
                            } else {
                                "You approved. Waiting for $otherName to confirm."
                            },
                            color = AppColors.Sage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )

                    } else {

                        Text(
                            text = "Please confirm whether this claim is genuine.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            OutlinedButton(
                                onClick = onReject,
                                modifier = Modifier.weight(1f),
                                enabled = !isProcessing
                            ) {
                                Text(
                                    "Reject",
                                    color = Color(0xFFC62828)
                                )
                            }

                            Button(
                                onClick = onApprove,
                                modifier = Modifier.weight(1f),
                                enabled = !isProcessing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.Sage
                                )
                            ) {
                                if (isProcessing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        "Approve",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================
// STAFF VERIFICATION PANEL
// =====================================================

@Composable
private fun StaffVerificationPanel(
    claim: CloudClaimRequest,
    isProcessing: Boolean,
    onCollect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp
            )
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = "Ownership Verification",
                color = AppColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            DecisionRow(
                title = "Claimant: ${claim.claimantName}",
                approved = claim.claimantApproved,
                rejected = claim.claimantRejected
            )

            Spacer(modifier = Modifier.height(8.dp))

            DecisionRow(
                title = "Finder: ${claim.finderName}",
                approved = claim.finderApproved,
                rejected = claim.finderRejected
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (claim.status) {
                    CloudClaimRequest.STATUS_APPROVED ->
                        "Both students approved this claim."

                    CloudClaimRequest.STATUS_REJECTED ->
                        "This claim was rejected by a participant."

                    CloudClaimRequest.STATUS_COLLECTED ->
                        "The item has been collected."

                    else ->
                        "Waiting for both students to confirm."
                },
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            if (claim.status == CloudClaimRequest.STATUS_APPROVED) {
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onCollect,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Secondary
                    )
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Mark as Collected",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// =====================================================
// INDIVIDUAL DECISION ROW
// =====================================================

@Composable
private fun DecisionRow(
    title: String,
    approved: Boolean,
    rejected: Boolean
) {
    val (label, color) = when {
        approved -> Pair("Approved", AppColors.Sage)
        rejected -> Pair("Rejected", Color(0xFFC62828))
        else -> Pair("Waiting", AppColors.TextSecondary)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppColors.Background,
                RoundedCornerShape(8.dp)
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = AppColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// =====================================================
// MESSAGE BUBBLE
// =====================================================

@Composable
private fun EnhancedMessageBubble(
    message: ChatMessage,
    isMe: Boolean,
    isRead: Boolean = false
) {
    val formatter = remember {
        SimpleDateFormat("hh:mm a", Locale.getDefault())
    }

    val timeStr = remember(message.timestamp) {
        formatter.format(Date(message.timestamp))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) {
            Alignment.End
        } else {
            Alignment.Start
        }
    ) {

        if (!isMe) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            AppColors.Secondary,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = message.senderName
                            .firstOrNull()
                            ?.uppercase() ?: "?",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${message.senderName} (${message.senderRole})",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = timeStr,
                    color = AppColors.TextSecondary.copy(alpha = 0.6f),
                    fontSize = 9.sp
                )
            }
        }

        Spacer(
            modifier = Modifier.height(
                if (isMe) 0.dp else 4.dp
            )
        )

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    color = if (isMe) {
                        AppColors.Secondary
                    } else {
                        AppColors.Surface
                    },
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMe) 16.dp else 4.dp,
                        bottomEnd = if (isMe) 4.dp else 16.dp
                    )
                )
                .padding(
                    horizontal = 14.dp,
                    vertical = 10.dp
                )
                .animateContentSize()
        ) {
            Column {

                Text(
                    text = message.text,
                    color = if (isMe) {
                        Color.White
                    } else {
                        AppColors.TextPrimary
                    },
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeStr,
                        color = if (isMe) {
                            Color.White.copy(alpha = 0.7f)
                        } else {
                            AppColors.TextSecondary.copy(alpha = 0.6f)
                        },
                        fontSize = 10.sp
                    )

                    if (isMe) {
                        Spacer(modifier = Modifier.width(5.dp))

                        Text(
                            text = if (isRead) "✓✓" else "✓",
                            color = if (isRead) {
                                Color(0xFFB3E5FC)
                            } else {
                                Color.White.copy(alpha = 0.7f)
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// =====================================================
// STATUS CHIP
// =====================================================

@Composable
private fun StatusChip(status: String) {
    val (bgColor, textColor) = when (status) {

        CloudClaimRequest.STATUS_APPROVED ->
            Pair(
                AppColors.Sage.copy(alpha = 0.2f),
                AppColors.Sage
            )

        CloudClaimRequest.STATUS_REJECTED ->
            Pair(
                Color(0xFFFFEBEE),
                Color(0xFFC62828)
            )

        CloudClaimRequest.STATUS_COLLECTED ->
            Pair(
                AppColors.Secondary.copy(alpha = 0.2f),
                AppColors.Secondary
            )

        else ->
            Pair(
                AppColors.Border,
                AppColors.TextSecondary
            )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

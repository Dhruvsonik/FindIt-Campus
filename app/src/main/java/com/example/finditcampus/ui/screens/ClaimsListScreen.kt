
package com.example.finditcampus.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.finditcampus.data.model.CloudClaimRequest
import com.example.finditcampus.data.model.UserProfile
import com.example.finditcampus.data.repository.ClaimRequestRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
fun ClaimsListScreen(
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onOpenClaimChat: (String) -> Unit
) {

    val repository = remember {
        ClaimRequestRepository()
    }

    val scope = rememberCoroutineScope()

    var claims by remember {
        mutableStateOf<List<CloudClaimRequest>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val isStaff = userProfile?.role == "STAFF"

    suspend fun loadClaims() {
        isLoading = true
        errorMessage = null

        try {
            claims = if (isStaff) {

                // Staff sees pending claims from their college.
                repository.getPendingClaims()

            } else {

                // Students see both:
                // 1. Claims they submitted.
                // 2. Claims received on items they found.

                val submittedClaims = repository.getMyClaims()
                val receivedClaims = repository.getClaimsAsFinder()

                (submittedClaims + receivedClaims)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt }
            }

        } catch (exception: Exception) {

            errorMessage = exception.message
                ?: "Unable to load claims. Please try again."

        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(userProfile?.role, currentUserId) {
        loadClaims()
    }

    Scaffold { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp)
        ) {

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onBack
            ) {
                Text("← Back")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isStaff) "Manage Item Claims" else "My Item Claims",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isStaff) {
                    "Review pending claims submitted by students."
                } else {
                    "View your submitted claims and claims received for your found items."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (isLoading) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

            } else if (errorMessage != null) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "⚠️",
                            style = MaterialTheme.typography.headlineLarge
                        )

                        Text(
                            text = errorMessage ?: "Something went wrong.",
                            color = MaterialTheme.colorScheme.error
                        )

                        Button(
                            onClick = {
                                scope.launch {
                                    loadClaims()
                                }
                            }
                        ) {
                            Text("Retry")
                        }
                    }
                }

            } else if (claims.isEmpty()) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "💬",
                            style = MaterialTheme.typography.headlineLarge
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No claims found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isStaff) {
                                "There are no pending claims to review."
                            } else {
                                "Your submitted and received claims will appear here."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

            } else {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${claims.size} claim(s)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = {
                            scope.launch {
                                loadClaims()
                            }
                        }
                    ) {
                        Text("Refresh")
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    items(
                        items = claims,
                        key = { it.id }
                    ) { claim ->

                        val isFinder = claim.finderId == currentUserId

                        ClaimCard(
                            claim = claim,
                            isFinder = isFinder,
                            isStaff = isStaff,
                            onClick = {
                                onOpenClaimChat(claim.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClaimCard(
    claim: CloudClaimRequest,
    isFinder: Boolean,
    isStaff: Boolean,
    onClick: () -> Unit
) {

    val statusColor = when (claim.status) {
        CloudClaimRequest.STATUS_APPROVED ->
            MaterialTheme.colorScheme.primary

        CloudClaimRequest.STATUS_REJECTED ->
            MaterialTheme.colorScheme.error

        CloudClaimRequest.STATUS_COLLECTED ->
            MaterialTheme.colorScheme.tertiary

        else ->
            MaterialTheme.colorScheme.secondary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = claim.itemName.ifBlank { "Unknown item" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = claim.status,
                    color = statusColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isStaff) {
                    "Claimant: ${claim.claimantName}"
                } else if (isFinder) {
                    "Someone has claimed your found item"
                } else {
                    "Your claim request"
                },
                style = MaterialTheme.typography.bodyMedium
            )

            if (!isStaff && isFinder) {
                Text(
                    text = "Claimant: ${claim.claimantName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isStaff && !isFinder) {
                Text(
                    text = "Finder: ${claim.finderName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Explanation: ${claim.explanation}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isFinder || isStaff) {
                    "Open to review and chat →"
                } else {
                    "Open conversation →"
                },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

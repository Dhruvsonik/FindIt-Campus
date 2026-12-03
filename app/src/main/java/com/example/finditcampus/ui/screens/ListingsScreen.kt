package com.example.finditcampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.finditcampus.data.model.AIMatchResult
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.data.repository.AIMatchParser
import com.example.finditcampus.data.repository.AIMatchingRepository
import com.example.finditcampus.data.repository.CloudItemReportRepository
import com.example.finditcampus.data.repository.MatchSuggestionRepository
import com.example.finditcampus.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingsScreen(
    repository: CloudItemReportRepository,
    initialFilter: String = "ALL",
    onBack: () -> Unit,
    onItemClick: (CloudItemReport) -> Unit,
    onMatchClick: (
        CloudItemReport,
        CloudItemReport,
        AIMatchResult
    ) -> Unit
) {

    val scope = rememberCoroutineScope()

    val aiRepository = remember {
        AIMatchingRepository()
    }

    val matchRepository = remember {
        MatchSuggestionRepository()
    }

    val currentUserId = remember {
        FirebaseAuth.getInstance().currentUser?.uid
    }

    var reports by remember {
        mutableStateOf<List<CloudItemReport>>(emptyList())
    }

    var selectedFilter by remember(initialFilter) {
        mutableStateOf(initialFilter)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    var matchingReportId by remember {
        mutableStateOf<String?>(null)
    }

    var matchResults by remember {
        mutableStateOf<Map<String, List<AIMatchResult>>>(
            emptyMap()
        )
    }

    var matchErrors by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }

    var completedMatches by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    suspend fun loadReports() {
        isLoading = true
        errorMessage = ""

        try {
            reports = repository.getAllReports()
        } catch (exception: Exception) {
            errorMessage =
                "Unable to load campus listings. Check your connection and try again."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(repository, currentUserId) {
        loadReports()

        val userId = currentUserId

        if (userId != null) {
            val ownLostReports = reports.filter {
                it.type == "LOST" && it.userId == userId
            }

            ownLostReports.forEach { lostItem ->
                try {
                    val savedSuggestions = matchRepository.getSuggestions(lostItem.id)

                    if (savedSuggestions.isNotEmpty()) {
                        matchResults = matchResults + (
                                lostItem.id to savedSuggestions.map { suggestion ->
                                    AIMatchResult(
                                        candidateId = suggestion.candidateId,
                                        confidence = suggestion.confidence,
                                        reason = suggestion.reason
                                    )
                                }
                                )

                        completedMatches = completedMatches + lostItem.id
                    }
                } catch (_: Exception) {}
            }
        }
    }

    val filteredReports = remember(reports, selectedFilter) {
        when (selectedFilter) {
            "LOST" -> reports.filter { it.type == "LOST" }
            "FOUND" -> reports.filter { it.type == "FOUND" }
            else -> reports
        }
    }

    fun findMatches(lostItem: CloudItemReport) {
        if (matchingReportId != null || completedMatches.contains(lostItem.id)) {
            return
        }

        scope.launch {
            matchingReportId = lostItem.id
            matchErrors = matchErrors - lostItem.id

            try {
                val candidates = repository.getFoundCandidates(lostItem)

                if (candidates.isEmpty()) {
                    matchResults = matchResults + (lostItem.id to emptyList())
                    completedMatches = completedMatches + lostItem.id
                    return@launch
                }

                val rawResponse = aiRepository.compareReports(
                    lostItem = lostItem,
                    foundCandidates = candidates
                )

                val parsedResponse = AIMatchParser.parse(
                    rawResponse = rawResponse,
                    validCandidates = candidates
                )

                matchRepository.saveSuggestions(
                    lostItem = lostItem,
                    response = parsedResponse,
                    validCandidates = candidates
                )

                matchResults = matchResults + (lostItem.id to parsedResponse.matches)
                completedMatches = completedMatches + lostItem.id

            } catch (exception: Exception) {
                matchErrors = matchErrors + (
                        lostItem.id to (
                                exception.localizedMessage ?: "Unable to complete AI matching."
                                )
                        )
            } finally {
                matchingReportId = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text(
                text = "← Back",
                color = AppColors.Secondary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(AppColors.Secondary.copy(alpha = 0.15f), RoundedCornerShape(25.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("📋", fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Campus Listings",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Browse lost and found items reported on campus.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EnhancedFilterChip(
                    text = "All",
                    icon = "📋",
                    count = reports.size,
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" }
                )
                EnhancedFilterChip(
                    text = "Lost",
                    icon = "🔍",
                    count = reports.count { it.type == "LOST" },
                    selected = selectedFilter == "LOST",
                    color = Color(0xFFE57373),
                    onClick = { selectedFilter = "LOST" }
                )
                EnhancedFilterChip(
                    text = "Found",
                    icon = "📦",
                    count = reports.count { it.type == "FOUND" },
                    selected = selectedFilter == "FOUND",
                    color = AppColors.Sage,
                    onClick = { selectedFilter = "FOUND" }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredReports.size} item${if (filteredReports.size != 1) "s" else ""} found",
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )

            if (selectedFilter != "ALL") {
                Text(
                    text = "Showing ${selectedFilter.lowercase()} items only",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AppColors.Secondary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading campus listings...", color = AppColors.TextSecondary)
                    }
                }
            }

            errorMessage.isNotEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⚠️", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = errorMessage, color = AppColors.TextSecondary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { scope.launch { loadReports() } },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Secondary)
                        ) {
                            Text("Retry", color = AppColors.White)
                        }
                    }
                }
            }

            filteredReports.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (selectedFilter) {
                                "LOST" -> "🔍"
                                "FOUND" -> "📦"
                                else -> "📭"
                            },
                            fontSize = 48.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when (selectedFilter) {
                                "LOST" -> "No lost items reported"
                                "FOUND" -> "No found items reported"
                                else -> "No items found"
                            },
                            color = AppColors.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (selectedFilter) {
                                "LOST" -> "No one has reported losing anything yet."
                                "FOUND" -> "No found items have been reported."
                                else -> "Try another filter or check back later."
                            },
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(
                        items = filteredReports,
                        key = { report -> report.id }
                    ) { report ->
                        val isOwnLostReport = report.type == "LOST" && report.userId == currentUserId

                        EnhancedItemReportCard(
                            report = report,
                            onClick = { onItemClick(report) },
                            showAiButton = isOwnLostReport,
                            isMatching = matchingReportId == report.id,
                            matchResults = matchResults[report.id].orEmpty(),
                            hasCompletedMatching = report.id in completedMatches,
                            matchError = matchErrors[report.id],
                            candidateReports = reports,
                            onFindMatches = { findMatches(report) },
                            onMatchClick = { candidate, match -> onMatchClick(report, candidate, match) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.EnhancedFilterChip(
    text: String,
    icon: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    color: Color = AppColors.Secondary
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) color.copy(alpha = 0.15f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(if (selected) color else AppColors.Border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 14.sp)
            }

            Text(
                text = text,
                color = if (selected) color else AppColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )

            Text(
                text = count.toString(),
                color = if (selected) color else AppColors.TextSecondary.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun EnhancedItemReportCard(
    report: CloudItemReport,
    onClick: () -> Unit,
    showAiButton: Boolean,
    isMatching: Boolean,
    matchResults: List<AIMatchResult>,
    hasCompletedMatching: Boolean,
    matchError: String?,
    candidateReports: List<CloudItemReport>,
    onFindMatches: () -> Unit,
    onMatchClick: (CloudItemReport, AIMatchResult) -> Unit
) {
    val isLost = report.type == "LOST"
    var imageFailed by remember(report.imageUrl) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            if (!report.imageUrl.isNullOrBlank() && !imageFailed) {
                AsyncImage(
                    model = report.imageUrl,
                    contentDescription = "Photograph of ${report.itemName}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp)),
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(AppColors.Border),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLost) "🔍 No photo" else "📦 No photo",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (report.source == "DEPARTMENT") {
                        Surface(
                            color = AppColors.Sage.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "🏢 Department",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = AppColors.Sage,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isLost) Color(0xFFE57373).copy(alpha = 0.15f) else AppColors.Sage.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (isLost) "LOST" else "FOUND",
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            color = if (isLost) Color(0xFFE57373) else AppColors.Sage,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = report.itemName,
                    color = AppColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = report.description,
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = AppColors.Border)

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DetailChip(icon = "📍", text = report.location)
                    DetailChip(icon = "📅", text = report.date)
                    DetailChip(icon = "📂", text = report.category)
                }

                if (showAiButton) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onFindMatches,
                        enabled = !isMatching && !hasCompletedMatching,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLost) Color(0xFFE57373) else AppColors.Sage,
                            disabledContainerColor = (if (isLost) Color(0xFFE57373) else AppColors.Sage).copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isMatching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AppColors.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Text("Analyzing with AI...")
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (hasCompletedMatching) {
                                        "✓ AI Matches Available"
                                    } else {
                                        "✦ Find Matches with AI"
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("→", fontSize = 16.sp)
                            }
                        }
                    }

                    if (!matchError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = matchError,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }

                    if (hasCompletedMatching) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = AppColors.Border)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "AI Match Suggestions",
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (matchResults.isEmpty()) {
                            Text(
                                text = "No potential matches found. Check again when more found items are reported.",
                                color = AppColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            matchResults.forEach { match ->
                                val candidate = candidateReports.firstOrNull { it.id == match.candidateId }
                                if (candidate != null) {
                                    EnhancedMatchResultCard(
                                        candidate = candidate,
                                        match = match,
                                        onCandidateClick = { onMatchClick(candidate, match) }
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

@Composable
private fun EnhancedMatchResultCard(
    candidate: CloudItemReport,
    match: AIMatchResult,
    onCandidateClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(onClick = onCandidateClick),
        colors = CardDefaults.cardColors(containerColor = AppColors.Background),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = candidate.itemName,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                ConfidenceBadge(confidence = match.confidence)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailChip(icon = "📍", text = "Found at: ${candidate.location}")
                DetailChip(icon = "📅", text = candidate.date)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = match.reason,
                color = AppColors.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Tap to view details →",
                    color = AppColors.Secondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Potential match only. Ownership must be verified.",
                color = AppColors.TextSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: Int) {
    val (bgColor, textColor) = when {
        confidence >= 80 -> Pair(AppColors.Sage.copy(alpha = 0.2f), AppColors.Sage)
        confidence >= 60 -> Pair(Color(0xFFFFB74D).copy(alpha = 0.2f), Color(0xFFF57C00))
        else -> Pair(AppColors.Border, AppColors.TextSecondary)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = "${confidence}% match",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DetailChip(icon: String, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = icon, fontSize = 10.sp)
        Text(
            text = text,
            color = AppColors.TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

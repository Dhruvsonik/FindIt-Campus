
package com.example.finditcampus.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.finditcampus.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIImageSearchScreen(
    userCollege: String,
    onBack: () -> Unit,
    onItemClick: (CloudItemReport) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val aiRepository = remember { AIMatchingRepository() }
    val reportRepository = remember { CloudItemReportRepository() }

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var targetType by remember { mutableStateOf("FOUND") }

    var isSearching by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    var matches by remember {
        mutableStateOf<List<AIMatchResult>>(emptyList())
    }

    var candidateReports by remember {
        mutableStateOf<List<CloudItemReport>>(emptyList())
    }

    var hasSearched by remember { mutableStateOf(false) }
    var showImageSourceDialog by remember { mutableStateOf(false) }

    fun clearPreviousResults() {
        errorMessage = ""
        hasSearched = false
        matches = emptyList()
        candidateReports = emptyList()
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            cameraUri = null
            clearPreviousResults()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraUri != null) {
            selectedUri = cameraUri
            clearPreviousResults()
        } else {
            errorMessage = "Photo capture was cancelled or failed. Please try again."
        }
    }

    fun openCamera() {
        val values = android.content.ContentValues().apply {
            put(
                MediaStore.Images.Media.DISPLAY_NAME,
                "FindItCampus_AI_${System.currentTimeMillis()}.jpg"
            )
            put(
                MediaStore.Images.Media.MIME_TYPE,
                "image/jpeg"
            )
            put(
                MediaStore.Images.Media.DESCRIPTION,
                "Photo for FindIt Campus AI visual search"
            )
        }

        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        )

        if (uri == null) {
            errorMessage = "Could not create a photo file. Please try again."
            return
        }

        cameraUri = uri
        cameraLauncher.launch(uri)
    }

    suspend fun decodeSelectedImage(uri: Uri): Bitmap {
        return withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(
                    context.contentResolver,
                    uri
                )

                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(
                    context.contentResolver,
                    uri
                )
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

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        AppColors.Secondary.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✦",
                    fontSize = 28.sp,
                    color = AppColors.Secondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "AI Visual Search",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Upload a photo of an item to search campus listings using Gemini AI visual recognition.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.Surface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TargetSelectionChip(
                    text = "Look for Found Items",
                    icon = "📦",
                    selected = targetType == "FOUND",
                    color = AppColors.Sage,
                    onClick = {
                        targetType = "FOUND"
                        clearPreviousResults()
                    }
                )

                TargetSelectionChip(
                    text = "Look for Lost Items",
                    icon = "🔍",
                    selected = targetType == "LOST",
                    color = Color(0xFFE57373),
                    onClick = {
                        targetType = "LOST"
                        clearPreviousResults()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clickable {
                    showImageSourceDialog = true
                },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.Surface
            ),
            border = BorderStroke(1.dp, AppColors.Border)
        ) {
            if (selectedUri != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Selected photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "Tap to change photo",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 8.dp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(36.dp)
                            .background(
                                Color.Black.copy(alpha = 0.65f),
                                CircleShape
                            )
                            .clickable {
                                selectedUri = null
                                cameraUri = null
                                clearPreviousResults()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "✦",
                            fontSize = 48.sp,
                            color = AppColors.Secondary.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Tap to add photo for AI search",
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Supports JPG, PNG • Camera or Gallery",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val uri = selectedUri

                if (uri == null) {
                    errorMessage = "Please select an image first."
                    return@Button
                }

                scope.launch {
                    isSearching = true
                    errorMessage = ""
                    hasSearched = false
                    matches = emptyList()
                    candidateReports = emptyList()

                    try {
                        val bitmap = decodeSelectedImage(uri)

                        val reports = withContext(Dispatchers.IO) {
                            reportRepository.getReportsByType(targetType)
                        }

                        candidateReports = reports

                        if (reports.isEmpty()) {
                            errorMessage =
                                "No $targetType reports registered in your campus yet."
                            return@launch
                        }

                        val rawResponse = withContext(Dispatchers.IO) {
                            aiRepository.searchByImage(
                                searchBitmap = bitmap,
                                targetType = targetType,
                                candidates = reports
                            )
                        }

                        val parsed = AIMatchParser.parse(
                            rawResponse = rawResponse,
                            validCandidates = reports
                        )

                        matches = parsed.matches
                        hasSearched = true

                        if (matches.isEmpty()) {
                            errorMessage = ""
                        }
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage
                            ?: "AI image search failed. Please try again."
                    } finally {
                        isSearching = false
                    }
                }
            },
            enabled = !isSearching && selectedUri != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.Secondary
            )
        ) {
            if (isSearching) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Analyzing Image with AI...",
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = if (selectedUri == null) {
                        "✦ Add Photo to Start Search"
                    } else {
                        "✦ Scan & Find Matches →"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showImageSourceDialog) {
            AlertDialog(
                onDismissRequest = {
                    showImageSourceDialog = false
                },
                title = {
                    Text("Add Photo for Search")
                },
                text = {
                    Text("How would you like to add a photo?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showImageSourceDialog = false
                            openCamera()
                        }
                    ) {
                        Text(
                            "Take Photo",
                            color = AppColors.Secondary
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showImageSourceDialog = false
                            imagePicker.launch("image/*")
                        }
                    ) {
                        Text(
                            "Choose from Gallery",
                            color = AppColors.Secondary
                        )
                    }
                }
            )
        }

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (hasSearched) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (matches.isEmpty()) {
                        "No matching items found"
                    } else {
                        "AI Match Results (${matches.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                if (matches.isNotEmpty()) {
                    Text(
                        text = "Sorted by confidence",
                        color = AppColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (matches.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = AppColors.Surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🔍", fontSize = 36.sp)

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No Visual Matches Found",
                            color = AppColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Gemini AI did not find any plausible visual matches among registered $targetType listings. Try a clearer photo or check again later.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(matches) { match ->
                        val report = candidateReports.firstOrNull {
                            it.id == match.candidateId
                        }

                        if (report != null) {
                            EnhancedVisualMatchCard(
                                report = report,
                                match = match,
                                onClick = {
                                    onItemClick(report)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.TargetSelectionChip(
    text: String,
    icon: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) color.copy(alpha = 0.15f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 18.sp)

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = text,
                color = if (selected) color else AppColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EnhancedVisualMatchCard(
    report: CloudItemReport,
    match: AIMatchResult,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                ConfidenceBadge(match.confidence)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${report.category} • ${report.location} • ${report.date}",
                color = AppColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Why this match?",
                color = AppColors.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = match.reason,
                color = AppColors.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap for details →",
                color = AppColors.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: Int) {
    val safeConfidence = confidence.coerceIn(0, 100)

    val (background, foreground) = when {
        safeConfidence >= 80 -> Pair(
            AppColors.Sage.copy(alpha = 0.2f),
            AppColors.Sage
        )

        safeConfidence >= 60 -> Pair(
            Color(0xFFFFB74D).copy(alpha = 0.2f),
            Color(0xFFF57C00)
        )

        else -> Pair(
            AppColors.Border,
            AppColors.TextSecondary
        )
    }

    Surface(
        color = background,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = "$safeConfidence% match",
            color = foreground,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

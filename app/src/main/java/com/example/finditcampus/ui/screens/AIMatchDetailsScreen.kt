package com.example.finditcampus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.finditcampus.data.model.AIMatchResult
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.ui.theme.AppColors

@Composable
fun AIMatchDetailsScreen(
    lostItem: CloudItemReport,
    foundItem: CloudItemReport,
    match: AIMatchResult,
    onBack: () -> Unit
) {
    var showFullImageLost by remember { mutableStateOf(false) }
    var showFullImageFound by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text(
                text = "← Back to listings",
                color = AppColors.Secondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        AppColors.Sage.copy(alpha = 0.15f),
                        RoundedCornerShape(40.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${match.confidence}%",
                    color = AppColors.Sage,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "AI Match Analysis",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "A possible match was identified between these two reports.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.Surface
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AI MATCH CONFIDENCE",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${match.confidence}%",
                    color = AppColors.Sage,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { (match.confidence.coerceIn(0, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    color = AppColors.Sage,
                    trackColor = AppColors.Border
                )

                Spacer(modifier = Modifier.height(10.dp))

                val (levelText, levelColor) = when {
                    match.confidence >= 80 ->
                        Pair("Very High Confidence", AppColors.Sage)

                    match.confidence >= 60 ->
                        Pair("Good Match", Color(0xFFF57C00))

                    match.confidence >= 40 ->
                        Pair("Moderate Match", AppColors.Secondary)

                    else ->
                        Pair("Low Confidence", AppColors.TextSecondary)
                }

                Text(
                    text = levelText,
                    color = levelColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "This score represents the AI's assessment, not a verified probability of ownership.",
                    color = AppColors.TextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        ComparisonSection(
            lostItem = lostItem,
            foundItem = foundItem,
            onLostImageClick = { showFullImageLost = true },
            onFoundImageClick = { showFullImageFound = true }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.Surface
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                AppColors.Secondary.copy(alpha = 0.15f),
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✦",
                            fontSize = 14.sp,
                            color = AppColors.Secondary
                        )
                    }

                    Text(
                        text = "Why did AI suggest this match?",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = match.reason.ifBlank {
                        "No additional explanation was provided."
                    },
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF57C00).copy(alpha = 0.1f)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⚠️", fontSize = 18.sp)

                    Text(
                        text = "Important",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This is an AI-generated suggestion, not confirmation that the found item belongs to you. Verify distinctive features and ownership with the person or department holding the item before proceeding.",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AppColors.Secondary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.Secondary
                )
            ) {
                Text(
                    text = "Back to Listings",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    // Connect this action to the claim/verification flow when implemented.
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Secondary
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💬", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Verification Chat",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    val lostImageUrl = lostItem.imageUrl
    if (showFullImageLost && !lostImageUrl.isNullOrBlank()) {
        FullScreenImageViewer(
            imageUrl = lostImageUrl,
            title = "Lost Item: ${lostItem.itemName}",
            onDismiss = { showFullImageLost = false }
        )
    }

    val foundImageUrl = foundItem.imageUrl
    if (showFullImageFound && !foundImageUrl.isNullOrBlank()) {
        FullScreenImageViewer(
            imageUrl = foundImageUrl,
            title = "Found Item: ${foundItem.itemName}",
            onDismiss = { showFullImageFound = false }
        )
    }
}

@Composable
private fun ComparisonSection(
    lostItem: CloudItemReport,
    foundItem: CloudItemReport,
    onLostImageClick: () -> Unit,
    onFoundImageClick: () -> Unit
) {
    Column {
        Text(
            text = "Side-by-Side Comparison",
            color = AppColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ComparisonCard(
                title = "YOUR LOST ITEM",
                report = lostItem,
                accentColor = Color(0xFFE57373),
                onImageClick = onLostImageClick
            )

            ComparisonCard(
                title = "POSSIBLE FOUND MATCH",
                report = foundItem,
                accentColor = AppColors.Sage,
                onImageClick = onFoundImageClick
            )
        }
    }
}

@Composable
private fun RowScope.ComparisonCard(
    title: String,
    report: CloudItemReport,
    accentColor: Color,
    onImageClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .weight(1f),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.Border)
                    .clickable(onClick = onImageClick),
                contentAlignment = Alignment.Center
            ) {
                if (!report.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = report.imageUrl,
                        contentDescription = "Photograph of ${report.itemName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = "No photograph available",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = report.itemName,
                color = AppColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = report.category,
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = AppColors.Border
            )

            ComparisonDetail("Description", report.description)
            ComparisonDetail("Location", report.location)
            ComparisonDetail("Date", report.date)

            ComparisonDetail(
                title = "Reported by",
                value = if (report.source == "DEPARTMENT") {
                    "Lost & Found Department"
                } else {
                    report.ownerName.ifBlank { "Campus student" }
                }
            )
        }
    }
}

@Composable
private fun ComparisonDetail(
    title: String,
    value: String
) {
    Column(
        modifier = Modifier.padding(bottom = 12.dp)
    ) {
        Text(
            text = title,
            color = AppColors.TextSecondary,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = value.ifBlank { "Not provided" },
            color = AppColors.TextPrimary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun FullScreenImageViewer(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = title,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .clickable { onDismiss() },
            contentScale = ContentScale.Fit
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        Color.White.copy(alpha = 0.2f),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
                )
            }
        }
    }
}


package com.example.finditcampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.ui.theme.AppColors

@Composable
fun ItemDetailsScreen(
    report: CloudItemReport,
    onBack: () -> Unit,
    onClaimClick: (() -> Unit)? = null,
    onOpenChat: (() -> Unit)? = null,
    onOpenAISearch: (() -> Unit)? = null
) {
    val isLost = report.type == "LOST"

    var showClaimDialog by remember { mutableStateOf(false) }
    var showFullImage by remember { mutableStateOf(false) }

    var imageLoading by remember(report.imageUrl) {
        mutableStateOf(!report.imageUrl.isNullOrBlank())
    }

    var imageFailed by remember(report.imageUrl) {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {

        TextButton(onClick = onBack) {
            Text(
                text = "← Back to listings",
                color = AppColors.Secondary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    AppColors.Surface,
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {

            // Item photograph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.Border),
                contentAlignment = Alignment.Center
            ) {

                if (!report.imageUrl.isNullOrBlank() && !imageFailed) {

                    AsyncImage(
                        model = report.imageUrl,
                        contentDescription = "Photograph of ${report.itemName}",
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                showFullImage = true
                            },
                        contentScale = ContentScale.Crop,
                        onLoading = {
                            imageLoading = true
                        },
                        onSuccess = {
                            imageLoading = false
                        },
                        onError = {
                            imageLoading = false
                            imageFailed = true
                        }
                    )

                    if (imageLoading) {
                        CircularProgressIndicator(
                            color = AppColors.Secondary
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "Tap to enlarge",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            )
                        )
                    }

                } else {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (imageFailed) "⚠️" else "📦",
                            fontSize = 48.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (imageFailed) {
                                "Unable to load photograph"
                            } else {
                                "No photograph available"
                            },
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Status badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isLost) {
                    Color(0xFFE57373).copy(alpha = 0.15f)
                } else {
                    AppColors.Sage.copy(alpha = 0.15f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 14.dp,
                        vertical = 7.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLost) "🔍" else "📦",
                        fontSize = 14.sp
                    )

                    Text(
                        text = if (isLost) "LOST ITEM" else "FOUND ITEM",
                        color = if (isLost) {
                            Color(0xFFE57373)
                        } else {
                            AppColors.Sage
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = report.itemName,
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryChip(
                    text = report.category,
                    color = AppColors.Secondary
                )

                if (report.source == "DEPARTMENT") {
                    CategoryChip(
                        text = "Department Inventory",
                        color = AppColors.Sage
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalDivider(color = AppColors.Border)

            Spacer(modifier = Modifier.height(18.dp))

            DetailSection(
                title = "Description",
                value = report.description,
                icon = "📝"
            )

            Spacer(modifier = Modifier.height(18.dp))

            DetailSection(
                title = if (isLost) "Last seen location" else "Found at",
                value = report.location,
                icon = "📍"
            )

            Spacer(modifier = Modifier.height(18.dp))

            DetailSection(
                title = if (isLost) "Date lost" else "Date found",
                value = report.date,
                icon = "📅"
            )

            Spacer(modifier = Modifier.height(18.dp))

            DetailSection(
                title = "Reported by",
                value = when (report.source) {
                    "DEPARTMENT" -> "Lost & Found Department"
                    else -> report.ownerName.ifBlank {
                        "Campus student"
                    }
                },
                icon = "👤"
            )

            Spacer(modifier = Modifier.height(18.dp))

            DetailSection(
                title = "College / Campus",
                value = report.college.ifBlank {
                    "Indian Institute of Technology (IIT) Bombay"
                },
                icon = "🎓"
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            if (!isLost && report.source == "STUDENT") {

                Button(
                    onClick = {
                        showClaimDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Secondary,
                        contentColor = Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🤝", fontSize = 18.sp)

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "Claim This Item",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

            } else if (isLost) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFE57373).copy(alpha = 0.1f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🔍", fontSize = 24.sp)

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "This item is reported lost",
                            color = Color(0xFFE57373),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "If you find this item, please help reunite it with its owner by reporting it as found.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }

            } else {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = AppColors.Sage.copy(alpha = 0.1f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🏢", fontSize = 24.sp)

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Held by Department",
                            color = AppColors.Sage,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "This item is held by the Lost & Found Department. Contact the department to verify ownership and arrange collection.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Help card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.Surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Need Help?",
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HelpAction(
                        icon = "💬",
                        title = "Open Chat",
                        subtitle = "Talk with finder/loser",
                        color = AppColors.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onOpenChat?.invoke()
                        }
                    )

                    HelpAction(
                        icon = "✦",
                        title = "AI Search",
                        subtitle = "Find similar items",
                        color = Color(0xFF64B5F6),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onOpenAISearch?.invoke()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // Full-screen image viewer
    if (showFullImage && !report.imageUrl.isNullOrBlank()) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = report.imageUrl,
                contentDescription = "Full size: ${report.itemName}",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .clickable {
                        showFullImage = false
                    },
                contentScale = ContentScale.Fit
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .background(
                        Color.White.copy(alpha = 0.2f),
                        CircleShape
                    )
                    .clickable {
                        showFullImage = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "✕",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Claim information dialog
    if (showClaimDialog) {

        AlertDialog(
            onDismissRequest = {
                showClaimDialog = false
            },
            title = {
                Text("Claim This Item")
            },
            text = {
                Column {
                    Text(
                        text = "To claim this item, you'll need to:",
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "1. Provide a detailed explanation of why this item belongs to you\n2. Include unique identifying features (serial numbers, marks, contents)\n3. Wait for the finder to verify your claim\n4. Coordinate collection once approved",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary,
                        lineHeight = 20.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClaimDialog = false
                        onClaimClick?.invoke()
                    }
                ) {
                    Text(
                        text = "Start Claim Process",
                        color = AppColors.Secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClaimDialog = false
                    }
                ) {
                    Text(
                        "Cancel",
                        color = AppColors.TextSecondary
                    )
                }
            }
        )
    }
}

@Composable
fun DetailSection(
    title: String,
    value: String,
    icon: String = ""
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon.isNotBlank()) {
                Text(
                    text = icon,
                    fontSize = 14.sp
                )
            }

            Text(
                text = title,
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = value.ifBlank { "Not provided" },
            color = AppColors.TextPrimary,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
fun CategoryChip(
    text: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 6.dp
            )
        )
    }
}

@Composable
fun HelpAction(
    icon: String,
    title: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable {
            onClick()
        },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Background
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color.copy(alpha = 0.15f),
                        RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                color = AppColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                color = AppColors.TextSecondary,
                fontSize = 10.sp
            )
        }
    }
}

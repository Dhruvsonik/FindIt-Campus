package com.example.finditcampus.ui.screens

import android.os.Build
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.finditcampus.data.model.ItemType
import com.example.finditcampus.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportItemScreen(
    itemType: ItemType,
    onBack: () -> Unit,
    isSubmitting: Boolean = false,
    onSubmit: (
        itemName: String,
        category: String,
        description: String,
        location: String,
        date: String,
        imageUri: Uri?
    ) -> Unit
) {
    val context = LocalContext.current
    var itemName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var errorMessage by remember { mutableStateOf("") }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isLost = itemType == ItemType.LOST

    val datePickerState = rememberDatePickerState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            imageUri = uri
            errorMessage = ""
        }
    }

    val cameraUri = remember {
        mutableStateOf<Uri?>(null)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->

        val capturedUri = cameraUri.value

        if (success && capturedUri != null) {
            imageUri = capturedUri
            errorMessage = ""
        } else {
            capturedUri?.let {
                context.contentResolver.delete(it, null, null)
            }

            errorMessage = "Photo capture was cancelled or failed. Please try again."
        }

        cameraUri.value = null
    }

    fun openCamera() {
        try {
            val contentValues = android.content.ContentValues().apply {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "FindItCampus_${System.currentTimeMillis()}.jpg"
                )
                put(
                    MediaStore.Images.Media.MIME_TYPE,
                    "image/jpeg"
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "Pictures/FindItCampus"
                    )
                }
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )

            if (uri != null) {
                cameraUri.value = uri
                cameraLauncher.launch(uri)
            } else {
                errorMessage = "Unable to create a photo file."
            }

        } catch (exception: Exception) {
            errorMessage = exception.localizedMessage
                ?: "Unable to open the camera."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openCamera()
        } else {
            errorMessage = "Camera permission is required to take photos."
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                            formatter.timeZone = TimeZone.getTimeZone("UTC")
                            date = formatter.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = AppColors.Secondary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = AppColors.TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text(
                text = "← Back",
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
                    .size(60.dp)
                    .background(
                        if (isLost) Color(0xFFE57373).copy(alpha = 0.15f) else AppColors.Sage.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = if (isLost) "🔍" else "📦", fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isLost) "Report Lost Item" else "Report Found Item",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isLost)
                    "Tell us about the item you've misplaced."
                else
                    "Help someone reunite with their missing belonging.",
                color = AppColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        ReportTextField(
            value = itemName,
            onValueChange = { itemName = it; errorMessage = "" },
            label = "Item name *",
            placeholder = "e.g. Black Samsung headphones"
        )

        Spacer(modifier = Modifier.height(16.dp))

        ReportTextField(
            value = category,
            onValueChange = { category = it; errorMessage = "" },
            label = "Category *",
            placeholder = "e.g. Electronics, ID Card, Books, Keys, Wallet"
        )

        Spacer(modifier = Modifier.height(16.dp))

        ReportTextField(
            value = description,
            onValueChange = { description = it; errorMessage = "" },
            label = "Description *",
            placeholder = "Describe the item: color, brand, unique features, contents...",
            minLines = 4
        )

        Spacer(modifier = Modifier.height(16.dp))

        ReportTextField(
            value = location,
            onValueChange = { location = it; errorMessage = "" },
            label = "Campus location *",
            placeholder = "e.g. Library, Block 12, Cafeteria, Parking Lot A"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Date selection
        Column {
            Text(
                text = if (isLost) "Date lost *" else "Date found *",
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = date,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                enabled = false,
                placeholder = { Text("Tap to select date") },
                trailingIcon = {
                    Text(
                        text = "📅",
                        modifier = Modifier
                            .clickable { showDatePicker = true }
                            .padding(8.dp)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = AppColors.Border,
                    disabledTextColor = AppColors.TextPrimary,
                    disabledContainerColor = AppColors.Surface,
                    disabledPlaceholderColor = AppColors.TextSecondary
                )
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Image section with enhanced UI
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Item photograph",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "Optional",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Photo preview area
            AnimatedVisibility(visible = imageUri != null, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.animateContentSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AppColors.Border),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = "Selected Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onError = { imageUri = null }
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                    .clickable { imageUri = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✕", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Tap to change or remove photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                }
            }

            // Photo picker buttons
            if (imageUri == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showImageSourceDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Border)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("📷", fontSize = 24.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Take Photo",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Border)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("🖼️", fontSize = 24.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose from Gallery",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showImageSourceDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Border)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("📷", fontSize = 20.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Retake Photo",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Border)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("🖼️", fontSize = 20.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose Another",
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Adding a photo is optional, but it can significantly help identify the item and improve AI matching.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }

        // Image source dialog
        if (showImageSourceDialog) {
            AlertDialog(
                onDismissRequest = {
                    showImageSourceDialog = false
                },
                title = {
                    Text("Add Photo")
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

        if (errorMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = {
                errorMessage = when {
                    itemName.isBlank() ->
                        "Please enter the item name."

                    category.isBlank() ->
                        "Please enter the item category."

                    description.isBlank() ->
                        "Please describe the item."

                    location.isBlank() ->
                        "Please enter where the item was lost or found."

                    date.isBlank() ->
                        "Please enter the date."

                    else -> ""
                }

                if (errorMessage.isBlank() && !isSubmitting) {
                    onSubmit(
                        itemName.trim(),
                        category.trim(),
                        description.trim(),
                        location.trim(),
                        date.trim(),
                        imageUri
                    )
                }
            },
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isLost) Color(0xFFE57373) else AppColors.Sage
            )
        ) {
            if (isSubmitting) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = AppColors.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Uploading report...", color = AppColors.White)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLost) {
                            "Submit Lost Report"
                        } else {
                            "Submit Found Report"
                        },
                        color = AppColors.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("→", color = AppColors.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ReportTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLines: Int = 1
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = AppColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder) },
            minLines = minLines,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.Secondary,
                unfocusedBorderColor = AppColors.Border,
                focusedContainerColor = AppColors.Surface,
                unfocusedContainerColor = AppColors.Surface
            )
        )
    }
}

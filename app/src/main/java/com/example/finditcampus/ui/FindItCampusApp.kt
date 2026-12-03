
package com.example.finditcampus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.finditcampus.data.model.AIMatchResult
import com.example.finditcampus.data.model.CloudItemReport
import com.example.finditcampus.data.model.ItemType
import com.example.finditcampus.data.model.UserProfile
import com.example.finditcampus.data.model.UserRole
import com.example.finditcampus.data.remote.CloudinaryUploader
import com.example.finditcampus.data.repository.AuthRepository
import com.example.finditcampus.data.repository.ClaimRequestRepository
import com.example.finditcampus.data.repository.CloudItemReportRepository
import com.example.finditcampus.ui.screens.AIImageSearchScreen
import com.example.finditcampus.ui.screens.AIMatchDetailsScreen
import com.example.finditcampus.ui.screens.AuthScreen
import com.example.finditcampus.ui.screens.ClaimChatScreen
import com.example.finditcampus.ui.screens.ClaimsListScreen
import com.example.finditcampus.ui.screens.ItemDetailsScreen
import com.example.finditcampus.ui.screens.ListingsScreen
import com.example.finditcampus.ui.screens.OnboardingScreen
import com.example.finditcampus.ui.screens.ReportItemScreen
import com.example.finditcampus.ui.screens.RoleSelectionScreen
import com.example.finditcampus.ui.screens.SplashScreen
import com.example.finditcampus.ui.screens.StaffDashboard
import com.example.finditcampus.ui.screens.StudentDashboard
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FindItCampusApp() {

    val context = LocalContext.current

    val cloudRepository = remember {
        CloudItemReportRepository()
    }

    val authRepository = remember {
        AuthRepository()
    }

    val claimRepository = remember {
        ClaimRequestRepository()
    }

    val scope = rememberCoroutineScope()

    var userProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    var selectedReport by remember {
        mutableStateOf<CloudItemReport?>(null)
    }

    var selectedLostReport by remember {
        mutableStateOf<CloudItemReport?>(null)
    }

    var selectedMatchResult by remember {
        mutableStateOf<AIMatchResult?>(null)
    }

    var selectedClaimId by remember {
        mutableStateOf<String?>(null)
    }

    // Claim submission state
    var showClaimForm by remember {
        mutableStateOf(false)
    }

    var claimExplanation by remember {
        mutableStateOf("")
    }

    var isSubmittingClaim by remember {
        mutableStateOf(false)
    }

    var claimErrorMessage by remember {
        mutableStateOf("")
    }

    var showClaimResult by remember {
        mutableStateOf(false)
    }

    var claimResultMessage by remember {
        mutableStateOf("")
    }

    // Navigation stack
    val navStack = remember {
        mutableStateListOf("splash")
    }

    val currentScreen = navStack.lastOrNull() ?: "onboarding"

    var selectedRole by remember {
        mutableStateOf(UserRole.STUDENT)
    }

    var selectedItemType by remember {
        mutableStateOf(ItemType.LOST)
    }

    var listingsFilter by remember {
        mutableStateOf("ALL")
    }

    var isStaffReporting by remember {
        mutableStateOf(false)
    }

    var showReportSuccess by remember {
        mutableStateOf(false)
    }

    var reportSaveError by remember {
        mutableStateOf(false)
    }

    var sessionRestoreError by remember {
        mutableStateOf(false)
    }

    var isSubmittingReport by remember {
        mutableStateOf(false)
    }

    var reportSaveErrorMessage by remember {
        mutableStateOf(
            "Something went wrong while saving your report. Please try again."
        )
    }

    fun navigateTo(screen: String) {
        if (navStack.lastOrNull() != screen) {
            navStack.add(screen)
        }
    }

    fun navigateBack() {
        if (navStack.size > 1) {
            navStack.removeAt(navStack.size - 1)
        }
    }

    fun setRootScreen(screen: String) {
        navStack.clear()
        navStack.add(screen)
    }

    // System Back Handler
    val rootScreens = setOf(
        "splash",
        "onboarding",
        "student_dashboard",
        "staff_dashboard"
    )

    val canGoBack = navStack.size > 1 &&
            !rootScreens.contains(currentScreen)

    BackHandler(enabled = canGoBack) {
        navigateBack()
    }

    // Session restoration
    LaunchedEffect(Unit) {

        delay(300)

        try {
            if (authRepository.isLoggedIn()) {

                val profile = authRepository.getCurrentUserProfile()
                userProfile = profile

                if (profile != null) {

                    val role = if (profile.role == "STAFF") {
                        UserRole.STAFF
                    } else {
                        UserRole.STUDENT
                    }

                    selectedRole = role

                    setRootScreen(
                        if (role == UserRole.STUDENT) {
                            "student_dashboard"
                        } else {
                            "staff_dashboard"
                        }
                    )

                } else {
                    setRootScreen("onboarding")
                }

            } else {
                setRootScreen("onboarding")
            }

        } catch (exception: Exception) {
            setRootScreen("onboarding")
            sessionRestoreError = true
        }
    }

    fun logout() {
        authRepository.signOut()
        userProfile = null
        selectedRole = UserRole.STUDENT
        setRootScreen("role_selection")
    }

    when (currentScreen) {

        "splash" -> {
            SplashScreen()
        }

        "onboarding" -> {
            OnboardingScreen(
                onGetStarted = {
                    navigateTo("role_selection")
                }
            )
        }

        "role_selection" -> {
            RoleSelectionScreen(
                onRoleSelected = { role ->
                    selectedRole = role
                    navigateTo("auth")
                },
                onBack = {
                    navigateBack()
                }
            )
        }

        "auth" -> {
            AuthScreen(
                role = selectedRole,
                onBack = {
                    navigateBack()
                },
                onAuthenticated = { role ->
                    selectedRole = role

                    scope.launch {
                        userProfile =
                            authRepository.getCurrentUserProfile()

                        setRootScreen(
                            if (role == UserRole.STUDENT) {
                                "student_dashboard"
                            } else {
                                "staff_dashboard"
                            }
                        )
                    }
                }
            )
        }

        "student_dashboard" -> {
            StudentDashboard(
                userProfile = userProfile,
                onLogout = {
                    logout()
                },
                onReportLost = {
                    isStaffReporting = false
                    selectedItemType = ItemType.LOST
                    navigateTo("report_item")
                },
                onReportFound = {
                    isStaffReporting = false
                    selectedItemType = ItemType.FOUND
                    navigateTo("report_item")
                },
                onViewLostItems = {
                    listingsFilter = "LOST"
                    navigateTo("listings")
                },
                onViewFoundItems = {
                    listingsFilter = "FOUND"
                    navigateTo("listings")
                },
                onViewAllListings = {
                    listingsFilter = "ALL"
                    navigateTo("listings")
                },
                onOpenImageSearch = {
                    navigateTo("ai_image_search")
                },
                onOpenClaimsChat = {
                    navigateTo("claims_list")
                }
            )
        }

        "staff_dashboard" -> {
            StaffDashboard(
                userProfile = userProfile,
                onLogout = {
                    logout()
                },
                onAddStaffItem = {
                    isStaffReporting = true
                    selectedItemType = ItemType.FOUND
                    navigateTo("report_item")
                },
                onViewListings = {
                    listingsFilter = "ALL"
                    navigateTo("listings")
                },
                onManageClaims = {
                    navigateTo("claims_list")
                }
            )
        }

        "ai_image_search" -> {
            AIImageSearchScreen(
                userCollege = userProfile?.college.orEmpty(),
                onBack = {
                    navigateBack()
                },
                onItemClick = { report ->
                    selectedReport = report
                    navigateTo("item_details")
                }
            )
        }

        "claims_list" -> {
            ClaimsListScreen(
                userProfile = userProfile,
                onBack = {
                    navigateBack()
                },
                onOpenClaimChat = { claimId ->
                    selectedClaimId = claimId
                    navigateTo("claim_chat")
                }
            )
        }

        "claim_chat" -> {
            selectedClaimId?.let { claimId ->

                ClaimChatScreen(
                    claimId = claimId,
                    currentUserProfile = userProfile,
                    onBack = {
                        navigateBack()
                    }
                )

            } ?: run {
                navigateBack()
            }
        }

        "listings" -> {
            ListingsScreen(
                repository = cloudRepository,
                initialFilter = listingsFilter,
                onBack = {
                    navigateBack()
                },
                onItemClick = { report ->
                    selectedReport = report
                    navigateTo("item_details")
                },
                onMatchClick = { lostItem, foundItem, match ->
                    selectedLostReport = lostItem
                    selectedReport = foundItem
                    selectedMatchResult = match
                    navigateTo("ai_match_details")
                }
            )
        }

        "item_details" -> {
            selectedReport?.let { report ->

                ItemDetailsScreen(
                    report = report,
                    onBack = {
                        navigateBack()
                    },
                    onClaimClick = {
                        claimExplanation = ""
                        claimErrorMessage = ""
                        showClaimForm = true
                    },
                    onOpenChat = {
                        navigateTo("claims_list")
                    },
                    onOpenAISearch = {
                        navigateTo("ai_image_search")
                    }
                )
            }
        }

        "ai_match_details" -> {

            val lostItem = selectedLostReport
            val foundItem = selectedReport
            val match = selectedMatchResult

            if (
                lostItem != null &&
                foundItem != null &&
                match != null
            ) {
                AIMatchDetailsScreen(
                    lostItem = lostItem,
                    foundItem = foundItem,
                    match = match,
                    onBack = {
                        navigateBack()
                    }
                )
            } else {
                navigateBack()
            }
        }

        "report_item" -> {
            ReportItemScreen(
                itemType = selectedItemType,
                isSubmitting = isSubmittingReport,
                onBack = {
                    if (!isSubmittingReport) {
                        navigateBack()
                    }
                },
                onSubmit = {
                        name,
                        category,
                        description,
                        location,
                        date,
                        imageUri ->

                    if (!isSubmittingReport) {

                        scope.launch {

                            isSubmittingReport = true

                            try {

                                val firebaseUser =
                                    FirebaseAuth.getInstance().currentUser
                                        ?: throw IllegalStateException(
                                            "Please log in again."
                                        )

                                val uploadedImageUrl = imageUri?.let { uri ->
                                    CloudinaryUploader.uploadImage(
                                        context = context,
                                        imageUri = uri
                                    )
                                }

                                val profileName =
                                    userProfile?.name?.ifBlank {
                                        "Campus User"
                                    } ?: "Campus User"

                                val college =
                                    userProfile?.college?.ifBlank {
                                        "Indian Institute of Technology (IIT) Bombay"
                                    } ?: "Indian Institute of Technology (IIT) Bombay"

                                val report = CloudItemReport(
                                    itemName = name,
                                    category = category,
                                    description = description,
                                    location = location,
                                    date = date,
                                    imageUrl = uploadedImageUrl,
                                    type = selectedItemType.name,
                                    college = college,
                                    userId = firebaseUser.uid,
                                    ownerName = if (isStaffReporting) {
                                        "Department Staff ($profileName)"
                                    } else {
                                        profileName
                                    },
                                    source = if (isStaffReporting) {
                                        "DEPARTMENT"
                                    } else {
                                        "STUDENT"
                                    }
                                )

                                cloudRepository.submitReport(report)

                                navigateBack()
                                showReportSuccess = true

                            } catch (exception: Exception) {

                                reportSaveErrorMessage =
                                    exception.message
                                        ?: "Something went wrong. Please try again."

                                reportSaveError = true

                            } finally {
                                isSubmittingReport = false
                            }
                        }
                    }
                }
            )
        }
    }

    // Claim submission form
    if (showClaimForm) {

        AlertDialog(
            onDismissRequest = {
                if (!isSubmittingClaim) {
                    showClaimForm = false
                }
            },
            title = {
                Text("Submit Claim Request")
            },
            text = {
                Column {

                    Text(
                        text = "Explain why this item belongs to you. Include identifying details that can help verify ownership.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = claimExplanation,
                        onValueChange = {
                            if (it.length <= 1000) {
                                claimExplanation = it
                                claimErrorMessage = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSubmittingClaim,
                        minLines = 4,
                        maxLines = 6,
                        label = {
                            Text("Ownership explanation")
                        },
                        placeholder = {
                            Text(
                                "Describe unique marks, serial numbers, contents, or other details..."
                            )
                        },
                        supportingText = {
                            Text(
                                "${claimExplanation.length}/1000 characters. Minimum 10 characters."
                            )
                        },
                        isError = claimErrorMessage.isNotBlank()
                    )

                    if (claimErrorMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = claimErrorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (isSubmittingClaim) {
                        Spacer(modifier = Modifier.height(12.dp))

                        CircularProgressIndicator()
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmittingClaim &&
                            claimExplanation.trim().length in 10..1000,
                    onClick = {

                        val report = selectedReport

                        if (report == null) {
                            claimErrorMessage =
                                "The selected item could not be found."
                            return@Button
                        }

                        scope.launch {

                            isSubmittingClaim = true
                            claimErrorMessage = ""

                            try {

                                claimRepository.submitClaim(
                                    itemReportId = report.id,
                                    explanation = claimExplanation.trim()
                                )

                                showClaimForm = false

                                claimResultMessage =
                                    "Your claim request has been submitted successfully. You can check its status from the Claims section."

                                showClaimResult = true

                            } catch (exception: Exception) {

                                claimErrorMessage =
                                    exception.message
                                        ?: "Unable to submit your claim. Please try again."

                            } finally {
                                isSubmittingClaim = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (isSubmittingClaim) {
                            "Submitting..."
                        } else {
                            "Submit Claim"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSubmittingClaim,
                    onClick = {
                        showClaimForm = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Claim submission result
    if (showClaimResult) {

        AlertDialog(
            onDismissRequest = {
                showClaimResult = false
            },
            title = {
                Text("Claim Submitted")
            },
            text = {
                Text(claimResultMessage)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClaimResult = false
                    }
                ) {
                    Text("Continue")
                }
            }
        )
    }

    // Report success dialog
    if (showReportSuccess) {

        AlertDialog(
            onDismissRequest = {
                showReportSuccess = false
            },
            title = {
                Text("Report submitted!")
            },
            text = {
                Text(
                    if (selectedItemType == ItemType.LOST) {
                        "Your lost item report has been saved successfully."
                    } else {
                        "Your found item report has been saved successfully."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReportSuccess = false
                    }
                ) {
                    Text("Continue")
                }
            }
        )
    }

    // Report error dialog
    if (reportSaveError) {

        AlertDialog(
            onDismissRequest = {
                reportSaveError = false
            },
            title = {
                Text("Unable to save report")
            },
            text = {
                Text(reportSaveErrorMessage)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reportSaveError = false
                    }
                ) {
                    Text("Okay")
                }
            }
        )
    }

    // Session restoration error
    if (sessionRestoreError) {

        AlertDialog(
            onDismissRequest = {
                sessionRestoreError = false
            },
            title = {
                Text("Unable to verify session")
            },
            text = {
                Text(
                    "We couldn't verify your previous login. Please check your internet connection and log in again."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sessionRestoreError = false
                    }
                ) {
                    Text("Continue")
                }
            }
        )
    }
}

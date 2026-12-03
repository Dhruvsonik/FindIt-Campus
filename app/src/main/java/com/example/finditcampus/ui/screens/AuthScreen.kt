
package com.example.finditcampus.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.finditcampus.data.model.PREDEFINED_COLLEGES
import com.example.finditcampus.data.model.UserRole
import com.example.finditcampus.data.repository.AuthRepository
import com.example.finditcampus.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    role: UserRole,
    onBack: () -> Unit,
    onAuthenticated: (UserRole) -> Unit
) {
    val isStaff = role == UserRole.STAFF

    val authRepository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()

    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var selectedCollege by remember {
        mutableStateOf(PREDEFINED_COLLEGES.firstOrNull().orEmpty())
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 20.dp)
    ) {

        TextButton(
            onClick = onBack,
            enabled = !isLoading
        ) {
            Text(
                text = "←  Back",
                color = AppColors.TextSecondary,
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(25.dp))

        // Animated logo
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(AppColors.Secondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⌕",
                    color = Color.White,
                    fontSize = 50.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "FINDIT",
                color = AppColors.TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            )

            Text(
                text = "CAMPUS",
                color = AppColors.Secondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp
            )
        }

        Spacer(Modifier.height(30.dp))

        // Title section
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    isStaff -> "Staff Login"
                    isLogin -> "Welcome back!"
                    else -> "Create account"
                },
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = when {
                    isStaff ->
                        "Sign in with your department-provided credentials."
                    isLogin ->
                        "Sign in to continue finding what matters."
                    else ->
                        "Join your campus community today."
                },
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(28.dp))

        // Student login/signup tabs
        if (!isStaff) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Border, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                AuthTab(
                    text = "Login",
                    selected = isLogin,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!isLoading) {
                        isLogin = true
                        errorMessage = ""
                        successMessage = ""
                    }
                }

                AuthTab(
                    text = "Sign Up",
                    selected = !isLogin,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!isLoading) {
                        isLogin = false
                        errorMessage = ""
                        successMessage = ""
                    }
                }
            }

            Spacer(Modifier.height(25.dp))
        }

        // Student registration fields
        if (!isStaff && !isLogin) {
            AnimatedVisibility(visible = !isStaff && !isLogin, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                Column {
                    AuthTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorMessage = ""
                            successMessage = ""
                        },
                        label = "Full Name",
                        placeholder = "Enter your full name",
                        keyboardType = KeyboardType.Text,
                        enabled = !isLoading,
                        icon = "👤"
                    )

                    Spacer(Modifier.height(17.dp))

                    Text(
                        text = "Select your College / University",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    if (PREDEFINED_COLLEGES.isEmpty()) {
                        Text(
                            text = "No colleges are configured yet. Please contact the app administrator.",
                            color = Color(0xFFB44538),
                            fontSize = 12.sp
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = {
                            if (!isLoading && PREDEFINED_COLLEGES.isNotEmpty()) {
                                dropdownExpanded = !dropdownExpanded
                            }
                        }
                    ) {
                        OutlinedTextField(
                            value = selectedCollege,
                            onValueChange = {},
                            readOnly = true,
                            enabled = !isLoading && PREDEFINED_COLLEGES.isNotEmpty(),
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = dropdownExpanded
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                ),
                            shape = RoundedCornerShape(13.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AppColors.Secondary,
                                unfocusedBorderColor = AppColors.Border,
                                focusedContainerColor = AppColors.Surface,
                                unfocusedContainerColor = AppColors.Surface,
                                focusedTextColor = AppColors.TextPrimary,
                                unfocusedTextColor = AppColors.TextPrimary,
                                cursorColor = AppColors.Secondary
                            ),
                            label = { Text("College", color = AppColors.TextSecondary, fontSize = 12.sp) }
                        )

                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = {
                                dropdownExpanded = false
                            }
                        ) {
                            PREDEFINED_COLLEGES.forEach { collegeName ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = collegeName,
                                            fontSize = 13.sp,
                                            fontWeight = if (
                                                selectedCollege == collegeName
                                            ) FontWeight.Bold else FontWeight.Normal,
                                            color = AppColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedCollege = collegeName
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(17.dp))
        }

        // Email
        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                errorMessage = ""
                successMessage = ""
            },
            label = if (isStaff) {
                "Staff Email Address"
            } else {
                "Email Address"
            },
            placeholder = if (isStaff) {
                "staff.name@gmail.com"
            } else {
                "example@email.com"
            },
            keyboardType = KeyboardType.Email,
            enabled = !isLoading,
            icon = "📧"
        )

        Spacer(Modifier.height(17.dp))

        // Password
        Column {
            Text(
                text = "Password",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = ""
                    successMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                placeholder = { Text("Enter your password") },
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                trailingIcon = {
                    Text(
                        text = if (passwordVisible) "Hide" else "Show",
                        color = AppColors.Secondary,
                        modifier = Modifier
                            .clickable {
                                if (!isLoading) {
                                    passwordVisible = !passwordVisible
                                }
                            }
                            .padding(8.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Secondary,
                    unfocusedBorderColor = AppColors.Border,
                    focusedContainerColor = AppColors.Surface,
                    unfocusedContainerColor = AppColors.Surface,
                    focusedTextColor = AppColors.TextPrimary,
                    unfocusedTextColor = AppColors.TextPrimary,
                    cursorColor = AppColors.Secondary
                )
            )
        }

        // Password strength indicator (for signup)
        if (!isStaff && !isLogin && password.isNotEmpty()) {
            PasswordStrengthIndicator(password = password)
        }

        Spacer(Modifier.height(8.dp))

        // Forgot password
        if (isLogin) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Forgot password?",
                    color = AppColors.Secondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(enabled = !isLoading) {
                        errorMessage = ""
                        successMessage = ""

                        val normalizedEmail = email.trim().lowercase()

                        if (!android.util.Patterns.EMAIL_ADDRESS
                                .matcher(normalizedEmail).matches()
                        ) {
                            errorMessage = "Enter a valid email address first."
                        } else {
                            scope.launch {
                                isLoading = true

                                try {
                                    authRepository.sendPasswordResetEmail(normalizedEmail)
                                    successMessage = "Password reset email sent. Check your inbox."
                                } catch (exception: Exception) {
                                    errorMessage = getAuthErrorMessage(exception)
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(25.dp))

        // Error message
        AnimatedVisibility(visible = errorMessage.isNotEmpty(), enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
            Text(
                text = errorMessage,
                color = Color(0xFFB44538),
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
        }

        // Success message
        AnimatedVisibility(visible = successMessage.isNotEmpty(), enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
            Text(
                text = successMessage,
                color = AppColors.Sage,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
        }

        // Login / registration button
        Button(
            onClick = {
                errorMessage = ""
                successMessage = ""

                val normalizedEmail = email.trim().lowercase()

                when {
                    !isStaff && !isLogin && name.isBlank() -> {
                        errorMessage = "Please enter your full name."
                    }

                    !isStaff && !isLogin && selectedCollege.isBlank() -> {
                        errorMessage = "Please select your college or university."
                    }

                    normalizedEmail.isBlank() -> {
                        errorMessage = "Please enter your email address."
                    }

                    !android.util.Patterns.EMAIL_ADDRESS
                        .matcher(normalizedEmail).matches() -> {
                        errorMessage = "Please enter a valid email address."
                    }

                    password.isBlank() -> {
                        errorMessage = "Please enter your password."
                    }

                    password.length < 6 -> {
                        errorMessage = "Password must contain at least 6 characters."
                    }

                    !isStaff && !isLogin && !isPasswordStrong(password) -> {
                        errorMessage = "Password is too weak. Use a mix of letters, numbers, and symbols."
                    }

                    else -> {
                        scope.launch {
                            isLoading = true

                            try {
                                val verifiedRole = authRepository.authenticate(
                                    name = name,
                                    email = normalizedEmail,
                                    password = password,
                                    college = selectedCollege,
                                    isLogin = isLogin,
                                    requestedRole = role
                                )

                                onAuthenticated(verifiedRole)

                            } catch (exception: Exception) {
                                errorMessage = getAuthErrorMessage(exception)
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.Secondary,
                disabledContainerColor = AppColors.Secondary.copy(alpha = 0.6f)
            )
        ) {
            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(23.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Please wait...", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLogin) "Login" else "Create Account",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!isStaff && !isLogin) {
                        Text("→", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(25.dp))

        // Student account switching
        if (!isStaff) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLogin) {
                        "New to FindIt Campus? "
                    } else {
                        "Already have an account? "
                    },
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )

                Text(
                    text = if (isLogin) "Sign Up" else "Login",
                    color = AppColors.Secondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(enabled = !isLoading) {
                        isLogin = !isLogin
                        errorMessage = ""
                        successMessage = ""
                    }
                )
            }
        } else {
            Text(
                text = "Staff accounts are provided by the Lost & Found department.",
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(30.dp))

        Text(
            text = "YOUR CAMPUS. YOUR COMMUNITY.",
            color = AppColors.TextSecondary,
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PasswordStrengthIndicator(password: String) {
    val strength = calculatePasswordStrength(password)
    val (color, label) = when (strength) {
        0 -> Pair(Color(0xFFB44538), "Very weak")
        1 -> Pair(Color(0xFFF57C00), "Weak")
        2 -> Pair(Color(0xFFFFB74D), "Fair")
        3 -> Pair(AppColors.Sage, "Good")
        4 -> Pair(AppColors.Sage, "Strong")
        else -> Pair(AppColors.TextSecondary, "")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            if (index < strength) color else AppColors.Border,
                            RoundedCornerShape(2.dp)
                        )
                        .padding(end = if (index < 3) 4.dp else 0.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Password strength: $label",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun calculatePasswordStrength(password: String): Int {
    var score = 0
    if (password.length >= 8) score++
    if (password.any { it.isUpperCase() }) score++
    if (password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { it in "!@#$%^&*()_+-=[]{}|;:,.<>?" }) score++
    return minOf(score, 4)
}

private fun isPasswordStrong(password: String): Boolean {
    return password.length >= 8 &&
            password.any { it.isUpperCase() } &&
            password.any { it.isLowerCase() } &&
            password.any { it.isDigit() }
}

private fun getAuthErrorMessage(exception: Exception): String {

    if (exception is IllegalAccessException ||
        exception is IllegalArgumentException
    ) {
        return exception.message ?: "Authentication failed."
    }

    if (exception is FirebaseAuthException) {
        return when (exception.errorCode) {

            "ERROR_INVALID_EMAIL" ->
                "The email address is invalid."

            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL" ->
                "Incorrect email or password."

            "ERROR_USER_NOT_FOUND" ->
                "No account exists with this email."

            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "This email is already registered. Please log in."

            "ERROR_WEAK_PASSWORD" ->
                "Your password is too weak."

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Unable to connect to Firebase. Check your internet connection."

            "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please try again later."

            "ERROR_USER_DISABLED" ->
                "This account has been disabled."

            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/password login is not enabled in Firebase Console."

            else ->
                "Firebase Authentication error: ${exception.errorCode}. ${exception.localizedMessage.orEmpty()}"
        }
    }

    if (exception is FirebaseFirestoreException) {
        return when (exception.code) {

            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore permission denied. Check your Firebase security rules."

            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Firebase is temporarily unavailable. Try again."

            FirebaseFirestoreException.Code.NOT_FOUND ->
                "The user profile was not found."

            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your Firebase session has expired. Please log in again."

            else ->
                "Firestore error: ${exception.code}. ${exception.localizedMessage.orEmpty()}"
        }
    }

    return "Unexpected error: ${exception.localizedMessage ?: exception.javaClass.simpleName}"
}

@Composable
private fun AuthTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(
                color = if (selected) {
                    AppColors.Surface
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) {
                AppColors.TextPrimary
            } else {
                AppColors.TextSecondary
            },
            fontWeight = if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            }
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    enabled: Boolean = true,
    icon: String = ""
) {
    Column {
        Text(
            text = label,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(13.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            leadingIcon = {
                if (icon.isNotBlank()) {
                    Text(text = icon, fontSize = 18.sp, modifier = Modifier.padding(start = 4.dp))
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.Secondary,
                unfocusedBorderColor = AppColors.Border,
                focusedContainerColor = AppColors.Surface,
                unfocusedContainerColor = AppColors.Surface,
                focusedTextColor = AppColors.TextPrimary,
                unfocusedTextColor = AppColors.TextPrimary,
                cursorColor = AppColors.Secondary
            )
        )
    }
}


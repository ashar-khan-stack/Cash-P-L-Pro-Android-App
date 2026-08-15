package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.BiometricHelper
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.AuthViewModel

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

private fun validateFullName(name: String): String? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> "Full name is required"
        trimmed.length < 2 -> "Please enter a valid full name"
        else -> null
    }
}

private fun validateRegisterEmail(email: String): String? {
    val trimmed = email.trim()
    return when {
        trimmed.isEmpty() -> "Email address is required"
        email.contains(" ") || !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address"
        else -> null
    }
}

private fun validateRegisterPassword(password: String): String? {
    return when {
        password.isEmpty() -> "Password is required"
        password.length < 8 -> "Password must be at least 8 characters"
        !password.any { it.isUpperCase() } || !password.any { it.isLowerCase() } || !password.any { it.isDigit() } ->
            "Password must contain uppercase, lowercase, and a number"
        else -> null
    }
}

private fun validateConfirmPassword(confirmPassword: String, password: String): String? {
    return when {
        confirmPassword.isEmpty() -> "Please confirm your password"
        confirmPassword != password -> "Passwords do not match"
        else -> null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    authViewModel: AuthViewModel,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by authViewModel.uiState.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    var nameInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    
    var rememberMe by remember { mutableStateOf(false) }
    var biometricEnabledInput by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    // Register interaction tracking
    var nameTouched by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    var confirmPasswordTouched by remember { mutableStateOf(false) }
    var registerSubmitted by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val activity = context as? FragmentActivity

    LaunchedEffect(uiState.isAuthenticated) {
        if (uiState.isAuthenticated) {
            onAuthSuccess()
        }
    }
    LaunchedEffect(uiState.isBiometricPromptRequired) {
        if (uiState.isBiometricPromptRequired && activity != null) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                onSuccess = {
                    authViewModel.onBiometricSuccess(onAuthSuccess)
                },
                onFailure = { err ->
                    authViewModel.cancelBiometricPrompt()
                }
            )
        }
    }

    // Validation computations
    val nameError = remember(nameInput) { validateFullName(nameInput) }
    val registerEmailError = remember(emailInput) { validateRegisterEmail(emailInput) }
    val registerPasswordError = remember(passwordInput) { validateRegisterPassword(passwordInput) }
    val confirmPasswordError = remember(confirmPasswordInput, passwordInput) {
        validateConfirmPassword(confirmPasswordInput, passwordInput)
    }

    val isLoginFormValid = emailInput.isNotBlank() && passwordInput.isNotBlank()

    val showNameError = (nameTouched || registerSubmitted) && nameError != null
    val showRegisterEmailError = (emailTouched || registerSubmitted) && registerEmailError != null
    val showRegisterPasswordError = (passwordTouched || registerSubmitted) && registerPasswordError != null
    val showConfirmPasswordError = (confirmPasswordTouched || registerSubmitted) && confirmPasswordError != null

    val isLoginEmailValid = emailInput.isNotBlank()
    val isLoginPasswordValid = passwordInput.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // Premium Header / Branding Block
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(EmeraldPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Cash P&L Pro",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (selectedTabIndex == 0) "Welcome Back" else "Register",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (selectedTabIndex == 0) 
                "Sign in to continue managing your finances." 
            else 
                "Register to start managing your income and expenses.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Professional Container Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Input Fields
                if (selectedTabIndex == 1) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { 
                            nameInput = it
                            nameTouched = true
                        },
                        label = { Text("Full Name") },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Rounded.Person, 
                                contentDescription = null, 
                                tint = EmeraldPrimary.copy(alpha = 0.7f)
                            ) 
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_name_input")
                            .onFocusChanged { focusState ->
                                if (!focusState.isFocused && nameInput.isNotEmpty()) {
                                    nameTouched = true
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        isError = showNameError,
                        supportingText = if (showNameError && nameError != null) {
                            { Text(nameError, color = MaterialTheme.colorScheme.error) }
                        } else null
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { 
                        emailInput = it
                        if (selectedTabIndex == 1) emailTouched = true
                    },
                    label = { Text("Email Address") },
                    leadingIcon = { 
                        Icon(
                            imageVector = Icons.Rounded.Email, 
                            contentDescription = null, 
                            tint = EmeraldPrimary.copy(alpha = 0.7f)
                        ) 
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = if (selectedTabIndex == 1) ImeAction.Next else ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused && emailInput.isNotEmpty() && selectedTabIndex == 1) {
                                emailTouched = true
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    isError = if (selectedTabIndex == 1) showRegisterEmailError else (showErrors && !isLoginEmailValid),
                    supportingText = {
                        if (selectedTabIndex == 1) {
                            if (showRegisterEmailError && registerEmailError != null) {
                                Text(registerEmailError, color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            if (showErrors && !isLoginEmailValid) {
                                Text("Required field.", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { 
                        passwordInput = it
                        if (selectedTabIndex == 1) passwordTouched = true
                    },
                    label = { Text("Password") },
                    leadingIcon = { 
                        Icon(
                            imageVector = Icons.Rounded.Lock, 
                            contentDescription = null, 
                            tint = EmeraldPrimary.copy(alpha = 0.7f)
                        ) 
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (selectedTabIndex == 1) ImeAction.Next else ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused && passwordInput.isNotEmpty() && selectedTabIndex == 1) {
                                passwordTouched = true
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    isError = if (selectedTabIndex == 1) showRegisterPasswordError else (showErrors && !isLoginPasswordValid),
                    supportingText = {
                        if (selectedTabIndex == 1) {
                            if (showRegisterPasswordError && registerPasswordError != null) {
                                Text(registerPasswordError, color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            if (showErrors && !isLoginPasswordValid) {
                                Text("Required field.", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                )

                if (selectedTabIndex == 1) {
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = { 
                            confirmPasswordInput = it
                            confirmPasswordTouched = true
                        },
                        label = { Text("Confirm Password") },
                        leadingIcon = { 
                            Icon(
                                imageVector = Icons.Rounded.Lock, 
                                contentDescription = null, 
                                tint = EmeraldPrimary.copy(alpha = 0.7f)
                            ) 
                        },
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_confirm_password_input")
                            .onFocusChanged { focusState ->
                                if (!focusState.isFocused && confirmPasswordInput.isNotEmpty()) {
                                    confirmPasswordTouched = true
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        isError = showConfirmPasswordError,
                        supportingText = if (showConfirmPasswordError && confirmPasswordError != null) {
                            { Text(confirmPasswordError, color = MaterialTheme.colorScheme.error) }
                        } else null
                    )
                }

                if (selectedTabIndex == 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { rememberMe = !rememberMe }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            modifier = Modifier.testTag("auth_remember_me_checkbox"),
                            colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Login Info",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (rememberMe) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { biometricEnabledInput = !biometricEnabledInput }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Biometrics",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Use Biometric Auth",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = biometricEnabledInput,
                                onCheckedChange = { biometricEnabledInput = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("auth_biometric_switch")
                            )
                        }
                    }

                    if (authViewModel.isBiometricsEnabled() && authViewModel.uiState.value.currentUser == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                activity?.let { act ->
                                    BiometricHelper.showBiometricPrompt(
                                        activity = act,
                                        onSuccess = {
                                            authViewModel.onBiometricSuccess(onAuthSuccess)
                                        },
                                        onFailure = { err ->
                                            authViewModel.cancelBiometricPrompt()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("biometric_login_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary.copy(alpha = 0.12f), contentColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Biometric unlock"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Unlock with Biometrics",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Submit Button
                Button(
                    onClick = {
                        if (selectedTabIndex == 0) {
                            if (isLoginFormValid) {
                                authViewModel.login(
                                    email = emailInput,
                                    passwordRaw = passwordInput,
                                    rememberMe = rememberMe,
                                    biometricsEnabled = biometricEnabledInput,
                                    onSuccess = onAuthSuccess
                                )
                            } else {
                                showErrors = true
                            }
                        } else {
                            registerSubmitted = true
                            nameTouched = true
                            emailTouched = true
                            passwordTouched = true
                            confirmPasswordTouched = true

                            val currentNameErr = validateFullName(nameInput)
                            val currentEmailErr = validateRegisterEmail(emailInput)
                            val currentPasswordErr = validateRegisterPassword(passwordInput)
                            val currentConfirmPassErr = validateConfirmPassword(confirmPasswordInput, passwordInput)

                            if (currentNameErr == null && currentEmailErr == null && currentPasswordErr == null && currentConfirmPassErr == null) {
                                authViewModel.register(
                                    email = emailInput.trim(),
                                    passwordRaw = passwordInput,
                                    fullName = nameInput.trim(),
                                    onSuccess = {
                                        selectedTabIndex = 0
                                        passwordInput = ""
                                        confirmPasswordInput = ""
                                        showErrors = false
                                        registerSubmitted = false
                                        nameTouched = false
                                        emailTouched = false
                                        passwordTouched = false
                                        confirmPasswordTouched = false
                                    }
                                )
                            }
                        }
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (selectedTabIndex == 0) "Login" else "Register",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                // Error Feedback
                uiState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = err, 
                        color = MaterialTheme.colorScheme.error, 
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Success Feedback
                uiState.successMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = msg, 
                        color = IncomeGreen, 
                        fontSize = 13.sp, 
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Bottom Form Navigation Text
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (selectedTabIndex == 0) "Don't have an account? " else "Already have an account? ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (selectedTabIndex == 0) "Register" else "Login",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = EmeraldPrimary,
                modifier = Modifier
                    .clickable {
                        selectedTabIndex = if (selectedTabIndex == 0) 1 else 0
                        showErrors = false
                        registerSubmitted = false
                        nameTouched = false
                        emailTouched = false
                        passwordTouched = false
                        confirmPasswordTouched = false
                        authViewModel.clearMessages()
                    }
                    .padding(4.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

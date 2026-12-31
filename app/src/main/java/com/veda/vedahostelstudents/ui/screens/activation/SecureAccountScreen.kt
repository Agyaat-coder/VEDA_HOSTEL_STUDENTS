package com.veda.vedahostelstudents.ui.screens.activation

import com.veda.vedahostelstudents.ui.components.FluidAuthTheme
import com.veda.vedahostelstudents.ui.components.FluidAuthHeader
import com.veda.vedahostelstudents.ui.components.FluidAuthForm
import com.veda.vedahostelstudents.ui.components.FluidAuthButton
import com.veda.vedahostelstudents.ui.components.FluidAuthSecondary
import com.veda.vedahostelstudents.ui.components.fluidAuthBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.repository.AccountSetupResult
import com.veda.vedahostelstudents.data.repository.StudentActivationRepository
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaPrimaryButton
import com.veda.vedahostelstudents.ui.components.FluidAuthField
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaError
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme
import kotlinx.coroutines.launch

@Composable
fun SecureAccountScreen(
    initialEmail: String,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var emailState by remember { mutableStateOf(initialEmail) }
    var passwordState by remember { mutableStateOf("") }
    var confirmPasswordState by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showWhyDialog by remember { mutableStateOf(false) }

    FluidAuthTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .fluidAuthBackground()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VedaSpacingInstance.screenPaddingHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                FluidAuthHeader(compact = true)
                Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                FluidAuthForm {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Secure your account",
                            style = VedaTheme.typography.screenTitle,
                            color = VedaInk
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                        Text(
                            text = "Add your email and create a password for your hostel account.",
                            style = VedaTheme.typography.bodySecondary,
                            color = VedaMuted
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        // Email Field
                        FluidAuthField(
                            value = emailState,
                            onValueChange = {
                                emailState = it
                                errorMessage = null
                            },
                            label = "Email",
                            placeholder = "Email address",
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = "Email",
                                    tint = VedaMuted
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        // Password Field
                        FluidAuthField(
                            value = passwordState,
                            onValueChange = {
                                passwordState = it
                                errorMessage = null
                            },
                            label = "Password",
                            placeholder = "Minimum 8 characters.",
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Password",
                                    tint = VedaMuted
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = "Toggle password visibility",
                                        tint = VedaMuted
                                    )
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        // Confirm Password Field
                        FluidAuthField(
                            value = confirmPasswordState,
                            onValueChange = {
                                confirmPasswordState = it
                                errorMessage = null
                            },
                            label = "Confirm Password",
                            placeholder = "Re-enter password",
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Confirm Password",
                                    tint = VedaMuted
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = "Toggle confirm password visibility",
                                        tint = VedaMuted
                                    )
                                }
                            }
                        )

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))
                            Text(
                                text = errorMessage!!,
                                style = VedaTheme.typography.caption,
                                color = VedaError
                            )
                        }

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        FluidAuthButton(
                            text = if (isSubmitting) "Securing Account..." else "Create Password",
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    errorMessage = null

                                    scope.launch {
                                        val res = StudentActivationRepository.setupAccountPassword(
                                            context = context,
                                            emailStr = emailState,
                                            passwordStr = passwordState,
                                            confirmPasswordStr = confirmPasswordState
                                        )
                                        isSubmitting = false

                                        when (res) {
                                            AccountSetupResult.SUCCESS -> onComplete()
                                            AccountSetupResult.INVALID_EMAIL -> {
                                                errorMessage = "Please enter a valid email address."
                                            }
                                            AccountSetupResult.PASSWORD_TOO_SHORT -> {
                                                errorMessage = "Password must be at least 8 characters."
                                            }
                                            AccountSetupResult.PASSWORDS_DONT_MATCH -> {
                                                errorMessage = "Passwords do not match."
                                            }
                                            AccountSetupResult.EMAIL_ALREADY_IN_USE -> {
                                                errorMessage = "This email is already associated with another account. Please use a different email address or contact your warden."
                                            }
                                            AccountSetupResult.WEAK_PASSWORD -> {
                                                errorMessage = "Please choose a stronger password (at least 8 characters)."
                                            }
                                            AccountSetupResult.NETWORK_ERROR -> {
                                                errorMessage = "Internet connection is required to secure your account. Please reconnect and try again."
                                            }
                                            AccountSetupResult.NOT_AUTHENTICATED -> {
                                                errorMessage = "Authentication error. Please activate your key again."
                                            }
                                            AccountSetupResult.GENERIC_ERROR -> {
                                                errorMessage = "Unable to create your account right now. Please try again."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting && emailState.isNotBlank() && passwordState.length >= 8 && confirmPasswordState.isNotBlank(),
                            isLoading = isSubmitting,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                Text(
                    text = "Use an email you can access. It will help you recover your account.",
                    style = VedaTheme.typography.caption,
                    color = VedaMuted
                )

                Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))
            }
        }

        if (showWhyDialog) {
            AlertDialog(
                onDismissRequest = { showWhyDialog = false },
                title = {
                    Text(
                        text = "Why do I need a password?",
                        style = VedaTheme.typography.sectionTitle,
                        color = VedaInk
                    )
                },
                text = {
                    Text(
                        text = "Creating an email and password links your student activation to a permanent account.\n\nThis ensures you can safely sign in on any device, keep your attendance history secure, and recover your account if you log out.",
                        style = VedaTheme.typography.bodySecondary,
                        color = VedaMuted
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showWhyDialog = false }) {
                        Text("Got It", style = VedaTheme.typography.label, color = VedaPrimary)
                    }
                },
                containerColor = VedaSurface,
                shape = VedaShapesInstance.dialog
            )
        }
    }
}

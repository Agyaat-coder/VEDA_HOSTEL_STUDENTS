package com.veda.vedahostelstudents.ui.screens.auth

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.veda.vedahostelstudents.data.repository.LoginResult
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
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onActivateClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var emailState by remember { mutableStateOf("") }
    var passwordState by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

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

                FluidAuthHeader()
                Spacer(modifier = Modifier.height(20.dp))

                // Main Login Surface Card
                FluidAuthForm {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Welcome back",
                            style = VedaTheme.typography.screenTitle,
                            color = VedaInk
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        // Email Field
                        FluidAuthField(
                            value = emailState,
                            onValueChange = {
                                emailState = it
                                errorMessage = null
                            },
                            label = "Email address",
                            placeholder = "Your registered email",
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
                            placeholder = null,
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onForgotPasswordClick) {
                                Text(
                                    text = "Forgot Password?",
                                    style = VedaTheme.typography.caption,
                                    color = VedaPrimary
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
                            Text(
                                text = errorMessage!!,
                                style = VedaTheme.typography.caption,
                                color = VedaError
                            )
                        }

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                        // Login Action Button
                        FluidAuthButton(
                            text = if (isSubmitting) "Signing In..." else "Sign in",
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    errorMessage = null

                                    scope.launch {
                                        val res = StudentActivationRepository.signInWithEmailPassword(
                                            context = context,
                                            emailStr = emailState,
                                            passwordStr = passwordState
                                        )
                                        isSubmitting = false

                                        when (res) {
                                            LoginResult.SUCCESS -> onLoginSuccess()
                                            LoginResult.INVALID_CREDENTIALS -> {
                                                errorMessage = "Invalid email or password. Please check your credentials."
                                            }
                                            LoginResult.USER_NOT_FOUND -> {
                                                errorMessage = "No account found for this email. Please join your hostel first."
                                            }
                                            LoginResult.NETWORK_ERROR -> {
                                                errorMessage = "Internet connection is required to sign in. Please reconnect and try again."
                                            }
                                            LoginResult.GENERIC_ERROR -> {
                                                errorMessage = "Unable to sign in right now. Please try again."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting && emailState.isNotBlank() && passwordState.isNotBlank(),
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

                FluidAuthSecondary("Join your hostel", onClick = onActivateClick, enabled = !isSubmitting)

                Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))
            }
        }
    }
}

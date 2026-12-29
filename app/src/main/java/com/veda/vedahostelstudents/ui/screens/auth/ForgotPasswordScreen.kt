package com.veda.vedahostelstudents.ui.screens.auth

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.repository.StudentActivationRepository
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaIconButton
import com.veda.vedahostelstudents.ui.components.VedaPrimaryButton
import com.veda.vedahostelstudents.ui.components.VedaTextField
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSuccess
import com.veda.vedahostelstudents.ui.theme.VedaSuccessSoft
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var emailState by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = VedaSpacingInstance.screenPaddingHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

            // Top Nav Bar Header (STATUS BAR SAFE)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = VedaSpacingInstance.sm)
            ) {
                VedaIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    enabled = !isSubmitting,
                    tint = VedaInk
                )
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

            // Reset Password Badge Icon
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(VedaAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LockReset,
                    contentDescription = "Reset Password",
                    tint = VedaPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))

            Text(
                text = "VEDA SMART STUDENT",
                style = VedaTheme.typography.caption,
                color = VedaPrimary
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "CAMPUS PULSE",
                style = VedaTheme.typography.caption,
                color = VedaMuted
            )

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

            if (isSuccess) {
                // RESET PASSWORD SUCCESS CARD (PAGES 10 & 19)
                VedaCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = VedaSurface,
                    borderColor = VedaBorder,
                    shape = VedaShapesInstance.card,
                    contentPadding = VedaSpacingInstance.cardPadding
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(VedaSuccessSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Success",
                                tint = VedaSuccess,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        Text(
                            text = "Check your inbox",
                            style = VedaTheme.typography.sectionTitle,
                            fontWeight = FontWeight.Bold,
                            color = VedaInk
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                        Text(
                            text = "We sent a password reset link to $emailState. Tap the link to choose a new password.",
                            style = VedaTheme.typography.bodySecondary,
                            color = VedaMuted
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        VedaPrimaryButton(
                            text = "Back to Login",
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                VedaCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = VedaSurface,
                    borderColor = VedaBorder,
                    shape = VedaShapesInstance.card,
                    contentPadding = VedaSpacingInstance.cardPadding
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Reset your password",
                            style = VedaTheme.typography.screenTitle,
                            color = VedaInk
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                        Text(
                            text = "Enter your account email. We'll send you a link to choose a new password.",
                            style = VedaTheme.typography.bodySecondary,
                            color = VedaMuted
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        VedaTextField(
                            value = emailState,
                            onValueChange = {
                                emailState = it
                                errorMessage = null
                            },
                            label = "Email",
                            placeholder = "Your registered email",
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = "Email",
                                    tint = VedaMuted
                                )
                            },
                            errorMessage = errorMessage
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                        VedaPrimaryButton(
                            text = if (isSubmitting) "Sending..." else "Send Reset Link",
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    errorMessage = null

                                    scope.launch {
                                        val res = StudentActivationRepository.sendPasswordReset(emailState)
                                        isSubmitting = false
                                        res.onSuccess {
                                            isSuccess = true
                                        }.onFailure { err ->
                                            errorMessage = err.message ?: "Unable to send password reset email. Please check the email address."
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting && emailState.isNotBlank(),
                            isLoading = isSubmitting,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Remember your password?",
                    style = VedaTheme.typography.bodySecondary,
                    color = VedaMuted
                )
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onBack) {
                    Text(
                        text = "Return to Login",
                        style = VedaTheme.typography.caption,
                        color = VedaPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))
        }
    }
}

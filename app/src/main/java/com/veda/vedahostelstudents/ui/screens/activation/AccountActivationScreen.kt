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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.repository.ActivationResult
import com.veda.vedahostelstudents.data.repository.StudentActivationRepository
import com.veda.vedahostelstudents.data.repository.StudentRegistrationInput
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaIconButton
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
fun AccountActivationScreen(
    onBack: () -> Unit,
    onActivateSuccess: () -> Unit,
    onLoginClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hostelCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val canSubmit = !isSubmitting &&
        hostelCode.trim().length >= 4 &&
        fullName.trim().length >= 2 &&
        fatherName.trim().length >= 2 &&
        branch.trim().isNotBlank() &&
        roomNumber.trim().isNotBlank() &&
        StudentActivationRepository.isValidPhone(phoneNumber)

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
                Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                // Top Navigation Bar (STATUS BAR SAFE)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = VedaSpacingInstance.xs)
                ) {
                    VedaIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        enabled = !isSubmitting,
                        tint = VedaInk
                    )
                }

                Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                FluidAuthHeader(compact = true)
                Spacer(modifier = Modifier.height(16.dp))

                // Self-Registration Form Card (Hostel-Code-Only Spark Flow)
                FluidAuthForm {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Join your hostel",
                            style = VedaTheme.typography.screenTitle,
                            color = VedaInk
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                        Text(
                            text = "Enter the hostel code shared by your warden and fill in your details.",
                            style = VedaTheme.typography.bodySecondary,
                            color = VedaMuted
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                        FluidAuthField(
                            value = hostelCode,
                            onValueChange = { input ->
                                hostelCode = input.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(32)
                                errorMessage = null
                            },
                            label = "Hostel Code",
                            placeholder = "e.g. CHARAK4829",
                            enabled = !isSubmitting,
                            leadingIcon = {
                                Icon(Icons.Filled.Apartment, contentDescription = null, tint = VedaMuted)
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next
                            )
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        FluidAuthField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                errorMessage = null
                            },
                            label = "Full Name",
                            placeholder = "Enter your full name",
                            enabled = !isSubmitting,
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = VedaMuted)
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            )
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        FluidAuthField(
                            value = fatherName,
                            onValueChange = {
                                fatherName = it
                                errorMessage = null
                            },
                            label = "Father's Name",
                            placeholder = "Enter father's full name",
                            enabled = !isSubmitting,
                            leadingIcon = {
                                Icon(Icons.Filled.Badge, contentDescription = null, tint = VedaMuted)
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            )
                        )

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)
                        ) {
                            FluidAuthField(
                                value = branch,
                                onValueChange = {
                                    branch = it
                                    errorMessage = null
                                },
                                label = "Branch",
                                placeholder = "e.g. CSE",
                                enabled = !isSubmitting,
                                modifier = Modifier.weight(1f),
                                leadingIcon = {
                                    Icon(Icons.Filled.School, contentDescription = null, tint = VedaMuted)
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Next
                                )
                            )

                            FluidAuthField(
                                value = roomNumber,
                                onValueChange = {
                                    roomNumber = it.uppercase().take(12)
                                    errorMessage = null
                                },
                                label = "Room No.",
                                placeholder = "e.g. 101",
                                enabled = !isSubmitting,
                                modifier = Modifier.weight(1f),
                                leadingIcon = {
                                    Icon(Icons.Filled.MeetingRoom, contentDescription = null, tint = VedaMuted)
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Next
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                        FluidAuthField(
                            value = phoneNumber,
                            onValueChange = { input ->
                                phoneNumber = input.filter { it.isDigit() }.take(10)
                                errorMessage = null
                            },
                            label = "Phone Number",
                            placeholder = "10-digit mobile number",
                            enabled = !isSubmitting,
                            leadingIcon = {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = VedaMuted)
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            )
                        )

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))
                            Text(
                                text = errorMessage!!,
                                style = VedaTheme.typography.caption,
                                color = VedaError
                            )
                        }

                        Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                        FluidAuthButton(
                            text = if (isSubmitting) "Joining Hostel..." else "Join Hostel",
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    errorMessage = null

                                    scope.launch {
                                        val res = StudentActivationRepository.joinHostelWithCode(
                                            context = context,
                                            input = StudentRegistrationInput(
                                                hostelCode = hostelCode,
                                                fullName = fullName,
                                                fatherName = fatherName,
                                                branch = branch,
                                                roomNumber = roomNumber,
                                                phoneNumber = phoneNumber
                                            )
                                        )
                                        isSubmitting = false

                                        when (res) {
                                            ActivationResult.SUCCESS -> onActivateSuccess()
                                            ActivationResult.INVALID_CODE -> {
                                                errorMessage = "Invalid hostel code. Please check with your warden and try again."
                                            }
                                            ActivationResult.HOSTEL_INACTIVE -> {
                                                errorMessage = "This hostel code is currently inactive. Please contact your warden."
                                            }
                                            ActivationResult.INVALID_DETAILS -> {
                                                errorMessage = "Please fill in your name, father's name, branch, and room number."
                                            }
                                            ActivationResult.INVALID_PHONE -> {
                                                errorMessage = "Please enter a valid 10-digit mobile number."
                                            }
                                            ActivationResult.ALREADY_ACTIVATED,
                                            ActivationResult.ALREADY_USED -> {
                                                errorMessage = "This account is already joined to a hostel. Please log in instead."
                                            }
                                            ActivationResult.ACCOUNT_DEACTIVATED -> {
                                                errorMessage = "This student account has been deactivated. Please contact your warden."
                                            }
                                            ActivationResult.CONFLICTING_MAPPING -> {
                                                errorMessage = "This account is already linked to another hostel. Please contact your warden."
                                            }
                                            ActivationResult.DUPLICATE_KEY -> {
                                                errorMessage = "Duplicate hostel code record found. Please contact your warden."
                                            }
                                            ActivationResult.TOO_MANY_ATTEMPTS -> {
                                                errorMessage = "Too many attempts. Please wait a few minutes and try again."
                                            }
                                            ActivationResult.NETWORK_ERROR -> {
                                                errorMessage = "Network error. Please check your internet connection."
                                            }
                                            ActivationResult.PERMISSION_DENIED -> {
                                                errorMessage = "Unable to join right now due to permission rules. Please ask your warden to verify the hostel code."
                                            }
                                            ActivationResult.SERVICE_UNAVAILABLE -> {
                                                errorMessage = "Firebase service is temporarily unavailable. Please try again."
                                            }
                                            ActivationResult.TIMEOUT -> {
                                                errorMessage = "The request timed out. Please try again."
                                            }
                                            ActivationResult.GENERIC_ERROR -> {
                                                errorMessage = "Unable to join your hostel right now. Please try again."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = canSubmit,
                            isLoading = isSubmitting,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Bottom Actions & Support Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already joined?",
                        style = VedaTheme.typography.bodySecondary,
                        color = VedaMuted
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = onLoginClick) {
                        Text(
                            text = "Log in",
                            style = VedaTheme.typography.caption,
                            fontWeight = FontWeight.Bold,
                            color = VedaPrimary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Need the hostel code?",
                        style = VedaTheme.typography.bodySecondary,
                        color = VedaMuted
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = onBack) {
                        Text(
                            text = "Ask your warden office",
                            style = VedaTheme.typography.caption,
                            color = VedaPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))
            }
        }
    }
}

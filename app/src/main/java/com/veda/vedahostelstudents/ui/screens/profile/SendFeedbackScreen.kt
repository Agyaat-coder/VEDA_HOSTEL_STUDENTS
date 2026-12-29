package com.veda.vedahostelstudents.ui.screens.profile
import com.veda.vedahostelstudents.ui.components.rememberFormBack

import android.widget.Toast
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.repository.StudentSupportRepository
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
import com.veda.vedahostelstudents.ui.theme.VedaWarning
import kotlinx.coroutines.launch

@Composable
fun SendFeedbackScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedRating by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(5) }
    var feedbackMessage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val leaveForm = rememberFormBack(!isSuccess && (feedbackMessage.isNotBlank() || selectedRating != 5), isSubmitting, onBack)
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = VedaSpacingInstance.screenPaddingHorizontal)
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
                onClick = leaveForm,
                enabled = !isSubmitting,
                tint = VedaInk
            )
            Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
            Text(
                text = "Send Feedback",
                style = VedaTheme.typography.screenTitle,
                fontWeight = FontWeight.Bold,
                color = VedaInk
            )
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

        if (isSuccess) {
            VedaCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = VedaSurface,
                borderColor = VedaBorder,
                shape = VedaShapesInstance.large,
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
                        text = "Thank You for Your Feedback!",
                        style = VedaTheme.typography.sectionTitle,
                        fontWeight = FontWeight.Bold,
                        color = VedaInk
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                    Text(
                        text = "Your suggestions help us improve Veda Smart Student for everyone.",
                        style = VedaTheme.typography.bodySecondary,
                        color = VedaMuted
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                    VedaPrimaryButton(
                        text = "Back to Help & Feedback",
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
                shape = VedaShapesInstance.large,
                contentPadding = VedaSpacingInstance.cardPadding
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(VedaShapesInstance.small)
                                .background(VedaAccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Help,
                                contentDescription = "Feedback",
                                tint = VedaPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
                        Column {
                            Text(
                                text = "Rate Your Experience",
                                style = VedaTheme.typography.body,
                                fontWeight = FontWeight.Bold,
                                color = VedaInk
                            )
                            Text(
                                text = "How has your experience been with Veda Smart Student?",
                                style = VedaTheme.typography.caption,
                                color = VedaMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                    // Star Rating Row (1 to 5)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { starIndex ->
                            val isStarred = starIndex <= selectedRating
                            IconButton(
                                onClick = { if (!isSubmitting) selectedRating = starIndex },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStarred) Icons.Filled.Star else Icons.Outlined.Star,
                                    contentDescription = "$starIndex Star",
                                    tint = if (isStarred) VedaWarning else VedaMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                    VedaTextField(
                        value = feedbackMessage,
                        onValueChange = { input ->
                            if (!isSubmitting) {
                                feedbackMessage = input
                                errorMessage = null
                            }
                        },
                        label = "Your Feedback",
                        placeholder = "Share your ideas, suggestions or experience...",
                        singleLine = false,
                        maxLines = 5,
                        errorMessage = errorMessage
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                    VedaPrimaryButton(
                        text = if (isSubmitting) "Sending..." else "Send Feedback",
                        onClick = {
                            if (isSubmitting) return@VedaPrimaryButton
                            if (feedbackMessage.trim().isBlank()) {
                                errorMessage = "Please enter your feedback message before submitting."
                                return@VedaPrimaryButton
                            }

                            focus.clearFocus()
                            isSubmitting = true
                            errorMessage = null

                            scope.launch {
                                val result = StudentSupportRepository.submitFeedback(
                                    context = context,
                                    rating = selectedRating,
                                    message = feedbackMessage
                                )
                                isSubmitting = false
                                result.onSuccess {
                                    isSuccess = true
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Failed to send feedback. Please try again."
                                }
                            }
                        },
                        enabled = !isSubmitting && feedbackMessage.trim().isNotBlank(),
                        isLoading = isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xxl))
    }
}

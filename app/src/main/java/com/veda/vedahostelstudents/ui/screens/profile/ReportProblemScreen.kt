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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.veda.vedahostelstudents.ui.theme.VedaRaised
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSuccess
import com.veda.vedahostelstudents.ui.theme.VedaSuccessSoft
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme
import kotlinx.coroutines.launch

@Composable
fun ReportProblemScreen(
    onBack: () -> Unit,
    onViewReports: () -> Unit = onBack
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val categories = remember {
        listOf("Maintenance", "Cleanliness", "Room/Facility", "Electrical", "Plumbing", "Other")
    }

    var selectedCategory by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Maintenance") }
    var descriptionText by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val leaveForm = rememberFormBack(!isSuccess && (descriptionText.isNotBlank() || selectedCategory != "Maintenance"), isSubmitting, onBack)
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
                text = "Report a Problem",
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
                        text = "Problem Report Submitted",
                        style = VedaTheme.typography.sectionTitle,
                        fontWeight = FontWeight.Bold,
                        color = VedaInk
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

                    Text(
                        text = "Your issue report has been logged and sent to the Warden Office.",
                        style = VedaTheme.typography.bodySecondary,
                        color = VedaMuted
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                    VedaPrimaryButton(
                        text = "View my reports",
                        onClick = onViewReports,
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
                                imageVector = Icons.Filled.BugReport,
                                contentDescription = "Report",
                                tint = VedaPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
                        Column {
                            Text(
                                text = "Select Category",
                                style = VedaTheme.typography.body,
                                fontWeight = FontWeight.Bold,
                                color = VedaInk
                            )
                            Text(
                                text = "Choose the type of issue you are facing",
                                style = VedaTheme.typography.caption,
                                color = VedaMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

                    // Category Chips Wrap / Row
                    Column(verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.xs)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(VedaSpacingInstance.xs),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            categories.take(3).forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { if (!isSubmitting) selectedCategory = category },
                                    label = { Text(text = category, style = VedaTheme.typography.caption) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VedaPrimary,
                                        selectedLabelColor = VedaSurface,
                                        containerColor = VedaRaised,
                                        labelColor = VedaMuted
                                    )
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(VedaSpacingInstance.xs),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            categories.drop(3).forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { if (!isSubmitting) selectedCategory = category },
                                    label = { Text(text = category, style = VedaTheme.typography.caption) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VedaPrimary,
                                        selectedLabelColor = VedaSurface,
                                        containerColor = VedaRaised,
                                        labelColor = VedaMuted
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))

                    VedaTextField(
                        value = descriptionText,
                        onValueChange = { input ->
                            if (!isSubmitting) {
                                descriptionText = input
                                errorMessage = null
                            }
                        },
                        label = "Description",
                        placeholder = "Describe the problem in detail (e.g. Fan in Room 204 is not working)...",
                        singleLine = false,
                        maxLines = 5,
                        errorMessage = errorMessage
                    )

                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

                    VedaPrimaryButton(
                        text = if (isSubmitting) "Submitting..." else "Submit Problem Report",
                        onClick = {
                            if (isSubmitting) return@VedaPrimaryButton
                            if (descriptionText.trim().isBlank()) {
                                errorMessage = "Please enter a description before submitting."
                                return@VedaPrimaryButton
                            }

                            focus.clearFocus()
                            isSubmitting = true
                            errorMessage = null

                            scope.launch {
                                val result = StudentSupportRepository.submitSupportReport(
                                    context = context,
                                    category = selectedCategory,
                                    description = descriptionText
                                )
                                isSubmitting = false
                                result.onSuccess {
                                    isSuccess = true
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Failed to submit report. Please try again."
                                }
                            }
                        },
                        enabled = !isSubmitting && descriptionText.trim().isNotBlank(),
                        isLoading = isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xxl))
    }
}

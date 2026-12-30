package com.veda.vedahostelstudents.ui.screens.hostel

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.ContactInfo
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaEmptyState
import com.veda.vedahostelstudents.ui.components.VedaIconButton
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

@Composable
fun HostelContactsScreen(
    contacts: List<ContactInfo>,
    loading: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                onClick = onBack,
                tint = VedaInk
            )
            Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
            Column {
                Text(
                    text = "Hostel contacts",
                    style = VedaTheme.typography.screenTitle,
                    color = VedaInk
                )
                Text(
                    text = "Tap a phone icon to open the dialler.",
                    style = VedaTheme.typography.caption,
                    color = VedaMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

        if (loading && contacts.isEmpty()) {
            com.veda.vedahostelstudents.ui.components.LoadingRows("Loading hostel contacts")
        } else if (error != null && contacts.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)) {
                Text(error, color = VedaMuted, style = VedaTheme.typography.body)
                TextButton(onClick = onRetry) { Text("Try again", color = VedaPrimary) }
            }
        } else if (contacts.isEmpty()) {
            VedaEmptyState(
                title = "No contacts available",
                message = "Hostel administration and staff contacts will appear here.",
                icon = Icons.Filled.PeopleOutline
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.listSpacing)
            ) {
                items(contacts, key = { it.contactId.ifBlank { "${it.name}_${it.phoneNumber}" } }) { contact ->
                    ContactCardItem(
                        contact = contact,
                        onCallClick = {
                            if (contact.phoneNumber.isNotBlank()) {
                                try {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${contact.phoneNumber}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            }
                        },
                        onEmailClick = {
                            if (contact.email.isNotBlank()) {
                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${contact.email}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            }
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))
                }
            }
        }
    }
}

@Composable
private fun ContactCardItem(
    contact: ContactInfo,
    onCallClick: () -> Unit,
    onEmailClick: () -> Unit
) {
    val categoryTag = contact.department.ifBlank { contact.role.ifBlank { "WARDEN OFFICE" } }.uppercase()
    val initials = contact.name.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.toString() }
        .take(2)
        .joinToString("")
        .uppercase()
        .ifBlank { "VK" }

    VedaCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = VedaSurface,
        borderColor = VedaBorder,
        shape = VedaShapesInstance.large,
        contentPadding = VedaSpacingInstance.cardPadding
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = categoryTag,
                style = VedaTheme.typography.caption,
                color = VedaPrimary
            )

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(VedaAccentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = VedaTheme.typography.label,
                            fontWeight = FontWeight.Bold,
                            color = VedaPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(VedaSpacingInstance.md))

                    Column {
                        Text(
                            text = contact.title.ifBlank { contact.name },
                            style = VedaTheme.typography.body,
                            fontWeight = FontWeight.Bold,
                            color = VedaInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val officeHoursText = contact.description.ifBlank { "Available around the clock" }
                        Text(
                            text = officeHoursText,
                            style = VedaTheme.typography.caption,
                            color = VedaMuted
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(VedaSpacingInstance.xs)) {
                    if (contact.phoneNumber.isNotBlank()) {
                        VedaIconButton(
                            icon = Icons.Filled.Call,
                            contentDescription = "Call",
                            onClick = onCallClick,
                            tint = VedaSuccess,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(VedaSuccessSoft)
                        )
                    }

                    if (contact.email.isNotBlank()) {
                        VedaIconButton(
                            icon = Icons.Filled.Email,
                            contentDescription = "Email",
                            onClick = onEmailClick,
                            tint = VedaPrimary,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(VedaAccentSoft)
                        )
                    }
                }
            }
        }
    }
}

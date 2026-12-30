package com.veda.vedahostelstudents.ui.screens.hostel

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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaEmptyState
import com.veda.vedahostelstudents.ui.components.VedaIconButton
import com.veda.vedahostelstudents.ui.components.VedaStatusBadge
import com.veda.vedahostelstudents.ui.components.VedaStatusStyle
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun HostelNoticesScreen(
    notices: List<Notice>,
    onNoticeClick: (Notice) -> Unit = {},
    requestedId: String? = null,
    loading: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    onHandled: () -> Unit = {},
    onBack: () -> Unit
) {
    var selectedNoticeForDialog by remember { mutableStateOf<Notice?>(null) }

    androidx.compose.runtime.LaunchedEffect(requestedId, notices, loading, error) {
        if (!requestedId.isNullOrBlank() && !loading && error == null) {
            selectedNoticeForDialog = notices.find { it.id == requestedId || it.noticeId == requestedId }
            selectedNoticeForDialog?.let(onNoticeClick)
            onHandled()
        }
    }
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
                    text = "Notices",
                    style = VedaTheme.typography.screenTitle,
                    color = VedaInk
                )
                Text(
                    text = "Updates from your warden",
                    style = VedaTheme.typography.caption,
                    color = VedaMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

        if (loading && notices.isEmpty()) {
            com.veda.vedahostelstudents.ui.components.LoadingRows("Loading notices")
        } else if (error != null && notices.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)) {
                Text(error, style = VedaTheme.typography.body, color = VedaMuted)
                TextButton(onClick = onRetry) { Text("Try again", color = VedaPrimary) }
            }
        } else if (notices.isEmpty()) {
            VedaEmptyState(
                title = "You're all caught up",
                message = "Important hostel announcements and updates will appear here.",
                icon = Icons.Filled.NotificationsNone
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.listSpacing)
            ) {
                items(notices, key = { it.id.ifBlank { "${it.title}_${it.createdAt?.time ?: 0L}" } }) { notice ->
                    EditorialNoticeItem(
                        notice = notice,
                        onClick = {
                            onNoticeClick(notice)
                            selectedNoticeForDialog = notice
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))
                }
            }
        }

        // Notice Editorial Detail Dialog (Pages 26 & 32)
        if (selectedNoticeForDialog != null) {
            val notice = selectedNoticeForDialog!!
            AlertDialog(
                onDismissRequest = { selectedNoticeForDialog = null },
                confirmButton = {
                    TextButton(onClick = { selectedNoticeForDialog = null }) {
                        Text(
                            text = "Close",
                            style = VedaTheme.typography.label,
                            fontWeight = FontWeight.Bold,
                            color = VedaPrimary
                        )
                    }
                },
                title = {
                    Column {
                        if (notice.category.equals("IMPORTANT", ignoreCase = true) || notice.priority.equals("HIGH", true) || notice.priority.equals("URGENT", true)) {
                            VedaStatusBadge(
                                text = "IMPORTANT",
                                style = VedaStatusStyle.WARNING
                            )
                            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
                        }
                        Text(
                            text = notice.title,
                            style = VedaTheme.typography.screenTitle,
                            color = VedaInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${notice.dateText} • ${notice.publisher}",
                            style = VedaTheme.typography.caption,
                            color = VedaPrimary
                        )
                    }
                },
                text = {
                    Column {
                        Text(
                            text = notice.description,
                            style = VedaTheme.typography.body,
                            color = VedaInk
                        )
                        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))
                        Text(
                            text = "Published by ${notice.publisher} • VBSU, Jaunpur",
                            style = VedaTheme.typography.caption,
                            color = VedaMuted
                        )
                    }
                },
                containerColor = VedaSurface,
                shape = VedaShapesInstance.dialog
            )
        }
    }
}

@Composable
private fun EditorialNoticeItem(
    notice: Notice,
    onClick: () -> Unit
) {
    VedaCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = VedaSurface,
        borderColor = VedaBorder,
        shape = VedaShapesInstance.large,
        contentPadding = VedaSpacingInstance.cardPadding
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (notice.category.equals("IMPORTANT", ignoreCase = true) || notice.priority.equals("HIGH", true) || notice.priority.equals("URGENT", true)) {
                        VedaStatusBadge(
                            text = "IMPORTANT",
                            style = VedaStatusStyle.WARNING
                        )
                        Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
                    }
                    Text(
                        text = "${notice.dateText} • ${notice.publisher.uppercase()}",
                        style = VedaTheme.typography.caption,
                        color = VedaMuted
                    )
                }

                if (notice.isUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(VedaPrimary)
                    )
                }
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

            Text(
                text = notice.title,
                style = VedaTheme.typography.sectionTitle,
                color = VedaInk
            )

            if (notice.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))
                Text(
                    text = notice.description,
                    style = VedaTheme.typography.bodySecondary,
                    color = VedaMuted,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Read notice guidelines →",
                    style = VedaTheme.typography.caption,
                    color = VedaPrimary
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Open Notice",
                    tint = VedaMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

package com.veda.vedahostelstudents.ui.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.provider.Settings
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veda.vedahostelstudents.ui.components.VedaCard
import com.veda.vedahostelstudents.ui.components.VedaIconButton
import com.veda.vedahostelstudents.ui.components.VedaStatusBadge
import com.veda.vedahostelstudents.ui.components.VedaStatusStyle
import com.veda.vedahostelstudents.ui.theme.VedaAccentSoft
import com.veda.vedahostelstudents.ui.theme.VedaBorder
import com.veda.vedahostelstudents.ui.theme.VedaCanvas
import com.veda.vedahostelstudents.ui.theme.VedaDivider
import com.veda.vedahostelstudents.ui.theme.VedaInk
import com.veda.vedahostelstudents.ui.theme.VedaMuted
import com.veda.vedahostelstudents.ui.theme.VedaPrimary
import com.veda.vedahostelstudents.ui.theme.VedaShapesInstance
import com.veda.vedahostelstudents.ui.theme.VedaSpacingInstance
import com.veda.vedahostelstudents.ui.theme.VedaSurface
import com.veda.vedahostelstudents.ui.theme.VedaTheme

@Composable
fun NotificationsScreen(
    attendanceReminders: Boolean,
    noticeAlerts: Boolean,
    announcements: Boolean,
    checkReminderEnabled: Boolean,
    onToggleCheckReminder: (Boolean) -> Unit,
    onToggleAttendanceReminders: (Boolean) -> Unit,
    onToggleNoticeAlerts: (Boolean) -> Unit,
    onToggleAnnouncements: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var notificationsAllowed by remember {
        mutableStateOf(
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VedaCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                onClick = onBack,
                tint = VedaInk
            )
            Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
            Text(
                text = "Notifications",
                style = VedaTheme.typography.screenTitle,
                color = VedaInk
            )
            Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))
            VedaStatusBadge(
                text = if (notificationsAllowed) "Permission on" else "Permission off",
                style = if (notificationsAllowed) VedaStatusStyle.SUCCESS else VedaStatusStyle.WARNING
            )
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

        if (!notificationsAllowed) {
            TextButton(onClick = {
                permissionLauncher.launch(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }) { Text("Enable Android notifications", color = VedaPrimary) }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))

        // Notification settings
        VedaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = VedaSurface,
            borderColor = VedaBorder,
            shape = VedaShapesInstance.large,
            contentPadding = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                NotificationToggleRow(
                    title = "Attendance Reminders",
                    subtitle = "Before each attendance session.",
                    checked = attendanceReminders,
                    onCheckedChange = onToggleAttendanceReminders
                )
                NotificationToggleRow(
                    title = "Hostel Notices",
                    subtitle = "When hostel updates are received.",
                    checked = noticeAlerts,
                    onCheckedChange = onToggleNoticeAlerts
                )
                NotificationToggleRow(
                    title = "Important Announcements",
                    subtitle = "Priority hostel updates.",
                    checked = announcements,
                    onCheckedChange = onToggleAnnouncements
                )
                NotificationToggleRow(
                    title = "Check VEDA Reminder",
                    subtitle = "About 4 hours after leaving VEDA; Android may delay it.",
                    checked = checkReminderEnabled,
                    onCheckedChange = onToggleCheckReminder,
                    showDivider = false
                )
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.lg))
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VedaSpacingInstance.cardPadding, vertical = VedaSpacingInstance.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = VedaTheme.typography.body,
                    fontWeight = FontWeight.Bold,
                    color = VedaInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = VedaTheme.typography.caption,
                    color = VedaMuted
                )
            }

            Spacer(modifier = Modifier.width(VedaSpacingInstance.sm))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VedaSurface,
                    checkedTrackColor = VedaPrimary,
                    uncheckedThumbColor = VedaMuted,
                    uncheckedTrackColor = VedaAccentSoft
                )
            )
        }

        if (showDivider) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(VedaDivider)
            )
        }
    }
}

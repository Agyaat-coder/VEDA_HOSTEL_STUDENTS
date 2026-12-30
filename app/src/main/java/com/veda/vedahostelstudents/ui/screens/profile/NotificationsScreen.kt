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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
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
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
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

        Text(
            text = "Stay in the loop, without the noise.",
            style = VedaTheme.typography.sectionTitle,
            color = VedaInk
        )

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xs))

        Text(
            text = "Attendance and Check VEDA reminders are scheduled locally. Hostel notices and important announcements arrive as online updates when connectivity and Android notification permission allow.",
            style = VedaTheme.typography.bodySecondary,
            color = VedaMuted
        )

        if (!notificationsAllowed) {
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }) { Text("Enable Android notifications", color = VedaPrimary) }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

        // Notification Setting Toggles Card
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
                    subtitle = "Local reminder before each attendance session.",
                    checked = attendanceReminders,
                    onCheckedChange = onToggleAttendanceReminders
                )
                NotificationToggleRow(
                    title = "Hostel Notices",
                    subtitle = "Online updates from your warden office.",
                    checked = noticeAlerts,
                    onCheckedChange = onToggleNoticeAlerts
                )
                NotificationToggleRow(
                    title = "Important Announcements",
                    subtitle = "Online priority campus and safety updates.",
                    checked = announcements,
                    onCheckedChange = onToggleAnnouncements
                )
                NotificationToggleRow(
                    title = "Check VEDA Reminder",
                    subtitle = "A local reminder after four hours away from the app.",
                    checked = checkReminderEnabled,
                    onCheckedChange = onToggleCheckReminder,
                    showDivider = false
                )
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xl))

        // ANDROID NOTIFICATION PREVIEW SECTION (PAGES 24 & 31)
        Text(
            text = "ANDROID NOTIFICATION PREVIEW",
            style = VedaTheme.typography.caption,
            color = VedaMuted
        )

        Spacer(modifier = Modifier.height(VedaSpacingInstance.sm))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(VedaSpacingInstance.sm)
        ) {
            // Preview Card 1
            VedaCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = VedaSurface,
                borderColor = VedaBorder,
                shape = VedaShapesInstance.medium,
                contentPadding = VedaSpacingInstance.cardPadding
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VedaAccentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notification",
                            tint = VedaPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(VedaSpacingInstance.md))
                    Column {
                        Text(
                            text = "VEDA SMART STUDENT • now",
                            style = VedaTheme.typography.caption,
                            color = VedaPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Time for evening attendance",
                            style = VedaTheme.typography.body,
                            fontWeight = FontWeight.Bold,
                            color = VedaInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your check-in opens at 05:55 PM.",
                            style = VedaTheme.typography.caption,
                            color = VedaMuted
                        )
                    }
                }
            }

            // Preview Card 2
            VedaCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = VedaSurface,
                borderColor = VedaBorder,
                shape = VedaShapesInstance.medium,
                contentPadding = VedaSpacingInstance.cardPadding
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VedaAccentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notification",
                            tint = VedaPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(VedaSpacingInstance.md))
                    Column {
                        Text(
                            text = "VEDA SMART STUDENT • now",
                            style = VedaTheme.typography.caption,
                            color = VedaPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "New hostel notice",
                            style = VedaTheme.typography.body,
                            fontWeight = FontWeight.Bold,
                            color = VedaInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Diwali Holiday • Tap to read the details.",
                            style = VedaTheme.typography.caption,
                            color = VedaMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.md))

        // Footnote
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VedaSpacingInstance.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Info",
                tint = VedaMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Android notification permissions must be enabled in your device settings.",
                style = VedaTheme.typography.caption,
                color = VedaMuted
            )
        }

        Spacer(modifier = Modifier.height(VedaSpacingInstance.xxl))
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

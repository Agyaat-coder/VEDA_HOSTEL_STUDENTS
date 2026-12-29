package com.veda.vedahostelstudents.data.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.veda.vedahostelstudents.MainActivity
import com.veda.vedahostelstudents.data.repository.StudentNotificationPreferences
import com.veda.vedahostelstudents.data.repository.StudentNotificationType

/**
 * System Notification Manager for VEDA Student App.
 *
 * Handles channel creation and notification delivery with mandatory preference gate enforcement.
 */
object StudentNotificationManager {

    const val CHANNEL_ATTENDANCE = "veda_attendance"
    const val CHANNEL_HOSTEL_NOTICES = "veda_hostel_notices"
    const val CHANNEL_IMPORTANT_ANNOUNCEMENTS = "veda_important_announcements"

    private var channelsCreated = false

    /**
     * Creates notification channels for attendance reminders, hostel notices, and important announcements.
     */
    fun createNotificationChannels(context: Context) {
        if (channelsCreated) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val attendanceChannel = NotificationChannel(
            CHANNEL_ATTENDANCE,
            "Attendance Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Get notified when warden opens an active session"
        }

        val noticesChannel = NotificationChannel(
            CHANNEL_HOSTEL_NOTICES,
            "Hostel Notices",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Receive alerts for new hostel maintenance & news"
        }

        val announcementsChannel = NotificationChannel(
            CHANNEL_IMPORTANT_ANNOUNCEMENTS,
            "Important Announcements",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Urgent broadcasts from Chief Warden"
        }

        notificationManager.createNotificationChannel(attendanceChannel)
        notificationManager.createNotificationChannel(noticesChannel)
        notificationManager.createNotificationChannel(announcementsChannel)

        channelsCreated = true
    }

    /**
     * Attempts to deliver a system notification of specified [type].
     *
     * ALWAYS enforces [StudentNotificationPreferences.shouldDeliverNotification].
     * Returns true if notification was delivered, false if suppressed by preference or permission.
     */
    @SuppressLint("MissingPermission")
    fun postNotification(
        context: Context,
        type: StudentNotificationType,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() % 10000).toInt(),
        noticeId: String = "",
        hostelId: String = ""
    ): Boolean {
        // 1. Mandatory Centralized Delivery Gate Check
        if (!StudentNotificationPreferences.shouldDeliverNotification(context, type)) {
            return false
        }

        // 2. Ensure notification channels exist
        createNotificationChannels(context)

        // 3. Channel Mapping
        val channelId = when (type) {
            StudentNotificationType.ATTENDANCE_REMINDER -> CHANNEL_ATTENDANCE
            StudentNotificationType.HOSTEL_NOTICE -> CHANNEL_HOSTEL_NOTICES
            StudentNotificationType.IMPORTANT_ANNOUNCEMENT -> CHANNEL_IMPORTANT_ANNOUNCEMENTS
        }

        // 4. Intent & PendingIntent Setup for Notification Clicks
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_type", type.name)
            putExtra("type", type.name)
            if (noticeId.isNotBlank()) {
                putExtra("notice_id", noticeId)
                putExtra("noticeId", noticeId)
            }
            if (hostelId.isNotBlank()) {
                putExtra("hostel_id", hostelId)
                putExtra("hostelId", hostelId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(com.veda.vedahostelstudents.R.drawable.ic_veda_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    return false
                }
            }
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notificationId, builder.build())
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Dismisses all active notifications posted by this app (e.g., on sign-out or account switch).
     */
    fun cancelAllNotifications(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancelAll()
        } catch (_: Exception) {
            // Non-critical cleanup
        }
    }
}

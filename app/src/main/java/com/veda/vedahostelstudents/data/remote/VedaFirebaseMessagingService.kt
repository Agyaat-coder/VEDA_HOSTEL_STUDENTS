package com.veda.vedahostelstudents.data.remote

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.veda.vedahostelstudents.data.repository.StudentFcmManager
import com.veda.vedahostelstudents.data.repository.StudentNotificationType
import com.veda.vedahostelstudents.data.util.StudentNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VedaFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val notificationTypeStr = data["type"] ?: data["category"] ?: ""
        val title = remoteMessage.notification?.title ?: data["title"] ?: "Veda Smart Student"
        val body = remoteMessage.notification?.body ?: data["message"] ?: data["body"] ?: ""
        val noticeId = data["noticeId"] ?: ""
        val hostelId = data["hostelId"] ?: ""

        val type = when {
            notificationTypeStr.equals("ATTENDANCE", ignoreCase = true) ||
            notificationTypeStr.equals("ATTENDANCE_REMINDER", ignoreCase = true) -> {
                StudentNotificationType.ATTENDANCE_REMINDER
            }
            notificationTypeStr.equals("ANNOUNCEMENT", ignoreCase = true) ||
            notificationTypeStr.equals("IMPORTANT_ANNOUNCEMENT", ignoreCase = true) ||
            data["priority"]?.equals("URGENT", ignoreCase = true) == true -> {
                StudentNotificationType.IMPORTANT_ANNOUNCEMENT
            }
            else -> {
                StudentNotificationType.HOSTEL_NOTICE
            }
        }

        // Enforces client-side preference check and posts system notification with intent payload
        StudentNotificationManager.postNotification(
            context = applicationContext,
            type = type,
            title = title,
            message = body,
            noticeId = noticeId,
            hostelId = hostelId
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                StudentFcmManager.saveTokenToServer(applicationContext, token)
            }
        }
    }
}

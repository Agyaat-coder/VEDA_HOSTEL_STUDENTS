package com.veda.vedahostelstudents.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.repository.StudentNotificationType
import com.veda.vedahostelstudents.data.util.StudentNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver triggered by system AlarmManager when a local attendance reminder time arrives.
 *
 * Verifies local Room database state before posting notification:
 * If app was opened during session or attendance was marked, suppressed locally.
 */
class AttendanceReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        val dateStr = intent.getStringExtra(AttendanceReminderScheduler.EXTRA_DATE) ?: ""
        val sessionTypeStr = intent.getStringExtra(AttendanceReminderScheduler.EXTRA_SESSION_TYPE) ?: ""
        val reminderIndex = intent.getIntExtra(AttendanceReminderScheduler.EXTRA_REMINDER_INDEX, 0)
        val title = intent.getStringExtra(AttendanceReminderScheduler.EXTRA_TITLE) ?: "Attendance Reminder"
        val body = intent.getStringExtra(AttendanceReminderScheduler.EXTRA_BODY) ?: "Attendance session is open."

        if (dateStr.isBlank() || sessionTypeStr.isBlank()) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                val stateId = "${dateStr}_$sessionTypeStr"
                val state = db.reminderDao().getState(stateId)

                // If app was opened during session or attendance was already marked/cancelled, suppress notification
                if (state != null && (state.appOpenedDuringSession || state.attendanceMarked || state.remindersCancelled)) {
                    pendingResult.finish()
                    return@launch
                }

                val notificationId = AttendanceReminderScheduler.generateRequestCode(dateStr, sessionTypeStr, reminderIndex)

                StudentNotificationManager.postNotification(
                    context = context,
                    type = StudentNotificationType.ATTENDANCE_REMINDER,
                    title = title,
                    message = body,
                    notificationId = notificationId
                )
            } catch (_: Exception) {
                // Ignore failure gracefully
            } finally {
                pendingResult.finish()
            }
        }
    }
}

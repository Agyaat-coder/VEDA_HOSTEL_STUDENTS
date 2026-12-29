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

        if (intent.action == AttendanceReminderScheduler.ACTION_REFRESH) {
            CoroutineScope(Dispatchers.IO).launch {
                try { AttendanceReminderManager.restoreOffline(context) }
                catch (_: Exception) {
                    if (AttendanceReminderManager.isActive(context))
                        AttendanceReminderScheduler.scheduleDailyRefresh(context)
                }
                finally { pendingResult.finish() }
            }
            return
        }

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
                if (!AttendanceReminderManager.isActive(context)) return@launch
                val db = AttendanceReminderDatabase.getInstance(context)
                val stateId = "${dateStr}_$sessionTypeStr"
                val state = db.reminderDao().getState(stateId)

                // If app was opened during session or attendance was already marked/cancelled, suppress notification
                val schedule = db.reminderDao().getSchedule(stateId)
                if (!AttendanceReminderPolicy.shouldDeliver(System.currentTimeMillis(), schedule, state?.attendanceMarked == true)) {
                    return@launch
                }

                val notificationId = AttendanceReminderScheduler.generateRequestCode(dateStr, sessionTypeStr, reminderIndex)

                if (!AttendanceReminderManager.isActive(context)) return@launch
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

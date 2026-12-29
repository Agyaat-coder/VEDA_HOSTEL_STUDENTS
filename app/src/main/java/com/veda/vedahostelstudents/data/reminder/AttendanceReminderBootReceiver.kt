package com.veda.vedahostelstudents.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * BroadcastReceiver triggered when device reboots.
 *
 * Restores local attendance reminders from local Room database without contacting Firebase.
 */
class AttendanceReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                val tz = TimeZone.getTimeZone("Asia/Kolkata")
                val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
                val todayStr = dateSdf.format(Date())

                val schedules = db.reminderDao().getSchedulesForDate(todayStr)

                schedules.forEach { schedule ->
                    val state = db.reminderDao().getState(schedule.id)
                    val isHandled = state != null && (state.appOpenedDuringSession || state.attendanceMarked || state.remindersCancelled)

                    if (!isHandled) {
                        val sessionType = if (schedule.sessionType.equals("EVENING", ignoreCase = true)) {
                            AttendanceSessionType.EVENING
                        } else {
                            AttendanceSessionType.MORNING
                        }

                        val timesList = schedule.reminderTimes.split(",").map { it.trim() }.filter { it.isNotBlank() }

                        if (timesList.isNotEmpty()) {
                            AttendanceReminderScheduler.scheduleReminders(
                                context = context,
                                dateStr = schedule.date,
                                sessionType = sessionType,
                                startTime24 = schedule.startTime,
                                endTime24 = schedule.endTime,
                                reminderTimes = timesList,
                                timeZoneId = "Asia/Kolkata"
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore error on boot restore
            } finally {
                pendingResult.finish()
            }
        }
    }
}

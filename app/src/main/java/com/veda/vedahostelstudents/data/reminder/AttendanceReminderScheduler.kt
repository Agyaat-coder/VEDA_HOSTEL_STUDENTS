package com.veda.vedahostelstudents.data.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Handles scheduling and cancelling system AlarmManager alarms for attendance reminders.
 *
 * Uses deterministic Request Codes derived from date, sessionType, and reminder index
 * to guarantee exact update/cancellation without duplicate alarms.
 */
object AttendanceReminderScheduler {

    const val ACTION_REFRESH = "com.veda.vedahostelstudents.REMINDER_REFRESH"
    private const val REFRESH_REQUEST = 7137201
    const val EXTRA_DATE = "extra_date"
    const val EXTRA_SESSION_TYPE = "extra_session_type"
    const val EXTRA_REMINDER_INDEX = "extra_reminder_index"
    const val EXTRA_TOTAL_REMINDERS = "extra_total_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun scheduleDailyRefresh(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val next = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 10)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val intent = Intent(context, AttendanceReminderReceiver::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(context, REFRESH_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending) }
        catch (_: SecurityException) { manager.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending) }
    }

    fun cancelDailyRefresh(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AttendanceReminderReceiver::class.java).setAction(ACTION_REFRESH)
        PendingIntent.getBroadcast(context, REFRESH_REQUEST, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    fun generateRequestCode(date: String, sessionType: String, index: Int): Int {
        val key = "${date}_${sessionType}_$index"
        return key.hashCode() and 0x7FFFFFFF
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleReminders(
        context: Context,
        dateStr: String, // "yyyy-MM-dd"
        sessionType: AttendanceSessionType,
        startTime24: String,
        endTime24: String,
        reminderTimes: List<String>,
        timeZoneId: String = "Asia/Kolkata"
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Asia/Kolkata" })

        val dateParts = dateStr.split("-")
        val year = dateParts.getOrNull(0)?.toIntOrNull() ?: return
        val month = (dateParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = dateParts.getOrNull(2)?.toIntOrNull() ?: return

        val totalReminders = reminderTimes.size

        reminderTimes.forEachIndexed { index, time24 ->
            val timeMins = AttendanceReminderCalculator.parseTimeToMins(time24)
            val cal = Calendar.getInstance(tz).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, timeMins / 60)
                set(Calendar.MINUTE, timeMins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val targetMillis = cal.timeInMillis
            val nowMillis = System.currentTimeMillis()

            // Only schedule future reminders
            if (targetMillis > nowMillis) {
                val (title, body) = buildNotificationContent(sessionType, index, totalReminders)
                val requestCode = generateRequestCode(dateStr, sessionType.name, index)

                val intent = Intent(context, AttendanceReminderReceiver::class.java).apply {
                    putExtra(EXTRA_DATE, dateStr)
                    putExtra(EXTRA_SESSION_TYPE, sessionType.name)
                    putExtra(EXTRA_REMINDER_INDEX, index)
                    putExtra(EXTRA_TOTAL_REMINDERS, totalReminders)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_BODY, body)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                        } else {
                            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                        }
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                    }
                } catch (_: Exception) {
                    try {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, targetMillis, pendingIntent)
                    } catch (_: Exception) {
                        // Safe fallback
                    }
                }
            }
        }
    }

    fun cancelReminders(
        context: Context,
        dateStr: String,
        sessionType: AttendanceSessionType,
        maxIndicesToCheck: Int = 5
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        for (index in 0 until maxIndicesToCheck) {
            val requestCode = generateRequestCode(dateStr, sessionType.name, index)
            val intent = Intent(context, AttendanceReminderReceiver::class.java)

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            if (pendingIntent != null) {
                try {
                    alarmManager.cancel(pendingIntent)
                } catch (_: Exception) {
                    // Ignore
                }
                pendingIntent.cancel()
            }
        }
    }

    fun buildNotificationContent(
        sessionType: AttendanceSessionType,
        index: Int,
        totalReminders: Int
    ): Pair<String, String> {
        val displayName = when (sessionType) {
            AttendanceSessionType.MORNING -> "Morning Attendance"
            AttendanceSessionType.EVENING -> "Evening Attendance"
        }

        return when {
            index == 0 -> {
                Pair(
                    displayName,
                    "$displayName is now open. Don't forget to mark your attendance."
                )
            }
            index == totalReminders - 1 -> {
                Pair(
                    "$displayName Closing Soon",
                    "$displayName closes soon. Mark your attendance if you haven't already."
                )
            }
            else -> {
                Pair(
                    "$displayName Reminder",
                    "Your ${displayName.lowercase(Locale.getDefault())} session is still open."
                )
            }
        }
    }
}

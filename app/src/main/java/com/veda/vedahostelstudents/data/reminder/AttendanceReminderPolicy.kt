package com.veda.vedahostelstudents.data.reminder

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Pure date and delivery rules shared by scheduling and reminder receivers. */
object AttendanceReminderPolicy {
    private fun indiaCalendar(now: Long) = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        .apply { timeInMillis = now }

    fun nextDates(now: Long, count: Int): List<String> {
        require(count in 1..31)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        val first = indiaCalendar(now)
        return (0 until count).map { offset ->
            val day = first.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, offset)
            fmt.format(day.time)
        }
    }

    fun shouldDeliver(now: Long, schedule: AttendanceReminderScheduleEntity?, marked: Boolean): Boolean {
        if (schedule == null || marked || nextDates(now, 1).single() != schedule.date) return false
        if (AttendanceReminderCalculator.calculateReminderTimes(schedule.startTime, schedule.endTime).isEmpty()) return false
        val calendar = indiaCalendar(now)
        val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val start = AttendanceReminderCalculator.parseTimeToMins(schedule.startTime)
        val end = AttendanceReminderCalculator.parseTimeToMins(schedule.endTime)
        return minute >= start && minute < end
    }
}

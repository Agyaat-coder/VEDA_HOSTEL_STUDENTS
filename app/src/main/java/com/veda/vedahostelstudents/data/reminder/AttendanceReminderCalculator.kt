package com.veda.vedahostelstudents.data.reminder

import java.util.Locale

/**
 * Deterministic reminder calculation algorithm for VEDA local attendance reminders.
 *
 * At the session start, ten minutes later and twenty minutes later, with
 * reminders at or after the end excluded.
 */
object AttendanceReminderCalculator {

    fun calculateReminderTimes(startTime24: String, endTime24: String): List<String> {
        val timePattern = Regex("^(?:[01][0-9]|2[0-3]):[0-5][0-9]$")
        if (!timePattern.matches(startTime24.trim()) || !timePattern.matches(endTime24.trim())) return emptyList()
        val startMins = parseTimeToMins(startTime24)
        val endMins = parseTimeToMins(endTime24)

        val duration = endMins - startMins
        if (duration <= 0) return emptyList()

        return listOf(startMins, startMins + 10, startMins + 20)
            .filter { it >= startMins && it < endMins }
            .distinct()
            .sorted()
            .map { formatMinsToTime(it) }
    }

    fun parseTimeToMins(timeStr: String): Int {
        if (timeStr.isBlank()) return 0
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun formatMinsToTime(mins: Int): String {
        val normalizedMins = (mins % (24 * 60) + (24 * 60)) % (24 * 60)
        val h = normalizedMins / 60
        val m = normalizedMins % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }
}

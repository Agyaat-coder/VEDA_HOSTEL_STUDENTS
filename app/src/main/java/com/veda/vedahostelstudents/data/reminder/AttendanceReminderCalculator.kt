package com.veda.vedahostelstudents.data.reminder

import java.util.Locale

/**
 * Deterministic reminder calculation algorithm for VEDA local attendance reminders.
 *
 * Adapts to session duration without hardcoding times:
 * - SESSION >= 90 MINUTES: start + 10m, midpoint, end - 15m
 * - SESSION BETWEEN 45 AND 90 MINUTES: start + 10m, end - 10m
 * - SESSION < 45 MINUTES: shortly after start, shortly before end
 */
object AttendanceReminderCalculator {

    fun calculateReminderTimes(startTime24: String, endTime24: String): List<String> {
        val startMins = parseTimeToMins(startTime24)
        val endMins = parseTimeToMins(endTime24)

        val duration = endMins - startMins
        if (duration <= 0) return emptyList()

        val candidatesMins = mutableListOf<Int>()

        when {
            duration >= 90 -> {
                candidatesMins.add(startMins + 10)
                candidatesMins.add(startMins + (duration / 2))
                candidatesMins.add(endMins - 15)
            }
            duration in 45..89 -> {
                candidatesMins.add(startMins + 10)
                candidatesMins.add(endMins - 10)
            }
            else -> {
                val offset = kotlin.math.min(5, kotlin.math.max(2, duration / 6))
                candidatesMins.add(startMins + offset)
                candidatesMins.add(endMins - offset)
            }
        }

        return candidatesMins
            .filter { it > startMins && it < endMins }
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

package com.veda.vedahostelstudents.data.reminder

/**
 * Local cache of attendance schedule for a given date and session type (MORNING / EVENING).
 * Used as source of truth for local reminder scheduling.
 */
data class AttendanceReminderScheduleEntity(
    val id: String, // e.g. "2026-10-08_MORNING"
    val date: String, // "yyyy-MM-dd"
    val sessionType: String, // "MORNING" or "EVENING"
    val startTime: String, // "07:00"
    val endTime: String, // "09:00"
    val reminderTimes: String, // "07:10,08:00,08:45"
    val scheduleHash: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Local reminder state tracking whether app was opened during session or attendance was marked.
 * This state is purely local and NEVER written to Firestore.
 */
data class AttendanceReminderStateEntity(
    val id: String, // e.g. "2026-10-08_MORNING"
    val date: String, // "yyyy-MM-dd"
    val sessionType: String, // "MORNING" or "EVENING"
    val appOpenedDuringSession: Boolean = false,
    val attendanceMarked: Boolean = false,
    val remindersCancelled: Boolean = false,
    val lastScheduledAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

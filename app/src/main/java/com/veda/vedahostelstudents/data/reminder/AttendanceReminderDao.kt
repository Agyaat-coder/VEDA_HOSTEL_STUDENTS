package com.veda.vedahostelstudents.data.reminder

interface AttendanceReminderDao {
    suspend fun insertOrUpdateSchedule(schedule: AttendanceReminderScheduleEntity)
    suspend fun getSchedule(id: String): AttendanceReminderScheduleEntity?
    suspend fun getSchedulesForDate(date: String): List<AttendanceReminderScheduleEntity>
    suspend fun getLatestSchedule(sessionType: String): AttendanceReminderScheduleEntity?
    suspend fun insertOrUpdateState(state: AttendanceReminderStateEntity)
    suspend fun getState(id: String): AttendanceReminderStateEntity?
    suspend fun getStatesForDate(date: String): List<AttendanceReminderStateEntity>
    suspend fun deleteSchedulesOlderThan(cutoffDate: String)
    suspend fun deleteStatesOlderThan(cutoffDate: String)
    suspend fun clearAllSchedules()
    suspend fun clearAllStates()
}

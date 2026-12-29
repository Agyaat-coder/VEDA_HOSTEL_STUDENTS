package com.veda.vedahostelstudents.data.reminder

import android.content.Context
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Main Orchestrator for VEDA Local Attendance Reminders.
 *
 * Local-First Architecture:
 * - Operates entirely from Room local database and system AlarmManager.
 * - Synchronizes schedule reads from HostelRepository (source of truth).
 * - Performs ZERO notification writes or collections in Firestore.
 */
object AttendanceReminderManager {

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        cleanUpOldRecords(context)
    }

    fun clearAllData(context: Context) {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val todayStr = dateSdf.format(Date())
        try {
            AttendanceReminderScheduler.cancelReminders(context, todayStr, AttendanceSessionType.MORNING)
            AttendanceReminderScheduler.cancelReminders(context, todayStr, AttendanceSessionType.EVENING)
        } catch (_: Exception) {
            // Non-critical cleanup
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                db.reminderDao().clearAllSchedules()
                db.reminderDao().clearAllStates()
            } catch (_: Exception) {
                // Non-critical cleanup
            }
        }
    }

    private fun cleanUpOldRecords(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                val tz = TimeZone.getTimeZone("Asia/Kolkata")
                val cal = Calendar.getInstance(tz).apply {
                    add(Calendar.DAY_OF_YEAR, -7)
                }
                val cutoffSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
                val cutoffDateStr = cutoffSdf.format(cal.time)

                db.reminderDao().deleteSchedulesOlderThan(cutoffDateStr)
                db.reminderDao().deleteStatesOlderThan(cutoffDateStr)
            } catch (_: Exception) {
                // Non-critical cleanup failure
            }
        }
    }

    fun onScheduleUpdated(context: Context, scheduleConfig: AttendanceScheduleConfig) {
        if (!scheduleConfig.isConfigured) return

        val mStart = scheduleConfig.morningStart
        val mEnd = scheduleConfig.morningEnd
        val eStart = scheduleConfig.eveningStart
        val eEnd = scheduleConfig.eveningEnd

        if (mStart.isBlank() || mEnd.isBlank() || eStart.isBlank() || eEnd.isBlank()) return

        val timeZoneId = scheduleConfig.timezone.ifBlank { "Asia/Kolkata" }
        val tz = TimeZone.getTimeZone(timeZoneId)
        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
        val todayStr = dateSdf.format(Date())

        val scheduleHash = "${mStart}_${mEnd}_${eStart}_${eEnd}"

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)

                // 1. Process Morning Session
                processSessionSchedule(
                    context = context,
                    db = db,
                    dateStr = todayStr,
                    sessionType = AttendanceSessionType.MORNING,
                    startTime = mStart,
                    endTime = mEnd,
                    scheduleHash = scheduleHash,
                    timeZoneId = timeZoneId
                )

                // 2. Process Evening Session
                processSessionSchedule(
                    context = context,
                    db = db,
                    dateStr = todayStr,
                    sessionType = AttendanceSessionType.EVENING,
                    startTime = eStart,
                    endTime = eEnd,
                    scheduleHash = scheduleHash,
                    timeZoneId = timeZoneId
                )
            } catch (_: Exception) {
                // Ignore schedule processing error
            }
        }
    }

    private suspend fun processSessionSchedule(
        context: Context,
        db: AttendanceReminderDatabase,
        dateStr: String,
        sessionType: AttendanceSessionType,
        startTime: String,
        endTime: String,
        scheduleHash: String,
        timeZoneId: String
    ) {
        val scheduleId = "${dateStr}_${sessionType.name}"
        val existingSchedule = db.reminderDao().getSchedule(scheduleId)
        val calculatedTimes = AttendanceReminderCalculator.calculateReminderTimes(startTime, endTime)
        val timesString = calculatedTimes.joinToString(",")

        val isScheduleChanged = existingSchedule == null || existingSchedule.scheduleHash != scheduleHash

        if (isScheduleChanged) {
            // Cancel previous reminders if schedule changed
            AttendanceReminderScheduler.cancelReminders(context, dateStr, sessionType)

            val newSchedule = AttendanceReminderScheduleEntity(
                id = scheduleId,
                date = dateStr,
                sessionType = sessionType.name,
                startTime = startTime,
                endTime = endTime,
                reminderTimes = timesString,
                scheduleHash = scheduleHash,
                updatedAt = System.currentTimeMillis()
            )
            db.reminderDao().insertOrUpdateSchedule(newSchedule)
        }

        // Check local state
        val state = db.reminderDao().getState(scheduleId)
        val isHandled = state != null && (state.appOpenedDuringSession || state.attendanceMarked || state.remindersCancelled)

        if (!isHandled && calculatedTimes.isNotEmpty()) {
            AttendanceReminderScheduler.scheduleReminders(
                context = context,
                dateStr = dateStr,
                sessionType = sessionType,
                startTime24 = startTime,
                endTime24 = endTime,
                reminderTimes = calculatedTimes,
                timeZoneId = timeZoneId
            )

            val updatedState = (state ?: AttendanceReminderStateEntity(
                id = scheduleId,
                date = dateStr,
                sessionType = sessionType.name
            )).copy(
                lastScheduledAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            db.reminderDao().insertOrUpdateState(updatedState)
        }
    }

    fun onAppForegroundOpened(context: Context, scheduleConfig: AttendanceScheduleConfig? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                val tz = TimeZone.getTimeZone("Asia/Kolkata")
                val cal = Calendar.getInstance(tz)
                val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

                val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
                val todayStr = dateSdf.format(cal.time)

                // Read schedule from parameter, or DB, or HostelRepository
                val mStartMins: Int
                val mEndMins: Int
                val eStartMins: Int
                val eEndMins: Int

                if (scheduleConfig != null && scheduleConfig.isConfigured) {
                    mStartMins = AttendanceReminderCalculator.parseTimeToMins(scheduleConfig.morningStart)
                    mEndMins = AttendanceReminderCalculator.parseTimeToMins(scheduleConfig.morningEnd)
                    eStartMins = AttendanceReminderCalculator.parseTimeToMins(scheduleConfig.eveningStart)
                    eEndMins = AttendanceReminderCalculator.parseTimeToMins(scheduleConfig.eveningEnd)
                } else {
                    val mSched = db.reminderDao().getSchedule("${todayStr}_MORNING")
                    val eSched = db.reminderDao().getSchedule("${todayStr}_EVENING")

                    if (mSched != null && eSched != null) {
                        mStartMins = AttendanceReminderCalculator.parseTimeToMins(mSched.startTime)
                        mEndMins = AttendanceReminderCalculator.parseTimeToMins(mSched.endTime)
                        eStartMins = AttendanceReminderCalculator.parseTimeToMins(eSched.startTime)
                        eEndMins = AttendanceReminderCalculator.parseTimeToMins(eSched.endTime)
                    } else {
                        return@launch
                    }
                }

                // MORNING SESSION CHECK
                if (com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository.isMinuteInWindow(currentMins, mStartMins, mEndMins)) {
                    val stateId = "${todayStr}_MORNING"
                    val state = db.reminderDao().getState(stateId) ?: AttendanceReminderStateEntity(
                        id = stateId,
                        date = todayStr,
                        sessionType = "MORNING"
                    )

                    val updatedState = state.copy(
                        appOpenedDuringSession = true,
                        remindersCancelled = true,
                        updatedAt = System.currentTimeMillis()
                    )
                    db.reminderDao().insertOrUpdateState(updatedState)

                    AttendanceReminderScheduler.cancelReminders(context, todayStr, AttendanceSessionType.MORNING)
                }

                // EVENING SESSION CHECK
                if (com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository.isMinuteInWindow(currentMins, eStartMins, eEndMins)) {
                    val stateId = "${todayStr}_EVENING"
                    val state = db.reminderDao().getState(stateId) ?: AttendanceReminderStateEntity(
                        id = stateId,
                        date = todayStr,
                        sessionType = "EVENING"
                    )

                    val updatedState = state.copy(
                        appOpenedDuringSession = true,
                        remindersCancelled = true,
                        updatedAt = System.currentTimeMillis()
                    )
                    db.reminderDao().insertOrUpdateState(updatedState)

                    AttendanceReminderScheduler.cancelReminders(context, todayStr, AttendanceSessionType.EVENING)
                }
            } catch (_: Exception) {
                // Ignore failure
            }
        }
    }

    fun onAttendanceMarked(context: Context, sessionType: AttendanceSessionType) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AttendanceReminderDatabase.getInstance(context)
                val tz = TimeZone.getTimeZone("Asia/Kolkata")
                val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
                val todayStr = dateSdf.format(Date())

                val stateId = "${todayStr}_${sessionType.name}"
                val state = db.reminderDao().getState(stateId) ?: AttendanceReminderStateEntity(
                    id = stateId,
                    date = todayStr,
                    sessionType = sessionType.name
                )

                val updatedState = state.copy(
                    attendanceMarked = true,
                    remindersCancelled = true,
                    updatedAt = System.currentTimeMillis()
                )
                db.reminderDao().insertOrUpdateState(updatedState)

                AttendanceReminderScheduler.cancelReminders(context, todayStr, sessionType)
            } catch (_: Exception) {
                // Ignore failure
            }
        }
    }
}

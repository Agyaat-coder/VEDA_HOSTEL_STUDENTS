package com.veda.vedahostelstudents.data.reminder

import android.content.Context
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig
import com.veda.vedahostelstudents.data.repository.HostelRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong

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
    private val scheduleMutex = Mutex()
    private const val CONTROL = "attendance_reminder_control"
    private const val ACTIVE = "active"
    private const val OWNER = "owner"
    private const val HORIZON_DAYS = 8
    private val generation = AtomicLong()

    internal fun isActive(context: Context): Boolean {
        val prefs = context.getSharedPreferences(CONTROL, Context.MODE_PRIVATE)
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        return uid != null && prefs.getBoolean(ACTIVE, false) && prefs.getString(OWNER, null) == uid
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        cleanUpOldRecords(context)
    }

    fun clearAllData(context: Context) {
        val clearGeneration = generation.incrementAndGet()
        context.getSharedPreferences(CONTROL, Context.MODE_PRIVATE).edit().putBoolean(ACTIVE, false).commit()
        AttendanceReminderScheduler.cancelDailyRefresh(context)
        CoroutineScope(Dispatchers.IO).launch {
            scheduleMutex.withLock {
                if (generation.get() != clearGeneration) return@withLock
                clearLocked(context)
                context.getSharedPreferences(CONTROL, Context.MODE_PRIVATE).edit().remove(OWNER).apply()
            }
        }
    }

    private suspend fun clearLocked(context: Context) {
        AttendanceReminderPolicy.nextDates(System.currentTimeMillis(), HORIZON_DAYS).forEach { day ->
            AttendanceReminderScheduler.cancelReminders(context, day, AttendanceSessionType.MORNING)
            AttendanceReminderScheduler.cancelReminders(context, day, AttendanceSessionType.EVENING)
        }
        val dao = AttendanceReminderDatabase.getInstance(context).reminderDao()
        dao.clearAllSchedules()
        dao.clearAllStates()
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
        val student = HostelRepository.student.value
        if (!student.isActivated || student.hostelId != scheduleConfig.hostelId) return
        if (!scheduleConfig.isConfigured) {
            clearAllData(context)
            return
        }
        val times = listOf(scheduleConfig.morningStart, scheduleConfig.morningEnd,
            scheduleConfig.eveningStart, scheduleConfig.eveningEnd)
        if (times.any { it.isBlank() } ||
            AttendanceReminderCalculator.calculateReminderTimes(times[0], times[1]).isEmpty() ||
            AttendanceReminderCalculator.calculateReminderTimes(times[2], times[3]).isEmpty()) {
            clearAllData(context)
            return
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val sequence = generation.incrementAndGet()
        CoroutineScope(Dispatchers.IO).launch {
            scheduleMutex.withLock {
                if (generation.get() != sequence || FirebaseAuth.getInstance().currentUser?.uid != uid) return@withLock
                val prefs = context.getSharedPreferences(CONTROL, Context.MODE_PRIVATE)
                if (prefs.getString(OWNER, null)?.let { it != uid } == true) clearLocked(context)
                prefs.edit().putString(OWNER, uid).putBoolean(ACTIVE, true).commit()
                if (!isActive(context)) return@withLock
                scheduleHorizon(context, times)
            }
        }
    }

    fun restoreCachedSchedule(context: Context) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val prefs = context.getSharedPreferences(CONTROL, Context.MODE_PRIVATE)
        if (prefs.getString(OWNER, null)?.let { it != uid } == true) return
        prefs.edit().putString(OWNER, uid).putBoolean(ACTIVE, true).apply()
        CoroutineScope(Dispatchers.IO).launch {
            try { restoreOffline(context) } catch (_: Exception) { }
        }
    }

    private suspend fun scheduleHorizon(context: Context, times: List<String>) {
        val db = AttendanceReminderDatabase.getInstance(context)
        val hash = times.joinToString("_") + "_v2"
        AttendanceReminderPolicy.nextDates(System.currentTimeMillis(), HORIZON_DAYS).forEach { day ->
            if (!isActive(context)) return
            processSessionSchedule(context, db, day, AttendanceSessionType.MORNING, times[0], times[1], hash, "Asia/Kolkata")
            processSessionSchedule(context, db, day, AttendanceSessionType.EVENING, times[2], times[3], hash, "Asia/Kolkata")
        }
        if (isActive(context)) AttendanceReminderScheduler.scheduleDailyRefresh(context)
    }

    suspend fun restoreOffline(context: Context) {
        scheduleMutex.withLock {
            if (!isActive(context)) return
            val dao = AttendanceReminderDatabase.getInstance(context).reminderDao()
            val morning = dao.getLatestSchedule("MORNING")
            val evening = dao.getLatestSchedule("EVENING")
            if (morning != null && evening != null) {
                scheduleHorizon(context, listOf(morning.startTime, morning.endTime, evening.startTime, evening.endTime))
            } else {
                AttendanceReminderScheduler.scheduleDailyRefresh(context)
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
        val isHandled = state?.attendanceMarked == true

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

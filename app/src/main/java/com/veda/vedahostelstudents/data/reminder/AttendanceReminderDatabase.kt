package com.veda.vedahostelstudents.data.reminder

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thread-safe SQLite Local Database implementation for Attendance Reminder Schedule & State.
 *
 * Implements [AttendanceReminderDao] to provide full persistence without external code generators.
 */
class AttendanceReminderDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION),
    AttendanceReminderDao {

    companion object {
        private const val DATABASE_NAME = "veda_attendance_reminders.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_SCHEDULE = "attendance_reminder_schedule"
        private const val TABLE_STATE = "attendance_reminder_state"

        @Volatile
        private var INSTANCE: AttendanceReminderDatabase? = null

        fun getInstance(context: Context): AttendanceReminderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AttendanceReminderDatabase(context).also { INSTANCE = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SCHEDULE (
                id TEXT PRIMARY KEY,
                date TEXT NOT NULL,
                session_type TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                reminder_times TEXT NOT NULL,
                schedule_hash TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_STATE (
                id TEXT PRIMARY KEY,
                date TEXT NOT NULL,
                session_type TEXT NOT NULL,
                app_opened_during_session INTEGER NOT NULL,
                attendance_marked INTEGER NOT NULL,
                reminders_cancelled INTEGER NOT NULL,
                last_scheduled_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SCHEDULE")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_STATE")
        onCreate(db)
    }

    fun reminderDao(): AttendanceReminderDao = this

    override suspend fun getLatestSchedule(sessionType: String): AttendanceReminderScheduleEntity? = withContext(Dispatchers.IO) {
        val cursor = readableDatabase.query(TABLE_SCHEDULE, arrayOf("id"), "session_type = ?",
            arrayOf(sessionType), null, null, "date DESC", "1")
        val id = cursor.use { if (it.moveToFirst()) it.getString(0) else null }
        id?.let { getSchedule(it) }
    }

    override suspend fun insertOrUpdateSchedule(schedule: AttendanceReminderScheduleEntity) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", schedule.id)
            put("date", schedule.date)
            put("session_type", schedule.sessionType)
            put("start_time", schedule.startTime)
            put("end_time", schedule.endTime)
            put("reminder_times", schedule.reminderTimes)
            put("schedule_hash", schedule.scheduleHash)
            put("created_at", schedule.createdAt)
            put("updated_at", schedule.updatedAt)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_SCHEDULE,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        Unit
    }

    override suspend fun getSchedule(id: String): AttendanceReminderScheduleEntity? = withContext(Dispatchers.IO) {
        val cursor = readableDatabase.query(
            TABLE_SCHEDULE,
            null,
            "id = ?",
            arrayOf(id),
            null,
            null,
            null
        )
        cursor.use { c ->
            if (c.moveToFirst()) {
                AttendanceReminderScheduleEntity(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    date = c.getString(c.getColumnIndexOrThrow("date")),
                    sessionType = c.getString(c.getColumnIndexOrThrow("session_type")),
                    startTime = c.getString(c.getColumnIndexOrThrow("start_time")),
                    endTime = c.getString(c.getColumnIndexOrThrow("end_time")),
                    reminderTimes = c.getString(c.getColumnIndexOrThrow("reminder_times")),
                    scheduleHash = c.getString(c.getColumnIndexOrThrow("schedule_hash")),
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                )
            } else null
        }
    }

    override suspend fun getSchedulesForDate(date: String): List<AttendanceReminderScheduleEntity> = withContext(Dispatchers.IO) {
        val list = mutableListOf<AttendanceReminderScheduleEntity>()
        val cursor = readableDatabase.query(
            TABLE_SCHEDULE,
            null,
            "date = ?",
            arrayOf(date),
            null,
            null,
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    AttendanceReminderScheduleEntity(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        sessionType = c.getString(c.getColumnIndexOrThrow("session_type")),
                        startTime = c.getString(c.getColumnIndexOrThrow("start_time")),
                        endTime = c.getString(c.getColumnIndexOrThrow("end_time")),
                        reminderTimes = c.getString(c.getColumnIndexOrThrow("reminder_times")),
                        scheduleHash = c.getString(c.getColumnIndexOrThrow("schedule_hash")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                    )
                )
            }
        }
        list
    }

    override suspend fun insertOrUpdateState(state: AttendanceReminderStateEntity) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", state.id)
            put("date", state.date)
            put("session_type", state.sessionType)
            put("app_opened_during_session", if (state.appOpenedDuringSession) 1 else 0)
            put("attendance_marked", if (state.attendanceMarked) 1 else 0)
            put("reminders_cancelled", if (state.remindersCancelled) 1 else 0)
            put("last_scheduled_at", state.lastScheduledAt)
            put("updated_at", state.updatedAt)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_STATE,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        Unit
    }

    override suspend fun getState(id: String): AttendanceReminderStateEntity? = withContext(Dispatchers.IO) {
        val cursor = readableDatabase.query(
            TABLE_STATE,
            null,
            "id = ?",
            arrayOf(id),
            null,
            null,
            null
        )
        cursor.use { c ->
            if (c.moveToFirst()) {
                AttendanceReminderStateEntity(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    date = c.getString(c.getColumnIndexOrThrow("date")),
                    sessionType = c.getString(c.getColumnIndexOrThrow("session_type")),
                    appOpenedDuringSession = c.getInt(c.getColumnIndexOrThrow("app_opened_during_session")) == 1,
                    attendanceMarked = c.getInt(c.getColumnIndexOrThrow("attendance_marked")) == 1,
                    remindersCancelled = c.getInt(c.getColumnIndexOrThrow("reminders_cancelled")) == 1,
                    lastScheduledAt = c.getLong(c.getColumnIndexOrThrow("last_scheduled_at")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                )
            } else null
        }
    }

    override suspend fun getStatesForDate(date: String): List<AttendanceReminderStateEntity> = withContext(Dispatchers.IO) {
        val list = mutableListOf<AttendanceReminderStateEntity>()
        val cursor = readableDatabase.query(
            TABLE_STATE,
            null,
            "date = ?",
            arrayOf(date),
            null,
            null,
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    AttendanceReminderStateEntity(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        sessionType = c.getString(c.getColumnIndexOrThrow("session_type")),
                        appOpenedDuringSession = c.getInt(c.getColumnIndexOrThrow("app_opened_during_session")) == 1,
                        attendanceMarked = c.getInt(c.getColumnIndexOrThrow("attendance_marked")) == 1,
                        remindersCancelled = c.getInt(c.getColumnIndexOrThrow("reminders_cancelled")) == 1,
                        lastScheduledAt = c.getLong(c.getColumnIndexOrThrow("last_scheduled_at")),
                        updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                    )
                )
            }
        }
        list
    }

    override suspend fun deleteSchedulesOlderThan(cutoffDate: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_SCHEDULE, "date < ?", arrayOf(cutoffDate))
        Unit
    }

    override suspend fun deleteStatesOlderThan(cutoffDate: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_STATE, "date < ?", arrayOf(cutoffDate))
        Unit
    }

    override suspend fun clearAllSchedules() = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_SCHEDULE, null, null)
        Unit
    }

    override suspend fun clearAllStates() = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_STATE, null, null)
        Unit
    }
}

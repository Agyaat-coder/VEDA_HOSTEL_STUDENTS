package com.veda.vedahostelstudents.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Canonical Notification Preference Types for the VEDA Student App.
 */
enum class StudentNotificationType {
    ATTENDANCE_REMINDER,
    HOSTEL_NOTICE,
    IMPORTANT_ANNOUNCEMENT
}

/**
 * Single Canonical Notification Preference Manager for VEDA Student App.
 *
 * Persists the three student notification settings across app restarts, logout/login,
 * process death, and offline usage using SharedPreferences.
 */
object StudentNotificationPreferences {

    const val PREFS_NAME = "veda_student_notification_prefs"

    const val KEY_ATTENDANCE_REMINDERS = "ATTENDANCE_REMINDERS"
    const val KEY_HOSTEL_NOTICES = "HOSTEL_NOTICES"
    const val KEY_IMPORTANT_ANNOUNCEMENTS = "IMPORTANT_ANNOUNCEMENTS"

    private val _attendanceRemindersEnabled = MutableStateFlow(true)
    val attendanceRemindersEnabled: StateFlow<Boolean> = _attendanceRemindersEnabled.asStateFlow()

    private val _hostelNoticesEnabled = MutableStateFlow(true)
    val hostelNoticesEnabled: StateFlow<Boolean> = _hostelNoticesEnabled.asStateFlow()

    private val _importantAnnouncementsEnabled = MutableStateFlow(true)
    val importantAnnouncementsEnabled: StateFlow<Boolean> = _importantAnnouncementsEnabled.asStateFlow()

    private var cachedPrefs: SharedPreferences? = null

    /**
     * Initializes notification preferences from local SharedPreferences store.
     * Default state for all three settings is ON (true).
     */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        cachedPrefs = prefs

        val attendanceVal = prefs.getBoolean(KEY_ATTENDANCE_REMINDERS, true)
        val noticeVal = prefs.getBoolean(KEY_HOSTEL_NOTICES, true)
        val announcementVal = prefs.getBoolean(KEY_IMPORTANT_ANNOUNCEMENTS, true)

        _attendanceRemindersEnabled.value = attendanceVal
        _hostelNoticesEnabled.value = noticeVal
        _importantAnnouncementsEnabled.value = announcementVal
    }

    fun setAttendanceReminders(context: Context?, enabled: Boolean) {
        _attendanceRemindersEnabled.value = enabled
        getPrefs(context)?.edit()?.putBoolean(KEY_ATTENDANCE_REMINDERS, enabled)?.apply()
    }

    fun setHostelNotices(context: Context?, enabled: Boolean) {
        _hostelNoticesEnabled.value = enabled
        getPrefs(context)?.edit()?.putBoolean(KEY_HOSTEL_NOTICES, enabled)?.apply()
    }

    fun setImportantAnnouncements(context: Context?, enabled: Boolean) {
        _importantAnnouncementsEnabled.value = enabled
        getPrefs(context)?.edit()?.putBoolean(KEY_IMPORTANT_ANNOUNCEMENTS, enabled)?.apply()
    }

    /**
     * Centralized notification delivery gate check.
     * Returns true if notifications of the specified [type] should be delivered, false otherwise.
     */
    fun shouldDeliverNotification(type: StudentNotificationType): Boolean {
        return when (type) {
            StudentNotificationType.ATTENDANCE_REMINDER -> _attendanceRemindersEnabled.value
            StudentNotificationType.HOSTEL_NOTICE -> _hostelNoticesEnabled.value
            StudentNotificationType.IMPORTANT_ANNOUNCEMENT -> _importantAnnouncementsEnabled.value
        }
    }

    fun shouldDeliverNotification(context: Context?, type: StudentNotificationType): Boolean {
        val prefs = getPrefs(context) ?: return shouldDeliverNotification(type)
        return when (type) {
            StudentNotificationType.ATTENDANCE_REMINDER -> prefs.getBoolean(KEY_ATTENDANCE_REMINDERS, _attendanceRemindersEnabled.value)
            StudentNotificationType.HOSTEL_NOTICE -> prefs.getBoolean(KEY_HOSTEL_NOTICES, _hostelNoticesEnabled.value)
            StudentNotificationType.IMPORTANT_ANNOUNCEMENT -> prefs.getBoolean(KEY_IMPORTANT_ANNOUNCEMENTS, _importantAnnouncementsEnabled.value)
        }
    }

    private fun getPrefs(context: Context?): SharedPreferences? {
        if (cachedPrefs == null && context != null) {
            cachedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        return cachedPrefs
    }

    /**
     * Resets preferences back to defaults (for testing or clean state).
     */
    fun resetToDefaults(context: Context? = null) {
        _attendanceRemindersEnabled.value = true
        _hostelNoticesEnabled.value = true
        _importantAnnouncementsEnabled.value = true

        val prefs = getPrefs(context)
        prefs?.edit()
            ?.putBoolean(KEY_ATTENDANCE_REMINDERS, true)
            ?.putBoolean(KEY_HOSTEL_NOTICES, true)
            ?.putBoolean(KEY_IMPORTANT_ANNOUNCEMENTS, true)
            ?.apply()
    }
}

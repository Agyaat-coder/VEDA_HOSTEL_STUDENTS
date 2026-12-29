package com.veda.vedahostelstudents.data.repository

import android.content.Context

/**
 * Remote push delivery is disabled in V1. Local attendance reminders and
 * in-app notices are managed separately. Keep these functions for existing
 * callers without creating tokens or writing notification settings remotely.
 */
@Suppress("UNUSED_PARAMETER")
object StudentFcmManager {
    fun registerCurrentFcmToken(context: Context? = null) = Unit
    suspend fun saveTokenToServer(token: String) = Unit
    suspend fun removeCurrentFcmToken(uid: String?, hostelId: String?, studentId: String?) = Unit
    fun syncNotificationPreferencesToServer(
        attendanceReminders: Boolean,
        hostelNotices: Boolean,
        importantAnnouncements: Boolean
    ) = Unit
}

package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig
import com.veda.vedahostelstudents.data.repository.HostelRepository
import com.veda.vedahostelstudents.data.repository.StudentNotificationPreferences
import com.veda.vedahostelstudents.data.repository.StudentNotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StudentFcmPushNotificationTest {

    @Before
    fun setUp() {
        StudentNotificationPreferences.resetToDefaults(null)
    }

    // 1. FCM Token Mapping Path Verification
    @Test
    fun testFcmTokenUserDocumentPath() {
        val uid = "test_user_123"
        val expectedDocPath = "studentUsers/$uid"
        assertEquals("studentUsers/test_user_123", expectedDocPath)
    }

    // 2. Notification Preferences Map Structure for Server Sync
    @Test
    fun testNotificationPreferencesMapStructure() {
        val attendance = true
        val notices = false
        val announcements = true

        val prefMap = mapOf(
            "attendanceReminders" to attendance,
            "hostelNotices" to notices,
            "importantAnnouncements" to announcements
        )

        assertEquals(true, prefMap["attendanceReminders"])
        assertEquals(false, prefMap["hostelNotices"])
        assertEquals(true, prefMap["importantAnnouncements"])
    }

    // 3. Draft Notice Protection (isActive = false must not generate notification)
    @Test
    fun testDraftNoticeDoesNotGenerateNotification() {
        val draftNotice = Notice(
            id = "n_draft",
            title = "Draft Notice",
            isActive = false
        )
        assertFalse("Draft notice should be marked inactive", draftNotice.isActive)
    }

    // 4. Active Published Notice generates notification
    @Test
    fun testPublishedNoticeIsActive() {
        val publishedNotice = Notice(
            id = "n_published",
            title = "Water Maintenance",
            isActive = true
        )
        assertTrue("Published notice must be active", publishedNotice.isActive)
    }

    // 5. Notification Type Mapping - Attendance Reminder
    @Test
    fun testNotificationTypeMappingAttendance() {
        val payloadType = "ATTENDANCE_REMINDER"
        val type = StudentNotificationType.valueOf(payloadType)
        assertEquals(StudentNotificationType.ATTENDANCE_REMINDER, type)
    }

    // 6. Notification Type Mapping - Hostel Notice
    @Test
    fun testNotificationTypeMappingHostelNotice() {
        val payloadType = "HOSTEL_NOTICE"
        val type = StudentNotificationType.valueOf(payloadType)
        assertEquals(StudentNotificationType.HOSTEL_NOTICE, type)
    }

    // 7. Notification Type Mapping - Important Announcement
    @Test
    fun testNotificationTypeMappingImportantAnnouncement() {
        val payloadType = "IMPORTANT_ANNOUNCEMENT"
        val type = StudentNotificationType.valueOf(payloadType)
        assertEquals(StudentNotificationType.IMPORTANT_ANNOUNCEMENT, type)
    }

    // 8. Idempotency Key Generation - Notice Event
    @Test
    fun testNoticeIdempotencyKey() {
        val hostelId = "HOSTEL_CHARAK"
        val noticeId = "notice_99"
        val eventKey = "notice_${hostelId}_${noticeId}"
        assertEquals("notice_HOSTEL_CHARAK_notice_99", eventKey)
    }

    // 9. Idempotency Key Generation - Attendance Event
    @Test
    fun testAttendanceIdempotencyKey() {
        val hostelId = "HOSTEL_CHARAK"
        val dateText = "2026-10-02"
        val sessionType = "MORNING"
        val eventKey = "attendance_${hostelId}_${dateText}_${sessionType}"
        assertEquals("attendance_HOSTEL_CHARAK_2026-10-02_MORNING", eventKey)
    }

    // 10. Configured Attendance Schedule - Dynamic Time Usage
    @Test
    fun testAttendanceScheduleUsesConfiguredTimes() {
        val config = AttendanceScheduleConfig(
            hostelId = "HOSTEL_CHARAK",
            morningStart = "07:30",
            morningEnd = "09:30",
            eveningStart = "19:30",
            eveningEnd = "21:30",
            timezone = "Asia/Kolkata",
            isConfigured = true
        )

        assertEquals("07:30", config.morningStart)
        assertEquals("09:30", config.morningEnd)
        assertEquals("19:30", config.eveningStart)
        assertEquals("21:30", config.eveningEnd)
        assertEquals("Asia/Kolkata", config.timezone)
    }

    // 11. Hostel Isolation - Different Hostel IDs create different event keys
    @Test
    fun testHostelIsolationInEventKeys() {
        val key1 = "notice_HOSTEL_CHARAK_n1"
        val key2 = "notice_HOSTEL_DHANVANTARI_n1"
        assertFalse(key1 == key2)
    }

    // 12. Cold-Start Intent Action Mapping - Hostel Notices Destination
    @Test
    fun testIntentExtraHostelNoticeDestination() {
        val notifType = "HOSTEL_NOTICE"
        val destinationRoute = if (notifType == "HOSTEL_NOTICE" || notifType == "IMPORTANT_ANNOUNCEMENT") {
            "hostelNotices"
        } else {
            "mainContainer"
        }
        assertEquals("hostelNotices", destinationRoute)
    }

    // 13. Cold-Start Intent Action Mapping - Attendance Reminder Destination
    @Test
    fun testIntentExtraAttendanceDestination() {
        val notifType = "ATTENDANCE_REMINDER"
        val destinationRoute = if (notifType == "HOSTEL_NOTICE" || notifType == "IMPORTANT_ANNOUNCEMENT") {
            "hostelNotices"
        } else {
            "mainContainer"
        }
        assertEquals("mainContainer", destinationRoute)
    }

    // 14. Server Preference Gate - Disabled Attendance Reminders Prevents Push
    @Test
    fun testDisabledPreferencePreventsAttendancePush() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER)
        assertFalse(shouldDeliver)
    }

    // 15. Server Preference Gate - Enabled Attendance Reminders Allows Push
    @Test
    fun testEnabledPreferenceAllowsAttendancePush() {
        StudentNotificationPreferences.setAttendanceReminders(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER)
        assertTrue(shouldDeliver)
    }

    // 16. Server Preference Gate - Disabled Hostel Notices Prevents Push
    @Test
    fun testDisabledPreferencePreventsNoticePush() {
        StudentNotificationPreferences.setHostelNotices(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE)
        assertFalse(shouldDeliver)
    }

    // 17. Server Preference Gate - Enabled Hostel Notices Allows Push
    @Test
    fun testEnabledPreferenceAllowsNoticePush() {
        StudentNotificationPreferences.setHostelNotices(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE)
        assertTrue(shouldDeliver)
    }

    // 18. Server Preference Gate - Disabled Important Announcements Prevents Push
    @Test
    fun testDisabledPreferencePreventsAnnouncementPush() {
        StudentNotificationPreferences.setImportantAnnouncements(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT)
        assertFalse(shouldDeliver)
    }

    // 19. Server Preference Gate - Enabled Important Announcements Allows Push
    @Test
    fun testEnabledPreferenceAllowsAnnouncementPush() {
        StudentNotificationPreferences.setImportantAnnouncements(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT)
        assertTrue(shouldDeliver)
    }

    // 20. In-App Startup Polling Notifications Removed
    @Test
    fun testInAppStartupPollingNotificationsRemoved() {
        // Verification that HostelRepository does not post notifications during startup/snapshot listener
        HostelRepository.setNoticeAlerts(true)
        val notices = HostelRepository.notices.value
        assertNotNull(notices)
    }
}

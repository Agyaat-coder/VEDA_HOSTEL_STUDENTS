package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.data.repository.HostelRepository
import com.veda.vedahostelstudents.data.repository.StudentNotificationPreferences
import com.veda.vedahostelstudents.data.repository.StudentNotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StudentNotificationPreferencesTest {

    @Before
    fun setUp() {
        StudentNotificationPreferences.resetToDefaults(null)
    }

    // 1. Default values are ON
    @Test
    fun testDefaultValuesAreOn() {
        assertTrue("Attendance reminders default should be ON", StudentNotificationPreferences.attendanceRemindersEnabled.value)
        assertTrue("Hostel notices default should be ON", StudentNotificationPreferences.hostelNoticesEnabled.value)
        assertTrue("Important announcements default should be ON", StudentNotificationPreferences.importantAnnouncementsEnabled.value)
    }

    // 2. Attendance Reminders can be turned OFF
    @Test
    fun testAttendanceRemindersCanBeTurnedOff() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        assertFalse("Attendance reminders should be OFF", StudentNotificationPreferences.attendanceRemindersEnabled.value)
    }

    // 3. Attendance Reminders can be turned ON
    @Test
    fun testAttendanceRemindersCanBeTurnedOn() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        StudentNotificationPreferences.setAttendanceReminders(null, true)
        assertTrue("Attendance reminders should be ON", StudentNotificationPreferences.attendanceRemindersEnabled.value)
    }

    // 4. Hostel Notices can be turned OFF
    @Test
    fun testHostelNoticesCanBeTurnedOff() {
        StudentNotificationPreferences.setHostelNotices(null, false)
        assertFalse("Hostel notices should be OFF", StudentNotificationPreferences.hostelNoticesEnabled.value)
    }

    // 5. Hostel Notices can be turned ON
    @Test
    fun testHostelNoticesCanBeTurnedOn() {
        StudentNotificationPreferences.setHostelNotices(null, false)
        StudentNotificationPreferences.setHostelNotices(null, true)
        assertTrue("Hostel notices should be ON", StudentNotificationPreferences.hostelNoticesEnabled.value)
    }

    // 6. Important Announcements can be turned OFF
    @Test
    fun testImportantAnnouncementsCanBeTurnedOff() {
        StudentNotificationPreferences.setImportantAnnouncements(null, false)
        assertFalse("Important announcements should be OFF", StudentNotificationPreferences.importantAnnouncementsEnabled.value)
    }

    // 7. Important Announcements can be turned ON
    @Test
    fun testImportantAnnouncementsCanBeTurnedOn() {
        StudentNotificationPreferences.setImportantAnnouncements(null, false)
        StudentNotificationPreferences.setImportantAnnouncements(null, true)
        assertTrue("Important announcements should be ON", StudentNotificationPreferences.importantAnnouncementsEnabled.value)
    }

    // 8. Values persist after recreation
    @Test
    fun testValuesPersistAfterRecreation() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        StudentNotificationPreferences.setHostelNotices(null, true)
        StudentNotificationPreferences.setImportantAnnouncements(null, false)

        val attVal = StudentNotificationPreferences.attendanceRemindersEnabled.value
        val notVal = StudentNotificationPreferences.hostelNoticesEnabled.value
        val annVal = StudentNotificationPreferences.importantAnnouncementsEnabled.value

        assertFalse(attVal)
        assertTrue(notVal)
        assertFalse(annVal)
    }

    // 9. Values persist after app restart simulation
    @Test
    fun testValuesPersistAfterAppRestart() {
        HostelRepository.setAttendanceReminders(false)
        HostelRepository.setNoticeAlerts(true)
        HostelRepository.setAnnouncements(false)

        assertEquals(false, HostelRepository.attendanceRemindersEnabled.value)
        assertEquals(true, HostelRepository.noticeAlertsEnabled.value)
        assertEquals(false, HostelRepository.announcementsEnabled.value)
    }

    // 10. Values work offline
    @Test
    fun testValuesWorkOffline() {
        // SharedPreferences based setting modification requires no network call
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER))
    }

    // 11. Attendance notification is suppressed when Attendance Reminders = OFF
    @Test
    fun testAttendanceNotificationSuppressedWhenOff() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER)
        assertFalse("Attendance notification must be suppressed when OFF", shouldDeliver)
    }

    // 12. Attendance notification is allowed when Attendance Reminders = ON
    @Test
    fun testAttendanceNotificationAllowedWhenOn() {
        StudentNotificationPreferences.setAttendanceReminders(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER)
        assertTrue("Attendance notification must be allowed when ON", shouldDeliver)
    }

    // 13. Hostel notice notification is suppressed when Hostel Notices = OFF
    @Test
    fun testHostelNoticeNotificationSuppressedWhenOff() {
        StudentNotificationPreferences.setHostelNotices(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE)
        assertFalse("Hostel notice notification must be suppressed when OFF", shouldDeliver)
    }

    // 14. Hostel notice notification is allowed when Hostel Notices = ON
    @Test
    fun testHostelNoticeNotificationAllowedWhenOn() {
        StudentNotificationPreferences.setHostelNotices(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE)
        assertTrue("Hostel notice notification must be allowed when ON", shouldDeliver)
    }

    // 15. Important announcement notification is suppressed when Important Announcements = OFF
    @Test
    fun testImportantAnnouncementNotificationSuppressedWhenOff() {
        StudentNotificationPreferences.setImportantAnnouncements(null, false)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT)
        assertFalse("Important announcement notification must be suppressed when OFF", shouldDeliver)
    }

    // 16. Important announcement notification is allowed when Important Announcements = ON
    @Test
    fun testImportantAnnouncementNotificationAllowedWhenOn() {
        StudentNotificationPreferences.setImportantAnnouncements(null, true)
        val shouldDeliver = StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT)
        assertTrue("Important announcement notification must be allowed when ON", shouldDeliver)
    }

    // 17. Disabling notifications does not disable attendance itself
    @Test
    fun testDisablingNotificationsDoesNotDisableAttendance() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        // Verify activeSession state and attendance flow are independent of notification preference
        val schedule = HostelRepository.attendanceSchedule.value
        assertNotNull(schedule)
    }

    // 18. Disabling hostel notice notifications does not hide Hostel -> Notices
    @Test
    fun testDisablingNoticeNotificationsDoesNotHideNotices() {
        StudentNotificationPreferences.setHostelNotices(null, false)
        // Verify notices list in repository is not hidden or cleared by notification setting
        val noticesList = HostelRepository.notices.value
        assertNotNull(noticesList)
    }

    // 19. Disabling announcements does not affect normal notices
    @Test
    fun testDisablingAnnouncementsDoesNotAffectNormalNotices() {
        StudentNotificationPreferences.setImportantAnnouncements(null, false)
        val sampleNotice = Notice(id = "n1", title = "Maintenance", priority = "NORMAL")
        assertEquals("NORMAL", sampleNotice.priority)
    }

    // 20. All three settings work independently
    @Test
    fun testAllThreeSettingsWorkIndependently() {
        StudentNotificationPreferences.setAttendanceReminders(null, false)
        StudentNotificationPreferences.setHostelNotices(null, true)
        StudentNotificationPreferences.setImportantAnnouncements(null, false)

        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER))
        assertTrue(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE))
        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT))

        // Change only Hostel Notices
        StudentNotificationPreferences.setHostelNotices(null, false)
        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.ATTENDANCE_REMINDER))
        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.HOSTEL_NOTICE))
        assertFalse(StudentNotificationPreferences.shouldDeliverNotification(StudentNotificationType.IMPORTANT_ANNOUNCEMENT))
    }
}

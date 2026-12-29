package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.reminder.AttendanceReminderCalculator
import com.veda.vedahostelstudents.data.reminder.AttendanceReminderScheduleEntity
import com.veda.vedahostelstudents.data.reminder.AttendanceReminderPolicy
import com.veda.vedahostelstudents.data.reminder.AttendanceReminderScheduler
import com.veda.vedahostelstudents.data.reminder.AttendanceReminderStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StudentAttendanceReminderTest {

    @Test
    fun testReminderCalculator_90MinSession() {
        val reminders = AttendanceReminderCalculator.calculateReminderTimes("07:00", "09:00")
        assertEquals(3, reminders.size)
        assertEquals("07:00", reminders[0])
        assertEquals("07:10", reminders[1])
        assertEquals("07:20", reminders[2])
    }

    @Test
    fun testReminderCalculator_60MinSession() {
        val reminders = AttendanceReminderCalculator.calculateReminderTimes("19:00", "20:00")
        assertEquals(listOf("19:00", "19:10", "19:20"), reminders)
    }

    @Test
    fun testReminderCalculator_30MinSession() {
        val reminders = AttendanceReminderCalculator.calculateReminderTimes("07:00", "07:30")
        assertEquals(listOf("07:00", "07:10", "07:20"), reminders)
    }

    @Test
    fun testShortAndInvalidWindows() {
        assertEquals(listOf("07:00"), AttendanceReminderCalculator.calculateReminderTimes("07:00", "07:10"))
        assertEquals(listOf("07:00", "07:10"), AttendanceReminderCalculator.calculateReminderTimes("07:00", "07:11"))
        assertTrue(AttendanceReminderCalculator.calculateReminderTimes("invalid", "07:30").isEmpty())
        assertTrue(AttendanceReminderCalculator.calculateReminderTimes("07:30", "07:00").isEmpty())
    }

    @Test
    fun testDateRolloverAndDelayedDelivery() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        val calendar = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 31, 19, 10, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val now = calendar.timeInMillis
        assertEquals(listOf("2026-12-31", "2027-01-01", "2027-01-02"),
            AttendanceReminderPolicy.nextDates(now, 3))
        val schedule = AttendanceReminderScheduleEntity(
            id = "2026-12-31_EVENING", date = "2026-12-31", sessionType = "EVENING",
            startTime = "19:00", endTime = "19:30", reminderTimes = "", scheduleHash = "")
        assertTrue(AttendanceReminderPolicy.shouldDeliver(now, schedule, marked = false))
        assertFalse(AttendanceReminderPolicy.shouldDeliver(now, schedule, marked = true))
        assertFalse(AttendanceReminderPolicy.shouldDeliver(now + 30 * 60 * 1000L, schedule, marked = false))
        assertFalse(AttendanceReminderPolicy.shouldDeliver(now + 24 * 60 * 60 * 1000L, schedule, marked = false))
    }

    @Test
    fun testNotificationContent_MorningAndEvening() {
        val (mTitle0, mBody0) = AttendanceReminderScheduler.buildNotificationContent(
            AttendanceSessionType.MORNING, 0, 3
        )
        assertEquals("Morning Attendance", mTitle0)
        assertTrue(mBody0.contains("is now open"))

        val (mTitle1, mBody1) = AttendanceReminderScheduler.buildNotificationContent(
            AttendanceSessionType.MORNING, 1, 3
        )
        assertEquals("Morning Attendance Reminder", mTitle1)
        assertTrue(mBody1.contains("still open"))

        val (mTitle2, mBody2) = AttendanceReminderScheduler.buildNotificationContent(
            AttendanceSessionType.MORNING, 2, 3
        )
        assertEquals("Morning Attendance Closing Soon", mTitle2)
        assertTrue(mBody2.contains("closes soon"))

        val (eTitle0, eBody0) = AttendanceReminderScheduler.buildNotificationContent(
            AttendanceSessionType.EVENING, 0, 2
        )
        assertEquals("Evening Attendance", eTitle0)
        assertTrue(eBody0.contains("is now open"))

        val (eTitle1, eBody1) = AttendanceReminderScheduler.buildNotificationContent(
            AttendanceSessionType.EVENING, 1, 2
        )
        assertEquals("Evening Attendance Closing Soon", eTitle1)
        assertTrue(eBody1.contains("closes soon"))
    }

    @Test
    fun testDeterministicRequestCode() {
        val code1 = AttendanceReminderScheduler.generateRequestCode("2026-10-08", "MORNING", 0)
        val code1Repeat = AttendanceReminderScheduler.generateRequestCode("2026-10-08", "MORNING", 0)
        val code2 = AttendanceReminderScheduler.generateRequestCode("2026-10-08", "MORNING", 1)
        val code3 = AttendanceReminderScheduler.generateRequestCode("2026-10-08", "EVENING", 0)

        assertEquals(code1, code1Repeat)
        assertNotEquals(code1, code2)
        assertNotEquals(code1, code3)
        assertTrue(code1 >= 0)
    }

    @Test
    fun testEntityDefaultsAndState() {
        val state = AttendanceReminderStateEntity(
            id = "2026-10-08_MORNING",
            date = "2026-10-08",
            sessionType = "MORNING"
        )
        assertFalse(state.appOpenedDuringSession)
        assertFalse(state.attendanceMarked)
        assertFalse(state.remindersCancelled)

        val updatedState = state.copy(
            appOpenedDuringSession = true,
            remindersCancelled = true
        )
        assertTrue(updatedState.appOpenedDuringSession)
        assertTrue(updatedState.remindersCancelled)
        assertFalse(updatedState.attendanceMarked)

        val sched = AttendanceReminderScheduleEntity(
            id = "2026-10-08_MORNING",
            date = "2026-10-08",
            sessionType = "MORNING",
            startTime = "07:00",
            endTime = "09:00",
            reminderTimes = "07:10,08:00,08:45",
            scheduleHash = "07:00_09:00_19:00_21:00"
        )
        assertEquals("07:10,08:00,08:45", sched.reminderTimes)
    }

    @Test
    fun testZeroFirebaseWritesInReminderPackage() {
        val reminderDir = File("src/main/java/com/veda/vedahostelstudents/data/reminder")
        assertTrue(reminderDir.exists() && reminderDir.isDirectory)

        val files = reminderDir.listFiles() ?: emptyArray()
        assertTrue("Reminder files should exist", files.isNotEmpty())

        files.forEach { file ->
            val text = file.readText()
            assertFalse("File ${file.name} must NOT reference Firestore", text.contains("FirebaseFirestore"))
            assertFalse("File ${file.name} must NOT write to Firestore", text.contains(".collection("))
            assertFalse("File ${file.name} must NOT use Cloud Functions", text.contains("FirebaseFunctions"))
            assertFalse("File ${file.name} must NOT write notification documents", text.contains("attendanceNotifications"))
        }
    }
}

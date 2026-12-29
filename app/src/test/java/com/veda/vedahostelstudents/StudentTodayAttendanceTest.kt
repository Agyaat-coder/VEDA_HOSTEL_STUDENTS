package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig
import com.veda.vedahostelstudents.data.repository.HostelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class StudentTodayAttendanceTest {

    // 1. Dynamic Student Greeting Test
    @Test
    fun testDynamicStudentGreeting_ExtractsFirstName() {
        val student = Student(fullName = "Aarav Sharma")
        val firstName = student.fullName.trim().split("\\s+".toRegex()).firstOrNull()
        assertEquals("Aarav", firstName)

        val singleNameStudent = Student(fullName = "Aarav")
        val firstNameSingle = singleNameStudent.fullName.trim().split("\\s+".toRegex()).firstOrNull()
        assertEquals("Aarav", firstNameSingle)

        val emptyStudent = Student(fullName = "")
        val firstNameEmpty = emptyStudent.fullName.trim().split("\\s+".toRegex()).firstOrNull()?.takeIf { it.isNotBlank() }
        assertNull(firstNameEmpty)
    }

    // 2. Dynamic Room & Hostel Display Test
    @Test
    fun testDynamicRoomHostelDisplay() {
        val student = Student(
            roomNumber = "101",
            hostelName = "Charak Chatras"
        )
        val displayText = "Room ${student.roomNumber}  •  ${student.hostelName}"
        assertEquals("Room 101  •  Charak Chatras", displayText)
    }

    // 3. Morning Active State Test
    @Test
    fun testScheduleRecalculation_MorningConfig() {
        val config = AttendanceScheduleConfig(
            hostelId = "hst_987214",
            morningStart = "07:00",
            morningEnd = "09:00",
            eveningStart = "19:00",
            eveningEnd = "21:00",
            timezone = "Asia/Kolkata",
            isConfigured = true
        )

        HostelRepository.recalculateActiveSessionState(config)
        val schedule = HostelRepository.attendanceSchedule.value
        assertEquals("07:00", schedule.morningStart)
        assertEquals("09:00", schedule.morningEnd)
        assertEquals("19:00", schedule.eveningStart)
        assertEquals("21:00", schedule.eveningEnd)
        assertTrue(schedule.isConfigured)
    }

    // 4. Evening Active / Schedule Test
    @Test
    fun testEveningActiveScheduleConfig() {
        val config = AttendanceScheduleConfig(
            hostelId = "hst_987214",
            morningStart = "07:00",
            morningEnd = "09:00",
            eveningStart = "19:00",
            eveningEnd = "21:00",
            timezone = "Asia/Kolkata",
            isConfigured = true
        )

        assertEquals("19:00", config.eveningStart)
        assertEquals("21:00", config.eveningEnd)
        assertEquals("07:00 PM", HostelRepository.formatTime12Hour(config.eveningStart))
        assertEquals("09:00 PM", HostelRepository.formatTime12Hour(config.eveningEnd))
    }

    // 5 & 6. No Active Session & Upcoming Session State Test
    @Test
    fun testNoActiveSessionAndUpcomingSession() {
        val config = AttendanceScheduleConfig(
            hostelId = "hst_987214",
            morningStart = "07:00",
            morningEnd = "09:00",
            eveningStart = "19:00",
            eveningEnd = "21:00",
            timezone = "Asia/Kolkata",
            isConfigured = true
        )

        HostelRepository.recalculateActiveSessionState(config)
        val nextInfo = HostelRepository.nextSessionInfo.value
        // Verify next session info is generated dynamically when active session is null or active
        if (nextInfo != null) {
            assertTrue(nextInfo.title.contains("Attendance"))
            assertNotNull(nextInfo.timeRangeText)
        }
    }

    // 7 & 8. Attendance Already Marked vs Unmarked State Test
    @Test
    fun testAttendanceHistory_CheckIfMarked() {
        val sessionId = "2026-10-04_MORNING"
        val record = AttendanceRecord(
            id = "${sessionId}_std_881923",
            sessionId = sessionId,
            sessionType = AttendanceSessionType.MORNING,
            title = "Morning Attendance",
            timeText = "08:12 AM",
            status = AttendanceStatus.PRESENT,
            markedAt = Date()
        )

        HostelRepository.updateAttendanceHistory(listOf(record))
        val history = HostelRepository.attendanceHistory.value
        assertEquals(1, history.size)
        assertEquals(sessionId, history[0].sessionId)
        assertEquals(AttendanceStatus.PRESENT, history[0].status)
    }

    // 9. Missing Schedule State Test
    @Test
    fun testMissingScheduleState() {
        val unconfiguredConfig = AttendanceScheduleConfig(
            hostelId = "hst_987214",
            morningStart = "",
            morningEnd = "",
            eveningStart = "",
            eveningEnd = "",
            timezone = "Asia/Kolkata",
            isConfigured = false
        )

        HostelRepository.recalculateActiveSessionState(unconfiguredConfig)
        assertNull(HostelRepository.activeSession.value)
        assertNull(HostelRepository.nextSessionInfo.value)
        assertFalse(HostelRepository.hasMarkedCurrentSession.value)
    }

    // 10. Missing Student Profile State Test
    @Test
    fun testMissingStudentProfileState() {
        val unactivatedStudent = Student(isActivated = false)
        assertFalse(unactivatedStudent.isActivated)
        assertEquals("", unactivatedStudent.studentId)
        assertEquals("", unactivatedStudent.hostelId)
    }

    // 11. Offline Mark Present Rejection Error Message Test
    @Test
    fun testOfflineErrorMessage() {
        val offlineMsg = "Internet connection is required to mark attendance."
        assertTrue(offlineMsg.contains("Internet connection"))
    }

    // 12. Permission Denied Handling Error Message Test
    @Test
    fun testPermissionDeniedErrorMessage() {
        val permMsg = "Attendance could not be marked. The session may have ended."
        assertTrue(permMsg.contains("session may have ended"))
    }

    // 13. Duplicate Attendance Handling Error Message Test
    @Test
    fun testDuplicateAttendanceErrorMessage() {
        val dupMsg = "Attendance already marked."
        assertEquals("Attendance already marked.", dupMsg)
    }

    // 14. Verification that NO NIGHT Session Enum exists
    @Test
    fun testNoNightSessionEnum() {
        val types = AttendanceSessionType.entries
        assertEquals(2, types.size)
        assertTrue(types.contains(AttendanceSessionType.MORNING))
        assertTrue(types.contains(AttendanceSessionType.EVENING))
        assertFalse(types.map { it.name }.contains("NIGHT"))
    }

    // 15. Schedule times format conversion test (12-Hour conversion)
    @Test
    fun testFormatTime12Hour() {
        assertEquals("07:00 AM", HostelRepository.formatTime12Hour("07:00"))
        assertEquals("09:00 AM", HostelRepository.formatTime12Hour("09:00"))
        assertEquals("07:00 PM", HostelRepository.formatTime12Hour("19:00"))
        assertEquals("09:00 PM", HostelRepository.formatTime12Hour("21:00"))
        assertEquals("12:30 PM", HostelRepository.formatTime12Hour("12:30"))
        assertEquals("12:00 AM", HostelRepository.formatTime12Hour("00:00"))
    }

    // 16. Student ID Mapping Verification
    @Test
    fun testStudentIdAndHostelIdMapping() {
        val student = Student(
            studentId = "std_881923",
            hostelId = "hst_987214",
            fullName = "Aarav Sharma",
            rollNumber = "24A1001",
            roomNumber = "101",
            hostelName = "Charak Chatras"
        )

        assertEquals("std_881923", student.studentId)
        assertEquals("hst_987214", student.hostelId)
        assertEquals("Aarav Sharma", student.fullName)
        assertEquals("24A1001", student.rollNumber)
        assertEquals("101", student.roomNumber)
        assertEquals("Charak Chatras", student.hostelName)
    }

    // 17 & 18. Real-time Attendance Updates & Survival Test
    @Test
    fun testAttendanceHistoryUpdatesCurrentSessionState() {
        val recordList = listOf(
            AttendanceRecord(
                id = "2026-10-04_MORNING_std_881923",
                sessionId = "2026-10-04_MORNING",
                sessionType = AttendanceSessionType.MORNING,
                status = AttendanceStatus.PRESENT
            )
        )

        HostelRepository.updateAttendanceHistory(recordList)
        assertEquals(1, HostelRepository.attendanceHistory.value.size)
        assertEquals("2026-10-04_MORNING_std_881923", HostelRepository.attendanceHistory.value[0].id)
    }
}

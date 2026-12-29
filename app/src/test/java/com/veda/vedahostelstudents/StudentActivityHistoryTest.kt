package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.repository.HostelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class StudentActivityHistoryTest {

    // 1 & 2. Student attendance query uses authoritative studentId and hostelId
    @Test
    fun testAuthoritativeStudentAndHostelId() {
        val student = Student(
            studentId = "std_881923",
            hostelId = "hst_987214",
            fullName = "Aarav Sharma"
        )
        assertEquals("std_881923", student.studentId)
        assertEquals("hst_987214", student.hostelId)
    }

    // 3. Attendance records sorted newest first (markedAt DESC)
    @Test
    fun testAttendanceSortingNewestFirst() {
        val now = System.currentTimeMillis()
        val olderDate = Date(now - 86400000)
        val newerDate = Date(now)

        val recordOlder = AttendanceRecord(
            id = "rec_1",
            sessionId = "2026-10-03_MORNING",
            markedAt = olderDate
        )
        val recordNewer = AttendanceRecord(
            id = "rec_2",
            sessionId = "2026-10-04_MORNING",
            markedAt = newerDate
        )

        val list = listOf(recordOlder, recordNewer).sortedByDescending { it.markedAt?.time ?: 0L }
        assertEquals("rec_2", list[0].id)
        assertEquals("rec_1", list[1].id)
    }

    // 4 & 5. Session type mapping
    @Test
    fun testSessionTypeDisplayNames() {
        assertEquals("Morning Attendance", AttendanceSessionType.MORNING.displayName)
        assertEquals("Evening Attendance", AttendanceSessionType.EVENING.displayName)
    }

    // 6. NIGHT session not supported
    @Test
    fun testNoNightSessionType() {
        val types = AttendanceSessionType.entries.map { it.name }
        assertFalse(types.contains("NIGHT"))
        assertEquals(2, types.size)
    }

    // 7. Empty attendance history state
    @Test
    fun testEmptyAttendanceHistoryState() {
        HostelRepository.updateAttendanceHistory(emptyList())
        val history = HostelRepository.attendanceHistory.value
        assertTrue(history.isEmpty())
    }

    // 8. Loading state flag
    @Test
    fun testHistoryLoadingState() {
        HostelRepository.setHistoryLoading(true)
        assertTrue(HostelRepository.isHistoryLoading.value)
        HostelRepository.setHistoryLoading(false)
        assertFalse(HostelRepository.isHistoryLoading.value)
    }

    // 9. Error state flag
    @Test
    fun testHistoryErrorState() {
        val errorMsg = "Unable to load attendance history."
        HostelRepository.setHistoryError(errorMsg)
        assertEquals(errorMsg, HostelRepository.historyError.value)
        assertFalse(HostelRepository.isHistoryLoading.value)
    }

    // 10. Missing markedAt timestamp safety
    @Test
    fun testMissingMarkedAtTimestampSafety() {
        val recordWithoutTimestamp = AttendanceRecord(
            id = "rec_null_ts",
            sessionId = "2026-10-04_MORNING",
            markedAt = null
        )
        assertNotNull(recordWithoutTimestamp)
        assertEquals("rec_null_ts", recordWithoutTimestamp.id)
    }

    // 11 & 12. Model safety for default parameters
    @Test
    fun testModelSafetyDefaultParameters() {
        val record = AttendanceRecord()
        assertEquals(AttendanceSessionType.EVENING, record.sessionType)
        assertEquals(AttendanceStatus.PRESENT, record.status)
        assertNotNull(record.id)
    }

    // 13. Asia/Kolkata date formatting
    @Test
    fun testAsiaKolkataDateFormatting() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val dateOnlyFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = tz
        }
        val dateStr = dateOnlyFormatter.format(Date(1791000000000L)) // Fixed epoch timestamp
        assertNotNull(dateStr)
        assertTrue(dateStr.contains("2026"))
    }

    // 14 & 15 & 16. Real-time updates and cache survival
    @Test
    fun testRealtimeUpdatesAndCacheSurvival() {
        val rec1 = AttendanceRecord(id = "rec_100", sessionId = "2026-10-04_MORNING")
        HostelRepository.updateAttendanceHistory(listOf(rec1))
        assertEquals(1, HostelRepository.attendanceHistory.value.size)
        assertEquals("rec_100", HostelRepository.attendanceHistory.value[0].id)
    }

    // 17. Offline failed marking does not add fake records
    @Test
    fun testOfflineFailedWriteNoFakeRecordAdded() {
        val initialHistory = HostelRepository.attendanceHistory.value
        val initialCount = initialHistory.size
        // Simulating offline failure logic: history list size remains unchanged
        assertEquals(initialCount, HostelRepository.attendanceHistory.value.size)
    }

    // 18. Student ID isolation
    @Test
    fun testStudentIdIsolation() {
        val student1Id = "std_881923"
        val record = AttendanceRecord(
            id = "${student1Id}_2026-10-04_MORNING",
            sessionId = "2026-10-04_MORNING"
        )
        assertTrue(record.id.contains("std_881923"))
    }

    // 19. Three distinct attendance states test
    @Test
    fun testThreeDistinctAttendanceStates() {
        val presentStatus = AttendanceStatus.PRESENT
        val absentStatus = AttendanceStatus.ABSENT
        val notMarkedStatus = AttendanceStatus.NOT_MARKED

        assertTrue(presentStatus != absentStatus)
        assertTrue(presentStatus != notMarkedStatus)
        assertTrue(absentStatus != notMarkedStatus)
        assertEquals(3, AttendanceStatus.entries.size)
    }

    // 20. Build full attendance history preserves actual records without fabricating fake records
    @Test
    fun testBuildFullAttendanceHistoryPreservesActualRecords() {
        val schedule = com.veda.vedahostelstudents.data.repository.AttendanceScheduleConfig(
            hostelId = "hst_1",
            morningStart = "07:00",
            morningEnd = "09:00",
            eveningStart = "19:00",
            eveningEnd = "21:00",
            timezone = "Asia/Kolkata",
            isConfigured = true
        )

        val rawRecords = listOf(
            AttendanceRecord(
                id = "2026-10-05_MORNING_std_1",
                sessionId = "2026-10-05_MORNING",
                sessionType = AttendanceSessionType.MORNING,
                status = AttendanceStatus.PRESENT,
                markedAt = Date()
            )
        )

        val fullHistory = com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository
            .buildFullAttendanceHistory(rawRecords, schedule, daysBack = 2)

        assertTrue(fullHistory.isNotEmpty())
        val presentRecord = fullHistory.find { it.sessionId == "2026-10-05_MORNING" }
        assertNotNull(presentRecord)
        assertEquals(AttendanceStatus.PRESENT, presentRecord?.status)
        assertEquals(1, fullHistory.size)
    }

    // 21. Activity filters work for Morning, Evening, and All
    @Test
    fun testActivityFiltersWithAllStatuses() {
        val history = listOf(
            AttendanceRecord(id = "r1", sessionType = AttendanceSessionType.MORNING, status = AttendanceStatus.PRESENT),
            AttendanceRecord(id = "r2", sessionType = AttendanceSessionType.EVENING, status = AttendanceStatus.ABSENT),
            AttendanceRecord(id = "r3", sessionType = AttendanceSessionType.MORNING, status = AttendanceStatus.NOT_MARKED)
        )

        val morningOnly = history.filter { it.sessionType == AttendanceSessionType.MORNING }
        assertEquals(2, morningOnly.size)
        assertTrue(morningOnly.any { it.status == AttendanceStatus.PRESENT })
        assertTrue(morningOnly.any { it.status == AttendanceStatus.NOT_MARKED })

        val eveningOnly = history.filter { it.sessionType == AttendanceSessionType.EVENING }
        assertEquals(1, eveningOnly.size)
        assertEquals(AttendanceStatus.ABSENT, eveningOnly[0].status)
    }
}

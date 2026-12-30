package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.AttendanceStatus
import com.veda.vedahostelstudents.data.repository.StudentAttendanceRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class Phase4AttendanceQueryTest {
    private fun record(day: String, type: AttendanceSessionType, markedAt: Long = 0) =
        AttendanceRecord(id = "${day}_${type.name}_student", sessionId = "${day}_${type.name}",
            sessionType = type, status = AttendanceStatus.PRESENT, markedAt = Date(markedAt))

    @Test fun recentWindowSortsEveningAfterMorningAndAcrossDays() {
        val morningToday = record("2026-12-30", AttendanceSessionType.MORNING)
        val morningYesterday = record("2026-12-29", AttendanceSessionType.MORNING)
        val eveningYesterday = record("2026-12-29", AttendanceSessionType.EVENING)
        assertEquals(listOf(morningToday, eveningYesterday),
            StudentAttendanceRepository.sortBySession(listOf(morningToday, morningYesterday, eveningYesterday)).take(2))
    }

    @Test fun correctionTimestampDoesNotChangeSessionDateOrder() {
        val morning = record("2026-12-29", AttendanceSessionType.MORNING, 1000)
        val evening = record("2026-12-29", AttendanceSessionType.EVENING, 10)
        assertEquals(listOf(evening, morning), StudentAttendanceRepository.sortBySession(listOf(morning, evening)))
    }

    @Test fun emptyJournalDoesNotGenerateAttendance() {
        assertEquals(emptyList<AttendanceRecord>(), StudentAttendanceRepository.sortBySession(emptyList()))
    }
}

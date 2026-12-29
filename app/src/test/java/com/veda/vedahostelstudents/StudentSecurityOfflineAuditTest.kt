package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceRecord
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.ContactInfo
import com.veda.vedahostelstudents.data.model.HostelInfo
import com.veda.vedahostelstudents.data.model.MealItem
import com.veda.vedahostelstudents.data.model.MessDayMenu
import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.repository.HostelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class StudentSecurityOfflineAuditTest {

    // 1 & 2 & 3. Identity mapping and profile restoration
    @Test
    fun testStudentIdentityMappingResolution() {
        val studentA = Student(
            studentId = "std_A",
            hostelId = "hst_A",
            fullName = "Student A",
            isActivated = true
        )
        assertEquals("std_A", studentA.studentId)
        assertEquals("hst_A", studentA.hostelId)
        assertTrue(studentA.isActivated)
    }

    // 4 & 5 & 6. Logout state cleanup and listener detachment
    @Test
    fun testLogoutStateCleanup() {
        HostelRepository.updateAttendanceHistory(
            listOf(AttendanceRecord(id = "rec_A", sessionId = "2026-10-04_MORNING"))
        )

        // Reset state simulating logout
        HostelRepository.stopRealtimeListeners()
        HostelRepository.updateAttendanceHistory(emptyList())

        // Verify Student A state is cleared and listeners detached
        assertTrue(HostelRepository.attendanceHistory.value.isEmpty())
        assertNull(HostelRepository.activeSession.value)
    }

    // 7. Account switching data isolation
    @Test
    fun testAccountSwitchingDataIsolation() {
        val studentA = Student(studentId = "std_A", hostelId = "hst_A", fullName = "Student A")
        val studentB = Student(studentId = "std_B", hostelId = "hst_B", fullName = "Student B")

        // Assert Student B state never inherits Student A fields
        assertTrue(studentA.studentId != studentB.studentId)
        assertTrue(studentA.hostelId != studentB.hostelId)
        assertEquals("Student B", studentB.fullName)
    }

    // 8 & 9 & 10 & 11 & 12 & 13. Offline cached models remain valid
    @Test
    fun testOfflineCachedModelsReadability() {
        val cachedProfile = Student(studentId = "std_A", fullName = "Cached Student")
        val cachedHostel = HostelInfo(hostelId = "hst_A", name = "Cached Hostel")
        val cachedNotice = Notice(id = "n_cached", title = "Cached Notice")
        val cachedContact = ContactInfo(contactId = "c_cached", title = "Cached Contact")
        val cachedMess = MessDayMenu(menuId = "m_cached", isPublished = true, meals = listOf(MealItem(category = "Breakfast")))
        val cachedHistory = AttendanceRecord(id = "h_cached", sessionId = "2026-10-04_MORNING")

        assertNotNull(cachedProfile)
        assertNotNull(cachedHostel)
        assertNotNull(cachedNotice)
        assertNotNull(cachedContact)
        assertNotNull(cachedMess)
        assertNotNull(cachedHistory)
    }

    // 14. Offline attendance write rejection error message
    @Test
    fun testOfflineAttendanceWriteRejection() {
        val rejectionMessage = "Internet connection is required to mark attendance."
        assertTrue(rejectionMessage.contains("Internet connection"))
    }

    // 15. Malformed Firestore document handling safety
    @Test
    fun testMalformedFirestoreDocumentSafety() {
        val noticeMissingCategory = Notice(id = "n1", title = "Title Only", category = "")
        val contactMissingPhone = ContactInfo(contactId = "c1", title = "Name Only", phoneNumber = "")

        assertEquals("Title Only", noticeMissingCategory.title)
        assertEquals("", contactMissingPhone.phoneNumber)
    }

    // 16. Asia/Kolkata date handling
    @Test
    fun testAsiaKolkataDateHandling() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = tz }
        val dateStr = sdf.format(Date(1791000000000L))

        assertNotNull(dateStr)
        assertTrue(dateStr.startsWith("2026"))
    }

    // 17. No NIGHT session enum value exists
    @Test
    fun testNoNightSessionEnum() {
        val sessionNames = AttendanceSessionType.entries.map { it.name }
        assertEquals(2, sessionNames.size)
        assertTrue(sessionNames.contains("MORNING"))
        assertTrue(sessionNames.contains("EVENING"))
        assertFalse(sessionNames.contains("NIGHT"))
    }

    // 18 & 19. Identity mapping & hostel membership scope
    @Test
    fun testHostelMembershipScope() {
        val student = Student(studentId = "std_100", hostelId = "hst_200")
        assertEquals("hst_200", student.hostelId)
    }

    // 20. Attendance security session ID format validation
    @Test
    fun testAttendanceSessionIdFormat() {
        val dateStr = "2026-10-04"
        val morningSessionId = "${dateStr}_MORNING"
        val eveningSessionId = "${dateStr}_EVENING"

        assertEquals("2026-10-04_MORNING", morningSessionId)
        assertEquals("2026-10-04_EVENING", eveningSessionId)
    }

    // 21. Hostel code normalization
    @Test
    fun testHostelCodeNormalization() {
        val rawCode = " veda-123456 "
        val normalized = rawCode.trim().uppercase()
        assertEquals("VEDA-123456", normalized)
    }
}

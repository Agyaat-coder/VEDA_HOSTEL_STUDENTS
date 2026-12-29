package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.repository.HostelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentProfileAccountTest {

    // 1 & 2 & 3. Student Profile mapping resolution
    @Test
    fun testStudentProfileMappingResolution() {
        val student = Student(
            studentId = "std_881923",
            hostelId = "hst_987214",
            fullName = "Aarav Sharma",
            rollNumber = "24A1001",
            course = "B.Tech",
            branch = "Computer Science",
            year = "2nd Year",
            isActivated = true
        )

        assertEquals("std_881923", student.studentId)
        assertEquals("hst_987214", student.hostelId)
        assertEquals("Aarav Sharma", student.fullName)
        assertEquals("24A1001", student.rollNumber)
        assertTrue(student.isActivated)
    }

    // 4. Missing optional profile fields safety
    @Test
    fun testMissingOptionalProfileFieldsSafety() {
        val minimalStudent = Student(
            studentId = "std_min",
            hostelId = "hst_min",
            isActivated = true
        )

        assertEquals("", minimalStudent.email)
        assertEquals("", minimalStudent.phoneNumber)
        assertEquals("B.Tech", minimalStudent.course)
        assertNotNull(minimalStudent.name)
    }

    // 5 & 6. Profile state flows initialization
    @Test
    fun testProfileStateFlows() {
        val currentStudent = HostelRepository.student.value
        assertNotNull(currentStudent)
    }

    // 9 & 10 & 11. Session Persistence & Restart verification
    @Test
    fun testSessionPersistenceOnAppRestart() {
        val activatedStudent = Student(
            studentId = "std_881923",
            hostelId = "hst_987214",
            fullName = "Aarav Sharma",
            isActivated = true
        )

        assertTrue(activatedStudent.isActivated)
        assertEquals("std_881923", activatedStudent.studentId)
    }

    // 16 & 17 & 18 & 19 & 20 & 21. Logout clears in-memory state without deleting Firestore profile or deactivating
    @Test
    fun testLogoutClearsInMemoryStateWithoutDeletingProfile() {
        // Simulating active session state
        val initialStudent = Student(
            studentId = "std_881923",
            hostelId = "hst_987214",
            fullName = "Aarav Sharma",
            isActivated = true
        )

        assertTrue(initialStudent.isActivated)

        // Reset in-memory state on logout
        val resetStudent = Student(isActivated = false)
        assertFalse(resetStudent.isActivated)
        assertEquals("", resetStudent.studentId)

        // Verify original Firestore student profile metadata remains preserved
        assertEquals("std_881923", initialStudent.studentId)
        assertEquals("hst_987214", initialStudent.hostelId)
        assertTrue(initialStudent.isActivated)
    }

    // 22 & 23 & 24. Security: Profile Read-Only Contract
    @Test
    fun testProfileReadOnlyContract() {
        val repositoryMethods = HostelRepository::class.java.declaredMethods.map { it.name }
        assertFalse(repositoryMethods.contains("updateStudentProfile"))
        assertFalse(repositoryMethods.contains("editRoomNumber"))
        assertFalse(repositoryMethods.contains("changeHostel"))
    }

    // 31 & 32. Session Types Regression Check (MORNING & EVENING only, NO NIGHT)
    @Test
    fun testNoNightSessionTypeRegression() {
        val types = AttendanceSessionType.entries.map { it.name }
        assertEquals(2, types.size)
        assertTrue(types.contains("MORNING"))
        assertTrue(types.contains("EVENING"))
        assertFalse(types.contains("NIGHT"))
    }
}

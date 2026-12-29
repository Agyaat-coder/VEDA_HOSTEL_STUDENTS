package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.repository.ActivationResult
import com.veda.vedahostelstudents.data.repository.StudentActivationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentHostelCodeJoinTest {

    @Test
    fun hostelCodeNormalizationAndValidation() {
        assertEquals("CHARAK4829", StudentActivationRepository.normalizeHostelCode("  charak4829  "))
        assertTrue(StudentActivationRepository.isValidHostelCodeFormat("CHARAK4829"))
        assertTrue(StudentActivationRepository.isValidHostelCodeFormat("HOSTEL_ABC123"))
        assertTrue(StudentActivationRepository.isValidHostelCodeFormat("H-01"))
        assertFalse(StudentActivationRepository.isValidHostelCodeFormat("AB"))
        assertFalse(StudentActivationRepository.isValidHostelCodeFormat(""))
        assertFalse(StudentActivationRepository.isValidHostelCodeFormat("BAD CODE!"))
    }

    @Test
    fun phoneNormalizationAndValidation() {
        assertEquals("9876543210", StudentActivationRepository.normalizePhone("+91 98765-43210"))
        assertEquals("9876543210", StudentActivationRepository.normalizePhone("9876543210"))
        assertTrue(StudentActivationRepository.isValidPhone("+91 9876543210"))
        assertTrue(StudentActivationRepository.isValidPhone("9876543210"))
        assertFalse(StudentActivationRepository.isValidPhone("98765"))
        assertFalse(StudentActivationRepository.isValidPhone("abcdefghij"))
    }

    @Test
    fun roomFloorAndRoomIdHelpers() {
        assertEquals("Floor 1", StudentActivationRepository.deriveFloorFromRoom("101"))
        assertEquals("Floor 2", StudentActivationRepository.deriveFloorFromRoom("A-204"))
        assertEquals("Floor 10", StudentActivationRepository.deriveFloorFromRoom("1005"))
        assertEquals("Floor 1", StudentActivationRepository.deriveFloorFromRoom("12"))
        assertEquals("", StudentActivationRepository.deriveFloorFromRoom("G"))

        assertEquals("ROOM_A204", StudentActivationRepository.normalizeRoomId("a-204"))
        assertEquals("ROOM_101", StudentActivationRepository.normalizeRoomId(" 101 "))
        assertEquals("", StudentActivationRepository.normalizeRoomId("   "))
    }

    @Test
    fun newActivationResultValuesExist() {
        assertEquals(ActivationResult.INVALID_DETAILS, ActivationResult.valueOf("INVALID_DETAILS"))
        assertEquals(ActivationResult.INVALID_PHONE, ActivationResult.valueOf("INVALID_PHONE"))
        assertEquals(ActivationResult.HOSTEL_INACTIVE, ActivationResult.valueOf("HOSTEL_INACTIVE"))
    }
}

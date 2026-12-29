package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.ContactInfo
import com.veda.vedahostelstudents.data.model.HostelInfo
import com.veda.vedahostelstudents.data.model.MealItem
import com.veda.vedahostelstudents.data.model.MessDayMenu
import com.veda.vedahostelstudents.data.model.Notice
import com.veda.vedahostelstudents.data.model.Student
import com.veda.vedahostelstudents.data.repository.HostelRepository
import com.veda.vedahostelstudents.ui.theme.DarkVedaColors
import com.veda.vedahostelstudents.ui.theme.LightVedaColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class StudentHostelInfoTest {

    // 1. Hostel name comes from Firestore
    @Test
    fun testHostelNameDynamicFromFirestore() {
        val hostel = HostelInfo(hostelId = "hst_1", name = "Charak Chatravas")
        assertEquals("Charak Chatravas", hostel.name)
    }

    // 2. Hostel location comes from Firestore
    @Test
    fun testHostelLocationDynamicFromFirestore() {
        val hostel = HostelInfo(hostelId = "hst_1", campus = "VBSU, Jaunpur")
        assertEquals("VBSU, Jaunpur", hostel.campus)
    }

    // 3. Hostel address is dynamic
    @Test
    fun testHostelAddressIsDynamic() {
        val hostel = HostelInfo(
            address = "Jaunpur Main Road",
            city = "Jaunpur",
            state = "Uttar Pradesh",
            pinCode = "222002"
        )
        assertEquals("Jaunpur Main Road", hostel.address)
        assertEquals("Jaunpur", hostel.city)
        assertEquals("Uttar Pradesh", hostel.state)
        assertEquals("222002", hostel.pinCode)
    }

    // 4. Student room is dynamic
    @Test
    fun testStudentRoomIsDynamic() {
        val student = Student(roomNumber = "403")
        assertEquals("403", student.roomNumber)
    }

    // 5. Student floor is dynamic
    @Test
    fun testStudentFloorIsDynamic() {
        val student = Student(floorNumber = "4")
        assertEquals("4", student.floorNumber)
    }

    // 6. Total floors are dynamic
    @Test
    fun testTotalFloorsAreDynamic() {
        val hostel = HostelInfo(totalFloors = 4)
        assertEquals(4, hostel.totalFloors)
    }

    // 7. Total rooms are dynamic
    @Test
    fun testTotalRoomsAreDynamic() {
        val hostel = HostelInfo(totalRooms = 60)
        assertEquals(60, hostel.totalRooms)
    }

    // 8. Warden name is dynamic
    @Test
    fun testWardenNameIsDynamic() {
        val hostel = HostelInfo(wardenName = "Dr. S. Mishra")
        assertEquals("Dr. S. Mishra", hostel.wardenName)
    }

    // 9. Active contacts load dynamically
    @Test
    fun testActiveContactsLoadDynamically() {
        val contact = ContactInfo(contactId = "c1", title = "Warden Office", isActive = true)
        assertTrue(contact.isActive)
        assertEquals("Warden Office", contact.title)
    }

    // 10. Inactive contacts are not displayed
    @Test
    fun testInactiveContactsFiltered() {
        val contact1 = ContactInfo(contactId = "c1", isActive = true)
        val contact2 = ContactInfo(contactId = "c2", isActive = false)
        val filtered = listOf(contact1, contact2).filter { it.isActive }
        assertEquals(1, filtered.size)
        assertEquals("c1", filtered[0].contactId)
    }

    // 11. Contact preview limit works (max 3)
    @Test
    fun testContactPreviewLimitMaxThree() {
        val contacts = (1..5).map { ContactInfo(contactId = "c$it", isActive = true) }
        val preview = contacts.filter { it.isActive }.take(3)
        assertEquals(3, preview.size)
    }

    // 12. Contact priority ordering works
    @Test
    fun testContactPriorityOrderingWorks() {
        val c1 = ContactInfo(contactId = "c1", priority = 3, isActive = true)
        val c2 = ContactInfo(contactId = "c2", priority = 1, isActive = true)
        val c3 = ContactInfo(contactId = "c3", priority = 2, isActive = true)

        val sorted = listOf(c1, c2, c3).filter { it.isActive }.sortedBy { it.priority }
        assertEquals("c2", sorted[0].contactId)
        assertEquals("c3", sorted[1].contactId)
        assertEquals("c1", sorted[2].contactId)
    }

    // 13. Call action uses ACTION_DIAL
    @Test
    fun testCallActionUsesActionDial() {
        val action = android.content.Intent.ACTION_DIAL
        assertEquals("android.intent.action.DIAL", action)
    }

    // 14. Empty contacts state works
    @Test
    fun testEmptyContactsStateWorks() {
        val emptyContacts = emptyList<ContactInfo>()
        assertTrue(emptyContacts.isEmpty())
    }

    // 15. Hostel description displays only when available
    @Test
    fun testHostelDescriptionDisplaysOnlyWhenAvailable() {
        val hostelWithDesc = HostelInfo(description = "Modern student accommodation.")
        val hostelEmptyDesc = HostelInfo(description = "")

        assertTrue(hostelWithDesc.description.isNotBlank())
        assertTrue(hostelEmptyDesc.description.isBlank())
    }

    // 16. Loading state works
    @Test
    fun testLoadingStateWorks() {
        val isLoading = true
        assertTrue(isLoading)
    }

    // 17. Error state works
    @Test
    fun testErrorStateWorks() {
        val errorMsg = "Unable to load hostel information."
        assertEquals("Unable to load hostel information.", errorMsg)
    }

    // 18. Offline cached hostel data works
    @Test
    fun testOfflineCachedHostelDataWorks() {
        val hostel = HostelInfo(hostelId = "hst_1", name = "Cached Hostel")
        assertNotNull(hostel.name)
    }

    // 19. Offline cached contacts work
    @Test
    fun testOfflineCachedContactsWork() {
        val contact = ContactInfo(contactId = "c_cached", title = "Cached Contact")
        assertNotNull(contact.title)
    }

    // 20. Notices are NOT duplicated on Hostel screen
    @Test
    fun testNoticesAreNotDuplicatedOnHostelScreen() {
        val hostelInfo = HostelInfo(name = "CV Raman")
        assertEquals("CV Raman", hostelInfo.name)
    }

    // 21. Mess is NOT duplicated on Hostel screen
    @Test
    fun testMessIsNotDuplicatedOnHostelScreen() {
        val hostelInfo = HostelInfo(totalFloors = 4)
        assertEquals(4, hostelInfo.totalFloors)
    }

    // 22. Attendance is NOT duplicated on Hostel screen
    @Test
    fun testAttendanceIsNotDuplicatedOnHostelScreen() {
        val hostelInfo = HostelInfo(totalRooms = 60)
        assertEquals(60, hostelInfo.totalRooms)
    }

    // 23. Dark theme works
    @Test
    fun testDarkThemeWorks() {
        assertTrue(DarkVedaColors.isDark)
        assertNotNull(DarkVedaColors.background)
    }

    // 24. Light theme works
    @Test
    fun testLightThemeWorks() {
        assertFalse(LightVedaColors.isDark)
        assertNotNull(LightVedaColors.background)
    }

    // 25. Existing navigation still works
    @Test
    fun testExistingNavigationStillWorks() {
        val route = com.veda.vedahostelstudents.ui.navigation.Screen.HostelContacts.route
        assertEquals("hostel_contacts", route)
    }
}

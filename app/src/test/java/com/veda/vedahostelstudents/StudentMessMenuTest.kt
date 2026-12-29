package com.veda.vedahostelstudents

import com.veda.vedahostelstudents.data.model.MealItem
import com.veda.vedahostelstudents.data.model.MessDayMenu
import com.veda.vedahostelstudents.data.repository.HostelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class StudentMessMenuTest {

    @Test
    fun testDayOfWeekMappingAsiaKolkata() {
        val zoneId = ZoneId.of("Asia/Kolkata")
        val today = LocalDate.now(zoneId)
        val yesterday = today.minusDays(1)
        val tomorrow = today.plusDays(1)

        val todayDayUpper = today.dayOfWeek.name.uppercase()
        val yesterdayDayUpper = yesterday.dayOfWeek.name.uppercase()
        val tomorrowDayUpper = tomorrow.dayOfWeek.name.uppercase()

        assertTrue(todayDayUpper.isNotBlank())
        assertTrue(yesterdayDayUpper.isNotBlank())
        assertTrue(tomorrowDayUpper.isNotBlank())

        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val calToday = Calendar.getInstance(tz)
        val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US).apply { timeZone = tz }

        val calYesterday = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val calTomorrow = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, 1) }

        assertEquals(todayDayUpper, dayOfWeekSdf.format(calToday.time).uppercase())
        assertEquals(yesterdayDayUpper, dayOfWeekSdf.format(calYesterday.time).uppercase())
        assertEquals(tomorrowDayUpper, dayOfWeekSdf.format(calTomorrow.time).uppercase())
    }

    @Test
    fun testMessMenuForOffsetReturnsCorrectDayName() {
        val todayMenu = HostelRepository.getMessMenuForOffset(0)
        assertEquals("Today", todayMenu.dayName)

        val yesterdayMenu = HostelRepository.getMessMenuForOffset(-1)
        assertEquals("Yesterday", yesterdayMenu.dayName)

        val tomorrowMenu = HostelRepository.getMessMenuForOffset(1)
        assertEquals("Tomorrow", tomorrowMenu.dayName)
    }

    @Test
    fun testThreeMealStructure() {
        val meals = listOf(
            MealItem(category = "Breakfast", timeText = "07:30 AM – 09:30 AM", items = listOf("gsb")),
            MealItem(category = "Lunch", timeText = "12:30 PM – 02:30 PM", items = listOf("jdjd")),
            MealItem(category = "Dinner", timeText = "08:00 PM – 09:30 PM", items = listOf("hdns"))
        )

        assertEquals(3, meals.size)
        assertEquals("Breakfast", meals[0].category)
        assertEquals("Lunch", meals[1].category)
        assertEquals("Dinner", meals[2].category)

        val menu = MessDayMenu(
            menuId = "WEDNESDAY",
            hostelId = "NM1Xs8czNi57CNJiXXHo",
            dayName = "WEDNESDAY",
            meals = meals,
            isPublished = true
        )

        assertTrue(menu.isPublished)
        assertEquals(3, menu.meals.size)
    }

    @Test
    fun testPublicationFilterAndEmptyState() {
        val unpublishedMenu = MessDayMenu(
            menuId = "TUESDAY",
            isPublished = false,
            meals = listOf(MealItem(category = "Breakfast", items = listOf("gs")))
        )
        assertFalse(unpublishedMenu.isPublished)

        val publishedEmptyMenu = MessDayMenu(
            menuId = "WEDNESDAY",
            isPublished = true,
            meals = emptyList()
        )
        assertTrue(publishedEmptyMenu.meals.isEmpty())
    }
}

package ir.baios.toolbox.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodCalendarTest {
    @Test
    fun allDemoEventsHaveValidJalaliDateTimeLocationConditionsAndDemoLabel() {
        assertTrue(NeighborhoodCalendarCatalog.events.size >= 4)
        NeighborhoodCalendarCatalog.events.forEach { event ->
            assertTrue("Event ${event.id} must be demo", event.isDemo)
            assertTrue("Event ${event.id} Jalali date must be valid", event.date.isValid())
            assertTrue("Event ${event.id} weekday non-blank", event.weekdayFa.isNotBlank())
            assertTrue("Event ${event.id} timeRange non-blank", event.timeRange.isNotBlank())
            assertTrue(
                "Event ${event.id} generalLocation must mention نمایشی",
                event.generalLocation.contains(CALENDAR_DEMO_LABEL)
            )
            assertTrue(
                "Event ${event.id} conditions must mention نمایشی",
                event.conditions.contains(CALENDAR_DEMO_LABEL)
            )
        }
        val ids = NeighborhoodCalendarCatalog.events.map { it.id }
        assertEquals("Event IDs must be unique", ids.size, ids.toSet().size)
    }

    @Test
    fun jalaliConversionMatchesKnownDatesAndLeapYears() {
        assertEquals(JalaliDate(1403, 1, 1), JalaliCalendar.fromGregorian(2024, 3, 20))
        assertEquals(JalaliDate(1403, 12, 30), JalaliCalendar.fromGregorian(2025, 3, 20))
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.fromGregorian(2025, 3, 21))
        assertEquals(JalaliDate(1405, 10, 4), JalaliCalendar.fromGregorian(2026, 12, 25))
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertFalse(JalaliCalendar.isLeapYear(1404))
        assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
        assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))
    }

    @Test
    fun jalaliFormattingUsesPersianDigitsAndMonthNames() {
        val date = JalaliDate(1405, 10, 5)
        assertEquals("۱۴۰۵/۱۰/۰۵", date.formatNumericFa())
        assertEquals("۵ دی ۱۴۰۵", date.formatLongFa())
        assertEquals("دی", date.monthNameFa())
    }

    @Test
    fun filteringByCategoryAndFavoritesReturnsSortedResults() {
        val all = NeighborhoodCalendarOps.filterEvents(NeighborhoodCalendarCatalog.events)
        assertEquals(NeighborhoodCalendarCatalog.events.size, all.size)
        for (i in 0 until all.lastIndex) {
            assertTrue(all[i].date <= all[i + 1].date)
        }

        val cultural = NeighborhoodCalendarOps.filterEvents(
            events = NeighborhoodCalendarCatalog.events,
            selectedCategory = "فرهنگی"
        )
        assertTrue(cultural.isNotEmpty())
        assertTrue(cultural.all { it.category == "فرهنگی" })

        val favs = NeighborhoodCalendarOps.filterEvents(
            events = NeighborhoodCalendarCatalog.events,
            favoritesOnly = true,
            favoriteIds = setOf("evt-book-swap", "evt-tea-circle")
        )
        assertEquals(listOf("evt-book-swap", "evt-tea-circle"), favs.map { it.id })
    }

    @Test
    fun favoriteAddRemoveAndCodecWorkCleanly() {
        val (_, unknownAdded) = NeighborhoodCalendarOps.addFavorite(emptySet(), "unknown-event")
        assertFalse(unknownAdded)

        val (saved, added) = NeighborhoodCalendarOps.addFavorite(emptySet(), "evt-farmers-market")
        assertTrue(added)
        assertEquals(setOf("evt-farmers-market"), saved)

        val (_, dupAdded) = NeighborhoodCalendarOps.addFavorite(saved, "evt-farmers-market")
        assertFalse(dupAdded)

        val encoded = NeighborhoodCalendarOps.encodeIds(saved)
        assertEquals(saved, NeighborhoodCalendarOps.decodeIds(encoded))

        val (afterRemove, removed) = NeighborhoodCalendarOps.removeFavorite(saved, "evt-farmers-market")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())
    }

    @Test
    fun monthCalendarGregorianWeekdayAndDey1405Occasions() {
        val today = JalaliDate(1405, 10, 4)
        assertEquals(Triple(2026, 12, 25), JalaliMonthCalendar.toGregorian(today))
        assertEquals("۲۵ دسامبر ۲۰۲۶", JalaliMonthCalendar.gregorianLabelFa(today))
        assertEquals("جمعه", JalaliMonthCalendar.weekdayNameFa(today))
        assertTrue(JalaliMonthCalendar.isFriday(today))
        assertEquals("سه‌شنبه", JalaliMonthCalendar.weekdayNameFa(JalaliDate(1405, 10, 1)))
        assertEquals(Triple(1448, 7, 15), JalaliMonthCalendar.toHijri(today))

        val occasions = JalaliMonthCalendar.occasionsOfMonth(1405, 10)
        val holidays = occasions.filter { it.isHoliday }.map { it.day }
        assertTrue("۲ دی روز پدر تعطیل است", 2 in holidays)
        assertTrue("۱۶ دی مبعث تعطیل است", 16 in holidays)
        assertTrue(occasions.any { it.day == 4 && it.titleFa.contains("کریسمس") })
        assertTrue(occasions.any { it.day == 13 && it.titleFa.contains("سلیمانی") })
        assertTrue(JalaliMonthCalendar.isHoliday(JalaliDate(1405, 10, 2)))
        // جمعه هم تعطیل است تا عددش در تقویم قرمز و پررنگ شود
        assertTrue(JalaliMonthCalendar.isHoliday(JalaliDate(1405, 10, 4)))
        assertFalse(JalaliMonthCalendar.isHoliday(JalaliDate(1405, 10, 5)))
        assertEquals(30, JalaliCalendar.daysInMonth(1405, 10))
    }
}

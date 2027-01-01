package ir.baios.toolbox.roomcalendar

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.RoomState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomCalendarTest {
    private class FakeKeyValueStore : RoomKeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val ints = mutableMapOf<String, Int>()
        override fun getString(key: String): String? = strings[key]
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun getInt(key: String, default: Int): Int = ints[key] ?: default
        override fun putInt(key: String, value: Int) { ints[key] = value }
        override fun remove(key: String) { strings.remove(key) }
    }

    @Test
    fun storageNamesAreDistinctAndBusinessCalendarStaysHiddenBeforeActivation() {
        assertNotEquals(AppRoom.LIFE.calendarStorageName(), AppRoom.BUSINESS.calendarStorageName())

        val locked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = false)
        assertEquals(AppRoom.LIFE, RoomCalendarOps.resolveVisibleRoom(locked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, RoomCalendarOps.resolveVisibleRoom(locked, null))

        val unlocked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = true)
        assertEquals(AppRoom.BUSINESS, RoomCalendarOps.resolveVisibleRoom(unlocked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, RoomCalendarOps.resolveVisibleRoom(unlocked, AppRoom.LIFE))
    }

    @Test
    fun jalaliDateParsingValidatesPersianDigitsAndLeapYears() {
        assertEquals(JalaliDate(1405, 10, 5), RoomCalendarOps.parseJalaliDate("۱۴۰۵/۱۰/۰۵"))
        assertEquals(JalaliDate(1405, 10, 5), RoomCalendarOps.parseJalaliDate("1405-10-5"))
        assertEquals(JalaliDate(1403, 12, 30), RoomCalendarOps.parseJalaliDate("۱۴۰۳/۱۲/۳۰"))
        assertNull(RoomCalendarOps.parseJalaliDate("۱۴۰۴/۱۲/۳۰"))
        assertNull(RoomCalendarOps.parseJalaliDate("1405/13/01"))
        assertNull(RoomCalendarOps.parseJalaliDate("bad-date"))
    }

    @Test
    fun calendarEventsAreStrictlyIsolatedBetweenLifeAndBusinessRooms() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val store = RoomCalendarStore { room -> stores.getValue(room) }

        assertNull(store.addEvent(AppRoom.LIFE, "  ", "۱۴۰۵/۱۰/۰۵", "۱۰:۰۰ تا ۱۱:۰۰"))
        assertNull(store.addEvent(AppRoom.LIFE, "تست", "invalid", "۱۰:۰۰ تا ۱۱:۰۰"))

        val lifeEvent = store.addEvent(AppRoom.LIFE, "دورهمی خانوادگی", "۱۴۰۵/۱۰/۰۸", "18:00 تا 20:00", "منزل")
        val bizEvent = store.addEvent(AppRoom.BUSINESS, "جلسه موجودی انبار", "۱۴۰۵/۱۰/۰۸", "10:00 تا 11:30", "مغازه")
        assertNotNull(lifeEvent)
        assertNotNull(bizEvent)
        assertEquals("زندگی هوشمند", lifeEvent!!.roomLabel)
        assertEquals("کسب‌وکار هوشمند", bizEvent!!.roomLabel)
        assertEquals("۸ دی ۱۴۰۵", lifeEvent.dateLongFa)
        assertEquals("۱۴۰۵/۱۰/۰۸", bizEvent.dateNumericFa)

        // Same Solar Hijri date, strictly isolated by room
        assertEquals(listOf("دورهمی خانوادگی"), store.events(AppRoom.LIFE).map { it.title })
        assertEquals(listOf("جلسه موجودی انبار"), store.events(AppRoom.BUSINESS).map { it.title })

        val sameDate = JalaliDate(1405, 10, 8)
        assertEquals(
            listOf("دورهمی خانوادگی"),
            RoomCalendarOps.eventsForDate(store.events(AppRoom.LIFE), AppRoom.LIFE, sameDate).map { it.title }
        )
        assertTrue(
            RoomCalendarOps.eventsForDate(store.events(AppRoom.LIFE), AppRoom.BUSINESS, sameDate).isEmpty()
        )

        // Deleting/clearing in LIFE never touches BUSINESS
        assertFalse(store.deleteEvent(AppRoom.LIFE, bizEvent.id))
        assertEquals(1, store.events(AppRoom.BUSINESS).size)

        store.clear(AppRoom.LIFE)
        assertTrue(store.events(AppRoom.LIFE).isEmpty())
        assertEquals(listOf("جلسه موجودی انبار"), store.events(AppRoom.BUSINESS).map { it.title })
    }

    @Test
    fun decodeEventsDiscardsForeignRoomRecordsAndPreservesSpecialChars() {
        val mixed = buildString {
            appendLine("cal-life-1|life|قرار \\\\ دوستانه \\p عصر|1405/10/9|۱۶:۰۰ تا ۱۷:۳۰|یادداشت")
            appendLine("cal-business-1|business|بررسی فاکتورها|1405/10/9|۰۹:۰۰ تا ۱۰:۰۰|")
        }
        val onlyLife = RoomCalendarOps.decodeEvents(mixed, AppRoom.LIFE)
        val onlyBiz = RoomCalendarOps.decodeEvents(mixed, AppRoom.BUSINESS)

        assertEquals(1, onlyLife.size)
        assertEquals(AppRoom.LIFE, onlyLife[0].room)
        assertEquals("قرار \\ دوستانه | عصر", onlyLife[0].title)

        assertEquals(1, onlyBiz.size)
        assertEquals(AppRoom.BUSINESS, onlyBiz[0].room)
        assertEquals("بررسی فاکتورها", onlyBiz[0].title)
    }
}

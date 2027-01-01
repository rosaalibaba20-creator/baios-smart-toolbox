package ir.baios.toolbox.reminders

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

class RoomRemindersTest {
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
    fun businessRemindersUseOriginalPurpleGlassAndLifeUsesPlumGlass() {
        assertEquals(
            listOf(0xFF171126L, 0xE6261D39L, 0xCC110D1DL, 0xFFC9BBD7L, 0xFFA78BFAL),
            reminderPaletteHex(business = true)
        )
        assertEquals(0xFF1A1015L, reminderPaletteHex(business = false).first())
    }

    @Test
    fun storageNamesAreDistinctAndBusinessStaysHiddenUntilActivated() {
        assertNotEquals(AppRoom.LIFE.remindersStorageName(), AppRoom.BUSINESS.remindersStorageName())

        val locked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = false)
        assertEquals(AppRoom.LIFE, RoomReminderOps.resolveVisibleRoom(locked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, RoomReminderOps.resolveVisibleRoom(locked, null))

        val unlocked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = true)
        assertEquals(AppRoom.BUSINESS, RoomReminderOps.resolveVisibleRoom(unlocked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, RoomReminderOps.resolveVisibleRoom(unlocked, AppRoom.LIFE))
    }

    @Test
    fun jalaliDateParsingSupportsPersianDigitsAndValidatesLeapYears() {
        assertEquals(JalaliDate(1405, 10, 5), RoomReminderOps.parseJalaliDate("۱۴۰۵/۱۰/۰۵"))
        assertEquals(JalaliDate(1405, 10, 5), RoomReminderOps.parseJalaliDate("1405-10-5"))
        assertEquals(JalaliDate(1403, 12, 30), RoomReminderOps.parseJalaliDate("۱۴۰۳/۱۲/۳۰"))
        assertNull(RoomReminderOps.parseJalaliDate("۱۴۰۴/۱۲/۳۰")) // 1404 is not a leap year
        assertNull(RoomReminderOps.parseJalaliDate("1405/13/01"))
        assertNull(RoomReminderOps.parseJalaliDate("bad-date"))
    }

    @Test
    fun remindersAreStrictlyIsolatedBetweenLifeAndBusinessRooms() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val store = RoomReminderStore { room -> stores.getValue(room) }

        assertNull(store.addReminder(AppRoom.LIFE, "  ", "۱۴۰۵/۱۰/۰۵", "۱۰:۰۰"))
        assertNull(store.addReminder(AppRoom.LIFE, "تست", "invalid", "۱۰:۰۰"))

        val lifeRem = store.addReminder(AppRoom.LIFE, "چکاپ پزشکی", "۱۴۰۵/۱۰/۰۶", "09:30")
        val bizRem = store.addReminder(AppRoom.BUSINESS, "تماس با تأمین‌کننده", "۱۴۰۵/۱۰/۰۷", "11:00")
        assertNotNull(lifeRem)
        assertNotNull(bizRem)
        assertEquals("زندگی هوشمند", lifeRem!!.roomLabel)
        assertEquals("کسب‌وکار هوشمند", bizRem!!.roomLabel)
        assertEquals("۶ دی ۱۴۰۵", lifeRem.dateLongFa)
        assertEquals("۱۴۰۵/۱۰/۰۷", bizRem.dateNumericFa)

        // Each room sees strictly its own reminders
        assertEquals(listOf("چکاپ پزشکی"), store.reminders(AppRoom.LIFE).map { it.title })
        assertEquals(listOf("تماس با تأمین‌کننده"), store.reminders(AppRoom.BUSINESS).map { it.title })

        // Toggling/deleting in LIFE never affects BUSINESS
        assertTrue(store.toggleDone(AppRoom.LIFE, lifeRem.id))
        assertTrue(store.reminders(AppRoom.LIFE).first().isDone)
        assertFalse(store.reminders(AppRoom.BUSINESS).first().isDone)

        assertFalse(store.deleteReminder(AppRoom.LIFE, bizRem.id))
        assertEquals(1, store.reminders(AppRoom.BUSINESS).size)

        store.clear(AppRoom.LIFE)
        assertTrue(store.reminders(AppRoom.LIFE).isEmpty())
        assertEquals(listOf("تماس با تأمین‌کننده"), store.reminders(AppRoom.BUSINESS).map { it.title })
    }

    @Test
    fun decodeRemindersDiscardsForeignRoomRecordsAndPreservesSpecialChars() {
        val mixed = buildString {
            appendLine("rem-life-1|life|خرید \\\\ نان \\p گرم|1405/10/5|۰۸:۳۰|0")
            appendLine("rem-business-1|business|پرداخت فاکتور|1405/10/6|۱۴:۰۰|1")
        }
        val onlyLife = RoomReminderOps.decodeReminders(mixed, AppRoom.LIFE)
        val onlyBiz = RoomReminderOps.decodeReminders(mixed, AppRoom.BUSINESS)

        assertEquals(1, onlyLife.size)
        assertEquals(AppRoom.LIFE, onlyLife[0].room)
        assertEquals("خرید \\ نان | گرم", onlyLife[0].title)
        assertFalse(onlyLife[0].isDone)

        assertEquals(1, onlyBiz.size)
        assertEquals(AppRoom.BUSINESS, onlyBiz[0].room)
        assertEquals("پرداخت فاکتور", onlyBiz[0].title)
        assertTrue(onlyBiz[0].isDone)
    }

    @Test
    fun reminderColoursAreStableAndDistinctForFirstTen() {
        val colours = (1..10).map { n ->
            val (_, item) = RoomReminderOps.addReminder(
                emptyList(), AppRoom.LIFE, "یادآور $n", "۱۴۰۵/۱۰/۰۵", "۰۸:۰۰", n
            )
            RoomReminderOps.reminderColorHex(item!!)
        }
        assertEquals(10, colours.toSet().size)
        val (_, again) = RoomReminderOps.addReminder(
            emptyList(), AppRoom.LIFE, "آب بخورم", "۱۴۰۵/۱۰/۰۵", "۰۸:۰۰", 1
        )
        assertEquals(colours.first(), RoomReminderOps.reminderColorHex(again!!))
    }
}

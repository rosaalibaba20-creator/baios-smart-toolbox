package ir.baios.toolbox.secondmemory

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

class SecondMemoryTest {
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
    fun storageNamesAreDistinctAndBusinessMemoryStaysHiddenBeforeActivation() {
        assertNotEquals(
            AppRoom.LIFE.secondMemoryStorageName(),
            AppRoom.BUSINESS.secondMemoryStorageName()
        )
        val locked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = false)
        assertEquals(AppRoom.LIFE, SecondMemoryOps.resolveVisibleRoom(locked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, SecondMemoryOps.resolveVisibleRoom(locked, null))

        val unlocked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = true)
        assertEquals(AppRoom.BUSINESS, SecondMemoryOps.resolveVisibleRoom(unlocked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, SecondMemoryOps.resolveVisibleRoom(unlocked, AppRoom.LIFE))
    }

    @Test
    fun notesAreStrictlyIsolatedBetweenLifeAndBusinessRooms() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val store = SecondMemoryStore { room -> stores.getValue(room) }
        val date = JalaliDate(1405, 10, 5)

        assertNull(store.addNote(AppRoom.LIFE, "  ", "", date))
        val life = store.addNote(AppRoom.LIFE, "کلید یدکی پیش همسایه است", "خانه، کلید", date)
        val biz = store.addNote(AppRoom.BUSINESS, "تأمین‌کننده کلید قفل مغازه", "مغازه", date)
        assertNotNull(life)
        assertNotNull(biz)
        assertEquals("زندگی هوشمند", life!!.roomLabel)
        assertEquals("کسب‌وکار هوشمند", biz!!.roomLabel)
        assertEquals("۵ دی ۱۴۰۵", life.dateLongFa)
        assertEquals("۱۴۰۵/۱۰/۰۵", biz.dateNumericFa)
        assertEquals(listOf("خانه", "کلید"), life.tags)

        assertEquals(listOf("کلید یدکی پیش همسایه است"), store.notes(AppRoom.LIFE).map { it.text })
        assertEquals(listOf("تأمین‌کننده کلید قفل مغازه"), store.notes(AppRoom.BUSINESS).map { it.text })

        // Search never crosses rooms, even for a shared word.
        assertEquals(1, store.search(AppRoom.LIFE, "کلید").size)
        assertEquals(1, store.search(AppRoom.BUSINESS, "کلید").size)
        assertTrue(store.search(AppRoom.LIFE, "تأمین‌کننده").isEmpty())
        assertTrue(store.search(AppRoom.BUSINESS, "همسایه").isEmpty())
        assertEquals(1, store.search(AppRoom.LIFE, "خانه").size)

        // Deleting/clearing in LIFE never touches BUSINESS.
        assertFalse(store.deleteNote(AppRoom.LIFE, biz.id))
        assertEquals(1, store.notes(AppRoom.BUSINESS).size)
        store.clear(AppRoom.LIFE)
        assertTrue(store.notes(AppRoom.LIFE).isEmpty())
        assertEquals(1, store.notes(AppRoom.BUSINESS).size)
    }

    @Test
    fun invalidJalaliDateIsRejected() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val store = SecondMemoryStore { room -> stores.getValue(room) }
        assertNull(store.addNote(AppRoom.LIFE, "نکته", "", JalaliDate(1404, 12, 30)))
        assertNotNull(store.addNote(AppRoom.LIFE, "نکته", "", JalaliDate(1403, 12, 30)))
    }

    @Test
    fun decodeNotesDiscardsForeignRoomRecordsAndPreservesSpecialChars() {
        val mixed = buildString {
            appendLine("mem-life-1|life|قرار \\\\ دوستانه \\p عصر|خانه،قرار|1405/10/9")
            appendLine("mem-business-1|business|بررسی فاکتورها|مغازه|1405/10/9")
            appendLine("mem-life-2|life|تاریخ خراب||1404/12/30")
        }
        val onlyLife = SecondMemoryOps.decodeNotes(mixed, AppRoom.LIFE)
        val onlyBiz = SecondMemoryOps.decodeNotes(mixed, AppRoom.BUSINESS)

        assertEquals(1, onlyLife.size)
        assertEquals(AppRoom.LIFE, onlyLife[0].room)
        assertEquals("قرار \\ دوستانه | عصر", onlyLife[0].text)
        assertEquals(listOf("خانه", "قرار"), onlyLife[0].tags)

        assertEquals(1, onlyBiz.size)
        assertEquals(AppRoom.BUSINESS, onlyBiz[0].room)
        assertEquals("بررسی فاکتورها", onlyBiz[0].text)
    }

    @Test
    fun editCapAndCorruptRecordsAreProtectedPerRoom() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val store = SecondMemoryStore { room -> stores.getValue(room) }
        val date = JalaliDate(1405, 10, 5)
        val note = store.addNote(AppRoom.LIFE, "متن اول", "خانه", date)!!
        assertTrue(store.editNote(AppRoom.LIFE, note.id, "متن ویرایش‌شده", "خانه، کلید"))
        assertFalse(store.editNote(AppRoom.BUSINESS, note.id, "نباید عوض شود", ""))
        assertEquals("متن ویرایش‌شده", store.notes(AppRoom.LIFE).single().text)
        assertEquals(listOf("خانه", "کلید"), store.notes(AppRoom.LIFE).single().tags)

        repeat(199) { store.addNote(AppRoom.LIFE, "نکته $it", "", date) }
        assertEquals(200, store.notes(AppRoom.LIFE).size)
        assertNull(store.addNote(AppRoom.LIFE, "نکته اضافه", "", date))
        assertEquals(200, store.notes(AppRoom.LIFE).size)
        assertTrue(store.notes(AppRoom.BUSINESS).isEmpty())

        val corrupt = buildString {
            appendLine("خراب بدون جداکننده")
            appendLine("|life|بدون شناسه||1405/10/9")
            appendLine("mem-life-1|life|  ||1405/10/9")
            appendLine("mem-life-2|life|سالم||1405/10/9")
            appendLine("mem-life-2|life|تکراری||1405/10/9")
            appendLine("mem-life-3|life|تاریخ خراب||1404/12/30")
        }
        assertEquals(listOf("سالم"), SecondMemoryOps.decodeNotes(corrupt, AppRoom.LIFE).map { it.text })
    }
}

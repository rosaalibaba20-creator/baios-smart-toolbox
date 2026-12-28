package ir.baios.toolbox.garden

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipGardenTest {
    @Test
    fun starterEntriesAreRoomSeparatedAndClearlyLabeledDemo() {
        val life = RelationshipGardenDemoSeed.lifeStarters
        val biz = RelationshipGardenDemoSeed.businessStarters
        assertTrue(life.size >= 2)
        assertTrue(biz.size >= 2)

        life.forEach {
            assertEquals(AppRoom.LIFE, it.room)
            assertTrue(it.isDemo)
            assertTrue(it.note.contains(GARDEN_DEMO_LABEL))
            assertNotNull(RelationshipGardenOps.parseJalaliDate(it.importantJalaliDate))
        }
        biz.forEach {
            assertEquals(AppRoom.BUSINESS, it.room)
            assertTrue(it.isDemo)
            assertTrue(it.note.contains(GARDEN_DEMO_LABEL))
            assertNotNull(RelationshipGardenOps.parseJalaliDate(it.importantJalaliDate))
        }

        val allIds = (life + biz).map { it.id }
        assertEquals(allIds.size, allIds.toSet().size)
    }

    @Test
    fun jalaliValidationAddEditDeleteAndRoomIsolationWork() {
        assertEquals("۱۴۰۵/۰۲/۱۵", RelationshipGardenOps.normalizeJalaliDate("1405-2-15"))
        assertEquals("۱۴۰۵/۰۷/۱۰", RelationshipGardenOps.normalizeJalaliDate("۱۴۰۵/۰۷/۱۰"))
        assertNull(RelationshipGardenOps.normalizeJalaliDate("1405/13/01"))
        assertNull(RelationshipGardenOps.normalizeJalaliDate("1405/07/31"))
        assertNull(RelationshipGardenOps.normalizeJalaliDate("not-a-date"))

        val (badDateList, badDateCreated) = RelationshipGardenOps.addEntry(
            entries = emptyList(),
            room = AppRoom.LIFE,
            displayName = "دوست",
            relation = "دوست",
            rawJalaliDate = "1405/15/99"
        )
        assertTrue(badDateList.isEmpty())
        assertNull(badDateCreated)

        val (afterLife, lifeEntry) = RelationshipGardenOps.addEntry(
            entries = emptyList(),
            room = AppRoom.LIFE,
            displayName = "همسایه تازه",
            relation = "همسایه",
            rawJalaliDate = "1405/04/05",
            note = "یادداشت نمونه",
            id = "e1"
        )
        assertNotNull(lifeEntry)
        assertFalse(lifeEntry!!.isDemo)

        // Business room update/delete must NOT touch personal LIFE entry.
        assertFalse(
            RelationshipGardenOps.updateEntry(
                afterLife, AppRoom.BUSINESS, "e1", "تغییر", "همکار", "1405/01/01"
            ).second
        )
        assertFalse(RelationshipGardenOps.removeEntry(afterLife, AppRoom.BUSINESS, "e1").second)

        val (afterEdit, edited) = RelationshipGardenOps.updateEntry(
            entries = afterLife,
            room = AppRoom.LIFE,
            entryId = "e1",
            displayName = "همسایه ویرایش‌شده",
            relation = "دوست",
            rawJalaliDate = "1405-05-12",
            note = "به‌روزرسانی محلی"
        )
        assertTrue(edited)
        assertEquals("همسایه ویرایش‌شده", afterEdit.single().displayName)
        assertEquals("۱۴۰۵/۰۵/۱۲", afterEdit.single().importantJalaliDate)

        val (afterDelete, deleted) = RelationshipGardenOps.removeEntry(afterEdit, AppRoom.LIFE, "e1")
        assertTrue(deleted)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun codecKeepsRoomsIsolatedAndRoundTripsPersianText() {
        val life = listOf(
            GardenEntry(
                id = "l1",
                displayName = "عضو\tخانواده",
                relation = "خانواده",
                importantJalaliDate = "۱۴۰۵/۰۱/۰۱",
                note = "خط اول\\خط دوم",
                room = AppRoom.LIFE,
                isDemo = false
            )
        )
        val biz = listOf(
            GardenEntry(
                id = "b1",
                displayName = "همکار نمونه",
                relation = "همکار",
                importantJalaliDate = "۱۴۰۵/۰۶/۱۲",
                note = "یادداشت نمایشی",
                room = AppRoom.BUSINESS,
                isDemo = true
            )
        )

        val encodedLife = RelationshipGardenOps.encodeEntries(life)
        val decodedLife = RelationshipGardenOps.decodeEntries(encodedLife, AppRoom.LIFE)
        assertEquals(1, decodedLife.size)
        assertEquals("عضو خانواده", decodedLife[0].displayName)
        assertEquals("خط اول\\خط دوم", decodedLife[0].note)
        assertTrue(RelationshipGardenOps.decodeEntries(encodedLife, AppRoom.BUSINESS).isEmpty())

        val decodedBiz = RelationshipGardenOps.decodeEntries(
            RelationshipGardenOps.encodeEntries(biz),
            AppRoom.BUSINESS
        )
        assertEquals(1, decodedBiz.size)
        assertTrue(decodedBiz[0].isDemo)
        assertEquals(0, RelationshipGardenOps.filterEntries(decodedBiz, AppRoom.LIFE).size)
    }
}

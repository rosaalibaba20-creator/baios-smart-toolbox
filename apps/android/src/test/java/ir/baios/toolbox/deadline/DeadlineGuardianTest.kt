package ir.baios.toolbox.deadline

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeadlineGuardianTest {
    private val today = JalaliDate(1405, 10, 7)

    @Test
    fun startersCoverOverdueUpcomingLaterAndAreRoomSeparatedDemo() {
        val life = DeadlineGuardianDemoSeed.startersFor(AppRoom.LIFE, today)
        val biz = DeadlineGuardianDemoSeed.startersFor(AppRoom.BUSINESS, today)

        assertTrue(life.all { it.room == AppRoom.LIFE && it.isDemo && it.note.contains(DEADLINE_DEMO_LABEL) })
        assertTrue(biz.all { it.room == AppRoom.BUSINESS && it.isDemo && it.note.contains(DEADLINE_DEMO_LABEL) })

        assertEquals(DeadlineUrgency.OVERDUE, DeadlineGuardianOps.urgencyOf(life[0], today))
        assertEquals(DeadlineUrgency.UPCOMING, DeadlineGuardianOps.urgencyOf(life[1], today))
        assertEquals(DeadlineUrgency.LATER, DeadlineGuardianOps.urgencyOf(life[2], today))
        assertEquals(DeadlineUrgency.OVERDUE, DeadlineGuardianOps.urgencyOf(biz[0], today))
        assertEquals(DeadlineUrgency.UPCOMING, DeadlineGuardianOps.urgencyOf(biz[1], today))
        assertEquals(DeadlineUrgency.LATER, DeadlineGuardianOps.urgencyOf(biz[2], today))
    }

    @Test
    fun urgencyLabelsCrudRemindersAndRoomIsolationWork() {
        assertNull(DeadlineGuardianOps.addItem(emptyList(), AppRoom.LIFE, "  ", "1405/10/10", "قبض").second)
        assertNull(DeadlineGuardianOps.addItem(emptyList(), AppRoom.LIFE, "قبض", "1405/13/01", "قبض").second)

        val (afterAdd, created) = DeadlineGuardianOps.addItem(
            emptyList(), AppRoom.LIFE, "بررسی مدرک", "1405-10-07", "مدرک", "یادداشت", id = "d1"
        )
        assertNotNull(created)
        assertFalse(created!!.isDemo)
        assertFalse(created.reminderEnabled)
        assertEquals("امروز", DeadlineGuardianOps.distanceLabelFa(created, today))
        assertEquals(DeadlineUrgency.UPCOMING, DeadlineGuardianOps.urgencyOf(created, today))

        // Business room operations must NOT touch personal LIFE items.
        assertFalse(DeadlineGuardianOps.setReminder(afterAdd, AppRoom.BUSINESS, "d1", true).second)
        assertFalse(DeadlineGuardianOps.removeItem(afterAdd, AppRoom.BUSINESS, "d1").second)

        val (afterRem, remSet) = DeadlineGuardianOps.setReminder(afterAdd, AppRoom.LIFE, "d1", true)
        assertTrue(remSet)
        assertTrue(afterRem.single().reminderEnabled)

        val (afterEdit, edited) = DeadlineGuardianOps.updateItem(
            afterRem, AppRoom.LIFE, "d1", "بررسی مدرک ویرایش", "1405/10/05", "مدرک", "اصلاح"
        )
        assertTrue(edited)
        assertEquals(DeadlineUrgency.OVERDUE, DeadlineGuardianOps.urgencyOf(afterEdit.single(), today))
        assertEquals("۲ روز گذشته", DeadlineGuardianOps.distanceLabelFa(afterEdit.single(), today))

        val (afterDelete, deleted) = DeadlineGuardianOps.removeItem(afterEdit, AppRoom.LIFE, "d1")
        assertTrue(deleted)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun codecKeepsRoomsIsolatedAndPreservesReminderFlag() {
        val sample = listOf(
            DeadlineItem("dl1", "مهلت\tنمونه", "۱۴۰۵/۱۰/۰۹", "قبض", "یادداشت\\تست", true, AppRoom.LIFE, false)
        )
        val encoded = DeadlineGuardianOps.encodeItems(sample)
        val decodedLife = DeadlineGuardianOps.decodeItems(encoded, AppRoom.LIFE)
        assertEquals(1, decodedLife.size)
        assertEquals("مهلت نمونه", decodedLife[0].title)
        assertEquals("یادداشت\\تست", decodedLife[0].note)
        assertTrue(decodedLife[0].reminderEnabled)
        assertTrue(DeadlineGuardianOps.decodeItems(encoded, AppRoom.BUSINESS).isEmpty())
    }
}

package ir.baios.toolbox.inbox

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeInboxTest {
    private val today = JalaliDate(1405, 10, 7)

    @Test fun honestEmptyStateHasNoFakeForgottenItems() {
        val forgotten = LifeInboxOps.findForgottenItems(
            room = AppRoom.LIFE,
            today = today,
            inboxItems = emptyList(),
            roomReminders = emptyList()
        )
        assertTrue(forgotten.isEmpty())
    }

    @Test fun detectsUndatedTaskOverdueReminderAndStaleItemOnlyFromRealData() {
        val todayEpoch = today.epochDay()
        val undatedTask = InboxItem(
            id = "t1",
            kind = InboxKind.TASK,
            text = "مرتب کردن مدارک",
            category = "خانه",
            optionalJalaliDate = null,
            createdEpochDay = todayEpoch,
            updatedEpochDay = todayEpoch,
            room = AppRoom.LIFE
        )
        val datedFreshTask = InboxItem(
            id = "t2",
            kind = InboxKind.TASK,
            text = "خرید کتاب",
            category = "یادگیری",
            optionalJalaliDate = "۱۴۰۵/۱۰/۱۰",
            createdEpochDay = todayEpoch,
            updatedEpochDay = todayEpoch,
            room = AppRoom.LIFE
        )
        val staleNote = InboxItem(
            id = "n1",
            kind = InboxKind.NOTE,
            text = "ایده نظم میز کار",
            category = "عمومی",
            optionalJalaliDate = null,
            createdEpochDay = todayEpoch - 5,
            updatedEpochDay = todayEpoch - 4,
            room = AppRoom.LIFE
        )
        val businessTask = InboxItem(
            id = "b1",
            kind = InboxKind.TASK,
            text = "بررسی قفسه مغازه",
            category = "کالا",
            optionalJalaliDate = null,
            createdEpochDay = todayEpoch - 5,
            updatedEpochDay = todayEpoch - 5,
            room = AppRoom.BUSINESS
        )
        val overdueReminder = RoomReminder(
            id = "r1",
            room = AppRoom.LIFE,
            title = "تماس با تعمیرکار",
            jalaliDate = JalaliDate(1405, 10, 5),
            timeLabel = "۱۰:۰۰",
            isDone = false,
            intervalDays = 0
        )
        val doneReminder = RoomReminder(
            id = "r2",
            room = AppRoom.LIFE,
            title = "دارو",
            jalaliDate = JalaliDate(1405, 10, 4),
            timeLabel = "۰۸:۰۰",
            isDone = true,
            intervalDays = 0
        )
        val repeatingReminder = RoomReminder(
            id = "r3",
            room = AppRoom.LIFE,
            title = "ورزش صبحگاهی",
            jalaliDate = JalaliDate(1405, 10, 1),
            timeLabel = "۰۷:۰۰",
            isDone = false,
            intervalDays = 1
        )
        val futureReminder = RoomReminder(
            id = "r4",
            room = AppRoom.LIFE,
            title = "آزمایش",
            jalaliDate = JalaliDate(1405, 10, 10),
            timeLabel = "۰۹:۰۰",
            isDone = false,
            intervalDays = 0
        )
        val businessReminder = RoomReminder(
            id = "r5",
            room = AppRoom.BUSINESS,
            title = "سفارش فاکتور",
            jalaliDate = JalaliDate(1405, 10, 5),
            timeLabel = "۱۲:۰۰",
            isDone = false,
            intervalDays = 0
        )

        val forgotten = LifeInboxOps.findForgottenItems(
            room = AppRoom.LIFE,
            today = today,
            inboxItems = listOf(undatedTask, datedFreshTask, staleNote, businessTask),
            roomReminders = listOf(
                overdueReminder, doneReminder, repeatingReminder, futureReminder, businessReminder
            )
        )

        assertEquals(3, forgotten.size)
        assertTrue(forgotten.any { it.id == "rem-r1" && it.reasonFa.contains("۲ روز تأخیر") })
        assertTrue(forgotten.any { it.id == "inbox-t1" && it.reasonFa.contains("کار بدون تاریخ") })
        assertTrue(forgotten.any { it.id == "inbox-n1" && it.reasonFa.contains("۴ روز دست‌نخورده") })
        assertFalse(forgotten.any { it.id == "inbox-t2" })
        assertFalse(forgotten.any { it.id == "inbox-b1" })
        assertFalse(forgotten.any { it.id == "rem-r2" })
        assertFalse(forgotten.any { it.id == "rem-r3" })
        assertFalse(forgotten.any { it.id == "rem-r4" })
        assertFalse(forgotten.any { it.id == "rem-r5" })
    }

    @Test fun addUpdateCategorizeRemoveAndOptionalDateValidation() {
        val (afterInvalidDate, invalidCreated) = LifeInboxOps.addItem(
            items = emptyList(),
            room = AppRoom.LIFE,
            kind = InboxKind.TASK,
            rawText = "تست تاریخ نامعتبر",
            rawCategory = "خانه",
            rawOptionalJalaliDate = "1405/13/40",
            today = today,
            id = "bad"
        )
        assertNull(invalidCreated)
        assertTrue(afterInvalidDate.isEmpty())

        val (afterAdd, created) = LifeInboxOps.addItem(
            items = emptyList(),
            room = AppRoom.LIFE,
            kind = InboxKind.IDEA,
            rawText = "  ایده\tچیدمان کتابخانه  ",
            rawCategory = "یادگیری",
            rawOptionalJalaliDate = "",
            today = today,
            id = "i1"
        )
        assertNotNull(created)
        assertEquals("ایده چیدمان کتابخانه", created!!.text)
        assertNull(created.optionalJalaliDate)

        val (afterUpdate, updated) = LifeInboxOps.updateItem(
            items = afterAdd,
            room = AppRoom.LIFE,
            itemId = "i1",
            kind = InboxKind.TASK,
            rawText = "چیدمان کتابخانه اتاق",
            rawCategory = "خانه",
            rawOptionalJalaliDate = "۱۴۰۵/۱۰/۱۲",
            today = JalaliDate(1405, 10, 8)
        )
        assertTrue(updated)
        assertEquals(InboxKind.TASK, afterUpdate.first().kind)
        assertEquals("خانه", afterUpdate.first().category)
        assertEquals("۱۴۰۵/۱۰/۱۲", afterUpdate.first().optionalJalaliDate)
        assertEquals(JalaliDate(1405, 10, 8).epochDay(), afterUpdate.first().updatedEpochDay)

        val (afterWrongRoomRemove, wrongRoomRemoved) = LifeInboxOps.removeItem(
            items = afterUpdate,
            room = AppRoom.BUSINESS,
            itemId = "i1"
        )
        assertFalse(wrongRoomRemoved)
        assertEquals(1, afterWrongRoomRemove.size)

        val (afterRemove, removed) = LifeInboxOps.removeItem(
            items = afterUpdate,
            room = AppRoom.LIFE,
            itemId = "i1"
        )
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())
    }

    @Test fun codecRoundTripAndRoomIsolation() {
        val lifeItem = InboxItem(
            id = "life-1",
            kind = InboxKind.NOTE,
            text = "یادداشت با \\ و متن فارسی",
            category = "خانواده",
            optionalJalaliDate = "۱۴۰۵/۱۰/۰۷",
            createdEpochDay = today.epochDay() - 2,
            updatedEpochDay = today.epochDay(),
            room = AppRoom.LIFE
        )
        val bizItem = InboxItem(
            id = "biz-1",
            kind = InboxKind.TASK,
            text = "پیگیری انبار",
            category = "کالا",
            optionalJalaliDate = null,
            createdEpochDay = today.epochDay(),
            updatedEpochDay = today.epochDay(),
            room = AppRoom.BUSINESS
        )

        val encoded = LifeInboxOps.encodeItems(listOf(lifeItem, bizItem))
        val decodedLife = LifeInboxOps.decodeItems(encoded, AppRoom.LIFE)
        val decodedBiz = LifeInboxOps.decodeItems(encoded, AppRoom.BUSINESS)

        assertEquals(listOf(lifeItem), decodedLife)
        assertEquals(listOf(bizItem), decodedBiz)
        assertTrue(LifeInboxOps.filterItems(listOf(lifeItem, bizItem), AppRoom.LIFE).size == 1)
        assertTrue(LifeInboxOps.filterItems(listOf(lifeItem, bizItem), AppRoom.BUSINESS, kind = InboxKind.TASK).size == 1)
    }
}

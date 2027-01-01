package ir.baios.toolbox.notifications

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryNotifStore : RoomKeyValueStore {
    private val map = mutableMapOf<String, String>()
    private val ints = mutableMapOf<String, Int>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) { map[key] = value }
    override fun getInt(key: String, default: Int): Int = ints[key] ?: default
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun remove(key: String) { map.remove(key); ints.remove(key) }
}

class NotificationCenterModelTest {
    private fun reminder(room: AppRoom, idNum: Int, title: String, done: Boolean = false) = RoomReminder(
        id = "rem-${room.id}-$idNum",
        room = room,
        title = title,
        jalaliDate = JalaliDate(1405, 10, 8),
        timeLabel = "۰۹:۰۰",
        isDone = done
    )

    @Test fun togglesMasterAndIndividualRemindersSeparatelyAndIsolatedByRoom() {
        val stores = mapOf(AppRoom.LIFE to InMemoryNotifStore(), AppRoom.BUSINESS to InMemoryNotifStore())
        val store = NotificationPrefStore { stores.getValue(it) }

        val lifePrefs = NotificationCenterOps.setReminderEnabled(
            RoomNotificationPrefs(AppRoom.LIFE), "rem-life-1", enabled = false
        )
        store.save(lifePrefs)
        store.save(NotificationCenterOps.setMaster(RoomNotificationPrefs(AppRoom.BUSINESS), enabled = false))

        assertFalse(store.shouldNotify(AppRoom.LIFE, "rem-life-1"))
        assertTrue(store.shouldNotify(AppRoom.LIFE, "rem-life-2"))
        assertFalse(store.shouldNotify(AppRoom.BUSINESS, "rem-business-1"))
    }

    @Test fun buildsItemsOnlyFromRealRemindersInTargetRoom() {
        val life1 = reminder(AppRoom.LIFE, 1, "خرید نان")
        val life2 = reminder(AppRoom.LIFE, 2, "ورزش", done = true)
        val biz1 = reminder(AppRoom.BUSINESS, 1, "سفارش کالا")
        val prefs = NotificationCenterOps.setReminderEnabled(
            RoomNotificationPrefs(AppRoom.LIFE), life1.id, enabled = false
        )

        val items = NotificationCenterOps.buildItems(listOf(life1, life2, biz1), prefs, AppRoom.LIFE)
        assertEquals(2, items.size)
        assertEquals("خرید نان", items[0].reminder.title)
        assertFalse(items[0].individuallyEnabled)
        assertFalse(items[0].effectivelyEnabled)
        assertEquals("ورزش", items[1].reminder.title)
        assertTrue(items[1].individuallyEnabled)
        assertFalse(items[1].effectivelyEnabled) // done reminder is not effectively enabled
    }

    @Test fun decodeRejectsCorruptOrCrossRoomData() {
        val lifeRaw = NotificationCenterOps.encode(
            RoomNotificationPrefs(AppRoom.LIFE, masterEnabled = false, disabledReminderIds = setOf("rem-life-1", "rem-business-9"))
        )
        val decodedLife = NotificationCenterOps.decode(lifeRaw, AppRoom.LIFE)
        assertFalse(decodedLife.masterEnabled)
        assertEquals(setOf("rem-life-1"), decodedLife.disabledReminderIds)

        val cross = NotificationCenterOps.decode(lifeRaw, AppRoom.BUSINESS)
        assertTrue(cross.masterEnabled)
        assertTrue(cross.disabledReminderIds.isEmpty())

        assertEquals(RoomNotificationPrefs(AppRoom.LIFE), NotificationCenterOps.decode("broken", AppRoom.LIFE))
    }
}

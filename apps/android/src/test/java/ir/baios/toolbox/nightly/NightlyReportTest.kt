package ir.baios.toolbox.nightly

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.morning.ManagerDecision
import ir.baios.toolbox.morning.StoredManagerResponse
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightlyReportTest {
    private val today = JalaliDate(1405, 10, 8)
    private val yesterday = JalaliDate(1405, 10, 7)
    private val tomorrow = JalaliDate(1405, 10, 9)

    private fun rem(room: AppRoom, id: String, title: String, date: JalaliDate, done: Boolean = false) =
        RoomReminder(id = id, room = room, title = title, jalaliDate = date, timeLabel = "۰۹:۰۰", isDone = done)

    @Test
    fun emptyRealDataProducesHonestlyEmptySnapshot() {
        val snapshot = NightlyReportBuilder.build(
            room = AppRoom.LIFE,
            today = today,
            reminders = emptyList(),
            voiceTasks = emptyList(),
            managerResponses = emptyList()
        )
        assertTrue(snapshot.isCompletelyEmpty)
        assertEquals(0, snapshot.completedCount)
        assertEquals(0, snapshot.remainingCount)
        assertEquals(0, snapshot.tomorrowCount)
        assertEquals(0, snapshot.todayResponsesTotal)
    }

    @Test
    fun categorizesCompletedRemainingOverdueTomorrowAndIsolatesRooms() {
        val reminders = listOf(
            rem(AppRoom.LIFE, "l-done", "ورزش صبح", today, done = true),
            rem(AppRoom.LIFE, "l-open", "خرید نان", today, done = false),
            rem(AppRoom.LIFE, "l-over", "پرداخت قبض", yesterday, done = false),
            rem(AppRoom.LIFE, "l-tmr", "جلسه خانواده", tomorrow, done = false),
            rem(AppRoom.BUSINESS, "b-open", "سفارش مغازه", today, done = false)
        )
        val responses = listOf(
            StoredManagerResponse("p1", ManagerDecision.ACCEPT, today),
            StoredManagerResponse("p2", ManagerDecision.LATER, today),
            StoredManagerResponse("p3", ManagerDecision.REJECT, yesterday)
        )

        val life = NightlyReportBuilder.build(
            room = AppRoom.LIFE,
            today = today,
            reminders = reminders,
            voiceTasks = listOf("تماس با دکتر"),
            managerResponses = responses,
            todayLoopResponsesTotal = 1,
            todayLoopResponsesAccepted = 1
        )
        assertFalse(life.isCompletelyEmpty)
        assertEquals(listOf("ورزش صبح"), life.completedTodayReminders.map { it.title })
        assertEquals(listOf("خرید نان"), life.remainingTodayReminders.map { it.title })
        assertEquals(listOf("پرداخت قبض"), life.overdueReminders.map { it.title })
        assertEquals(listOf("جلسه خانواده"), life.tomorrowReminders.map { it.title })
        assertEquals(listOf("تماس با دکتر"), life.personalTasks)
        assertEquals(3, life.remainingCount)
        assertEquals(3, life.todayResponsesTotal)
        assertEquals(2, life.todayResponsesAccepted)
        assertEquals(1, life.todayResponsesLater)

        val business = NightlyReportBuilder.build(
            room = AppRoom.BUSINESS,
            today = today,
            reminders = reminders,
            voiceTasks = listOf("تماس با دکتر"),
            managerResponses = emptyList(),
            todayLoopResponsesTotal = 5,
            todayLoopResponsesAccepted = 5
        )
        assertEquals(listOf("سفارش مغازه"), business.remainingTodayReminders.map { it.title })
        assertTrue(business.personalTasks.isEmpty())
        assertEquals(0, business.todayResponsesTotal)
    }
}

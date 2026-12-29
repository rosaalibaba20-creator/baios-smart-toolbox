package ir.baios.toolbox.morning

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.today.CardDomain
import ir.baios.toolbox.today.CardSource
import ir.baios.toolbox.today.DailyLoopReport
import ir.baios.toolbox.today.TodayCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorningReportTest {
    private val today = JalaliDate(1405, 10, 7)
    private val emptyLoop = DailyLoopReport(0, 0, 0)

    @Test
    fun emptyPhoneProducesHonestEmptyReportWithNoFakeItems() {
        val snapshot = MorningReportBuilder.build(
            room = AppRoom.LIFE,
            today = today,
            reminders = emptyList(),
            voiceTasks = emptyList(),
            voiceGoals = emptyList(),
            planCandidates = emptyList(),
            loopReport = emptyLoop,
            todayLoopAcceptedCount = 0,
            todayLoopTotalResponses = 0
        )
        assertTrue(snapshot.isCompletelyEmpty)
        assertTrue(snapshot.priorities.isEmpty())
        assertEquals(0, snapshot.todayReminders.size)
        assertEquals(0, snapshot.overdueReminders.size)
        assertEquals(0, snapshot.upcomingReminders.size)
    }

    @Test
    fun managerPicksAtMostThreeRealPrioritiesAndSeparatesRooms() {
        val reminders = listOf(
            RoomReminder("r-over", AppRoom.LIFE, "مهلت گذشته", today.plusDays(-2), "09:00", false),
            RoomReminder("r-today", AppRoom.LIFE, "یادآور امروز", today, "10:30", false),
            RoomReminder("r-up", AppRoom.LIFE, "مهلت نزدیک", today.plusDays(3), "12:00", false),
            RoomReminder("r-done", AppRoom.LIFE, "انجام‌شده", today, "08:00", true),
            RoomReminder("r-biz", AppRoom.BUSINESS, "کار مغازه", today, "11:00", false)
        )
        val planCards = listOf(
            TodayCard("p1", "کارت برنامه", CardSource.MEMORY, CardDomain.PERSONAL, "از حافظه دوم"),
            TodayCard("p2", "کارت کسب‌وکار", CardSource.MEMORY, CardDomain.BUSINESS, "از حافظه کسب‌وکار")
        )

        val lifeSnapshot = MorningReportBuilder.build(
            room = AppRoom.LIFE,
            today = today,
            reminders = reminders,
            voiceTasks = listOf("خرید نان"),
            voiceGoals = listOf("پیاده‌روی"),
            planCandidates = planCards,
            loopReport = DailyLoopReport(2, 1, 2),
            todayLoopAcceptedCount = 1,
            todayLoopTotalResponses = 2
        )
        assertEquals(1, lifeSnapshot.overdueReminders.size)
        assertEquals(1, lifeSnapshot.todayReminders.size)
        assertEquals(1, lifeSnapshot.upcomingReminders.size)
        assertEquals(3, lifeSnapshot.priorities.size)
        assertEquals("مهلت گذشته", lifeSnapshot.priorities[0].title)
        assertEquals("یادآور امروز", lifeSnapshot.priorities[1].title)
        assertEquals("مهلت نزدیک", lifeSnapshot.priorities[2].title)

        val bizSnapshot = MorningReportBuilder.build(
            room = AppRoom.BUSINESS,
            today = today,
            reminders = reminders,
            voiceTasks = listOf("خرید نان"),
            voiceGoals = listOf("پیاده‌روی"),
            planCandidates = planCards,
            loopReport = emptyLoop,
            todayLoopAcceptedCount = 0,
            todayLoopTotalResponses = 0
        )
        // Personal voice tasks/goals MUST NOT leak into business report.
        assertTrue(bizSnapshot.tasks.isEmpty())
        assertTrue(bizSnapshot.goals.isEmpty())
        assertEquals(1, bizSnapshot.todayReminders.size)
        assertEquals("کار مغازه", bizSnapshot.todayReminders.single().title)
        assertEquals(2, bizSnapshot.priorities.size)
    }

    @Test
    fun managerDecisionCodecAndPersistenceRoundTripCleanly() {
        var responses = MorningReportBuilder.applyDecision(emptyList(), "rem-1", ManagerDecision.ACCEPT, today)
        responses = MorningReportBuilder.applyDecision(responses, "rem-2", ManagerDecision.LATER, today)
        responses = MorningReportBuilder.applyDecision(responses, "rem-1", ManagerDecision.REJECT, today)

        val decoded = MorningReportBuilder.decodeResponses(MorningReportBuilder.encodeResponses(responses))
        assertEquals(ManagerDecision.REJECT, MorningReportBuilder.decisionForToday(decoded, "rem-1", today))
        assertEquals(ManagerDecision.LATER, MorningReportBuilder.decisionForToday(decoded, "rem-2", today))
    }
}

package ir.baios.toolbox.today

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.secondmemory.SecondMemoryNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanMyDayTest {
    private val today = JalaliDate(1405, 10, 7)

    @Test
    fun emptyPhoneDataProducesNoFabricatedCards() {
        val candidates = TodayPlanner.buildCandidates(
            reminders = emptyList(),
            notes = emptyList(),
            tasks = emptyList(),
            goals = emptyList(),
            today = today,
            businessActivated = false
        )
        assertTrue(candidates.isEmpty())
        assertTrue(TodayPlanner.selectTodayCards(candidates, emptyList(), today).isEmpty())
    }

    @Test
    fun realRemindersTasksGoalsAndMemoryAreCappedAtThreeWithReasons() {
        val candidates = TodayPlanner.buildCandidates(
            reminders = listOf(
                RoomReminder(
                    id = "rem-life-1",
                    room = AppRoom.LIFE,
                    title = "ورزش صبحگاهی",
                    jalaliDate = today,
                    timeLabel = "۰۸:۰۰"
                ),
                RoomReminder(
                    id = "rem-business-1",
                    room = AppRoom.BUSINESS,
                    title = "بررسی سفارش مغازه",
                    jalaliDate = today,
                    timeLabel = "۰۹:۰۰"
                )
            ),
            notes = listOf(
                SecondMemoryNote(
                    id = "mem-life-1",
                    room = AppRoom.LIFE,
                    text = "تماس با خانواده",
                    tags = listOf("مهم"),
                    jalaliDate = today
                )
            ),
            tasks = listOf("خرید نان"),
            goals = listOf("مطالعه روزانه"),
            today = today,
            businessActivated = true
        )

        val selected = TodayPlanner.selectTodayCards(candidates, emptyList(), today)
        assertEquals(3, selected.size)
        assertEquals(
            listOf(CardSource.REMINDER, CardSource.REMINDER, CardSource.TASK),
            selected.map { it.source }
        )
        selected.forEach { card ->
            assertTrue(card.reason.isNotBlank())
            assertFalse(card.reason.contains('\n'))
        }
    }

    @Test
    fun businessDataStaysHiddenUntilBusinessRoomIsActivated() {
        val candidates = TodayPlanner.buildCandidates(
            reminders = listOf(
                RoomReminder(
                    id = "rem-business-1",
                    room = AppRoom.BUSINESS,
                    title = "کار مغازه",
                    jalaliDate = today,
                    timeLabel = "۰۹:۰۰"
                )
            ),
            notes = listOf(
                SecondMemoryNote(
                    id = "mem-business-1",
                    room = AppRoom.BUSINESS,
                    text = "یادداشت مغازه",
                    jalaliDate = today
                )
            ),
            tasks = emptyList(),
            goals = emptyList(),
            today = today,
            businessActivated = false
        )
        assertTrue(candidates.isEmpty())
    }

    @Test
    fun responsesPersistByDayAndDoNotHideCardsForever() {
        val candidates = TodayPlanner.voiceCards(
            tasks = listOf("کار یک", "کار دو", "کار سه", "کار چهار"),
            goals = emptyList()
        )
        val first = TodayPlanner.selectTodayCards(candidates, emptyList(), today)
        var responses = TodayPlanner.applyResponse(
            emptyList(), first[0].id, CardDecision.ACCEPTED, today
        )
        responses = TodayPlanner.applyResponse(
            responses, first[1].id, CardDecision.SNOOZED, today
        )
        responses = TodayPlanner.applyResponse(
            responses, first[2].id, CardDecision.DISMISSED, today
        )

        val encoded = TodayPlanner.encodeResponses(responses)
        assertEquals(responses.toSet(), TodayPlanner.decodeResponses(encoded).toSet())

        val afterResponses = TodayPlanner.selectTodayCards(candidates, responses, today)
        assertEquals(first[0].id, afterResponses.first().id)
        assertFalse(afterResponses.any { it.id == first[1].id })
        assertFalse(afterResponses.any { it.id == first[2].id })

        val tomorrow = today.plusDays(1)
        val tomorrowCards = TodayPlanner.selectTodayCards(candidates, responses, tomorrow)
        assertTrue(tomorrowCards.any { it.id == first[1].id })
    }

    @Test
    fun fiveOfSevenReportUsesOnlyRecordedAcceptedDays() {
        var responses = emptyList<DailyResponse>()
        for (offset in 0..4) {
            responses = TodayPlanner.applyResponse(
                responses,
                "card-$offset",
                CardDecision.ACCEPTED,
                today.plusDays(-offset)
            )
        }
        responses = TodayPlanner.applyResponse(
            responses, "rejected", CardDecision.DISMISSED, today.plusDays(-5)
        )
        responses = TodayPlanner.applyResponse(
            responses, "old", CardDecision.ACCEPTED, today.plusDays(-8)
        )

        val report = TodayPlanner.report(responses, today)
        assertEquals(6, report.recordedDaysInLastSeven)
        assertEquals(5, report.acceptedDaysInLastSeven)
        assertEquals(6, report.responsesInLastSeven)
        assertTrue(report.goalReached)
    }
}

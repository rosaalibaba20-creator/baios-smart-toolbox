package ir.baios.toolbox.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanMyDayTest {
    @Test
    fun demoFallbackCoversAllFourSourcesWithDomainAndOneSentenceReason() {
        val demos = TodayPlanner.demoFallbackCandidates()
        assertEquals(CardSource.entries.toSet(), demos.map { it.source }.toSet())
        demos.forEach { card ->
            assertTrue("Demo card ${card.id} must be marked demo", card.isDemo)
            assertTrue("Demo card ${card.id} must have Persian domain label", card.domain.label in setOf("شخصی", "کسب‌وکار"))
            assertTrue("Demo card ${card.id} must have a reason", card.reason.isNotBlank())
            assertFalse("Demo card ${card.id} reason should be single sentence", card.reason.contains('\n'))
        }
    }

    @Test
    fun plannerCapsActiveCardsAtThreeAndPrioritizesDeviceData() {
        val candidates = TodayPlanner.buildCandidates(
            deviceReminders = listOf("یادآوری آزمایشی گوشی"),
            deviceTasks = listOf("کار آزمایشی گوشی"),
            deviceSavedOffers = listOf("پیشنهاد آزمایشی گوشی"),
            deviceNeeds = listOf("نیاز آزمایشی گوشی")
        )
        val selected = TodayPlanner.selectTodayCards(candidates, emptyMap())
        assertEquals(3, selected.size)
        assertTrue(selected.all { !it.isDemo })
        assertEquals(
            listOf(CardSource.REMINDER, CardSource.TASK, CardSource.NEED),
            selected.map { it.source }
        )
    }

    @Test
    fun acceptSnoozeDismissAndUndoBehaveAsExpected() {
        val candidates = TodayPlanner.demoFallbackCandidates()
        val first = TodayPlanner.selectTodayCards(candidates, emptyMap())
        assertEquals(3, first.size)

        val acceptedMap = TodayPlanner.applyDecision(emptyMap(), first[0].id, CardDecision.ACCEPTED)
        val afterAccept = TodayPlanner.selectTodayCards(candidates, acceptedMap)
        assertEquals(first[0].id, afterAccept.first().id)

        val snoozedMap = TodayPlanner.applyDecision(acceptedMap, first[1].id, CardDecision.SNOOZED)
        val afterSnooze = TodayPlanner.selectTodayCards(candidates, snoozedMap)
        assertEquals(3, afterSnooze.size)
        assertFalse(afterSnooze.any { it.id == first[1].id })

        val dismissedMap = TodayPlanner.applyDecision(snoozedMap, first[2].id, CardDecision.DISMISSED)
        val afterDismiss = TodayPlanner.selectTodayCards(candidates, dismissedMap)
        assertFalse(afterDismiss.any { it.id == first[2].id })

        val undone = TodayPlanner.clearDecision(dismissedMap, first[1].id)
        assertFalse(first[1].id in undone)
    }

    @Test
    fun decisionCodecAndLocalListParsersRoundTripCleanly() {
        val decisions = mapOf(
            "c1" to CardDecision.ACCEPTED,
            "c2" to CardDecision.SNOOZED,
            "c3" to CardDecision.DISMISSED
        )
        val encoded = TodayPlanner.encodeDecisions(decisions)
        assertEquals(decisions, TodayPlanner.decodeDecisions(encoded))

        assertEquals(listOf("الف", "ب"), TodayPlanner.parseNewlineList("الف\n\nب\n"))
        assertEquals(listOf("id-1", "id-2"), TodayPlanner.parseSimplePipeList("id-1||id-2"))
        assertEquals(
            listOf("برنج ۵ کیلویی"),
            TodayPlanner.parseNeedTitles("n1\u001Fبرنج ۵ کیلویی\u001Fخواربار\u001Fیادداشت")
        )
    }
}

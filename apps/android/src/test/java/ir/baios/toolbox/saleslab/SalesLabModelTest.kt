package ir.baios.toolbox.saleslab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SalesLabModelTest {
    private val baseline = SalesBaseline(
        salesToman = 7_000_000, visits = 350, invoices = 210,
        avgBasketToman = 33_333, costToman = 5_600_000, profitToman = 1_400_000
    )

    @Test fun threeTransparentProposalsForEveryGoal() {
        SalesGoal.entries.forEach { goal ->
            val proposals = SalesLabModel.proposalsFor(goal, baseline)
            assertEquals(3, proposals.size)
            assertTrue(proposals.all { it.hypothesisFa.contains("فرضیه") })
            assertTrue(proposals.all { it.ruleFa.contains("قاعده شفاف") })
            assertTrue(proposals.all { it.minDataDays == SalesLabModel.MIN_DATA_DAYS })
            assertTrue(proposals.all { it.costCapToman in 1..baseline.profitToman })
        }
    }

    @Test fun costCapIsZeroWhenBaselineProfitUnknown() {
        val proposals = SalesLabModel.proposalsFor(SalesGoal.MORE_SALES, SalesBaseline())
        assertTrue(proposals.all { it.costCapToman == 0L })
        assertTrue(proposals.all { it.ruleFa.contains("دستی") })
    }

    @Test fun zeroDivisionIsUnknownNotFakeZero() {
        val metrics = SalesLabModel.metrics(SalesExperiment())
        assertNull(metrics.conversion)
        assertNull(metrics.returnOnCost)
        assertNull(metrics.addedProfitToman)
        assertEquals(SalesVerdict.INSUFFICIENT, metrics.verdict)
    }

    @Test fun demoScenariosGiveSuccessFailureAndInsufficient() {
        val verdicts = SalesLabModel.demoScenarios().map { (_, demo) ->
            assertEquals(SalesDataKind.DEMO, demo.kind)
            assertTrue(demo.days.all { it.kind == SalesDataKind.DEMO })
            SalesLabModel.metrics(demo).verdict
        }
        assertEquals(
            listOf(SalesVerdict.CONTINUE, SalesVerdict.STOP, SalesVerdict.INSUFFICIENT),
            verdicts
        )
    }

    @Test fun addedSalesWithoutAddedProfitChangesOneVariable() {
        val experiment = SalesExperiment(
            baseline = baseline,
            days = (1..7).map {
                SalesDayEntry(it, salesToman = 1_100_000, visits = 55, invoices = 33,
                    costToman = 200_000, done = true)
            }
        )
        val metrics = SalesLabModel.metrics(experiment)
        assertTrue(metrics.addedSalesToman > 0)
        assertTrue((metrics.addedProfitToman ?: 0) <= 0)
        assertEquals(SalesVerdict.CHANGE_ONE_VARIABLE, metrics.verdict)
    }

    @Test fun correctionKeepsHistory() {
        var experiment = SalesExperiment(baseline = baseline)
        experiment = SalesLabModel.recordDay(
            experiment, SalesDayEntry(1, salesToman = 100, visits = 10, invoices = 5, done = true)
        )
        experiment = SalesLabModel.recordDay(
            experiment, SalesDayEntry(1, salesToman = 200, visits = 12, invoices = 6, done = true)
        )
        val day = experiment.days.first()
        assertEquals(200L, day.salesToman)
        assertEquals(1, day.history.size)
        assertTrue(day.history.first().contains("اصلاح"))
    }

    @Test fun encodeDecodeRoundTrip() {
        val experiment = SalesLabModel.recordDay(
            SalesExperiment(
                goal = SalesGoal.STALE_STOCK, goalNote = "کالای راکد انبار",
                baseline = baseline, proposalId = "stale_stock-2", reminderOptIn = true
            ),
            SalesDayEntry(3, salesToman = 500_000, visits = 40, invoices = 20,
                costToman = 10_000, note = "روز سوم", done = true)
        )
        val decoded = SalesLabModel.decode(SalesLabModel.encode(experiment))
        assertEquals(experiment.goal, decoded.goal)
        assertEquals(experiment.goalNote, decoded.goalNote)
        assertEquals(experiment.proposalId, decoded.proposalId)
        assertEquals(true, decoded.reminderOptIn)
        assertEquals(7, decoded.days.size)
        assertEquals(500_000L, decoded.days[2].salesToman)
        assertEquals("روز سوم", decoded.days[2].note)
    }

    @Test fun corruptDataFallsBackToEmptyExperiment() {
        val decoded = SalesLabModel.decode("{خراب")
        assertEquals(7, decoded.days.size)
        assertEquals(SalesVerdict.INSUFFICIENT, SalesLabModel.metrics(decoded).verdict)
    }
}

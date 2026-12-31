package ir.baios.toolbox.dwp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DwpStage2ModelTest {
    @Test fun hiringNeedsReadyAndAccess() {
        val base = DwpCooperation("spec-20261219-03")
        assertEquals(DwpCooperationState.PENDING_REVIEW,
            base.requestHiring(true, DwpAccessGrant()).state)
        assertEquals(DwpCooperationState.PENDING_REVIEW,
            base.requestHiring(false, DwpAccessGrant(readCostInputs = true)).state)
        assertEquals(DwpCooperationState.ACTIVE,
            base.requestHiring(true, DwpAccessGrant(readCostInputs = true)).state)
    }

    @Test fun endRevokesAccess() {
        val active = DwpCooperation("x").requestHiring(true, DwpAccessGrant(true, true, true))
        val ended = active.end()
        assertEquals(DwpCooperationState.ENDED, ended.state)
        assertFalse(ended.access.anyGranted)
    }

    @Test fun recoveryKeepsSameMissionAndKey() {
        val ready = DwpMissionSession("m1", "k1", DwpMissionState.READY)
        val recovered = ready.disconnect().recover()
        assertEquals(DwpMissionState.RECOVERED, recovered.state)
        assertEquals("m1", recovered.missionId)
        assertEquals("k1", recovered.idempotencyKey)
    }

    @Test fun dynamicFormPreviewAndMissing() {
        val form = DwpCostForm(
            productNameFa = "شیرینی", outputQuantity = 10.0,
            ingredients = listOf(DwpIngredientRow("آرد", 2.0, "کیلوگرم", 50_000)),
            laborHours = 1.0, hourlyWageToman = 100_000,
            salePricePerUnitToman = 30_000
        )
        assertTrue(form.isReadyForReview)
        val preview = form.preview()
        assertEquals(200_000L, preview.totalCostToman)
        assertEquals(20_000L, preview.unitCostToman)
        assertEquals(10_000L, preview.profitPerUnitToman)
        assertTrue(DwpCostForm().missingFa.isNotEmpty())
    }

    @Test fun lossWarningWhenSaleBelowCost() {
        val form = DwpCostForm(
            productNameFa = "x", outputQuantity = 1.0,
            ingredients = listOf(DwpIngredientRow("a", 1.0, "عدد", 90_000)),
            salePricePerUnitToman = 50_000
        )
        assertTrue(form.preview().warningsFa.any { it.contains("زیان") })
    }

    @Test fun apiV1PathsAndMockNeverAuthorizes() {
        assertEquals("/api/dwp/v1/employees", DwpApiV1.EMPLOYEES)
        assertEquals("/api/dwp/v1/missions/m1/result", DwpApiV1.missionResult("m1"))
        val result = DwpMockTransport().request("POST", DwpApiV1.MISSIONS, "k1")
        assertTrue(result.ok)
        assertEquals("contract_mock", result.mode)
    }
}

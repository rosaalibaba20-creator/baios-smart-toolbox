package ir.baios.toolbox.dwp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DwpLabFlowTest {
    @Test fun envelopeAcceptsOnlySandboxContractV1() {
        val ok = """{"contract_version":"1.0.0","mode":"local_sandbox",""" +
            """"effect_authorized":false,"data":{"status":"ok"}}"""
        assertNotNull(dwpValidateEnvelope(ok))
        assertNull(dwpValidateEnvelope(ok.replace("1.0.0", "2.0.0")))
        assertNull(dwpValidateEnvelope(ok.replace("local_sandbox", "contract_mock")))
        assertNull(dwpValidateEnvelope(ok.replace("false", "true")))
        assertNull(dwpValidateEnvelope("not json"))
        assertNull(dwpValidateEnvelope(null))
    }

    @Test fun receiptMustMatchMissionAndCorrelation() {
        assertTrue(dwpReceiptMatches("rcpt-1", "rcpt-1", "m-1", "m-1", "c-1", "c-1"))
        assertFalse(dwpReceiptMatches("rcpt-1", "rcpt-2", "m-1", "m-1", "c-1", "c-1"))
        assertFalse(dwpReceiptMatches(null, null, "m-1", "m-1", "c-1", "c-1"))
        assertFalse(dwpReceiptMatches("rcpt-1", "rcpt-1", "m-1", "m-2", "c-1", "c-1"))
    }

    @Test fun costInputMapsFormWithSyntheticLabelsAndDecimalStrings() {
        val form = DwpCostForm(
            productNameFa = "شیرینی", outputQuantity = 5.0,
            ingredients = listOf(DwpIngredientRow("آرد", 2.0, "کیلوگرم", 50_000)),
            laborHours = 1.0, hourlyWageToman = 100_000,
            energyToman = 70_000, salePricePerUnitToman = 100_000
        )
        val input = dwpCostInputJson(form)
        assertEquals("شیرینی نمونه", input.getString("product_name"))
        assertEquals(5, input.getInt("sellable_units"))
        assertEquals("70000", input.getString("energy"))
        assertEquals("60", input.getString("labor_minutes"))
        val material = input.getJSONArray("materials").getJSONObject(0)
        assertEquals("آرد نمونه", material.getString("name"))
        assertEquals("kg", material.getString("unit"))
        assertEquals("100000", material.getString("purchase_price"))
    }

    @Test fun completeCycleNeedsValidResultReceiptTerminationAndRevocation() {
        val full = dwpCycleVerdict(true, true, true, true)
        assertTrue(full.complete); assertFalse(full.needsRecovery)
        val noTermination = dwpCycleVerdict(true, true, false, true)
        assertFalse(noTermination.complete); assertTrue(noTermination.needsRecovery)
        assertTrue(noTermination.messageFa.contains("نیازمند بازیابی"))
        val noRevocation = dwpCycleVerdict(true, true, true, false)
        assertFalse(noRevocation.complete); assertTrue(noRevocation.needsRecovery)
        val badReceipt = dwpCycleVerdict(true, false, true, true)
        assertFalse(badReceipt.complete); assertFalse(badReceipt.needsRecovery)
        val badResult = dwpCycleVerdict(false, true, true, true)
        assertFalse(badResult.complete); assertFalse(badResult.needsRecovery)
    }

    @Test fun disconnectedLabFailsHonestlyWithoutMockFallback() {
        val flow = DwpLabFlow(DwpLabTransport(DwpLabConfig("http://127.0.0.1:9")))
        val form = DwpCostForm(
            productNameFa = "شیرینی نمونه", outputQuantity = 10.0,
            ingredients = listOf(DwpIngredientRow("آرد نمونه", 2.0, "کیلوگرم", 50_000)),
            salePricePerUnitToman = 100_000
        )
        val outcome = flow.runFullFlow("بهای تولید شیرینی من را حساب کن", form)
        assertFalse(outcome.ok)
        assertTrue(outcome.messageFa.contains("به Mock برگشته نشد"))
        assertNull(outcome.unitCost)
    }
}

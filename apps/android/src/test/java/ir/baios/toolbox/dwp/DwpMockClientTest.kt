package ir.baios.toolbox.dwp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DwpMockClientTest {
    private val client = DwpMockClient()

    @Test fun mockModeNeverAuthorizesEffect() {
        assertEquals("contract_mock", client.mode)
        assertFalse(client.effectAuthorized)
    }

    @Test fun twoSyntheticEmployeesOnly() {
        assertEquals(2, client.employees().size)
        assertEquals(1, client.employees().count { it.ready })
    }

    @Test fun discoveryFindsCostSpecialist() {
        val found = client.discover("بهای تولید شیرینی من را حساب کن")
        assertEquals(listOf("spec-20261219-03"), found.map { it.id })
    }

    @Test fun unknownRequestHasNoFakeEmployee() {
        assertTrue(client.discover("درخواست نامرتبط").isEmpty())
    }

    @Test fun costReferenceMatchesContractExample() {
        val cost = client.costReference()
        assertEquals(80_000L, cost.unitCostToman)
        assertEquals(800_000L, cost.totalCostToman)
        assertEquals(20.0, cost.marginPercent, 0.001)
    }
}

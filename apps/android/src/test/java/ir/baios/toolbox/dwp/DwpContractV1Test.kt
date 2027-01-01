package ir.baios.toolbox.dwp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** آزمون قرارداد رسمی دات نسخه 1.0.0؛ جلوگیری از اختلاف مسیر و متد. */
class DwpContractV1Test {
    @Test fun officialBaseAndPaths() {
        assertEquals("1.0.0", DwpApiV1.CONTRACT_VERSION)
        assertEquals("/dwp/v1", DwpApiV1.BASE_PATH)
        assertEquals("/dwp/v1/discovery", DwpApiV1.DISCOVERY)
        assertEquals("/dwp/v1/hires", DwpApiV1.HIRES)
        assertEquals("/dwp/v1/hires/h1/transition", DwpApiV1.hireTransition("h1"))
        assertEquals("/dwp/v1/hires/h1/permission", DwpApiV1.hirePermission("h1"))
        assertEquals("/dwp/v1/missions", DwpApiV1.MISSIONS)
        assertEquals("/dwp/v1/missions/m1/execute", DwpApiV1.missionExecute("m1"))
        assertEquals("/dwp/v1/results/r1", DwpApiV1.result("r1"))
    }

    @Test fun officialMethods() {
        assertEquals(setOf("POST"), DwpApiV1.METHODS[DwpApiV1.DISCOVERY])
        assertEquals(setOf("GET", "POST"), DwpApiV1.METHODS[DwpApiV1.HIRES])
        assertEquals(setOf("POST"), DwpApiV1.METHODS["/dwp/v1/hires/{hire_id}/transition"])
        assertEquals(setOf("GET"), DwpApiV1.METHODS["/dwp/v1/hires/{hire_id}/permission"])
        assertEquals(setOf("GET", "POST"), DwpApiV1.METHODS[DwpApiV1.MISSIONS])
        assertEquals(setOf("POST"), DwpApiV1.METHODS["/dwp/v1/missions/{mission_id}/execute"])
        assertEquals(setOf("GET"), DwpApiV1.METHODS["/dwp/v1/results/{result_id}"])
        assertEquals(17, DwpApiV1.METHODS.size)
    }

    @Test fun requiredRequestFieldsMatchSchema() {
        assertTrue(DwpApiV1.REQUIRED_REQUEST_FIELDS.getValue(DwpApiV1.HIRES)
            .containsAll(listOf("employee_id", "idempotency_key", "cost_limit")))
        assertTrue(DwpApiV1.REQUIRED_REQUEST_FIELDS.getValue(DwpApiV1.MISSIONS)
            .containsAll(listOf("hire_id", "skill_id", "correlation_id", "input")))
        assertEquals(listOf("expected_revision", "idempotency_key"),
            DwpApiV1.REQUIRED_REQUEST_FIELDS["/dwp/v1/missions/{mission_id}/execute"])
    }
}

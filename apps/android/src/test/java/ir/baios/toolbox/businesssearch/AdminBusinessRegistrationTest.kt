package ir.baios.toolbox.businesssearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminBusinessRegistrationTest {
    @Test
    fun seedHasExactlyThreeApprovedTestSamples() {
        val seed = AdminBusinessOps.seedTestSamples()
        assertEquals(3, seed.size)
        assertTrue(seed.all { it.isTestSample && it.approved })
        assertTrue(seed.all { "تستی" in it.nameFa })
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val seed = AdminBusinessOps.seedTestSamples()
        assertEquals(seed, AdminBusinessOps.decode(AdminBusinessOps.encode(seed)))
    }

    @Test
    fun approvedSampleAppearsInSearch() {
        val businesses = AdminBusinessOps.seedTestSamples().mapNotNull {
            AdminBusinessOps.toLocalBusiness(it)
        }
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val results = LocalBusinessSearchOps.searchAndRank(
            businesses = businesses,
            refX = bouali.x,
            refY = bouali.y,
            rawQuery = "رستوران در خیابان بوعلی",
            filter = BusinessSearchFilter(),
            currentHour = 12
        )
        assertEquals(1, results.size)
        assertTrue(results.first().business.isDemo)
    }
}

package ir.baios.toolbox.businesssearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OsmHamedanBusinessesTest {
    @Test
    fun importedCountsAreBoualiAndMahdiehOnly() {
        assertEquals(121, OsmHamedanBusinesses.seeds.count { it.neighborhoodId == "bouali" })
        assertEquals(19, OsmHamedanBusinesses.seeds.count { it.neighborhoodId == "mahdieh" })
        assertEquals(140, OsmHamedanBusinesses.seeds.size)
        assertEquals(
            OsmHamedanBusinesses.seeds.size,
            OsmHamedanBusinesses.seeds.mapNotNull { it.id }.distinct().size
        )
    }

    @Test
    fun importedBusinessStartsUnverifiedWithoutInventedData() {
        val business = OsmHamedanBusinesses.toLocalBusiness(
            OsmHamedanBusinesses.seeds.first(),
            adminApproved = false
        )!!
        assertFalse(business.isDemo)
        assertEquals("تأییدنشده", business.verificationLabelFa)
        assertTrue(business.sourceLabelFa.orEmpty().contains("OpenStreetMap"))
        assertTrue(business.sourceLabelFa.orEmpty().contains("ODbL"))
        assertEquals(0, business.reviewCount)
        assertTrue(business.offers.isEmpty())
        assertTrue(business.reviews.isEmpty())
        assertFalse(LocalBusinessSearchOps.isOpenAt(business, 12))
        assertTrue(business.sourceUrl.orEmpty().startsWith("https://www.openstreetmap.org/"))
        assertTrue(business.sourceDateLabelFa.orEmpty().contains("استخراج"))
        assertTrue(business.reviewDateLabelFa.orEmpty().contains("انجام نشده"))
    }

    @Test
    fun adminApprovalChangesVerificationLabel() {
        val business = OsmHamedanBusinesses.toLocalBusiness(
            OsmHamedanBusinesses.seeds.first(),
            adminApproved = true
        )!!
        assertEquals("تأییدشده توسط ادمین", business.verificationLabelFa)
    }

    @Test
    fun navigationUsesExactOsmCoordinates() {
        val seed = OsmHamedanBusinesses.seeds.first()
        val business = OsmHamedanBusinesses.toLocalBusiness(seed, adminApproved = false)!!
        val destination = BusinessNavigationOps.destinationFor(business)
        assertEquals(seed.latitude, destination.latitude, 0.0)
        assertEquals(seed.longitude, destination.longitude, 0.0)
        assertFalse(destination.isApproximateDemo)
    }

    @Test
    fun osmBusinessIsSearchableByStreet() {
        val businesses = OsmHamedanBusinesses.seeds.mapNotNull {
            OsmHamedanBusinesses.toLocalBusiness(it, adminApproved = false)
        }
        val results = LocalBusinessSearchOps.searchAndRank(
            businesses = businesses,
            refX = 0.50f,
            refY = 0.45f,
            rawQuery = "رستوران در خیابان مهدیه",
            filter = BusinessSearchFilter(),
            currentHour = 12
        )
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.business.neighborhoodId == "mahdieh" })
    }
}

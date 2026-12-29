package ir.baios.toolbox.businesssearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessNavigationTest {
    private fun business(neighborhoodId: String, nameFa: String) = LocalBusiness(
        id = "test-$neighborhoodId",
        nameFa = "کسب‌وکار آزمایشی",
        category = BusinessCategory.FOOD,
        neighborhoodId = neighborhoodId,
        neighborhoodNameFa = nameFa,
        x = 0.5f, y = 0.5f,
        rating = 0.0, reviewCount = 0,
        openHour = 9, closeHour = 21,
        hoursLabelFa = "۹ تا ۲۱ (نمایشی)",
        descriptionFa = "نمایشی",
        isVip = false,
        offers = emptyList(),
        reviews = emptyList(),
        digitalCatalog = emptyList()
    )

    @Test
    fun destinationIsApproximateNeighborhoodCenterInHamedan() {
        val d = BusinessNavigationOps.destinationFor(business("bouali", "خیابان بوعلی"))
        assertTrue(d.isApproximateDemo)
        assertTrue(d.latitude in 34.70..34.90)
        assertTrue(d.longitude in 48.40..48.60)
        assertEquals("خیابان بوعلی، همدان", d.labelFa)
    }

    @Test
    fun baladAndNeshanUrlsCarryDestinationOnlyNoOrigin() {
        val d = BusinessNavigationOps.destinationFor(business("mahdieh", "مهدیه"))
        val balad = BusinessNavigationOps.appUrl(NavigationApp.BALAD, d)
        val neshan = BusinessNavigationOps.appUrl(NavigationApp.NESHAN, d)
        assertTrue(balad.startsWith("https://balad.ir/directions/driving?destination=34."))
        assertTrue(neshan.startsWith("https://nshn.ir/?destination=34."))
        // No origin: the map app routes from the customer's current location,
        // and BAIOS never reads or sends that location.
        assertTrue("origin" !in balad && "origin" !in neshan)
        assertTrue(BusinessNavigationOps.webUrl(NavigationApp.NESHAN, d)
            .startsWith("https://neshan.org/maps/share/34."))
    }

    @Test
    fun unknownNeighborhoodFallsBackToHamedanCenter() {
        val d = BusinessNavigationOps.destinationFor(business("unknown", "نامشخص"))
        assertTrue(d.latitude in 34.70..34.90)
        assertTrue(d.longitude in 48.40..48.60)
    }
}

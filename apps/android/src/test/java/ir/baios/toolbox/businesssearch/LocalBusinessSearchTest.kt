package ir.baios.toolbox.businesssearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalBusinessSearchTest {
    @Test
    fun datasetCoversAllEightCategoriesWithDemoLabelsAndUniqueIds() {
        val businesses = HamedanDemoData.businesses
        assertEquals(businesses.size, businesses.map { it.id }.toSet().size)
        val presentCategories = businesses.map { it.category }.toSet()
        assertEquals(BusinessCategory.entries.toSet(), presentCategories)
        businesses.forEach { b ->
            assertTrue("Business ${b.id} must be demo", b.isDemo)
            assertTrue("Business ${b.id} name must contain نمایشی", b.nameFa.contains(BUSINESS_SEARCH_DEMO_LABEL))
            assertTrue("Business ${b.id} hours must contain نمایشی", b.hoursLabelFa.contains(BUSINESS_SEARCH_DEMO_LABEL))
            assertTrue("Business ${b.id} description must contain نمایشی", b.descriptionFa.contains(BUSINESS_SEARCH_DEMO_LABEL))
        }
    }

    @Test
    fun parsesNaturalPersianQueries() {
        val q1 = LocalBusinessSearchOps.parseQuery("رستوران در خیابان بوعلی")
        assertEquals(BusinessCategory.FOOD, q1.matchedCategory)
        assertEquals("bouali", q1.matchedNeighborhoodId)

        val q2 = LocalBusinessSearchOps.parseQuery("تعمیرگاه موبایل نزدیک من")
        assertEquals(BusinessCategory.REPAIRS, q2.matchedCategory)
        assertTrue(q2.prefersNearest)
    }

    @Test
    fun vipCannotHideLowRatingOrFarDistance() {
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val results = LocalBusinessSearchOps.searchAndRank(
            businesses = HamedanDemoData.businesses,
            refX = bouali.x,
            refY = bouali.y,
            rawQuery = "",
            filter = BusinessSearchFilter(selectedCategory = BusinessCategory.REPAIRS),
            currentHour = 14
        )
        assertEquals(2, results.size)
        // Non-VIP close high-rated repair shop MUST beat VIP far low-rated repair shop.
        assertEquals("hmd-repair-1", results[0].business.id)
        assertEquals("hmd-repair-2", results[1].business.id)
        assertTrue(results[1].rankReasonFa.contains("VIP"))
    }

    @Test
    fun filtersWorkAccurately() {
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val vipOnly = LocalBusinessSearchOps.searchAndRank(
            HamedanDemoData.businesses, bouali.x, bouali.y, "",
            BusinessSearchFilter(onlyVip = true), currentHour = 14
        )
        assertTrue(vipOnly.isNotEmpty() && vipOnly.all { it.business.isVip })

        val discountOnly = LocalBusinessSearchOps.searchAndRank(
            HamedanDemoData.businesses, bouali.x, bouali.y, "",
            BusinessSearchFilter(onlyDiscount = true), currentHour = 14
        )
        assertTrue(discountOnly.isNotEmpty() && discountOnly.all { it.hasDiscount })

        val highRating = LocalBusinessSearchOps.searchAndRank(
            HamedanDemoData.businesses, bouali.x, bouali.y, "",
            BusinessSearchFilter(onlyHighRating = true), currentHour = 14
        )
        assertTrue(highRating.isNotEmpty() && highRating.all { it.business.rating >= 4.0 })

        val openAtNight = LocalBusinessSearchOps.searchAndRank(
            HamedanDemoData.businesses, bouali.x, bouali.y, "",
            BusinessSearchFilter(onlyOpenNow = true), currentHour = 3
        )
        assertEquals(listOf("hmd-health-1"), openAtNight.map { it.business.id })
    }

    @Test
    fun emptyResultsProduceHelpfulNearestSuggestion() {
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val suggestion = LocalBusinessSearchOps.emptySuggestion(
            HamedanDemoData.businesses, bouali.x, bouali.y,
            "کالای ناموجود عجیب",
            BusinessSearchFilter(selectedCategory = BusinessCategory.HEALTH, onlyVip = true)
        )
        assertNotNull(suggestion.suggestedNeighborhood)
        assertTrue(suggestion.messageFa.contains("پیدا نشد"))
    }

    @Test
    fun digitalEmployeeAlwaysMarksReplyAsDemoAndNonBindingPrice() {
        val shop = HamedanDemoData.businesses.first()
        val reply = LocalBusinessSearchOps.replyFromDigitalEmployee(shop, "کباب دارید؟")
        assertTrue(reply.contains("نمایشی"))
        assertTrue(reply.contains("قیمت قطعی نیست"))

        val unknownReply = LocalBusinessSearchOps.replyFromDigitalEmployee(shop, "چیز نامشخص")
        assertTrue(unknownReply.contains("نمایشی"))
        assertTrue(unknownReply.contains("قیمت قطعی نیست"))
    }

    @Test
    fun demoQrMatrixIsDeterministicAndCodecRoundTrips() {
        val m1 = LocalBusinessSearchOps.demoQrMatrix("DEMO-HMD-101")
        val m2 = LocalBusinessSearchOps.demoQrMatrix("DEMO-HMD-101")
        assertEquals(15, m1.size)
        assertEquals(m1, m2)

        val encoded = LocalBusinessSearchOps.encodeList(listOf("رستوران", "کافه", "رستوران"))
        assertEquals(listOf("رستوران", "کافه"), LocalBusinessSearchOps.decodeList(encoded))
        assertFalse(LocalBusinessSearchOps.isOpenAt(HamedanDemoData.businesses.first(), 2))
    }
}

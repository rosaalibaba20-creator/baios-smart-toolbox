package ir.baios.toolbox.businesssearch

import ir.baios.toolbox.club.LoyaltyState
import ir.baios.toolbox.club.SmartQrLoyaltyOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodSmartTest {
    @Test fun sharedCatalogCounts() {
        assertEquals(5, SmartQrLoyaltyOps.pilotShops.size)
        assertEquals(20, SmartQrLoyaltyOps.pilotCustomers.size)
        assertEquals(50, NeighborhoodSmartOps.catalog.size)
        assertEquals(10, NeighborhoodSmartOps.offers(1_000).size)
        assertTrue(NeighborhoodSmartOps.offers(1_000).all { it.isActive(1_000) })
    }

    @Test fun synonymsAndBudget() {
        assertEquals(500_000L, NeighborhoodSmartOps.parseBudgetToman("قهوه‌خونه زیر ۵۰۰ هزار تومان"))
        assertEquals(2_000_000L, NeighborhoodSmartOps.parseBudgetToman("تا ۲ میلیون تومان"))
        val parsed = LocalBusinessSearchOps.parseQuery("قهوه‌خونه زیر ۵۰۰ هزار تومان")
        assertEquals(BusinessCategory.FOOD, parsed.matchedCategory)
        assertEquals(500_000L, parsed.maxBudgetToman)
        val hits = NeighborhoodSmartOps.searchCatalog("قهوه زیر ۵۰۰ هزار تومان", 1_000)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { it.item.priceToman <= 500_000L })
    }

    @Test fun vipDoesNotChangeScoreAndExpiredOfferDoesNotCount() {
        val base = HamedanDemoData.businesses.first()
        val vip = base.copy(isVip = true)
        val plain = base.copy(isVip = false)
        assertEquals(
            LocalBusinessSearchOps.scoreOf(plain, 1.0, 1_000),
            LocalBusinessSearchOps.scoreOf(vip, 1.0, 1_000), 0.0
        )
        val expired = base.copy(
            offers = listOf(DemoOffer("x", "منقضی", 50, "X", "تمام‌شده", validUntilEpochMs = 500))
        )
        assertTrue(expired.activeOffers(1_000).isEmpty())
        assertTrue(LocalBusinessSearchOps.scoreOf(expired, 1.0, 1_000) < LocalBusinessSearchOps.scoreOf(base, 1.0, 1_000))
    }

    @Test fun exactCategoryTermsAreNotBypassed() {
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        fun ids(q: String) = LocalBusinessSearchOps.searchAndRank(
            HamedanDemoData.businesses, bouali.x, bouali.y, q, BusinessSearchFilter(), 14, 1_000
        ).map { it.business.id }
        assertEquals(listOf("hmd-food-1"), ids("رستوران"))
        assertEquals(listOf("hmd-food-2"), ids("نانوایی"))
        assertTrue(ids("تعمیر لباسشویی").isEmpty())
    }

    @Test fun budgetNeedsRelevantAvailablePricedItemAndRialIsTenth() {
        assertEquals(50_000L, NeighborhoodSmartOps.parseBudgetToman("زیر ۵۰۰ هزار ریال"))
        assertEquals(200_000L, NeighborhoodSmartOps.parseBudgetToman("تا ۲ میلیون ریال"))
        val base = HamedanDemoData.businesses.first()
        val cheapUnrelated = base.copy(
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("قهوه"), "قهوه نمونه", true, "نمایشی", 900_000),
                DemoDigitalItem(listOf("چای"), "چای نمونه", true, "نمایشی", 10_000),
                DemoDigitalItem(listOf("قهوه"), "قهوه ناموجود", false, "نمایشی", 5_000)
            )
        )
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val hits = LocalBusinessSearchOps.searchAndRank(
            listOf(cheapUnrelated), bouali.x, bouali.y,
            "قهوه زیر ۵۰۰ هزار تومان", BusinessSearchFilter(), 14, 1_000
        )
        assertTrue(hits.isEmpty())
        // کاتالوگ: کالای ارزان نامرتبط و ناموجود بودجه را پاس نمی‌کنند.
        val catalogHits = NeighborhoodSmartOps.searchCatalog("قهوه زیر ۶۰ هزار تومان", 1_000)
        assertTrue(catalogHits.all { it.item.available && "قهوه" in it.item.titleFa })
    }

    @Test fun offerExpiryIsFixedExactAndUnknownIsInactive() {
        val first = NeighborhoodSmartOps.offers(1_000)
        val reloaded = NeighborhoodSmartOps.offers(1_000 + 365L * 24 * 60 * 60 * 1000)
        assertEquals(first.map { it.validUntilEpochMs }, reloaded.map { it.validUntilEpochMs })
        val offer = first.first()
        assertTrue(offer.isActive(offer.validUntilEpochMs - 1))
        assertTrue(!offer.isActive(offer.validUntilEpochMs))
        val unknown = DemoOffer("u", "نامعلوم", 10, "U", "نامعلوم", validUntilEpochMs = null)
        assertTrue(!unknown.isActive(1_000))
        val exact = DemoOffer("e", "دقیق", 10, "E", "دقیق", validUntilEpochMs = 2_000)
        assertTrue(exact.isActive(1_999))
        assertTrue(!exact.isActive(2_000))
        // ساعت برابر: لحظه بازشدن باز است، لحظه بستن بسته است.
        val shop = HamedanDemoData.businesses.first()
        assertTrue(LocalBusinessSearchOps.isOpenAt(shop, shop.openHour))
        assertTrue(!LocalBusinessSearchOps.isOpenAt(shop, shop.closeHour))
    }

    @Test fun catalogCheckoutConnectsToQrLedger() {
        val item = NeighborhoodSmartOps.catalog.first()
        val customer = SmartQrLoyaltyOps.pilotCustomers.first().id
        val joined = SmartQrLoyaltyOps.join(LoyaltyState(), item.shopId, customer, "nb-join", 1_000).state
        val bought = NeighborhoodSmartOps.trialCheckout(joined, customer, item.id, "nb-buy", 2_000)
        assertTrue(bought.ok)
        assertTrue(bought.state.balance(item.shopId, customer) > 0)
        val replay = NeighborhoodSmartOps.trialCheckout(bought.state, customer, item.id, "nb-buy", 2_100)
        assertTrue(!replay.ok)
    }

    @Test fun build229HoursBudgetDiscountEdges() {
        val shop = HamedanDemoData.businesses.first()
        // ساعت باز و بسته برابر یا نامعتبر، باز شمرده نمی‌شود.
        assertTrue(!LocalBusinessSearchOps.isOpenAt(shop.copy(openHour = 9, closeHour = 9), 9))
        assertTrue(!LocalBusinessSearchOps.isOpenAt(shop.copy(openHour = 25, closeHour = 26), 12))
        assertTrue(LocalBusinessSearchOps.isOpenAt(shop.copy(openHour = 0, closeHour = 24), 3))
        // تخفیف بالای صد درصد فعال نیست.
        val over = DemoOffer("over", "بیش از صد", 150, "X", "نامعتبر", validUntilEpochMs = 9_999)
        assertTrue(!over.isActive(1_000))
        // قیمت صفر یا منفی بودجه را پاس نمی‌کند.
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val zeroPriced = shop.copy(digitalCatalog = listOf(
            DemoDigitalItem(listOf("قهوه"), "قهوه نمونه", true, "نمایشی", 0),
            DemoDigitalItem(listOf("قهوه"), "قهوه نمونه", true, "نمایشی", -5_000)
        ))
        assertTrue(LocalBusinessSearchOps.searchAndRank(
            listOf(zeroPriced), bouali.x, bouali.y,
            "قهوه زیر ۵۰۰ هزار تومان", BusinessSearchFilter(), 14, 1_000
        ).isEmpty())
    }

    @Test fun mainViewIsRealHamedanOnlyAndLabIsSeparate() {
        val admin = AdminBusinessOps.seedTestSamples() + AdminBusinessEntry(
            id = "admin-real-1", nameFa = "پوشاک واقعی ثبت ادمین", category = BusinessCategory.CLOTHING,
            neighborhoodId = "bouali", offerTitleFa = "", discountPercent = 0, isVip = false,
            photoLabelFa = "", approved = true, isTestSample = false
        )
        val osm = OsmHamedanBusinesses.seeds
            .mapNotNull { OsmHamedanBusinesses.toLocalBusiness(it, false) }
        val main = NeighborhoodDataOps.mainBusinesses(admin, osm)
        assertTrue(main.none { it.isDemo })
        assertTrue(main.any { it.id == "sourced-farsh-melli-hamedan" })
        assertEquals(5, main.count { it.id.startsWith("sourced-") && it.category == BusinessCategory.HEALTH })
        assertTrue(main.any { it.id == "admin-real-1" })
        assertTrue(main.none { it.id.startsWith("admin-test-") })
        assertTrue(main.all { it.addressLabelFa?.contains("همدان") == true || it.sourceLabelFa != null })
        val lab = NeighborhoodDataOps.labBusinesses(admin)
        assertTrue(lab.isNotEmpty() && lab.all { it.isDemo })
        // اولویت‌های شهر همدان در داده واقعی پیدا می‌شوند.
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        fun search(q: String) = LocalBusinessSearchOps.searchAndRank(
            main, bouali.x, bouali.y, q, BusinessSearchFilter(), 14, 1_000
        )
        assertTrue(search("فرش ملی").any { it.business.id == "sourced-farsh-melli-hamedan" })
        assertTrue(search("بیمارستان").isNotEmpty())
        assertTrue(search("رستوران").isNotEmpty())
        assertTrue(search("پوشاک").isNotEmpty())
    }

    @Test fun budgetRequiresEverySpecificItemTokenAndHasDiscountChecksExpiry() {
        val base = HamedanDemoData.businesses.first { it.category == BusinessCategory.CLOTHING }
        val shop = base.copy(
            nameFa = "کفش‌فروشی نمونه",
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("کفش", "چرمی"), "کفش چرمی نمونه", true, "نمایشی", 900_000),
                DemoDigitalItem(listOf("کفش", "معمولی"), "کفش معمولی نمونه", true, "نمایشی", 10_000)
            ),
            offers = listOf(
                DemoOffer("expired", "منقضی", 50, "X", "تمام‌شده", validUntilEpochMs = 500),
                DemoOffer("unknown", "نامعلوم", 20, "Y", "نامعلوم", validUntilEpochMs = null)
            )
        )
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        assertTrue(LocalBusinessSearchOps.searchAndRank(
            listOf(shop), bouali.x, bouali.y,
            "کفش چرمی زیر ۵۰۰ هزار تومان", BusinessSearchFilter(), 14, 1_000
        ).isEmpty())
        assertFalse(shop.hasDiscount(1_000))
        val active = shop.copy(offers = listOf(
            DemoOffer("active", "فعال", 10, "Z", "معتبر", validUntilEpochMs = 2_000)
        ))
        assertTrue(active.hasDiscount(1_999))
        assertFalse(active.hasDiscount(2_000))
        assertFalse(NeighborhoodOffer("bad", "shop", "نامعتبر", 150, 9_999).isActive(1_000))
    }

    @Test fun invalidNeighborhoodIsQuarantinedNotMappedToFirstHamedan() {
        val malayer = AdminBusinessEntry(
            id = "admin-malayer", nameFa = "رکورد ملایر", category = BusinessCategory.FOOD,
            neighborhoodId = "malayer", offerTitleFa = "", discountPercent = 0,
            isVip = false, photoLabelFa = "", approved = true, isTestSample = false
        )
        assertTrue(AdminBusinessOps.isQuarantined(malayer))
        assertEquals(null, AdminBusinessOps.toLocalBusiness(malayer))
        val main = NeighborhoodDataOps.mainBusinesses(listOf(malayer), emptyList())
        assertTrue(main.none { it.id == "admin-malayer" })
        assertTrue(main.none { it.neighborhoodId == "malayer" })
    }

    @Test fun labAndMainNeverMixAndUnknownDistanceRatingStayUnknown() {
        val admin = AdminBusinessOps.seedTestSamples()
        val main = NeighborhoodDataOps.mainBusinesses(admin, emptyList())
        val lab = NeighborhoodDataOps.labBusinesses(admin)
        assertTrue(main.none { it.isDemo })
        assertTrue(lab.all { it.isDemo })
        assertTrue(main.map { it.id }.intersect(lab.map { it.id }.toSet()).isEmpty())
        val bouali = HamedanDemoData.neighborhoodById("bouali")!!
        val real = HamedanSourcedBusinesses.businesses.first()
        val ranked = LocalBusinessSearchOps.searchAndRank(
            listOf(real), bouali.x, bouali.y, "فرش ملی", BusinessSearchFilter(), 14, 1_000
        ).single()
        assertEquals(null, ranked.distanceKm)
        assertEquals("فاصله نامشخص", LocalBusinessSearchOps.formatDistanceLabelFa(real, ranked.distanceKm))
        assertEquals("امتیاز ثبت نشده است", LocalBusinessSearchOps.formatRatingLabelFa(real))
        assertTrue(ranked.rankReasonFa.contains("فاصله نامشخص"))
        // امتیاز نامعلوم نمره متوسط نمی‌گیرد.
        assertEquals(0.0, LocalBusinessSearchOps.scoreOf(real, null, 1_000), 0.0)
    }

    @Test fun cityArtMappingUsesOnlyExplicitCategoryAndWords() {
        val farsh = HamedanSourcedBusinesses.businesses.first { it.nameFa.contains("فرش ملی") }
        assertEquals("city_carpet", farsh.cityArtKey())
        val hospital = HamedanSourcedBusinesses.businesses.first { it.category == BusinessCategory.HEALTH }
        assertEquals("city_medical", hospital.cityArtKey())
        val base = HamedanDemoData.businesses.first()
        assertEquals("city_storefront", base.copy(
            category = BusinessCategory.OTHER, nameFa = "فروشگاه نمونه",
            descriptionFa = "توضیح عمومی", imageLabelFa = null
        ).cityArtKey())
        assertEquals("city_lab", base.copy(
            category = BusinessCategory.HEALTH, nameFa = "آزمایشگاه نمونه",
            descriptionFa = "توضیح", imageLabelFa = null
        ).cityArtKey())
        assertEquals("city_shoes", base.copy(
            category = BusinessCategory.CLOTHING, nameFa = "کفش نمونه",
            descriptionFa = "توضیح", imageLabelFa = null
        ).cityArtKey())
        // صنف نامرتبط تصویر فرش نمی‌گیرد و برچسب تصویر ایموجی ندارد.
        assertTrue(BusinessCategory.entries.none { it.genericImageLabelFa().contains("تصویر عمومی").not() })
    }
}

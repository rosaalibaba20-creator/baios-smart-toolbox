package ir.baios.toolbox.todayoffer

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodTodayOfferTest {

    @Test
    fun exactRoomSeparationIsMaintained() {
        val lifeOffers = NeighborhoodTodayOfferCatalog.offersFor(AppRoom.LIFE)
        val businessOffers = NeighborhoodTodayOfferCatalog.offersFor(AppRoom.BUSINESS)

        assertTrue(lifeOffers.isNotEmpty())
        assertTrue(businessOffers.isNotEmpty())

        assertTrue(lifeOffers.all { it.room == AppRoom.LIFE })
        assertTrue(businessOffers.all { it.room == AppRoom.BUSINESS })

        // هیچ تداخلی در شناسه‌ها بین دو اتاق وجود ندارد
        val lifeIds = lifeOffers.map { it.id }.toSet()
        val bizIds = businessOffers.map { it.id }.toSet()
        assertTrue(lifeIds.intersect(bizIds).isEmpty())
    }

    @Test
    fun allOffersArePurelyDemoAndHaveCompleteFields() {
        assertEquals("نمایشی", NeighborhoodTodayOfferCatalog.DEMO_LABEL)
        assertTrue(NeighborhoodTodayOfferCatalog.DEMO_DISCLAIMER.contains("نمایشی"))
        assertTrue(NeighborhoodTodayOfferCatalog.DEMO_DISCLAIMER.contains("بدون پیام یا پرداخت واقعی"))

        val all = NeighborhoodTodayOfferCatalog.ALL_OFFERS
        assertTrue(all.isNotEmpty())

        all.forEach { offer ->
            assertTrue(offer.isDemo)
            assertTrue(offer.id.isNotBlank())
            assertTrue(offer.title.isNotBlank())
            assertTrue(offer.shopName.isNotBlank())
            assertTrue(offer.category.isNotBlank())
            assertTrue(offer.benefit.isNotBlank())
            assertTrue(offer.condition.isNotBlank())
            assertTrue(offer.emoji.isNotBlank())
            assertTrue(offer.details.isNotBlank())
        }
    }

    @Test
    fun findByIdReturnsCorrectOfferOrNull() {
        val found = NeighborhoodTodayOfferCatalog.findById("life-bread-1")
        assertNotNull(found)
        assertEquals("تخفیف ساعات خلوت سنگک داغ", found?.title)
        assertEquals(AppRoom.LIFE, found?.room)

        val bizFound = NeighborhoodTodayOfferCatalog.findById("biz-bulk-1")
        assertNotNull(bizFound)
        assertEquals("تأمین عمده حبوبات و برنج ایرانی", bizFound?.title)
        assertEquals(AppRoom.BUSINESS, bizFound?.room)

        assertNull(NeighborhoodTodayOfferCatalog.findById("unknown-id-xyz"))
    }

    @Test
    fun filterRespectsRoomIsolationAndMatchesFields() {
        // فیلتر با متن خالی، تمام موارد اتاق را بازمی‌گرداند
        assertEquals(
            NeighborhoodTodayOfferCatalog.LIFE_OFFERS.size,
            NeighborhoodTodayOfferCatalog.filter(AppRoom.LIFE, "").size
        )

        // جستجو بر اساس عنوان در اتاق شخصی
        val bread = NeighborhoodTodayOfferCatalog.filter(AppRoom.LIFE, "سنگک")
        assertEquals(1, bread.size)
        assertEquals("life-bread-1", bread.first().id)

        // جستجوی واژه مربوط به اتاق کسب‌وکار در اتاق شخصی نباید چیزی بیاورد
        val noLeak = NeighborhoodTodayOfferCatalog.filter(AppRoom.LIFE, "پیک موتوری")
        assertTrue(noLeak.isEmpty())

        // جستجو در اتاق کسب‌وکار
        val courier = NeighborhoodTodayOfferCatalog.filter(AppRoom.BUSINESS, "پیک")
        assertEquals(1, courier.size)
        assertEquals("biz-courier-3", courier.first().id)

        // جستجو بر اساس نام مغازه
        val print = NeighborhoodTodayOfferCatalog.filter(AppRoom.BUSINESS, "مهر")
        assertEquals(1, print.size)
        assertEquals("biz-print-2", print.first().id)
    }

    @Test
    fun storeToggleAndSavedLogicWorksLocally() {
        var saved = emptySet<String>()

        assertFalse(NeighborhoodTodayOfferStore.isSaved(saved, "life-bread-1"))

        saved = NeighborhoodTodayOfferStore.toggle(saved, "life-bread-1")
        assertTrue(NeighborhoodTodayOfferStore.isSaved(saved, "life-bread-1"))
        assertEquals(setOf("life-bread-1"), saved)

        // افزودن پیشنهاد دوم
        saved = NeighborhoodTodayOfferStore.toggle(saved, "biz-bulk-1")
        assertTrue(NeighborhoodTodayOfferStore.isSaved(saved, "life-bread-1"))
        assertTrue(NeighborhoodTodayOfferStore.isSaved(saved, "biz-bulk-1"))
        assertEquals(2, saved.size)

        // لغو نشان‌کردن
        saved = NeighborhoodTodayOfferStore.toggle(saved, "life-bread-1")
        assertFalse(NeighborhoodTodayOfferStore.isSaved(saved, "life-bread-1"))
        assertTrue(NeighborhoodTodayOfferStore.isSaved(saved, "biz-bulk-1"))
        assertEquals(setOf("biz-bulk-1"), saved)
    }
}

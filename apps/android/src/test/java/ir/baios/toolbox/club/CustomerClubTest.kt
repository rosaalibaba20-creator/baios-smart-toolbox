package ir.baios.toolbox.club

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerClubTest {
    @Test fun startersAreTaggedDemoAndSeparatedByRoom() {
        val lifeMembers = CustomerClubOps.starterMembers(AppRoom.LIFE)
        val bizMembers = CustomerClubOps.starterMembers(AppRoom.BUSINESS)
        assertTrue(lifeMembers.isNotEmpty() && lifeMembers.all { it.isDemo && it.room == AppRoom.LIFE })
        assertTrue(bizMembers.isNotEmpty() && bizMembers.all { it.isDemo && it.room == AppRoom.BUSINESS })

        val lifeOffers = CustomerClubOps.starterOffers(AppRoom.LIFE)
        val bizOffers = CustomerClubOps.starterOffers(AppRoom.BUSINESS)
        assertTrue(lifeOffers.isNotEmpty() && lifeOffers.all { it.isDemo && it.room == AppRoom.LIFE })
        assertTrue(bizOffers.isNotEmpty() && bizOffers.all { it.isDemo && it.room == AppRoom.BUSINESS })
    }

    @Test fun shopOwnerCrudAndPointsAdjustmentWorkWithValidation() {
        val (afterInvalid, bad) = CustomerClubOps.addMember(emptyList(), AppRoom.BUSINESS, "عضو", "D1", "-5", "")
        assertNull(bad)
        assertTrue(afterInvalid.isEmpty())

        val (afterAdd, created) = CustomerClubOps.addMember(emptyList(), AppRoom.BUSINESS, "عضو نمونه", "DEMO-9", "50", "تست", "m1")
        assertNotNull(created)
        assertEquals("پایه", created!!.tierFa)

        val (afterPlus, plusChanged) = CustomerClubOps.adjustPoints(afterAdd, AppRoom.BUSINESS, "m1", 60)
        assertTrue(plusChanged)
        assertEquals(110, afterPlus.first().points)
        assertEquals("نقره‌ای", afterPlus.first().tierFa)

        val (afterCrossRoom, crossChanged) = CustomerClubOps.removeMember(afterPlus, AppRoom.LIFE, "m1")
        assertFalse(crossChanged)
        assertEquals(1, afterCrossRoom.size)

        val (afterUpdate, updated) = CustomerClubOps.updateMember(afterPlus, AppRoom.BUSINESS, "m1", "عضو ویرایش‌شده", "DEMO-9", "250", "یادداشت")
        assertTrue(updated)
        assertEquals("طلایی", afterUpdate.first().tierFa)

        val (afterDelete, deleted) = CustomerClubOps.removeMember(afterUpdate, AppRoom.BUSINESS, "m1")
        assertTrue(deleted)
        assertTrue(afterDelete.isEmpty())
    }

    @Test fun codecRoundTripIsolatesPersonalAndBusiness() {
        val lifeMembers = CustomerClubOps.starterMembers(AppRoom.LIFE)
        val encodedMembers = CustomerClubOps.encodeMembers(lifeMembers)
        assertEquals(lifeMembers, CustomerClubOps.decodeMembers(encodedMembers, AppRoom.LIFE))
        assertTrue(CustomerClubOps.decodeMembers(encodedMembers, AppRoom.BUSINESS).isEmpty())

        val bizOffers = CustomerClubOps.starterOffers(AppRoom.BUSINESS)
        val encodedOffers = CustomerClubOps.encodeOffers(bizOffers)
        assertEquals(bizOffers, CustomerClubOps.decodeOffers(encodedOffers, AppRoom.BUSINESS))
        assertTrue(CustomerClubOps.decodeOffers(encodedOffers, AppRoom.LIFE).isEmpty())
    }

    @Test fun offerFavoriteAndActiveToggleRespectRoom() {
        val (offers, created) = CustomerClubOps.addOffer(emptyList(), AppRoom.LIFE, "پیشنهاد نمایشی", "شرط", "50", "o1")
        assertNotNull(created)
        val (fav, favChanged) = CustomerClubOps.toggleOfferFavorite(offers, AppRoom.LIFE, "o1")
        assertTrue(favChanged && fav.first().favorite)
        val (wrongRoom, wrongChanged) = CustomerClubOps.toggleOfferActive(fav, AppRoom.BUSINESS, "o1")
        assertFalse(wrongChanged)
        assertTrue(wrongRoom.first().active)
    }
}

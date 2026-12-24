package ir.baios.toolbox.tickets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapacityTicketTest {
    @Test
    fun allDemoOffersHaveCapacityEndTimeAndDemoLabel() {
        assertTrue(CapacityDemoCatalog.offers.isNotEmpty())
        CapacityDemoCatalog.offers.forEach { offer ->
            assertTrue("Offer ${offer.id} must be demo", offer.isDemo)
            assertTrue("Offer ${offer.id} capacity must be > 0", offer.capacity > 0)
            assertTrue("Offer ${offer.id} baseBooked in 0..capacity", offer.baseBooked in 0..offer.capacity)
            assertTrue("Offer ${offer.id} must have end time", offer.endsAt.isNotBlank())
            assertTrue("Offer ${offer.id} end time must say نمایشی", offer.endsAt.contains(TICKET_DEMO_LABEL))
            assertTrue("Offer ${offer.id} holdMinutes must be positive", offer.holdMinutes > 0L)
        }
    }

    @Test
    fun claimGeneratesUniqueShortCodeAndDecrementsRemainingSeats() {
        val offer1 = CapacityDemoCatalog.offers[0]
        val offer2 = CapacityDemoCatalog.offers[1]
        val now = 1_700_000_000_000L

        val initialRemaining = CapacityTicketOps.remainingSeats(offer1, emptyList())
        val (list1, t1) = CapacityTicketOps.claimTicket(offer1, emptyList(), now)
        assertNotNull(t1)
        assertTrue(t1!!.shortCode.matches(Regex("B-\\d{4}")))
        assertEquals(initialRemaining - 1, CapacityTicketOps.remainingSeats(offer1, list1))

        // Duplicate claim on the same offer is blocked.
        val (_, dup) = CapacityTicketOps.claimTicket(offer1, list1, now + 1000L)
        assertNull(dup)

        val (_, t2) = CapacityTicketOps.claimTicket(offer2, list1, now + 2000L)
        assertNotNull(t2)
        assertNotEquals(t1.shortCode, t2!!.shortCode)
    }

    @Test
    fun expiredNoShowTicketsAreReleasedAutomatically() {
        val offer = CapacityDemoCatalog.offers[0]
        val now = 1_700_000_000_000L
        val (tickets, created) = CapacityTicketOps.claimTicket(offer, emptyList(), now)
        assertNotNull(created)

        val beforeExpiry = now + (offer.holdMinutes * 60_000L) - 1000L
        val (stillActive, releasedBefore) = CapacityTicketOps.releaseExpiredTickets(tickets, beforeExpiry)
        assertEquals(1, stillActive.size)
        assertEquals(0, releasedBefore)

        val afterExpiry = now + (offer.holdMinutes * 60_000L)
        val (emptyAfter, releasedAfter) = CapacityTicketOps.releaseExpiredTickets(tickets, afterExpiry)
        assertTrue(emptyAfter.isEmpty())
        assertEquals(1, releasedAfter)
    }

    @Test
    fun waitlistWorksOnlyWhenFullAndCodecsRoundTrip() {
        val openOffer = CapacityDemoCatalog.offers[0]
        val fullOffer = CapacityDemoCatalog.offers.first { CapacityTicketOps.isFull(it, emptyList()) }
        val now = 1_700_000_000_000L

        val (_, cantWaitOpen) = CapacityTicketOps.joinWaitlist(emptyList(), openOffer, emptyList(), now)
        assertNull(cantWaitOpen)

        val (waitlist, entry) = CapacityTicketOps.joinWaitlist(emptyList(), fullOffer, emptyList(), now)
        assertNotNull(entry)
        assertTrue(entry!!.position >= 1)

        val (dupWait, dupEntry) = CapacityTicketOps.joinWaitlist(waitlist, fullOffer, emptyList(), now + 1000L)
        assertNull(dupEntry)
        assertEquals(waitlist, dupWait)

        val encodedWait = CapacityTicketOps.encodeWaitlist(waitlist)
        assertEquals(waitlist, CapacityTicketOps.decodeWaitlist(encodedWait))

        val (afterLeave, left) = CapacityTicketOps.leaveWaitlist(waitlist, fullOffer.id)
        assertTrue(left)
        assertTrue(afterLeave.isEmpty())

        val (tickets, _) = CapacityTicketOps.claimTicket(openOffer, emptyList(), now)
        val encodedTickets = CapacityTicketOps.encodeTickets(tickets)
        assertEquals(tickets, CapacityTicketOps.decodeTickets(encodedTickets))
        assertEquals("00:59", CapacityTicketOps.formatCountdown(59L))
        assertFalse(CapacityTicketOps.releaseTicket(emptyList(), "missing").second)
    }
}

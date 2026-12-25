package ir.baios.toolbox.carpool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodCarpoolTest {
    @Test
    fun allDemoRoutesHaveGeneralLocationsTimeCapacityDemoLabelAndNoPhoneNumbers() {
        val routes = CarpoolDemoCatalog.routes
        assertTrue(routes.size >= 4)
        val phonePattern = Regex("(09|\\+98|۰۹)[0-9۰-۹\\s-]{7,}")

        routes.forEach { route ->
            assertTrue("Route ${route.id} must be demo", route.isDemo)
            assertTrue("Route ${route.id} period valid", route.periodLabel in CarpoolDemoCatalog.periods)
            assertTrue("Route ${route.id} origin must mention نمایشی", route.originGeneral.contains(CARPOOL_DEMO_LABEL))
            assertTrue("Route ${route.id} destination must mention نمایشی", route.destinationGeneral.contains(CARPOOL_DEMO_LABEL))
            assertTrue("Route ${route.id} departureTime must mention نمایشی", route.departureTime.contains(CARPOOL_DEMO_LABEL))
            assertTrue("Route ${route.id} note must mention نمایشی", route.note.contains(CARPOOL_DEMO_LABEL))
            assertTrue("Route ${route.id} totalSeats positive", route.totalSeats > 0)
            val combined = "${route.title} ${route.originGeneral} ${route.destinationGeneral} ${route.note}"
            assertFalse("Route ${route.id} must not contain phone numbers", phonePattern.containsMatchIn(combined))
        }
        val ids = routes.map { it.id }
        assertEquals("Route IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(routes.any { it.isFull })
        assertTrue(routes.any { !it.isFull })
    }

    @Test
    fun filterRoutesByPeriodAndRequestedWorks() {
        val routes = CarpoolDemoCatalog.routes
        assertEquals(routes.size, CarpoolOps.filterRoutes(routes).size)

        val morning = CarpoolOps.filterRoutes(routes, selectedPeriod = "صبح")
        assertTrue(morning.isNotEmpty())
        assertTrue(morning.all { it.periodLabel == "صبح" })

        val requested = CarpoolOps.filterRoutes(
            routes = routes,
            requestedOnly = true,
            requestedIds = setOf("cp-morning-metro", "cp-noon-bazaar")
        )
        assertEquals(setOf("cp-morning-metro", "cp-noon-bazaar"), requested.map { it.id }.toSet())
    }

    @Test
    fun requestAndCancelRespectCapacityAndDuplicates() {
        val (_, unknownReq) = CarpoolOps.requestRide(emptySet(), "unknown-route")
        assertFalse(unknownReq)

        // Full route cannot be requested
        val (_, fullReq) = CarpoolOps.requestRide(emptySet(), "cp-evening-park")
        assertFalse(fullReq)

        val (afterReq, added) = CarpoolOps.requestRide(emptySet(), "cp-morning-metro")
        assertTrue(added)
        assertEquals(setOf("cp-morning-metro"), afterReq)

        val (_, dup) = CarpoolOps.requestRide(afterReq, "cp-morning-metro")
        assertFalse(dup)

        val encoded = CarpoolOps.encodeIds(afterReq)
        assertEquals(afterReq, CarpoolOps.decodeIds(encoded))

        val (afterCancel, removed) = CarpoolOps.cancelRequest(afterReq, "cp-morning-metro")
        assertTrue(removed)
        assertTrue(afterCancel.isEmpty())

        val (_, badCancel) = CarpoolOps.cancelRequest(afterCancel, "cp-morning-metro")
        assertFalse(badCancel)
    }

    @Test
    fun remainingSeatsLabelUpdatesCorrectly() {
        val route = CarpoolDemoCatalog.routeById("cp-morning-uni")!! // 3 total, 2 taken -> 1 available
        assertEquals("۱ صندلی خالی از ۳ نفر (نمایشی)", CarpoolOps.remainingSeatsLabel(route, isRequested = false))
        assertEquals("تکمیل ظرفیت از ۳ نفر (نمایشی)", CarpoolOps.remainingSeatsLabel(route, isRequested = true))
    }
}

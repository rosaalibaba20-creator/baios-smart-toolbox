package ir.baios.toolbox.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborServiceTest {
    @Test
    fun allDemoServicesCoverRequiredCategoriesWithClearConditionsAndDemoLabel() {
        val services = NeighborServiceDemoCatalog.services
        assertTrue(services.size >= 4)
        val categories = services.map { it.category }.toSet()
        assertTrue(categories.containsAll(setOf("تعمیر", "نظافت", "تدریس", "جابه‌جایی")))

        services.forEach { item ->
            assertTrue("Service ${item.id} must be demo", item.isDemo)
            assertTrue("Service ${item.id} priceLabel must mention نمایشی", item.priceLabel.contains(SERVICE_DEMO_LABEL))
            assertTrue("Service ${item.id} providerLabel must mention نمایشی", item.providerLabel.contains(SERVICE_DEMO_LABEL))
            assertTrue("Service ${item.id} conditions must mention نمایشی", item.conditions.contains(SERVICE_DEMO_LABEL))
        }
        val ids = services.map { it.id }
        assertEquals("Service IDs must be unique", ids.size, ids.toSet().size)
    }

    @Test
    fun filterServicesByCategoryAndFavoritesWorks() {
        val all = NeighborServiceDemoCatalog.services
        assertEquals(all.size, NeighborServiceOps.filterServices(all).size)

        val repairs = NeighborServiceOps.filterServices(all, selectedCategory = "تعمیر")
        assertTrue(repairs.isNotEmpty())
        assertTrue(repairs.all { it.category == "تعمیر" })

        val favs = NeighborServiceOps.filterServices(
            services = all,
            favoritesOnly = true,
            favoriteIds = setOf("srv-cleaning-flat", "srv-tutoring-math")
        )
        assertEquals(setOf("srv-cleaning-flat", "srv-tutoring-math"), favs.map { it.id }.toSet())
    }

    @Test
    fun requestAndCancelServiceValidateIdsAndPreventDuplicates() {
        val (_, unknownReq) = NeighborServiceOps.requestService(emptySet(), "unknown-service")
        assertFalse(unknownReq)

        val (requested, added) = NeighborServiceOps.requestService(emptySet(), "srv-repair-home")
        assertTrue(added)
        assertEquals(setOf("srv-repair-home"), requested)

        val (_, dup) = NeighborServiceOps.requestService(requested, "srv-repair-home")
        assertFalse(dup)

        val (afterCancel, removed) = NeighborServiceOps.cancelRequest(requested, "srv-repair-home")
        assertTrue(removed)
        assertTrue(afterCancel.isEmpty())

        val (_, badCancel) = NeighborServiceOps.cancelRequest(afterCancel, "srv-repair-home")
        assertFalse(badCancel)
    }

    @Test
    fun favoriteAddRemoveAndCodecWorkCleanly() {
        val (_, unknownFav) = NeighborServiceOps.addFavorite(emptySet(), "unknown-service")
        assertFalse(unknownFav)

        val (favs, added) = NeighborServiceOps.addFavorite(emptySet(), "srv-moving-boxes")
        assertTrue(added)

        val (_, dup) = NeighborServiceOps.addFavorite(favs, "srv-moving-boxes")
        assertFalse(dup)

        val encoded = NeighborServiceOps.encodeIds(favs)
        assertEquals(favs, NeighborServiceOps.decodeIds(encoded))

        val (afterRemove, removed) = NeighborServiceOps.removeFavorite(favs, "srv-moving-boxes")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())
    }
}

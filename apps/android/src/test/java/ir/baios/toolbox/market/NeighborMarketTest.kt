package ir.baios.toolbox.market

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborMarketTest {
    @Test
    fun allSeedListingsHaveCategoryDemoPriceConditionsAndDemoLabel() {
        val seeds = NeighborMarketDemoCatalog.seedListings
        assertTrue(seeds.size >= 4)
        seeds.forEach { item ->
            assertTrue("Listing ${item.id} must be demo", item.isDemo)
            assertTrue("Listing ${item.id} category valid", item.category in NeighborMarketDemoCatalog.categories)
            assertTrue("Listing ${item.id} priceLabel must mention نمایشی", item.priceLabel.contains(MARKET_DEMO_LABEL))
            assertTrue("Listing ${item.id} sellerLabel must mention نمایشی", item.sellerLabel.contains(MARKET_DEMO_LABEL))
            assertTrue("Listing ${item.id} conditions must mention نمایشی", item.conditions.contains(MARKET_DEMO_LABEL))
        }
        val ids = seeds.map { it.id }
        assertEquals("Listing IDs must be unique", ids.size, ids.toSet().size)
    }

    @Test
    fun formatDemoPriceHandlesPersianDigitsZeroAndBlank() {
        assertEquals("رایگان / توافقی (نمایشی)", NeighborMarketOps.formatDemoPrice(""))
        assertEquals("رایگان (نمایشی)", NeighborMarketOps.formatDemoPrice("0"))
        assertEquals("۲۵۰٬۰۰۰ تومان (نمایشی)", NeighborMarketOps.formatDemoPrice("۲۵۰۰۰۰"))
        assertEquals("۱٬۲۰۰٬۰۰۰ تومان (نمایشی)", NeighborMarketOps.formatDemoPrice("1,200,000"))
    }

    @Test
    fun filterListingsByCategoryAndFavoritesWorks() {
        val seeds = NeighborMarketDemoCatalog.seedListings
        assertEquals(seeds.size, NeighborMarketOps.filterListings(seeds).size)

        val books = NeighborMarketOps.filterListings(seeds, selectedCategory = "کتاب و لوازم")
        assertTrue(books.isNotEmpty())
        assertTrue(books.all { it.category == "کتاب و لوازم" })

        val favs = NeighborMarketOps.filterListings(
            listings = seeds,
            favoritesOnly = true,
            favoriteIds = setOf("mkt-books-set", "mkt-ceramic-mug")
        )
        assertEquals(setOf("mkt-books-set", "mkt-ceramic-mug"), favs.map { it.id }.toSet())
    }

    @Test
    fun createLocalListingValidatesInputAndMarksDemo() {
        val (_, blankTitle) = NeighborMarketOps.createLocalListing(
            emptyList(),
            "   ",
            "کتاب و لوازم",
            "100000",
            "سالم",
            200
        )
        assertNull(blankTitle)

        val (_, invalidCat) = NeighborMarketOps.createLocalListing(
            emptyList(),
            "چراغ مطالعه",
            "دسته نامعتبر",
            "100000",
            "سالم",
            200
        )
        assertNull(invalidCat)

        val (updated, created) = NeighborMarketOps.createLocalListing(
            emptyList(),
            "چراغ مطالعه رومیزی",
            "خانه و آشپزخانه",
            "۳۰۰۰۰۰",
            "سالم و تمیز",
            200
        )
        assertNotNull(created)
        assertEquals(1, updated.size)
        assertTrue(created!!.isDemo)
        assertTrue(created.isUserCreated)
        assertEquals("۳۰۰٬۰۰۰ تومان (نمایشی)", created.priceLabel)
        assertTrue(created.conditions.contains(MARKET_DEMO_LABEL))
    }

    @Test
    fun favoritesAndCodecPreserveSpecialCharacters() {
        val validIds = NeighborMarketDemoCatalog.seedListings.map { it.id }.toSet()
        val (_, badAdd) = NeighborMarketOps.addFavorite(emptySet(), validIds, "unknown-id")
        assertFalse(badAdd)

        val (favs, added) = NeighborMarketOps.addFavorite(emptySet(), validIds, "mkt-books-set")
        assertTrue(added)
        val (_, dup) = NeighborMarketOps.addFavorite(favs, validIds, "mkt-books-set")
        assertFalse(dup)

        val encodedIds = NeighborMarketOps.encodeIds(favs)
        assertEquals(favs, NeighborMarketOps.decodeIds(encodedIds))

        val (afterRemove, removed) = NeighborMarketOps.removeFavorite(favs, "mkt-books-set")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())

        val (_, special) = NeighborMarketOps.createLocalListing(
            emptyList(),
            "گلدان | ویژه",
            "هدیه دست‌ساز",
            "95000",
            "سالم \\ نمایشی",
            205
        )
        assertNotNull(special)
        val decoded = NeighborMarketOps.decodeListings(
            NeighborMarketOps.encodeListings(listOf(special!!))
        )
        assertEquals(1, decoded.size)
        assertEquals(special.title, decoded[0].title)
        assertEquals(special.conditions, decoded[0].conditions)
        assertEquals(special.priceLabel, decoded[0].priceLabel)
    }
}

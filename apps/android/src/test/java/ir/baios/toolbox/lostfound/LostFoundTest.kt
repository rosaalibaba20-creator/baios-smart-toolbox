package ir.baios.toolbox.lostfound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LostFoundTest {
    @Test
    fun allSeedItemsHaveDemoLabelGeneralAreaTimeAndNoPhoneNumbers() {
        val seeds = LostFoundDemoCatalog.seedItems
        assertTrue(seeds.size >= 4)
        val phonePattern = Regex("(09|\\+98|۰۹)[0-9۰-۹\\s-]{7,}")

        seeds.forEach { item ->
            assertTrue("Item ${item.id} must be demo", item.isDemo)
            assertTrue("Item ${item.id} category valid", item.category in LostFoundDemoCatalog.categories)
            assertTrue("Item ${item.id} generalArea must mention نمایشی", item.generalArea.contains(LOST_FOUND_DEMO_LABEL))
            assertTrue("Item ${item.id} timeLabel must mention نمایشی", item.timeLabel.contains(LOST_FOUND_DEMO_LABEL))
            assertTrue("Item ${item.id} note must mention نمایشی", item.note.contains(LOST_FOUND_DEMO_LABEL))
            val combined = "${item.title} ${item.generalArea} ${item.timeLabel} ${item.note}"
            assertFalse("Item ${item.id} must not contain phone numbers", phonePattern.containsMatchIn(combined))
        }
        val ids = seeds.map { it.id }
        assertEquals("Item IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(seeds.any { it.type == LostFoundType.LOST })
        assertTrue(seeds.any { it.type == LostFoundType.FOUND })
    }

    @Test
    fun filterItemsByTypeCategoryAndFavoritesWorks() {
        val seeds = LostFoundDemoCatalog.seedItems
        assertEquals(seeds.size, LostFoundOps.filterItems(seeds).size)

        val lostOnly = LostFoundOps.filterItems(seeds, selectedType = LostFoundType.LOST)
        assertTrue(lostOnly.isNotEmpty())
        assertTrue(lostOnly.all { it.type == LostFoundType.LOST })

        val foundKeys = LostFoundOps.filterItems(
            items = seeds,
            selectedType = LostFoundType.FOUND,
            selectedCategory = "کلید و کیف"
        )
        assertTrue(foundKeys.isNotEmpty())
        assertTrue(foundKeys.all { it.type == LostFoundType.FOUND && it.category == "کلید و کیف" })

        val favs = LostFoundOps.filterItems(
            items = seeds,
            favoritesOnly = true,
            favoriteIds = setOf("lf-keys-park", "lf-cat-alley")
        )
        assertEquals(setOf("lf-keys-park", "lf-cat-alley"), favs.map { it.id }.toSet())
    }

    @Test
    fun createLocalItemValidatesFieldsAndAddsDemoLabels() {
        val (_, blankTitle) = LostFoundOps.createLocalItem(
            emptyList(),
            LostFoundType.LOST,
            " ",
            "کلید و کیف",
            "بوستان نمونه",
            "۵ دی",
            300
        )
        assertNull(blankTitle)

        val (_, blankArea) = LostFoundOps.createLocalItem(
            emptyList(),
            LostFoundType.LOST,
            "چتر مشکی",
            "کلید و کیف",
            "  ",
            "۵ دی",
            300
        )
        assertNull(blankArea)

        val (_, badCategory) = LostFoundOps.createLocalItem(
            emptyList(),
            LostFoundType.FOUND,
            "چتر مشکی",
            "دسته نامعتبر",
            "میدان نمونه",
            "۵ دی",
            300
        )
        assertNull(badCategory)

        val (updated, created) = LostFoundOps.createLocalItem(
            emptyList(),
            LostFoundType.FOUND,
            "چتر مشکی ساده",
            "کلید و کیف",
            "اطراف میدان نمونه",
            "5 دی 1405",
            300
        )
        assertNotNull(created)
        assertEquals(1, updated.size)
        assertTrue(created!!.isDemo)
        assertTrue(created.isUserCreated)
        assertTrue(created.generalArea.contains(LOST_FOUND_DEMO_LABEL))
        assertEquals("۵ دی ۱۴۰۵ (نمایشی)", created.timeLabel)
    }

    @Test
    fun favoritesAndCodecPreserveSpecialCharacters() {
        val validIds = LostFoundDemoCatalog.seedItems.map { it.id }.toSet()
        val (_, badFav) = LostFoundOps.addFavorite(emptySet(), validIds, "unknown-id")
        assertFalse(badFav)

        val (favs, added) = LostFoundOps.addFavorite(emptySet(), validIds, "lf-keys-park")
        assertTrue(added)
        val (_, dup) = LostFoundOps.addFavorite(favs, validIds, "lf-keys-park")
        assertFalse(dup)

        val encodedIds = LostFoundOps.encodeIds(favs)
        assertEquals(favs, LostFoundOps.decodeIds(encodedIds))

        val (afterRemove, removed) = LostFoundOps.removeFavorite(favs, "lf-keys-park")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())

        val (_, special) = LostFoundOps.createLocalItem(
            emptyList(),
            LostFoundType.LOST,
            "کیف | کوچک",
            "کلید و کیف",
            "بوستان \\ شرقی",
            "۵ دی عصر",
            305
        )
        assertNotNull(special)
        val decoded = LostFoundOps.decodeItems(
            LostFoundOps.encodeItems(listOf(special!!))
        )
        assertEquals(1, decoded.size)
        assertEquals(special.type, decoded[0].type)
        assertEquals(special.title, decoded[0].title)
        assertEquals(special.generalArea, decoded[0].generalArea)
        assertEquals(special.timeLabel, decoded[0].timeLabel)
    }
}

package ir.baios.toolbox.favorites

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesModelTest {
    private val valid = (1..20).map { "item-$it" }.toSet()

    @Test fun sanitizeDropsUnknownDuplicatesAndCaps() {
        val ids = listOf("item-1", "unknown", "item-1") + (2..20).map { "item-$it" }
        val clean = FavoritesModel.sanitize(ids, valid)
        assertEquals(FavoritesModel.MAX_PINNED, clean.size)
        assertEquals("item-1", clean.first())
    }

    @Test fun togglePinsAndUnpins() {
        val pinned = FavoritesModel.toggle(emptyList(), "item-3", valid)
        assertEquals(listOf("item-3"), pinned)
        assertEquals(emptyList<String>(), FavoritesModel.toggle(pinned, "item-3", valid))
    }
}

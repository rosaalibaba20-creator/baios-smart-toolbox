package ir.baios.toolbox.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolCatalogTest {
    private val a = CatalogDescriptor("a", "مبدل طول", "اندازه‌گیری", listOf("متر"))
    private val b = CatalogDescriptor("b", "ماشین حساب", "محاسبه")
    private val tools = listOf(a, b)

    @Test fun searchMatchesKeywordsAndPersianVariants() {
        assertEquals(listOf(a), findTools(tools, CatalogPage.ALL, "متر", emptySet(), emptyList()))
        assertEquals(listOf(a), findTools(tools, CatalogPage.ALL, "اندازهگيري", emptySet(), emptyList()))
        assertEquals(listOf(b), findTools(tools, CatalogPage.ALL, "ماشين", emptySet(), emptyList()))
    }

    @Test fun favoritesAndRecentAreRealFilters() {
        assertEquals(listOf(b), findTools(tools, CatalogPage.FAVORITES, "", setOf("b"), emptyList()))
        assertEquals(listOf(b, a), findTools(tools, CatalogPage.RECENT, "", emptySet(), listOf("b", "missing", "a", "b")))
        assertEquals(emptyList<CatalogDescriptor>(), findTools(tools, CatalogPage.FAVORITES, "متر", setOf("b"), emptyList()))
    }
}

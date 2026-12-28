package ir.baios.toolbox.baiospage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BaiosCatalogTest {
    @Test fun everyMissingCategoryFromAuditIsKeptOnBaiosPage() {
        val titles = baiosCatalog().flatMap { it.items }.joinToString(" ") { it.title }
        listOf(
            "درخت زندگی", "باغ روابط", "امروزم را بچین", "صندوق مالی", "حالت مغازه",
            "رسید واریز", "مشتری برگشتی", "نگهبان مهلت", "چک‌لیست نمونه",
            "گزارش صبحگاهی", "زیرگروه", "موضوع‌ها", "عمق واقعی ماژول‌ها",
            "تماس و پیام", "کتاب و امانت", "ابزار امانت", "باشگاه مشتریان", "آشپزخانه همسایه", "نگهداری کودک و سالمند محله", "جلسه و دورهمی محله", "خرید روزانه محله", "امنیت و هشدار محله", "حیوان خانگی محله"
        ).forEach { assertTrue("missing: $it", it in titles) }
    }

    @Test fun idsUniqueAndBuiltItemsHaveRoute() {
        val items = baiosCatalog().flatMap { it.items }
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertTrue(items.all { it.routeFa.isNotBlank() })
        assertTrue(items.filter { it.status == BaiosStatus.BUILT }.all { it.action != null })
        val finance = items.first { it.id == "finance" }
        assertEquals(BaiosStatus.BUILT, finance.status)
        assertEquals("finance", finance.action)
        val shopMode = items.first { it.id == "shop-mode" }
        assertEquals(BaiosStatus.BUILT, shopMode.status)
        assertEquals("shop_mode", shopMode.action)
        val deposit = items.first { it.id == "deposit" }
        assertEquals(BaiosStatus.BUILT, deposit.status)
        assertEquals("deposit", deposit.action)
        val tree = items.first { it.id == "tree" }
        assertEquals(BaiosStatus.BUILT, tree.status)
        assertEquals("tree", tree.action)
        val garden = items.first { it.id == "garden" }
        assertEquals(BaiosStatus.BUILT, garden.status)
        assertEquals("garden", garden.action)
    }
}

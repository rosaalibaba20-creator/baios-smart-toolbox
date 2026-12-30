package ir.baios.toolbox.quicksearch

import ir.baios.toolbox.baiospage.BaiosCategory
import ir.baios.toolbox.baiospage.BaiosItem
import ir.baios.toolbox.baiospage.BaiosStatus
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.catalog.CatalogDescriptor
import ir.baios.toolbox.ui.toolboxCatalogDescriptors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeQuickSearchModelTest {

    private val sampleTools = listOf(
        CatalogDescriptor("flashlight", "چراغ‌قوه هوشمند", "روشن کردن فلش گوشی", listOf("نور", "فلش")),
        CatalogDescriptor("qrcode", "بارکدخوان و ساخت QR", "اسکن و ایجاد انواع بارکد", listOf("اسکنر", "کیوار")),
        CatalogDescriptor("unit-converter", "مبدل واحدها", "تبدیل طول، وزن و دما", listOf("تبدیل", "اندازه‌گیری"))
    )

    private val sampleCategories = listOf(
        BaiosCategory(
            title = "محله و همسایگی",
            items = listOf(
                BaiosItem("neighborhood-main", "محله من", BaiosStatus.BUILT, "محله", "neighborhood"),
                BaiosItem("group-buy", "خرید گروهی محلی", BaiosStatus.BUILT, "خرید", "groupbuy")
            )
        ),
        BaiosCategory(
            title = "مدیریت و تنظیمات",
            items = listOf(
                BaiosItem("wallet-card", "کیف پول", BaiosStatus.BUILT, "مالی", "wallet"),
                BaiosItem("settings-page", "تنظیمات برنامه", BaiosStatus.BUILT, "تنظیمات", "settings")
            )
        )
    )

    @Test
    fun normalizeHandlesPersianArabicAndDigits() {
        assertEquals("سلام روزگار", HomeQuickSearchEngine.normalize("سلام   روزگار"))
        assertEquals("علی کیوان", HomeQuickSearchEngine.normalize("علي كيوان"))
        assertEquals("نیم فاصله", HomeQuickSearchEngine.normalize("نیم\u200Cفاصله"))
        assertEquals("1234567890", HomeQuickSearchEngine.normalize("۱۲۳۴۵۶۷۸۹۰"))
        assertEquals("1234567890", HomeQuickSearchEngine.normalize("١٢٣٤٥٦٧٨٩٠"))
    }

    @Test
    fun matchesReturnsTrueForEmptyAndMatchesSubstring() {
        assertTrue(HomeQuickSearchEngine.matches("", "هر چیزی"))
        assertTrue(HomeQuickSearchEngine.matches("چراغ", "چراغ‌قوه هوشمند"))
        assertTrue(HomeQuickSearchEngine.matches("كيوان", "علی کیوان"))
        assertFalse(HomeQuickSearchEngine.matches("ناموجود", "چراغ‌قوه"))
    }

    @Test
    fun emojiForActionReturnsValidEmoji() {
        assertEquals("👛", HomeQuickSearchEngine.emojiForAction("wallet"))
        assertEquals("🏘️", HomeQuickSearchEngine.emojiForAction("neighborhood"))
        assertEquals("☕", HomeQuickSearchEngine.emojiForAction("cafe"))
        assertEquals("⚙️", HomeQuickSearchEngine.emojiForAction("settings"))
        assertEquals("✦", HomeQuickSearchEngine.emojiForAction("unknown_action_xyz"))
    }

    @Test
    fun isSectionIdentifiesSectionsCorrectly() {
        assertTrue(HomeQuickSearchEngine.isSection("محله و همسایگی", "neighborhood"))
        assertTrue(HomeQuickSearchEngine.isSection("تنظیمات کلی", "settings"))
        assertTrue(HomeQuickSearchEngine.isSection("بخش‌های عمومی", "modules"))
        assertFalse(HomeQuickSearchEngine.isSection("خدمات مالی", "plan_day"))
    }

    @Test
    fun searchReturnsEmptyForBlankQuery() {
        val resultsBlank = HomeQuickSearchEngine.search("   ", sampleTools, sampleCategories)
        assertTrue(resultsBlank.isEmpty())

        val resultsEmpty = HomeQuickSearchEngine.search("", sampleTools, sampleCategories)
        assertTrue(resultsEmpty.isEmpty())
    }

    @Test
    fun searchFindsToolsByTitleKeywordAndId() {
        val byTitle = HomeQuickSearchEngine.search("چراغ", sampleTools, sampleCategories)
        assertEquals(1, byTitle.size)
        val toolRes = byTitle.first()
        assertEquals("tool:flashlight", toolRes.id)
        assertEquals("چراغ‌قوه هوشمند", toolRes.title)
        assertEquals(QuickSearchTargetType.TOOL, toolRes.type)
        assertEquals("flashlight", toolRes.actionOrToolId)

        val byKeyword = HomeQuickSearchEngine.search("اسکنر", sampleTools, sampleCategories)
        assertEquals(1, byKeyword.size)
        assertEquals("tool:qrcode", byKeyword.first().id)

        val byId = HomeQuickSearchEngine.search("unit-converter", sampleTools, sampleCategories)
        assertEquals(1, byId.size)
        assertEquals("tool:unit-converter", byId.first().id)
    }

    @Test
    fun searchFindsCapabilitiesAndSections() {
        val secResults = HomeQuickSearchEngine.search("محله", sampleTools, sampleCategories)
        assertTrue(secResults.isNotEmpty())
        val neighborhoodItem = secResults.firstOrNull { it.id == "baios:neighborhood-main" }
        assertNotNull(neighborhoodItem)
        assertEquals(QuickSearchTargetType.SECTION, neighborhoodItem?.type)
        assertEquals("neighborhood", neighborhoodItem?.actionOrToolId)

        val capResults = HomeQuickSearchEngine.search("کیف پول", sampleTools, sampleCategories)
        assertEquals(1, capResults.size)
        val walletItem = capResults.first()
        assertEquals(QuickSearchTargetType.CAPABILITY, walletItem.type)
        assertEquals("wallet", walletItem.actionOrToolId)
    }

    @Test
    fun searchRanksExactAndPrefixMatchesFirst() {
        val results = HomeQuickSearchEngine.search("کیف", sampleTools, sampleCategories)
        assertTrue(results.isNotEmpty())
        assertEquals("کیف پول", results.first().title)
    }

    @Test
    fun searchRespectsMaxResults() {
        val allTools = (1..20).map { i ->
            CatalogDescriptor("tool-$i", "ابزار تستی $i", "توضیح $i", listOf("تست"))
        }
        val results = HomeQuickSearchEngine.search("ابزار", allTools, emptyList(), maxResults = 5)
        assertEquals(5, results.size)
    }

    @Test
    fun searchWorksWithRealAppCatalogs() {
        val realTools = toolboxCatalogDescriptors()
        val realBaios = baiosCatalog()

        // ابزارهای شناخته‌شده
        val toolResults = HomeQuickSearchEngine.search("طول", realTools, realBaios)
        assertTrue("باید ابزار مبدل طول پیدا شود", toolResults.any { it.type == QuickSearchTargetType.TOOL })

        // قابلیت‌های شناخته‌شده بایوس
        val baiosResults = HomeQuickSearchEngine.search("کافه", realTools, realBaios)
        assertTrue("باید قابلیت منوی کافه پیدا شود", baiosResults.any { it.actionOrToolId == "cafe" })

        // بخش‌های شناخته‌شده
        val secResults = HomeQuickSearchEngine.search("تنظیمات", realTools, realBaios)
        assertTrue("باید بخش تنظیمات پیدا شود", secResults.any { it.actionOrToolId == "settings" })
    }
}

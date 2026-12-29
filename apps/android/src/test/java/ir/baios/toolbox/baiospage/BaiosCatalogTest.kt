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
        val deadline = items.first { it.id == "deadline" }
        assertEquals(BaiosStatus.BUILT, deadline.status)
        assertEquals("deadline", deadline.action)
        val clubBridge = items.first { it.id == "checklist-club" }
        assertEquals(BaiosStatus.BUILT, clubBridge.status)
        assertEquals("checklist_club", clubBridge.action)
        val morning = items.first { it.id == "morning" }
        assertEquals(BaiosStatus.BUILT, morning.status)
        assertEquals("morning", morning.action)
        val inbox = items.first { it.id == "inbox" }
        assertEquals(BaiosStatus.BUILT, inbox.status)
        assertEquals("inbox", inbox.action)
        val orbit = items.first { it.id == "orbit" }
        assertTrue(orbit.title.contains("دنیای زندگی من"))
        assertEquals(BaiosStatus.BUILT, orbit.status)
        assertEquals("orbit", orbit.action)
        val subcategories = items.first { it.id == "subcategories" }
        assertEquals(BaiosStatus.BUILT, subcategories.status)
        assertEquals("orbit", subcategories.action)
        val modules = items.first { it.id == "modules" }
        assertEquals("ماژول‌ها و انتخاب بخش‌ها", modules.title)
        assertEquals(BaiosStatus.BUILT, modules.status)
        assertEquals("modules", modules.action)
        val topics = items.first { it.id == "topics" }
        assertEquals(BaiosStatus.BUILT, topics.status)
        assertEquals("topics", topics.action)
        val moduleDepth = items.first { it.id == "module-depth" }
        assertEquals(BaiosStatus.BUILT, moduleDepth.status)
        assertEquals("modules", moduleDepth.action)
        val voiceHome = items.first { it.id == "voice-home" }
        assertEquals(BaiosStatus.PARTIAL, voiceHome.status)
        assertEquals("smart_home_demo", voiceHome.action)
        val voiceGuide = items.first { it.id == "voice-guide" }
        assertEquals("راهنما و فهرست فرمان‌های صوتی", voiceGuide.title)
        assertEquals(BaiosStatus.BUILT, voiceGuide.status)
        assertEquals("voice_guide", voiceGuide.action)
        val voiceLocal = items.first { it.id == "voice-local" }
        assertEquals(BaiosStatus.BUILT, voiceLocal.status)
        assertEquals("voice", voiceLocal.action)
        val voiceMore = items.first { it.id == "voice-more" }
        assertEquals("آخرین تماس‌گیرنده", voiceMore.title)
        assertEquals(BaiosStatus.SOON, voiceMore.status)
        val club = items.first { it.id == "club" }
        assertEquals(BaiosStatus.BUILT, club.status)
        assertEquals("club", club.action)
        val settings = items.first { it.id == "settings" }
        assertEquals(BaiosStatus.BUILT, settings.status)
        assertEquals("settings", settings.action)
        val profile = items.first { it.id == "profile" }
        assertEquals(BaiosStatus.PARTIAL, profile.status)
        assertEquals("profile", profile.action)
        val notifications = items.first { it.id == "notifications" }
        assertEquals(BaiosStatus.BUILT, notifications.status)
        assertEquals("notifications", notifications.action)
        val backup = items.first { it.id == "backup" }
        assertEquals("پشتیبان‌گیری و بازیابی", backup.title)
        assertEquals(BaiosStatus.BUILT, backup.status)
        assertEquals("backup", backup.action)
        val globalSearch = items.first { it.id == "global-search" }
        assertEquals("جستجوی سراسری برنامه", globalSearch.title)
        assertEquals(BaiosStatus.BUILT, globalSearch.status)
        assertEquals("global_search", globalSearch.action)
        val simpleMode = items.first { it.id == "simple-mode" }
        assertEquals("حالت ساده و کم‌حواس‌پرتی", simpleMode.title)
        assertEquals(BaiosStatus.BUILT, simpleMode.status)
        assertEquals("simple_mode", simpleMode.action)
        val feedback = items.first { it.id == "feedback" }
        assertEquals("بازخورد و گزارش اشکال", feedback.title)
        assertEquals(BaiosStatus.BUILT, feedback.status)
        assertEquals("feedback", feedback.action)
        val about = items.first { it.id == "about" }
        assertEquals("درباره برنامه و نسخه", about.title)
        assertEquals(BaiosStatus.BUILT, about.status)
        assertEquals("about", about.action)
        val flowers = items.first { it.id == "neighborhood-next" }
        assertEquals("باغ و گل محله", flowers.title)
        assertEquals(BaiosStatus.BUILT, flowers.status)
        assertEquals("flowers", flowers.action)
        val cafe = items.first { it.id == "cafe" }
        assertEquals("منوی سه‌بعدی کافه", cafe.title)
        assertEquals(BaiosStatus.BUILT, cafe.status)
        assertEquals("cafe", cafe.action)
        val wallet = items.first { it.id == "wallet" }
        assertEquals("کیف پول و عضویت", wallet.title)
        assertEquals(BaiosStatus.BUILT, wallet.status)
        assertEquals("wallet", wallet.action)
        val returning = items.first { it.id == "returning" }
        assertEquals("پیگیری مشتری برگشتی", returning.title)
        assertEquals(BaiosStatus.BUILT, returning.status)
        assertEquals("returning", returning.action)
        val neighborhood = items.first { it.id == "neighborhood" }
        assertEquals("محله من", neighborhood.title)
        assertEquals(BaiosStatus.BUILT, neighborhood.status)
        val businessSearch = items.first { it.id == "business-search" }
        assertEquals("جست‌وجوی کسب‌وکار محلی", businessSearch.title)
        assertEquals(BaiosStatus.BUILT, businessSearch.status)
        assertEquals("business_search", businessSearch.action)
        assertEquals("neighborhood", neighborhood.action)
        val groupbuy = items.first { it.id == "groupbuy" }
        assertEquals("خرید گروهی و اعلام نیاز", groupbuy.title)
        assertEquals(BaiosStatus.BUILT, groupbuy.status)
        assertEquals("groupbuy", groupbuy.action)
        val reviews = items.first { it.id == "reviews" }
        assertEquals("امتیاز و نظر مغازه", reviews.title)
        assertEquals(BaiosStatus.BUILT, reviews.status)
        assertEquals("reviews", reviews.action)
        val favorites = items.first { it.id == "favorites" }
        assertEquals("علاقه‌مندی‌ها و دسترسی سریع", favorites.title)
        assertEquals(BaiosStatus.BUILT, favorites.status)
        assertEquals("favorites", favorites.action)
        val nightly = items.first { it.id == "nightly" }
        assertEquals("گزارش شبانه", nightly.title)
        assertEquals(BaiosStatus.BUILT, nightly.status)
        assertEquals("nightly", nightly.action)
        val storefront = items.first { it.id == "smart-storefront" }
        assertEquals("ویترین‌ساز هوشمند", storefront.title)
        assertEquals(BaiosStatus.PARTIAL, storefront.status)
        assertEquals("smart_storefront", storefront.action)
    }

    @Test fun audit20261229ItemsAreKeptWithActions() {
        val items = baiosCatalog().flatMap { it.items }.associateBy { it.id }
        listOf(
            "jalali-calendar", "smart-reminder", "my-week", "onboarding",
            "order-queue", "partner-shops", "capacity-ticket", "open-slots",
            "shop-visibility", "admin-business", "shopping-goal", "trust-receipts",
            "neighbor-baskets", "carpool", "classes", "discover-shop", "lost-found",
            "neighbor-market", "neighbor-service", "sports", "neighborhood-calendar",
            "needs", "neighborhood-map", "trust-ledger"
        ).forEach { id ->
            val item = items[id]
            assertTrue("missing: $id", item != null)
            assertTrue("no action: $id", item!!.action != null)
            assertTrue("unmapped action: $id", baiosActionClass(item.action!!) != null)
        }
        assertEquals(BaiosStatus.PARTIAL, items.getValue("jalali-calendar").status)
    }
}

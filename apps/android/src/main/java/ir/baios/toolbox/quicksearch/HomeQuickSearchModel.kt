package ir.baios.toolbox.quicksearch

import ir.baios.toolbox.baiospage.BaiosCategory
import ir.baios.toolbox.catalog.CatalogDescriptor

/** نوع هدف در جست‌وجوی سریع صفحه خانه */
enum class QuickSearchTargetType(val labelFa: String) {
    TOOL("ابزار"),
    CAPABILITY("قابلیت"),
    SECTION("بخش")
}

/** داده نتیجه جست‌وجوی سریع محلی */
data class QuickSearchResult(
    val id: String,
    val title: String,
    val description: String,
    val type: QuickSearchTargetType,
    val actionOrToolId: String,
    val emoji: String = ""
)

/**
 * موتور جست‌وجوی سریع روی صفحه خانه (کاملاً محلی روی همان گوشی).
 * نام قابلیت‌ها، ابزارها و بخش‌ها را بدون اتصال بیرونی یا داده واقعی جست‌وجو می‌کند.
 */
object HomeQuickSearchEngine {
    const val MAX_RESULTS = 8

    /**
     * نرمال‌سازی نویسه‌های فارسی/عربی، حذف نیم‌فاصله، تبدیل ارقام به لاتین برای تطابق دقیق.
     */
    fun normalize(raw: String): String = raw
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200C', ' ')
        .map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }
        .joinToString("")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()

    fun matches(needle: String, vararg fields: String): Boolean {
        val normNeedle = normalize(needle)
        if (normNeedle.isEmpty()) return true
        return fields.any { normalize(it).contains(normNeedle) }
    }

    /**
     * آیکون یا ایموجی مناسب هر کنش برای یکدستی گرافیکی و بصری.
     */
    fun emojiForAction(action: String): String = when (action) {
        "plan_day" -> "🌅"
        "wallet" -> "👛"
        "neighborhood" -> "🏘️"
        "second_memory" -> "🧠"
        "finance" -> "💰"
        "smart_reminder" -> "⏰"
        "jalali_calendar" -> "📅"
        "voice" -> "🎙"
        "cafe" -> "☕"
        "modules" -> "🧩"
        "simple_mode" -> "🌱"
        "global_search" -> "🔍"
        "onboarding" -> "🧭"
        "favorites" -> "⭐"
        "groupbuy" -> "🛒"
        "needs" -> "📢"
        "reviews" -> "⭐"
        "open_slots" -> "🎟️"
        "my_week" -> "🌿"
        "tree" -> "🌳"
        "garden" -> "🌺"
        "inbox" -> "📥"
        "nightly" -> "🌙"
        "shop_mode" -> "🏪"
        "settings" -> "⚙️"
        "business_search" -> "🔍"
        "about" -> "ℹ️"
        "feedback" -> "📝"
        else -> "✦"
    }

    private val SECTION_ACTIONS = setOf(
        "neighborhood", "modules", "cafe", "simple_mode",
        "onboarding", "favorites", "settings", "about", "feedback",
        "profile", "notifications", "backup", "accessibility",
        "voice_guide", "global_search"
    )

    fun isSection(categoryTitle: String, action: String): Boolean {
        return action in SECTION_ACTIONS
    }

    /**
     * اجرای جست‌وجوی محلی در ابزارها، قابلیت‌ها و بخش‌ها.
     */
    fun search(
        query: String,
        tools: List<CatalogDescriptor>,
        baiosCategories: List<BaiosCategory>,
        maxResults: Int = MAX_RESULTS
    ): List<QuickSearchResult> {
        val needle = normalize(query)
        if (needle.isBlank()) return emptyList()

        val results = ArrayList<QuickSearchResult>()

        // ۱. جستجو در قابلیت‌ها و بخش‌های کاتالوگ بایوس
        baiosCategories.forEach { category ->
            category.items.forEach { item ->
                val action = item.action
                if (action != null) {
                    val titleMatch = matches(needle, item.title)
                    val routeMatch = matches(needle, item.routeFa)
                    val categoryMatch = matches(needle, category.title)

                    if (titleMatch || routeMatch || categoryMatch) {
                        val isSec = isSection(category.title, action)
                        val type = if (isSec) QuickSearchTargetType.SECTION else QuickSearchTargetType.CAPABILITY
                        results += QuickSearchResult(
                            id = "baios:${item.id}",
                            title = item.title,
                            description = "${category.title} • ${item.status.titleFa}",
                            type = type,
                            actionOrToolId = action,
                            emoji = emojiForAction(action)
                        )
                    }
                }
            }
        }

        // ۲. جستجو در ابزارهای جعبه‌ابزار (tools)
        tools.forEach { tool ->
            val keywords = tool.keywords.joinToString(" ")
            if (matches(needle, tool.title, tool.description, keywords, tool.id)) {
                results += QuickSearchResult(
                    id = "tool:${tool.id}",
                    title = tool.title,
                    description = tool.description.ifBlank { "ابزار محلی جعبه‌ابزار" },
                    type = QuickSearchTargetType.TOOL,
                    actionOrToolId = tool.id,
                    emoji = "🧰"
                )
            }
        }

        // مرتب‌سازی نتایج: اولویت با تطابق دقیق یا پیشوندی عنوان
        return results
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<QuickSearchResult> {
                    val normTitle = normalize(it.title)
                    when {
                        normTitle == needle -> 3
                        normTitle.startsWith(needle) -> 2
                        normTitle.contains(needle) -> 1
                        else -> 0
                    }
                }.thenBy { it.type.ordinal }
            )
            .take(maxResults)
    }
}

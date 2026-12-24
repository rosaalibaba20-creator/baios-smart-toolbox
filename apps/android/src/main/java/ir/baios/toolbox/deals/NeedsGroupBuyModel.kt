package ir.baios.toolbox.deals

import android.content.Context

const val DEALS_DEMO_LABEL = "نمایشی"

data class LocalNeed(
    val id: String,
    val title: String,
    val category: String,
    val budgetNote: String,
    val isLocalOnly: Boolean = true
)

data class DemoShopQuote(
    val id: String,
    val shopName: String,
    val title: String,
    val category: String,
    val priceLabel: String,
    val expiresAt: String,
    val terms: String,
    val isDemo: Boolean = true
)

data class DemoGroupBuy(
    val id: String,
    val shopName: String,
    val title: String,
    val unitPriceLabel: String,
    val groupPriceLabel: String,
    val capacity: Int,
    val baseParticipants: Int,
    val endsAt: String,
    val terms: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic sample data for "اعلام نیاز و خرید گروهی".
 * Every quote and group buy is explicitly labeled «نمایشی».
 * No real merchants, payments, or external network calls exist here.
 */
object DealsDemoCatalog {
    val needCategories: List<String> = listOf(
        "خواربار و نان",
        "میوه و سبزی",
        "لوازم خانه",
        "کتاب و نوشت‌افزار",
        "خدمات محله"
    )

    val quotes: List<DemoShopQuote> = listOf(
        DemoShopQuote(
            id = "quote-rice-demo",
            shopName = "خواربارفروشی نمونه برکت",
            title = "بسته نمایشی برنج ۵ کیلویی",
            category = "خواربار و نان",
            priceLabel = "۴۵۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۰/۳۰",
            terms = "تحویل حضوری نمونه؛ بدون پرداخت آنلاین و بدون ارسال داده به مغازه."
        ),
        DemoShopQuote(
            id = "quote-fruit-demo",
            shopName = "میوه‌فروشی نمونه باغ",
            title = "سبد نمایشی میوه فصل ۳ کیلویی",
            category = "میوه و سبزی",
            priceLabel = "۲۱۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۰۵",
            terms = "قیمت ساختگی برای بررسی ظاهر پیشنهادها؛ لغو در هر لحظه ممکن است."
        ),
        DemoShopQuote(
            id = "quote-stationery-demo",
            shopName = "نوشت‌افزار نمونه برگ",
            title = "پک نمایشی دفتر و خودکار",
            category = "کتاب و نوشت‌افزار",
            priceLabel = "۱۸۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۱۲",
            terms = "صرفاً برای تست قبول لمسی روی گوشی؛ هیچ سفارشی ثبت نمی‌شود."
        ),
        DemoShopQuote(
            id = "quote-home-demo",
            shopName = "فروشگاه خانه نمونه نور",
            title = "مجموعه نمایشی شوینده خانگی",
            category = "لوازم خانه",
            priceLabel = "۳۲۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۲۰",
            terms = "نمایشی و محلی؛ بدون تعهد خرید یا ذخیره اطلاعات بانکی."
        )
    )

    val groupBuys: List<DemoGroupBuy> = listOf(
        DemoGroupBuy(
            id = "gb-oil-demo",
            shopName = "سوپرمارکت نمونه سبز",
            title = "خرید گروهی نمایشی روغن و حبوبات",
            unitPriceLabel = "۳۸۰٬۰۰۰ تومان (نمایشی)",
            groupPriceLabel = "۳۱۰٬۰۰۰ تومان (نمایشی)",
            capacity = 10,
            baseParticipants = 6,
            endsAt = "۱۴۰۵/۱۰/۲۸ — ساعت ۲۰:۰۰",
            terms = "با تکمیل ظرفیت نمایشی، فقط پیام نمونه نشان داده می‌شود؛ پرداختی وجود ندارد."
        ),
        DemoGroupBuy(
            id = "gb-honey-demo",
            shopName = "عطاری نمونه کوهستان",
            title = "خرید گروهی نمایشی عسل محلی",
            unitPriceLabel = "۵۲۰٬۰۰۰ تومان (نمایشی)",
            groupPriceLabel = "۴۳۰٬۰۰۰ تومان (نمایشی)",
            capacity = 8,
            baseParticipants = 5,
            endsAt = "۱۴۰۵/۱۱/۰۲ — ساعت ۱۸:۰۰",
            terms = "شمارش شرکت‌کننده کاملاً ساختگی است و اطلاعاتی به هیچ مغازه‌ای نمی‌رود."
        ),
        DemoGroupBuy(
            id = "gb-books-demo",
            shopName = "کتاب‌فروشی نمونه سرو",
            title = "خرید گروهی نمایشی کتاب‌های کودک",
            unitPriceLabel = "۲۶۰٬۰۰۰ تومان (نمایشی)",
            groupPriceLabel = "۱۹۵٬۰۰۰ تومان (نمایشی)",
            capacity = 6,
            baseParticipants = 6,
            endsAt = "۱۴۰۵/۱۱/۰۸ — ساعت ۲۱:۰۰",
            terms = "این نمونه برای آزمون نمایش ظرفیت تکمیل‌شده طراحی شده است."
        )
    )

    fun quoteById(id: String): DemoShopQuote? = quotes.firstOrNull { it.id == id }
    fun groupBuyById(id: String): DemoGroupBuy? = groupBuys.firstOrNull { it.id == id }
}

/** Pure local state transitions for needs, demo quotes, and demo group buys. */
object NeedsGroupBuyStateOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun addNeed(
        existing: List<LocalNeed>,
        rawTitle: String,
        category: String,
        rawBudgetNote: String
    ): Pair<List<LocalNeed>, Boolean> {
        val title = sanitize(rawTitle)
        if (title.isEmpty()) return existing to false
        val budget = sanitize(rawBudgetNote)
        val cleanCategory = sanitize(category).ifEmpty { DealsDemoCatalog.needCategories.first() }
        val newId = "need-${title.hashCode()}-${existing.size + 1}"
        val item = LocalNeed(
            id = newId,
            title = title,
            category = cleanCategory,
            budgetNote = budget,
            isLocalOnly = true
        )
        return (listOf(item) + existing) to true
    }

    fun removeNeed(existing: List<LocalNeed>, needId: String): Pair<List<LocalNeed>, Boolean> {
        if (existing.none { it.id == needId }) return existing to false
        return existing.filterNot { it.id == needId } to true
    }

    fun acceptQuote(acceptedIds: Set<String>, quoteId: String): Pair<Set<String>, Boolean> {
        if (DealsDemoCatalog.quoteById(quoteId) == null) return acceptedIds to false
        if (quoteId in acceptedIds) return acceptedIds to false
        return (acceptedIds + quoteId) to true
    }

    fun revokeQuote(acceptedIds: Set<String>, quoteId: String): Pair<Set<String>, Boolean> {
        if (quoteId !in acceptedIds) return acceptedIds to false
        return (acceptedIds - quoteId) to true
    }

    fun effectiveParticipants(group: DemoGroupBuy, joinedIds: Set<String>): Int {
        val delta = if (group.id in joinedIds) 1 else 0
        return (group.baseParticipants + delta).coerceAtMost(group.capacity)
    }

    fun isFullForNewJoin(group: DemoGroupBuy, joinedIds: Set<String>): Boolean =
        group.id !in joinedIds && group.baseParticipants >= group.capacity

    fun joinGroupBuy(joinedIds: Set<String>, groupId: String): Pair<Set<String>, Boolean> {
        val group = DealsDemoCatalog.groupBuyById(groupId) ?: return joinedIds to false
        if (groupId in joinedIds) return joinedIds to false
        if (isFullForNewJoin(group, joinedIds)) return joinedIds to false
        return (joinedIds + groupId) to true
    }

    fun leaveGroupBuy(joinedIds: Set<String>, groupId: String): Pair<Set<String>, Boolean> {
        if (groupId !in joinedIds) return joinedIds to false
        return (joinedIds - groupId) to true
    }

    fun encodeNeeds(needs: List<LocalNeed>): String =
        needs.joinToString(RECORD_SEP) { need ->
            listOf(sanitize(need.id), sanitize(need.title), sanitize(need.category), sanitize(need.budgetNote))
                .joinToString(FIELD_SEP)
        }

    fun decodeNeeds(raw: String?): List<LocalNeed> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 4 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
                LocalNeed(
                    id = parts[0],
                    title = parts[1],
                    category = parts[2].ifBlank { DealsDemoCatalog.needCategories.first() },
                    budgetNote = parts[3],
                    isLocalOnly = true
                )
            }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. No network, no analytics, no data sent to any shop. */
object LocalDealsStore {
    private const val PREFS = "baios-local-deals"
    private const val KEY_NEEDS = "local-needs"
    private const val KEY_ACCEPTED_QUOTES = "accepted-demo-quotes"
    private const val KEY_JOINED_GROUPS = "joined-demo-groups"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun needs(context: Context): List<LocalNeed> =
        NeedsGroupBuyStateOps.decodeNeeds(prefs(context).getString(KEY_NEEDS, null))

    fun addNeed(context: Context, title: String, category: String, budgetNote: String): Boolean {
        val (updated, added) = NeedsGroupBuyStateOps.addNeed(needs(context), title, category, budgetNote)
        if (added) {
            prefs(context).edit().putString(KEY_NEEDS, NeedsGroupBuyStateOps.encodeNeeds(updated)).apply()
        }
        return added
    }

    fun removeNeed(context: Context, needId: String): Boolean {
        val (updated, removed) = NeedsGroupBuyStateOps.removeNeed(needs(context), needId)
        if (removed) {
            prefs(context).edit().putString(KEY_NEEDS, NeedsGroupBuyStateOps.encodeNeeds(updated)).apply()
        }
        return removed
    }

    fun acceptedQuoteIds(context: Context): Set<String> =
        NeedsGroupBuyStateOps.decodeIds(prefs(context).getString(KEY_ACCEPTED_QUOTES, null))
            .filter { DealsDemoCatalog.quoteById(it) != null }
            .toSet()

    fun acceptQuote(context: Context, quoteId: String): Boolean {
        val (updated, changed) = NeedsGroupBuyStateOps.acceptQuote(acceptedQuoteIds(context), quoteId)
        if (changed) {
            prefs(context).edit().putString(KEY_ACCEPTED_QUOTES, NeedsGroupBuyStateOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun revokeQuote(context: Context, quoteId: String): Boolean {
        val (updated, changed) = NeedsGroupBuyStateOps.revokeQuote(acceptedQuoteIds(context), quoteId)
        if (changed) {
            prefs(context).edit().putString(KEY_ACCEPTED_QUOTES, NeedsGroupBuyStateOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun joinedGroupBuyIds(context: Context): Set<String> =
        NeedsGroupBuyStateOps.decodeIds(prefs(context).getString(KEY_JOINED_GROUPS, null))
            .filter { DealsDemoCatalog.groupBuyById(it) != null }
            .toSet()

    fun joinGroupBuy(context: Context, groupId: String): Boolean {
        val (updated, changed) = NeedsGroupBuyStateOps.joinGroupBuy(joinedGroupBuyIds(context), groupId)
        if (changed) {
            prefs(context).edit().putString(KEY_JOINED_GROUPS, NeedsGroupBuyStateOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun leaveGroupBuy(context: Context, groupId: String): Boolean {
        val (updated, changed) = NeedsGroupBuyStateOps.leaveGroupBuy(joinedGroupBuyIds(context), groupId)
        if (changed) {
            prefs(context).edit().putString(KEY_JOINED_GROUPS, NeedsGroupBuyStateOps.encodeIds(updated)).apply()
        }
        return changed
    }
}

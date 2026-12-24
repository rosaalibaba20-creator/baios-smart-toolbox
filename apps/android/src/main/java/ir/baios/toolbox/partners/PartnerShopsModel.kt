package ir.baios.toolbox.partners

import android.content.Context

const val PARTNER_DEMO_LABEL = "نمایشی"

data class PartnerShopPair(
    val id: String,
    val shopA: String,
    val shopB: String,
    val reason: String,
    val jointOfferTitle: String,
    val jointOfferTerms: String,
    val expiresAt: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for "مغازه‌های مکمل".
 * Every pair, complementarity reason, and joint offer is explicitly labeled «نمایشی».
 * No network calls and no data sent to any shop.
 */
object PartnerShopsDemoCatalog {
    val pairs: List<PartnerShopPair> = listOf(
        PartnerShopPair(
            id = "pair-bakery-cafe",
            shopA = "نانوایی نمونه آفتاب",
            shopB = "کافه نمونه سرو",
            reason = "مشتریان صبحانه معمولاً هم نان تازه و هم نوشیدنی گرم می‌خرند (دلیل مکمل بودن نمایشی).",
            jointOfferTitle = "پیشنهاد مشترک نمایشی: ۱۰٪ تخفیف خرید صبحانه از هر دو مغازه",
            jointOfferTerms = "فقط برای نمایش؛ هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه نمی‌رود.",
            expiresAt = "۱۴۰۵/۱۰/۳۰ (نمایشی)"
        ),
        PartnerShopPair(
            id = "pair-books-cafe",
            shopA = "کتاب‌فروشی نمونه برگ",
            shopB = "کافه نمونه سرو",
            reason = "علاقه‌مندان کتاب و مطالعه اغلب کنار خرید کتاب از فضای آرام کافه استفاده می‌کنند (نمایشی).",
            jointOfferTitle = "پیشنهاد مشترک نمایشی: ۱۵٪ تخفیف نوشیدنی با انتخاب یک کتاب نمونه",
            jointOfferTerms = "ذخیره فقط روی گوشی و با تأیید لمسی؛ بدون تعهد خرید یا ارسال داده.",
            expiresAt = "۱۴۰۵/۱۱/۱۰ (نمایشی)"
        ),
        PartnerShopPair(
            id = "pair-fruit-market",
            shopA = "میوه‌فروشی نمونه باغ",
            shopB = "سوپرمارکت نمونه سبز",
            reason = "خرید هفتگی میوه تازه و کالاهای روزمره در یک مسیر کوتاه کامل‌تر می‌شود (نمایشی).",
            jointOfferTitle = "پیشنهاد مشترک نمایشی: ۱۲٪ تخفیف سبد ترکیبی میوه و لبنیات",
            jointOfferTerms = "شرایط آزمایشی و محلی؛ لغو در هر زمان روی همین گوشی ممکن است.",
            expiresAt = "۱۴۰۵/۱۱/۱۵ (نمایشی)"
        )
    )

    fun pairById(id: String): PartnerShopPair? = pairs.firstOrNull { it.id == id }
}

/** Pure local state transitions for saving/removing partner shop pairs. */
object PartnerShopsOps {
    fun savePair(savedIds: Set<String>, pairId: String): Pair<Set<String>, Boolean> {
        if (PartnerShopsDemoCatalog.pairById(pairId) == null) return savedIds to false
        if (pairId in savedIds) return savedIds to false
        return (savedIds + pairId) to true
    }

    fun removePair(savedIds: Set<String>, pairId: String): Pair<Set<String>, Boolean> {
        if (pairId !in savedIds) return savedIds to false
        return (savedIds - pairId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences store. Never uploads data to any shop or server. */
object LocalPartnerShopsStore {
    private const val PREFS = "baios-partner-shops"
    private const val KEY_SAVED = "saved-pair-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun savedIds(context: Context): Set<String> =
        PartnerShopsOps.decodeIds(prefs(context).getString(KEY_SAVED, null))
            .filter { PartnerShopsDemoCatalog.pairById(it) != null }
            .toSet()

    fun save(context: Context, pairId: String): Boolean {
        val (updated, changed) = PartnerShopsOps.savePair(savedIds(context), pairId)
        if (changed) {
            prefs(context).edit().putString(KEY_SAVED, PartnerShopsOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun remove(context: Context, pairId: String): Boolean {
        val (updated, changed) = PartnerShopsOps.removePair(savedIds(context), pairId)
        if (changed) {
            prefs(context).edit().putString(KEY_SAVED, PartnerShopsOps.encodeIds(updated)).apply()
        }
        return changed
    }
}

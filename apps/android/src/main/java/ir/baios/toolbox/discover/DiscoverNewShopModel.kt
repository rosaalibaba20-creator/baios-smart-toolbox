package ir.baios.toolbox.discover

import android.content.Context
import java.util.Calendar

const val DISCOVER_DEMO_LABEL = "نمایشی"

data class WeeklyNewShop(
    val id: String,
    val name: String,
    val category: String,
    val distanceLabel: String,
    val reason: String,
    val introOfferTitle: String,
    val introOfferTerms: String,
    val expiresAt: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for "کشف مغازه تازه".
 * Features one demo neighborhood shop per week with a clear reason and intro offer.
 * Zero network calls, zero real locations, and no data sent to any shop.
 */
object DiscoverDemoCatalog {
    val shops: List<WeeklyNewShop> = listOf(
        WeeklyNewShop(
            id = "new-shop-spice",
            name = "ادویه‌فروشی نمونه زعفران",
            category = "خواربار و عطاری",
            distanceLabel = "۲۶۰ متر (نمایشی)",
            reason = "این هفته تازه در محله نمونه معرفی شده و با علاقه به خریدهای روزمره هم‌خوان است (نمایشی).",
            introOfferTitle = "پیشنهاد آشنایی نمایشی: ۱۵٪ تخفیف اولین خرید بسته ادویه",
            introOfferTerms = "دنبال کردن فقط روی گوشی ذخیره می‌شود؛ هیچ پرداختی انجام نمی‌شود و داده‌ای به مغازه نمی‌رود.",
            expiresAt = "پایان این هفته (نمایشی)"
        ),
        WeeklyNewShop(
            id = "new-shop-tea",
            name = "چای‌خانه نمونه برگ سبز",
            category = "کافه و نوشیدنی",
            distanceLabel = "۳۲۰ متر (نمایشی)",
            reason = "برای معرفی یک فضای آرام محلی با امتیاز نمایشی خوب انتخاب شده است (نمایشی).",
            introOfferTitle = "پیشنهاد آشنایی نمایشی: ۲۰٪ تخفیف یک نوشیدنی گرم آشنایی",
            introOfferTerms = "صرفاً برای نمایش؛ بدون تعهد خرید و بدون ارسال اطلاعات شخصی.",
            expiresAt = "پایان هفته نمونه دوم (نمایشی)"
        ),
        WeeklyNewShop(
            id = "new-shop-craft",
            name = "کارگاه نمونه سفال و هدیه",
            category = "کتاب و صنایع دستی",
            distanceLabel = "۴۱۰ متر (نمایشی)",
            reason = "پشتیبانی از کسب‌وکارهای کوچک و تازه محله نمونه (نمایشی).",
            introOfferTitle = "پیشنهاد آشنایی نمایشی: ۱۰٪ تخفیف هدایای دست‌ساز",
            introOfferTerms = "فقط روی همین گوشی نگهداری می‌شود؛ لغو دنبال کردن در هر لحظه ممکن است.",
            expiresAt = "پایان هفته نمونه سوم (نمایشی)"
        )
    )

    fun shopById(id: String): WeeklyNewShop? = shops.firstOrNull { it.id == id }
}

/** Pure local logic for weekly new-shop rotation and follow/unfollow state. */
object DiscoverShopOps {
    fun currentWeekIndex(): Int = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)

    fun featuredShopForWeek(weekIndex: Int): WeeklyNewShop {
        val list = DiscoverDemoCatalog.shops
        val idx = ((weekIndex % list.size) + list.size) % list.size
        return list[idx]
    }

    fun followShop(followedIds: Set<String>, shopId: String): Pair<Set<String>, Boolean> {
        if (DiscoverDemoCatalog.shopById(shopId) == null) return followedIds to false
        if (shopId in followedIds) return followedIds to false
        return (followedIds + shopId) to true
    }

    fun unfollowShop(followedIds: Set<String>, shopId: String): Pair<Set<String>, Boolean> {
        if (shopId !in followedIds) return followedIds to false
        return (followedIds - shopId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads follows to any shop or server. */
object LocalDiscoverShopStore {
    private const val PREFS = "baios-discover-shop"
    private const val KEY_FOLLOWED = "followed-new-shop-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun followedIds(context: Context): Set<String> =
        DiscoverShopOps.decodeIds(prefs(context).getString(KEY_FOLLOWED, null))
            .filter { DiscoverDemoCatalog.shopById(it) != null }
            .toSet()

    fun follow(context: Context, shopId: String): Boolean {
        val (updated, changed) = DiscoverShopOps.followShop(followedIds(context), shopId)
        if (changed) {
            prefs(context).edit().putString(KEY_FOLLOWED, DiscoverShopOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun unfollow(context: Context, shopId: String): Boolean {
        val (updated, changed) = DiscoverShopOps.unfollowShop(followedIds(context), shopId)
        if (changed) {
            prefs(context).edit().putString(KEY_FOLLOWED, DiscoverShopOps.encodeIds(updated)).apply()
        }
        return changed
    }
}

package ir.baios.toolbox.local

import android.content.Context

const val DEMO_LABEL = "نمایشی"

data class DemoNeighborhood(
    val id: String,
    val name: String,
    val note: String = DEMO_LABEL
)

data class DemoReview(
    val author: String,
    val stars: Int,
    val comment: String,
    val isDemo: Boolean = true
)

data class DemoOffer(
    val id: String,
    val shopId: String,
    val shopName: String,
    val title: String,
    val detail: String,
    val expiresAt: String,
    val isDemo: Boolean = true
)

data class DemoShop(
    val id: String,
    val name: String,
    val neighborhoodId: String,
    val category: String,
    val distanceLabel: String,
    val membershipCode: String,
    val membershipStatus: String,
    val rating: Double,
    val reviewCount: Int,
    val sampleReviews: List<DemoReview>,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic sample data for the membership wallet and neighborhood screens.
 * Every shop, offer, rating, and review is explicitly labeled «نمایشی».
 * No real merchants, addresses, or personal data are stored here.
 */
object DemoCatalog {
    val neighborhoods: List<DemoNeighborhood> = listOf(
        DemoNeighborhood("n-central", "محله نمونه مرکزی"),
        DemoNeighborhood("n-park", "محله نمونه پارک"),
        DemoNeighborhood("n-bazaar", "محله نمونه بازار")
    )

    val shops: List<DemoShop> = listOf(
        DemoShop(
            id = "shop-bakery",
            name = "نانوایی نمونه آفتاب",
            neighborhoodId = "n-central",
            category = "نان و خواربار",
            distanceLabel = "۲۰۰ متر (نمایشی)",
            membershipCode = "DEMO-101",
            membershipStatus = "عضو نمایشی سطح نقره‌ای",
            rating = 4.6,
            reviewCount = 18,
            sampleReviews = listOf(
                DemoReview("کاربر نمونه ۱", 5, "نان تازه و تحویل سریع (نظر نمایشی)."),
                DemoReview("کاربر نمونه ۲", 4, "برخورد خوب و صف کوتاه (نظر نمایشی).")
            )
        ),
        DemoShop(
            id = "shop-market",
            name = "سوپرمارکت نمونه سبز",
            neighborhoodId = "n-central",
            category = "فروشگاه روزمره",
            distanceLabel = "۳۵۰ متر (نمایشی)",
            membershipCode = "DEMO-204",
            membershipStatus = "عضو نمایشی فعال",
            rating = 4.3,
            reviewCount = 24,
            sampleReviews = listOf(
                DemoReview("کاربر نمونه ۳", 4, "تنوع خوب کالاهای روزانه (نظر نمایشی)."),
                DemoReview("کاربر نمونه ۴", 5, "بسته‌بندی منظم و قیمت روشن (نظر نمایشی).")
            )
        ),
        DemoShop(
            id = "shop-cafe",
            name = "کافه نمونه سرو",
            neighborhoodId = "n-park",
            category = "کافه و نوشیدنی",
            distanceLabel = "۱۸۰ متر (نمایشی)",
            membershipCode = "DEMO-309",
            membershipStatus = "عضو نمایشی باشگاه مشتریان",
            rating = 4.8,
            reviewCount = 31,
            sampleReviews = listOf(
                DemoReview("کاربر نمونه ۵", 5, "محیط آرام برای مطالعه (نظر نمایشی)."),
                DemoReview("کاربر نمونه ۶", 5, "نوشیدنی گرم با کیفیت نمونه (نظر نمایشی).")
            )
        ),
        DemoShop(
            id = "shop-books",
            name = "کتاب‌فروشی نمونه برگ",
            neighborhoodId = "n-park",
            category = "کتاب و لوازم‌التحریر",
            distanceLabel = "۴۲۰ متر (نمایشی)",
            membershipCode = "DEMO-412",
            membershipStatus = "عضو نمایشی خوانندگان",
            rating = 4.7,
            reviewCount = 15,
            sampleReviews = listOf(
                DemoReview("کاربر نمونه ۷", 5, "چیدمان مرتب کتاب‌های فارسی (نظر نمایشی).")
            )
        ),
        DemoShop(
            id = "shop-fruit",
            name = "میوه‌فروشی نمونه باغ",
            neighborhoodId = "n-bazaar",
            category = "میوه و تره‌بار",
            distanceLabel = "۳۰۰ متر (نمایشی)",
            membershipCode = "DEMO-515",
            membershipStatus = "عضو نمایشی فعال",
            rating = 4.4,
            reviewCount = 19,
            sampleReviews = listOf(
                DemoReview("کاربر نمونه ۸", 4, "محصولات تازه فصلی (نظر نمایشی).")
            )
        )
    )

    val offers: List<DemoOffer> = listOf(
        DemoOffer(
            id = "offer-bakery-10",
            shopId = "shop-bakery",
            shopName = "نانوایی نمونه آفتاب",
            title = "۱۰٪ تخفیف نمایشی سبد صبحانه",
            detail = "پیشنهاد نمونه فقط برای نمایش داخل کیف عضویت؛ فاقد ارزش خرید واقعی.",
            expiresAt = "۱۴۰۵/۱۰/۳۰"
        ),
        DemoOffer(
            id = "offer-market-15",
            shopId = "shop-market",
            shopName = "سوپرمارکت نمونه سبز",
            title = "۱۵٪ تخفیف نمایشی لبنیات",
            detail = "پیشنهاد نمونه ویژه فروشگاه محله آزمایشی؛ بدون اتصال به سرور.",
            expiresAt = "۱۴۰۵/۱۱/۱۰"
        ),
        DemoOffer(
            id = "offer-cafe-20",
            shopId = "shop-cafe",
            shopName = "کافه نمونه سرو",
            title = "۲۰٪ تخفیف نمایشی سفارش دوم",
            detail = "کارت هدیه نمایشی محلی برای آزمایش ذخیره و حذف با تأیید لمسی.",
            expiresAt = "۱۴۰۵/۱۱/۲۰"
        ),
        DemoOffer(
            id = "offer-books-12",
            shopId = "shop-books",
            shopName = "کتاب‌فروشی نمونه برگ",
            title = "۱۲٪ تخفیف نمایشی کتاب‌های منتخب",
            detail = "پیشنهاد آزمایشی کتاب‌فروشی نمونه؛ فقط روی گوشی ذخیره می‌شود.",
            expiresAt = "۱۴۰۵/۱۲/۰۵"
        ),
        DemoOffer(
            id = "offer-fruit-08",
            shopId = "shop-fruit",
            shopName = "میوه‌فروشی نمونه باغ",
            title = "۸٪ تخفیف نمایشی میوه فصل",
            detail = "نمونه آزمایشی محله بازار؛ هیچ تراکنش واقعی انجام نمی‌شود.",
            expiresAt = "۱۴۰۵/۱۱/۱۵"
        )
    )

    val defaultFollowedShopIds: Set<String> = setOf("shop-bakery", "shop-cafe")
    val defaultSavedOfferIds: List<String> = listOf("offer-bakery-10")

    fun neighborhoodById(id: String): DemoNeighborhood =
        neighborhoods.firstOrNull { it.id == id } ?: neighborhoods.first()

    fun shopsInNeighborhood(neighborhoodId: String): List<DemoShop> =
        shops.filter { it.neighborhoodId == neighborhoodId }

    fun offersForShop(shopId: String): List<DemoOffer> =
        offers.filter { it.shopId == shopId }

    fun offerById(offerId: String): DemoOffer? =
        offers.firstOrNull { it.id == offerId }

    fun shopById(shopId: String): DemoShop? =
        shops.firstOrNull { it.id == shopId }
}

/** Pure local state transitions for wallet offers (saved only on device after touch confirmation). */
object WalletStateOps {
    fun saveOffer(savedIds: List<String>, offerId: String): Pair<List<String>, Boolean> {
        if (DemoCatalog.offerById(offerId) == null) return savedIds to false
        if (offerId in savedIds) return savedIds to false
        return (savedIds + offerId) to true
    }

    fun removeOffer(savedIds: List<String>, offerId: String): Pair<List<String>, Boolean> {
        if (offerId !in savedIds) return savedIds to false
        return savedIds.filterNot { it == offerId } to true
    }

    fun toggleFollowShop(followedIds: Set<String>, shopId: String): Set<String> {
        if (DemoCatalog.shopById(shopId) == null) return followedIds
        return if (shopId in followedIds) followedIds - shopId else followedIds + shopId
    }

    fun savedOffersFromIds(savedIds: List<String>): List<DemoOffer> =
        savedIds.distinct().mapNotNull { DemoCatalog.offerById(it) }

    fun followedShopsFromIds(followedIds: Set<String>): List<DemoShop> =
        DemoCatalog.shops.filter { it.id in followedIds }

    fun encodeList(ids: List<String>): String = ids.filter { it.isNotBlank() }.distinct().joinToString("|")

    fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.distinct()
}

/** Local-only SharedPreferences store. Never uploads data anywhere. */
object LocalWalletStore {
    private const val PREFS = "baios-local-wallet"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_NEIGHBORHOOD = "selected-neighborhood"
    private const val KEY_SAVED_OFFERS = "saved-offer-ids"
    private const val KEY_FOLLOWED_SHOPS = "followed-shop-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ensureInitialized(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            p.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putString(KEY_NEIGHBORHOOD, DemoCatalog.neighborhoods.first().id)
                .putString(KEY_SAVED_OFFERS, WalletStateOps.encodeList(DemoCatalog.defaultSavedOfferIds))
                .putString(KEY_FOLLOWED_SHOPS, WalletStateOps.encodeList(DemoCatalog.defaultFollowedShopIds.toList()))
                .apply()
        }
    }

    fun selectedNeighborhoodId(context: Context): String {
        ensureInitialized(context)
        val raw = prefs(context).getString(KEY_NEIGHBORHOOD, null)
        return DemoCatalog.neighborhoodById(raw.orEmpty()).id
    }

    fun setNeighborhoodId(context: Context, neighborhoodId: String) {
        val valid = DemoCatalog.neighborhoodById(neighborhoodId).id
        prefs(context).edit().putString(KEY_NEIGHBORHOOD, valid).apply()
    }

    fun savedOfferIds(context: Context): List<String> {
        ensureInitialized(context)
        return WalletStateOps.decodeList(prefs(context).getString(KEY_SAVED_OFFERS, null))
            .filter { DemoCatalog.offerById(it) != null }
    }

    fun saveOffer(context: Context, offerId: String): Boolean {
        val (updated, changed) = WalletStateOps.saveOffer(savedOfferIds(context), offerId)
        if (changed) {
            prefs(context).edit().putString(KEY_SAVED_OFFERS, WalletStateOps.encodeList(updated)).apply()
        }
        return changed
    }

    fun removeOffer(context: Context, offerId: String): Boolean {
        val (updated, changed) = WalletStateOps.removeOffer(savedOfferIds(context), offerId)
        if (changed) {
            prefs(context).edit().putString(KEY_SAVED_OFFERS, WalletStateOps.encodeList(updated)).apply()
        }
        return changed
    }

    fun followedShopIds(context: Context): Set<String> {
        ensureInitialized(context)
        return WalletStateOps.decodeList(prefs(context).getString(KEY_FOLLOWED_SHOPS, null))
            .filter { DemoCatalog.shopById(it) != null }
            .toSet()
    }

    fun toggleFollowShop(context: Context, shopId: String): Set<String> {
        val updated = WalletStateOps.toggleFollowShop(followedShopIds(context), shopId)
        prefs(context).edit().putString(KEY_FOLLOWED_SHOPS, WalletStateOps.encodeList(updated.toList())).apply()
        return updated
    }
}

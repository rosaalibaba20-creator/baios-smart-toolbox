package ir.baios.toolbox.baskets

import android.content.Context

const val BASKET_DEMO_LABEL = "نمایشی"

data class NeighborBasket(
    val id: String,
    val title: String,
    val neighborhoodLabel: String,
    val items: List<String>,
    val pricePerShareLabel: String,
    val regularPriceLabel: String,
    val capacity: Int,
    val baseJoined: Int,
    val endsAt: String,
    val terms: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo data for "سبد همسایه‌ها".
 * Every basket, item list, price, capacity, and end time is explicitly labeled «نمایشی».
 * No payments, no network calls, and no data sent to any shop.
 */
object NeighborBasketsDemoCatalog {
    val baskets: List<NeighborBasket> = listOf(
        NeighborBasket(
            id = "basket-breakfast",
            title = "سبد نمایشی صبحانه محله",
            neighborhoodLabel = "محله نمونه مرکزی (نمایشی)",
            items = listOf("نان تازه", "پنیر محلی", "شیر کم‌چرب", "خرما"),
            pricePerShareLabel = "۱۴۵٬۰۰۰ تومان (نمایشی)",
            regularPriceLabel = "۱۸۰٬۰۰۰ تومان (نمایشی)",
            capacity = 8,
            baseJoined = 5,
            endsAt = "امروز ساعت ۱۸:۰۰ (نمایشی)",
            terms = "پیوستن و خروج فقط روی گوشی ثبت می‌شود؛ بدون پرداخت و بدون ارسال داده به مغازه."
        ),
        NeighborBasket(
            id = "basket-produce",
            title = "سبد نمایشی میوه و سبزی هفته",
            neighborhoodLabel = "محله نمونه پارک (نمایشی)",
            items = listOf("سیب قرمز", "پرتقال", "سبزی خوردن", "گوجه تازه"),
            pricePerShareLabel = "۲۱۰٬۰۰۰ تومان (نمایشی)",
            regularPriceLabel = "۲۶۰٬۰۰۰ تومان (نمایشی)",
            capacity = 6,
            baseJoined = 4,
            endsAt = "فردا ساعت ۲۰:۰۰ (نمایشی)",
            terms = "شمارش شرکت‌کننده‌ها کاملاً ساختگی است و هیچ تعهد خریدی ایجاد نمی‌کند."
        ),
        NeighborBasket(
            id = "basket-pantry",
            title = "سبد نمایشی حبوبات و برنج",
            neighborhoodLabel = "محله نمونه بازار (نمایشی)",
            items = listOf("برنج ۲ کیلو", "عدس ۱ کیلو", "لوبیا چیتی ۱ کیلو"),
            pricePerShareLabel = "۳۲۰٬۰۰۰ تومان (نمایشی)",
            regularPriceLabel = "۳۹۰٬۰۰۰ تومان (نمایشی)",
            capacity = 5,
            baseJoined = 5,
            endsAt = "پس‌فردا ساعت ۱۷:۰۰ (نمایشی)",
            terms = "ظرفیت این سبد نمونه تکمیل شده و صرفاً برای آزمایش نمایش ظرفیت پر است."
        )
    )

    fun basketById(id: String): NeighborBasket? = baskets.firstOrNull { it.id == id }
}

/** Pure local state transitions for Neighbor Baskets. */
object NeighborBasketsOps {
    fun effectiveJoined(basket: NeighborBasket, joinedIds: Set<String>): Int {
        val delta = if (basket.id in joinedIds) 1 else 0
        return (basket.baseJoined + delta).coerceAtMost(basket.capacity)
    }

    fun isFullForNewJoin(basket: NeighborBasket, joinedIds: Set<String>): Boolean =
        basket.id !in joinedIds && basket.baseJoined >= basket.capacity

    fun joinBasket(joinedIds: Set<String>, basketId: String): Pair<Set<String>, Boolean> {
        val basket = NeighborBasketsDemoCatalog.basketById(basketId) ?: return joinedIds to false
        if (basketId in joinedIds) return joinedIds to false
        if (isFullForNewJoin(basket, joinedIds)) return joinedIds to false
        return (joinedIds + basketId) to true
    }

    fun leaveBasket(joinedIds: Set<String>, basketId: String): Pair<Set<String>, Boolean> {
        if (basketId !in joinedIds) return joinedIds to false
        return (joinedIds - basketId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads data to any shop or server. */
object LocalNeighborBasketsStore {
    private const val PREFS = "baios-neighbor-baskets"
    private const val KEY_JOINED = "joined-basket-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun joinedIds(context: Context): Set<String> =
        NeighborBasketsOps.decodeIds(prefs(context).getString(KEY_JOINED, null))
            .filter { NeighborBasketsDemoCatalog.basketById(it) != null }
            .toSet()

    fun join(context: Context, basketId: String): Boolean {
        val (updated, changed) = NeighborBasketsOps.joinBasket(joinedIds(context), basketId)
        if (changed) {
            prefs(context).edit().putString(KEY_JOINED, NeighborBasketsOps.encodeIds(updated)).apply()
        }
        return changed
    }

    fun leave(context: Context, basketId: String): Boolean {
        val (updated, changed) = NeighborBasketsOps.leaveBasket(joinedIds(context), basketId)
        if (changed) {
            prefs(context).edit().putString(KEY_JOINED, NeighborBasketsOps.encodeIds(updated)).apply()
        }
        return changed
    }
}

package ir.baios.toolbox.services

import android.content.Context

const val SERVICE_DEMO_LABEL = "نمایشی"
const val SERVICE_FILTER_ALL = "همه"

data class NeighborService(
    val id: String,
    val title: String,
    val category: String,
    val providerLabel: String,
    val priceLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «خدمت همسایه».
 * Covers repair, cleaning, tutoring, and moving with clear conditions and demo pricing.
 * Zero real calls, zero payments, and zero data sent to any neighbor or shop.
 */
object NeighborServiceDemoCatalog {
    val categories: List<String> = listOf(
        "تعمیر",
        "نظافت",
        "تدریس",
        "جابه‌جایی"
    )

    val filterCategories: List<String> = listOf(SERVICE_FILTER_ALL) + categories

    val services: List<NeighborService> = listOf(
        NeighborService(
            id = "srv-repair-home",
            title = "تعمیر قفل و لولای ساده در منزل",
            category = "تعمیر",
            providerLabel = "همسایه فنی نمونه محله (نمایشی)",
            priceLabel = "۳۰۰٬۰۰۰ تومان (نمایشی)",
            conditions = "بدون تماس یا پرداخت واقعی؛ زمان‌بندی و هزینه فقط جهت نمایش است (نمایشی)."
        ),
        NeighborService(
            id = "srv-cleaning-flat",
            title = "نظافت سبک واحد مسکونی (۲ ساعته)",
            category = "نظافت",
            providerLabel = "همسایه خدمات نمونه (نمایشی)",
            priceLabel = "۴۵۰٬۰۰۰ تومان (نمایشی)",
            conditions = "شامل نظافت عمومی بدون مواد شیمیایی خاص؛ هیچ درخواستی به بیرون ارسال نمی‌شود (نمایشی)."
        ),
        NeighborService(
            id = "srv-tutoring-math",
            title = "تدریس تقویتی ریاضی و علوم پایه",
            category = "تدریس",
            providerLabel = "معلم همسایه نمونه (نمایشی)",
            priceLabel = "۲۵۰٬۰۰۰ تومان هر جلسه (نمایشی)",
            conditions = "جلسه نمایشی ۶۰ دقیقه‌ای؛ بدون ثبت شماره تماس یا پرداخت واقعی (نمایشی)."
        ),
        NeighborService(
            id = "srv-moving-boxes",
            title = "کمک در جابه‌جایی کارتن و وسایل سبک",
            category = "جابه‌جایی",
            providerLabel = "گروه کمک محلی نمونه (نمایشی)",
            priceLabel = "۴۰۰٬۰۰۰ تومان (نمایشی)",
            conditions = "مخصوص وسایل سبک داخل محله نمونه؛ درخواست فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborService(
            id = "srv-repair-appliance",
            title = "عیب‌یابی اولیه وسایل کوچک برقی",
            category = "تعمیر",
            providerLabel = "تعمیرکار نمونه بلوک شرقی (نمایشی)",
            priceLabel = "۳۵۰٬۰۰۰ تومان (نمایشی)",
            conditions = "بررسی اولیه و راهنمایی نمایشی؛ بدون تعهد خرید یا ارسال داده (نمایشی)."
        )
    )

    fun serviceById(id: String): NeighborService? = services.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo neighbor services and managing requests/favorites. */
object NeighborServiceOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun filterServices(
        services: List<NeighborService>,
        selectedCategory: String = SERVICE_FILTER_ALL,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet()
    ): List<NeighborService> = services.filter { item ->
        val catOk = selectedCategory == SERVICE_FILTER_ALL || item.category == selectedCategory
        val favOk = !favoritesOnly || item.id in favoriteIds
        catOk && favOk
    }

    fun requestService(requestedIds: Set<String>, serviceId: String): Pair<Set<String>, Boolean> {
        if (NeighborServiceDemoCatalog.serviceById(serviceId) == null) return requestedIds to false
        if (serviceId in requestedIds) return requestedIds to false
        return (requestedIds + serviceId) to true
    }

    fun cancelRequest(requestedIds: Set<String>, serviceId: String): Pair<Set<String>, Boolean> {
        if (serviceId !in requestedIds) return requestedIds to false
        return (requestedIds - serviceId) to true
    }

    fun addFavorite(favoriteIds: Set<String>, serviceId: String): Pair<Set<String>, Boolean> {
        if (NeighborServiceDemoCatalog.serviceById(serviceId) == null) return favoriteIds to false
        if (serviceId in favoriteIds) return favoriteIds to false
        return (favoriteIds + serviceId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, serviceId: String): Pair<Set<String>, Boolean> {
        if (serviceId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - serviceId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never sends requests or favorites to any neighbor or shop. */
object LocalNeighborServiceStore {
    private const val PREFS = "baios-neighbor-service"
    private const val KEY_REQUESTED = "requested-service-ids"
    private const val KEY_FAVORITES = "favorite-service-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun requestedIds(context: Context): Set<String> =
        NeighborServiceOps.decodeIds(prefs(context).getString(KEY_REQUESTED, null))
            .filter { NeighborServiceDemoCatalog.serviceById(it) != null }
            .toSet()

    fun favoriteIds(context: Context): Set<String> =
        NeighborServiceOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborServiceDemoCatalog.serviceById(it) != null }
            .toSet()

    fun requestService(context: Context, serviceId: String): Boolean {
        val (updated, changed) = NeighborServiceOps.requestService(requestedIds(context), serviceId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, NeighborServiceOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun cancelRequest(context: Context, serviceId: String): Boolean {
        val (updated, changed) = NeighborServiceOps.cancelRequest(requestedIds(context), serviceId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, NeighborServiceOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addFavorite(context: Context, serviceId: String): Boolean {
        val (updated, changed) = NeighborServiceOps.addFavorite(favoriteIds(context), serviceId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborServiceOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, serviceId: String): Boolean {
        val (updated, changed) = NeighborServiceOps.removeFavorite(favoriteIds(context), serviceId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborServiceOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

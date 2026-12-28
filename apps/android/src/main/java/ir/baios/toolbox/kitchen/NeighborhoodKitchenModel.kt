package ir.baios.toolbox.kitchen

import android.content.Context

const val KITCHEN_DEMO_LABEL = "نمایشی"
const val KITCHEN_FILTER_ALL = "همه"

data class NeighborhoodDish(
    val id: String,
    val title: String,
    val category: String,
    val scheduleLabel: String,
    val totalPortions: Int,
    val takenPortions: Int,
    val conditions: String,
    val isDemo: Boolean = true
) {
    val availablePortions: Int get() = (totalPortions - takenPortions).coerceAtLeast(0)
    val isFull: Boolean get() = availablePortions <= 0
}

/**
 * 100% synthetic demo catalog for «آشپزخانه همسایه».
 * Shows category, schedule, portions, and clear conditions with explicit «نمایشی» labels.
 * Zero real order, zero payment, zero message, and zero data sent outside the device.
 */
object NeighborhoodKitchenDemoCatalog {
    val categories: List<String> = listOf(
        "غذای اصلی",
        "آش و سوپ",
        "نان و شیرینی",
        "سبزی و سالاد",
        "دسر و نوشیدنی"
    )

    val filterCategories: List<String> = listOf(KITCHEN_FILTER_ALL) + categories

    val dishes: List<NeighborhoodDish> = listOf(
        NeighborhoodDish(
            id = "kit-ash-reshteh",
            title = "آش رشته خانگی همسایه",
            category = "آش و سوپ",
            scheduleLabel = "پنجشنبه، ۱۷:۰۰ تا ۱۹:۰۰ (نمایشی)",
            totalPortions = 10,
            takenPortions = 6,
            conditions = "بدون سفارش، پرداخت یا پیام واقعی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodDish(
            id = "kit-gheymeh",
            title = "قیمه خانگی با برنج",
            category = "غذای اصلی",
            scheduleLabel = "جمعه، ۱۲:۳۰ تا ۱۴:۰۰ (نمایشی)",
            totalPortions = 8,
            takenPortions = 5,
            conditions = "صرفاً نمایش نمونه آشپزخانه محله؛ بدون اتصال به مغازه یا همسایه واقعی (نمایشی)."
        ),
        NeighborhoodDish(
            id = "kit-home-bread",
            title = "نان خانگی تازه",
            category = "نان و شیرینی",
            scheduleLabel = "شنبه، ۰۸:۰۰ تا ۱۰:۰۰ (نمایشی)",
            totalPortions = 12,
            takenPortions = 12,
            conditions = "ظرفیت نمایشی تکمیل شده؛ فقط برای مرور و ذخیره یادآوری محلی (نمایشی)."
        ),
        NeighborhoodDish(
            id = "kit-shirazi-salad",
            title = "سالاد شیرازی و سبزی تازه",
            category = "سبزی و سالاد",
            scheduleLabel = "دوشنبه، ۱۶:۰۰ تا ۱۸:۰۰ (نمایشی)",
            totalPortions = 9,
            takenPortions = 4,
            conditions = "بدون نشانی دقیق و شماره تماس؛ هیچ داده‌ای ارسال نمی‌شود (نمایشی)."
        ),
        NeighborhoodDish(
            id = "kit-sholeh-zard",
            title = "شله‌زرد خانگی",
            category = "دسر و نوشیدنی",
            scheduleLabel = "چهارشنبه، ۱۵:۰۰ تا ۱۷:۰۰ (نمایشی)",
            totalPortions = 14,
            takenPortions = 7,
            conditions = "نمونه نمایشی برای آشنایی با بخش؛ بدون رزرو یا پرداخت واقعی (نمایشی)."
        )
    )

    fun dishById(id: String): NeighborhoodDish? = dishes.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo dishes and managing favorites and local reminders. */
object NeighborhoodKitchenOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun portionsLabel(item: NeighborhoodDish): String {
        val totalFa = toPersianDigits(item.totalPortions.toString())
        return if (item.isFull) {
            "تکمیل ظرفیت از $totalFa پرس ($KITCHEN_DEMO_LABEL)"
        } else {
            "${toPersianDigits(item.availablePortions.toString())} پرس مانده از $totalFa پرس ($KITCHEN_DEMO_LABEL)"
        }
    }

    fun filterDishes(
        dishes: List<NeighborhoodDish>,
        selectedCategory: String = KITCHEN_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodDish> = dishes.filter { item ->
        val categoryOk = selectedCategory == KITCHEN_FILTER_ALL || item.category == selectedCategory
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        categoryOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, dishId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodKitchenDemoCatalog.dishById(dishId) == null) return favoriteIds to false
        if (dishId in favoriteIds) return favoriteIds to false
        return (favoriteIds + dishId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, dishId: String): Pair<Set<String>, Boolean> {
        if (dishId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - dishId) to true
    }

    fun addReminder(reminderIds: Set<String>, dishId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodKitchenDemoCatalog.dishById(dishId) == null) return reminderIds to false
        if (dishId in reminderIds) return reminderIds to false
        return (reminderIds + dishId) to true
    }

    fun removeReminder(reminderIds: Set<String>, dishId: String): Pair<Set<String>, Boolean> {
        if (dishId !in reminderIds) return reminderIds to false
        return (reminderIds - dishId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads favorites or reminders outside the device. */
object LocalNeighborhoodKitchenStore {
    private const val PREFS = "baios-neighborhood-kitchen"
    private const val KEY_FAVORITES = "favorite-dish-ids"
    private const val KEY_REMINDERS = "reminder-dish-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodKitchenOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodKitchenDemoCatalog.dishById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodKitchenOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodKitchenDemoCatalog.dishById(it) != null }
            .toSet()

    fun addFavorite(context: Context, dishId: String): Boolean {
        val (updated, changed) = NeighborhoodKitchenOps.addFavorite(favoriteIds(context), dishId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodKitchenOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, dishId: String): Boolean {
        val (updated, changed) = NeighborhoodKitchenOps.removeFavorite(favoriteIds(context), dishId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodKitchenOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, dishId: String): Boolean {
        val (updated, changed) = NeighborhoodKitchenOps.addReminder(reminderIds(context), dishId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodKitchenOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, dishId: String): Boolean {
        val (updated, changed) = NeighborhoodKitchenOps.removeReminder(reminderIds(context), dishId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodKitchenOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

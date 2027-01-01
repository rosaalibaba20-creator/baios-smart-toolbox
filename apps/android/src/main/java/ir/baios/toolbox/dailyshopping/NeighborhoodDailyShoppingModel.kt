package ir.baios.toolbox.dailyshopping

import android.content.Context

const val DAILY_SHOPPING_DEMO_LABEL = "نمایشی"
const val DAILY_SHOPPING_FILTER_ALL = "همه"
const val SHOPPING_KIND_BREAD = "نان"
const val SHOPPING_KIND_FRUIT = "میوه"
const val SHOPPING_KIND_DAIRY = "لبنیات"
const val SHOPPING_KIND_ESSENTIALS = "نیازهای روزانه"

data class NeighborhoodDailyShoppingSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val capacityLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «خرید روزانه محله».
 * Covers bread, fruit, dairy, and daily essentials with schedule, neighborhood area,
 * capacity, and clear conditions, all explicitly labeled «نمایشی».
 * Zero real data, zero messages, zero calls, zero payments, zero orders, zero shop connections,
 * and zero data sent to any server.
 */
object NeighborhoodDailyShoppingDemoCatalog {
    val kinds: List<String> = listOf(
        SHOPPING_KIND_BREAD,
        SHOPPING_KIND_FRUIT,
        SHOPPING_KIND_DAIRY,
        SHOPPING_KIND_ESSENTIALS
    )

    val filterKinds: List<String> = listOf(DAILY_SHOPPING_FILTER_ALL) + kinds

    val samples: List<NeighborhoodDailyShoppingSample> = listOf(
        NeighborhoodDailyShoppingSample(
            id = "daily-bread-morning",
            title = "نوبت نمایشی نان تازه صبحگاهی",
            kind = SHOPPING_KIND_BREAD,
            scheduleLabel = "هر روز، ۰۷:۰۰ تا ۰۸:۳۰ (نمایشی)",
            areaLabel = "محله نمونه: اطراف پارک محله (نمایشی)",
            capacityLabel = "۱۲ سبد (نمایشی)",
            conditions = "بدون سفارش، پرداخت، پیام، تماس یا اتصال به نانوایی واقعی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodDailyShoppingSample(
            id = "daily-bread-evening",
            title = "پخت عصرگاهی نان سنتی",
            kind = SHOPPING_KIND_BREAD,
            scheduleLabel = "شنبه تا پنجشنبه، ۱۷:۳۰ تا ۱۹:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: خیابان اصلی محله (نمایشی)",
            capacityLabel = "۱۰ سبد (نمایشی)",
            conditions = "صرفاً نمونه نمایشی برای مرور محلی؛ بدون نشانی دقیق، شماره تماس یا ارسال داده به سرور (نمایشی)."
        ),
        NeighborhoodDailyShoppingSample(
            id = "daily-fruit-basket",
            title = "سبد نمایشی میوه تازه فصل",
            kind = SHOPPING_KIND_FRUIT,
            scheduleLabel = "دوشنبه و چهارشنبه، ۱۰:۰۰ تا ۱۳:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: حاشیه میدان مرکزی محله (نمایشی)",
            capacityLabel = "۱۵ سبد (نمایشی)",
            conditions = "انتخاب نمایشی برای آشنایی با بخش؛ بدون خرید واقعی، تماس یا اتصال به مغازه (نمایشی)."
        ),
        NeighborhoodDailyShoppingSample(
            id = "daily-fruit-greens",
            title = "سبزی و صیفی روزانه محله",
            kind = SHOPPING_KIND_FRUIT,
            scheduleLabel = "پنجشنبه، ۰۸:۳۰ تا ۱۲:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: بازارچه محله (نمایشی)",
            capacityLabel = "۸ سبد (نمایشی)",
            conditions = "نمونه نمایشی با ذخیره محلی روی گوشی؛ هیچ سفارش یا پرداختی انجام نمی‌شود (نمایشی)."
        ),
        NeighborhoodDailyShoppingSample(
            id = "daily-dairy-fresh",
            title = "لبنیات تازه صبحگاهی محله",
            kind = SHOPPING_KIND_DAIRY,
            scheduleLabel = "یکشنبه و سه‌شنبه، ۰۸:۰۰ تا ۱۱:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: مسیر بوستان محله (نمایشی)",
            capacityLabel = "۱۰ بسته (نمایشی)",
            conditions = "بدون رزرو، اتصال به فروشگاه یا ارسال اطلاعات به بیرون از گوشی (نمایشی)."
        ),
        NeighborhoodDailyShoppingSample(
            id = "daily-essentials-bundle",
            title = "بسته نمایشی نیازهای روزانه خانه",
            kind = SHOPPING_KIND_ESSENTIALS,
            scheduleLabel = "جمعه، ۰۹:۳۰ تا ۱۳:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: ضلع شرقی پارک محله (نمایشی)",
            capacityLabel = "۶ بسته (نمایشی)",
            conditions = "فقط برای مرور و ثبت یادآوری محلی با تأیید لمسی؛ بدون پرداخت، پیام یا سفارش واقعی (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodDailyShoppingSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodDailyShoppingOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodDailyShoppingSample>,
        selectedKind: String = DAILY_SHOPPING_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodDailyShoppingSample> = samples.filter { item ->
        val kindOk = selectedKind == DAILY_SHOPPING_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodDailyShoppingDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodDailyShoppingDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
        if (sampleId in reminderIds) return reminderIds to false
        return (reminderIds + sampleId) to true
    }

    fun removeReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in reminderIds) return reminderIds to false
        return (reminderIds - sampleId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never sends favorites or reminders outside the device. */
object LocalNeighborhoodDailyShoppingStore {
    private const val PREFS = "baios-neighborhood-daily-shopping"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodDailyShoppingOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodDailyShoppingDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodDailyShoppingOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodDailyShoppingDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodDailyShoppingOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodDailyShoppingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodDailyShoppingOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodDailyShoppingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodDailyShoppingOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodDailyShoppingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodDailyShoppingOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodDailyShoppingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

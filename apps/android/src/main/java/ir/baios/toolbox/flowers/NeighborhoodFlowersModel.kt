package ir.baios.toolbox.flowers

import android.content.Context

const val FLOWERS_DEMO_LABEL = "نمایشی"
const val FLOWERS_FILTER_ALL = "همه"
const val FLOWERS_KIND_FLOWER = "گل"
const val FLOWERS_KIND_HOUSEPLANT = "گیاه آپارتمانی"
const val FLOWERS_KIND_GARDEN = "باغچه"
const val FLOWERS_KIND_CARE = "نگهداری"

data class NeighborhoodFlowerSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «باغ و گل محله».
 * Contains 6 demo samples across flower, houseplant, garden, and care categories,
 * every one explicitly labeled «نمایشی».
 * Zero real orders, payments, messages, calls, shop connections, or server uploads.
 */
object NeighborhoodFlowersDemoCatalog {
    val kinds: List<String> = listOf(
        FLOWERS_KIND_FLOWER,
        FLOWERS_KIND_HOUSEPLANT,
        FLOWERS_KIND_GARDEN,
        FLOWERS_KIND_CARE
    )

    val filterKinds: List<String> = listOf(FLOWERS_FILTER_ALL) + kinds

    val samples: List<NeighborhoodFlowerSample> = listOf(
        NeighborhoodFlowerSample(
            id = "flower-seasonal-bouquet",
            title = "دسته گل فصلی محله (نمایشی)",
            kind = FLOWERS_KIND_FLOWER,
            scheduleLabel = "زمان نمایشی: روزهای زوج صبح (نمایشی)",
            areaLabel = "محدوده نمونه: اطراف بازارچه محله (نمایشی)",
            conditions = "نمونه نمایشی بدون سفارش، پرداخت، پیام، تماس یا اتصال به گل‌فروشی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodFlowerSample(
            id = "flower-balcony-pot",
            title = "گلدان شمعدانی بالکن (نمایشی)",
            kind = FLOWERS_KIND_FLOWER,
            scheduleLabel = "زمان نمایشی: آبیاری هفتگی (نمایشی)",
            areaLabel = "محدوده نمونه: کوچه‌های شمالی محله (نمایشی)",
            conditions = "صرفاً نمونه نمایشی بدون قیمت واقعی یا رزرو؛ هیچ داده‌ای به سرور ارسال نمی‌شود (نمایشی)."
        ),
        NeighborhoodFlowerSample(
            id = "houseplant-pothos",
            title = "پتوس و نگهداری در نور غیرمستقیم (نمایشی)",
            kind = FLOWERS_KIND_HOUSEPLANT,
            scheduleLabel = "زمان نمایشی: بررسی خاک هر ۵ روز (نمایشی)",
            areaLabel = "محدوده نمونه: حوالی پارک محله (نمایشی)",
            conditions = "نمونه نمایشی برای معرفی گیاه آپارتمانی؛ بدون خرید، فروش یا اتصال به مغازه (نمایشی)."
        ),
        NeighborhoodFlowerSample(
            id = "houseplant-sansevieria",
            title = "سانسوریا مقاوم برای آپارتمان (نمایشی)",
            kind = FLOWERS_KIND_HOUSEPLANT,
            scheduleLabel = "زمان نمایشی: آبیاری هر ۱۰ روز (نمایشی)",
            areaLabel = "محدوده نمونه: بلوک‌های شرقی محله (نمایشی)",
            conditions = "صرفاً نمونه نمایشی؛ علاقه‌مندی و یادآوری فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodFlowerSample(
            id = "garden-yard-bed",
            title = "باغچه کوچک حیاط و سبزی کاری (نمایشی)",
            kind = FLOWERS_KIND_GARDEN,
            scheduleLabel = "زمان نمایشی: رسیدگی آخر هفته‌ها (نمایشی)",
            areaLabel = "محدوده نمونه: کوچه باغ محله (نمایشی)",
            conditions = "نمونه نمایشی برای ایده باغچه؛ بدون سفارش، تماس یا پیام واقعی (نمایشی)."
        ),
        NeighborhoodFlowerSample(
            id = "care-repotting-trim",
            title = "تعویض گلدان، هرس و خاک مناسب (نمایشی)",
            kind = FLOWERS_KIND_CARE,
            scheduleLabel = "زمان نمایشی: ابتدای هر فصل (نمایشی)",
            areaLabel = "محدوده نمونه: محدوده خانه فرهنگ (نمایشی)",
            conditions = "نمونه نمایشی نگهداری گیاه؛ بدون اعزام، پرداخت، پیام، تماس یا اتصال واقعی (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodFlowerSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodFlowersOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodFlowerSample>,
        selectedKind: String = FLOWERS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodFlowerSample> = samples.filter { item ->
        val kindOk = selectedKind == FLOWERS_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodFlowersDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodFlowersDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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

/** Local-only SharedPreferences storage. Never uploads favorites or reminders outside the device. */
object LocalNeighborhoodFlowersStore {
    private const val PREFS = "baios-neighborhood-flowers"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodFlowersOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodFlowersDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodFlowersOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodFlowersDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodFlowersOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodFlowersOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodFlowersOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodFlowersOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodFlowersOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodFlowersOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodFlowersOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodFlowersOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

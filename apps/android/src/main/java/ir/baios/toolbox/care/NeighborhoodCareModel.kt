package ir.baios.toolbox.care

import android.content.Context

const val CARE_DEMO_LABEL = "نمایشی"
const val CARE_FILTER_ALL = "همه"
const val CARE_KIND_CHILD = "کودک"
const val CARE_KIND_ELDER = "سالمند"

data class NeighborhoodCareSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «نگهداری کودک و سالمند محله».
 * Shows kind (child/elder), schedule, neighborhood area, and clear conditions with explicit «نمایشی» labels.
 * Zero real booking, zero payment, zero message, zero phone call, and zero data sent outside the device.
 */
object NeighborhoodCareDemoCatalog {
    val kinds: List<String> = listOf(CARE_KIND_CHILD, CARE_KIND_ELDER)

    val filterKinds: List<String> = listOf(CARE_FILTER_ALL) + kinds

    val samples: List<NeighborhoodCareSample> = listOf(
        NeighborhoodCareSample(
            id = "care-child-afternoon",
            title = "نگهداری کودک بعد از مدرسه",
            kind = CARE_KIND_CHILD,
            scheduleLabel = "شنبه تا چهارشنبه، ۱۶:۰۰ تا ۱۸:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: کوچه‌های اطراف پارک محله (نمایشی)",
            conditions = "بدون رزرو، پرداخت، پیام یا تماس واقعی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodCareSample(
            id = "care-child-morning",
            title = "بازی و کتاب‌خوانی کودک",
            kind = CARE_KIND_CHILD,
            scheduleLabel = "پنجشنبه، ۱۰:۰۰ تا ۱۲:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: خانه فرهنگ محل (نمایشی)",
            conditions = "صرفاً نمونه نمایشی برای آشنایی با بخش؛ بدون اتصال به خانواده یا مربی واقعی (نمایشی)."
        ),
        NeighborhoodCareSample(
            id = "care-elder-walk",
            title = "همراهی پیاده‌روی سالمند",
            kind = CARE_KIND_ELDER,
            scheduleLabel = "جمعه، ۰۸:۰۰ تا ۰۹:۳۰ (نمایشی)",
            areaLabel = "محله نمونه: مسیر بوستان محله (نمایشی)",
            conditions = "بدون نشانی دقیق و شماره تماس؛ هیچ داده‌ای ارسال نمی‌شود (نمایشی)."
        ),
        NeighborhoodCareSample(
            id = "care-elder-visit",
            title = "همراهی و گفت‌وگوی عصرگاهی سالمند",
            kind = CARE_KIND_ELDER,
            scheduleLabel = "دوشنبه و چهارشنبه، ۱۷:۰۰ تا ۱۸:۳۰ (نمایشی)",
            areaLabel = "محله نمونه: خیابان اصلی محله (نمایشی)",
            conditions = "نمونه نمایشی برای مرور و ذخیره یادآوری محلی؛ بدون پرداخت یا تماس واقعی (نمایشی)."
        ),
        NeighborhoodCareSample(
            id = "care-elder-errand",
            title = "همراهی سالمند در خرید روزانه",
            kind = CARE_KIND_ELDER,
            scheduleLabel = "سه‌شنبه، ۰۹:۰۰ تا ۱۱:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: بازارچه محله (نمایشی)",
            conditions = "ظرفیت نمایشی تکمیل شده؛ فقط برای مرور و ذخیره یادآوری محلی (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodCareSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodCareOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodCareSample>,
        selectedKind: String = CARE_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodCareSample> = samples.filter { item ->
        val kindOk = selectedKind == CARE_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodCareDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodCareDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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
object LocalNeighborhoodCareStore {
    private const val PREFS = "baios-neighborhood-care"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodCareOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodCareDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodCareOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodCareDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodCareOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodCareOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodCareOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodCareOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodCareOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodCareOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodCareOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodCareOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

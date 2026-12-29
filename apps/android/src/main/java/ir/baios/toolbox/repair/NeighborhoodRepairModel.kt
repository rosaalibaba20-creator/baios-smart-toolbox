package ir.baios.toolbox.repair

import android.content.Context

const val REPAIR_DEMO_LABEL = "نمایشی"
const val REPAIR_FILTER_ALL = "همه"
const val REPAIR_KIND_PLUMBING = "لوله‌کشی"
const val REPAIR_KIND_ELECTRIC = "برق"
const val REPAIR_KIND_APPLIANCE = "لوازم خانگی"
const val REPAIR_KIND_PAINT = "نقاشی و گچ‌کاری"

data class NeighborhoodRepairSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «تعمیرکار محله».
 * Shows repair kind, schedule, neighborhood area, and clear conditions with explicit «نمایشی» labels.
 * Zero real booking, zero payment, zero message, zero phone call, and zero data sent outside the device.
 */
object NeighborhoodRepairDemoCatalog {
    val kinds: List<String> = listOf(REPAIR_KIND_PLUMBING, REPAIR_KIND_ELECTRIC, REPAIR_KIND_APPLIANCE, REPAIR_KIND_PAINT)

    val filterKinds: List<String> = listOf(REPAIR_FILTER_ALL) + kinds

    val samples: List<NeighborhoodRepairSample> = listOf(
        NeighborhoodRepairSample("repair-plumbing-leak", "رفع نشتی و تعمیر شیرآلات", REPAIR_KIND_PLUMBING, "زمان پاسخ نمایشی: همان روز (نمایشی)", "محله نمونه: کوچه‌های اطراف بازارچه (نمایشی)", "بدون سفارش، پرداخت، پیام یا تماس واقعی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."),
        NeighborhoodRepairSample("repair-plumbing-drain", "باز کردن گرفتگی لوله", REPAIR_KIND_PLUMBING, "زمان پاسخ نمایشی: ۲ تا ۴ ساعت (نمایشی)", "محله نمونه: خیابان اصلی محله (نمایشی)", "صرفاً نمونه نمایشی؛ بدون نشانی دقیق، شماره تماس یا اتصال به تعمیرکار واقعی (نمایشی)."),
        NeighborhoodRepairSample("repair-electric-light", "تعمیر روشنایی و کلید و پریز", REPAIR_KIND_ELECTRIC, "زمان پاسخ نمایشی: فردا صبح (نمایشی)", "محله نمونه: اطراف پارک محله (نمایشی)", "بدون داده واقعی و بدون ارسال اطلاعات؛ فقط مرور نمونه و یادآوری محلی (نمایشی)."),
        NeighborhoodRepairSample("repair-electric-fuse", "بررسی فیوز و اتصالی برق خانه", REPAIR_KIND_ELECTRIC, "زمان پاسخ نمایشی: همان روز (نمایشی)", "محله نمونه: بلوک‌های شرقی محله (نمایشی)", "نمونه نمایشی برای آشنایی با بخش؛ هیچ تعمیر واقعی انجام نمی‌شود (نمایشی)."),
        NeighborhoodRepairSample("repair-appliance-washer", "تعمیر ماشین لباسشویی", REPAIR_KIND_APPLIANCE, "زمان پاسخ نمایشی: ۱ تا ۲ روز (نمایشی)", "محله نمونه: محدوده خانه فرهنگ (نمایشی)", "بدون سفارش یا پرداخت؛ علاقه‌مندی و یادآوری فقط روی گوشی است (نمایشی)."),
        NeighborhoodRepairSample("repair-paint-wall", "نقاشی و ترمیم دیوار", REPAIR_KIND_PAINT, "زمان پاسخ نمایشی: با هماهنگی نمایشی (نمایشی)", "محله نمونه: کوچه‌های غربی محله (نمایشی)", "صرفاً نمونه نمایشی؛ بدون تماس، پیام یا اتصال به مغازه (نمایشی).")
    )

    fun sampleById(id: String): NeighborhoodRepairSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodRepairOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodRepairSample>,
        selectedKind: String = REPAIR_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodRepairSample> = samples.filter { item ->
        val kindOk = selectedKind == REPAIR_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodRepairDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodRepairDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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
object LocalNeighborhoodRepairStore {
    private const val PREFS = "baios-neighborhood-repair"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodRepairOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodRepairDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodRepairOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodRepairDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodRepairOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodRepairOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodRepairOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodRepairOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodRepairOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodRepairOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodRepairOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodRepairOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

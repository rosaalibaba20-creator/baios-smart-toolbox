package ir.baios.toolbox.gatherings

import android.content.Context

const val GATHERINGS_DEMO_LABEL = "نمایشی"
const val GATHERINGS_FILTER_ALL = "همه"
const val GATHERING_KIND_NEIGHBORS = "جلسه همسایه‌ها"
const val GATHERING_KIND_CULTURAL = "دورهمی فرهنگی"
const val GATHERING_KIND_SPORTS = "ورزشی"
const val GATHERING_KIND_FAMILY = "خانوادگی"

data class NeighborhoodGatheringSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val placeLabel: String,
    val capacityLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «جلسه و دورهمی محله».
 * Shows neighbor meetings, cultural, sports, and family gatherings with schedule,
 * demo location, capacity, and clear conditions, all explicitly labeled «نمایشی».
 * Zero real data, zero messages, zero calls, zero payments, zero orders, zero shop connections,
 * and zero data sent to any server.
 */
object NeighborhoodGatheringsDemoCatalog {
    val kinds: List<String> = listOf(
        GATHERING_KIND_NEIGHBORS,
        GATHERING_KIND_CULTURAL,
        GATHERING_KIND_SPORTS,
        GATHERING_KIND_FAMILY
    )

    val filterKinds: List<String> = listOf(GATHERINGS_FILTER_ALL) + kinds

    val samples: List<NeighborhoodGatheringSample> = listOf(
        NeighborhoodGatheringSample(
            id = "gathering-neighbors-monthly",
            title = "جلسه ماهانه هم‌فکری همسایه‌ها",
            kind = GATHERING_KIND_NEIGHBORS,
            scheduleLabel = "اولین پنجشنبه ماه، ۱۸:۰۰ تا ۱۹:۳۰ (نمایشی)",
            placeLabel = "مکان نمایشی: سالن اجتماعات محله (نمایشی)",
            capacityLabel = "۲۰ نفر (نمایشی)",
            conditions = "فقط مرور موضوعات محلی در جلسه نمایشی؛ بدون پیام، تماس، پرداخت، سفارش یا ارسال داده به سرور (نمایشی)."
        ),
        NeighborhoodGatheringSample(
            id = "gathering-neighbors-green",
            title = "نشست برنامه‌ریزی فضای سبز کوچه",
            kind = GATHERING_KIND_NEIGHBORS,
            scheduleLabel = "دوشنبه، ۱۷:۳۰ تا ۱۸:۳۰ (نمایشی)",
            placeLabel = "مکان نمایشی: اتاق جلسات خانه فرهنگ محل (نمایشی)",
            capacityLabel = "۱۲ نفر (نمایشی)",
            conditions = "صرفاً نمونه نمایشی برای آشنایی با بخش؛ بدون نشانی دقیق، شماره تماس یا اتصال به مغازه (نمایشی)."
        ),
        NeighborhoodGatheringSample(
            id = "gathering-cultural-books",
            title = "دورهمی کتاب‌خوانی و شعر محله",
            kind = GATHERING_KIND_CULTURAL,
            scheduleLabel = "چهارشنبه، ۱۷:۰۰ تا ۱۸:۴۵ (نمایشی)",
            placeLabel = "مکان نمایشی: کتابخانه کوچک بوستان محله (نمایشی)",
            capacityLabel = "۱۵ نفر (نمایشی)",
            conditions = "مشارکت داوطلبانه و نمایشی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodGatheringSample(
            id = "gathering-cultural-art",
            title = "عصرانه گفت‌وگو درباره هنر و فیلم",
            kind = GATHERING_KIND_CULTURAL,
            scheduleLabel = "جمعه، ۱۶:۳۰ تا ۱۸:۰۰ (نمایشی)",
            placeLabel = "مکان نمایشی: حیاط مرکز فرهنگی محله (نمایشی)",
            capacityLabel = "۱۸ نفر (نمایشی)",
            conditions = "نمونه نمایشی بدون ثبت‌نام واقعی، پرداخت یا ارسال اطلاعات به بیرون از گوشی (نمایشی)."
        ),
        NeighborhoodGatheringSample(
            id = "gathering-sports-walk",
            title = "دورهمی پیاده‌روی صبحگاهی در بوستان",
            kind = GATHERING_KIND_SPORTS,
            scheduleLabel = "شنبه و سه‌شنبه، ۰۷:۰۰ تا ۰۸:۰۰ (نمایشی)",
            placeLabel = "مکان نمایشی: مسیر تندرستی پارک محله (نمایشی)",
            capacityLabel = "۲۵ نفر (نمایشی)",
            conditions = "مناسب برای همه سنین؛ بدون رزرو، تماس یا ارسال موقعیت واقعی (نمایشی)."
        ),
        NeighborhoodGatheringSample(
            id = "gathering-family-picnic",
            title = "دورهمی بازی و قصه‌گویی خانوادگی",
            kind = GATHERING_KIND_FAMILY,
            scheduleLabel = "جمعه، ۱۰:۰۰ تا ۱۲:۰۰ (نمایشی)",
            placeLabel = "مکان نمایشی: فضای سبز غربی پارک محله (نمایشی)",
            capacityLabel = "۱۰ خانواده (نمایشی)",
            conditions = "فضای خانوادگی و نمایشی؛ بدون پیام، سفارش یا اتصال به فروشگاه واقعی (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodGatheringSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodGatheringsOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodGatheringSample>,
        selectedKind: String = GATHERINGS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodGatheringSample> = samples.filter { item ->
        val kindOk = selectedKind == GATHERINGS_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodGatheringsDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodGatheringsDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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
object LocalNeighborhoodGatheringsStore {
    private const val PREFS = "baios-neighborhood-gatherings"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodGatheringsOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodGatheringsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodGatheringsOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodGatheringsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodGatheringsOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodGatheringsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodGatheringsOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodGatheringsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodGatheringsOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodGatheringsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodGatheringsOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodGatheringsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

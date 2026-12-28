package ir.baios.toolbox.alerts

import android.content.Context

const val ALERTS_DEMO_LABEL = "نمایشی"
const val ALERTS_FILTER_ALL = "همه"
const val ALERT_KIND_LOST = "گم‌شدن وسیله"
const val ALERT_KIND_UTILITY = "قطعی آب و برق"
const val ALERT_KIND_ROADWORK = "تعمیرات خیابان"
const val ALERT_KIND_NOTICE = "اطلاعیه محله"

data class NeighborhoodAlertSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «امنیت و هشدار محله».
 * Covers lost items, water/power outages, street repairs, and neighborhood notices with
 * schedule, area, and clear conditions. Every sample is explicitly labeled «نمایشی» so it
 * is never confused with a real alert.
 * Zero real alerts, zero messages, zero calls, zero payments, zero orders, zero shop connections,
 * and zero data sent to any server.
 */
object NeighborhoodAlertsDemoCatalog {
    val kinds: List<String> = listOf(
        ALERT_KIND_LOST,
        ALERT_KIND_UTILITY,
        ALERT_KIND_ROADWORK,
        ALERT_KIND_NOTICE
    )

    val filterKinds: List<String> = listOf(ALERTS_FILTER_ALL) + kinds

    val samples: List<NeighborhoodAlertSample> = listOf(
        NeighborhoodAlertSample(
            id = "alert-lost-keys",
            title = "هشدار نمایشی گم‌شدن دسته‌کلید",
            kind = ALERT_KIND_LOST,
            scheduleLabel = "دیروز، ۱۸:۳۰ (نمایشی)",
            areaLabel = "محدوده نمونه: اطراف پارک محله (نمایشی)",
            conditions = "صرفاً نمونه نمایشی و غیرواقعی تا با هشدار واقعی اشتباه گرفته نشود؛ بدون تماس، پیام یا ارسال به سرور (نمایشی)."
        ),
        NeighborhoodAlertSample(
            id = "alert-lost-bag",
            title = "اطلاعیه نمایشی جا ماندن کیف دستی",
            kind = ALERT_KIND_LOST,
            scheduleLabel = "امروز، ۰۹:۱۵ (نمایشی)",
            areaLabel = "محدوده نمونه: مسیر بوستان محله (نمایشی)",
            conditions = "هشدار مصنوعی برای آشنایی با بخش؛ بدون شماره تماس، نشانی دقیق، پرداخت یا سفارش (نمایشی)."
        ),
        NeighborhoodAlertSample(
            id = "alert-utility-water",
            title = "هشدار نمایشی قطعی موقت آب",
            kind = ALERT_KIND_UTILITY,
            scheduleLabel = "سه‌شنبه، ۰۹:۰۰ تا ۱۳:۰۰ (نمایشی)",
            areaLabel = "محدوده نمونه: خیابان اصلی محله (نمایشی)",
            conditions = "اطلاعیه واقعی نیست؛ علاقه‌مندی و یادآوری فقط روی همین گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodAlertSample(
            id = "alert-utility-power",
            title = "هشدار نمایشی نوسان و قطعی برق",
            kind = ALERT_KIND_UTILITY,
            scheduleLabel = "پنجشنبه، ۱۴:۰۰ تا ۱۶:۰۰ (نمایشی)",
            areaLabel = "محدوده نمونه: ضلع شرقی پارک محله (نمایشی)",
            conditions = "هشدار غیرواقعی و نمایشی؛ بدون اتصال به سامانه واقعی، پیام یا ارسال اطلاعات (نمایشی)."
        ),
        NeighborhoodAlertSample(
            id = "alert-roadwork-asphalt",
            title = "هشدار نمایشی تعمیرات آسفالت خیابان",
            kind = ALERT_KIND_ROADWORK,
            scheduleLabel = "شنبه تا دوشنبه، ۰۸:۰۰ تا ۱۷:۰۰ (نمایشی)",
            areaLabel = "محدوده نمونه: بلوار بوستان محله (نمایشی)",
            conditions = "اطلاعیه مصنوعی برای مرور محلی؛ بدون موقعیت مکانی واقعی یا اتصال به مغازه (نمایشی)."
        ),
        NeighborhoodAlertSample(
            id = "alert-notice-lighting",
            title = "اطلاعیه نمایشی به‌روزرسانی روشنایی محله",
            kind = ALERT_KIND_NOTICE,
            scheduleLabel = "جمعه، ۱۰:۰۰ تا ۱۲:۰۰ (نمایشی)",
            areaLabel = "محدوده نمونه: میدان مرکزی محله (نمایشی)",
            conditions = "فقط یک نمونه نمایشی است تا با هشدار واقعی اشتباه گرفته نشود؛ بدون پیام، تماس یا پرداخت (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodAlertSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodAlertsOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodAlertSample>,
        selectedKind: String = ALERTS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodAlertSample> = samples.filter { item ->
        val kindOk = selectedKind == ALERTS_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodAlertsDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodAlertsDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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
object LocalNeighborhoodAlertsStore {
    private const val PREFS = "baios-neighborhood-alerts"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodAlertsOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodAlertsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodAlertsOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodAlertsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodAlertsOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodAlertsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodAlertsOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodAlertsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodAlertsOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodAlertsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodAlertsOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodAlertsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

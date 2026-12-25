package ir.baios.toolbox.classes

import android.content.Context

const val CLASSES_DEMO_LABEL = "نمایشی"
const val CLASSES_FILTER_ALL = "همه"

data class NeighborhoodClass(
    val id: String,
    val title: String,
    val topic: String,
    val scheduleLabel: String,
    val totalSeats: Int,
    val takenSeats: Int,
    val conditions: String,
    val isDemo: Boolean = true
) {
    val availableSeats: Int get() = (totalSeats - takenSeats).coerceAtLeast(0)
    val isFull: Boolean get() = availableSeats <= 0
}

/**
 * 100% synthetic demo catalog for «کلاس و آموزش محله».
 * Shows topic, schedule, capacity, and clear conditions with explicit «نمایشی» labels.
 * Zero real registration, zero payment, and zero data sent outside the device.
 */
object NeighborhoodClassesDemoCatalog {
    val topics: List<String> = listOf(
        "هنر و خلاقیت",
        "رایانه و فناوری",
        "زبان و مهارت",
        "ورزش و تندرستی",
        "مهارت‌های خانه"
    )

    val filterTopics: List<String> = listOf(CLASSES_FILTER_ALL) + topics

    val classes: List<NeighborhoodClass> = listOf(
        NeighborhoodClass(
            id = "cls-persian-calligraphy",
            title = "خوشنویسی مقدماتی برای بزرگسالان",
            topic = "هنر و خلاقیت",
            scheduleLabel = "یکشنبه و سه‌شنبه، ۱۷:۰۰ تا ۱۸:۳۰ (نمایشی)",
            totalSeats = 12,
            takenSeats = 8,
            conditions = "بدون پرداخت یا ثبت‌نام واقعی؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodClass(
            id = "cls-basic-smartphone",
            title = "کار با گوشی هوشمند و امنیت دیجیتال",
            topic = "رایانه و فناوری",
            scheduleLabel = "دوشنبه و چهارشنبه، ۱۶:۰۰ تا ۱۷:۱۵ (نمایشی)",
            totalSeats = 10,
            takenSeats = 6,
            conditions = "مناسب مبتدیان؛ بدون ارسال اطلاعات شخصی و بدون تعهد حضور (نمایشی)."
        ),
        NeighborhoodClass(
            id = "cls-english-speaking",
            title = "گفت‌وگوی ساده زبان انگلیسی روزمره",
            topic = "زبان و مهارت",
            scheduleLabel = "شنبه و دوشنبه، ۱۸:۰۰ تا ۱۹:۳۰ (نمایشی)",
            totalSeats = 12,
            takenSeats = 12,
            conditions = "ظرفیت نمایشی تکمیل شده؛ صرفاً برای مرور موضوع و ذخیره یادآوری محلی (نمایشی)."
        ),
        NeighborhoodClass(
            id = "cls-stretching-morning",
            title = "نرمش و کشش صبحگاهی سبک",
            topic = "ورزش و تندرستی",
            scheduleLabel = "یکشنبه و پنجشنبه، ۰۸:۰۰ تا ۰۹:۰۰ (نمایشی)",
            totalSeats = 15,
            takenSeats = 10,
            conditions = "شرکت نمایشی و آزاد بدون پرداخت؛ هیچ داده‌ای به برگزارکننده ارسال نمی‌شود (نمایشی)."
        ),
        NeighborhoodClass(
            id = "cls-home-bread",
            title = "آموزش پایه پخت نان خانگی و مدیریت آشپزخانه",
            topic = "مهارت‌های خانه",
            scheduleLabel = "پنجشنبه، ۱۵:۳۰ تا ۱۷:۳۰ (نمایشی)",
            totalSeats = 8,
            takenSeats = 5,
            conditions = "صرفاً برای نمایش برنامه آموزشی محله؛ بدون رزرو واقعی یا پرداخت (نمایشی)."
        )
    )

    fun classById(id: String): NeighborhoodClass? = classes.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo classes and managing favorites and local reminders. */
object NeighborhoodClassesOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun capacityLabel(item: NeighborhoodClass): String {
        val totalFa = toPersianDigits(item.totalSeats.toString())
        return if (item.isFull) {
            "تکمیل ظرفیت از $totalFa نفر ($CLASSES_DEMO_LABEL)"
        } else {
            "${toPersianDigits(item.availableSeats.toString())} جای خالی از $totalFa نفر ($CLASSES_DEMO_LABEL)"
        }
    }

    fun filterClasses(
        classes: List<NeighborhoodClass>,
        selectedTopic: String = CLASSES_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodClass> = classes.filter { item ->
        val topicOk = selectedTopic == CLASSES_FILTER_ALL || item.topic == selectedTopic
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        topicOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, classId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodClassesDemoCatalog.classById(classId) == null) return favoriteIds to false
        if (classId in favoriteIds) return favoriteIds to false
        return (favoriteIds + classId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, classId: String): Pair<Set<String>, Boolean> {
        if (classId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - classId) to true
    }

    fun addReminder(reminderIds: Set<String>, classId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodClassesDemoCatalog.classById(classId) == null) return reminderIds to false
        if (classId in reminderIds) return reminderIds to false
        return (reminderIds + classId) to true
    }

    fun removeReminder(reminderIds: Set<String>, classId: String): Pair<Set<String>, Boolean> {
        if (classId !in reminderIds) return reminderIds to false
        return (reminderIds - classId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads favorites or reminders outside the device. */
object LocalNeighborhoodClassesStore {
    private const val PREFS = "baios-neighborhood-classes"
    private const val KEY_FAVORITES = "favorite-class-ids"
    private const val KEY_REMINDERS = "reminder-class-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodClassesOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodClassesDemoCatalog.classById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodClassesOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodClassesDemoCatalog.classById(it) != null }
            .toSet()

    fun addFavorite(context: Context, classId: String): Boolean {
        val (updated, changed) = NeighborhoodClassesOps.addFavorite(favoriteIds(context), classId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodClassesOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, classId: String): Boolean {
        val (updated, changed) = NeighborhoodClassesOps.removeFavorite(favoriteIds(context), classId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodClassesOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, classId: String): Boolean {
        val (updated, changed) = NeighborhoodClassesOps.addReminder(reminderIds(context), classId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodClassesOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, classId: String): Boolean {
        val (updated, changed) = NeighborhoodClassesOps.removeReminder(reminderIds(context), classId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodClassesOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

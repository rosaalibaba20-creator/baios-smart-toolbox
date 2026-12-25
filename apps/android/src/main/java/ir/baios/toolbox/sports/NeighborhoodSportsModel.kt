package ir.baios.toolbox.sports

import android.content.Context

const val SPORTS_DEMO_LABEL = "نمایشی"
const val SPORTS_FILTER_ALL = "همه"

data class NeighborhoodSportEvent(
    val id: String,
    val title: String,
    val category: String,
    val scheduleLabel: String,
    val generalLocation: String,
    val totalSeats: Int,
    val takenSeats: Int,
    val conditions: String,
    val isDemo: Boolean = true
) {
    val availableSeats: Int get() = (totalSeats - takenSeats).coerceAtLeast(0)
    val isFull: Boolean get() = availableSeats <= 0
}

/**
 * 100% synthetic demo catalog for «ورزش و بازی محله».
 * Shows schedule, general location, capacity, and clear conditions with explicit «نمایشی» labels.
 * Zero real registration, zero payment, zero exact addresses, and zero data sent outside the device.
 */
object NeighborhoodSportsDemoCatalog {
    val categories: List<String> = listOf(
        "پیاده‌روی و دو",
        "بازی‌های توپی",
        "ورزش‌های سبک",
        "بازی‌های گروهی"
    )

    val filterCategories: List<String> = listOf(SPORTS_FILTER_ALL) + categories

    val events: List<NeighborhoodSportEvent> = listOf(
        NeighborhoodSportEvent(
            id = "spt-morning-jog",
            title = "پیاده‌روی و نرم‌دوی صبحگاهی",
            category = "پیاده‌روی و دو",
            scheduleLabel = "شنبه و سه‌شنبه، ۰۷:۰۰ تا ۰۸:۰۰ (نمایشی)",
            generalLocation = "مسیر بوستان نمونه محله (نمایشی)",
            totalSeats = 20,
            takenSeats = 12,
            conditions = "حضور آزاد و بدون پرداخت؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodSportEvent(
            id = "spt-ping-pong",
            title = "دورهمی دوستانه تنیس روی میز",
            category = "بازی‌های توپی",
            scheduleLabel = "دوشنبه و چهارشنبه، ۱۷:۳۰ تا ۱۹:۰۰ (نمایشی)",
            generalLocation = "مجموعه ورزشی نمونه محله (نمایشی)",
            totalSeats = 8,
            takenSeats = 5,
            conditions = "بدون ثبت‌نام واقعی یا ارسال اطلاعات شخصی؛ صرفاً جهت نمایش برنامه محله (نمایشی)."
        ),
        NeighborhoodSportEvent(
            id = "spt-chess-evening",
            title = "عصرانه شطرنج و بازی‌های فکری",
            category = "بازی‌های گروهی",
            scheduleLabel = "پنجشنبه، ۱۶:۳۰ تا ۱۸:۳۰ (نمایشی)",
            generalLocation = "سالن اجتماعات نمونه محله (نمایشی)",
            totalSeats = 12,
            takenSeats = 12,
            conditions = "ظرفیت نمایشی تکمیل شده؛ بدون پرداخت و مناسب ذخیره یادآوری محلی روی گوشی (نمایشی)."
        ),
        NeighborhoodSportEvent(
            id = "spt-stretching",
            title = "ورزش کششی و تنفسی سبک",
            category = "ورزش‌های سبک",
            scheduleLabel = "یکشنبه و پنجشنبه، ۰۸:۱۵ تا ۰۹:۰۰ (نمایشی)",
            generalLocation = "محوطه فضای سبز شرقی نمونه (نمایشی)",
            totalSeats = 16,
            takenSeats = 9,
            conditions = "مناسب همه سنین؛ بدون تعهد حضور، بدون پرداخت و بدون ارسال داده (نمایشی)."
        ),
        NeighborhoodSportEvent(
            id = "spt-volleyball",
            title = "والیبال دوستانه آخر هفته",
            category = "بازی‌های توپی",
            scheduleLabel = "جمعه، ۱۶:۰۰ تا ۱۸:۰۰ (نمایشی)",
            generalLocation = "زمین روباز نمونه شمالی (نمایشی)",
            totalSeats = 12,
            takenSeats = 7,
            conditions = "بدون ثبت‌نام واقعی یا پرداخت؛ مکان کلی فقط برای نمایش در همین برنامه است (نمایشی)."
        )
    )

    fun eventById(id: String): NeighborhoodSportEvent? = events.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo sports/games events and managing favorites and local reminders. */
object NeighborhoodSportsOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun capacityLabel(item: NeighborhoodSportEvent): String {
        val totalFa = toPersianDigits(item.totalSeats.toString())
        return if (item.isFull) {
            "تکمیل ظرفیت از $totalFa نفر ($SPORTS_DEMO_LABEL)"
        } else {
            "${toPersianDigits(item.availableSeats.toString())} جای خالی از $totalFa نفر ($SPORTS_DEMO_LABEL)"
        }
    }

    fun filterEvents(
        events: List<NeighborhoodSportEvent>,
        selectedCategory: String = SPORTS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodSportEvent> = events.filter { item ->
        val catOk = selectedCategory == SPORTS_FILTER_ALL || item.category == selectedCategory
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        catOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodSportsDemoCatalog.eventById(eventId) == null) return favoriteIds to false
        if (eventId in favoriteIds) return favoriteIds to false
        return (favoriteIds + eventId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (eventId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - eventId) to true
    }

    fun addReminder(reminderIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodSportsDemoCatalog.eventById(eventId) == null) return reminderIds to false
        if (eventId in reminderIds) return reminderIds to false
        return (reminderIds + eventId) to true
    }

    fun removeReminder(reminderIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (eventId !in reminderIds) return reminderIds to false
        return (reminderIds - eventId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads favorites or reminders outside the device. */
object LocalNeighborhoodSportsStore {
    private const val PREFS = "baios-neighborhood-sports"
    private const val KEY_FAVORITES = "favorite-sport-ids"
    private const val KEY_REMINDERS = "reminder-sport-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodSportsOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodSportsDemoCatalog.eventById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodSportsOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodSportsDemoCatalog.eventById(it) != null }
            .toSet()

    fun addFavorite(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodSportsOps.addFavorite(favoriteIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodSportsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodSportsOps.removeFavorite(favoriteIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodSportsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodSportsOps.addReminder(reminderIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodSportsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodSportsOps.removeReminder(reminderIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodSportsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

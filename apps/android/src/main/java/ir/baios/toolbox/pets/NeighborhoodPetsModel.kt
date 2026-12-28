package ir.baios.toolbox.pets

import android.content.Context

const val PETS_DEMO_LABEL = "نمایشی"
const val PETS_FILTER_ALL = "همه"
const val PET_KIND_CARE = "نگهداری موقت"
const val PET_KIND_WALK = "گردش"
const val PET_KIND_FOOD = "غذا"
const val PET_KIND_HELP = "کمک‌ها"

data class NeighborhoodPetSample(
    val id: String,
    val title: String,
    val kind: String,
    val scheduleLabel: String,
    val areaLabel: String,
    val conditions: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «حیوان خانگی محله».
 * Covers temporary care, walking, food, and pet-related help with schedule, neighborhood area,
 * and clear conditions, all explicitly labeled «نمایشی».
 * Zero real data, zero messages, zero calls, zero payments, zero orders, zero shop connections,
 * and zero data sent to any server.
 */
object NeighborhoodPetsDemoCatalog {
    val kinds: List<String> = listOf(PET_KIND_CARE, PET_KIND_WALK, PET_KIND_FOOD, PET_KIND_HELP)

    val filterKinds: List<String> = listOf(PETS_FILTER_ALL) + kinds

    val samples: List<NeighborhoodPetSample> = listOf(
        NeighborhoodPetSample(
            id = "pet-care-weekend",
            title = "نگهداری موقت گربه خانگی در آخر هفته",
            kind = PET_KIND_CARE,
            scheduleLabel = "پنجشنبه و جمعه، ۰۹:۰۰ تا ۱۸:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: کوچه‌های اطراف پارک محله (نمایشی)",
            conditions = "فقط در محیط آرام و آشنا با حیوان خانگی؛ بدون رزرو، پرداخت، پیام، تماس یا اتصال به مغازه (نمایشی)."
        ),
        NeighborhoodPetSample(
            id = "pet-care-short-visit",
            title = "سرکشی کوتاه به حیوان خانگی در منزل",
            kind = PET_KIND_CARE,
            scheduleLabel = "روزهای کاری، ۱۲:۳۰ تا ۱۳:۱۵ (نمایشی)",
            areaLabel = "محله نمونه: خیابان اصلی محله (نمایشی)",
            conditions = "صرفاً نمونه نمایشی برای آشنایی با بخش؛ بدون نشانی دقیق، شماره تماس یا ارسال داده به سرور (نمایشی)."
        ),
        NeighborhoodPetSample(
            id = "pet-walk-morning",
            title = "گردش صبحگاهی سگ در بوستان",
            kind = PET_KIND_WALK,
            scheduleLabel = "شنبه تا چهارشنبه، ۰۷:۰۰ تا ۰۷:۴۵ (نمایشی)",
            areaLabel = "محله نمونه: مسیر بوستان محله (نمایشی)",
            conditions = "همراه با قلاده ایمنی و رعایت قوانین بوستان؛ علاقه‌مندی و یادآوری فقط روی گوشی ذخیره می‌شود (نمایشی)."
        ),
        NeighborhoodPetSample(
            id = "pet-walk-evening",
            title = "گردش عصرگاهی در مسیر پیاده‌روی",
            kind = PET_KIND_WALK,
            scheduleLabel = "دوشنبه و پنجشنبه، ۱۸:۳۰ تا ۱۹:۱۵ (نمایشی)",
            areaLabel = "محله نمونه: حاشیه میدان مرکزی محله (نمایشی)",
            conditions = "نمونه نمایشی بدون هماهنگی واقعی، سفارش یا ارسال اطلاعات به بیرون از گوشی (نمایشی)."
        ),
        NeighborhoodPetSample(
            id = "pet-food-station",
            title = "تأمین آب و غذای روزانه پرنده و گربه محله",
            kind = PET_KIND_FOOD,
            scheduleLabel = "هر روز، ۱۷:۰۰ تا ۱۸:۰۰ (نمایشی)",
            areaLabel = "محله نمونه: ضلع شرقی پارک محله (نمایشی)",
            conditions = "فقط آب تمیز و غذای مناسب حیوانات؛ بدون سفارش، پرداخت یا اتصال به فروشگاه واقعی (نمایشی)."
        ),
        NeighborhoodPetSample(
            id = "pet-help-vet-companion",
            title = "همراهی نمایشی برای مراجعه به دامپزشکی",
            kind = PET_KIND_HELP,
            scheduleLabel = "سه‌شنبه، ۱۰:۰۰ تا ۱۱:۳۰ (نمایشی)",
            areaLabel = "محله نمونه: محدوده بلوار بوستان محله (نمایشی)",
            conditions = "کمک همسایگی نمایشی برای باکس حمل و همراهی؛ بدون تماس، پیام، پرداخت یا ثبت درخواست واقعی (نمایشی)."
        )
    )

    fun sampleById(id: String): NeighborhoodPetSample? = samples.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo samples and managing favorites and local reminders. */
object NeighborhoodPetsOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun filterSamples(
        samples: List<NeighborhoodPetSample>,
        selectedKind: String = PETS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        remindersOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        reminderIds: Set<String> = emptySet()
    ): List<NeighborhoodPetSample> = samples.filter { item ->
        val kindOk = selectedKind == PETS_FILTER_ALL || item.kind == selectedKind
        val favOk = !favoritesOnly || item.id in favoriteIds
        val remOk = !remindersOnly || item.id in reminderIds
        kindOk && favOk && remOk
    }

    fun addFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodPetsDemoCatalog.sampleById(sampleId) == null) return favoriteIds to false
        if (sampleId in favoriteIds) return favoriteIds to false
        return (favoriteIds + sampleId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (sampleId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - sampleId) to true
    }

    fun addReminder(reminderIds: Set<String>, sampleId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodPetsDemoCatalog.sampleById(sampleId) == null) return reminderIds to false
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
object LocalNeighborhoodPetsStore {
    private const val PREFS = "baios-neighborhood-pets"
    private const val KEY_FAVORITES = "favorite-sample-ids"
    private const val KEY_REMINDERS = "reminder-sample-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodPetsOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodPetsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun reminderIds(context: Context): Set<String> =
        NeighborhoodPetsOps.decodeIds(prefs(context).getString(KEY_REMINDERS, null))
            .filter { NeighborhoodPetsDemoCatalog.sampleById(it) != null }
            .toSet()

    fun addFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodPetsOps.addFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodPetsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodPetsOps.removeFavorite(favoriteIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodPetsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun addReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodPetsOps.addReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodPetsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeReminder(context: Context, sampleId: String): Boolean {
        val (updated, changed) = NeighborhoodPetsOps.removeReminder(reminderIds(context), sampleId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REMINDERS, NeighborhoodPetsOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

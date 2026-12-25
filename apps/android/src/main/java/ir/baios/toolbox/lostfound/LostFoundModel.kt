package ir.baios.toolbox.lostfound

import android.content.Context

const val LOST_FOUND_DEMO_LABEL = "نمایشی"
const val LOST_FOUND_FILTER_ALL = "همه"

enum class LostFoundType(
    val code: String,
    val labelFa: String
) {
    LOST("lost", "گمشده"),
    FOUND("found", "پیداشده");

    companion object {
        fun fromCode(code: String): LostFoundType =
            entries.firstOrNull { it.code == code } ?: LOST
    }
}

data class LostFoundItem(
    val id: String,
    val type: LostFoundType,
    val title: String,
    val category: String,
    val generalArea: String,
    val timeLabel: String,
    val note: String,
    val isUserCreated: Boolean = false,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «گمشده و پیداشده محله».
 * Zero phone numbers, zero exact addresses, zero network calls, and zero data sent outside the device.
 */
object LostFoundDemoCatalog {
    val categories: List<String> = listOf(
        "کلید و کیف",
        "کارت و مدرک",
        "عینک و زیورآلات",
        "حیوان خانگی",
        "وسایل الکترونیکی"
    )

    val filterCategories: List<String> = listOf(LOST_FOUND_FILTER_ALL) + categories

    val seedItems: List<LostFoundItem> = listOf(
        LostFoundItem(
            id = "lf-keys-park",
            type = LostFoundType.FOUND,
            title = "دسته کلید سه‌تایی با جاکلیدی سبز",
            category = "کلید و کیف",
            generalArea = "محدوده بوستان نمونه محله (نمایشی)",
            timeLabel = "۴ دی ۱۴۰۵، عصر (نمایشی)",
            note = "بدون نمایش شماره تماس یا نشانی دقیق؛ صرفاً جهت نمایش (نمایشی)."
        ),
        LostFoundItem(
            id = "lf-glasses-square",
            type = LostFoundType.LOST,
            title = "عینک آفتابی با قاب قهوه‌ای",
            category = "عینک و زیورآلات",
            generalArea = "اطراف میدان نمونه شمالی (نمایشی)",
            timeLabel = "۵ دی ۱۴۰۵، صبح (نمایشی)",
            note = "بدون شماره تماس یا آدرس؛ ذخیره علاقه‌مندی فقط روی همین گوشی است (نمایشی)."
        ),
        LostFoundItem(
            id = "lf-card-passage",
            type = LostFoundType.FOUND,
            title = "کارت عضویت کتابخانه با کاور شفاف",
            category = "کارت و مدرک",
            generalArea = "گذر کتاب‌فروشان نمونه (نمایشی)",
            timeLabel = "۳ دی ۱۴۰۵، ظهر (نمایشی)",
            note = "نام و مشخصات شخصی نمایش داده نمی‌شود؛ بدون تماس یا ارسال داده (نمایشی)."
        ),
        LostFoundItem(
            id = "lf-earbuds-street",
            type = LostFoundType.LOST,
            title = "محفظه هندزفری سفید بدون برچسب",
            category = "وسایل الکترونیکی",
            generalArea = "خیابان اصلی نمونه، بخش غربی (نمایشی)",
            timeLabel = "۵ دی ۱۴۰۵، پیش‌ازظهر (نمایشی)",
            note = "بدون نمایش شماره تماس یا نشانی دقیق؛ فقط روی گوشی نگهداری می‌شود (نمایشی)."
        ),
        LostFoundItem(
            id = "lf-cat-alley",
            type = LostFoundType.LOST,
            title = "گربه خانگی خاکستری با قلاده آبی",
            category = "حیوان خانگی",
            generalArea = "محدوده فضای سبز شرقی نمونه (نمایشی)",
            timeLabel = "۴ دی ۱۴۰۵، شب (نمایشی)",
            note = "هیچ اطلاعات تماس شخصی در این کارت ثبت نشده است (نمایشی)."
        )
    )
}

/** Pure local logic for filtering, creating, favoriting, and encoding demo lost/found items. */
object LostFoundOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun filterItems(
        items: List<LostFoundItem>,
        selectedType: LostFoundType? = null,
        selectedCategory: String = LOST_FOUND_FILTER_ALL,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet()
    ): List<LostFoundItem> = items.filter { item ->
        val typeOk = selectedType == null || item.type == selectedType
        val catOk = selectedCategory == LOST_FOUND_FILTER_ALL || item.category == selectedCategory
        val favOk = !favoritesOnly || item.id in favoriteIds
        typeOk && catOk && favOk
    }

    fun mergeItems(
        seedItems: List<LostFoundItem>,
        createdItems: List<LostFoundItem>
    ): List<LostFoundItem> = createdItems + seedItems

    fun createLocalItem(
        createdItems: List<LostFoundItem>,
        type: LostFoundType,
        title: String,
        category: String,
        generalArea: String,
        timeLabel: String,
        nextNumber: Int
    ): Pair<List<LostFoundItem>, LostFoundItem?> {
        val cleanTitle = title.trim()
        val cleanArea = generalArea.trim()
        val cleanTime = timeLabel.trim()
        if (cleanTitle.isEmpty() || cleanArea.isEmpty() || category !in LostFoundDemoCatalog.categories) {
            return createdItems to null
        }
        val safeNumber = if (nextNumber < 1) 1 else nextNumber
        val areaWithLabel = if (LOST_FOUND_DEMO_LABEL in cleanArea) {
            cleanArea
        } else {
            "$cleanArea ($LOST_FOUND_DEMO_LABEL)"
        }
        val finalTime = when {
            cleanTime.isEmpty() -> "ثبت‌شده روی گوشی ($LOST_FOUND_DEMO_LABEL)"
            LOST_FOUND_DEMO_LABEL in cleanTime -> toPersianDigits(cleanTime)
            else -> "${toPersianDigits(cleanTime)} ($LOST_FOUND_DEMO_LABEL)"
        }
        val item = LostFoundItem(
            id = "local-lf-$safeNumber",
            type = type,
            title = cleanTitle,
            category = category,
            generalArea = areaWithLabel,
            timeLabel = finalTime,
            note = "ثبت‌شده فقط روی همین گوشی؛ بدون نمایش شماره تماس یا نشانی دقیق ($LOST_FOUND_DEMO_LABEL).",
            isUserCreated = true,
            isDemo = true
        )
        return (listOf(item) + createdItems) to item
    }

    fun addFavorite(
        favoriteIds: Set<String>,
        validIds: Set<String>,
        itemId: String
    ): Pair<Set<String>, Boolean> {
        if (itemId !in validIds || itemId in favoriteIds) return favoriteIds to false
        return (favoriteIds + itemId) to true
    }

    fun removeFavorite(
        favoriteIds: Set<String>,
        itemId: String
    ): Pair<Set<String>, Boolean> {
        if (itemId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - itemId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'p' -> append('|')
                    'n' -> append('\n')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encodeItems(items: List<LostFoundItem>): String =
        items.joinToString("\n") { item ->
            listOf(
                item.id,
                item.type.code,
                item.title,
                item.category,
                item.generalArea,
                item.timeLabel,
                item.note
            ).joinToString("|") { escape(it) }
        }

    fun decodeItems(raw: String?): List<LostFoundItem> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 7) return@mapNotNull null
            LostFoundItem(
                id = unescape(parts[0]),
                type = LostFoundType.fromCode(unescape(parts[1])),
                title = unescape(parts[2]),
                category = unescape(parts[3]),
                generalArea = unescape(parts[4]),
                timeLabel = unescape(parts[5]),
                note = unescape(parts[6]),
                isUserCreated = true,
                isDemo = true
            )
        }
}

/** Local-only SharedPreferences storage. Never uploads listings or favorites outside the device. */
object LocalLostFoundStore {
    private const val PREFS = "baios-lost-found"
    private const val KEY_CREATED = "created-items"
    private const val KEY_FAVORITES = "favorite-item-ids"
    private const val KEY_NEXT_NUMBER = "next-item-number"
    private const val INITIAL_ITEM_NUMBER = 300

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun createdItems(context: Context): List<LostFoundItem> =
        LostFoundOps.decodeItems(prefs(context).getString(KEY_CREATED, null))

    fun items(context: Context): List<LostFoundItem> =
        LostFoundOps.mergeItems(
            seedItems = LostFoundDemoCatalog.seedItems,
            createdItems = createdItems(context)
        )

    fun favoriteIds(context: Context): Set<String> {
        val validIds = items(context).map { it.id }.toSet()
        return LostFoundOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { it in validIds }
            .toSet()
    }

    fun createItem(
        context: Context,
        type: LostFoundType,
        title: String,
        category: String,
        generalArea: String,
        timeLabel: String
    ): LostFoundItem? {
        val p = prefs(context)
        val nextNum = p.getInt(KEY_NEXT_NUMBER, INITIAL_ITEM_NUMBER)
        val (updated, created) = LostFoundOps.createLocalItem(
            createdItems = createdItems(context),
            type = type,
            title = title,
            category = category,
            generalArea = generalArea,
            timeLabel = timeLabel,
            nextNumber = nextNum
        )
        if (created != null) {
            p.edit()
                .putString(KEY_CREATED, LostFoundOps.encodeItems(updated))
                .putInt(KEY_NEXT_NUMBER, nextNum + 1)
                .apply()
        }
        return created
    }

    fun addFavorite(context: Context, itemId: String): Boolean {
        val validIds = items(context).map { it.id }.toSet()
        val (updated, changed) = LostFoundOps.addFavorite(favoriteIds(context), validIds, itemId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, LostFoundOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, itemId: String): Boolean {
        val (updated, changed) = LostFoundOps.removeFavorite(favoriteIds(context), itemId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, LostFoundOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

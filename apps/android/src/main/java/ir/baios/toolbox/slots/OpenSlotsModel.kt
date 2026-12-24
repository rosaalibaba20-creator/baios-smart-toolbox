package ir.baios.toolbox.slots

import android.content.Context
import ir.baios.toolbox.modules.ModuleStore

const val SLOTS_DEMO_LABEL = "نمایشی"

data class OpenSlotOffer(
    val id: String,
    val shopName: String,
    val serviceTitle: String,
    val moduleId: String,
    val interestCategory: String,
    val distanceLabel: String,
    val timeWindow: String,
    val openSeats: Int,
    val terms: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo data for "ظرفیت خالی امروز".
 * Slots are filtered strictly by the user's enabled sections AND chosen interests.
 * Zero network calls, zero real locations, zero data sent to any shop.
 */
object OpenSlotsDemoCatalog {
    val defaultInterests: Set<String> = setOf(
        "نان و خواربار",
        "کافه و نوشیدنی",
        "کتاب و نوشت‌افزار"
    )

    val allInterestOptions: List<String> = listOf(
        "نان و خواربار",
        "کافه و نوشیدنی",
        "کتاب و نوشت‌افزار",
        "میوه و سبزی"
    )

    val slots: List<OpenSlotOffer> = listOf(
        OpenSlotOffer(
            id = "slot-bakery-1",
            shopName = "نانوایی نمونه آفتاب",
            serviceTitle = "تحویل سریع سبد صبحانه تازه",
            moduleId = "shop_discounts",
            interestCategory = "نان و خواربار",
            distanceLabel = "۲۰۰ متر (نمایشی)",
            timeWindow = "امروز ۱۰:۳۰ تا ۱۲:۰۰ (نمایشی)",
            openSeats = 3,
            terms = "فقط برای نمایش؛ هیچ نوبتی رزرو نمی‌شود و هیچ داده‌ای به مغازه نمی‌رود."
        ),
        OpenSlotOffer(
            id = "slot-cafe-1",
            shopName = "کافه نمونه سرو",
            serviceTitle = "میز آرام مطالعه و عصرانه",
            moduleId = "shop_discounts",
            interestCategory = "کافه و نوشیدنی",
            distanceLabel = "۱۸۰ متر (نمایشی)",
            timeWindow = "امروز ۱۶:۰۰ تا ۱۸:۳۰ (نمایشی)",
            openSeats = 2,
            terms = "شرایط نمایشی: بدون پیش‌پرداخت و فقط با حضور اختیاری کاربر."
        ),
        OpenSlotOffer(
            id = "slot-books-1",
            shopName = "کتاب‌فروشی نمونه برگ",
            serviceTitle = "معرفی و تحویل کتاب منتخب هفته",
            moduleId = "group_buying",
            interestCategory = "کتاب و نوشت‌افزار",
            distanceLabel = "۴۲۰ متر (نمایشی)",
            timeWindow = "امروز ۱۷:۳۰ تا ۱۹:۰۰ (نمایشی)",
            openSeats = 4,
            terms = "نوبت نمونه نمایشی؛ بدون تعهد خرید یا ارسال اطلاعات."
        ),
        OpenSlotOffer(
            id = "slot-fruit-1",
            shopName = "میوه‌فروشی نمونه باغ",
            serviceTitle = "سبد آماده میوه فصل",
            moduleId = "shop_discounts",
            interestCategory = "میوه و سبزی",
            distanceLabel = "۳۰۰ متر (نمایشی)",
            timeWindow = "امروز ۱۸:۰۰ تا ۱۹:۳۰ (نمایشی)",
            openSeats = 5,
            terms = "نمایشی و محلی؛ لغو یا تغییر در هر زمان بدون هزینه."
        )
    )
}

/** Pure filtering logic for "ظرفیت خالی امروز". */
object OpenSlotsOps {
    fun filterSlots(
        allSlots: List<OpenSlotOffer>,
        enabledModuleIds: Set<String>,
        selectedInterests: Set<String>
    ): List<OpenSlotOffer> {
        if (enabledModuleIds.isEmpty() || selectedInterests.isEmpty()) return emptyList()
        return allSlots.filter { slot ->
            slot.openSeats > 0 &&
                slot.moduleId in enabledModuleIds &&
                slot.interestCategory in selectedInterests
        }
    }

    fun parseInterestLabelsFromWeekPrefs(raw: String?): Set<String> =
        raw.orEmpty()
            .split('\u001E')
            .mapNotNull { record ->
                val parts = record.split('\u001F')
                if (parts.size >= 2 && parts[1].isNotBlank()) parts[1].trim() else null
            }
            .toSet()

    fun toggleInterest(current: Set<String>, label: String): Set<String> =
        if (label in current) current - label else current + label
}

/** Local-only reader for enabled sections and user-chosen interests. Zero writes to other modules. */
object LocalOpenSlotsStore {
    private const val PREFS_WEEK = "baios-my-week"

    fun enabledModuleIds(context: Context): Set<String> =
        ModuleStore.enabled(context)

    fun userInterests(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS_WEEK, Context.MODE_PRIVATE)
            .getString("user-interests", null)
        val parsed = OpenSlotsOps.parseInterestLabelsFromWeekPrefs(raw)
        return parsed.ifEmpty { OpenSlotsDemoCatalog.defaultInterests }
    }
}

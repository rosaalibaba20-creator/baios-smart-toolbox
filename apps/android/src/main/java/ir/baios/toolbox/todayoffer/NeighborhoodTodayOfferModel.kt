package ir.baios.toolbox.todayoffer

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom

/**
 * مدل داده یک پیشنهاد نمونه محله.
 * داده‌ها کاملاً محلی و نمایشی هستند و هیچ اتصال بیرونی، پرداخت یا پیام واقعی ندارند.
 */
data class NeighborhoodTodayOffer(
    val id: String,
    val title: String,
    val shopName: String,
    val category: String,
    val benefit: String,
    val condition: String,
    val room: AppRoom,
    val emoji: String,
    val details: String,
    val isDemo: Boolean = true
)

/**
 * کاتالوگ پیشنهادهای نمونه محله با تفکیک دقیق پیشنهادهای زندگی شخصی و کسب‌وکار هوشمند.
 */
object NeighborhoodTodayOfferCatalog {

    const val DEMO_LABEL = "نمایشی"
    const val DEMO_DISCLAIMER = "داده‌ها کاملاً محلی و نمایشی روی همین گوشی هستند؛ بدون پیام یا پرداخت واقعی."

    val LIFE_OFFERS: List<NeighborhoodTodayOffer> = listOf(
        NeighborhoodTodayOffer(
            id = "life-bread-1",
            title = "تخفیف ساعات خلوت سنگک داغ",
            shopName = "نانوایی سنتی برکت محله",
            category = "نان و غلات",
            benefit = "۱۵٪ تخفیف ساعت خلوت",
            condition = "امروز تا ساعت ۱۷:۰۰",
            room = AppRoom.LIFE,
            emoji = "🥖",
            details = "نانوایی سنگک محله برای کاهش ازدحام عصر، در ساعات خلوت ظهر و بعدازظهر نان کنجدی را با تخفیف محلی ارائه می‌دهد."
        ),
        NeighborhoodTodayOffer(
            id = "life-fruit-2",
            title = "سبد سبزی و میوه تازه نوبرانه",
            shopName = "میوه و تره‌بار یاس",
            category = "میوه و تره‌بار",
            benefit = "یک بسته سبزی خوردن هدیه",
            condition = "عصر امروز ۱۶:۰۰ تا ۱۹:۰۰",
            room = AppRoom.LIFE,
            emoji = "🍎",
            details = "همراه با هر سبد خرید میوه فصل خانواده، یک بسته سبزی تازه پاک‌شده محلی به عنوان هدیه همسایگی تقدیم می‌شود."
        ),
        NeighborhoodTodayOffer(
            id = "life-cafe-3",
            title = "عصرانه و کتاب‌خوانی همسایه",
            shopName = "کافه کتاب محله",
            category = "کافه و دورهمی",
            benefit = "۲۰٪ تخفیف چای و کیک خانگی",
            condition = "از ساعت ۱۷:۳۰ به بعد",
            room = AppRoom.LIFE,
            emoji = "☕",
            details = "فضای دنج برای مطالعه و گفتگو با همسایگان؛ به همراه دمنوش‌های گیاهی سنتی و شیرینی‌های تازه محلی."
        ),
        NeighborhoodTodayOffer(
            id = "life-repair-4",
            title = "سرویس و ایمنی پکیج و رادیاتور",
            shopName = "خدمات فنی و تاسیسات امید",
            category = "خدمات فنی منزل",
            benefit = "بررسی و تست رایگان ایمنی گاز",
            condition = "ثبت نوبت تا ساعت ۲۰:۰۰",
            room = AppRoom.LIFE,
            emoji = "🔧",
            details = "بررسی نشتی، تنظیم فشار و هواگیری سیستم‌های گرمایشی توسط استادکار معتمد و هم‌محله‌ای با ضمانت کار."
        )
    )

    val BUSINESS_OFFERS: List<NeighborhoodTodayOffer> = listOf(
        NeighborhoodTodayOffer(
            id = "biz-bulk-1",
            title = "تأمین عمده حبوبات و برنج ایرانی",
            shopName = "پخش و بنکداری البرز محله",
            category = "تأمین مواد اولیه",
            benefit = "۸٪ تخفیف نقدی اصناف",
            condition = "تحویل رایگان در راسته بازار",
            room = AppRoom.BUSINESS,
            emoji = "🌾",
            details = "خرید مستقیم کیسه‌ای با نرخ همکاری برای رستوران‌ها، کترینگ‌ها و سوپرمارکت‌های محله بدون هزینه باربری."
        ),
        NeighborhoodTodayOffer(
            id = "biz-print-2",
            title = "چاپ فوری تراکت و بنر تخفیف مغازه",
            shopName = "چاپ دیجیتال و تابلوسازی مهر",
            category = "تبلیغات و چاپ",
            benefit = "طراحی قالب و سایزبندی رایگان",
            condition = "آماده‌سازی ۳ ساعته امروز",
            room = AppRoom.BUSINESS,
            emoji = "🖨️",
            details = "چاپ سریع تابلو، برچسب قیمت و بنرهای تبلیغاتی آغاز فصل برای همکاران کسب‌وکار با تحویل درب مغازه."
        ),
        NeighborhoodTodayOffer(
            id = "biz-courier-3",
            title = "پیک موتوری مشترک مغازه‌های راسته",
            shopName = "پیک محله همیار",
            category = "حمل‌ونقل و ارسال",
            benefit = "ارسال اول روز کاملاً رایگان",
            condition = "سراسر ساعات کاری امروز",
            room = AppRoom.BUSINESS,
            emoji = "🛵",
            details = "سرویس تجمیعی ارسال مرسولات مشتریان محلی با هزینه ثابت اقتصادی و پیگیری تحویل لحظه‌ای توسط سفیران آشنا."
        ),
        NeighborhoodTodayOffer(
            id = "biz-pack-4",
            title = "کارتن و پاکت دوستدار محیط‌زیست",
            shopName = "ملزومات بسته‌بندی رازی",
            category = "بسته‌بندی و مصرفی",
            benefit = "۱۲٪ تخفیف خرید تجمیعی اصناف",
            condition = "موجودی محدود ۵۰ بسته",
            room = AppRoom.BUSINESS,
            emoji = "📦",
            details = "پاکت‌های کرافت و کارتن‌های مقاوم چندلایه برای بسته‌بندی سفارشات فروشگاه‌های محله با چاپ برچسب نام مغازه."
        )
    )

    val ALL_OFFERS: List<NeighborhoodTodayOffer> = LIFE_OFFERS + BUSINESS_OFFERS

    /** دریافت پیشنهادها متناسب با اتاق انتخاب‌شده (شخصی یا کسب‌وکار) */
    fun offersFor(room: AppRoom): List<NeighborhoodTodayOffer> = when (room) {
        AppRoom.LIFE -> LIFE_OFFERS
        AppRoom.BUSINESS -> BUSINESS_OFFERS
    }

    /** جست‌وجو بر اساس شناسه پیشنهاد */
    fun findById(id: String): NeighborhoodTodayOffer? =
        ALL_OFFERS.firstOrNull { it.id == id }

    /** فیلتر کردن پیشنهادهای اتاق بر اساس عبارت جست‌وجو */
    fun filter(room: AppRoom, query: String): List<NeighborhoodTodayOffer> {
        val needle = query.trim().lowercase()
        val base = offersFor(room)
        if (needle.isBlank()) return base
        return base.filter {
            it.title.lowercase().contains(needle) ||
                it.shopName.lowercase().contains(needle) ||
                it.category.lowercase().contains(needle) ||
                it.benefit.lowercase().contains(needle)
        }
    }
}

/**
 * مدیریت ذخیره‌سازی محلی پیشنهادهای نشان‌شده در گوشی (بدون اتصال به سرور).
 */
object NeighborhoodTodayOfferStore {
    private const val PREFS_NAME = "baios-today-neighborhood-offer"
    private const val KEY_SAVED_IDS = "saved-offer-ids"

    fun toggle(current: Set<String>, id: String): Set<String> =
        if (id in current) current - id else current + id

    fun isSaved(savedIds: Set<String>, id: String): Boolean =
        id in savedIds

    fun loadSavedIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SAVED_IDS, emptySet()) ?: emptySet()
    }

    fun saveSavedIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_SAVED_IDS, ids)
            .apply()
    }
}

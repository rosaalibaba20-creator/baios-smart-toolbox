package ir.baios.toolbox.lifeorbit

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.SharedPrefsRoomStore
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * «دنیای زندگی من» — the life orbit restored into the unified app.
 * Ten life domains around the golden voice assistant, exactly as rosa
 * had them in the Smart Life Assistant: منظومه + کاشی‌ها, ماژول‌ها,
 * گزارش شبانه, اوقات شرعی و یادآورهای سالانه. Nothing here replaces an
 * existing section; every domain/module opens a section that already
 * exists in this app.
 */
enum class LifeRoute {
    VOICE, REMINDERS, CALENDAR, PROGRAM, SECOND_MEMORY, PLAN_DAY, MY_WEEK,
    WALLET, FINANCE, NEIGHBORHOOD, MODULES, NEEDS, GROUP_BUY, SLOTS, REVIEWS, GARDEN, SUBSCRIPTIONS, SETTINGS
}

/** چرخ‌دنده بالای خانه همیشه تنظیمات است؛ انتخاب مدل صدا آنجاست. */
val homeGearRoute: LifeRoute = LifeRoute.SETTINGS

data class LifeDomain(
    val id: String,
    val titleFa: String,
    val emoji: String,
    val descriptionFa: String,
    val colorHex: Long,
    val route: LifeRoute,
    val fullTitleFa: String = titleFa,
    val iconName: String = "",
    val subTitlesFa: List<String> = emptyList()
)

object LifeOrbitCatalog {
    /** The ten domains of «دنیای زندگی من» (۱۰ حوزه، یک خانه). */
    val domains: List<LifeDomain> = listOf(
        LifeDomain("daily", "روزمره", "📅", "برنامهٔ روز · یادآورها · کارهای من", 0xFF137E82, LifeRoute.REMINDERS, "مدیریت زندگی روزمره", "ic_domain_daily", listOf("برنامهٔ روز", "یادآورها", "کارهای من")),
        LifeDomain("innovation", "نوآوری", "💡", "دفتر ایده‌ها · مرور ایده‌ها", 0xFFA85E12, LifeRoute.SECOND_MEMORY, "نوآوری‌های متمایز", "ic_domain_ideas", listOf("دفتر ایده‌ها", "مرور ایده‌ها")),
        LifeDomain("money", "مالی", "💰", "دخل‌وخرج · بودجه · هدف پس‌انداز", 0xFF12866A, LifeRoute.WALLET, "اقتصاد و مدیریت مالی", "ic_domain_finance", listOf("دخل‌وخرج", "بودجه", "هدف پس‌انداز")),
        LifeDomain("health", "سلامت", "❤️", "عادت‌های تندرستی · فعالیت", 0xFFC33D50, LifeRoute.MY_WEEK, "سلامت و تندرستی", "ic_domain_health", listOf("عادت‌های تندرستی", "فعالیت")),
        LifeDomain("family", "خانواده", "👨‍👩‍👧", "قرارهای خانوادگی · یادآوری‌ها", 0xFF784CC0, LifeRoute.CALENDAR, "خانواده و روابط اجتماعی", "ic_domain_family", listOf("قرارهای خانوادگی", "یادآوری‌ها")),
        LifeDomain("learning", "آموزش", "📚", "مسیر یادگیری · درخت مهارت", 0xFF3964BD, LifeRoute.MODULES, "آموزش و رشد فردی", "ic_domain_learn", listOf("مسیر یادگیری", "درخت مهارت")),
        LifeDomain("work", "شغل", "💼", "پروژه‌ها · هدف‌های کاری", 0xFFB7522D, LifeRoute.PLAN_DAY, "شغل و کسب‌وکار", "ic_domain_work", listOf("پروژه‌ها", "هدف‌های کاری")),
        LifeDomain("home", "خانه", "🏠", "فهرست خرید · کارهای خانه", 0xFFA65D28, LifeRoute.NEIGHBORHOOD, "خانه و خدمات زندگی", "ic_domain_home", listOf("فهرست خرید", "کارهای خانه")),
        LifeDomain("ai", "هوش مصنوعی", "🤖", "گفت‌وگو با دستیار · راهنمای فرمان‌ها", 0xFF51437F, LifeRoute.VOICE, "هوش مصنوعی پیشرفته", "ic_domain_ai", listOf("گفت‌وگو با دستیار", "راهنمای فرمان‌ها")),
        LifeDomain("community", "جامعه", "🌍", "مشارکت اجتماعی · هدف‌ها", 0xFF137E94, LifeRoute.SLOTS, "مسئولیت اجتماعی و بهبود کیفیت زندگی", "ic_domain_society", listOf("مشارکت اجتماعی", "هدف‌ها"))
    )

    data class LifeModule(
        val id: String,
        val titleFa: String,
        val emoji: String,
        val descriptionFa: String,
        val colorHex: Long,
        val route: LifeRoute?,
        val active: Boolean = true
    )

    /** ماژول‌های زندگی: ۱۳ فعال و ۱ به‌زودی، همان فهرست روی گوشی رزا. */
    val modules: List<LifeModule> = listOf(
        LifeModule("smart-reminder", "یادآوری هوشمند", "📅", "یادآوری کارها و نوبت‌ها در زمان درست، با تکرار و ویرایش", 0xFF38BDF8, LifeRoute.REMINDERS),
        LifeModule("personal-memory", "حافظه شخصی", "💡", "نگهداری یادداشت‌ها و اطلاعات شخصی روی همین گوشی", 0xFFF59E0B, LifeRoute.SECOND_MEMORY),
        LifeModule("habits", "عادت‌سازی", "❤️", "ساختن و پیگیری عادت‌های روزانه با یادآوری و گزارش", 0xFFF43F5E, LifeRoute.PLAN_DAY),
        LifeModule("life-builder", "سازنده زندگی", "💼", "تبدیل هدف‌های بزرگ به مراحل کوچک و کارهای روزانه", 0xFFFB923C, LifeRoute.PLAN_DAY),
        LifeModule("finance", "دستیار مالی", "💰", "ثبت طلب، بدهی، درآمد و هزینه و دیدن گزارش ساده", 0xFF2DD4BF, LifeRoute.WALLET),
        LifeModule("smart-shopping", "خرید هوشمند", "🏠", "فهرست خرید صوتی با دسته‌بندی، قیمت و بودجه", 0xFFF59E0B, LifeRoute.NEEDS),
        LifeModule("opportunity-radar", "رادار فرصت‌ها", "🌍", "تعریف شرط هشدار قیمت و فرصت؛ بررسی خودکار بدون مزاحمت", 0xFF38BDF8, LifeRoute.SLOTS),
        LifeModule("health-lifestyle", "سلامت و سبک زندگی", "❤️", "پیگیری عادت‌های سبک زندگی مثل خواب و تحرک", 0xFFF43F5E, LifeRoute.MY_WEEK),
        LifeModule("personal-learning", "آموزش شخصی", "📚", "آموزش زبان با واژگان روزانه، مرور فاصله‌دار و آزمون کوتاه", 0xFF38BDF8, LifeRoute.MODULES),
        LifeModule("persian-talk", "مکالمه فارسی", "🤖", "گفت‌وگوی چندمرحله‌ای به فارسی برای ثبت و پیگیری کارها", 0xFF818CF8, LifeRoute.VOICE),
        LifeModule("personalize", "شخصی‌سازی", "👨‍👩‍👧", "تنظیم بسته‌ها و رفتار دستیار بر اساس سلیقه و نیاز شما", 0xFFA78BFA, LifeRoute.MODULES),
        LifeModule("notifications", "اعلان‌ها", "🔔", "نمایش اعلان یادآوری‌ها با عنوان واقعی و تنظیم‌های دلخواه", 0xFF818CF8, LifeRoute.REMINDERS),
        LifeModule("topics-messages", "موضوع‌ها و پیام‌ها", "✉️", "انتخاب موضوع‌های دلخواه و دریافت پیام مدیر فقط برای همان‌ها", 0xFF2DD4BF, LifeRoute.MODULES),
        LifeModule("ecosystem", "اتصال به اکوسیستم بایوس", "🤖", "اتصال آینده به اکوسیستم بایوس", 0xFF94A3B8, null, active = false)
    )


    enum class SubStatus(val labelFa: String) {
        BUILT("موجود"), PARTIAL("بخشی موجود"), SOON("به‌زودی")
    }

    data class Subcategory(
        val id: Int, val domainId: String, val titleFa: String, val iconName: String,
        val status: SubStatus, val descriptionFa: String, val route: LifeRoute?
    ) {
        val routeFa: String get() = routeLabelFa(route)
    }

    fun routeLabelFa(route: LifeRoute?): String = when (route) {
        LifeRoute.VOICE -> "دستیار صوتی"
        LifeRoute.REMINDERS -> "یادآورهای هوشمند"
        LifeRoute.CALENDAR -> "تقویم شمسی و مناسبت‌ها"
        LifeRoute.PROGRAM -> "برنامه و زمان‌بندی"
        LifeRoute.SECOND_MEMORY -> "حافظه دوم انسان"
        LifeRoute.PLAN_DAY -> "امروزم را بچین"
        LifeRoute.MY_WEEK -> "هفته من و تندرستی"
        LifeRoute.WALLET -> "کیف پول و کیف عضویت"
        LifeRoute.FINANCE -> "صندوق مالی (شخصی و کسب‌وکار)"
        LifeRoute.NEIGHBORHOOD -> "محله من"
        LifeRoute.MODULES -> "ماژول‌ها و انتخاب بخش‌ها"
        LifeRoute.NEEDS -> "اعلام نیاز و فهرست خرید"
        LifeRoute.GROUP_BUY -> "خرید گروهی محله"
        LifeRoute.SLOTS -> "ظرفیت خالی و رادار"
        LifeRoute.REVIEWS -> "امتیاز و نظر مغازه"
        LifeRoute.GARDEN -> "باغ روابط انسانی (حوزه خانواده)"
        LifeRoute.SUBSCRIPTIONS -> "مدیر اشتراک‌ها"
        LifeRoute.SETTINGS -> "تنظیمات و حالت شب"
        null -> "هنوز ساخته نشده (به‌زودی)"
    }

    /** لایه دوم واقعی: ۱۰۰ زیرمجموعه با آیکون‌های طراحی‌شده رزا و وضعیت صادقانه. */
    val subcategories: List<Subcategory> = listOf(
        Subcategory(1, "daily", "مدیر هوشمند روز", "ic_sub_001", SubStatus.BUILT, "موجود — مدیر هوشمند روز (۱۱٫۵)", LifeRoute.VOICE),
        Subcategory(2, "daily", "گزارش صبحگاهی", "ic_sub_002", SubStatus.BUILT, "موجود — گزارش صبحگاهی (۱۱٫۵)", LifeRoute.VOICE),
        Subcategory(3, "daily", "حافظه دوم انسان", "ic_sub_003", SubStatus.BUILT, "موجود — تکمیل حافظه دوم (۱۱٫۶)", LifeRoute.SECOND_MEMORY),
        Subcategory(4, "daily", "صندوق ورودی زندگی", "ic_sub_004", SubStatus.BUILT, "موجود — صندوق ورودی زندگی (۱۱٫۶)", LifeRoute.SECOND_MEMORY),
        Subcategory(5, "daily", "یادآوری موقعیت‌محور", "ic_sub_005", SubStatus.SOON, "به‌زودی", null),
        Subcategory(6, "daily", "مدیر کارهای فراموش‌شده", "ic_sub_006", SubStatus.BUILT, "موجود — مدیر کارهای فراموش‌شده (۱۱٫۶)", LifeRoute.VOICE),
        Subcategory(7, "daily", "دستیار تصمیم‌گیری", "ic_sub_007", SubStatus.SOON, "به‌زودی", null),
        Subcategory(8, "daily", "برنامه‌ریزی تطبیقی", "ic_sub_008", SubStatus.SOON, "به‌زودی", null),
        Subcategory(9, "daily", "مدیر زمان‌های مرده", "ic_sub_009", SubStatus.SOON, "به‌زودی", null),
        Subcategory(10, "daily", "گزارش شبانه زندگی", "ic_sub_010", SubStatus.BUILT, "موجود — گزارش شبانه (۱۱٫۵)", LifeRoute.VOICE),
        Subcategory(11, "innovation", "دوقلوی دیجیتال انسان", "ic_sub_011", SubStatus.SOON, "به‌زودی", null),
        Subcategory(12, "innovation", "شبیه‌ساز آینده زندگی", "ic_sub_012", SubStatus.SOON, "به‌زودی", null),
        Subcategory(13, "innovation", "هیئت مشاوران شخصی", "ic_sub_013", SubStatus.SOON, "به‌زودی", null),
        Subcategory(14, "innovation", "ماشین زمان زندگی", "ic_sub_014", SubStatus.SOON, "به‌زودی", null),
        Subcategory(15, "innovation", "رادار فرصت‌های زندگی", "ic_sub_015", SubStatus.PARTIAL, "بخشی موجود — زیرساخت رادار هست، بررسی خودکار غیرفعال است", LifeRoute.SLOTS),
        Subcategory(16, "innovation", "میراث دیجیتال انسان", "ic_sub_016", SubStatus.SOON, "به‌زودی", null),
        Subcategory(17, "innovation", "بازی زندگی واقعی", "ic_sub_017", SubStatus.SOON, "به‌زودی", null),
        Subcategory(18, "innovation", "موتور کشف استعداد", "ic_sub_018", SubStatus.SOON, "به‌زودی", null),
        Subcategory(19, "innovation", "سیستم هشدار فرصت ازدست‌رفته", "ic_sub_019", SubStatus.SOON, "به‌زودی", null),
        Subcategory(20, "innovation", "دستیار پیش‌دستانه", "ic_sub_020", SubStatus.SOON, "به‌زودی", null),
        Subcategory(21, "money", "مدیر مالی شخصی", "ic_sub_021", SubStatus.BUILT, "موجود — صندوق مالی محلی، جدول طلب و بدهی و گزارش «پولم کجا رفت؟»", LifeRoute.FINANCE),
        Subcategory(22, "money", "شکارچی هزینه‌های پنهان", "ic_sub_022", SubStatus.SOON, "به‌زودی", null),
        Subcategory(23, "money", "دستیار خرید هوشمند", "ic_sub_023", SubStatus.PARTIAL, "بخشی موجود — فهرست خرید، بدون مقایسه قیمت", LifeRoute.NEEDS),
        Subcategory(24, "money", "مدیر اشتراک‌ها", "ic_sub_024", SubStatus.BUILT, "موجود — ثبت محلی اشتراک، جمع ماهانه و تمدید شمسی روی گوشی", LifeRoute.SUBSCRIPTIONS),
        Subcategory(25, "money", "برنامه‌ریز پس‌انداز", "ic_sub_025", SubStatus.PARTIAL, "بخشی موجود — ثبت درآمد و هزینه در صندوق مالی، بدون هدف پس‌انداز خودکار", LifeRoute.FINANCE),
        Subcategory(26, "money", "مدیر اقساط و بدهی‌ها", "ic_sub_026", SubStatus.PARTIAL, "بخشی موجود — جدول طلب و بدهی در صندوق مالی، بدون اقساط سررسیدی", LifeRoute.FINANCE),
        Subcategory(27, "money", "شبیه‌ساز تصمیمات مالی", "ic_sub_027", SubStatus.SOON, "به‌زودی", null),
        Subcategory(28, "money", "کشف منابع درآمد جدید", "ic_sub_028", SubStatus.SOON, "به‌زودی", null),
        Subcategory(29, "money", "دستیار مقابله با کلاهبرداری", "ic_sub_029", SubStatus.SOON, "به‌زودی", null),
        Subcategory(30, "money", "مدیر اقتصاد خانواده", "ic_sub_030", SubStatus.SOON, "به‌زودی", null),
        Subcategory(31, "health", "پرونده سلامت شخصی", "ic_sub_031", SubStatus.PARTIAL, "بخشی موجود — ثبت آب، وعده و وزن", LifeRoute.MY_WEEK),
        Subcategory(32, "health", "مدیر داروها", "ic_sub_032", SubStatus.SOON, "به‌زودی", null),
        Subcategory(33, "health", "مربی خواب", "ic_sub_033", SubStatus.SOON, "به‌زودی", null),
        Subcategory(34, "health", "مربی تغذیه", "ic_sub_034", SubStatus.PARTIAL, "بخشی موجود — ثبت وعده غذایی", LifeRoute.MY_WEEK),
        Subcategory(35, "health", "مربی فعالیت بدنی", "ic_sub_035", SubStatus.PARTIAL, "بخشی موجود — عادت‌ها", LifeRoute.MY_WEEK),
        Subcategory(36, "health", "دفترچه احساسات", "ic_sub_036", SubStatus.SOON, "به‌زودی", null),
        Subcategory(37, "health", "دستیار مدیریت استرس", "ic_sub_037", SubStatus.SOON, "به‌زودی", null),
        Subcategory(38, "health", "مدیر مراقبت‌های پیشگیرانه", "ic_sub_038", SubStatus.PARTIAL, "بخشی موجود — یادآور سالانه تقویم", LifeRoute.CALENDAR),
        Subcategory(39, "health", "دستیار مراقبت از سالمندان", "ic_sub_039", SubStatus.SOON, "به‌زودی", null),
        Subcategory(40, "health", "همراه مراجعه به پزشک", "ic_sub_040", SubStatus.SOON, "به‌زودی", null),
        Subcategory(41, "family", "دستیار مشترک خانواده", "ic_sub_041", SubStatus.PARTIAL, "بخشی موجود — مناسبت‌های خانواده", LifeRoute.MODULES),
        Subcategory(42, "family", "مدیر مناسبت‌ها", "ic_sub_042", SubStatus.BUILT, "موجود — مناسبت‌ها و یادآور سالانه تقویم", LifeRoute.CALENDAR),
        Subcategory(43, "family", "پیشنهاددهنده هدیه", "ic_sub_043", SubStatus.SOON, "به‌زودی", null),
        Subcategory(44, "family", "مربی فرزندپروری", "ic_sub_044", SubStatus.SOON, "به‌زودی", null),
        Subcategory(45, "family", "مدیر آموزش فرزندان", "ic_sub_045", SubStatus.SOON, "به‌زودی", null),
        Subcategory(46, "family", "دستیار حل اختلاف", "ic_sub_046", SubStatus.SOON, "به‌زودی", null),
        Subcategory(47, "family", "برنامه‌ریز تفریح خانوادگی", "ic_sub_047", SubStatus.SOON, "به‌زودی", null),
        Subcategory(48, "family", "دفتر خاطرات خانوادگی", "ic_sub_048", SubStatus.PARTIAL, "بخشی موجود — حافظه شخصی", LifeRoute.SECOND_MEMORY),
        Subcategory(49, "family", "مدیر روابط اجتماعی", "ic_sub_049", SubStatus.BUILT, "موجود — باغ روابط انسانی، حداکثر پنج نفر و یادآوری اختیاری", LifeRoute.GARDEN),
        Subcategory(50, "family", "دستیار شرایط اضطراری خانواده", "ic_sub_050", SubStatus.SOON, "به‌زودی", null),
        Subcategory(51, "learning", "معلم خصوصی هوشمند", "ic_sub_051", SubStatus.PARTIAL, "بخشی موجود — آموزش و مرور کلمه", LifeRoute.MODULES),
        Subcategory(52, "learning", "دانشگاه شخصی", "ic_sub_052", SubStatus.SOON, "به‌زودی", null),
        Subcategory(53, "learning", "مربی زبان خارجی", "ic_sub_053", SubStatus.PARTIAL, "بخشی موجود — بانک کلمه انگلیسی و آزمون", LifeRoute.MODULES),
        Subcategory(54, "learning", "کتابخانه هوشمند", "ic_sub_054", SubStatus.SOON, "به‌زودی", null),
        Subcategory(55, "learning", "مربی حافظه", "ic_sub_055", SubStatus.BUILT, "موجود — مرور فاصله‌دار آموزش", LifeRoute.MODULES),
        Subcategory(56, "learning", "دستیار یادگیری پنج‌دقیقه‌ای", "ic_sub_056", SubStatus.PARTIAL, "بخشی موجود — کلمه روز در موضوع‌ها", LifeRoute.MODULES),
        Subcategory(57, "learning", "نقشه مهارت‌های فردی", "ic_sub_057", SubStatus.SOON, "به‌زودی", null),
        Subcategory(58, "learning", "مربی خلاقیت", "ic_sub_058", SubStatus.SOON, "به‌زودی", null),
        Subcategory(59, "learning", "آزمایشگاه مجازی یادگیری", "ic_sub_059", SubStatus.SOON, "به‌زودی", null),
        Subcategory(60, "learning", "مربی تحقق اهداف", "ic_sub_060", SubStatus.PARTIAL, "بخشی موجود — برنامه‌ساز زندگی پس از تأیید کاربر", LifeRoute.PLAN_DAY),
        Subcategory(61, "work", "مدیر مسیر شغلی", "ic_sub_061", SubStatus.SOON, "به‌زودی", null),
        Subcategory(62, "work", "شکارچی فرصت شغلی", "ic_sub_062", SubStatus.SOON, "به‌زودی", null),
        Subcategory(63, "work", "سازنده رزومه هوشمند", "ic_sub_063", SubStatus.SOON, "به‌زودی", null),
        Subcategory(64, "work", "شبیه‌ساز مصاحبه", "ic_sub_064", SubStatus.SOON, "به‌زودی", null),
        Subcategory(65, "work", "دستیار راه‌اندازی کسب‌وکار", "ic_sub_065", SubStatus.SOON, "به‌زودی", null),
        Subcategory(66, "work", "مشاور کسب‌وکار خانگی", "ic_sub_066", SubStatus.SOON, "به‌زودی", null),
        Subcategory(67, "work", "مدیر پروژه شخصی", "ic_sub_067", SubStatus.PARTIAL, "بخشی موجود — برنامه و یادآورها", LifeRoute.PLAN_DAY),
        Subcategory(68, "work", "منشی هوشمند", "ic_sub_068", SubStatus.PARTIAL, "بخشی موجود — یادآور و پیام‌های موضوعی", LifeRoute.MODULES),
        Subcategory(69, "work", "کارمند دیجیتال شخصی", "ic_sub_069", SubStatus.SOON, "به‌زودی", null),
        Subcategory(70, "work", "موتور کشف ایده‌های تجاری", "ic_sub_070", SubStatus.PARTIAL, "بخشی موجود — زیرساخت رادار، بررسی خودکار غیرفعال", LifeRoute.SLOTS),
        Subcategory(71, "home", "مدیر موجودی خانه", "ic_sub_071", SubStatus.PARTIAL, "بخشی موجود — فهرست خرید", LifeRoute.NEEDS),
        Subcategory(72, "home", "آشپز هوشمند", "ic_sub_072", SubStatus.SOON, "به‌زودی", null),
        Subcategory(73, "home", "مدیر تاریخ انقضا", "ic_sub_073", SubStatus.SOON, "به‌زودی", null),
        Subcategory(74, "home", "مدیر تعمیرات منزل", "ic_sub_074", SubStatus.SOON, "به‌زودی", null),
        Subcategory(75, "home", "مدیر مصرف انرژی", "ic_sub_075", SubStatus.SOON, "به‌زودی", null),
        Subcategory(76, "home", "دستیار خرید محلی", "ic_sub_076", SubStatus.PARTIAL, "بخشی موجود — فهرست خرید، بدون یافتن کالا/خدمت", LifeRoute.NEEDS),
        Subcategory(77, "home", "مدیر خودرو", "ic_sub_077", SubStatus.SOON, "به‌زودی", null),
        Subcategory(78, "home", "برنامه‌ریز سفر", "ic_sub_078", SubStatus.SOON, "به‌زودی", null),
        Subcategory(79, "home", "دستیار امور اداری", "ic_sub_079", SubStatus.SOON, "به‌زودی", null),
        Subcategory(80, "home", "مدیر اسناد و ضمانت‌نامه‌ها", "ic_sub_080", SubStatus.SOON, "به‌زودی", null),
        Subcategory(81, "ai", "دستیار صوتی طبیعی", "ic_sub_081", SubStatus.PARTIAL, "بخشی موجود — گفتار فارسی پایه، نه گفت‌وگوی پیوسته کامل", LifeRoute.VOICE),
        Subcategory(82, "ai", "دستیار بینایی", "ic_sub_082", SubStatus.SOON, "به‌زودی", null),
        Subcategory(83, "ai", "مترجم هم‌زمان", "ic_sub_083", SubStatus.SOON, "به‌زودی", null),
        Subcategory(84, "ai", "دستیار آفلاین", "ic_sub_084", SubStatus.BUILT, "موجود پایه — کارکردهای اصلی روی گوشی و بدون اینترنت", LifeRoute.VOICE),
        Subcategory(85, "ai", "انتخاب هوشمند مدل AI", "ic_sub_085", SubStatus.SOON, "به‌زودی", null),
        Subcategory(86, "ai", "حافظه چندلایه", "ic_sub_086", SubStatus.PARTIAL, "بخشی موجود — حافظه شخصی", LifeRoute.SECOND_MEMORY),
        Subcategory(87, "ai", "موتور خودکارسازی شخصی", "ic_sub_087", SubStatus.SOON, "به‌زودی", null),
        Subcategory(88, "ai", "بازارچه مهارت‌های دستیار", "ic_sub_088", SubStatus.SOON, "به‌زودی", null),
        Subcategory(89, "ai", "سازنده دستیار اختصاصی", "ic_sub_089", SubStatus.SOON, "به‌زودی", null),
        Subcategory(90, "ai", "موتور هماهنگی چندعاملی", "ic_sub_090", SubStatus.SOON, "به‌زودی", null),
        Subcategory(91, "community", "دستیار کاهش فقر", "ic_sub_091", SubStatus.SOON, "به‌زودی", null),
        Subcategory(92, "community", "دستیار دسترس‌پذیری", "ic_sub_092", SubStatus.SOON, "به‌زودی", null),
        Subcategory(93, "community", "همراه سالمندان", "ic_sub_093", SubStatus.SOON, "به‌زودی", null),
        Subcategory(94, "community", "دستیار حقوق شهروندی", "ic_sub_094", SubStatus.SOON, "به‌زودی", null),
        Subcategory(95, "community", "رادار حمایت‌های اجتماعی", "ic_sub_095", SubStatus.SOON, "به‌زودی", null),
        Subcategory(96, "community", "مدیر فعالیت‌های داوطلبانه", "ic_sub_096", SubStatus.SOON, "به‌زودی", null),
        Subcategory(97, "community", "بانک مهارت‌های اجتماعی", "ic_sub_097", SubStatus.SOON, "به‌زودی", null),
        Subcategory(98, "community", "سپر حریم خصوصی", "ic_sub_098", SubStatus.PARTIAL, "بخشی موجود — داده روی گوشی و پشتیبان رمزنگاری‌شده", LifeRoute.MODULES),
        Subcategory(99, "community", "نگهبان امنیت دیجیتال", "ic_sub_099", SubStatus.SOON, "به‌زودی", null),
        Subcategory(100, "community", "داشبورد کیفیت زندگی", "ic_sub_100", SubStatus.PARTIAL, "بخشی موجود — داشبورد خانه، بدون ارزیابی کیفیت زندگی", LifeRoute.PLAN_DAY)
    )

    /**
     * Rosa-approved 10/7 split: personal shows all ten domains; business
     * shows the seven shared concepts. Health, family and home stay
     * personal-only. A shared tile means a shared concept, never shared
     * data: layer two and every opened route keep the active room.
     */
    val personalDomainIds: List<String> = domains.map { it.id }
    val businessDomainIds: List<String> =
        listOf("daily", "work", "money", "innovation", "learning", "ai", "community")

    fun domainsFor(room: AppRoom): List<LifeDomain> =
        (if (room == AppRoom.BUSINESS) businessDomainIds else personalDomainIds)
            .mapNotNull { domainById(it) }

    /** Work items that belong to only one room; all other shared domains adapt layer two. */
    private val personalOnlySubcategoryIds = setOf(61, 62, 63, 64)
    private val businessOnlySubcategoryIds = setOf(65, 66, 68, 70)

    /** Business layer-two wording for shared domains; icons/routes/status stay unchanged. */
    private val businessSubcategoryTitlesFa: Map<Int, String> = mapOf(
        1 to "مدیر روز مغازه", 2 to "گزارش صبحگاهی مغازه", 3 to "حافظه کسب‌وکار",
        4 to "صندوق ورودی مغازه", 5 to "یادآوری موقعیت‌محور کسب‌وکار",
        6 to "مدیر تعهدات و پیگیری مشتری", 7 to "دستیار تصمیم‌گیری کسب‌وکار",
        8 to "برنامه‌ریزی تطبیقی مغازه", 9 to "مدیر زمان‌های خالی مغازه",
        10 to "گزارش شبانه مغازه",
        11 to "دوقلوی دیجیتال مغازه", 12 to "شبیه‌ساز آینده بازار",
        13 to "هیئت مشاوران کسب‌وکار", 14 to "ماشین زمان کسب‌وکار",
        15 to "رادار فرصت بازار", 16 to "میراث دیجیتال کسب‌وکار",
        17 to "بازی رشد کسب‌وکار", 18 to "کشف استعداد تیم",
        19 to "هشدار فرصت ازدست‌رفته بازار", 20 to "دستیار پیش‌دستانه مغازه",
        21 to "مدیر مالی مغازه", 22 to "شکارچی هزینه‌های پنهان مغازه",
        23 to "دستیار خرید و تأمین", 24 to "مدیر اشتراک‌های کسب‌وکار",
        25 to "برنامه‌ریز سرمایه و ذخیره مغازه", 26 to "مدیر طلب و بدهی مشتری",
        27 to "شبیه‌ساز قیمت و سود", 28 to "کشف درآمد تازه مغازه",
        29 to "دستیار مقابله با کلاهبرداری کسب‌وکار", 30 to "مدیر اقتصاد کسب‌وکار",
        51 to "مربی فروش و مشتری", 52 to "دانشگاه کسب‌وکار",
        53 to "مربی زبان تجاری", 54 to "کتابخانه صنفی",
        55 to "مربی حافظه تیم", 56 to "یادگیری پنج‌دقیقه‌ای تیم",
        57 to "نقشه مهارت‌های تیم", 58 to "مربی خلاقیت کسب‌وکار",
        59 to "آزمایشگاه مجازی کسب‌وکار", 60 to "مربی تحقق اهداف فروش",
        67 to "مدیر پروژه کسب‌وکار", 69 to "کارمند دیجیتال کسب‌وکار",
        81 to "دستیار صوتی کسب‌وکار", 82 to "دستیار بینایی مغازه",
        83 to "مترجم هم‌زمان کسب‌وکار", 84 to "دستیار آفلاین مغازه",
        85 to "انتخاب هوشمند مدل AI کسب‌وکار", 86 to "حافظه چندلایه کسب‌وکار",
        87 to "موتور خودکارسازی کسب‌وکار", 88 to "بازارچه مهارت‌های کسب‌وکار",
        89 to "سازنده دستیار اختصاصی مغازه", 90 to "هماهنگی چندعاملی کسب‌وکار",
        91 to "مسئولیت اجتماعی مغازه", 92 to "دسترس‌پذیری مشتری",
        93 to "همراه سالمندان محله", 94 to "حقوق مشتری و کسب‌وکار",
        95 to "رادار حمایت محله", 96 to "کمپین مشترک محله",
        97 to "بانک مهارت همکاران", 98 to "سپر حریم خصوصی مشتری",
        99 to "نگهبان امنیت دیجیتال کسب‌وکار", 100 to "داشبورد اثر محله"
    )

    fun subcategoriesOf(domainId: String): List<Subcategory> =
        subcategories.filter { it.domainId == domainId }

    fun subcategoriesFor(domainId: String, room: AppRoom): List<Subcategory> {
        if (domainId !in (if (room == AppRoom.BUSINESS) businessDomainIds else personalDomainIds)) {
            return emptyList()
        }
        return subcategoriesOf(domainId)
            .filter { sub ->
                if (room == AppRoom.BUSINESS) sub.id !in personalOnlySubcategoryIds
                else sub.id !in businessOnlySubcategoryIds
            }
            .map { sub ->
                if (room == AppRoom.BUSINESS) {
                    businessSubcategoryTitlesFa[sub.id]?.let { title ->
                        sub.copy(
                            titleFa = title,
                            descriptionFa = sub.descriptionFa + " — لایه دوم کسب‌وکار، داده جدا از بخش شخصی"
                        )
                    } ?: sub
                } else sub
            }
    }

    fun domainById(domainId: String?): LifeDomain? =
        if (domainId == null) null else domains.firstOrNull { it.id == domainId }

    fun subcategoryById(subId: Int?): Subcategory? =
        if (subId == null) null else subcategories.firstOrNull { it.id == subId }

    fun statusCountsOf(domainId: String, room: AppRoom? = null): Triple<Int, Int, Int> {
        val list = if (room == null) subcategoriesOf(domainId) else subcategoriesFor(domainId, room)
        return Triple(
            list.count { it.status == SubStatus.BUILT },
            list.count { it.status == SubStatus.PARTIAL },
            list.count { it.status == SubStatus.SOON }
        )
    }

    val totalStatusCounts: Triple<Int, Int, Int>
        get() = Triple(
            subcategories.count { it.status == SubStatus.BUILT },
            subcategories.count { it.status == SubStatus.PARTIAL },
            subcategories.count { it.status == SubStatus.SOON }
        )

    val activeModuleCount: Int get() = modules.count { it.active }
    val soonModuleCount: Int get() = modules.count { !it.active }
}

/**
 * Pure Kotlin matcher for voice commands targeting «دنیای زندگی من» domains
 * and all 100 subcategories. Normalizes ZWNJ and Arabic ي/ك, and checks
 * longest subcategory title before domain title so specific requests win.
 */
object LifeOrbitVoiceMatcher {
    sealed interface Match {
        data class DomainMatch(val domain: LifeDomain) : Match
        data class SubcategoryMatch(
            val subcategory: LifeOrbitCatalog.Subcategory,
            val domain: LifeDomain
        ) : Match
    }

    private val sortedSubcategories: List<LifeOrbitCatalog.Subcategory> by lazy {
        LifeOrbitCatalog.subcategories.sortedByDescending { normalize(it.titleFa).length }
    }

    private val sortedDomains: List<LifeDomain> by lazy {
        LifeOrbitCatalog.domains.sortedByDescending {
            maxOf(normalize(it.fullTitleFa).length, normalize(it.titleFa).length)
        }
    }

    fun normalize(raw: String): String =
        raw.replace('\u200c', ' ')
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace(Regex("[؟?!.,،؛:«»\"'()\\-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun stripCommandAffixes(normalized: String): String {
        var s = normalized
        val prefixes = listOf(
            "بایوس ", "امید ", "لطفا ", "لطفاً ",
            "حوزه ", "زیرگروه ", "زیر گروه ", "بخش ", "صفحه "
        )
        var changed = true
        while (changed) {
            changed = false
            for (p in prefixes) {
                if (s.startsWith(p)) {
                    s = s.removePrefix(p).trim()
                    changed = true
                }
            }
        }
        val suffixes = listOf(
            " را باز کن", " رو باز کن", " باز کن",
            " را نشان بده", " رو نشان بده", " نشان بده",
            " نشون بده", " را باز", " را"
        )
        changed = true
        while (changed) {
            changed = false
            for (sf in suffixes) {
                if (s.endsWith(sf)) {
                    s = s.removeSuffix(sf).trim()
                    changed = true
                }
            }
        }
        return s
    }

    /** Flexible matcher used inside LifeOrbitActivity's in-page microphone. */
    fun match(heard: String): Match? {
        val text = normalize(heard)
        if (text.isBlank()) return null
        val core = stripCommandAffixes(text)
        val sub = sortedSubcategories.firstOrNull {
            val title = normalize(it.titleFa)
            core == title || title in text
        }
        if (sub != null) {
            val domain = LifeOrbitCatalog.domainById(sub.domainId) ?: return null
            return Match.SubcategoryMatch(sub, domain)
        }
        val domain = sortedDomains.firstOrNull {
            val full = normalize(it.fullTitleFa)
            val short = normalize(it.titleFa)
            core == full || core == short || full in text || short in text
        }
        return domain?.let { Match.DomainMatch(it) }
    }

    /** Strict matcher used as fallback inside global VoiceCommandParser. */
    fun matchGlobal(heard: String): Match? {
        val text = normalize(heard)
        if (text.isBlank()) return null
        val core = stripCommandAffixes(text)
        if (core.isBlank()) return null
        val sub = sortedSubcategories.firstOrNull {
            val title = normalize(it.titleFa)
            core == title
        }
        if (sub != null) {
            val domain = LifeOrbitCatalog.domainById(sub.domainId) ?: return null
            return Match.SubcategoryMatch(sub, domain)
        }
        val domain = sortedDomains.firstOrNull {
            val full = normalize(it.fullTitleFa)
            val short = normalize(it.titleFa)
            core == full || core == short
        }
        return domain?.let { Match.DomainMatch(it) }
    }
}


/** One full orbit revolution, as in rosa's original design (63 seconds). */
const val ORBIT_ROTATION_MS = 63_000
const val ORBIT_SHIFT_MS = 650
const val TILE_HEIGHT_DP = 168

fun orbitAngleDegrees(index: Int, rotationDegrees: Float, count: Int = 10): Double =
    -90.0 + index * (360.0 / count.coerceAtLeast(1)) + rotationDegrees

/** Shortest turn bringing planet [index] to the front (top). */
fun orbitRotationToFront(index: Int, currentRotation: Float, count: Int = 10): Float {
    val target = -index * (360f / count.coerceAtLeast(1))
    var delta = (target - currentRotation) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return currentRotation + delta
}

/** Greeting exactly as on rosa's phone: «بایوس · شب بخیر». */
fun lifeGreetingFa(hour: Int): String = when (hour) {
    in 5..11 -> "صبح بخیر"
    in 12..16 -> "روز بخیر"
    in 17..19 -> "عصر بخیر"
    else -> "شب بخیر"
}

/**
 * گزارش شبانه built only from real on-phone counts.
 * No invented numbers: every line comes from the caller's stores.
 */
object NightlyReport {
    fun build(
        doneToday: Int,
        openToday: Int,
        overdue: Int,
        tomorrowCount: Int,
        annualSoon: List<String>
    ): List<String> {
        val lines = mutableListOf<String>()
        lines += if (doneToday > 0) {
            "امروز ${fa(doneToday)} مورد انجام‌شده ثبت شده است."
        } else {
            "امروز مورد انجام‌شده‌ای ثبت نشده است."
        }
        lines += if (openToday == 0 && overdue == 0) {
            "چیزی از برنامه امروز باز نمانده است؛ آفرین."
        } else {
            "از برنامه امروز ${fa(openToday)} مورد باز و ${fa(overdue)} مورد عقب‌افتاده مانده است."
        }
        lines += if (tomorrowCount > 0) {
            "برای فردا ${fa(tomorrowCount)} مورد ثبت شده است."
        } else {
            "برای فردا موردی ثبت نشده است."
        }
        annualSoon.take(3).forEach { lines += "مناسبت نزدیک: $it" }
        lines += "با صدا هم بپرسید: «گزارش صبحگاهی»، «مدیر روز»، «کارهای فراموش‌شده» یا «صندوق ورودی رو نشون بده»."
        return lines
    }

    fun fa(n: Int): String = n.toString().map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")
}

/** Prayer times (اوقات شرعی), Tehran/Iran method, computed offline on the phone. */
data class PrayerCity(val nameFa: String, val latitude: Double, val longitude: Double)

data class PrayerDay(
    val fajr: Int, val sunrise: Int, val dhuhr: Int,
    val asr: Int, val maghrib: Int, val isha: Int
) {
    fun rowsFa(): List<Pair<String, String>> = listOf(
        "اذان صبح" to formatFa(fajr),
        "طلوع آفتاب" to formatFa(sunrise),
        "اذان ظهر" to formatFa(dhuhr),
        "عصر" to formatFa(asr),
        "اذان مغرب" to formatFa(maghrib),
        "عشا" to formatFa(isha)
    )

    companion object {
        fun formatFa(minutes: Int): String {
            val m = ((minutes % 1440) + 1440) % 1440
            val raw = "%d:%02d".format(m / 60, m % 60)
            return raw.map { ch -> if (ch in '0'..'9') '۰' + (ch - '0') else ch }.joinToString("")
        }
    }
}

object PrayerTimes {
    /** Hamedan first — rosa's city — then other cities for «انتخاب شهر». */
    val cities: List<PrayerCity> = listOf(
        PrayerCity("همدان", 34.80, 48.51),
        PrayerCity("تهران", 35.69, 51.39),
        PrayerCity("مشهد", 36.30, 59.61),
        PrayerCity("اصفهان", 32.65, 51.67),
        PrayerCity("شیراز", 29.59, 52.58),
        PrayerCity("تبریز", 38.08, 46.29),
        PrayerCity("قم", 34.64, 50.88),
        PrayerCity("کرمانشاه", 34.31, 47.07)
    )

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return (day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045).toDouble()
    }

    /**
     * Iran method angles: fajr 17.7°, maghrib 4.5°, isha 14°.
     * Verified against rosa's phone for Hamedan, ۴ دی ۱۴۰۵:
     * ۵:۵۲، ۷:۲۱، ۱۲:۱۶، ۱۴:۵۳، ۱۷:۳۱، ۱۸:۲۱.
     */
    fun compute(year: Int, month: Int, day: Int, city: PrayerCity, timeZoneHours: Double = 3.5): PrayerDay {
        val d = julianDay(year, month, day) - 2451545.0
        val g = Math.toRadians(((357.529 + 0.98560028 * d) % 360 + 360) % 360)
        val q = ((280.459 + 0.98564736 * d) % 360 + 360) % 360
        val l = Math.toRadians(((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360 + 360) % 360)
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = ((Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15) % 24 + 24) % 24
        val decl = asin(sin(e) * sin(l))
        var eqT = q / 15 - ra
        if (eqT > 12) eqT -= 24
        if (eqT < -12) eqT += 24
        val dhuhr = 12 + timeZoneHours - city.longitude / 15 - eqT
        val phi = Math.toRadians(city.latitude)

        fun hourAngle(angleDeg: Double): Double {
            val cosH = (-sin(Math.toRadians(angleDeg)) - sin(phi) * sin(decl)) /
                (cos(phi) * cos(decl))
            return Math.toDegrees(acos(cosH.coerceIn(-1.0, 1.0))) / 15
        }

        val asrAltitude = Math.toDegrees(atan(1.0 / (1.0 + tan(abs(phi - decl)))))
        val asrCosH = (sin(Math.toRadians(asrAltitude)) - sin(phi) * sin(decl)) /
            (cos(phi) * cos(decl))
        val asr = dhuhr + Math.toDegrees(acos(asrCosH.coerceIn(-1.0, 1.0))) / 15

        fun minutes(hours: Double): Int = (hours * 60).roundToInt()
        return PrayerDay(
            fajr = minutes(dhuhr - hourAngle(17.7)),
            sunrise = minutes(dhuhr - hourAngle(0.833)),
            dhuhr = minutes(dhuhr),
            asr = minutes(asr),
            maghrib = minutes(dhuhr + hourAngle(4.5)),
            isha = minutes(dhuhr + hourAngle(14.0))
        )
    }

    fun today(city: PrayerCity): PrayerDay {
        val cal = Calendar.getInstance()
        return compute(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            city
        )
    }
}

/** یادآورهای تقویمی سالانه: روز تولد، سالگرد ازدواج یا مناسبت دلخواه. */
enum class AnnualKind(val id: String, val titleFa: String) {
    BIRTHDAY("birthday", "روز تولد"),
    ANNIVERSARY("anniversary", "سالگرد ازدواج"),
    CUSTOM("custom", "دلخواه");

    companion object {
        fun fromId(id: String): AnnualKind = entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

data class AnnualReminder(
    val id: String,
    val room: AppRoom,
    val kind: AnnualKind,
    val name: String,
    val month: Int,
    val day: Int,
    val year: Int?,
    val remindDaysBefore: Int
) {
    val roomLabel: String get() = room.titleFa
    val dateLabelFa: String
        get() {
            val monthName = JalaliCalendar.monthNamesFa.getOrElse(month - 1) { "" }
            val base = "${NightlyReport.fa(day)} $monthName"
            return if (year != null) "$base ${NightlyReport.fa(year)}" else base
        }
    val remindLabelFa: String
        get() = when (remindDaysBefore) {
            0 -> "همان روز"
            1 -> "۱ روز قبل"
            else -> "${NightlyReport.fa(remindDaysBefore)} روز قبل"
        }
}

fun AppRoom.annualStorageName(): String = "baios-annual-reminders-${this.id}"

object AnnualReminderOps {
    /** Next occurrence on/after [today]; اسفند ۳۰ in a non-leap year falls back to ۲۹. */
    fun nextOccurrence(item: AnnualReminder, today: JalaliDate): JalaliDate {
        fun candidate(year: Int): JalaliDate {
            val maxDay = JalaliCalendar.daysInMonth(year, item.month)
            return JalaliDate(year, item.month, minOf(item.day, maxDay))
        }
        val thisYear = candidate(today.year)
        return if (thisYear >= today) thisYear else candidate(today.year + 1)
    }

    fun daysUntil(item: AnnualReminder, today: JalaliDate): Int {
        fun ordinal(date: JalaliDate): Int {
            var sum = 0
            for (y in 1300 until date.year) sum += if (JalaliCalendar.isLeapYear(y)) 366 else 365
            for (m in 1 until date.month) sum += JalaliCalendar.daysInMonth(date.year, m)
            return sum + date.day
        }
        return ordinal(nextOccurrence(item, today)) - ordinal(today)
    }

    fun upcoming(
        items: List<AnnualReminder>,
        today: JalaliDate,
        withinDays: Int = 30
    ): List<Pair<AnnualReminder, Int>> =
        items.map { it to daysUntil(it, today) }
            .filter { it.second <= withinDays }
            .sortedBy { it.second }

    fun add(
        existing: List<AnnualReminder>,
        room: AppRoom,
        kind: AnnualKind,
        rawName: String,
        month: Int,
        day: Int,
        year: Int?,
        remindDaysBefore: Int,
        nextId: Int
    ): Pair<List<AnnualReminder>, AnnualReminder?> {
        val name = rawName.trim()
        if (name.isEmpty() || month !in 1..12) return existing to null
        val probeYear = year ?: 1404
        if (day !in 1..JalaliCalendar.daysInMonth(probeYear, month)) return existing to null
        if (remindDaysBefore !in listOf(0, 1, 3, 7)) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val item = AnnualReminder(
            id = "annual-${room.id}-$safeId",
            room = room, kind = kind, name = name,
            month = month, day = day, year = year,
            remindDaysBefore = remindDaysBefore
        )
        return (existing.filter { it.room == room } + item) to item
    }

    fun delete(
        existing: List<AnnualReminder>,
        room: AppRoom,
        itemId: String
    ): Pair<List<AnnualReminder>, Boolean> {
        val sameRoom = existing.filter { it.room == room }
        val updated = sameRoom.filterNot { it.id == itemId }
        return updated to (updated.size != sameRoom.size)
    }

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

    fun encode(items: List<AnnualReminder>, ownerRoom: AppRoom): String =
        items.filter { it.room == ownerRoom }.joinToString("\n") { item ->
            listOf(
                item.id, item.room.id, item.kind.id, item.name,
                item.month.toString(), item.day.toString(),
                item.year?.toString() ?: "", item.remindDaysBefore.toString()
            ).joinToString("|") { escape(it) }
        }

    fun decode(raw: String?, expectedRoom: AppRoom): List<AnnualReminder> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 8) return@mapNotNull null
            if (unescape(parts[1]) != expectedRoom.id) return@mapNotNull null
            val month = unescape(parts[4]).toIntOrNull() ?: return@mapNotNull null
            val day = unescape(parts[5]).toIntOrNull() ?: return@mapNotNull null
            if (month !in 1..12 || day !in 1..31) return@mapNotNull null
            AnnualReminder(
                id = unescape(parts[0]),
                room = expectedRoom,
                kind = AnnualKind.fromId(unescape(parts[2])),
                name = unescape(parts[3]),
                month = month,
                day = day,
                year = unescape(parts[6]).toIntOrNull(),
                remindDaysBefore = unescape(parts[7]).toIntOrNull() ?: 0
            )
        }
}

/** Isolated per-room annual-reminder store; life and business never share a file. */
class AnnualReminderStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyItems = "items"
    private val keyNextId = "next-id"

    fun items(room: AppRoom): List<AnnualReminder> =
        AnnualReminderOps.decode(storeFor(room).getString(keyItems), room)

    fun add(
        room: AppRoom, kind: AnnualKind, name: String,
        month: Int, day: Int, year: Int?, remindDaysBefore: Int
    ): AnnualReminder? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = AnnualReminderOps.add(
            items(room), room, kind, name, month, day, year, remindDaysBefore, nextId
        )
        if (created != null) {
            kv.putString(keyItems, AnnualReminderOps.encode(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun delete(room: AppRoom, itemId: String): Boolean {
        val (updated, changed) = AnnualReminderOps.delete(items(room), room, itemId)
        if (changed) storeFor(room).putString(keyItems, AnnualReminderOps.encode(updated, room))
        return changed
    }

    companion object {
        fun fromContext(context: Context): AnnualReminderStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.annualStorageName())
            }
            return AnnualReminderStore { room -> stores.getValue(room) }
        }
    }
}

package ir.baios.toolbox.shortcuts

import android.content.Context

/**
 * یک میانبر صفحه خانه شامل شناسه، عنوان فارسی، نماد، کنش و توضیح کوتاه.
 */
data class HomeShortcut(
    val id: String,
    val title: String,
    val emoji: String,
    val action: String,
    val description: String = ""
)

/**
 * مدل مدیریت میانبرهای صفحه خانه.
 * میانبرها فقط روی همان گوشی و در تنظیمات خصوصی (SharedPreferences) ذخیره می‌شوند؛
 * هیچ اتصال بیرونی، داده واقعی یا ارسال به سرور وجود ندارد.
 */
object HomeShortcutsModel {
    const val MAX_SHORTCUTS = 12
    private const val PREFS_NAME = "baios-home-shortcuts"
    private const val KEY_SHORTCUT_IDS = "selected-shortcut-ids"

    /** فهرست همه قابلیت‌های قابل انتخاب برای میانبرهای صفحه خانه */
    val ALL_CAPABILITIES: List<HomeShortcut> = listOf(
        HomeShortcut("plan_day", "امروزم را بچین", "🌅", "plan_day", "سه کار مهم امروز، ساده و روشن"),
        HomeShortcut("smart_reminder", "یادآور هوشمند", "⏰", "smart_reminder", "یادآور شمسی با فهم کار و تکرار"),
        HomeShortcut("second_memory", "حافظه دوم", "🧠", "second_memory", "یادداشت‌ها و حافظه انسان"),
        HomeShortcut("finance", "صندوق مالی", "💰", "finance", "مدیریت مالی شخصی و کسب‌وکار"),
        HomeShortcut("jalali_calendar", "تقویم شمسی", "📅", "jalali_calendar", "تقویم، روزهای تعطیل و اوقات شرعی"),
        HomeShortcut("wallet", "کیف پول", "👛", "wallet", "کیف عضویت، امتیازها و پیشنهادها"),
        HomeShortcut("open_slots", "ظرفیت خالی امروز", "🎟️", "open_slots", "فرصت‌های نزدیک و بدون مزاحمت"),
        HomeShortcut("my_week", "هفته من", "🌿", "my_week", "علاقه‌ها و انتخاب‌های خودت"),
        HomeShortcut("neighborhood", "محله من", "🏘️", "neighborhood", "بخش‌های محله و ارتباط همسایگی"),
        HomeShortcut("business_search", "جست‌وجوی کسب‌وکار", "🔍", "business_search", "کسب‌وکارهای محلی و نقشه"),
        HomeShortcut("groupbuy", "خرید گروهی", "🛒", "groupbuy", "خرید گروهی محله و اعلام نیاز"),
        HomeShortcut("reviews", "امتیاز و نظر مغازه", "⭐", "reviews", "امتیاز و بازخورد مغازه‌ها"),
        HomeShortcut("voice", "فرمان صوتی", "🎙", "voice", "دستیار صوتی امید"),
        HomeShortcut("cafe", "منوی سه‌بعدی کافه", "☕", "cafe", "منوی سه‌بعدی و نمایش میز"),
        HomeShortcut("simple_mode", "حالت ساده", "🌱", "simple_mode", "صفحه خلوت با فونت بزرگ"),
        HomeShortcut("onboarding", "آموزش شروع کار", "🧭", "onboarding", "راهنمای آشنایی با برنامه"),
        HomeShortcut("favorites", "علاقه‌مندی‌ها", "🌟", "favorites", "بخش‌های سنجاق‌شده و دسترسی سریع"),
        HomeShortcut("global_search", "جستجوی سراسری", "🔎", "global_search", "جستجو در همه ابزارها و بخش‌ها"),
        HomeShortcut("modules", "انتخاب بخش‌ها", "🧩", "modules", "مدیریت و فعال‌سازی ماژول‌ها"),
        HomeShortcut("tree", "درخت زندگی", "🌳", "tree", "ثبت شاخه، هدف و عادت"),
        HomeShortcut("garden", "باغ روابط", "🌺", "garden", "ارتباط با اطرافیان و دوستان"),
        HomeShortcut("inbox", "صندوق ورودی زندگی", "📥", "inbox", "کارهای فراموش‌شده و تعهدات"),
        HomeShortcut("nightly", "گزارش شبانه", "🌙", "nightly", "جمع‌بندی کارهای امروز"),
        HomeShortcut("shop_mode", "حالت مغازه", "🏪", "shop_mode", "گزارش پایان روز مغازه"),
        HomeShortcut("settings", "تنظیمات", "⚙️", "settings", "تنظیمات برنامه و حالت شب")
    )

    /** میانبرهای پیش‌فرض در صورت عدم تنظیم قبلی توسط کاربر */
    val DEFAULT_SHORTCUT_IDS: List<String> = listOf(
        "plan_day", "smart_reminder", "second_memory", "finance"
    )

    val VALID_IDS: Set<String> = ALL_CAPABILITIES.map { it.id }.toSet()

    fun getShortcutById(id: String): HomeShortcut? =
        ALL_CAPABILITIES.firstOrNull { it.id == id }

    fun sanitize(ids: Collection<String>): List<String> =
        ids.map { it.trim() }
            .filter { it in VALID_IDS }
            .distinct()
            .take(MAX_SHORTCUTS)

    fun add(current: List<String>, id: String): List<String> {
        if (id !in VALID_IDS || id in current || current.size >= MAX_SHORTCUTS) return current
        return current + id
    }

    fun remove(current: List<String>, id: String): List<String> =
        current.filter { it != id }

    fun toggle(current: List<String>, id: String): List<String> =
        if (id in current) remove(current, id) else add(current, id)

    fun load(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_SHORTCUT_IDS)) {
            return DEFAULT_SHORTCUT_IDS
        }
        val raw = prefs.getString(KEY_SHORTCUT_IDS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return sanitize(raw.split(","))
    }

    fun save(context: Context, ids: List<String>) {
        val clean = sanitize(ids)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SHORTCUT_IDS, clean.joinToString(","))
            .apply()
    }
}

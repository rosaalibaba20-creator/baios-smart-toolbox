package ir.baios.toolbox.baiospage

/** وضعیت هر قابلیت در صفحه بایوس؛ هیچ قابلیتی پنهان یا حذف نمی‌شود. */
enum class BaiosStatus(val titleFa: String) {
    BUILT("موجود"), PARTIAL("بخشی موجود"), SOON("به‌زودی")
}

data class BaiosItem(
    val id: String,
    val title: String,
    val status: BaiosStatus,
    val routeFa: String,
    val action: String? = null
)

data class BaiosCategory(val title: String, val items: List<BaiosItem>)

/**
 * ممیزی ۲۸ دسامبر ۲۰۲۶: همه قابلیت‌های نسخه‌های قبل که در صفحه‌های
 * خانه، دستیار، برنامه و جعبه ابزار نیستند، اینجا دسته‌بندی و خلوت
 * نگه داشته می‌شوند تا دسته‌دسته به حسابشان برسیم.
 */
fun baiosCatalog(): List<BaiosCategory> = listOf(
    BaiosCategory("زندگی، حافظه و روز", listOf(
        BaiosItem("tree", "درخت زندگی", BaiosStatus.BUILT, "روی گوشی با ثبت شاخه، هدف و عادت و تأیید لمسی؛ از اینجا باز می‌شود", "tree"),
        BaiosItem("garden", "باغ روابط انسانی", BaiosStatus.SOON, "صفحه و اتصال به حوزه خانواده هنوز نیامده"),
        BaiosItem("second-memory", "حافظه دوم انسان", BaiosStatus.BUILT, "از اینجا باز می‌شود", "second_memory"),
        BaiosItem("plan-day", "امروزم را بچین", BaiosStatus.BUILT, "حلقه واقعی روی گوشی با پاسخ لمسی و گزارش پنج از هفت؛ از اینجا باز می‌شود", "plan_day"),
        BaiosItem("morning", "گزارش صبحگاهی و مدیر روز", BaiosStatus.PARTIAL, "از منظومه و دستیار صوتی در دسترس است", "orbit"),
        BaiosItem("inbox", "صندوق ورودی زندگی و کارهای فراموش‌شده", BaiosStatus.PARTIAL, "از حافظه دوم و دستیار صوتی در دسترس است", "second_memory"),
        BaiosItem("nightly", "گزارش شبانه", BaiosStatus.BUILT, "در دنیای زندگی من", "orbit")
    )),
    BaiosCategory("مالی، مغازه و باشگاه", listOf(
        BaiosItem("finance", "صندوق مالی، جدول طلب و بدهی، «پولم کجا رفت؟»", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا با گزارش ماهانه و جدول طلب و بدهی؛ از اینجا باز می‌شود", "finance"),
        BaiosItem("shop-mode", "حالت مغازه، گزارش پایان روز و تور نمونه مغازه", BaiosStatus.SOON, "اتاق کسب‌وکار هست؛ این سه بخش هنوز نه"),
        BaiosItem("deposit", "رسید واریز با تأیید مالک", BaiosStatus.BUILT, "روی گوشی و جدا از بخش شخصی، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "deposit"),
        BaiosItem("returning", "پیگیری مشتری برگشتی", BaiosStatus.SOON, "بدون ارسال خودکار؛ هنوز نیامده"),
        BaiosItem("deadline", "نگهبان مهلت و سررسیدها", BaiosStatus.SOON, "هنوز نیامده"),
        BaiosItem("checklist-club", "چک‌لیست نمونه و پل باشگاه", BaiosStatus.SOON, "هنوز نیامده"),
        BaiosItem("club", "باشگاه مشتریان", BaiosStatus.SOON, "کیف عضویت هست؛ باشگاه کامل هنوز راه نیفتاده", "wallet"),
        BaiosItem("wallet", "کیف پول و کیف عضویت", BaiosStatus.BUILT, "از اینجا باز می‌شود", "wallet")
    )),
    BaiosCategory("محله من", listOf(
        BaiosItem("neighborhood", "محله من", BaiosStatus.BUILT, "از اینجا باز می‌شود", "neighborhood"),
        BaiosItem("groupbuy", "خرید گروهی و اعلام نیاز", BaiosStatus.BUILT, "از اینجا باز می‌شود", "groupbuy"),
        BaiosItem("reviews", "امتیاز و نظر مغازه", BaiosStatus.BUILT, "از اینجا باز می‌شود", "reviews"),
        BaiosItem("cafe", "منوی سه‌بعدی کافه", BaiosStatus.PARTIAL, "نسخه نمایشی روی گوشی موجود است", "cafe"),
        BaiosItem("book-lending", "کتاب و امانت محله", BaiosStatus.SOON, "درخواست باز ۳۷؛ هنوز در اپ نیست"),
        BaiosItem("tool-lending", "ابزار امانت محله", BaiosStatus.SOON, "درخواست باز ۶۴؛ هنوز در اپ نیست"),
        BaiosItem("kitchen", "آشپزخانه همسایه", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "kitchen"),
        BaiosItem("care", "نگهداری کودک و سالمند محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "care"),
        BaiosItem("gatherings", "جلسه و دورهمی محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "gatherings"),
        BaiosItem("daily-shopping", "خرید روزانه محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "daily_shopping"),
        BaiosItem("alerts", "امنیت و هشدار محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "alerts"),
        BaiosItem("pets", "حیوان خانگی محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "pets"),
        BaiosItem("neighborhood-next", "تعمیرکار، باغ و گل", BaiosStatus.SOON, "بخش‌های بعدی محله؛ هنوز ساخته نشده‌اند")
    )),
    BaiosCategory("منظومه، ماژول‌ها و موضوع‌ها", listOf(
        BaiosItem("orbit", "دنیای زندگی من و منظومه ۱۰ حوزه", BaiosStatus.BUILT, "از اینجا باز می‌شود", "orbit"),
        BaiosItem("subcategories", "صفحه‌های زیرگروه ۱۰ حوزه با ۱۰۰ آیکون", BaiosStatus.PARTIAL, "منظومه و لایه دوم هست؛ عمق همه زیرصفحه‌ها هنوز برابر نیست", "orbit"),
        BaiosItem("modules", "ماژول‌ها و انتخاب بخش‌ها", BaiosStatus.BUILT, "از اینجا باز می‌شود", "modules"),
        BaiosItem("module-depth", "عمق واقعی ماژول‌ها: عادت، سلامت، خرید هوشمند، رادار فرصت، آموزش، مکالمه فارسی، شخصی‌سازی، اعلان‌ها", BaiosStatus.PARTIAL, "کارت‌ها هستند؛ برابری عمق با دستیار قبلی هنوز اثبات نشده", "modules"),
        BaiosItem("topics", "موضوع‌ها و پیام‌های مدیر و اشتراک موضوعی", BaiosStatus.SOON, "هنوز نیامده")
    )),
    BaiosCategory("فرمان‌های صوتی امید", listOf(
        BaiosItem("voice-call", "تماس و پیام با تأیید لمسی", BaiosStatus.PARTIAL, "پیش‌نمایش و تأیید لمسی بدون ارسال یا تماس خودکار؛ آزمون میدانی روی گوشی باقی است", "voice"),
        BaiosItem("voice-note", "یادداشت «یادت باشه» و هدف صوتی", BaiosStatus.BUILT, "از دستیار صوتی", "voice"),
        BaiosItem("voice-search", "جستجو و نقشه با صدا", BaiosStatus.BUILT, "از دستیار صوتی", "voice"),
        BaiosItem("voice-home", "خانه هوشمند با صدا", BaiosStatus.PARTIAL, "نمایشی و محلی بدون کنترل وسیله واقعی؛ فرمان‌های حساس مسدودند؛ از اینجا باز می‌شود", "smart_home_demo"),
        BaiosItem("voice-more", "آخرین تماس‌گیرنده، شماره‌ها، سفارش صوتی و نشانی‌ها", BaiosStatus.SOON, "به‌دلیل نبود دسترسی امن صادقانه به‌زودی نمایش داده می‌شوند")
    )),
    BaiosCategory("حساب و تنظیمات", listOf(
        BaiosItem("settings", "تنظیمات و حالت شب", BaiosStatus.PARTIAL, "حالت شب در منوی شیشه‌ای هست؛ صفحه تنظیمات جدا هنوز نه"),
        BaiosItem("profile", "پروفایل، ورود و ثبت‌نام", BaiosStatus.SOON, "صفحه جدا هنوز ساخته نشده"),
        BaiosItem("notifications", "اعلان‌ها", BaiosStatus.PARTIAL, "اعلان یادآور هست؛ مرکز اعلان جدا هنوز نه")
    ))
)

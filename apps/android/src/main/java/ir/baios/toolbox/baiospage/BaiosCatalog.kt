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
        BaiosItem("garden", "باغ روابط انسانی", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا و بدون دسترسی به مخاطبین؛ از اینجا باز می‌شود", "garden"),
        BaiosItem("second-memory", "حافظه دوم انسان", BaiosStatus.BUILT, "از اینجا باز می‌شود", "second_memory"),
        BaiosItem("plan-day", "امروزم را بچین", BaiosStatus.BUILT, "حلقه واقعی روی گوشی با پاسخ لمسی و گزارش پنج از هفت؛ از اینجا باز می‌شود", "plan_day"),
        BaiosItem("morning", "گزارش صبحگاهی و مدیر روز", BaiosStatus.BUILT, "فقط از داده‌های واقعی روی گوشی، شخصی و کسب‌وکار جدا با حداکثر سه اولویت؛ از اینجا باز می‌شود", "morning"),
        BaiosItem("inbox", "صندوق ورودی زندگی و کارهای فراموش‌شده", BaiosStatus.BUILT, "فقط از داده واقعی روی گوشی، شخصی و کسب‌وکار جدا؛ از اینجا باز می‌شود", "inbox"),
        BaiosItem("nightly", "گزارش شبانه", BaiosStatus.BUILT, "فقط از کارها، یادآوری‌ها و پاسخ‌های واقعی روی گوشی، شخصی و کسب‌وکار جدا؛ از اینجا باز می‌شود", "nightly"),
        BaiosItem("jalali-calendar", "تقویم شمسی، روزهای تعطیل، اوقات شرعی و یادآور سالانه", BaiosStatus.PARTIAL, "تقویم و مناسبت و اوقات شرعی همدان در صفحه برنامه هست؛ قرمز شدن عدد روزهای تعطیل در اصلاح جداگانه برمی‌گردد؛ از اینجا و صفحه برنامه باز می‌شود", "jalali_calendar"),
        BaiosItem("smart-reminder", "یادآور هوشمند", BaiosStatus.BUILT, "روی گوشی با فهم کار و تاریخ شمسی و تکرار؛ از اینجا و صفحه برنامه باز می‌شود", "smart_reminder"),
        BaiosItem("my-week", "هفته من", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی؛ از اینجا باز می‌شود", "my_week"),
        BaiosItem("onboarding", "آموزش شروع کار", BaiosStatus.BUILT, "محلی روی گوشی؛ از اینجا باز می‌شود", "onboarding")
    )),
    BaiosCategory("مالی، مغازه و باشگاه", listOf(
        BaiosItem("finance", "صندوق مالی، جدول طلب و بدهی، «پولم کجا رفت؟»", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا با گزارش ماهانه و جدول طلب و بدهی؛ از اینجا باز می‌شود", "finance"),
        BaiosItem("shop-mode", "حالت مغازه، گزارش پایان روز و تور نمونه مغازه", BaiosStatus.BUILT, "روی گوشی و جدا از بخش شخصی، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "shop_mode"),
        BaiosItem("deposit", "رسید واریز با تأیید مالک", BaiosStatus.BUILT, "روی گوشی و جدا از بخش شخصی، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "deposit"),
        BaiosItem("returning", "پیگیری مشتری برگشتی", BaiosStatus.BUILT, "نمایشی و محلی در اتاق کسب‌وکار با آماده‌سازی متن و تأیید لمسی بدون ارسال خودکار؛ از اینجا باز می‌شود", "returning"),
        BaiosItem("deadline", "نگهبان مهلت و سررسیدها", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا با تفکیک گذشته/نزدیک/پیشِ‌رو و یادآوری لمسی؛ از اینجا باز می‌شود", "deadline"),
        BaiosItem("checklist-club", "چک‌لیست نمونه و پل باشگاه", BaiosStatus.BUILT, "نمایشی و محلی در فضای کسب‌وکار، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "checklist_club"),
        BaiosItem("club", "باشگاه مشتریان", BaiosStatus.BUILT, "نمای مشتری در اتاق زندگی و مدیریت نمایشی عضو/امتیاز/پیشنهاد در اتاق کسب‌وکار؛ از اینجا باز می‌شود", "club"),
        BaiosItem("wallet", "کیف پول و عضویت", BaiosStatus.BUILT, "نمایشی و محلی در اتاق زندگی با عضویت‌ها، امتیاز و پیشنهادها؛ بدون پرداخت یا کارت بانکی؛ از اینجا باز می‌شود", "wallet"),
        BaiosItem("order-queue", "صف سفارش", BaiosStatus.BUILT, "نمایشی و محلی بدون سفارش واقعی؛ از اینجا باز می‌شود", "order_queue"),
        BaiosItem("partner-shops", "مغازه‌های مکمل", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "partner_shops"),
        BaiosItem("capacity-ticket", "بلیت ظرفیت زنده", BaiosStatus.BUILT, "نمایشی و محلی بدون خرید واقعی؛ از اینجا باز می‌شود", "capacity_ticket"),
        BaiosItem("open-slots", "ظرفیت خالی امروز", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "open_slots"),
        BaiosItem("shop-visibility", "«مغازه چه می‌بیند؟»", BaiosStatus.BUILT, "نمایشی و محلی؛ مغازه داده شخصی و DNA کاربر را نمی‌بیند؛ از اینجا باز می‌شود", "shop_visibility"),
        BaiosItem("admin-business", "ثبت کسب‌وکار توسط ادمین", BaiosStatus.BUILT, "محلی روی همان گوشی با تأیید انتشار و سه نمونه تستی؛ داخل «جست‌وجوی کسب‌وکار محلی» از اینجا باز می‌شود", "business_search"),
        BaiosItem("shopping-goal", "هدف خرید", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی؛ از اینجا باز می‌شود", "shopping_goal"),
        BaiosItem("trust-receipts", "رسید اعتماد", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "trust_receipts")
    )),
    BaiosCategory("محله من", listOf(
        BaiosItem("neighborhood", "محله من", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "neighborhood"),
        BaiosItem("business-search", "جست‌وجوی کسب‌وکار محلی", BaiosStatus.BUILT, "نمایشی و محلی در شهر پایلوت همدان با انتخاب محله، نقشه نمایشی، رتبه‌بندی شفاف، کد تخفیف و کارمند دیجیتال نمایشی؛ از اینجا و محله من باز می‌شود", "business_search"),
        BaiosItem("groupbuy", "خرید گروهی و اعلام نیاز", BaiosStatus.BUILT, "نمایشی و محلی با ثبت نیاز فقط روی گوشی؛ از اینجا و محله من باز می‌شود", "groupbuy"),
        BaiosItem("reviews", "امتیاز و نظر مغازه", BaiosStatus.BUILT, "نمایشی و محلی بدون نظر واقعی یا ارسال به سرور؛ از اینجا و محله من باز می‌شود", "reviews"),
        BaiosItem("cafe", "منوی سه‌بعدی کافه", BaiosStatus.BUILT, "نمایشی و محلی با نمایش روی میز؛ از اینجا و «محله من» باز می‌شود", "cafe"),
        BaiosItem("book-lending", "کتاب و امانت محله", BaiosStatus.SOON, "درخواست باز ۳۷؛ هنوز در اپ نیست"),
        BaiosItem("tool-lending", "ابزار امانت محله", BaiosStatus.SOON, "درخواست باز ۶۴؛ هنوز در اپ نیست"),
        BaiosItem("kitchen", "آشپزخانه همسایه", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "kitchen"),
        BaiosItem("care", "نگهداری کودک و سالمند محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "care"),
        BaiosItem("gatherings", "جلسه و دورهمی محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "gatherings"),
        BaiosItem("daily-shopping", "خرید روزانه محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "daily_shopping"),
        BaiosItem("alerts", "امنیت و هشدار محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "alerts"),
        BaiosItem("pets", "حیوان خانگی محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "pets"),
        BaiosItem("repair", "تعمیرکار محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "repair"),
        BaiosItem("neighborhood-next", "باغ و گل محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "flowers"),
        BaiosItem("neighbor-baskets", "سبد همسایه‌ها", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "neighbor_baskets"),
        BaiosItem("carpool", "همسفری محله", BaiosStatus.BUILT, "نمایشی و محلی بدون سفر واقعی؛ از اینجا باز می‌شود", "carpool"),
        BaiosItem("classes", "کلاس و آموزش محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "classes"),
        BaiosItem("discover-shop", "کشف مغازه تازه", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "discover_shop"),
        BaiosItem("lost-found", "گمشده و پیداشده", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "lost_found"),
        BaiosItem("neighbor-market", "بازارچه همسایه‌ها", BaiosStatus.BUILT, "نمایشی و محلی بدون خرید و پرداخت واقعی؛ از اینجا باز می‌شود", "neighbor_market"),
        BaiosItem("neighbor-service", "خدمت همسایه", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "neighbor_service"),
        BaiosItem("sports", "ورزش و بازی محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "sports"),
        BaiosItem("neighborhood-calendar", "تقویم زنده محله", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی؛ از اینجا باز می‌شود", "neighborhood_calendar"),
        BaiosItem("needs", "اعلام نیاز", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی، کنار خرید گروهی؛ از اینجا باز می‌شود", "needs"),
        BaiosItem("neighborhood-map", "نقشه زنده محله", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "neighborhood_map")
    )),
    BaiosCategory("منظومه، ماژول‌ها و موضوع‌ها", listOf(
        BaiosItem("orbit", "دنیای زندگی من و منظومه ۱۰ حوزه", BaiosStatus.BUILT, "محلی روی گوشی با ۱۰ حوزه زندگی، آیکون‌های قبلی و لایه دوم هر حوزه؛ از اینجا باز می‌شود", "orbit"),
        BaiosItem("subcategories", "صفحه‌های زیرگروه ۱۰ حوزه با ۱۰۰ آیکون", BaiosStatus.BUILT, "۱۰ حوزه و ۱۰۰ زیرگروه با آیکون‌های اصلی، وضعیت، مسیر واقعی، فیلتر و فرمان صوتی؛ از منظومه و کاشی‌ها باز می‌شود", "orbit"),
        BaiosItem("modules", "ماژول‌ها و انتخاب بخش‌ها", BaiosStatus.BUILT, "محلی روی گوشی با روشن/خاموش جداگانه هر بخش، بدون پیش‌فعال‌سازی و ثبت زمان هر تغییر در دفتر اعتماد؛ از اینجا باز می‌شود", "modules"),
        BaiosItem("topics", "موضوع‌ها و پیام‌های مدیر و اشتراک موضوعی", BaiosStatus.BUILT, "محلی و نمایشی با انتخاب موضوع روی گوشی، شخصی و کسب‌وکار جدا؛ از اینجا باز می‌شود", "topics"),
        BaiosItem("module-depth", "عمق واقعی ماژول‌ها: عادت، سلامت، خرید هوشمند، رادار فرصت، آموزش، مکالمه فارسی، شخصی‌سازی، اعلان‌ها", BaiosStatus.BUILT, "وضعیت صادقانه هر ۸ ماژول با اتصال به مسیر واقعی و محلی، بدون پیش‌فعال‌سازی و بدون داده ساختگی؛ از صفحه ماژول‌ها باز می‌شود", "modules"),
    )),
    BaiosCategory("فرمان‌های صوتی امید", listOf(
        BaiosItem("voice-call", "تماس و پیام با تأیید لمسی", BaiosStatus.PARTIAL, "پیش‌نمایش و تأیید لمسی بدون ارسال یا تماس خودکار؛ آزمون میدانی روی گوشی باقی است", "voice"),
        BaiosItem("voice-note", "یادداشت «یادت باشه» و هدف صوتی", BaiosStatus.BUILT, "از دستیار صوتی", "voice"),
        BaiosItem("voice-search", "جستجو و نقشه با صدا", BaiosStatus.BUILT, "از دستیار صوتی", "voice"),
        BaiosItem("voice-home", "خانه هوشمند با صدا", BaiosStatus.PARTIAL, "نمایشی و محلی بدون کنترل وسیله واقعی؛ فرمان‌های حساس مسدودند؛ از اینجا باز می‌شود", "smart_home_demo"),
        BaiosItem("voice-guide", "راهنما و فهرست فرمان‌های صوتی", BaiosStatus.BUILT, "فهرست لمسی و جستجوپذیر فرمان‌های سبز، زرد و قرمز با مرز روشن هر فرمان؛ از اینجا و صفحه دستیار باز می‌شود", "voice_guide"),
        BaiosItem("voice-local", "شماره‌ها و نشانی‌های ذخیره‌شده و پیش‌نویس سفارش صوتی", BaiosStatus.BUILT, "فقط داده ذخیره‌شده روی گوشی؛ سفارش با پیش‌نمایش و تأیید لمسی فقط پیش‌نویس محلی می‌شود و ارسال یا پرداخت ندارد؛ از دستیار صوتی", "voice"),
        BaiosItem("voice-more", "آخرین تماس‌گیرنده", BaiosStatus.SOON, "به‌دلیل نبود دسترسی امن به سابقه تماس صادقانه به‌زودی نمایش داده می‌شود")
    )),
    BaiosCategory("حساب و تنظیمات", listOf(
        BaiosItem("settings", "تنظیمات و حالت شب", BaiosStatus.BUILT, "محلی روی گوشی با حالت شب ماندگار و تنظیمات جداگانه شخصی و کسب‌وکار؛ از اینجا باز می‌شود", "settings"),
        BaiosItem("profile", "پروفایل، ورود و ثبت‌نام", BaiosStatus.PARTIAL, "پروفایل محلی و نمایشی روی گوشی موجود است؛ ورود و ثبت‌نام واقعی به‌زودی و بدون ارسال به سرور", "profile"),
        BaiosItem("notifications", "اعلان‌ها", BaiosStatus.BUILT, "فقط از یادآوری‌های واقعی روی گوشی با روشن/خاموش جداگانه و تفکیک شخصی و کسب‌وکار؛ از اینجا باز می‌شود", "notifications"),
        BaiosItem("backup", "پشتیبان‌گیری و بازیابی", BaiosStatus.BUILT, "محلی روی گوشی با تفکیک شخصی و کسب‌وکار، پیش‌نمایش و تأیید لمسی بدون ارسال به سرور؛ از اینجا و تنظیمات باز می‌شود", "backup"),
        BaiosItem("accessibility", "دسترسی‌پذیری", BaiosStatus.BUILT, "متن بزرگ‌تر، کنتراست بیشتر و دکمه لمسی بزرگ‌تر روی گوشی؛ از اینجا، تنظیمات و فرمان صوتی باز می‌شود", "accessibility"),
        BaiosItem("favorites", "علاقه‌مندی‌ها و دسترسی سریع", BaiosStatus.BUILT, "سنجاق‌کردن بخش‌های پرکاربرد روی گوشی؛ از اینجا، خانه و فرمان صوتی باز می‌شود", "favorites"),
        BaiosItem("global-search", "جستجوی سراسری برنامه", BaiosStatus.BUILT, "محلی روی گوشی برای جستجو در ابزارها، بخش‌های صفحه بایوس، یادداشت‌ها و یادآوری‌ها با تفکیک کامل شخصی و کسب‌وکار؛ از خانه، اینجا و فرمان صوتی «بایوس جستجو» باز می‌شود", "global_search"),
        BaiosItem("simple-mode", "حالت ساده و کم‌حواس‌پرتی", BaiosStatus.BUILT, "صفحه‌ای خلوت با دکمه‌های بزرگ برای کارهای اصلی روز؛ انتخاب‌ها فقط روی گوشی ذخیره می‌شوند و هیچ قابلیتی حذف نمی‌شود؛ از خانه، اینجا و فرمان صوتی «بایوس حالت ساده» باز می‌شود", "simple_mode"),
        BaiosItem("feedback", "بازخورد و گزارش اشکال", BaiosStatus.BUILT, "ثبت محلی بازخورد یا اشکال روی گوشی با پیش‌نمایش متن پیش از هر اشتراک‌گذاری دستی؛ بدون ارسال خودکار؛ از تنظیمات، اینجا و فرمان صوتی «بایوس بازخورد» باز می‌شود", "feedback"),
        BaiosItem("about", "درباره برنامه و نسخه", BaiosStatus.BUILT, "نام برنامه، شماره نسخه فعلی، توضیح کوتاه فارسی و مرزهای نمایشی و محلی بخش‌ها؛ از تنظیمات، اینجا و فرمان صوتی «بایوس درباره برنامه» باز می‌شود", "about"),
        BaiosItem("trust-ledger", "دفتر اعتماد و «این پیام چرا رسید؟»", BaiosStatus.BUILT, "دفتر اعتماد در ماژول‌ها و دلیل رسیدن پیام نمایشی و محلی؛ از اینجا باز می‌شود", "why_message"),
        BaiosItem("tinyasr", "تشخیص صدای فارسی TinyASR", BaiosStatus.PARTIAL, "پیش‌نیاز اختیاری: مدل رسمی حدود ۳۶ مگابایت جدا دانلود و روی گوشی نصب می‌شود؛ صدا روی گوشی می‌ماند و بدون آن روش فعلی گوشی کار می‌کند؛ از اینجا، تنظیمات و فرمان صوتی باز می‌شود", "tinyasr"),
    ))
)

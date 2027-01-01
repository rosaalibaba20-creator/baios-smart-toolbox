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
        BaiosItem("inbox", "صندوق ورودی زندگی و کارهای فراموش‌شده", BaiosStatus.BUILT, "شکارچی تعهدات: استخراج از متن انتخابی و ثبت با تأیید؛ داده‌ها روی گوشی و اتاق‌ها جدا", "inbox"),
        BaiosItem("nightly", "گزارش شبانه", BaiosStatus.BUILT, "فقط از کارها، یادآوری‌ها و پاسخ‌های واقعی روی گوشی، شخصی و کسب‌وکار جدا؛ از اینجا باز می‌شود", "nightly"),
        BaiosItem("jalali-calendar", "تقویم هوشمند مدار زمان، روزهای تعطیل، اوقات شرعی و یادآور", BaiosStatus.PARTIAL, "تقویم شمسی با جمعه‌ها و تعطیل‌های رسمی قرمز و پررنگ، مناسبت‌ها، اوقات شرعی همدان و یادآور سالانه در صفحه برنامه هست؛ وضعیت «بخشی موجود» تا تست گوشی رزا می‌ماند؛ از اینجا و صفحه برنامه باز می‌شود", "jalali_calendar"),
        BaiosItem("smart-reminder", "یادآور هوشمند", BaiosStatus.BUILT, "روی گوشی با فهم کار و تاریخ شمسی و تکرار؛ از اینجا و صفحه برنامه باز می‌شود", "smart_reminder"),
        BaiosItem("my-week", "هفته من", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی؛ از اینجا باز می‌شود", "my_week"),
        BaiosItem("onboarding", "آموزش شروع کار", BaiosStatus.BUILT, "محلی روی گوشی؛ از اینجا باز می‌شود", "onboarding"),
        BaiosItem("repeat-radar", "رادار خرید تکراری", BaiosStatus.BUILT, "شخصی و فقط روی همین گوشی: ثبت کالا با متن یا گفتار، موعد تخمینی از میانه فاصله خریدها با درجه اطمینان، کارت رو به پایان و موعد خرید، فهرست خرید مشترک با تأیید، اعلان پیش‌فرض خاموش و پیشنهاد فروشگاه نمایشی فقط با درخواست صریح؛ بدون خرید خودکار، اتصال بانکی یا دادن سابقه به فروشگاه؛ از اینجا و فرمان صوتی «بایوس رادار خرید» باز می‌شود", "repeat_radar")
    )),
    BaiosCategory("مالی، مغازه و باشگاه", listOf(
        BaiosItem("finance", "صندوق مالی، جدول طلب و بدهی، «پولم کجا رفت؟»", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا با گزارش ماهانه و جدول طلب و بدهی؛ از اینجا باز می‌شود", "finance"),
        BaiosItem("shop-mode", "حالت مغازه، گزارش پایان روز و تور نمونه مغازه", BaiosStatus.BUILT, "روی گوشی و جدا از بخش شخصی، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "shop_mode"),
        BaiosItem("deposit", "رسید واریز با تأیید مالک", BaiosStatus.BUILT, "روی گوشی و جدا از بخش شخصی، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "deposit"),
        BaiosItem("returning", "پیگیری مشتری برگشتی", BaiosStatus.BUILT, "نمایشی و محلی در اتاق کسب‌وکار با آماده‌سازی متن و تأیید لمسی بدون ارسال خودکار؛ از اینجا باز می‌شود", "returning"),
        BaiosItem("deadline", "نگهبان مهلت و سررسیدها", BaiosStatus.BUILT, "روی گوشی، شخصی و کسب‌وکار جدا با تفکیک گذشته/نزدیک/پیشِ‌رو و یادآوری لمسی؛ از اینجا باز می‌شود", "deadline"),
        BaiosItem("checklist-club", "چک‌لیست نمونه و پل باشگاه", BaiosStatus.BUILT, "نمایشی و محلی در فضای کسب‌وکار، از صفحه بایوس و اتاق کسب‌وکار؛ از اینجا باز می‌شود", "checklist_club"),
        BaiosItem("club", "باشگاه مشتریان", BaiosStatus.BUILT, "نمای مشتری در اتاق زندگی و مدیریت نمایشی عضو/امتیاز/پیشنهاد در اتاق کسب‌وکار؛ از اینجا باز می‌شود", "club"),
        BaiosItem("smart-qr-loyalty", "باشگاه مشتریان QR بایوس", BaiosStatus.PARTIAL, "محصول اول بایوس؛ پایلوت محلی و نمایشی همدان با پنج مغازه و بیست مشتری ساختگی: عضویت با QR و اسکن دوربین بدون نصب اجباری، کارت دیجیتال، دفتر امتیاز قابل ممیزی، پاداش اولین خرید و تولد و معرفی و مراجعه، کد یک‌بارمصرف با مهلت و ابطال، محیط فروشنده و کارمند دیجیتال فقط با تأیید فروشنده؛ بدون داده واقعی، پیام، پرداخت یا سرور؛ از صفحه بایوس و فرمان صوتی «بایوس باشگاه QR» باز می‌شود", "smart_qr_loyalty"),
        BaiosItem("reward-architect", "طراح هوشمند پاداش", BaiosStatus.PARTIAL, "نمایشی و محلی در اتاق کسب‌وکار با سه طرح شفاف، شبیه‌ساز ۱۰۰ مشتری ساختگی و کنترل سقف بودجه؛ پاداش واقعی فعال نیست؛ از اینجا باز می‌شود", "reward_architect"),
        BaiosItem("subscriptions", "مدیر اشتراک‌ها", BaiosStatus.BUILT, "شخصی و فقط روی همین گوشی با مبلغ، دوره ماهانه یا سالانه، روز تمدید شمسی، جمع ماهانه و توقف یا حذف با تأیید لمسی؛ بدون پرداخت یا ارسال؛ از اینجا، حوزه مالی منظومه و فرمان صوتی باز می‌شود", "subscriptions"),
        BaiosItem("wallet", "کیف پول و عضویت", BaiosStatus.BUILT, "نمایشی و محلی در اتاق زندگی با عضویت‌ها، امتیاز و پیشنهادها؛ بدون پرداخت یا کارت بانکی؛ از اینجا باز می‌شود", "wallet"),
        BaiosItem("order-queue", "صف سفارش", BaiosStatus.BUILT, "نمایشی و محلی بدون سفارش واقعی؛ از اینجا باز می‌شود", "order_queue"),
        BaiosItem("partner-shops", "مغازه‌های مکمل", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "partner_shops"),
        BaiosItem("capacity-ticket", "بلیت ظرفیت زنده", BaiosStatus.BUILT, "نمایشی و محلی بدون خرید واقعی؛ از اینجا باز می‌شود", "capacity_ticket"),
        BaiosItem("open-slots", "ظرفیت خالی امروز", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "open_slots"),
        BaiosItem("shop-visibility", "«مغازه چه می‌بیند؟»", BaiosStatus.BUILT, "نمایشی و محلی؛ مغازه داده شخصی و DNA کاربر را نمی‌بیند؛ از اینجا باز می‌شود", "shop_visibility"),
        BaiosItem("admin-business", "مرکز مدیریت بایوس", BaiosStatus.PARTIAL, "مرحله اول داخل همان اپ و از تنظیمات باز می‌شود: بررسی کسب‌وکار، داده و محیط آزمایش، نظارت QR و دفتر رخدادها؛ تا احراز هویت واقعی فقط داده ساختگی و عملیات واقعی قفل است؛ مشتری در شهر هوشمند دکمه مدیریت نمی‌بیند", "business_search"),
        BaiosItem("shopping-goal", "هدف خرید", BaiosStatus.BUILT, "نمایشی و محلی روی گوشی؛ از اینجا باز می‌شود", "shopping_goal"),
        BaiosItem("trust-receipts", "رسید اعتماد", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "trust_receipts"),
        BaiosItem("sales-lab", "آزمایشگاه فروش هفت‌روزه", BaiosStatus.BUILT, "نمایشی و محلی در اتاق کسب‌وکار: هدف، وضعیت پایه، سه پیشنهاد شفاف، برنامه هفت‌روزه، ثبت دستی نتیجه با تاریخچه اصلاح و گزارش قبل و بعد؛ بدون تبلیغ، پیام، پرداخت یا کمپین واقعی؛ از اینجا، اتاق کسب‌وکار و فرمان صوتی «بایوس آزمایشگاه فروش» باز می‌شود", "sales_lab"),
        BaiosItem("campaign-network", "همکاری تبلیغاتی فروشگاه‌های محلی", BaiosStatus.PARTIAL, "نمایشی و محلی در اتاق کسب‌وکار با سه سناریوی همدان، تأیید جداگانه هر شریک، کد ارجاع یکتا و قابل ابطال، داشبورد تجمیعی و کنترل تقلب؛ بدون پیام، انتشار، پرداخت یا تسویه واقعی و بدون تبادل اطلاعات شخصی مشتری؛ از اینجا و فرمان صوتی «بایوس همکاری تبلیغاتی» باز می‌شود", "campaign_network"),
        BaiosItem("digital-employees", "کارمندان دیجیتال من", BaiosStatus.PARTIAL, "حالت آزمایشگاهی Debug با داده ساختگی: کشف الهام، استخدام، مجوز، مأموریت با ورودی متغیر، نتیجه واقعی Backend B2 دات، تطبیق رسید و پایان همکاری؛ Mock جدا است و هنگام قطع اتصال جایگزین نمی‌شود؛ فعال‌سازی تولیدی و پذیرش نهایی شبیه‌ساز نوا هنوز انجام نشده؛ از اینجا و فرمان صوتی «بایوس کارمندان دیجیتال» باز می‌شود", "digital_employees"),
        BaiosItem("smart-storefront", "ویترین‌ساز هوشمند", BaiosStatus.PARTIAL, "فاز اول نمایشی و محلی در اتاق کسب‌وکار با عکس، گفتار فارسی (TinyASR و جایگزین گوشی)، تشخیص تناقض و تأیید لمسی پیش از انتشار؛ «موجود» فقط پس از تست گوشی مدیرعامل", "smart_storefront")
    )),
    BaiosCategory("محله من", listOf(
        BaiosItem("neighborhood", "محله من", BaiosStatus.BUILT, "نمایشی و محلی؛ از اینجا باز می‌شود", "neighborhood"),
        BaiosItem("business-search", "محله هوشمند من", BaiosStatus.PARTIAL, "محصول دوم بایوس؛ جست‌وجوی کسب‌وکار محلی همدان با مترادف‌های فارسی و فیلتر بودجه معتبر، رتبه‌بندی شفاف بدون اثر تبلیغ VIP، کنترل اعتبار زمانی پیشنهادها، کاتالوگ مشترک ساختگی پنج مغازه و پنجاه کالا و خدمت متصل به دفتر امتیاز باشگاه QR، کسب‌وکارهای بوعلی و مهدیه از OpenStreetMap به‌صورت تأییدنشده و بررسی ادمین، انتخاب محله و مسیریابی بلد و نشان؛ نمایشی و محلی بدون داده واقعی، پیام، سفارش یا پرداخت؛ از صفحه بایوس، محله من و فرمان صوتی «بایوس جست‌وجوی کسب‌وکار» باز می‌شود", "business_search"),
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
        BaiosItem("phone-test-checklist", "چک‌لیست تست گوشی", BaiosStatus.PARTIAL, "ده مورد مهم خانه، منظومه، کلید اتاق، تنظیمات، مدل صدا، میکروفون، قابلیت‌های آتی، جست‌وجوی کسب‌وکار، ویترین‌ساز و کارمندان دیجیتال با سه حالت درست، اشکال دارد و تست نشده؛ نتیجه و نسخه برنامه فقط روی همین گوشی ذخیره و گزارش آماده کپی ساخته می‌شود، بدون ارسال خودکار؛ از اینجا و فرمان صوتی «بایوس چک‌لیست تست گوشی» باز می‌شود", "phone_test_checklist"),
        BaiosItem("backup-audit", "ممیزی پشتیبان‌گیری محلی", BaiosStatus.PARTIAL, "فهرست بخش‌های دارای داده محلی با وضعیت در پشتیبان هست، در پشتیبان نیست و داده‌ای ندارد، همراه مسیر بازشدن و دلیل هر وضعیت؛ بازیابی فعلی ادغام غیرحذفی است و جایگزینی کامل انجام نمی‌شود؛ بدون ارسال خودکار؛ از اینجا و فرمان صوتی «بایوس ممیزی پشتیبان» باز می‌شود", "backup_audit"),
        BaiosItem("tinyasr", "تشخیص صدای فارسی TinyASR", BaiosStatus.PARTIAL, "پیش‌نیاز اختیاری: مدل رسمی حدود ۳۶ مگابایت جدا دانلود و روی گوشی نصب می‌شود؛ صدا روی گوشی می‌ماند و بدون آن روش فعلی گوشی کار می‌کند؛ از اینجا، تنظیمات و فرمان صوتی باز می‌شود", "tinyasr"),
    ))
)

/** چهار لایه استاندارد «قابلیت‌های آتی» مصوب هیئت‌مدیره و رزا (۲۹ دسامبر ۲۰۲۶). */
enum class CapabilityLayer(val titleFa: String, val descriptionFa: String) {
    READY("آماده استفاده", "در برنامه ساخته شده و مسیر روشن دارد؛ انتقال به صفحه بایوس فقط پس از نهایی‌شدن و تصویب رزا."),
    COMPLETING("در حال تکمیل", "بخشی ساخته شده است؛ کمبود و قدم بعدی در شناسنامه نوشته می‌شود."),
    LAB("آزمایشگاه ایده", "نمونه نمایشی و محلی برای امتحان‌کردن؛ برچسب نمایشی همیشه دیده می‌شود."),
    ARCHIVE("بایگانی", "ایده عقب‌افتاده با دلیل نگه داشته می‌شود تا دوباره از اول ساخته نشود.")
}

fun BaiosItem.layer(): CapabilityLayer = when {
    status == BaiosStatus.PARTIAL -> CapabilityLayer.COMPLETING
    status == BaiosStatus.SOON -> CapabilityLayer.LAB
    routeFa.contains("نمایشی") -> CapabilityLayer.LAB
    else -> CapabilityLayer.READY
}

/**
 * قابلیت‌هایی که رزا انتقالشان به صفحه «بایوس» و جای دقیقشان را تصویب
 * کرده است: باشگاه مشتریان QR محصول اول و «محله هوشمند من» محصول دوم است؛
 * هر دو از «قابلیت‌های آتی» حذف و جزو برنامه حساب می‌شوند؛
 * وضعیت بخشی موجود هر دو تا تست گوشی رزا صادقانه می‌ماند.
 */
val finalizedCapabilityIds: Set<String> = setOf("smart-qr-loyalty", "business-search")

/** هشت گروه استاندارد قابلیت‌ها. */
val capabilityGroupsFa = listOf(
    "زندگی و روز", "حافظه و روابط", "مالی", "مغازه و باشگاه",
    "محله من", "منظومه و ماژول‌ها", "صدا و دستیار", "حساب، اعتماد و تنظیمات"
)

/** تفکیک اصلی قابلیت‌های آتی به دستور رزا: هر قابلیت دقیقاً در یکی از دو گروه است. */
enum class CapabilityAudience(val titleFa: String, val descriptionFa: String) {
    PERSONAL("شخصی", "برای زندگی هوشمند و کاربر شخصی"),
    BUSINESS("کسب‌وکار", "برای کسب‌وکار هوشمند، مغازه و باشگاه مشتریان")
}

private val businessCapabilityIds = setOf(
    "shop-mode", "deposit", "returning", "checklist-club", "club",
    "order-queue", "partner-shops", "capacity-ticket", "open-slots",
    "shop-visibility", "admin-business", "smart-storefront", "reward-architect", "sales-lab", "campaign-network", "digital-employees", "smart-qr-loyalty"
)

fun BaiosItem.audience(): CapabilityAudience =
    if (id in businessCapabilityIds) CapabilityAudience.BUSINESS else CapabilityAudience.PERSONAL

private val memoryIds = setOf("tree", "garden", "second-memory", "inbox")
private val financeIds = setOf("finance", "deadline", "wallet", "shopping-goal", "subscriptions")

fun capabilityGroupFa(categoryTitle: String, item: BaiosItem): String = when {
    item.id in memoryIds -> "حافظه و روابط"
    item.id in financeIds -> "مالی"
    categoryTitle == "زندگی، حافظه و روز" -> "زندگی و روز"
    categoryTitle == "مالی، مغازه و باشگاه" -> "مغازه و باشگاه"
    categoryTitle == "محله من" -> "محله من"
    categoryTitle == "منظومه، ماژول‌ها و موضوع‌ها" -> "منظومه و ماژول‌ها"
    categoryTitle == "فرمان‌های صوتی امید" -> "صدا و دستیار"
    else -> "حساب، اعتماد و تنظیمات"
}

data class CapabilityPassport(
    val item: BaiosItem,
    val groupFa: String,
    val audience: CapabilityAudience,
    val audienceFa: String,
    val layer: CapabilityLayer,
    val nextStepFa: String,
    val promotionCriterionFa: String
)

fun capabilityPassports(): List<CapabilityPassport> =
    baiosCatalog().flatMap { category ->
        category.items.map { item ->
            val group = capabilityGroupFa(category.title, item)
            CapabilityPassport(
                item = item,
                groupFa = group,
                audience = item.audience(),
                audienceFa = item.audience().titleFa,
                layer = item.layer(),
                nextStepFa = when (item.layer()) {
                    CapabilityLayer.READY -> "تست گوشی و تصویب رزا برای انتقال به صفحه بایوس"
                    CapabilityLayer.COMPLETING -> "تکمیل کمبود ثبت‌شده و تست گوشی"
                    CapabilityLayer.LAB -> "امتحان نمونه، اعتبارسنجی و تصمیم ادامه یا بایگانی"
                    CapabilityLayer.ARCHIVE -> "بازبینی در جلسه هیئت‌مدیره"
                },
                promotionCriterionFa = "نهایی‌شدن، تست روی گوشی و تصویب رزا؛ سپس انتقال به جای مشخص‌شده در صفحه بایوس و حذف از قابلیت‌های آتی"
            )
        }
    }

/** موارد هنوز نهایی‌نشده؛ در آیکون ششم «قابلیت‌های آتی» دیده می‌شوند. */
fun futureCapabilityPassports(): List<CapabilityPassport> =
    capabilityPassports().filter { it.item.id !in finalizedCapabilityIds }

/** موارد نهایی و تصویب‌شده؛ فقط این‌ها در صفحه «بایوس» و جزو برنامه‌اند. */
fun finalizedCapabilityPassports(): List<CapabilityPassport> =
    capabilityPassports().filter { it.item.id in finalizedCapabilityIds }

/** پنج زنجیره اتصال مصوب جلسه اول هیئت‌مدیره. */
val capabilityChainsFa = listOf(
    "محله و مغازه: جست‌وجوی کسب‌وکار محلی ← ثبت ادمین و تأیید ← پیشنهاد و کد تخفیف QR ← باشگاه مشتریان ← کارمند دیجیتال مغازه",
    "روز کاربر: تقویم شمسی و اوقات شرعی ← یادآور هوشمند ← «امروزم را بچین» ← گزارش صبحگاهی و شبانه",
    "حافظه: حافظه دوم ← باغ روابط ← صندوق ورودی زندگی ← گزارش‌ها",
    "اعتماد: دفتر اعتماد ← «این پیام چرا رسید؟» ← «مغازه چه می‌بیند؟» ← رسید اعتماد",
    "صدا: فرمان‌های امید ← TinyASR فارسی ← تماس و پیام با تأیید لمسی"
)

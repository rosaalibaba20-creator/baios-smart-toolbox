package ir.baios.toolbox.voice

/** One searchable entry in «راهنما و فهرست فرمان‌های صوتی». */
data class VoiceGuideEntry(
    val id: String,
    val risk: VoiceRisk,
    val titleFa: String,
    val samplePhraseFa: String,
    val boundaryFa: String,
    val categoryFa: String,
    // Exact phrase run when the entry is tapped in the assistant
    // «؟» list or in the nearby-commands list. Defaults to the
    // shown sample; grouped samples override it with one phrase
    // the parser really executes.
    val executablePhraseFa: String = samplePhraseFa
)

/** Complete honest catalog of GREEN, YELLOW, and RED voice commands. */
object VoiceCommandsGuideCatalog {
    val entries: List<VoiceGuideEntry> = listOf(
        // GREEN: runs locally on phone and shows result.
        VoiceGuideEntry(
            "g-guide", VoiceRisk.GREEN, "راهنما و فهرست فرمان‌ها",
            "بایوس راهنمای فرمان‌ها",
            "همین فهرست لمسی و جستجوپذیر را روی گوشی باز می‌کند.",
            "عمومی و راهنما"
        ),
        VoiceGuideEntry(
            "g-time", VoiceRisk.GREEN, "ساعت و زمان",
            "ساعت چنده",
            "فقط ساعت فعلی گوشی را روی صفحه نمایش می‌دهد.",
            "ابزارهای سریع گوشی"
        ),
        VoiceGuideEntry(
            "g-battery", VoiceRisk.GREEN, "وضعیت باتری",
            "باتری چقدر مانده",
            "درصد باتری گوشی را محلی می‌خواند و نمایش می‌دهد.",
            "ابزارهای سریع گوشی"
        ),
        VoiceGuideEntry(
            "g-torch", VoiceRisk.GREEN, "چراغ‌قوه",
            "چراغ‌قوه را روشن کن",
            "فقط چراغ‌قوه گوشی را با نمایش نتیجه کنترل می‌کند.",
            "ابزارهای سریع گوشی"
        ),
        VoiceGuideEntry(
            "g-shortcuts", VoiceRisk.GREEN, "میانبرهای گوشی",
            "گالری، تنظیمات، ماشین حساب، مخاطبین",
            "فقط برنامه پیش‌فرض گوشی را باز می‌کند؛ هیچ داده‌ای خوانده یا ارسال نمی‌شود.",
            "ابزارهای سریع گوشی",
            executablePhraseFa = "گالری"
        ),
        VoiceGuideEntry(
            "g-note", VoiceRisk.GREEN, "یادداشت «یادت باشه» و هدف",
            "یادت باشه نان بخرم",
            "یادداشت، کار یا هدف را فقط روی همین گوشی ذخیره می‌کند.",
            "حافظه و برنامه‌ریزی"
        ),
        VoiceGuideEntry(
            "g-reminder", VoiceRisk.GREEN, "یادآور شمسی",
            "ده دقیقه بعد یادم بنداز آب بخورم",
            "یادآور را محلی و جدا از فضای کسب‌وکار روی گوشی ثبت می‌کند.",
            "حافظه و برنامه‌ریزی"
        ),
        VoiceGuideEntry(
            "g-morning-nightly", VoiceRisk.GREEN, "گزارش صبحگاهی و گزارش شبانه",
            "بایوس گزارش شبانه",
            "فقط از کارها، یادآوری‌ها و پاسخ‌های واقعی روی گوشی ساخته می‌شود.",
            "حافظه و برنامه‌ریزی"
        ),
        VoiceGuideEntry(
            "g-inbox-memory", VoiceRisk.GREEN, "صندوق ورودی زندگی و حافظه دوم",
            "بایوس حافظه دوم",
            "محلی روی گوشی با جداسازی فضای شخصی و کسب‌وکار.",
            "حافظه و برنامه‌ریزی"
        ),
        VoiceGuideEntry(
            "g-tree-garden", VoiceRisk.GREEN, "درخت زندگی و باغ روابط انسانی",
            "بایوس درخت زندگی",
            "کاملاً محلی روی گوشی، بدون دسترسی به مخاطبین و بدون ارسال بیرونی.",
            "زندگی و منظومه"
        ),
        VoiceGuideEntry(
            "g-orbit", VoiceRisk.GREEN, "دنیای زندگی من و ۱۰ حوزه",
            "بایوس دنیای زندگی من",
            "منظومه ۱۰ حوزه با آیکون‌های قبلی و لایه دوم هر حوزه را باز می‌کند.",
            "زندگی و منظومه"
        ),
        VoiceGuideEntry(
            "g-modules", VoiceRisk.GREEN, "ماژول‌ها و انتخاب بخش‌ها",
            "بایوس ماژول‌ها",
            "هیچ بخشی از پیش روشن نیست؛ تغییرها در دفتر اعتماد روی گوشی ثبت می‌شوند.",
            "تنظیمات و حریم خصوصی"
        ),
        VoiceGuideEntry(
            "g-settings-profile-notif", VoiceRisk.GREEN, "تنظیمات و حالت شب، پروفایل، اعلان‌ها",
            "بایوس تنظیمات و حالت شب",
            "حالت شب ماندگار، پروفایل محلی و اعلان فقط از یادآوری‌های واقعی روی گوشی.",
            "تنظیمات و حریم خصوصی"
        ),
        VoiceGuideEntry(
            "g-business", VoiceRisk.GREEN, "صندوق مالی، حالت مغازه، رسید واریز، پیگیری مشتری برگشتی",
            "بایوس پیگیری مشتری برگشتی",
            "جدا از فضای شخصی، فقط روی گوشی و بدون ارسال خودکار یا پرداخت.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-wallet-club", VoiceRisk.GREEN, "کیف پول و عضویت و باشگاه مشتریان",
            "بایوس کیف پول و عضویت",
            "عضویت‌ها و امتیازها نمایشی و محلی هستند؛ بدون کارت بانکی یا پرداخت.",
            "کیف و محله (نمایشی)"
        ),
        VoiceGuideEntry(
            "g-neighborhood", VoiceRisk.GREEN, "محله من، خرید گروهی و اعلام نیاز، امتیاز و نظر مغازه",
            "بایوس محله من",
            "نمونه‌های نمایشی و محلی؛ اعلام نیاز فقط روی گوشی ذخیره می‌شود.",
            "کیف و محله (نمایشی)"
        ),
        VoiceGuideEntry(
            "g-neighborhood-more", VoiceRisk.GREEN, "باغ و گل محله، تعمیرکار، آشپزخانه، منوی کافه",
            "بایوس باغ و گل محله",
            "کاملاً نمایشی و محلی بدون سفارش واقعی، پیام، تماس یا اتصال به مغازه.",
            "کیف و محله (نمایشی)"
        ),
        VoiceGuideEntry(
            "g-smart-home-demo", VoiceRisk.GREEN, "خانه هوشمند (نمایشی)",
            "بایوس خانه هوشمند",
            "فقط صفحه نمایشی محلی را باز می‌کند؛ هیچ وسیله واقعی کنترل نمی‌شود.",
            "نمایشی و محلی"
        ),
        VoiceGuideEntry(
            "g-local-contacts-addresses", VoiceRisk.GREEN, "شماره‌ها و نشانی‌ها (محلی و نمایشی)",
            "بایوس شماره‌ها",
            "فقط نمونه‌های محلی/نمایشی روی گوشی را نشان می‌دهد؛ بدون تماس یا ارسال.",
            "نمایشی و محلی"
        ),

        VoiceGuideEntry(
            "g-today", VoiceRisk.GREEN, "امروزم را بچین",
            "بایوس امروزم را بچین",
            "حداکثر سه کارت واقعی روی گوشی؛ بدون کارت نمایشی.",
            "حافظه و برنامه‌ریزی"
        ),
        VoiceGuideEntry(
            "g-business-search", VoiceRisk.GREEN, "جست‌وجوی کسب‌وکار محلی همدان",
            "بایوس جست‌وجوی کسب‌وکار",
            "کسب‌وکارهای نمایشی همدان بر اساس محله، پیشنهاد و تخفیف؛ بدون ارسال واقعی.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-sales-lab", VoiceRisk.GREEN, "آزمایشگاه فروش هفت‌روزه",
            "بایوس آزمایشگاه فروش",
            "پیشنهاد هفت‌روزه مغازه با عدد سنجیده می‌شود؛ محلی و بدون کمپین، پیام یا پرداخت واقعی.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-campaign-network", VoiceRisk.GREEN, "همکاری تبلیغاتی فروشگاه‌های محلی",
            "بایوس همکاری تبلیغاتی",
            "کمپین نمایشی چند مغازه مکمل با کد ارجاع و داشبورد تجمیعی؛ بدون پیام، پرداخت یا داده شخصی مشتری.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-storefront", VoiceRisk.GREEN, "ویترین‌ساز هوشمند",
            "بایوس ویترین‌ساز",
            "عکس و گفتار فروشنده به پیش‌نویس محصول تبدیل می‌شود؛ انتشار فقط با تأیید فروشنده.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-tinyasr", VoiceRisk.GREEN, "تشخیص صدای فارسی TinyASR",
            "بایوس تشخیص صدای فارسی",
            "مدل فارسی روی خود گوشی کار می‌کند؛ صدا به سرور ارسال نمی‌شود.",
            "تنظیمات و حریم خصوصی"
        ),
        VoiceGuideEntry(
            "g-favorites", VoiceRisk.GREEN, "علاقه‌مندی‌ها و دسترسی سریع",
            "بایوس علاقه‌مندی‌ها",
            "بخش‌های سنجاق‌شده فقط روی گوشی می‌مانند.",
            "عمومی و راهنما"
        ),
        VoiceGuideEntry(
            "g-repeat-radar", VoiceRisk.GREEN, "رادار خرید تکراری",
            "بایوس رادار خرید",
            "موعد خرید بعدی از فاصله خریدهای قبلی روی همین گوشی حدس زده می‌شود؛ بدون خرید خودکار یا دادن سابقه به فروشگاه.",
            "زندگی شخصی"
        ),
        VoiceGuideEntry(
            "g-phone-test-checklist", VoiceRisk.GREEN, "چک‌لیست تست گوشی",
            "بایوس چک‌لیست تست گوشی",
            "نتیجه ده مورد تست و نسخه برنامه فقط روی گوشی می‌ماند؛ گزارش خودکار ارسال نمی‌شود.",
            "عمومی و راهنما"
        ),
        VoiceGuideEntry(
            "g-smart-qr-loyalty", VoiceRisk.GREEN, "باشگاه مشتریان QR بایوس",
            "بایوس باشگاه QR",
            "پایلوت محلی با داده ساختگی؛ امتیاز و پاداش واقعی، پیام یا پرداخت انجام نمی‌شود.",
            "کسب‌وکار"
        ),
        VoiceGuideEntry(
            "g-backup-audit", VoiceRisk.GREEN, "ممیزی پشتیبان‌گیری محلی",
            "بایوس ممیزی پشتیبان",
            "پوشش پشتیبان هر بخش روی همین گوشی نشان داده می‌شود؛ داده‌ای ارسال یا حذف نمی‌شود.",
            "عمومی و راهنما"
        ),
        VoiceGuideEntry(
            "g-subscriptions", VoiceRisk.GREEN, "مدیر اشتراک‌ها",
            "بایوس مدیر اشتراک‌ها",
            "اشتراک‌های شخصی، جمع ماهانه و روز تمدید شمسی فقط روی گوشی می‌مانند.",
            "مالی شخصی"
        ),
        VoiceGuideEntry(
            "g-global-search", VoiceRisk.GREEN, "جستجوی سراسری برنامه",
            "بایوس جستجوی سراسری",
            "در بخش‌های همین برنامه و اتاق فعال جست‌وجو می‌کند.",
            "عمومی و راهنما"
        ),
        VoiceGuideEntry(
            "g-backup", VoiceRisk.GREEN, "پشتیبان‌گیری و بازیابی",
            "بایوس پشتیبان‌گیری",
            "پشتیبان محلی روی گوشی؛ بدون ارسال خودکار به سرور.",
            "تنظیمات و حریم خصوصی"
        ),
        VoiceGuideEntry(
            "g-club", VoiceRisk.GREEN, "باشگاه مشتریان",
            "بایوس باشگاه مشتریان",
            "نمایشی و محلی؛ بدون پیام یا پرداخت واقعی.",
            "کسب‌وکار (محلی)"
        ),
        VoiceGuideEntry(
            "g-music", VoiceRisk.GREEN, "پخش و قطع موسیقی",
            "موسیقی را پخش کن",
            "پخش را به برنامه موسیقی گوشی می‌سپارد.",
            "ابزارهای سریع گوشی"
        ),
        VoiceGuideEntry(
            "g-vibrate", VoiceRisk.GREEN, "ویبره گوشی",
            "ویبره کن",
            "فقط ویبره کوتاه گوشی را اجرا می‌کند.",
            "ابزارهای سریع گوشی"
        ),

        // YELLOW: preview and touch confirmation only; never auto-executed.
        VoiceGuideEntry(
            "y-call", VoiceRisk.YELLOW, "تماس تلفنی",
            "با علی تماس بگیر",
            "نام در مخاطبین گوشی جست‌وجو می‌شود، نام و شماره پیش‌نمایش داده می‌شود و فقط با تأیید لمسی شماره‌گیر آماده باز می‌شود؛ تماس خودکار برقرار نمی‌شود.",
            "پیش‌نمایش و تأیید لمسی"
        ),
        VoiceGuideEntry(
            "y-sms", VoiceRisk.YELLOW, "ارسال پیام",
            "به علی پیام بفرست بگو سلام",
            "فقط پیش‌نمایش و تأیید لمسی؛ هیچ پیامی به‌صورت خودکار ارسال نمی‌شود.",
            "پیش‌نمایش و تأیید لمسی"
        ),
        VoiceGuideEntry(
            "y-order", VoiceRisk.YELLOW, "سفارش (پیش‌نویس محلی)",
            "سفارش صوتی غذا",
            "فقط پیش‌نویس محلی و تأیید لمسی؛ هیچ سفارش واقعی یا پرداختی انجام نمی‌شود.",
            "پیش‌نمایش و تأیید لمسی"
        ),
        VoiceGuideEntry(
            "y-search-map", VoiceRisk.YELLOW, "جستجو و نقشه",
            "نقشه بازار",
            "فقط پیش‌نمایش و تأیید لمسی کاربر قبل از بازکردن مسیر بیرونی.",
            "پیش‌نمایش و تأیید لمسی"
        ),

        // RED: strictly blocked, never executed.
        VoiceGuideEntry(
            "r-payment", VoiceRisk.RED, "پرداخت و انتقال پول",
            "پرداخت کن / کارت به کارت / انتقال پول",
            "مسدود — هرگز اجرا نمی‌شود و هیچ اتصال بانکی یا پرداختی وجود ندارد.",
            "فرمان‌های حساس و مسدود"
        ),
        VoiceGuideEntry(
            "r-delete", VoiceRisk.RED, "حذف و پاک‌سازی",
            "حذف کن / حذف همه / پاک کن",
            "مسدود — فرمان صوتی هیچ داده‌ای را حذف یا پاک‌سازی نمی‌کند.",
            "فرمان‌های حساس و مسدود"
        ),
        VoiceGuideEntry(
            "r-home-critical", VoiceRisk.RED, "تجهیزات حساس خانه",
            "قفل در / دزدگیر / بخاری",
            "مسدود — کنترل صوتی تجهیزات ایمنی و گرمایشی مجاز نیست.",
            "فرمان‌های حساس و مسدود"
        ),
        VoiceGuideEntry(
            "r-secrets", VoiceRisk.RED, "کدها و رمزهای حساس",
            "کد تأیید / رمز دوم / رمز پویا / شماره کارت",
            "مسدود — هیچ کد پیامکی، رمز یا شماره کارتی پذیرفته یا ارسال نمی‌شود.",
            "فرمان‌های حساس و مسدود"
        ),
        VoiceGuideEntry(
            "r-gov", VoiceRisk.RED, "ورود و درگاه‌های دولتی",
            "ورود دولتی / درگاه دولتی / پنجره ملی",
            "مسدود — ورود یا استعلام دولتی از طریق صدا انجام نمی‌شود.",
            "فرمان‌های حساس و مسدود"
        )
    )
}

/** Pure search, filter, and labeling logic for the voice commands guide. */
object VoiceCommandsGuideOps {
    fun normalize(raw: String): String = raw
        .lowercase()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200c', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countFa(count: Int): String = toPersianDigits(count.toString())

    fun riskTitleFa(risk: VoiceRisk): String = when (risk) {
        VoiceRisk.GREEN -> "سبز"
        VoiceRisk.YELLOW -> "زرد"
        VoiceRisk.RED -> "قرمز"
    }

    fun riskBadgeFa(risk: VoiceRisk): String = when (risk) {
        VoiceRisk.GREEN -> "سبز — اجرا روی گوشی"
        VoiceRisk.YELLOW -> "زرد — فقط پیش‌نمایش و تأیید لمسی"
        VoiceRisk.RED -> "قرمز — مسدود (اجرا نمی‌شود)"
    }

    fun filter(
        entries: List<VoiceGuideEntry>,
        selectedRisk: VoiceRisk? = null,
        query: String = ""
    ): List<VoiceGuideEntry> {
        val tokens = normalize(query).split(' ').filter { it.isNotEmpty() }
        return entries.filter { entry ->
            val riskOk = selectedRisk == null || entry.risk == selectedRisk
            val haystack = normalize(
                "${entry.titleFa} ${entry.samplePhraseFa} ${entry.boundaryFa} ${entry.categoryFa} ${riskTitleFa(entry.risk)}"
            )
            val queryOk = tokens.all { it in haystack }
            riskOk && queryOk
        }
    }

    /** Commands the «؟» list may run by touch: green runs on the
     *  phone, yellow only opens its preview for touch confirmation.
     *  Red commands are never listed as executable. */
    fun executable(entries: List<VoiceGuideEntry> = VoiceCommandsGuideCatalog.entries): List<VoiceGuideEntry> =
        entries.filter { it.risk != VoiceRisk.RED }

    /**
     * Nearby commands for a phrase the parser did not understand
     * (rosa, 2026-12-29): rank executable entries by shared words
     * and shared letter pairs with the heard phrase, so a near miss
     * like «چراغ را روشن کن» still surfaces «چراغ‌قوه». When nothing
     * is close, fall back to the most useful everyday commands
     * instead of leaving the user with an empty list.
     */
    fun nearby(
        heardRaw: String,
        entries: List<VoiceGuideEntry> = VoiceCommandsGuideCatalog.entries,
        limit: Int = 5
    ): List<VoiceGuideEntry> {
        val heard = normalize(heardRaw)
            .removePrefix("بایوس ").removePrefix("دستیار ").removePrefix("امید ")
        val heardWords = heard.split(' ').filter { it.length >= 2 }.toSet()
        fun bigrams(text: String): Set<String> =
            text.replace(" ", "").windowed(2).toSet()
        val heardBigrams = bigrams(heard)
        val scored = executable(entries).map { entry ->
            val hay = normalize(
                "${entry.titleFa} ${entry.samplePhraseFa} ${entry.executablePhraseFa} ${entry.categoryFa}"
            )
            val words = hay.split(' ').filter { it.length >= 2 }.toSet()
            val sharedWords = heardWords.intersect(words).size
            val sharedBigrams = heardBigrams.intersect(bigrams(hay)).size
            val substringBonus = when {
                heard.isNotBlank() && heard in hay -> 6
                words.any { it.length >= 3 && it in heard } -> 3
                else -> 0
            }
            entry to (sharedWords * 4 + sharedBigrams + substringBonus)
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
        if (scored.isNotEmpty()) return scored.take(limit)
        val fallbackIds = listOf("g-time", "g-torch", "g-reminder", "g-business-search", "g-guide")
        return fallbackIds.mapNotNull { id -> entries.firstOrNull { it.id == id } }.take(limit)
    }

    fun counts(entries: List<VoiceGuideEntry>): Triple<Int, Int, Int> = Triple(
        entries.count { it.risk == VoiceRisk.GREEN },
        entries.count { it.risk == VoiceRisk.YELLOW },
        entries.count { it.risk == VoiceRisk.RED }
    )
}

package ir.baios.toolbox.voice

import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.PersianReminderParser

/** Risk classes from the board decision: green runs with the result shown,
 *  yellow needs a full preview plus a touch confirmation, red is refused. */
enum class VoiceRisk { GREEN, YELLOW, RED }

data class VoiceCommand(
    val action: String,
    val risk: VoiceRisk,
    val text: String,
    val target: String = "",
    val body: String = "",
    val minutes: Int? = null,
)

/** Pure Persian voice-command parser; mirror of app/voice-commands.js.
 *  No side effects here: the host shows the heard text and the understood
 *  action, then executes green actions or asks for touch confirmation. */
object VoiceCommandParser {
    private val redPhrases = listOf(
        "پرداخت کن", "پرداخت قبض", "کارت به کارت", "انتقال پول", "پول بفرست",
        "حذف کن", "حذف همه", "پاک کن", "پاکسازی",
        "قفل در", "دزدگیر", "بخاری",
        "کد پیامکی", "کد تایید", "کد تأیید", "کد ورود",
        "رمز عبور", "رمز کارت", "رمز دوم", "رمز پویا", "شماره کارت",
        "حساب دولتی", "ورود دولتی", "سایت دولتی", "درگاه دولتی", "پنجره ملی",
        "ثبت نام سخا", "استعلام دهک",
    )
    private val numberWords = mapOf(
        "یک" to 1, "دو" to 2, "سه" to 3, "چهار" to 4, "پنج" to 5, "شش" to 6,
        "هفت" to 7, "هشت" to 8, "نه" to 9, "ده" to 10, "یازده" to 11,
        "دوازده" to 12, "سیزده" to 13, "چهارده" to 14, "پانزده" to 15,
        "بیست" to 20, "سی" to 30, "چهل" to 40, "پنجاه" to 50, "شصت" to 60,
    )

    fun normalize(raw: String): String {
        var t = raw.lowercase().replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ')
            .replace(Regex("[«»\"'.،!؟?]"), " ").replace(Regex("\\s+"), " ").trim()
        t = t.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("")
        // «بایوس» is the in-session address word: «بایوس چراغ‌قوه را
        // روشن کن» parses exactly like the bare command. Strip it (and
        // the older address words) repeatedly so a doubled address
        // still works; a bare «بایوس» is left for parse() to handle.
        var stripped = t
        while (true) {
            val next = stripped.removePrefix("امید ")
                .removePrefix("بایوس ").removePrefix("دستیار ")
            if (next == stripped) break
            stripped = next
        }
        return stripped
    }

    private fun minutesIn(t: String): Int? {
        Regex("(\\d+)\\s*دقیقه").find(t)?.let { return it.groupValues[1].toInt() }
        for ((word, value) in numberWords) if ("$word دقیقه" in t) return value
        if ("نیم ساعت" in t) return 30
        if ("یک ساعت" in t) return 60
        return null
    }

    private fun after(t: String, vararg markers: String): String {
        for (marker in markers) {
            val idx = t.indexOf(marker)
            if (idx >= 0) return t.substring(idx + marker.length).trim()
        }
        return ""
    }

    /**
     * The six phone shortcuts shown as chips (ShortcutRow.names).
     * Rosa's phone test (2026-12-25): «ساعت», «تقویم» and
     * «ماشین حساب» were understood, but bare «گالری», «تنظیمات» and
     * «مخاطبین» were not, because only «برنامه … را باز کن» reached
     * shortcut_open. So a bare shortcut name (and its common
     * synonyms) now opens it too, with or without «را باز کن».
     * Exact match after stripping the open-phrase, so a note like
     * «یادت باشه گالری را ببینم» never opens the gallery.
     * «ساعت» alone still tells the time and «تقویم» alone still
     * opens the Jalali room calendar; those two need an explicit
     * open-phrase («ساعت را باز کن», «برنامه تقویم گوشی را باز کن»).
     */
    private fun shortcutName(t: String): String? {
        val explicitOpen = listOf(
            "باز کن", "بازش کن", "بیار", "نشان بده", "برنامه", "اپ", "گوشی",
        ).any { it in t }
        var name = t.removePrefix("برنامه ").removePrefix("اپ ")
        var changed = true
        while (changed) {
            changed = false
            for (suffix in listOf(
                " را باز کن", " رو باز کن", " را بازش کن", " بازش کن",
                " را بیار", " بیار", " را نشان بده", " نشان بده",
                " باز کن", " گوشی", " من",
            )) {
                if (name.endsWith(suffix)) {
                    name = name.removeSuffix(suffix).trim()
                    changed = true
                }
            }
        }
        return when (name) {
            "ماشین حساب", "ماشینحساب" -> "ماشین حساب"
            "گالری", "گالری عکس", "عکس ها", "عکسها", "آلبوم", "آلبوم عکس" -> "گالری"
            "تنظیمات" -> "تنظیمات"
            "مخاطبین", "مخاطب ها", "دفترچه تلفن", "دفتر تلفن" -> "مخاطبین"
            "ساعت" -> if (explicitOpen) "ساعت" else null
            "تقویم" -> if (explicitOpen) "تقویم" else null
            else -> null
        }
    }

    fun parse(raw: String, today: JalaliDate = JalaliCalendar.today()): VoiceCommand {
        val t = normalize(raw)
        if (t.isEmpty()) return VoiceCommand("unknown", VoiceRisk.GREEN, t)
        // Session control for continuous conversation. Exact match only,
        // so a note like «یادت باشه کار تمام شد» never closes the
        // session. «بایوس تمام» arrives here as «تمام» after the
        // address word is stripped in normalize().
        if (t == "تمام") return VoiceCommand("session_end", VoiceRisk.GREEN, t)
        if (t == "بایوس") return VoiceCommand("session_prompt", VoiceRisk.GREEN, t)
        redPhrases.firstOrNull { it in t }?.let {
            return VoiceCommand("refused", VoiceRisk.RED, t, body = it)
        }
        // Smart reminder, as in the last smart-assistant version:
        // «یک روز در میان ساعت ۸ صبح ورزش کنم» is understood whole —
        // task, Jalali date, clock time and repeat interval — and
        // stored on the phone. Checked before section names so a
        // reminder mentioning ورزش/تقویم never opens another page.
        PersianReminderParser.parse(t, today)?.let { parsed ->
            return VoiceCommand(
                "smart_reminder_create", VoiceRisk.GREEN, t,
                body = t, target = parsed.title
            )
        }
        shortcutName(t)?.let {
            return VoiceCommand("shortcut_open", VoiceRisk.GREEN, t, target = it)
        }
        // Omid batch 1 (17 idea photos): open named apps by voice,
        // bare name or with «را باز کن». Exact-name match only, so a
        // note mentioning Telegram never opens it.
        run {
            var name = t.removePrefix("برنامه ").removePrefix("اپ ")
            for (suffix in listOf(" را باز کن", " رو باز کن", " را بیار", " باز کن", " را نشان بده")) {
                if (name.endsWith(suffix)) name = name.removeSuffix(suffix).trim()
            }
            val app = when (name) {
                "تلگرام" -> "تلگرام"
                "اینستاگرام", "اینستا" -> "اینستاگرام"
                "ایتا", "پیام رسان ایتا" -> "ایتا"
                "ایمیل", "پست الکترونیک", "جی میل", "جیمیل" -> "ایمیل"
                "مرورگر", "مرورگر اینترنت", "اینترنت" -> "مرورگر"
                else -> null
            }
            if (app != null) return VoiceCommand("app_open", VoiceRisk.GREEN, t, target = app)
        }
        if ("فیلترشکن" in t || "وی پی ان" in t) {
            return VoiceCommand("vpn_open", VoiceRisk.GREEN, t)
        }
        // Yellow: preview + touch confirmation, never automatic.
        if (Regex("(پیام|پیامک).*(بفرست|ارسال کن)").containsMatchIn(t) || t.startsWith("ارسال پیام به")) {
            return VoiceCommand("message_prepare", VoiceRisk.YELLOW, t,
                target = after(t, "ارسال پیام به", "پیام بفرست به", "به").substringBefore(" بگو").trim(),
                body = after(t, "بگو", "بنویس"))
        }
        if ("تماس بگیر" in t || "زنگ بزن" in t) {
            // «با روحام تماس بگیر» / «به روحام زنگ بزن» put the name
            // BEFORE the verb; «تماس بگیر با روحام» puts it after.
            // The old extraction kept «روحام تماس بگیر» as the target,
            // its digits were empty, and an empty dialer opened
            // (rosa's phone test, 2026-12-29). Extract the name only;
            // the host then looks it up in contacts.
            val name = when {
                t.startsWith("با ") && " تماس بگیر" in t ->
                    t.removePrefix("با ").substringBefore(" تماس بگیر").trim()
                t.startsWith("به ") && " زنگ بزن" in t ->
                    t.removePrefix("به ").substringBefore(" زنگ بزن").trim()
                "تماس بگیر با" in t -> after(t, "تماس بگیر با")
                "زنگ بزن به" in t -> after(t, "زنگ بزن به")
                else -> t.removeSuffix("تماس بگیر").removeSuffix("زنگ بزن")
                    .removePrefix("با ").removePrefix("به ").trim()
            }.removeSuffix(" را").removeSuffix(" رو").trim()
            return VoiceCommand("call_prepare", VoiceRisk.YELLOW, t, target = name)
        }
        if ("صف سفارش" in t || "صف سفارشات" in t) {
            return VoiceCommand("order_queue_open", VoiceRisk.GREEN, t)
        }
        if ("سفارش صوتی" in t || "خرید صوتی" in t) {
            // Yellow: preview + touch saves a local draft only; nothing
            // is sent to a shop and no payment happens.
            return VoiceCommand("order_prepare", VoiceRisk.YELLOW, t,
                body = after(t, "سفارش صوتی", "خرید صوتی").trim())
        }
        if ("آخرین تماس گیرنده" in t || "آخرین تماس" in t || "کی زنگ زد" in t || "تماس های اخیر" in t) {
            return VoiceCommand("voice_soon_feature", VoiceRisk.GREEN, t, target = "last_caller", body = "آخرین تماس‌گیرنده")
        }
        if (t == "شماره ها" || "دفتر شماره" in t || "شماره های ذخیره شده" in t || "کارت های ذخیره شده" in t) {
            // Only numbers the user saved in this app by touch-confirmed
            // voice; contacts are never read.
            return VoiceCommand("saved_numbers_show", VoiceRisk.GREEN, t)
        }
        if (t == "نشانی ها" || t == "آدرس ها" || "همه نشانی ها" in t || "آدرس های ذخیره شده" in t || "نشانی های ذخیره شده" in t) {
            return VoiceCommand("addresses_show", VoiceRisk.GREEN, t)
        }
        if ("پیش نویس سفارش" in t || "سفارش های ذخیره شده" in t) {
            return VoiceCommand("order_drafts_show", VoiceRisk.GREEN, t)
        }
        if ("خانه هوشمند" in t || "کنترل خانه هوشمند" in t) {
            return VoiceCommand("smart_home_demo", VoiceRisk.GREEN, t, target = "overview", body = "خانه هوشمند (نمایشی)")
        }
        if ("سفارش" in t || "رزرو" in t) return VoiceCommand("order_prepare", VoiceRisk.YELLOW, t, body = t)
        if ("لامپ" in t) return VoiceCommand("lamp", VoiceRisk.YELLOW, t)
        if ("کارت ویزیت" in t) {
            return VoiceCommand("business_card", VoiceRisk.YELLOW, t,
                target = after(t, "کارت ویزیت").substringBefore(" شماره").trim(),
                body = after(t, "شماره"))
        }
        if ("رویداد" in t || "قرار ملاقات" in t || "جلسه بگذار" in t) {
            return VoiceCommand("event_prepare", VoiceRisk.YELLOW, t,
                body = after(t, "رویداد", "قرار ملاقات", "جلسه بگذار").ifBlank { t })
        }
        if (("آدرس" in t && ("ذخیره" in t || "ثبت" in t)) || "موقعیتم را ذخیره" in t) {
            val kind = when {
                "خانه" in t -> "خانه"
                "محل کار" in t || "دفتر" in t -> "محل کار"
                else -> "نشانی"
            }
            return VoiceCommand("address_save", VoiceRisk.YELLOW, t, target = kind,
                body = after(t, "آدرس خانه", "آدرس محل کار", "آدرس دفتر", "آدرس")
                    .removePrefix("را").removePrefix("ثبت کن").removePrefix("ذخیره کن").trim())
        }
        if ("ذخیره" in t && ("مخاطب" in t || "شماره" in t)) {
            return VoiceCommand("contact_save", VoiceRisk.YELLOW, t,
                target = after(t, "مخاطب").substringBefore(" شماره").trim(),
                body = after(t, "شماره"))
        }
        val compact = t.replace(" ", "")
        if ("جستوجویکسبوکار" in compact || "جستجویکسبوکار" in compact || "کسبوکارمحلی" in compact) {
            return VoiceCommand("business_search_open", VoiceRisk.GREEN, t)
        }
        if (t == "جستجو" || t == "جستجوی سراسری" || t == "جستجوی برنامه" ||
            t == "جستجو در برنامه" || t == "جستجوی محلی"
        ) {
            return VoiceCommand("global_search_open", VoiceRisk.GREEN, t)
        }
        if ("جستجو" in t || "گوگل" in t || "سرچ" in t) {
            val q = after(t, "جستجو کن", "گوگل کن", "سرچ کن", "جستجو", "گوگل", "سرچ")
                .removeSuffix("را").trim()
            return VoiceCommand("web_search", VoiceRisk.YELLOW, t, body = q.ifBlank { t })
        }
        if ("نقشه محله" in t || "نقشه زنده محله" in t) {
            return VoiceCommand("neighborhood_map_open", VoiceRisk.GREEN, t)
        }
        if ("رسید اعتماد" in t || "رسیدهای اعتماد" in t) {
            return VoiceCommand("trust_receipts_open", VoiceRisk.GREEN, t)
        }
        if ("بلیت ظرفیت" in t || "بلیط ظرفیت" in t || "ظرفیت زنده" in t) {
            return VoiceCommand("capacity_ticket_open", VoiceRisk.GREEN, t)
        }
        if ("چرا این پیام" in t || "این پیام چرا" in t || "کنترل سکوت" in t) {
            return VoiceCommand("why_message_open", VoiceRisk.GREEN, t)
        }
        if ("هفته من" in t || "گزارش هفته" in t || "خلاصه هفته" in t) {
            return VoiceCommand("my_week_open", VoiceRisk.GREEN, t)
        }
        if ("مغازه چه می بیند" in t || "مغازه چه میبیند" in t || "مغازه چی می بیند" in t || "مغازه چی میبیند" in t) {
            return VoiceCommand("shop_visibility_open", VoiceRisk.GREEN, t)
        }
        if ("ظرفیت خالی" in t) {
            return VoiceCommand("open_slots_open", VoiceRisk.GREEN, t)
        }
        if ("سبد همسایه" in t) {
            return VoiceCommand("neighbor_baskets_open", VoiceRisk.GREEN, t)
        }
        if ("منوی کافه" in t || "منوی سه بعدی" in t || "کافه سه بعدی" in t) {
            return VoiceCommand("cafe_menu_open", VoiceRisk.GREEN, t)
        }
        if ("مغازه های مکمل" in t || "مغازه مکمل" in t || "فروشگاه های مکمل" in t) {
            return VoiceCommand("partner_shops_open", VoiceRisk.GREEN, t)
        }
        if ("هدف خرید" in t) {
            return VoiceCommand("shopping_goal_open", VoiceRisk.GREEN, t)
        }
        if ("مغازه تازه" in t || "کشف مغازه" in t) {
            return VoiceCommand("discover_new_shop_open", VoiceRisk.GREEN, t)
        }
        if ("گزارش شبانه" in t) {
            return VoiceCommand("nightly_report_open", VoiceRisk.GREEN, t)
        }
        val compactStorefront = t.replace(" ", "")
        if ("ویترینساز" in compactStorefront) {
            return VoiceCommand("smart_storefront_open", VoiceRisk.GREEN, t)
        }
        if ("منظومه" in t || "دنیای زندگی" in t) {
            return VoiceCommand("life_orbit_open", VoiceRisk.GREEN, t)
        }
        if ("اوقات شرعی" in t || "اذان" in t) {
            return VoiceCommand("prayer_times_open", VoiceRisk.GREEN, t)
        }
        if ("ماژول ها" in t || "ماژولها" in t) {
            return VoiceCommand("life_modules_open", VoiceRisk.GREEN, t)
        }
        if ("تنظیمات و حالت شب" in t || "تنظیمات بایوس" in t || "تنظیمات برنامه" in t ||
            "تنظیمات اپ" in t || "صفحه تنظیمات" in t || "حالت شب" in t || "نمای شب" in t
        ) {
            return VoiceCommand("app_settings_open", VoiceRisk.GREEN, t)
        }
        if ("پروفایل" in t || "حساب کاربری" in t || "حساب من" in t ||
            "ورود و ثبت نام" in t || "ورود و ثبت‌نام" in t
        ) {
            return VoiceCommand("profile_open", VoiceRisk.GREEN, t)
        }
        if ("tinyasr" in t || "تاینی ای اس ار" in t || "تشخیص صدای فارسی" in t || "مدل صدای فارسی" in t) {
            return VoiceCommand("tinyasr_open", VoiceRisk.GREEN, t)
        }
        if ("دسترسی پذیری" in t || "دسترسی‌پذیری" in t || "متن بزرگ" in t || "کنتراست" in t) {
            return VoiceCommand("accessibility_open", VoiceRisk.GREEN, t)
        }
        if ("علاقه مندی" in t || "علاقه‌مندی" in t || "دسترسی سریع" in t || "سنجاق" in t) {
            return VoiceCommand("favorites_open", VoiceRisk.GREEN, t)
        }
        if ("آزمایشگاه فروش" in t || "آزمایش فروش" in t || "فروش هفت روزه" in t || "فروش هفت‌روزه" in t) {
            return VoiceCommand("sales_lab_open", VoiceRisk.GREEN, t)
        }
        if ("همکاری تبلیغاتی" in t || "کمپین محلی" in t || "شبکه کمپین" in t) {
            return VoiceCommand("campaign_network_open", VoiceRisk.GREEN, t)
        }
        if ("کارمندان دیجیتال" in t || "الهام را صدا کن" in t || "الهام بهایاب" in t) {
            return VoiceCommand("digital_employees_open", VoiceRisk.GREEN, t)
        }
        if ("رادار خرید" in t || "خرید تکراری" in t || "موعد خرید" in t) {
            return VoiceCommand("repeat_radar_open", VoiceRisk.GREEN, t)
        }
        if ("چک لیست تست گوشی" in t || "چک‌لیست تست گوشی" in t || "تست گوشی" in t) {
            return VoiceCommand("phone_test_checklist_open", VoiceRisk.GREEN, t)
        }
        if ("باشگاه qr" in t || "باشگاه مشتریان qr" in t || "وفاداری qr" in t) {
            return VoiceCommand("smart_qr_loyalty_open", VoiceRisk.GREEN, t)
        }
        if ("ممیزی پشتیبان" in t || "پوشش پشتیبان" in t) {
            return VoiceCommand("backup_audit_open", VoiceRisk.GREEN, t)
        }
        if ("مدیر اشتراک" in t || "اشتراک ها" in t || "اشتراک‌ها" in t) {
            return VoiceCommand("subscriptions_open", VoiceRisk.GREEN, t)
        }
        if ("حالت ساده" in t || "کم حواس پرتی" in t || "کم‌حواس‌پرتی" in t || "نمای ساده" in t) {
            return VoiceCommand("simple_mode_open", VoiceRisk.GREEN, t)
        }
        if ("آموزش شروع کار" in t || "شروع کار" in t || "راهنمای شروع" in t || "تور برنامه" in t) {
            return VoiceCommand("onboarding_tour_open", VoiceRisk.GREEN, t)
        }
        if ("بازخورد" in t || "گزارش اشکال" in t || "ثبت اشکال" in t) {
            return VoiceCommand("feedback_open", VoiceRisk.GREEN, t)
        }
        if ("درباره برنامه" in t || "درباره اپ" in t || "نسخه برنامه" in t || "شماره نسخه" in t) {
            return VoiceCommand("about_app_open", VoiceRisk.GREEN, t)
        }
        if ("پشتیبان گیری" in t || "پشتیبان‌گیری" in t || "بازیابی پشتیبان" in t || "بکاپ" in t) {
            return VoiceCommand("backup_open", VoiceRisk.GREEN, t)
        }
        if ("مرکز اعلان‌ها" in t || "مرکز اعلان ها" in t || "مرکز اعلان" in t ||
            "صفحه اعلان‌ها" in t || "صفحه اعلان ها" in t ||
            "اعلان‌های بایوس" in t || "اعلان های بایوس" in t ||
            "اعلان‌های یادآور" in t || "اعلان های یادآور" in t ||
            "تنظیمات اعلان" in t || "مدیریت اعلان" in t
        ) {
            return VoiceCommand("notifications_center_open", VoiceRisk.GREEN, t)
        }
        ir.baios.toolbox.modules.ModuleDepthCatalog.matchVoice(t)?.let { entry ->
            return VoiceCommand("module_depth_open", VoiceRisk.GREEN, t, target = entry.id, body = entry.titleFa)
        }
        if ("حافظه دوم" in t) {
            return VoiceCommand("second_memory_open", VoiceRisk.GREEN, t)
        }
        if ("درخت زندگی" in t) {
            return VoiceCommand("tree_of_life_open", VoiceRisk.GREEN, t)
        }
        if ("باغ روابط انسانی" in t || "باغ روابط" in t) {
            return VoiceCommand("relationship_garden_open", VoiceRisk.GREEN, t)
        }
        if ("حالت مغازه" in t || "گزارش پایان روز" in t || "تور نمونه مغازه" in t || "تور مغازه" in t) {
            return VoiceCommand("shop_mode_open", VoiceRisk.GREEN, t)
        }
        if ("گزارش صبحگاهی" in t || "مدیر روز" in t) {
            return VoiceCommand("morning_report_open", VoiceRisk.GREEN, t)
        }
        if ("صندوق ورودی زندگی" in t || "صندوق ورودی" in t || "کارهای فراموش شده" in t || "کارهای فراموش‌شده" in t) {
            return VoiceCommand("life_inbox_open", VoiceRisk.GREEN, t)
        }
        if ("موضوع ها و پیام های مدیر" in t || "موضوعها و پیامهای مدیر" in t ||
            "موضوع های مدیر" in t || "پیام های مدیر" in t || "اشتراک موضوعی" in t
        ) {
            return VoiceCommand("topics_messages_open", VoiceRisk.GREEN, t)
        }
        if ("صندوق مالی" in t || "طلب و بدهی" in t || "پولم کجا رفت" in t) {
            return VoiceCommand("finance_box_open", VoiceRisk.GREEN, t)
        }
        if ("رسید واریز" in t) {
            return VoiceCommand("deposit_receipt_open", VoiceRisk.GREEN, t)
        }
        if ("نگهبان مهلت" in t || "مهلت و سررسید" in t) {
            return VoiceCommand("deadline_guardian_open", VoiceRisk.GREEN, t)
        }
        if ("چک لیست باشگاه" in t || "چک‌لیست باشگاه" in t || "پل باشگاه" in t || "چک لیست نمونه" in t) {
            return VoiceCommand("club_checklist_open", VoiceRisk.GREEN, t)
        }
        if ("باشگاه مشتریان" in t || "باشگاه مشتری" in t) {
            return VoiceCommand("customer_club_open", VoiceRisk.GREEN, t)
        }
        if ("پیگیری مشتری برگشتی" in t || "مشتری برگشتی" in t) {
            return VoiceCommand("returning_customers_open", VoiceRisk.GREEN, t)
        }
        if ("تقویم محله" in t || "تقویم زنده محله" in t || "تقویم شمسی محله" in t) {
            return VoiceCommand("neighborhood_calendar_open", VoiceRisk.GREEN, t)
        }
        if ("تقویم" in t) {
            return VoiceCommand("room_calendar_open", VoiceRisk.GREEN, t)
        }
        if ("بازارچه همسایه" in t || "بازارچه محله" in t) {
            return VoiceCommand("neighbor_market_open", VoiceRisk.GREEN, t)
        }
        if ("خدمت همسایه" in t || "خدمات همسایه" in t || "خدمت محله" in t) {
            return VoiceCommand("neighbor_service_open", VoiceRisk.GREEN, t)
        }
        if ("گمشده محله" in t || "گمشده و پیداشده" in t || "پیداشده محله" in t || "اشیای گمشده" in t) {
            return VoiceCommand("lost_found_open", VoiceRisk.GREEN, t)
        }
        if ("همسفری محله" in t || "همسفری" in t || "همسفر محله" in t) {
            return VoiceCommand("carpool_open", VoiceRisk.GREEN, t)
        }
        if ("کلاس محله" in t || "کلاس و آموزش محله" in t || "آموزش محله" in t) {
            return VoiceCommand("neighborhood_classes_open", VoiceRisk.GREEN, t)
        }
        if ("آشپزخانه همسایه" in t || "آشپزخانه محله" in t) {
            return VoiceCommand("neighborhood_kitchen_open", VoiceRisk.GREEN, t)
        }
        if ("تعمیرکار محله" in t || "تعمیرات خانه" in t) {
            return VoiceCommand("neighborhood_repair_open", VoiceRisk.GREEN, t)
        }
        if ("باغ و گل محله" in t || "باغ و گل" in t) {
            return VoiceCommand("neighborhood_flowers_open", VoiceRisk.GREEN, t)
        }
        if ("نگهداری کودک و سالمند" in t || "نگهداری کودک" in t || "همراهی سالمند" in t) {
            return VoiceCommand("neighborhood_care_open", VoiceRisk.GREEN, t)
        }
        if ("حیوان خانگی محله" in t || "حیوان خانگی" in t || "نگهداری حیوان خانگی" in t) {
            return VoiceCommand("neighborhood_pets_open", VoiceRisk.GREEN, t)
        }
        if ("جلسه و دورهمی محله" in t || "جلسه و دورهمی" in t || "دورهمی محله" in t || "جلسه همسایه ها" in t || "جلسه همسایه‌ها" in t) {
            return VoiceCommand("neighborhood_gatherings_open", VoiceRisk.GREEN, t)
        }
        if ("امنیت و هشدار محله" in t || "هشدار محله" in t || "امنیت محله" in t || "اطلاعیه محله" in t) {
            return VoiceCommand("neighborhood_alerts_open", VoiceRisk.GREEN, t)
        }
        if ("خرید روزانه محله" in t || "خرید روزانه" in t || "نیازهای روزانه محله" in t) {
            return VoiceCommand("neighborhood_daily_shopping_open", VoiceRisk.GREEN, t)
        }
        if ("ورزش محله" in t || "ورزش و بازی محله" in t || "بازی محله" in t) {
            return VoiceCommand("neighborhood_sports_open", VoiceRisk.GREEN, t)
        }
        if ("نقشه" in t || "مسیر" in t || "چطور برم" in t) {
            val q = after(t, "نقشه", "مسیر", "چطور برم به", "چطور برم")
                .removeSuffix("را نشان بده").removeSuffix("را").trim()
            return VoiceCommand("maps_search", VoiceRisk.YELLOW, t, body = q.ifBlank { t })
        }
        // Green: phone hardware, low-risk and reversible.
        if ("چراغ قوه" in t) {
            return VoiceCommand(if ("خاموش" in t) "flashlight_off" else "flashlight_on", VoiceRisk.GREEN, t)
        }
        if ("چراغ صفحه" in t || "نور صفحه" in t) return VoiceCommand("screen_light", VoiceRisk.GREEN, t)
        if ("ویبره" in t || "لرزش" in t) return VoiceCommand("vibrate", VoiceRisk.GREEN, t)
        if (Regex("(صدا|ولوم).*(زیاد|بالا|بیشتر|بلندتر|بلند تر)").containsMatchIn(t)) return VoiceCommand("volume_up", VoiceRisk.GREEN, t)
        if (Regex("(صدا|ولوم).*(کم|پایین|کمتر|آهسته تر|آهستهتر|یواش تر)").containsMatchIn(t)) return VoiceCommand("volume_down", VoiceRisk.GREEN, t)
        if ("بی صدا" in t || "سایلنت" in t) return VoiceCommand("volume_mute", VoiceRisk.GREEN, t)
        if ("باتری" in t) return VoiceCommand("battery", VoiceRisk.GREEN, t)
        if ("قطب نما" in t) return VoiceCommand("compass", VoiceRisk.GREEN, t)
        if ("نور محیط" in t || "نورسنج" in t) return VoiceCommand("lux", VoiceRisk.GREEN, t)
        if ("تراز" in t) return VoiceCommand("level", VoiceRisk.GREEN, t)
        if ("ذره بین" in t) return VoiceCommand("magnifier", VoiceRisk.GREEN, t)
        if ("صوت سنج" in t || "شدت صدا" in t) return VoiceCommand("sound_level", VoiceRisk.GREEN, t)
        if ("سلفی" in t) return VoiceCommand("camera_selfie", VoiceRisk.GREEN, t)
        if ("عکس بگیر" in t || "عکس بنداز" in t || "دوربین" in t) return VoiceCommand("camera_open", VoiceRisk.GREEN, t)
        if ("ادامه پخش" in t || "پخش را ادامه" in t || "ادامه بده" in t && "آهنگ" in t) {
            return VoiceCommand("music_play", VoiceRisk.GREEN, t)
        }
        if (Regex("(آهنگ|موسیقی).*(تصادفی|شانسی)").containsMatchIn(t) || "یه آهنگ بزن" in t || "یک آهنگ بزن" in t) {
            return VoiceCommand("music_random", VoiceRisk.GREEN, t)
        }
        if (("آهنگ" in t || "خواننده" in t) && ("پخش کن" in t || "بزن" in t)) {
            val q = after(t, "آهنگ", "خواننده").removeSuffix("را پخش کن")
                .removeSuffix("پخش کن").removeSuffix("را بزن").removeSuffix("بزن")
                .removeSuffix("را").trim()
            if (q.isNotBlank() && q !in listOf("بعدی", "قبلی")) {
                return VoiceCommand("music_search", VoiceRisk.GREEN, t, body = q)
            }
        }
        if (Regex("(آهنگ|موسیقی).*بعدی").containsMatchIn(t)) return VoiceCommand("music_next", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*قبلی").containsMatchIn(t)) return VoiceCommand("music_prev", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*(ادامه|پخش کن|بزن)").containsMatchIn(t)) return VoiceCommand("music_play", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*(قطع|توقف|نگه دار)").containsMatchIn(t)) return VoiceCommand("music_pause", VoiceRisk.GREEN, t)
        // Green: goals, tasks, saved addresses, selected shortcuts.
        if ("هدفم" in t || "هدف اضافه" in t || "هدف بنویس" in t) {
            return VoiceCommand("goal_add", VoiceRisk.GREEN, t,
                body = after(t, "هدفم اینه", "هدفم", "هدف اضافه کن", "هدف بنویس").trim())
        }
        if ("هدف" in t) return VoiceCommand("goals_show", VoiceRisk.GREEN, t)
        if ("کار اضافه" in t || "به کارهام اضافه" in t || "تسک" in t) {
            return VoiceCommand("task_add", VoiceRisk.GREEN, t,
                body = after(t, "کار اضافه کن", "به کارهام اضافه کن", "تسک").trim())
        }
        if ("کارهای امروز" in t || "کارها" in t || "لیست کار" in t) {
            return VoiceCommand("tasks_show", VoiceRisk.GREEN, t)
        }
        if ("آدرس خانه" in t || "نشانی خانه" in t) {
            return VoiceCommand("address_show", VoiceRisk.GREEN, t, target = "خانه")
        }
        if ("آدرس محل کار" in t || "نشانی دفتر" in t) {
            return VoiceCommand("address_show", VoiceRisk.GREEN, t, target = "محل کار")
        }
        if ("میانبرها" in t) return VoiceCommand("shortcuts_show", VoiceRisk.GREEN, t)
        if (("برنامه" in t || "اپ" in t) && ("باز کن" in t || "بیار" in t)) {
            return VoiceCommand("shortcut_open", VoiceRisk.GREEN, t,
                target = after(t, "برنامه", "اپ").substringBefore(" را").trim())
        }
        if (("موسیقی" in t || "آهنگ" in t) && ("باز کن" in t || "بیار" in t)) {
            return VoiceCommand("music_open", VoiceRisk.GREEN, t)
        }
        if ("پیشنهاد ذخیره" in t || "تخفیف ذخیره" in t) {
            return VoiceCommand("saved_offers_show", VoiceRisk.GREEN, t)
        }
        if ("ذخیره کن" in t && ("پیشنهاد" in t || "تخفیف" in t)) {
            return VoiceCommand("offer_save", VoiceRisk.GREEN, t, body = after(t, "پیشنهاد", "تخفیف").trim())
        }
        if ("مغازه های دنبال" in t || "مغازه هایی که دنبال" in t) {
            return VoiceCommand("followed_shops_show", VoiceRisk.GREEN, t)
        }
        // Green: time, local notes/tasks/reminders.
        val minutes = minutesIn(t)
        if (minutes != null && ("خبرم کن" in t || "یادآوری" in t || "یادم بنداز" in t)) {
            return VoiceCommand("reminder_minutes", VoiceRisk.GREEN, t, minutes = minutes,
                body = after(t, "یادم بنداز", "خبرم کن", "یادآوری کن").trim())
        }
        if ("یادآور" in t) {
            return VoiceCommand("room_reminders_open", VoiceRisk.GREEN, t)
        }
        if (minutes != null && ("تایمر" in t || "شمارش معکوس" in t)) {
            return VoiceCommand("timer_minutes", VoiceRisk.GREEN, t, minutes = minutes)
        }
        if ("ساعت چنده" in t || t == "ساعت") return VoiceCommand("time_now", VoiceRisk.GREEN, t)
        if ("تاریخ" in t || "امروز چندمه" in t) return VoiceCommand("date_now", VoiceRisk.GREEN, t)
        if ("یادت باشه" in t || "یادداشت بنویس" in t || "یادداشت کن" in t) {
            return VoiceCommand("note_add", VoiceRisk.GREEN, t,
                body = after(t, "یادت باشه", "یادداشت بنویس", "یادداشت کن"))
        }
        if ("یادداشت" in t) return VoiceCommand("notes_show", VoiceRisk.GREEN, t)
        if ("انتخاب بخش" in t || "بخش ها" in t || "دفتر اعتماد" in t) {
            return VoiceCommand("modules_show", VoiceRisk.GREEN, t)
        }
        if ("محله من" in t || "صفحه محله" in t) {
            return VoiceCommand("neighborhood_show", VoiceRisk.GREEN, t)
        }
        if ("کیف پول و عضویت" in t || "کیف پول و کیف عضویت" in t || "کیف پول" in t || "کیف عضویت" in t) {
            return VoiceCommand("wallet_open", VoiceRisk.GREEN, t)
        }
        if ("خرید گروهی و اعلام نیاز" in t || "خرید گروهی" in t) {
            return VoiceCommand("group_buy_open", VoiceRisk.GREEN, t)
        }
        if ("اعلام نیاز" in t || "ثبت نیاز" in t) {
            return VoiceCommand("needs_open", VoiceRisk.GREEN, t)
        }
        if ("امروزم را بچین" in t || "امروزم رو بچین" in t || "برنامه امروز" in t) {
            return VoiceCommand("plan_day_open", VoiceRisk.GREEN, t)
        }
        if ("امتیاز و نظر مغازه" in t || "نظر مغازه" in t || "نظرهای مغازه" in t || "نظرات مغازه" in t || "امتیاز مغازه" in t) {
            return VoiceCommand("shop_reviews_open", VoiceRisk.GREEN, t)
        }
        if ("تخفیف" in t || "پیشنهاد" in t) return VoiceCommand("offers_show", VoiceRisk.GREEN, t)
        if ("کیف" in t || "عضویت" in t) return VoiceCommand("wallet_show", VoiceRisk.GREEN, t)
        if ("سررسید" in t || "قسط" in t) return VoiceCommand("dues_show", VoiceRisk.GREEN, t)
        if ("راهنمای فرمان" in t || "فهرست فرمان" in t || "راهنما و فهرست فرمان" in t) {
            return VoiceCommand("voice_guide_open", VoiceRisk.GREEN, t)
        }
        if ("راهنما" in t || "کمک" in t) return VoiceCommand("help", VoiceRisk.GREEN, t)
        when (val orbitMatch = ir.baios.toolbox.lifeorbit.LifeOrbitVoiceMatcher.matchGlobal(t)) {
            is ir.baios.toolbox.lifeorbit.LifeOrbitVoiceMatcher.Match.SubcategoryMatch ->
                return VoiceCommand(
                    "life_subcategory_open",
                    VoiceRisk.GREEN,
                    t,
                    target = orbitMatch.subcategory.id.toString(),
                    body = orbitMatch.subcategory.titleFa
                )
            is ir.baios.toolbox.lifeorbit.LifeOrbitVoiceMatcher.Match.DomainMatch ->
                return VoiceCommand(
                    "life_domain_open",
                    VoiceRisk.GREEN,
                    t,
                    target = orbitMatch.domain.id,
                    body = orbitMatch.domain.titleFa
                )
            null -> Unit
        }
        return VoiceCommand("unknown", VoiceRisk.GREEN, t)
    }
}

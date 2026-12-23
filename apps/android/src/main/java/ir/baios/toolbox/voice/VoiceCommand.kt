package ir.baios.toolbox.voice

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
        "پرداخت کن", "انتقال پول", "پول بفرست", "حذف کن", "پاک کن", "قفل در",
        "دزدگیر", "بخاری", "کد پیامکی", "رمز عبور", "رمز کارت", "شماره کارت",
        "حساب دولتی", "ثبت نام سخا", "استعلام دهک",
    )
    private val numberWords = mapOf(
        "یک" to 1, "دو" to 2, "سه" to 3, "چهار" to 4, "پنج" to 5, "شش" to 6,
        "هفت" to 7, "هشت" to 8, "نه" to 9, "ده" to 10, "یازده" to 11,
        "دوازده" to 12, "سیزده" to 13, "چهارده" to 14, "پانزده" to 15,
        "بیست" to 20, "سی" to 30, "چهل" to 40, "پنجاه" to 50, "شصت" to 60,
    )

    fun normalize(raw: String): String {
        var t = raw.replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ')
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

    fun parse(raw: String): VoiceCommand {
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
        // Yellow: preview + touch confirmation, never automatic.
        if (Regex("(پیام|پیامک).*(بفرست|ارسال کن)").containsMatchIn(t) || t.startsWith("ارسال پیام به")) {
            return VoiceCommand("message_prepare", VoiceRisk.YELLOW, t,
                target = after(t, "ارسال پیام به", "پیام بفرست به", "به").substringBefore(" بگو").trim(),
                body = after(t, "بگو", "بنویس"))
        }
        if ("تماس بگیر" in t || "زنگ بزن" in t) {
            return VoiceCommand("call_prepare", VoiceRisk.YELLOW, t,
                target = after(t, "تماس بگیر با", "زنگ بزن به", "با", "به"))
        }
        if ("سفارش" in t || "رزرو" in t) return VoiceCommand("order_prepare", VoiceRisk.YELLOW, t)
        if ("لامپ" in t) return VoiceCommand("lamp", VoiceRisk.YELLOW, t)
        if ("ذخیره آدرس" in t || "موقعیت" in t) return VoiceCommand("location_save", VoiceRisk.YELLOW, t)
        if ("ذخیره" in t && ("مخاطب" in t || "شماره" in t)) {
            return VoiceCommand("contact_save", VoiceRisk.YELLOW, t)
        }
        // Green: phone hardware, low-risk and reversible.
        if ("چراغ قوه" in t) {
            return VoiceCommand(if ("خاموش" in t) "flashlight_off" else "flashlight_on", VoiceRisk.GREEN, t)
        }
        if ("چراغ صفحه" in t || "نور صفحه" in t) return VoiceCommand("screen_light", VoiceRisk.GREEN, t)
        if ("ویبره" in t || "لرزش" in t) return VoiceCommand("vibrate", VoiceRisk.GREEN, t)
        if (Regex("(صدا|ولوم).*(زیاد|بالا|بیشتر)").containsMatchIn(t)) return VoiceCommand("volume_up", VoiceRisk.GREEN, t)
        if (Regex("(صدا|ولوم).*(کم|پایین|کمتر)").containsMatchIn(t)) return VoiceCommand("volume_down", VoiceRisk.GREEN, t)
        if ("بی صدا" in t || "سایلنت" in t) return VoiceCommand("volume_mute", VoiceRisk.GREEN, t)
        if ("باتری" in t) return VoiceCommand("battery", VoiceRisk.GREEN, t)
        if ("قطب نما" in t) return VoiceCommand("compass", VoiceRisk.GREEN, t)
        if ("نور محیط" in t || "نورسنج" in t) return VoiceCommand("lux", VoiceRisk.GREEN, t)
        if ("تراز" in t) return VoiceCommand("level", VoiceRisk.GREEN, t)
        if ("ذره بین" in t) return VoiceCommand("magnifier", VoiceRisk.GREEN, t)
        if ("صوت سنج" in t || "شدت صدا" in t) return VoiceCommand("sound_level", VoiceRisk.GREEN, t)
        if ("سلفی" in t) return VoiceCommand("camera_selfie", VoiceRisk.GREEN, t)
        if ("عکس بگیر" in t || "دوربین" in t) return VoiceCommand("camera_open", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*بعدی").containsMatchIn(t)) return VoiceCommand("music_next", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*قبلی").containsMatchIn(t)) return VoiceCommand("music_prev", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*(ادامه|پخش کن|بزن)").containsMatchIn(t)) return VoiceCommand("music_play", VoiceRisk.GREEN, t)
        if (Regex("(آهنگ|موسیقی).*(قطع|توقف|نگه دار)").containsMatchIn(t)) return VoiceCommand("music_pause", VoiceRisk.GREEN, t)
        // Green: time, local notes/tasks/reminders.
        val minutes = minutesIn(t)
        if (minutes != null && ("خبرم کن" in t || "یادآوری" in t || "یادم بنداز" in t)) {
            return VoiceCommand("reminder_minutes", VoiceRisk.GREEN, t, minutes = minutes)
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
        if ("تخفیف" in t || "پیشنهاد" in t) return VoiceCommand("offers_show", VoiceRisk.GREEN, t)
        if ("کیف" in t || "عضویت" in t) return VoiceCommand("wallet_show", VoiceRisk.GREEN, t)
        if ("سررسید" in t || "قسط" in t) return VoiceCommand("dues_show", VoiceRisk.GREEN, t)
        if ("راهنما" in t || "کمک" in t) return VoiceCommand("help", VoiceRisk.GREEN, t)
        if ("گوگل کن" in t || "جستجو کن" in t || "سرچ کن" in t) {
            return VoiceCommand("web_search", VoiceRisk.YELLOW, t,
                body = after(t, "گوگل کن", "جستجو کن", "سرچ کن"))
        }
        if ("نقشه" in t && t.length > 5) {
            return VoiceCommand("maps_search", VoiceRisk.YELLOW, t, body = after(t, "نقشه", "مسیر"))
        }
        return VoiceCommand("unknown", VoiceRisk.GREEN, t)
    }
}

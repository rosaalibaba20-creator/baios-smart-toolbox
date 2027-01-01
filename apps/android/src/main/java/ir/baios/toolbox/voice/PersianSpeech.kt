package ir.baios.toolbox.voice

/** Spoken Persian phrasing for voice answers. Numbers are spelled out in
 *  words because phone TTS engines often read bare digits in another
 *  language, or skip them, even when the Persian voice is selected. */
object PersianSpeech {
    private val ones = listOf(
        "صفر", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
        "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده",
        "هفده", "هجده", "نوزده",
    )
    private val tens = listOf(
        "", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود",
    )

    private val hundreds = listOf(
        "", "صد", "دویست", "سیصد", "چهارصد", "پانصد",
        "ششصد", "هفتصد", "هشتصد", "نهصد",
    )

    /** Persian words for 0..999, e.g. 85 -> «هشتاد و پنج». */
    fun number(value: Int): String {
        val n = value.coerceIn(0, 999)
        if (n >= 100) {
            val rest = n % 100
            return if (rest == 0) hundreds[n / 100]
            else "${hundreds[n / 100]} و ${number(rest)}"
        }
        if (n < 20) return ones[n]
        val ten = tens[n / 10]
        val rest = n % 10
        return if (rest == 0) ten else "$ten و ${ones[rest]}"
    }

    /** e.g. «شارژ باتری هشتاد و پنج درصد است و در حال شارژ است.» */
    fun battery(percent: Int, charging: Boolean): String =
        "شارژ باتری ${number(percent)} درصد است" +
            if (charging) " و در حال شارژ است." else "."

    /** e.g. 18:18 -> «ساعت هجده و هجده دقیقه است.»; 8:00 -> «دقیقاً ساعت هشت است.» */
    fun time(hour24: Int, minute: Int): String {
        val h = ((hour24 % 24) + 24) % 24
        val m = minute.coerceIn(0, 59)
        val hourWords = if (h == 0) "صفر" else number(h)
        return if (m == 0) "دقیقاً ساعت $hourWords است."
        else "ساعت $hourWords و ${number(m)} دقیقه است."
    }

    // ---- Latin-phonetic fallback -------------------------------------
    // Some phones ship a TTS engine with no Persian voice at all and the
    // install list does not even offer Persian (reported on a real phone
    // 2026-12-23): speaking Persian script then stays silent. The honest
    // fallback is to speak the same Persian sentence written in Latin
    // phonetics with whatever voice the phone does have. It sounds
    // accented, but the time and battery are actually announced instead
    // of a dead-end "install Persian" prompt. Known words use a small
    // dictionary (Persian script omits short vowels, so letter-by-letter
    // transliteration alone would be unintelligible); unknown words fall
    // back to letter transliteration.
    private val phoneticWords = mapOf(
        "ساعت" to "saat", "دقیقه" to "daghighe", "است" to "ast",
        "دقیقاً" to "daghighan", "شارژ" to "shaarzh", "باتری" to "baateri",
        "درصد" to "darsad", "حال" to "haal", "چراغ‌قوه" to "cheraagh-ghovve",
        "چراغ" to "cheraagh", "قوه" to "ghovve", "روشن" to "roshan",
        "خاموش" to "khaamoosh", "شد" to "shod", "ویبره" to "vibre",
        "انجام" to "anjaam", "یادداشت" to "yaaddaasht", "ذخیره" to "zakhire",
        "یادآوری" to "yaadaavari", "تنظیم" to "tanzim", "وقتش" to "vaghtesh",
        "تمام" to "tamaam", "صدای" to "sedaaye", "رسانه" to "rasaane",
        "بیشتر" to "bishtar", "کمتر" to "kamtar", "امروز" to "emrooz",
        "و" to "va", "در" to "dar", "به" to "be", "از" to "az",
        "صفر" to "sefr", "یک" to "yek", "دو" to "do", "سه" to "se",
        "چهار" to "chahaar", "پنج" to "panj", "شش" to "shesh",
        "هفت" to "haft", "هشت" to "hasht", "نه" to "noh", "ده" to "dah",
        "یازده" to "yaazdah", "دوازده" to "davaazdah", "سیزده" to "sizdah",
        "چهارده" to "chahaardah", "پانزده" to "paanzdah",
        "شانزده" to "shaanzdah", "هفده" to "hefdah", "هجده" to "hejdah",
        "نوزده" to "noozdah", "بیست" to "bist", "سی" to "si",
        "چهل" to "chehel", "پنجاه" to "panjaah", "شصت" to "shast",
        "هفتاد" to "haftaad", "هشتاد" to "hashtaad", "نود" to "navad",
        "صد" to "sad", "دویست" to "devist", "سیصد" to "sisad",
        "چهارصد" to "chahaarsad", "پانصد" to "paansad",
        "ششصد" to "sheshsad", "هفتصد" to "haftsad",
        "هشتصد" to "hashtsad", "نهصد" to "nohsad",
    )

    private val phoneticLetters = mapOf(
        'ا' to "a", 'آ' to "aa", 'ب' to "b", 'پ' to "p", 'ت' to "t",
        'ث' to "s", 'ج' to "j", 'چ' to "ch", 'ح' to "h", 'خ' to "kh",
        'د' to "d", 'ذ' to "z", 'ر' to "r", 'ز' to "z", 'ژ' to "zh",
        'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "z", 'ط' to "t",
        'ظ' to "z", 'ع' to "", 'غ' to "gh", 'ف' to "f", 'ق' to "gh",
        'ک' to "k", 'گ' to "g", 'ل' to "l", 'م' to "m", 'ن' to "n",
        'و' to "v", 'ه' to "h", 'ی' to "i", 'ة' to "e", 'ؤ' to "o",
        'ئ' to "i", 'ى' to "aa", 'أ' to "a", 'إ' to "e", 'ء' to "",
        'ـ' to "", '‌' to " ",
    )

    /** Persian sentence -> Latin phonetics a non-Persian voice can read. */
    fun phonetic(text: String): String =
        text.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ") { raw ->
            val core = raw.trim('«', '»', ':', '؛', '،', '.', '۔', '؟', '!')
            val tail = if (core.isEmpty()) "" else raw.removePrefix(core)
            val spoken = phoneticWords[core]
                ?: core.map { ch ->
                    phoneticLetters[ch] ?: if (ch in '0'..'9') ch.toString() else ""
                }.joinToString("")
            spoken + if (tail.contains('.') || tail.contains('۔')) "." else ""
        }.ifBlank { text }
}

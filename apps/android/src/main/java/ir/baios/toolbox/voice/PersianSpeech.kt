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
}

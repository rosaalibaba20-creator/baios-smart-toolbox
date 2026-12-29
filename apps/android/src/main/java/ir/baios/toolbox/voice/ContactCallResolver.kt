package ir.baios.toolbox.voice

import android.content.Context
import android.provider.ContactsContract

/** One phone entry from the user's own contacts. Never leaves the phone. */
data class ContactCandidate(val name: String, val number: String)

sealed interface ContactLookupResult {
    data class Found(val candidate: ContactCandidate) : ContactLookupResult
    data class Multiple(val candidates: List<ContactCandidate>) : ContactLookupResult
    data object NotFound : ContactLookupResult
}

/**
 * Finds who «با روحام تماس بگیر» means in the phone contacts.
 *
 * Rosa's phone test (2026-12-29): the command opened an empty dialer
 * keypad because the name was never looked up. Now the name is searched
 * in contacts (only after the user grants READ_CONTACTS for this
 * command), the matched name + number are previewed, and only a touch
 * confirmation opens the dialer pre-filled. No automatic call, ever.
 *
 * Matching is forgiving about how speech recognition and contact
 * spelling differ: Arabic/Persian letters, ZWNJ, آ/ا, diacritics,
 * first-name-only queries, and Latin spellings (Roham) all match.
 */
object ContactCallResolver {

    fun lookup(context: Context, query: String): ContactLookupResult {
        val candidates = readPhoneContacts(context)
        return match(query, candidates)
    }

    private fun readPhoneContacts(context: Context): List<ContactCandidate> {
        val out = mutableListOf<ContactCandidate>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(projection[0])
                val numberIdx = cursor.getColumnIndex(projection[1])
                while (cursor.moveToNext()) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val number = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty().trim() else ""
                    if (name.isNotBlank() && number.isNotBlank()) {
                        out += ContactCandidate(name, number)
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked between check and query: honest empty.
            return emptyList()
        }
        return out.distinctBy { normalizeName(it.name) + "|" + digitsOf(it.number) }
    }

    /** Pure matcher, unit-tested without Android. */
    fun match(query: String, candidates: List<ContactCandidate>): ContactLookupResult {
        val q = normalizeName(query)
        if (q.isBlank()) return ContactLookupResult.NotFound
        val scored = candidates
            .map { it to score(q, normalizeName(it.name)) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<ContactCandidate, Int>> { it.second }
                .thenBy { it.first.name })
        if (scored.isEmpty()) return ContactLookupResult.NotFound
        val best = scored.first().second
        // A clearly best match (exact / first-name) wins outright; close
        // rivals are shown for a touch choice instead of guessing.
        val top = scored.filter { it.second >= best - 10 }.map { it.first }
            .distinctBy { normalizeName(it.name) + "|" + digitsOf(it.number) }
        return if (top.size == 1) ContactLookupResult.Found(top.first())
        else ContactLookupResult.Multiple(top.take(6))
    }

    private fun score(query: String, name: String): Int {
        if (name.isBlank()) return 0
        val qCompact = query.replace(" ", "")
        val nCompact = name.replace(" ", "")
        val qLatin = latinKey(query)
        val nLatin = latinKey(name)
        return when {
            name == query -> 100
            nCompact == qCompact -> 98
            name.split(" ").firstOrNull() == query -> 95
            name.split(" ").contains(query) -> 90
            query.split(" ").all { it in name.split(" ") } -> 88
            nCompact.startsWith(qCompact) && qCompact.length >= 3 -> 80
            qCompact.length >= 3 && qCompact in nCompact -> 70
            qLatin.isNotBlank() && qLatin == nLatin -> 96
            qLatin.length >= 3 && nLatin.split(" ").firstOrNull() == qLatin -> 94
            qLatin.length >= 3 && qLatin in nLatin.replace(" ", "") -> 68
            // One-letter speech-recognition slip on a longer name.
            qCompact.length >= 4 && editDistance(qCompact, nCompact) == 1 -> 60
            qCompact.length >= 4 && name.split(" ").any { editDistance(qCompact, it) == 1 } -> 58
            else -> 0
        }
    }

    /** Persian/Arabic-insensitive name key. */
    fun normalizeName(raw: String): String {
        var t = raw.lowercase()
            .replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه')
            .replace('ؤ', 'و').replace('ئ', 'ی').replace('أ', 'ا')
            .replace('إ', 'ا').replace('آ', 'ا').replace('‌', ' ')
            .replace(Regex("[ً-ٰٟ]"), "")
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ").trim()
        // Possessive/relation suffixes speech adds: «روحامم», «مامانم».
        return t
    }

    /** Rough Latin key so «روحام» also finds a contact saved as Roham. */
    fun latinKey(raw: String): String {
        val t = normalizeName(raw)
        if (t.all { it.code < 128 }) {
            return t.replace(Regex("[^a-z0-9 ]"), "").replace(Regex("\\s+"), " ").trim()
        }
        val map = mapOf(
            'ا' to "a", 'ب' to "b", 'پ' to "p", 'ت' to "t", 'ث' to "s",
            'ج' to "j", 'چ' to "ch", 'ح' to "h", 'خ' to "kh", 'د' to "d",
            'ذ' to "z", 'ر' to "r", 'ز' to "z", 'ژ' to "zh", 'س' to "s",
            'ش' to "sh", 'ص' to "s", 'ض' to "z", 'ط' to "t", 'ظ' to "z",
            'ع' to "", 'غ' to "gh", 'ف' to "f", 'ق' to "gh", 'ک' to "k",
            'گ' to "g", 'ل' to "l", 'م' to "m", 'ن' to "n", 'و' to "o",
            'ه' to "h", 'ی' to "i",
        )
        return t.map { ch -> if (ch == ' ') " " else map[ch] ?: "" }
            .joinToString("").replace(Regex("\\s+"), " ").trim()
    }

    fun digitsOf(number: String): String =
        number.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.filter { it.isDigit() || it == '+' }.joinToString("")

    private fun editDistance(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1) { j -> if (j == 0) i else 0 }
            for (j in 1..b.length) {
                cur[j] = minOf(
                    prev[j] + 1,
                    cur[j - 1] + 1,
                    prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1,
                )
            }
            prev = cur
        }
        return prev[b.length]
    }
}

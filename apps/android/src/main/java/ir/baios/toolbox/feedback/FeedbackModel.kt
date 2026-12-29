package ir.baios.toolbox.feedback

import android.content.Context

/** Type of local user report stored strictly on this phone. */
enum class FeedbackKind(val id: String, val labelFa: String) {
    BUG("bug", "گزارش اشکال"),
    SUGGESTION("suggestion", "پیشنهاد بهبود"),
    FEEDBACK("feedback", "بازخورد عمومی");

    companion object {
        fun fromId(id: String?): FeedbackKind =
            entries.firstOrNull { it.id == id } ?: FEEDBACK
    }
}

/** A locally saved feedback or bug-report draft. Nothing is auto-sent. */
data class FeedbackDraft(
    val id: String,
    val kind: FeedbackKind,
    val section: String,
    val title: String,
    val description: String,
    val createdAtLabel: String
)

/**
 * Pure local logic for «بازخورد و گزارش اشکال».
 * Builds a transparent preview text before any manual copy or share action.
 * Never sends data automatically to a server, shop, or contact.
 */
object FeedbackOps {
    const val MAX_DRAFTS = 100

    val sections: List<String> = listOf(
        "خانه", "دستیار", "برنامه", "جعبه ابزار", "بایوس", "سایر"
    )

    fun buildPreviewText(
        kind: FeedbackKind,
        section: String,
        title: String,
        description: String,
        appVersion: String = ""
    ): String = buildString {
        appendLine("نوع: ${kind.labelFa}")
        val cleanSection = section.trim()
        if (cleanSection.isNotEmpty()) {
            appendLine("بخش: $cleanSection")
        }
        val cleanVersion = appVersion.trim()
        if (cleanVersion.isNotEmpty()) {
            appendLine("نسخه برنامه: $cleanVersion")
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isNotEmpty()) {
            appendLine("عنوان: $cleanTitle")
        }
        val cleanDesc = description.trim()
        if (cleanDesc.isNotEmpty()) {
            appendLine()
            append(cleanDesc)
        }
    }.trim()

    fun addDraft(
        existing: List<FeedbackDraft>,
        kind: FeedbackKind,
        section: String,
        rawTitle: String,
        rawDescription: String,
        createdAtLabel: String,
        nextId: Int
    ): Pair<List<FeedbackDraft>, FeedbackDraft?> {
        val title = rawTitle.trim()
        val description = rawDescription.trim()
        if (title.isEmpty() && description.isEmpty()) return existing to null
        val safeTitle = title.ifEmpty { kind.labelFa }
        val safeId = if (nextId < 1) 1 else nextId
        val draft = FeedbackDraft(
            id = "fb-$safeId",
            kind = kind,
            section = section.trim(),
            title = safeTitle,
            description = description,
            createdAtLabel = createdAtLabel.trim()
        )
        val updated = (listOf(draft) + existing).take(MAX_DRAFTS)
        return updated to draft
    }

    fun deleteDraft(existing: List<FeedbackDraft>, draftId: String): Pair<List<FeedbackDraft>, Boolean> {
        val updated = existing.filterNot { it.id == draftId }
        return updated to (updated.size != existing.size)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\")
            .replace("|", "\\p")
            .replace("\r", "")
            .replace("\n", "\\n")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'p' -> append('|')
                    'n' -> append('\n')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encode(items: List<FeedbackDraft>): String =
        items.take(MAX_DRAFTS).joinToString("\n") { d ->
            listOf(
                "v1",
                d.id,
                d.kind.id,
                d.section,
                d.title,
                d.description,
                d.createdAtLabel
            ).joinToString("|") { escape(it) }
        }

    fun decode(raw: String?): List<FeedbackDraft> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 7 || parts[0] != "v1") return@mapNotNull null
            val title = unescape(parts[4])
            val desc = unescape(parts[5])
            if (title.isBlank() && desc.isBlank()) return@mapNotNull null
            FeedbackDraft(
                id = unescape(parts[1]),
                kind = FeedbackKind.fromId(unescape(parts[2])),
                section = unescape(parts[3]),
                title = title,
                description = desc,
                createdAtLabel = unescape(parts[6])
            )
        }
}

/** Local SharedPreferences storage for feedback drafts; never leaves the phone automatically. */
object FeedbackStore {
    private const val PREFS = "baios-local-feedback"
    private const val KEY_DRAFTS = "drafts"
    private const val KEY_NEXT_ID = "next-id"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<FeedbackDraft> =
        FeedbackOps.decode(prefs(context).getString(KEY_DRAFTS, null))

    fun saveDraft(
        context: Context,
        kind: FeedbackKind,
        section: String,
        title: String,
        description: String,
        createdAtLabel: String
    ): FeedbackDraft? {
        val p = prefs(context)
        val nextId = p.getInt(KEY_NEXT_ID, 1)
        val (updated, created) = FeedbackOps.addDraft(
            existing = load(context),
            kind = kind,
            section = section,
            rawTitle = title,
            rawDescription = description,
            createdAtLabel = createdAtLabel,
            nextId = nextId
        )
        if (created != null) {
            p.edit()
                .putString(KEY_DRAFTS, FeedbackOps.encode(updated))
                .putInt(KEY_NEXT_ID, nextId + 1)
                .apply()
        }
        return created
    }

    fun deleteDraft(context: Context, draftId: String): Boolean {
        val (updated, changed) = FeedbackOps.deleteDraft(load(context), draftId)
        if (changed) {
            prefs(context).edit().putString(KEY_DRAFTS, FeedbackOps.encode(updated)).apply()
        }
        return changed
    }
}

package ir.baios.toolbox.clubbridge

import android.content.Context

const val CLUB_DEMO_LABEL = "نمایشی"
const val CLUB_MAX_NOTE = 160

data class ClubChecklistStep(
    val id: String,
    val title: String,
    val description: String,
    val done: Boolean = false,
    val note: String = "",
    val isDemo: Boolean = true
)

data class ClubBridgePreview(
    val completedCount: Int,
    val totalCount: Int,
    val progressPercent: Int,
    val statusTitleFa: String,
    val summaryFa: String
)

/**
 * 100% synthetic local checklist steps for preparing a customer club.
 * Zero real customer data, zero real membership, zero network or server calls.
 */
object ClubChecklistDemoSeed {
    val defaultSteps: List<ClubChecklistStep> = listOf(
        ClubChecklistStep(
            id = "club-step-name",
            title = "تعیین نام و پیام خوش‌آمد نمایشی باشگاه",
            description = "یک عنوان ساده و پیام کوتاه نمایشی برای معرفی باشگاه آماده کنید (نمایشی).",
            done = false,
            note = "",
            isDemo = true
        ),
        ClubChecklistStep(
            id = "club-step-rules",
            title = "مشخص‌کردن قوانین امتیاز و تخفیف نمایشی",
            description = "قواعد پایه امتیازدهی و پیشنهادهای نمونه را بدون پرداخت واقعی یادداشت کنید (نمایشی).",
            done = false,
            note = "",
            isDemo = true
        ),
        ClubChecklistStep(
            id = "club-step-tiers",
            title = "تعریف سطح‌های عضویت نمایشی",
            description = "سطح‌های فرضی مثل پایه و ویژه را فقط برای مرور داخلی مشخص کنید (نمایشی).",
            done = false,
            note = "",
            isDemo = true
        ),
        ClubChecklistStep(
            id = "club-step-privacy",
            title = "بازبینی حریم خصوصی و نبود ارسال داده",
            description = "مطمئن شوید هیچ داده واقعی مشتری، پیامک یا اتصال سروری در این پیش‌نمایش نیست (نمایشی).",
            done = true,
            note = "همه داده‌ها فقط روی همین گوشی ذخیره می‌شوند (نمایشی).",
            isDemo = true
        ),
        ClubChecklistStep(
            id = "club-step-bridge",
            title = "پیش‌نمایش محلی پل باشگاه",
            description = "ارتباط نمایشی بین چک‌لیست آماده‌سازی و نمای باشگاه را بدون عضویت واقعی بررسی کنید (نمایشی).",
            done = false,
            note = "",
            isDemo = true
        ),
        ClubChecklistStep(
            id = "club-step-review",
            title = "مرور نهایی قبل از راه‌اندازی واقعی",
            description = "پس از تکمیل همه گام‌ها، فهرست یادداشت‌ها را برای تصمیم آینده مالک مرور کنید (نمایشی).",
            done = false,
            note = "",
            isDemo = true
        )
    )
}

/** Pure Kotlin logic for «چک‌لیست نمونه و پل باشگاه». Zero Android dependencies. */
object ClubChecklistOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun percentLabel(percent: Int): String = "${toPersianDigits(percent.coerceIn(0, 100).toString())}٪"

    fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)

    fun progressPercent(steps: List<ClubChecklistStep>): Int {
        if (steps.isEmpty()) return 0
        val done = steps.count { it.done }
        return ((done * 100.0) / steps.size).toInt().coerceIn(0, 100)
    }

    fun bridgePreview(steps: List<ClubChecklistStep>): ClubBridgePreview {
        val total = steps.size
        val done = steps.count { it.done }
        val pct = progressPercent(steps)
        val (statusTitle, summary) = when {
            done == 0 -> "شروع نشده (نمایشی)" to "هنوز گامی تیک نخورده است. پل باشگاه فقط نمایشی و محلی است."
            done < total -> "در حال آماده‌سازی (نمایشی)" to
                "${countLabel(done)} از ${countLabel(total)} گام آماده است. هیچ عضویت واقعی یا ارسال داده‌ای انجام نمی‌شود."
            else -> "آماده مرور نهایی مالک (نمایشی)" to
                "همه ${countLabel(total)} گام نمایشی تکمیل شد. برای راه‌اندازی واقعی به تأیید جداگانه مالک نیاز است."
        }
        return ClubBridgePreview(
            completedCount = done,
            totalCount = total,
            progressPercent = pct,
            statusTitleFa = statusTitle,
            summaryFa = summary
        )
    }

    fun setStepDone(
        steps: List<ClubChecklistStep>,
        stepId: String,
        done: Boolean
    ): Pair<List<ClubChecklistStep>, Boolean> {
        var changed = false
        val updated = steps.map { step ->
            if (step.id == stepId && step.done != done) {
                changed = true
                step.copy(done = done)
            } else {
                step
            }
        }
        return updated to changed
    }

    fun setStepNote(
        steps: List<ClubChecklistStep>,
        stepId: String,
        rawNote: String
    ): Pair<List<ClubChecklistStep>, Boolean> {
        val cleanNote = sanitizeSingleLine(rawNote, CLUB_MAX_NOTE)
        var changed = false
        val updated = steps.map { step ->
            if (step.id == stepId && step.note != cleanNote) {
                changed = true
                step.copy(note = cleanNote)
            } else {
                step
            }
        }
        return updated to changed
    }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "")

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    /** Encodes only step state (id, done, note) so canonical demo step copy stays intact. */
    fun encodeState(steps: List<ClubChecklistStep>): String =
        steps.joinToString(RECORD_SEP.toString()) { step ->
            listOf(
                escape(step.id),
                if (step.done) "1" else "0",
                escape(step.note)
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeStateInto(
        raw: String?,
        defaults: List<ClubChecklistStep> = ClubChecklistDemoSeed.defaultSteps
    ): List<ClubChecklistStep> {
        if (raw.isNullOrBlank()) return defaults
        val savedById = mutableMapOf<String, Pair<Boolean, String>>()
        raw.split(RECORD_SEP).forEach { line ->
            if (line.isBlank()) return@forEach
            val parts = line.split(FIELD_SEP)
            if (parts.size < 3) return@forEach
            val id = unescape(parts[0]).trim()
            if (id.isNotBlank()) {
                savedById[id] = (parts[1] == "1") to sanitizeSingleLine(unescape(parts[2]), CLUB_MAX_NOTE)
            }
        }
        return defaults.map { step ->
            val saved = savedById[step.id]
            if (saved != null) step.copy(done = saved.first, note = saved.second) else step
        }
    }
}

/**
 * Isolated business-only local SharedPreferences store.
 * Completely separate from personal (LIFE) storage.
 * Zero real customer data, real membership, messages, calls, payments, or server uploads.
 */
object LocalClubChecklistStore {
    private const val PREFS = "baios-room-business-club-checklist"
    private const val KEY_STATE = "steps-state-v1"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<ClubChecklistStep> =
        ClubChecklistOps.decodeStateInto(prefs(context).getString(KEY_STATE, null))

    fun save(context: Context, steps: List<ClubChecklistStep>) {
        prefs(context).edit()
            .putString(KEY_STATE, ClubChecklistOps.encodeState(steps))
            .apply()
    }

    fun setStepDone(context: Context, stepId: String, done: Boolean): Boolean {
        val (updated, changed) = ClubChecklistOps.setStepDone(load(context), stepId, done)
        if (changed) save(context, updated)
        return changed
    }

    fun setStepNote(context: Context, stepId: String, rawNote: String): Boolean {
        val (updated, changed) = ClubChecklistOps.setStepNote(load(context), stepId, rawNote)
        if (changed) save(context, updated)
        return changed
    }

    fun resetDemo(context: Context): List<ClubChecklistStep> {
        val fresh = ClubChecklistDemoSeed.defaultSteps
        save(context, fresh)
        return fresh
    }
}

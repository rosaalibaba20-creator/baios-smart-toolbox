package ir.baios.toolbox.returning

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom

const val RETURNING_DEMO_LABEL = "نمایشی"
const val RETURNING_MAX_DRAFT = 280

enum class ReturningFollowUpStatus(val labelFa: String) {
    PENDING("در انتظار بررسی"),
    APPROVED("تأیید‌شده محلی — ارسال نشده"),
    SKIPPED("رد‌شده");

    companion object {
        fun fromName(raw: String?): ReturningFollowUpStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class ReturningCustomer(
    val id: String,
    val nameFa: String,
    val lastVisitFa: String,
    val suggestionFa: String,
    val draftMessageFa: String,
    val status: ReturningFollowUpStatus = ReturningFollowUpStatus.PENDING,
    val room: AppRoom = AppRoom.BUSINESS,
    val isDemo: Boolean = true
)

/**
 * Pure Kotlin logic for «پیگیری مشتری برگشتی» in the BUSINESS room.
 * - Prepares draft follow-up texts strictly on-device.
 * - Requires explicit owner touch confirmation to mark a draft as approved locally.
 * - Zero real customer data, SMS, calls, payments, shop connections, or server uploads.
 */
object ReturningCustomersOps {
    private const val REC_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countFa(value: Int): String = toPersianDigits(value.toString())

    fun sanitize(raw: String, maxLen: Int = RETURNING_MAX_DRAFT): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ").replace(Regex("\\s+"), " ").trim().take(maxLen)

    fun starterCustomers(): List<ReturningCustomer> = listOf(
        ReturningCustomer(
            id = "ret-demo-1",
            nameFa = "مشتری نمایشی ۱ (نمایشی)",
            lastVisitFa = "آخرین مراجعه: ۱۴ روز پیش (نمایشی)",
            suggestionFa = "پیشنهاد نمایشی: احوال‌پرسی محترمانه و معرفی محصول تازه هفته",
            draftMessageFa = "سلام، مدت‌هاست ندیدیمتان. اگر نیازی داشتید، خوشحال می‌شویم دوباره در خدمتتان باشیم. (پیش‌نویس نمایشی)",
            status = ReturningFollowUpStatus.PENDING,
            room = AppRoom.BUSINESS,
            isDemo = true
        ),
        ReturningCustomer(
            id = "ret-demo-2",
            nameFa = "مشتری نمایشی ۲ (نمایشی)",
            lastVisitFa = "آخرین مراجعه: ۲۱ روز پیش (نمایشی)",
            suggestionFa = "پیشنهاد نمایشی: یادآوری ملایم موجودی کالای پرطرفدار قبلی",
            draftMessageFa = "سلام و وقت بخیر، جهت اطلاع عرض می‌کنیم کالای مشابه خرید قبلی‌تان دوباره موجود است. (پیش‌نویس نمایشی)",
            status = ReturningFollowUpStatus.PENDING,
            room = AppRoom.BUSINESS,
            isDemo = true
        ),
        ReturningCustomer(
            id = "ret-demo-3",
            nameFa = "مشتری نمایشی ۳ (نمایشی)",
            lastVisitFa = "آخرین مراجعه: ۳۰ روز پیش (نمایشی)",
            suggestionFa = "پیشنهاد نمایشی: تشکر از همراهی و اطلاع‌رسانی پیشنهاد نمایشی باشگاه",
            draftMessageFa = "سلام، ممنون از همراهی همیشگی‌تان. هر زمان مایل بودید در خدمت شما هستیم. (پیش‌نویس نمایشی)",
            status = ReturningFollowUpStatus.PENDING,
            room = AppRoom.BUSINESS,
            isDemo = true
        ),
        ReturningCustomer(
            id = "ret-demo-4",
            nameFa = "مشتری نمایشی ۴ (نمایشی)",
            lastVisitFa = "آخرین مراجعه: ۴۵ روز پیش (نمایشی)",
            suggestionFa = "پیشنهاد نمایشی: پیگیری کیفیت خرید گذشته بدون فشار فروش",
            draftMessageFa = "سلام، امیدواریم از خرید قبلی‌تان راضی بوده باشید. خوشحال می‌شویم نظر شما را بدانیم. (پیش‌نویس نمایشی)",
            status = ReturningFollowUpStatus.PENDING,
            room = AppRoom.BUSINESS,
            isDemo = true
        )
    )

    fun updateDraft(
        items: List<ReturningCustomer>,
        id: String,
        rawDraft: String
    ): List<ReturningCustomer> {
        val clean = sanitize(rawDraft, RETURNING_MAX_DRAFT)
        return items.map { item ->
            if (item.id == id && item.room == AppRoom.BUSINESS) {
                item.copy(
                    draftMessageFa = clean,
                    status = if (item.status == ReturningFollowUpStatus.APPROVED) ReturningFollowUpStatus.PENDING else item.status
                )
            } else {
                item
            }
        }
    }

    fun approveLocal(items: List<ReturningCustomer>, id: String): List<ReturningCustomer> =
        items.map { item ->
            if (item.id == id && item.room == AppRoom.BUSINESS && item.draftMessageFa.isNotBlank()) {
                item.copy(status = ReturningFollowUpStatus.APPROVED)
            } else {
                item
            }
        }

    fun skipLocal(items: List<ReturningCustomer>, id: String): List<ReturningCustomer> =
        items.map { item ->
            if (item.id == id && item.room == AppRoom.BUSINESS) {
                item.copy(status = ReturningFollowUpStatus.SKIPPED)
            } else {
                item
            }
        }

    fun resetPending(items: List<ReturningCustomer>, id: String): List<ReturningCustomer> =
        items.map { item ->
            if (item.id == id && item.room == AppRoom.BUSINESS) {
                item.copy(status = ReturningFollowUpStatus.PENDING)
            } else {
                item
            }
        }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    't' -> append('\t')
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

    fun encode(items: List<ReturningCustomer>): String = items
        .filter { it.room == AppRoom.BUSINESS }
        .joinToString(REC_SEP.toString()) { item ->
            listOf(
                item.id,
                item.room.id,
                item.nameFa,
                item.lastVisitFa,
                item.suggestionFa,
                item.draftMessageFa,
                item.status.name,
                item.isDemo.toString()
            ).joinToString(FIELD_SEP.toString()) { escape(it) }
        }

    /** Strictly discards malformed lines or any record not belonging to BUSINESS. */
    fun decode(raw: String?): List<ReturningCustomer> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(REC_SEP).mapNotNull { line ->
            val p = line.split(FIELD_SEP)
            if (p.size != 8) return@mapNotNull null
            if (unescape(p[1]) != AppRoom.BUSINESS.id) return@mapNotNull null
            val name = sanitize(unescape(p[2]), 80)
            if (name.isBlank()) return@mapNotNull null
            ReturningCustomer(
                id = unescape(p[0]),
                room = AppRoom.BUSINESS,
                nameFa = name,
                lastVisitFa = sanitize(unescape(p[3]), 100),
                suggestionFa = sanitize(unescape(p[4]), 160),
                draftMessageFa = sanitize(unescape(p[5]), RETURNING_MAX_DRAFT),
                status = ReturningFollowUpStatus.fromName(unescape(p[6])),
                isDemo = p[7].toBooleanStrictOrNull() ?: true
            )
        }
    }
}

/**
 * Isolated local-only storage for the BUSINESS room's returning customers.
 * Personal (LIFE) data is never read, mixed, or stored here.
 */
object LocalReturningCustomersStore {
    private const val PREFS = "baios-returning-customers-business"
    private const val KEY_SEEDED = "seeded-v1"
    private const val KEY_ITEMS = "items-v1"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ensureSeeded(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_SEEDED, false)) {
            p.edit()
                .putString(KEY_ITEMS, ReturningCustomersOps.encode(ReturningCustomersOps.starterCustomers()))
                .putBoolean(KEY_SEEDED, true)
                .apply()
        }
    }

    fun load(context: Context): List<ReturningCustomer> {
        ensureSeeded(context)
        val decoded = ReturningCustomersOps.decode(prefs(context).getString(KEY_ITEMS, null))
        return decoded.ifEmpty { ReturningCustomersOps.starterCustomers() }
    }

    fun save(context: Context, items: List<ReturningCustomer>) {
        prefs(context).edit()
            .putString(KEY_ITEMS, ReturningCustomersOps.encode(items.filter { it.room == AppRoom.BUSINESS }))
            .putBoolean(KEY_SEEDED, true)
            .apply()
    }
}

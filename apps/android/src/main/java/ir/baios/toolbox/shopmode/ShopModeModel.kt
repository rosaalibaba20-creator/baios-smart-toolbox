package ir.baios.toolbox.shopmode

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import java.util.UUID

const val SHOP_MODE_DEMO_LABEL = "نمایشی"
const val SHOP_MODE_MAX_TITLE = 60
const val SHOP_MODE_MAX_NOTE = 160
const val SHOP_MODE_MAX_AMOUNT = 999_999_999_999L

enum class ShopRecordKind(val code: String, val titleFa: String) {
    SALE("sale", "فروش"),
    ORDER("order", "سفارش"),
    EXPENSE("expense", "هزینه"),
    NOTE("note", "یادداشت روز");

    val requiresAmount: Boolean
        get() = this != NOTE

    companion object {
        fun fromCode(code: String?): ShopRecordKind =
            entries.firstOrNull { it.code == code } ?: SALE
    }
}

data class ShopRecord(
    val id: String,
    val kind: ShopRecordKind,
    val title: String,
    val amountToman: Long,
    val jalaliDate: String,
    val note: String = "",
    val isDemo: Boolean = false
)

data class ShopDailyReport(
    val jalaliDate: String,
    val totalSales: Long,
    val salesCount: Int,
    val totalOrders: Long,
    val ordersCount: Int,
    val totalExpenses: Long,
    val notesCount: Int
) {
    val netDay: Long get() = totalSales - totalExpenses
}

data class ShopTourStep(
    val stepNumber: Int,
    val title: String,
    val description: String
)

/**
 * 100% synthetic starter records for «حالت مغازه».
 * Every starter carries explicit «نمایشی» labels and contains zero real customer data.
 */
object ShopModeDemoSeed {
    fun startersFor(jalaliDate: String): List<ShopRecord> {
        val date = ShopModeOps.normalizeJalaliDate(jalaliDate) ?: "۱۴۰۵/۰۱/۰۱"
        return listOf(
            ShopRecord(
                id = "shop-demo-sale-1",
                kind = ShopRecordKind.SALE,
                title = "فروش نقدی نمونه",
                amountToman = 1_850_000L,
                jalaliDate = date,
                note = "ثبت نمونه فروش روز؛ بدون پرداخت یا اتصال به بانک (نمایشی)",
                isDemo = true
            ),
            ShopRecord(
                id = "shop-demo-order-1",
                kind = ShopRecordKind.ORDER,
                title = "سفارش بسته صبحگاهی نمونه",
                amountToman = 650_000L,
                jalaliDate = date,
                note = "بدون نام یا شماره مشتری واقعی و بدون ارسال پیام (نمایشی)",
                isDemo = true
            ),
            ShopRecord(
                id = "shop-demo-expense-1",
                kind = ShopRecordKind.EXPENSE,
                title = "هزینه بسته‌بندی نمونه",
                amountToman = 280_000L,
                jalaliDate = date,
                note = "هزینه روزانه مصنوعی برای گزارش پایان روز (نمایشی)",
                isDemo = true
            ),
            ShopRecord(
                id = "shop-demo-note-1",
                kind = ShopRecordKind.NOTE,
                title = "مرور موجودی قفسه",
                amountToman = 0L,
                jalaliDate = date,
                note = "یادداشت روز نمونه فقط روی همین گوشی (نمایشی)",
                isDemo = true
            )
        )
    }

    fun tourSteps(report: ShopDailyReport): List<ShopTourStep> = listOf(
        ShopTourStep(
            stepNumber = 1,
            title = "ثبت فروش و سفارش (نمایشی)",
            description = "در همین صفحه فروش و سفارش‌های نمونه را ثبت، ویرایش یا حذف می‌کنید. " +
                "تا الان برای روز ${report.jalaliDate}: ${ShopModeOps.countLabel(report.salesCount)} فروش " +
                "و ${ShopModeOps.countLabel(report.ordersCount)} سفارش روی گوشی ثبت شده است."
        ),
        ShopTourStep(
            stepNumber = 2,
            title = "ثبت هزینه و یادداشت روز (نمایشی)",
            description = "هزینه‌های جاری مغازه و یادداشت‌های پایان روز جدا از داده‌های شخصی ذخیره می‌شوند. " +
                "الان ${ShopModeOps.countLabel(report.notesCount)} یادداشت روز ثبت شده است."
        ),
        ShopTourStep(
            stepNumber = 3,
            title = "گزارش پایان روز فقط از داده گوشی (نمایشی)",
            description = "جمع فروش: ${ShopModeOps.formatToman(report.totalSales)}، " +
                "جمع هزینه: ${ShopModeOps.formatToman(report.totalExpenses)} و " +
                "خالص روز: ${ShopModeOps.formatToman(report.netDay)}. هیچ سروری در کار نیست."
        ),
        ShopTourStep(
            stepNumber = 4,
            title = "امنیت و جداسازی کامل (نمایشی)",
            description = "همه داده‌های حالت مغازه در فضای جداگانه کسب‌وکار ذخیره می‌شوند؛ " +
                "بدون داده واقعی مشتری، پیام، تماس، پرداخت، سفارش واقعی یا ارسال به سرور."
        )
    )
}

/** Pure Kotlin logic for «حالت مغازه», end-of-day report, and lossless text codec. */
object ShopModeOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toLatinDigits(input: String): String = input.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun formatToman(amount: Long): String {
        val negative = amount < 0L
        val digits = kotlin.math.abs(amount).toString()
        val grouped = buildString {
            digits.forEachIndexed { idx, ch ->
                append(ch)
                val remaining = digits.length - 1 - idx
                if (remaining > 0 && remaining % 3 == 0) append('٬')
            }
        }
        val sign = if (negative) "−" else ""
        return "$sign${toPersianDigits(grouped)} تومان"
    }

    fun parseAmount(raw: String): Long? {
        val digitsOnly = toLatinDigits(raw)
            .replace(",", "")
            .replace("٬", "")
            .replace("_", "")
            .replace(" ", "")
            .trim()
        if (digitsOnly.isEmpty() || !digitsOnly.all { it in '0'..'9' }) return null
        val value = digitsOnly.toLongOrNull() ?: return null
        return if (value in 1L..SHOP_MODE_MAX_AMOUNT) value else null
    }

    fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)

    fun parseJalaliDate(raw: String): JalaliDate? {
        val cleaned = toLatinDigits(raw).trim().replace('-', '/')
        val parts = cleaned.split('/')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val date = JalaliDate(y, m, d)
        return if (date.isValid()) date else null
    }

    fun normalizeJalaliDate(raw: String): String? =
        parseJalaliDate(raw)?.formatNumericFa()

    fun filterRecords(
        records: List<ShopRecord>,
        kind: ShopRecordKind? = null,
        jalaliDateFilter: String? = null
    ): List<ShopRecord> {
        val normDate = jalaliDateFilter?.let { normalizeJalaliDate(it) }
        return records.filter { item ->
            val kindOk = kind == null || item.kind == kind
            val dateOk = normDate == null || normalizeJalaliDate(item.jalaliDate) == normDate
            kindOk && dateOk
        }
    }

    fun dailyReport(records: List<ShopRecord>, jalaliDate: String): ShopDailyReport {
        val target = normalizeJalaliDate(jalaliDate) ?: jalaliDate
        val dayRecords = records.filter { normalizeJalaliDate(it.jalaliDate) == target }
        val sales = dayRecords.filter { it.kind == ShopRecordKind.SALE }
        val orders = dayRecords.filter { it.kind == ShopRecordKind.ORDER }
        val expenses = dayRecords.filter { it.kind == ShopRecordKind.EXPENSE }
        val notes = dayRecords.filter { it.kind == ShopRecordKind.NOTE }
        return ShopDailyReport(
            jalaliDate = target,
            totalSales = sales.sumOf { it.amountToman },
            salesCount = sales.size,
            totalOrders = orders.sumOf { it.amountToman },
            ordersCount = orders.size,
            totalExpenses = expenses.sumOf { it.amountToman },
            notesCount = notes.size
        )
    }

    fun addRecord(
        records: List<ShopRecord>,
        kind: ShopRecordKind,
        title: String,
        rawAmount: String,
        rawJalaliDate: String,
        note: String = "",
        id: String = UUID.randomUUID().toString()
    ): Pair<List<ShopRecord>, ShopRecord?> {
        val cleanTitle = sanitizeSingleLine(title, SHOP_MODE_MAX_TITLE)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return records to null
        if (cleanTitle.isBlank() || records.any { it.id == id }) return records to null
        val amount = if (kind.requiresAmount) {
            parseAmount(rawAmount) ?: return records to null
        } else {
            0L
        }
        val created = ShopRecord(
            id = id,
            kind = kind,
            title = cleanTitle,
            amountToman = amount,
            jalaliDate = normalizedDate,
            note = sanitizeSingleLine(note, SHOP_MODE_MAX_NOTE),
            isDemo = false
        )
        return (records + created) to created
    }

    fun updateRecord(
        records: List<ShopRecord>,
        recordId: String,
        kind: ShopRecordKind,
        title: String,
        rawAmount: String,
        rawJalaliDate: String,
        note: String = ""
    ): Pair<List<ShopRecord>, Boolean> {
        val cleanTitle = sanitizeSingleLine(title, SHOP_MODE_MAX_TITLE)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return records to false
        if (cleanTitle.isBlank()) return records to false
        val amount = if (kind.requiresAmount) {
            parseAmount(rawAmount) ?: return records to false
        } else {
            0L
        }
        var changed = false
        val updated = records.map { item ->
            if (item.id == recordId) {
                changed = true
                item.copy(
                    kind = kind,
                    title = cleanTitle,
                    amountToman = amount,
                    jalaliDate = normalizedDate,
                    note = sanitizeSingleLine(note, SHOP_MODE_MAX_NOTE),
                    isDemo = false
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun removeRecord(records: List<ShopRecord>, recordId: String): Pair<List<ShopRecord>, Boolean> {
        val updated = records.filterNot { it.id == recordId }
        return updated to (updated.size != records.size)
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

    fun encodeRecords(records: List<ShopRecord>): String =
        records.joinToString(RECORD_SEP.toString()) { item ->
            listOf(
                escape(item.id),
                escape(item.kind.code),
                escape(item.title),
                item.amountToman.toString(),
                escape(item.jalaliDate),
                escape(item.note),
                if (item.isDemo) "1" else "0"
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeRecords(raw: String?): List<ShopRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val kind = ShopRecordKind.fromCode(unescape(parts[1]))
            val title = sanitizeSingleLine(unescape(parts[2]), SHOP_MODE_MAX_TITLE)
            val amount = parts[3].toLongOrNull() ?: return@mapNotNull null
            if (kind.requiresAmount && amount !in 1L..SHOP_MODE_MAX_AMOUNT) return@mapNotNull null
            val date = normalizeJalaliDate(unescape(parts[4])) ?: return@mapNotNull null
            if (id.isBlank() || title.isBlank()) return@mapNotNull null
            val note = sanitizeSingleLine(unescape(parts[5]), SHOP_MODE_MAX_NOTE)
            val isDemo = parts[6] == "1"
            ShopRecord(
                id = id,
                kind = kind,
                title = title,
                amountToman = if (kind.requiresAmount) amount else 0L,
                jalaliDate = date,
                note = note,
                isDemo = isDemo
            )
        }
    }
}

/**
 * Isolated business-only local SharedPreferences storage.
 * Completely separate from personal (LIFE) storage.
 * Zero real customer data, messages, calls, payments, real orders, or server uploads.
 */
object LocalShopModeStore {
    private const val PREFS = "baios-room-business-shop-mode"
    private const val KEY_RECORDS = "records-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<ShopRecord> {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            return ShopModeDemoSeed.startersFor(JalaliCalendar.today().formatNumericFa())
        }
        return ShopModeOps.decodeRecords(p.getString(KEY_RECORDS, null))
    }

    fun save(context: Context, records: List<ShopRecord>) {
        prefs(context).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_RECORDS, ShopModeOps.encodeRecords(records))
            .apply()
    }

    fun addRecord(
        context: Context,
        kind: ShopRecordKind,
        title: String,
        rawAmount: String,
        rawJalaliDate: String,
        note: String
    ): ShopRecord? {
        val (updated, created) = ShopModeOps.addRecord(
            records = load(context),
            kind = kind,
            title = title,
            rawAmount = rawAmount,
            rawJalaliDate = rawJalaliDate,
            note = note
        )
        if (created != null) {
            save(context, updated)
        }
        return created
    }

    fun updateRecord(
        context: Context,
        recordId: String,
        kind: ShopRecordKind,
        title: String,
        rawAmount: String,
        rawJalaliDate: String,
        note: String
    ): Boolean {
        val (updated, changed) = ShopModeOps.updateRecord(
            records = load(context),
            recordId = recordId,
            kind = kind,
            title = title,
            rawAmount = rawAmount,
            rawJalaliDate = rawJalaliDate,
            note = note
        )
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun removeRecord(context: Context, recordId: String): Boolean {
        val (updated, changed) = ShopModeOps.removeRecord(load(context), recordId)
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun restoreDemoStarters(context: Context): List<ShopRecord> {
        val starters = ShopModeDemoSeed.startersFor(JalaliCalendar.today().formatNumericFa())
        save(context, starters)
        return starters
    }
}

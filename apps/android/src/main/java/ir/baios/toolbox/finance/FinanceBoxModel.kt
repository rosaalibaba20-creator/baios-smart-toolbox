package ir.baios.toolbox.finance

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import java.util.UUID

const val FINANCE_DEMO_LABEL = "نمایشی"
const val FINANCE_MAX_CATEGORY = 32
const val FINANCE_MAX_NOTE = 160
const val FINANCE_MAX_AMOUNT = 999_999_999_999L

enum class FinanceEntryKind(val code: String, val titleFa: String) {
    INCOME("income", "درآمد"),
    EXPENSE("expense", "هزینه"),
    RECEIVABLE("receivable", "طلب"),
    PAYABLE("payable", "بدهی");

    companion object {
        fun fromCode(code: String?): FinanceEntryKind =
            entries.firstOrNull { it.code == code } ?: EXPENSE
    }
}

data class FinanceEntry(
    val id: String,
    val kind: FinanceEntryKind,
    val amountToman: Long,
    val category: String,
    val jalaliDate: String,
    val note: String = "",
    val room: AppRoom = AppRoom.LIFE,
    val isDemo: Boolean = false
)

data class CategorySpend(
    val category: String,
    val amountToman: Long,
    val sharePercent: Int
)

data class MonthlyFinanceReport(
    val year: Int,
    val month: Int,
    val totalIncome: Long,
    val totalExpense: Long,
    val totalReceivable: Long,
    val totalPayable: Long,
    val expenseBreakdown: List<CategorySpend>
) {
    val netBalance: Long get() = totalIncome - totalExpense
    fun monthTitleFa(): String {
        val name = JalaliCalendar.monthNamesFa.getOrElse(month - 1) { "" }
        return FinanceBoxOps.toPersianDigits("$name $year")
    }
}

/**
 * Isolated synthetic starter entries for personal (LIFE) and business (BUSINESS) rooms.
 * Explicitly labeled «نمایشی» so they are never confused with real financial records.
 */
object FinanceBoxDemoSeed {
    fun categoriesFor(kind: FinanceEntryKind, room: AppRoom): List<String> = when (kind) {
        FinanceEntryKind.INCOME ->
            if (room == AppRoom.BUSINESS) listOf("فروش", "خدمت", "دریافت متفرقه")
            else listOf("حقوق", "درآمد جانبی", "هدیه")
        FinanceEntryKind.EXPENSE ->
            if (room == AppRoom.BUSINESS) listOf("خرید کالا", "اجاره", "حمل‌ونقل", "هزینه جاری")
            else listOf("خوراک", "حمل‌ونقل", "قبض و خانه", "سلامت", "متفرقه")
        FinanceEntryKind.RECEIVABLE ->
            listOf("همکار نمونه", "آشنا", "سفارش نمایشی")
        FinanceEntryKind.PAYABLE ->
            listOf("قسط نمایشی", "تأمین‌کننده نمونه", "قبض")
    }

    private fun dateInMonth(year: Int, month: Int, day: Int): String =
        JalaliDate(year, month, day.coerceIn(1, JalaliCalendar.daysInMonth(year, month))).formatNumericFa()

    fun startersFor(room: AppRoom, year: Int, month: Int): List<FinanceEntry> =
        if (room == AppRoom.BUSINESS) {
            listOf(
                FinanceEntry(
                    id = "fin-biz-inc-1",
                    kind = FinanceEntryKind.INCOME,
                    amountToman = 18_000_000L,
                    category = "فروش",
                    jalaliDate = dateInMonth(year, month, 4),
                    note = "درآمد روزانه نمونه در فضای کسب‌وکار (نمایشی)",
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-biz-exp-1",
                    kind = FinanceEntryKind.EXPENSE,
                    amountToman = 7_500_000L,
                    category = "خرید کالا",
                    jalaliDate = dateInMonth(year, month, 6),
                    note = "خرید کالای نمونه؛ بدون اتصال به مغازه (نمایشی)",
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-biz-exp-2",
                    kind = FinanceEntryKind.EXPENSE,
                    amountToman = 2_500_000L,
                    category = "هزینه جاری",
                    jalaliDate = dateInMonth(year, month, 11),
                    note = "هزینه جاری مصنوعی (نمایشی)",
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-biz-rec-1",
                    kind = FinanceEntryKind.RECEIVABLE,
                    amountToman = 3_200_000L,
                    category = "همکار نمونه",
                    jalaliDate = dateInMonth(year, month, 14),
                    note = "طلب نمونه در جدول محلی (نمایشی)",
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-biz-pay-1",
                    kind = FinanceEntryKind.PAYABLE,
                    amountToman = 1_800_000L,
                    category = "تأمین‌کننده نمونه",
                    jalaliDate = dateInMonth(year, month, 18),
                    note = "بدهی نمونه بدون پرداخت واقعی (نمایشی)",
                    room = AppRoom.BUSINESS,
                    isDemo = true
                )
            )
        } else {
            listOf(
                FinanceEntry(
                    id = "fin-life-inc-1",
                    kind = FinanceEntryKind.INCOME,
                    amountToman = 15_000_000L,
                    category = "حقوق",
                    jalaliDate = dateInMonth(year, month, 2),
                    note = "درآمد ماهانه نمونه (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-life-exp-1",
                    kind = FinanceEntryKind.EXPENSE,
                    amountToman = 4_200_000L,
                    category = "خوراک",
                    jalaliDate = dateInMonth(year, month, 5),
                    note = "خرید خوراک خانگی نمونه (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-life-exp-2",
                    kind = FinanceEntryKind.EXPENSE,
                    amountToman = 1_800_000L,
                    category = "قبض و خانه",
                    jalaliDate = dateInMonth(year, month, 8),
                    note = "هزینه قبض نمونه؛ بدون پیامک بانکی (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-life-exp-3",
                    kind = FinanceEntryKind.EXPENSE,
                    amountToman = 1_200_000L,
                    category = "حمل‌ونقل",
                    jalaliDate = dateInMonth(year, month, 12),
                    note = "رفت‌وآمد نمونه در شهر (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-life-rec-1",
                    kind = FinanceEntryKind.RECEIVABLE,
                    amountToman = 1_500_000L,
                    category = "آشنا",
                    jalaliDate = dateInMonth(year, month, 10),
                    note = "طلب شخصی نمونه (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                FinanceEntry(
                    id = "fin-life-pay-1",
                    kind = FinanceEntryKind.PAYABLE,
                    amountToman = 900_000L,
                    category = "قسط نمایشی",
                    jalaliDate = dateInMonth(year, month, 15),
                    note = "بدهی شخصی نمونه؛ بدون پرداخت واقعی (نمایشی)",
                    room = AppRoom.LIFE,
                    isDemo = true
                )
            )
        }
}

/**
 * Pure Kotlin logic for «صندوق مالی», receivables/payables table, and the monthly
 * «پولم کجا رفت؟» report. Zero Android framework dependencies.
 */
object FinanceBoxOps {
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
        return if (value in 1L..FINANCE_MAX_AMOUNT) value else null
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

    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + delta
        val newYear = total / 12
        val newMonth = (total % 12) + 1
        return newYear to newMonth
    }

    fun filterEntries(
        entries: List<FinanceEntry>,
        room: AppRoom,
        kind: FinanceEntryKind? = null
    ): List<FinanceEntry> = entries.filter { item ->
        item.room == room && (kind == null || item.kind == kind)
    }

    /** Add missing demo records without overwriting existing records. */
    fun mergeDemoStarters(existing: List<FinanceEntry>, starters: List<FinanceEntry>,
                          room: AppRoom): List<FinanceEntry> {
        val scoped = existing.filter { it.room == room }
        val ids = scoped.map { it.id }.toMutableSet()
        return scoped + starters.filter { it.room == room && it.isDemo && ids.add(it.id) }
    }

    fun monthlyReport(
        entries: List<FinanceEntry>,
        room: AppRoom,
        year: Int,
        month: Int
    ): MonthlyFinanceReport {
        val monthEntries = entries.filter { item ->
            if (item.room != room || item.isDemo) return@filter false
            val date = parseJalaliDate(item.jalaliDate) ?: return@filter false
            date.year == year && date.month == month
        }
        val income = monthEntries.filter { it.kind == FinanceEntryKind.INCOME }.sumOf { it.amountToman }
        val expenses = monthEntries.filter { it.kind == FinanceEntryKind.EXPENSE }
        val expenseTotal = expenses.sumOf { it.amountToman }
        val receivable = monthEntries.filter { it.kind == FinanceEntryKind.RECEIVABLE }.sumOf { it.amountToman }
        val payable = monthEntries.filter { it.kind == FinanceEntryKind.PAYABLE }.sumOf { it.amountToman }

        val breakdown = if (expenseTotal <= 0L) {
            emptyList()
        } else {
            expenses
                .groupBy { it.category.trim().ifBlank { "متفرقه" } }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amountToman }
                    val pct = ((sum * 100.0) / expenseTotal).toInt().coerceIn(0, 100)
                    CategorySpend(cat, sum, pct)
                }
                .sortedByDescending { it.amountToman }
        }

        return MonthlyFinanceReport(
            year = year,
            month = month,
            totalIncome = income,
            totalExpense = expenseTotal,
            totalReceivable = receivable,
            totalPayable = payable,
            expenseBreakdown = breakdown
        )
    }

    fun addEntry(
        entries: List<FinanceEntry>,
        room: AppRoom,
        kind: FinanceEntryKind,
        rawAmount: String,
        category: String,
        rawJalaliDate: String,
        note: String = "",
        id: String = UUID.randomUUID().toString()
    ): Pair<List<FinanceEntry>, FinanceEntry?> {
        val amount = parseAmount(rawAmount) ?: return entries to null
        val cleanCategory = sanitizeSingleLine(category, FINANCE_MAX_CATEGORY)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return entries to null
        if (cleanCategory.isBlank() || entries.any { it.id == id }) return entries to null
        val created = FinanceEntry(
            id = id,
            kind = kind,
            amountToman = amount,
            category = cleanCategory,
            jalaliDate = normalizedDate,
            note = sanitizeSingleLine(note, FINANCE_MAX_NOTE),
            room = room,
            isDemo = false
        )
        return (entries + created) to created
    }

    fun updateEntry(
        entries: List<FinanceEntry>,
        room: AppRoom,
        entryId: String,
        kind: FinanceEntryKind,
        rawAmount: String,
        category: String,
        rawJalaliDate: String,
        note: String = ""
    ): Pair<List<FinanceEntry>, Boolean> {
        val amount = parseAmount(rawAmount) ?: return entries to false
        val cleanCategory = sanitizeSingleLine(category, FINANCE_MAX_CATEGORY)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return entries to false
        if (cleanCategory.isBlank()) return entries to false
        var changed = false
        val updated = entries.map { item ->
            if (item.id == entryId && item.room == room) {
                changed = true
                item.copy(
                    kind = kind,
                    amountToman = amount,
                    category = cleanCategory,
                    jalaliDate = normalizedDate,
                    note = sanitizeSingleLine(note, FINANCE_MAX_NOTE),
                    isDemo = false
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun removeEntry(
        entries: List<FinanceEntry>,
        room: AppRoom,
        entryId: String
    ): Pair<List<FinanceEntry>, Boolean> {
        val updated = entries.filterNot { it.id == entryId && it.room == room }
        return updated to (updated.size != entries.size)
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

    fun encodeEntries(entries: List<FinanceEntry>): String =
        entries.joinToString(RECORD_SEP.toString()) { item ->
            listOf(
                escape(item.id),
                escape(item.room.id),
                escape(item.kind.code),
                item.amountToman.toString(),
                escape(item.category),
                escape(item.jalaliDate),
                escape(item.note),
                if (item.isDemo) "1" else "0"
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeEntries(raw: String?, expectedRoom: AppRoom): List<FinanceEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 8) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val room = AppRoom.fromId(unescape(parts[1]))
            if (room != expectedRoom) return@mapNotNull null
            val kind = FinanceEntryKind.fromCode(unescape(parts[2]))
            val amount = parts[3].toLongOrNull() ?: return@mapNotNull null
            if (amount !in 1L..FINANCE_MAX_AMOUNT) return@mapNotNull null
            val category = sanitizeSingleLine(unescape(parts[4]), FINANCE_MAX_CATEGORY)
            val date = normalizeJalaliDate(unescape(parts[5])) ?: return@mapNotNull null
            if (id.isBlank() || category.isBlank()) return@mapNotNull null
            val note = sanitizeSingleLine(unescape(parts[6]), FINANCE_MAX_NOTE)
            val isDemo = parts[7] == "1"
            FinanceEntry(
                id = id,
                kind = kind,
                amountToman = amount,
                category = category,
                jalaliDate = date,
                note = note,
                room = room,
                isDemo = isDemo
            )
        }
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) records live in completely separate files.
 * Zero bank SMS, zero account access, zero payments, zero server uploads.
 */
object LocalFinanceBoxStore {
    private const val KEY_ENTRIES = "entries-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-finance-box-business"
        else "baios-finance-box-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun load(context: Context, room: AppRoom): List<FinanceEntry> {
        val p = prefs(context, room)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            val today = JalaliCalendar.today()
            return FinanceBoxDemoSeed.startersFor(room, today.year, today.month)
        }
        return FinanceBoxOps.decodeEntries(p.getString(KEY_ENTRIES, null), room)
    }

    fun save(context: Context, room: AppRoom, entries: List<FinanceEntry>) {
        val roomOnly = entries.filter { it.room == room }
        prefs(context, room).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_ENTRIES, FinanceBoxOps.encodeEntries(roomOnly))
            .apply()
    }

    fun addEntry(
        context: Context,
        room: AppRoom,
        kind: FinanceEntryKind,
        rawAmount: String,
        category: String,
        rawJalaliDate: String,
        note: String
    ): FinanceEntry? {
        val (updated, created) = FinanceBoxOps.addEntry(
            entries = load(context, room),
            room = room,
            kind = kind,
            rawAmount = rawAmount,
            category = category,
            rawJalaliDate = rawJalaliDate,
            note = note
        )
        if (created != null) {
            save(context, room, updated)
        }
        return created
    }

    fun updateEntry(
        context: Context,
        room: AppRoom,
        entryId: String,
        kind: FinanceEntryKind,
        rawAmount: String,
        category: String,
        rawJalaliDate: String,
        note: String
    ): Boolean {
        val (updated, changed) = FinanceBoxOps.updateEntry(
            entries = load(context, room),
            room = room,
            entryId = entryId,
            kind = kind,
            rawAmount = rawAmount,
            category = category,
            rawJalaliDate = rawJalaliDate,
            note = note
        )
        if (changed) {
            save(context, room, updated)
        }
        return changed
    }

    fun removeEntry(context: Context, room: AppRoom, entryId: String): Boolean {
        val (updated, changed) = FinanceBoxOps.removeEntry(load(context, room), room, entryId)
        if (changed) {
            save(context, room, updated)
        }
        return changed
    }

    fun restoreDemoStarters(context: Context, room: AppRoom): List<FinanceEntry> {
        val today = JalaliCalendar.today()
        val starters = FinanceBoxDemoSeed.startersFor(room, today.year, today.month)
        val updated = FinanceBoxOps.mergeDemoStarters(load(context, room), starters, room)
        save(context, room, updated)
        return updated
    }
}

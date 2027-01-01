package ir.baios.toolbox.deposit

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import java.util.UUID

const val RECEIPT_DEMO_LABEL = "نمایشی"
const val RECEIPT_MAX_DESCRIPTION = 140
const val RECEIPT_MAX_NOTE = 100
const val RECEIPT_MAX_AMOUNT = 999_999_999_999L

enum class ReceiptStatus(val code: String, val titleFa: String) {
    PENDING("pending", "در انتظار تأیید"),
    APPROVED("approved", "تأییدشده"),
    REJECTED("rejected", "ردشده");

    companion object {
        fun fromCode(code: String?): ReceiptStatus =
            entries.firstOrNull { it.code == code } ?: PENDING
    }
}

data class DepositReceipt(
    val id: String,
    val amountToman: Long,
    val jalaliDate: String,
    val description: String,
    val status: ReceiptStatus,
    val decisionHistory: List<String> = emptyList(),
    val isDemo: Boolean = false
)

/**
 * 100% synthetic starter receipts for «رسید واریز با تأیید مالک».
 * Every starter carries explicit «نمایشی» labels and contains zero real banking or customer data.
 */
object DepositReceiptDemoSeed {
    fun startersFor(jalaliDate: String): List<DepositReceipt> {
        val date = DepositReceiptOps.normalizeJalaliDate(jalaliDate) ?: "۱۴۰۵/۰۱/۰۱"
        return listOf(
            DepositReceipt(
                id = "receipt-demo-pending-1",
                amountToman = 1_450_000L,
                jalaliDate = date,
                description = "رسید واریز نمایشی بسته صبحگاهی؛ بدون اتصال بانکی (نمایشی)",
                status = ReceiptStatus.PENDING,
                decisionHistory = listOf("ثبت اولیه نمایشی در $date: در انتظار تأیید"),
                isDemo = true
            ),
            DepositReceipt(
                id = "receipt-demo-approved-1",
                amountToman = 820_000L,
                jalaliDate = date,
                description = "رسید واریز نمایشی سفارش نمونه؛ فقط روی گوشی (نمایشی)",
                status = ReceiptStatus.APPROVED,
                decisionHistory = listOf(
                    "ثبت اولیه نمایشی در $date: در انتظار تأیید",
                    "تصمیم لمسی مالک (نمایشی) در $date: تأییدشده"
                ),
                isDemo = true
            ),
            DepositReceipt(
                id = "receipt-demo-rejected-1",
                amountToman = 390_000L,
                jalaliDate = date,
                description = "رسید واریز نمایشی نیازمند بررسی مجدد (نمایشی)",
                status = ReceiptStatus.REJECTED,
                decisionHistory = listOf(
                    "ثبت اولیه نمایشی در $date: در انتظار تأیید",
                    "تصمیم لمسی مالک (نمایشی) در $date: ردشده — توضیح نمونه"
                ),
                isDemo = true
            )
        )
    }
}

/**
 * Pure Kotlin logic for «رسید واریز با تأیید مالک».
 * Keeps an on-device decision history for every owner approval/rejection.
 * Zero real payment, zero bank SMS, zero account access, zero network dependencies.
 */
object DepositReceiptOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'
    private const val HISTORY_SEP = "||"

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
        val digits = kotlin.math.abs(amount).toString()
        val grouped = buildString {
            digits.forEachIndexed { idx, ch ->
                append(ch)
                val remaining = digits.length - 1 - idx
                if (remaining > 0 && remaining % 3 == 0) append('٬')
            }
        }
        return "${toPersianDigits(grouped)} تومان"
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
        return if (value in 1L..RECEIPT_MAX_AMOUNT) value else null
    }

    fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .replace(HISTORY_SEP, " ")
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

    fun filterReceipts(
        receipts: List<DepositReceipt>,
        selectedStatus: ReceiptStatus? = null
    ): List<DepositReceipt> =
        if (selectedStatus == null) receipts else receipts.filter { it.status == selectedStatus }

    fun totalAmountFor(receipts: List<DepositReceipt>, status: ReceiptStatus): Long =
        receipts.filter { it.status == status }.sumOf { it.amountToman }

    fun addReceipt(
        receipts: List<DepositReceipt>,
        rawAmount: String,
        rawJalaliDate: String,
        description: String,
        status: ReceiptStatus = ReceiptStatus.PENDING,
        id: String = UUID.randomUUID().toString()
    ): Pair<List<DepositReceipt>, DepositReceipt?> {
        val amount = parseAmount(rawAmount) ?: return receipts to null
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return receipts to null
        val cleanDesc = sanitizeSingleLine(description, RECEIPT_MAX_DESCRIPTION)
        if (cleanDesc.isBlank() || receipts.any { it.id == id }) return receipts to null
        val initialHistory = listOf("ثبت محلی در $normalizedDate: ${status.titleFa}")
        val created = DepositReceipt(
            id = id,
            amountToman = amount,
            jalaliDate = normalizedDate,
            description = cleanDesc,
            status = status,
            decisionHistory = initialHistory,
            isDemo = false
        )
        return (receipts + created) to created
    }

    fun updateReceipt(
        receipts: List<DepositReceipt>,
        receiptId: String,
        rawAmount: String,
        rawJalaliDate: String,
        description: String,
        status: ReceiptStatus,
        decisionDate: String
    ): Pair<List<DepositReceipt>, Boolean> {
        val amount = parseAmount(rawAmount) ?: return receipts to false
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return receipts to false
        val cleanDesc = sanitizeSingleLine(description, RECEIPT_MAX_DESCRIPTION)
        if (cleanDesc.isBlank()) return receipts to false
        val normDecisionDate = normalizeJalaliDate(decisionDate) ?: normalizedDate
        var changed = false
        val updated = receipts.map { item ->
            if (item.id == receiptId) {
                changed = true
                val historyNote = if (item.status != status) {
                    "تغییر وضعیت با تأیید لمسی مالک در $normDecisionDate: ${status.titleFa}"
                } else {
                    "ویرایش محلی در $normDecisionDate"
                }
                item.copy(
                    amountToman = amount,
                    jalaliDate = normalizedDate,
                    description = cleanDesc,
                    status = status,
                    decisionHistory = item.decisionHistory + historyNote,
                    isDemo = false
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    /** Records an explicit touch-confirmed owner decision (APPROVED or REJECTED) in the audit trail. */
    fun applyOwnerDecision(
        receipts: List<DepositReceipt>,
        receiptId: String,
        newStatus: ReceiptStatus,
        decisionDate: String,
        reasonNote: String = ""
    ): Pair<List<DepositReceipt>, Boolean> {
        if (newStatus != ReceiptStatus.APPROVED && newStatus != ReceiptStatus.REJECTED) {
            return receipts to false
        }
        val normDate = normalizeJalaliDate(decisionDate) ?: decisionDate
        val cleanNote = sanitizeSingleLine(reasonNote, RECEIPT_MAX_NOTE)
        val suffix = if (cleanNote.isNotBlank()) " — $cleanNote" else ""
        val logLine = "تصمیم لمسی مالک در $normDate: ${newStatus.titleFa}$suffix"
        var changed = false
        val updated = receipts.map { item ->
            if (item.id == receiptId) {
                changed = true
                item.copy(
                    status = newStatus,
                    decisionHistory = item.decisionHistory + logLine,
                    isDemo = false
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun removeReceipt(receipts: List<DepositReceipt>, receiptId: String): Pair<List<DepositReceipt>, Boolean> {
        val updated = receipts.filterNot { it.id == receiptId }
        return updated to (updated.size != receipts.size)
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

    fun encodeReceipts(receipts: List<DepositReceipt>): String =
        receipts.joinToString(RECORD_SEP.toString()) { item ->
            val historyRaw = item.decisionHistory.joinToString(HISTORY_SEP) { it.replace(HISTORY_SEP, " ") }
            listOf(
                escape(item.id),
                item.amountToman.toString(),
                escape(item.jalaliDate),
                escape(item.description),
                escape(item.status.code),
                escape(historyRaw),
                if (item.isDemo) "1" else "0"
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeReceipts(raw: String?): List<DepositReceipt> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val amount = parts[1].toLongOrNull() ?: return@mapNotNull null
            if (amount !in 1L..RECEIPT_MAX_AMOUNT) return@mapNotNull null
            val date = normalizeJalaliDate(unescape(parts[2])) ?: return@mapNotNull null
            val desc = sanitizeSingleLine(unescape(parts[3]), RECEIPT_MAX_DESCRIPTION)
            if (id.isBlank() || desc.isBlank()) return@mapNotNull null
            val status = ReceiptStatus.fromCode(unescape(parts[4]))
            val history = unescape(parts[5])
                .split(HISTORY_SEP)
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val isDemo = parts[6] == "1"
            DepositReceipt(
                id = id,
                amountToman = amount,
                jalaliDate = date,
                description = desc,
                status = status,
                decisionHistory = history,
                isDemo = isDemo
            )
        }
    }
}

/**
 * Isolated business-only local SharedPreferences storage.
 * Completely separate from personal (LIFE) storage.
 * Zero payments, zero bank SMS, zero account access, zero messages, zero calls, zero server uploads.
 */
object LocalDepositReceiptStore {
    private const val PREFS = "baios-room-business-deposit-receipts"
    private const val KEY_RECEIPTS = "receipts-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<DepositReceipt> {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            return DepositReceiptDemoSeed.startersFor(JalaliCalendar.today().formatNumericFa())
        }
        return DepositReceiptOps.decodeReceipts(p.getString(KEY_RECEIPTS, null))
    }

    fun save(context: Context, receipts: List<DepositReceipt>) {
        prefs(context).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_RECEIPTS, DepositReceiptOps.encodeReceipts(receipts))
            .apply()
    }

    fun addReceipt(
        context: Context,
        rawAmount: String,
        rawJalaliDate: String,
        description: String,
        status: ReceiptStatus
    ): DepositReceipt? {
        val (updated, created) = DepositReceiptOps.addReceipt(
            receipts = load(context),
            rawAmount = rawAmount,
            rawJalaliDate = rawJalaliDate,
            description = description,
            status = status
        )
        if (created != null) {
            save(context, updated)
        }
        return created
    }

    fun updateReceipt(
        context: Context,
        receiptId: String,
        rawAmount: String,
        rawJalaliDate: String,
        description: String,
        status: ReceiptStatus,
        decisionDate: String
    ): Boolean {
        val (updated, changed) = DepositReceiptOps.updateReceipt(
            receipts = load(context),
            receiptId = receiptId,
            rawAmount = rawAmount,
            rawJalaliDate = rawJalaliDate,
            description = description,
            status = status,
            decisionDate = decisionDate
        )
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun applyOwnerDecision(
        context: Context,
        receiptId: String,
        newStatus: ReceiptStatus,
        decisionDate: String,
        reasonNote: String
    ): Boolean {
        val (updated, changed) = DepositReceiptOps.applyOwnerDecision(
            receipts = load(context),
            receiptId = receiptId,
            newStatus = newStatus,
            decisionDate = decisionDate,
            reasonNote = reasonNote
        )
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun removeReceipt(context: Context, receiptId: String): Boolean {
        val (updated, changed) = DepositReceiptOps.removeReceipt(load(context), receiptId)
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun restoreDemoStarters(context: Context): List<DepositReceipt> {
        val starters = DepositReceiptDemoSeed.startersFor(JalaliCalendar.today().formatNumericFa())
        save(context, starters)
        return starters
    }
}

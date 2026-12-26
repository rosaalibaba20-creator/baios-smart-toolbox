package ir.baios.toolbox.toollending

import android.content.Context

const val TOOL_LENDING_DEMO_LABEL = "نمایشی"
const val TOOL_LENDING_FILTER_ALL = "همه"
const val TOOL_LENDING_FILTER_MINE = "درخواست‌های من"

enum class ToolLoanStatus(
    val code: String,
    val labelFa: String
) {
    AVAILABLE("available", "آزاد"),
    RESERVED("reserved", "رزرو");

    companion object {
        fun fromCode(code: String): ToolLoanStatus =
            entries.firstOrNull { it.code == code } ?: AVAILABLE
    }
}

data class SharedToolItem(
    val id: String,
    val name: String,
    val neighborhood: String,
    val loanDuration: String,
    val status: ToolLoanStatus,
    val isUserCreated: Boolean = false,
    val isDemo: Boolean = true
) {
    fun effectiveStatus(requestedIds: Set<String>): ToolLoanStatus =
        if (id in requestedIds) ToolLoanStatus.RESERVED else status
}

/**
 * 100% synthetic demo catalog for «ابزار امانت محله».
 * Zero real phone numbers, zero exact addresses, zero network calls, and zero data sent to any shop or server.
 */
object ToolLendingDemoCatalog {
    val statusFilterOptions: List<String> = listOf(
        TOOL_LENDING_FILTER_ALL,
        ToolLoanStatus.AVAILABLE.labelFa,
        ToolLoanStatus.RESERVED.labelFa,
        TOOL_LENDING_FILTER_MINE
    )

    val seedItems: List<SharedToolItem> = listOf(
        SharedToolItem(
            id = "tl-drill-cordless",
            name = "دریل شارژی خانگی",
            neighborhood = "محله نمونه شمالی (نمایشی)",
            loanDuration = "۲ روز (نمایشی)",
            status = ToolLoanStatus.AVAILABLE
        ),
        SharedToolItem(
            id = "tl-ladder-step",
            name = "نردبان آلومینیومی چهارپله",
            neighborhood = "محله نمونه شرقی (نمایشی)",
            loanDuration = "۱ روز (نمایشی)",
            status = ToolLoanStatus.AVAILABLE
        ),
        SharedToolItem(
            id = "tl-wrench-set",
            name = "آچار فرانسه و ست پیچ‌گوشتی",
            neighborhood = "محله نمونه مرکزی (نمایشی)",
            loanDuration = "۳ روز (نمایشی)",
            status = ToolLoanStatus.RESERVED
        ),
        SharedToolItem(
            id = "tl-vacuum-hand",
            name = "جاروبرقی دستی شارژی",
            neighborhood = "محله نمونه غربی (نمایشی)",
            loanDuration = "۱ روز (نمایشی)",
            status = ToolLoanStatus.AVAILABLE
        ),
        SharedToolItem(
            id = "tl-garden-shears",
            name = "قیچی باغبانی و هرس",
            neighborhood = "محله نمونه جنوبی (نمایشی)",
            loanDuration = "۲ روز (نمایشی)",
            status = ToolLoanStatus.RESERVED
        )
    )
}

/** Pure local logic for searching, filtering, adding demo tools, and managing on-device loan requests. */
object ToolLendingOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun normalizeQuery(raw: String): String =
        raw.replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ')
            .replace(Regex("\\s+"), " ").trim().lowercase()

    fun filterItems(
        items: List<SharedToolItem>,
        query: String = "",
        statusFilter: String = TOOL_LENDING_FILTER_ALL,
        requestedIds: Set<String> = emptySet()
    ): List<SharedToolItem> {
        val cleanQuery = normalizeQuery(query)
        return items.filter { item ->
            val effective = item.effectiveStatus(requestedIds)
            val nameMatch = cleanQuery.isEmpty() || cleanQuery in normalizeQuery(item.name)
            val statusMatch = when (statusFilter) {
                TOOL_LENDING_FILTER_ALL -> true
                TOOL_LENDING_FILTER_MINE -> item.id in requestedIds
                ToolLoanStatus.AVAILABLE.labelFa -> effective == ToolLoanStatus.AVAILABLE
                ToolLoanStatus.RESERVED.labelFa -> effective == ToolLoanStatus.RESERVED
                else -> true
            }
            nameMatch && statusMatch
        }
    }

    fun mergeItems(
        seedItems: List<SharedToolItem>,
        createdItems: List<SharedToolItem>
    ): List<SharedToolItem> = createdItems + seedItems

    fun createLocalItem(
        createdItems: List<SharedToolItem>,
        rawName: String,
        rawNeighborhood: String,
        rawDuration: String,
        status: ToolLoanStatus,
        nextNumber: Int
    ): Pair<List<SharedToolItem>, SharedToolItem?> {
        val name = rawName.trim()
        val neighborhood = rawNeighborhood.trim()
        val duration = rawDuration.trim()
        if (name.isEmpty() || neighborhood.isEmpty() || duration.isEmpty()) {
            return createdItems to null
        }
        val safeNumber = if (nextNumber < 1) 1 else nextNumber
        val hoodLabeled = if (TOOL_LENDING_DEMO_LABEL in neighborhood) {
            neighborhood
        } else {
            "$neighborhood ($TOOL_LENDING_DEMO_LABEL)"
        }
        val durationLabeled = if (TOOL_LENDING_DEMO_LABEL in duration) {
            toPersianDigits(duration)
        } else {
            "${toPersianDigits(duration)} ($TOOL_LENDING_DEMO_LABEL)"
        }
        val item = SharedToolItem(
            id = "local-tl-$safeNumber",
            name = name,
            neighborhood = hoodLabeled,
            loanDuration = durationLabeled,
            status = status,
            isUserCreated = true,
            isDemo = true
        )
        return (listOf(item) + createdItems) to item
    }

    fun requestLoan(
        allItems: List<SharedToolItem>,
        requestedIds: Set<String>,
        toolId: String
    ): Pair<Set<String>, Boolean> {
        val item = allItems.firstOrNull { it.id == toolId } ?: return requestedIds to false
        if (toolId in requestedIds || item.status == ToolLoanStatus.RESERVED) {
            return requestedIds to false
        }
        return (requestedIds + toolId) to true
    }

    fun cancelLoan(
        requestedIds: Set<String>,
        toolId: String
    ): Pair<Set<String>, Boolean> {
        if (toolId !in requestedIds) return requestedIds to false
        return (requestedIds - toolId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")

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

    fun encodeItems(items: List<SharedToolItem>): String =
        items.joinToString("\n") { item ->
            listOf(
                item.id,
                item.name,
                item.neighborhood,
                item.loanDuration,
                item.status.code
            ).joinToString("|") { escape(it) }
        }

    fun decodeItems(raw: String?): List<SharedToolItem> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 5) return@mapNotNull null
            SharedToolItem(
                id = unescape(parts[0]),
                name = unescape(parts[1]),
                neighborhood = unescape(parts[2]),
                loanDuration = unescape(parts[3]),
                status = ToolLoanStatus.fromCode(unescape(parts[4])),
                isUserCreated = true,
                isDemo = true
            )
        }
}

/** Local-only SharedPreferences storage. Never uploads tools or loan requests to any shop or server. */
object LocalToolLendingStore {
    private const val PREFS = "baios-tool-lending"
    private const val KEY_CREATED = "created-tools"
    private const val KEY_REQUESTED = "requested-tool-ids"
    private const val KEY_NEXT_NUMBER = "next-tool-number"
    private const val INITIAL_TOOL_NUMBER = 400

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun createdItems(context: Context): List<SharedToolItem> =
        ToolLendingOps.decodeItems(prefs(context).getString(KEY_CREATED, null))

    fun items(context: Context): List<SharedToolItem> =
        ToolLendingOps.mergeItems(
            seedItems = ToolLendingDemoCatalog.seedItems,
            createdItems = createdItems(context)
        )

    fun requestedIds(context: Context): Set<String> {
        val validIds = items(context).map { it.id }.toSet()
        return ToolLendingOps.decodeIds(prefs(context).getString(KEY_REQUESTED, null))
            .filter { it in validIds }
            .toSet()
    }

    fun createItem(
        context: Context,
        name: String,
        neighborhood: String,
        loanDuration: String,
        status: ToolLoanStatus
    ): SharedToolItem? {
        val p = prefs(context)
        val nextNum = p.getInt(KEY_NEXT_NUMBER, INITIAL_TOOL_NUMBER)
        val (updated, created) = ToolLendingOps.createLocalItem(
            createdItems = createdItems(context),
            rawName = name,
            rawNeighborhood = neighborhood,
            rawDuration = loanDuration,
            status = status,
            nextNumber = nextNum
        )
        if (created != null) {
            p.edit()
                .putString(KEY_CREATED, ToolLendingOps.encodeItems(updated))
                .putInt(KEY_NEXT_NUMBER, nextNum + 1)
                .apply()
        }
        return created
    }

    fun requestLoan(context: Context, toolId: String): Boolean {
        val (updated, changed) = ToolLendingOps.requestLoan(items(context), requestedIds(context), toolId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, ToolLendingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun cancelLoan(context: Context, toolId: String): Boolean {
        val (updated, changed) = ToolLendingOps.cancelLoan(requestedIds(context), toolId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, ToolLendingOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

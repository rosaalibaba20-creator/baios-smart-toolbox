package ir.baios.toolbox.orders

import android.content.Context

const val ORDER_QUEUE_DEMO_LABEL = "نمایشی"
const val ORDER_FILTER_ALL = "همه"

enum class OrderStatus(
    val code: String,
    val labelFa: String,
    val canCancel: Boolean
) {
    PREPARING("preparing", "در حال آماده‌سازی", true),
    READY("ready", "آماده تحویل", true),
    DELIVERED("delivered", "تحویل‌شده", false);

    companion object {
        fun fromCode(code: String): OrderStatus =
            entries.firstOrNull { it.code == code } ?: PREPARING
    }
}

data class DemoShopOrder(
    val id: String,
    val shopName: String,
    val itemSummary: String,
    val status: OrderStatus,
    val queueCode: String,
    val note: String,
    val isUserCreated: Boolean = false,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «صف سفارش محله».
 * Zero payment, zero network calls, and zero data sent to any shop.
 */
object OrderQueueDemoCatalog {
    val demoShops: List<String> = listOf(
        "نانوایی نمونه سنگک",
        "سوپرمارکت نمونه محله",
        "کافه نمونه سرو",
        "میوه‌فروشی نمونه باغچه",
        "عطاری نمونه بهار"
    )

    val seedOrders: List<DemoShopOrder> = listOf(
        DemoShopOrder(
            id = "ord-bakery-104",
            shopName = "نانوایی نمونه سنگک",
            itemSummary = "۲ عدد نان سنگک سبوس‌دار (نمایشی)",
            status = OrderStatus.PREPARING,
            queueCode = "۱۰۴",
            note = "بدون پرداخت و بدون ارسال به مغازه؛ فقط جهت نمایش وضعیت صف (نمایشی)."
        ),
        DemoShopOrder(
            id = "ord-grocery-108",
            shopName = "سوپرمارکت نمونه محله",
            itemSummary = "سبد لبنیات و نان صبحانه (نمایشی)",
            status = OrderStatus.READY,
            queueCode = "۱۰۸",
            note = "آماده تحویل نمایشی؛ هیچ رزرو واقعی یا پرداختی ثبت نشده است (نمایشی)."
        ),
        DemoShopOrder(
            id = "ord-coffee-111",
            shopName = "کافه نمونه سرو",
            itemSummary = "یک قهوه دمی و کیک خانگی (نمایشی)",
            status = OrderStatus.PREPARING,
            queueCode = "۱۱۱",
            note = "زمان‌بندی صرفاً نمایشی است و داده‌ای به کافه ارسال نمی‌شود (نمایشی)."
        ),
        DemoShopOrder(
            id = "ord-fruit-096",
            shopName = "میوه‌فروشی نمونه باغچه",
            itemSummary = "سبد میوه فصلی محله (نمایشی)",
            status = OrderStatus.DELIVERED,
            queueCode = "۰۹۶",
            note = "سفارش نمایشی تکمیل‌شده؛ فقط برای مرور وضعیت در گوشی (نمایشی)."
        )
    )

    val filterOptions: List<String> = listOf(
        ORDER_FILTER_ALL,
        OrderStatus.PREPARING.labelFa,
        OrderStatus.READY.labelFa,
        OrderStatus.DELIVERED.labelFa
    )

    fun seedById(id: String): DemoShopOrder? = seedOrders.firstOrNull { it.id == id }
}

/** Pure local logic for filtering, creating, cancelling, and encoding demo neighborhood orders. */
object OrderQueueOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun filterOrders(
        orders: List<DemoShopOrder>,
        selectedFilter: String = ORDER_FILTER_ALL
    ): List<DemoShopOrder> = when (selectedFilter) {
        ORDER_FILTER_ALL -> orders
        else -> orders.filter { it.status.labelFa == selectedFilter }
    }

    fun mergeOrders(
        seedOrders: List<DemoShopOrder>,
        createdOrders: List<DemoShopOrder>,
        cancelledSeedIds: Set<String>
    ): List<DemoShopOrder> =
        createdOrders + seedOrders.filter { it.id !in cancelledSeedIds }

    fun createLocalOrder(
        createdOrders: List<DemoShopOrder>,
        shopName: String,
        itemSummary: String,
        nextNumber: Int
    ): Pair<List<DemoShopOrder>, DemoShopOrder?> {
        val cleanShop = shopName.trim()
        val cleanItem = itemSummary.trim()
        if (cleanShop.isEmpty() || cleanItem.isEmpty()) return createdOrders to null
        val safeNumber = if (nextNumber < 1) 1 else nextNumber
        val itemWithLabel = if (ORDER_QUEUE_DEMO_LABEL in cleanItem) {
            cleanItem
        } else {
            "$cleanItem ($ORDER_QUEUE_DEMO_LABEL)"
        }
        val order = DemoShopOrder(
            id = "local-ord-$safeNumber",
            shopName = cleanShop,
            itemSummary = itemWithLabel,
            status = OrderStatus.PREPARING,
            queueCode = toPersianDigits(safeNumber.toString()),
            note = "ثبت‌شده فقط روی همین گوشی؛ بدون پرداخت و بدون ارسال داده به مغازه (نمایشی).",
            isUserCreated = true,
            isDemo = true
        )
        return (listOf(order) + createdOrders) to order
    }

    fun cancelOrder(
        createdOrders: List<DemoShopOrder>,
        cancelledSeedIds: Set<String>,
        orderId: String
    ): Triple<List<DemoShopOrder>, Set<String>, Boolean> {
        val localMatch = createdOrders.firstOrNull { it.id == orderId }
        if (localMatch != null) {
            if (!localMatch.status.canCancel) return Triple(createdOrders, cancelledSeedIds, false)
            return Triple(createdOrders.filterNot { it.id == orderId }, cancelledSeedIds, true)
        }
        val seedMatch = OrderQueueDemoCatalog.seedById(orderId) ?: return Triple(createdOrders, cancelledSeedIds, false)
        if (!seedMatch.status.canCancel || orderId in cancelledSeedIds) {
            return Triple(createdOrders, cancelledSeedIds, false)
        }
        return Triple(createdOrders, cancelledSeedIds + orderId, true)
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

    fun encodeOrders(orders: List<DemoShopOrder>): String =
        orders.joinToString("\n") { order ->
            listOf(
                order.id,
                order.shopName,
                order.itemSummary,
                order.status.code,
                order.queueCode,
                order.note
            ).joinToString("|") { escape(it) }
        }

    fun decodeOrders(raw: String?): List<DemoShopOrder> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 6) return@mapNotNull null
            DemoShopOrder(
                id = unescape(parts[0]),
                shopName = unescape(parts[1]),
                itemSummary = unescape(parts[2]),
                status = OrderStatus.fromCode(unescape(parts[3])),
                queueCode = unescape(parts[4]),
                note = unescape(parts[5]),
                isUserCreated = true,
                isDemo = true
            )
        }
}

/** Local-only SharedPreferences storage. Never sends orders or cancellations to any shop. */
object LocalOrderQueueStore {
    private const val PREFS = "baios-order-queue"
    private const val KEY_CREATED = "created-orders"
    private const val KEY_CANCELLED_SEEDS = "cancelled-seed-ids"
    private const val KEY_NEXT_NUMBER = "next-queue-number"
    private const val INITIAL_QUEUE_NUMBER = 120

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun createdOrders(context: Context): List<DemoShopOrder> =
        OrderQueueOps.decodeOrders(prefs(context).getString(KEY_CREATED, null))

    private fun cancelledSeedIds(context: Context): Set<String> =
        OrderQueueOps.decodeIds(prefs(context).getString(KEY_CANCELLED_SEEDS, null))
            .filter { OrderQueueDemoCatalog.seedById(it) != null }
            .toSet()

    fun orders(context: Context): List<DemoShopOrder> =
        OrderQueueOps.mergeOrders(
            seedOrders = OrderQueueDemoCatalog.seedOrders,
            createdOrders = createdOrders(context),
            cancelledSeedIds = cancelledSeedIds(context)
        )

    fun createOrder(context: Context, shopName: String, itemSummary: String): DemoShopOrder? {
        val p = prefs(context)
        val nextNum = p.getInt(KEY_NEXT_NUMBER, INITIAL_QUEUE_NUMBER)
        val (updated, created) = OrderQueueOps.createLocalOrder(
            createdOrders = createdOrders(context),
            shopName = shopName,
            itemSummary = itemSummary,
            nextNumber = nextNum
        )
        if (created != null) {
            p.edit()
                .putString(KEY_CREATED, OrderQueueOps.encodeOrders(updated))
                .putInt(KEY_NEXT_NUMBER, nextNum + 1)
                .apply()
        }
        return created
    }

    fun cancelOrder(context: Context, orderId: String): Boolean {
        val (updatedCreated, updatedCancelled, changed) = OrderQueueOps.cancelOrder(
            createdOrders = createdOrders(context),
            cancelledSeedIds = cancelledSeedIds(context),
            orderId = orderId
        )
        if (changed) {
            prefs(context).edit()
                .putString(KEY_CREATED, OrderQueueOps.encodeOrders(updatedCreated))
                .putString(KEY_CANCELLED_SEEDS, OrderQueueOps.encodeIds(updatedCancelled))
                .apply()
        }
        return changed
    }
}

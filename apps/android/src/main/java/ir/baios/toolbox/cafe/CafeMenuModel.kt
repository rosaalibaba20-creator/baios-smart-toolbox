package ir.baios.toolbox.cafe

/**
 * «منوی سه‌بعدی کافه» (نمایشی، ۲۰۲۶-۱۲-۲۶): منوی کافه با مدل چرخان هر آیتم،
 * QR اختصاصی هر میز، سفارش نمایشی و پنل ساده کافه. همه داده‌ها ساختگی و
 * فقط روی همین گوشی‌اند؛ هیچ سفارش یا پرداختی به کافه واقعی نمی‌رود.
 * در محصول نهایی مدل هر آیتم فایل GLB/USDZ است و «روی میز ببین» با دوربین
 * گوشی و AR روی میز واقعی می‌نشیند؛ این نسخه شبیه‌سازی همان تجربه است.
 */
const val CAFE_DEMO_LABEL = "نمایشی"

enum class CafeItemKind { HOT_DRINK, COLD_DRINK, CAKE, PASTRY, FOOD }

data class CafeItem(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val priceToman: Int,
    val kind: CafeItemKind,
    val emoji: String
)

object CafeDemoCatalog {
    val tables: List<Int> = (1..8).toList()

    val items: List<CafeItem> = listOf(
        CafeItem("latte", "لاته", "نوشیدنی گرم", "اسپرسو، شیر بخارپز و فوم نرم", 145_000, CafeItemKind.HOT_DRINK, "☕"),
        CafeItem("iced-latte", "آیس لاته", "نوشیدنی سرد", "اسپرسو، شیر سرد و یخ", 165_000, CafeItemKind.COLD_DRINK, "🧊"),
        CafeItem("mojito", "موهیتو", "نوشیدنی سرد", "نعناع تازه، لیمو و سودا", 155_000, CafeItemKind.COLD_DRINK, "🌿"),
        CafeItem("cheesecake", "چیزکیک", "دسر", "چیزکیک تنوری با سس توت‌فرنگی", 185_000, CafeItemKind.CAKE, "🍰"),
        CafeItem("croissant", "کروسان", "دسر", "کروسان کره‌ای تازه", 95_000, CafeItemKind.PASTRY, "🥐"),
        CafeItem("burger", "برگر", "غذا", "برگر گوشت با پنیر و سیب‌زمینی", 320_000, CafeItemKind.FOOD, "🍔")
    )

    fun item(id: String): CafeItem? = items.firstOrNull { it.id == id }

    fun categories(): List<String> = listOf("همه") + items.map { it.category }.distinct()

    fun filter(category: String, query: String): List<CafeItem> {
        val q = query.trim().replace('ي', 'ی').replace('ك', 'ک')
        return items.filter { item ->
            (category == "همه" || item.category == category) &&
                (q.isEmpty() || item.title.contains(q) || item.description.contains(q))
        }
    }
}

enum class CafeOrderStatus(val labelFa: String) {
    RECEIVED("دریافت شد"),
    PREPARING("در حال آماده‌سازی"),
    READY("آماده تحویل"),
    DONE("تحویل داده شد");

    fun next(): CafeOrderStatus = entries.getOrElse(ordinal + 1) { DONE }
}

data class CafeOrderLine(val itemId: String, val count: Int)

data class CafeOrder(
    val id: Int,
    val table: Int,
    val lines: List<CafeOrderLine>,
    val status: CafeOrderStatus = CafeOrderStatus.RECEIVED
) {
    val totalToman: Int
        get() = lines.sumOf { line ->
            (CafeDemoCatalog.item(line.itemId)?.priceToman ?: 0) * line.count
        }

    fun summaryFa(): String = lines.joinToString("، ") { line ->
        val title = CafeDemoCatalog.item(line.itemId)?.title ?: line.itemId
        "$title × ${line.count}"
    }
}

object CafeCartOps {
    /** سبد: شناسه آیتم به تعداد. افزودن آیتم ناموجود یا تمام‌شده ممکن نیست. */
    fun add(cart: Map<String, Int>, itemId: String, unavailable: Set<String>): Map<String, Int> {
        if (CafeDemoCatalog.item(itemId) == null || itemId in unavailable) return cart
        return cart + (itemId to ((cart[itemId] ?: 0) + 1))
    }

    fun removeOne(cart: Map<String, Int>, itemId: String): Map<String, Int> {
        val count = cart[itemId] ?: return cart
        return if (count <= 1) cart - itemId else cart + (itemId to count - 1)
    }

    fun totalToman(cart: Map<String, Int>): Int = cart.entries.sumOf { (id, count) ->
        (CafeDemoCatalog.item(id)?.priceToman ?: 0) * count
    }

    fun totalCount(cart: Map<String, Int>): Int = cart.values.sum()

    fun toOrder(id: Int, table: Int, cart: Map<String, Int>): CafeOrder? {
        if (cart.isEmpty() || table !in CafeDemoCatalog.tables) return null
        val lines = cart.entries
            .filter { (itemId, count) -> count > 0 && CafeDemoCatalog.item(itemId) != null }
            .map { (itemId, count) -> CafeOrderLine(itemId, count) }
        if (lines.isEmpty()) return null
        return CafeOrder(id = id, table = table, lines = lines)
    }
}

fun cafePriceFa(toman: Int): String {
    val digits = toman.toString()
    val grouped = digits.reversed().chunked(3).joinToString("٬").reversed()
    return "$grouped تومان"
}

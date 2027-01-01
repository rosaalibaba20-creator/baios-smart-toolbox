package ir.baios.toolbox.trust

import android.content.Context

const val TRUST_DEMO_LABEL = "نمایشی"

data class TrustReceipt(
    val id: String,
    val shopName: String,
    val offerTitle: String,
    val priceLabel: String,
    val expiresAt: String,
    val terms: String,
    val issuedAtLabel: String,
    val isDemo: Boolean = true
)

data class MapShopPin(
    val id: String,
    val name: String,
    val category: String,
    val zone: String,
    val relativeX: Float,
    val relativeY: Float,
    val distanceHint: String,
    val statusLabel: String,
    val offerHint: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo data for "رسید اعتماد" and "نقشه زنده محله".
 * No real GPS coordinates, no real map provider, no payments, and no server calls.
 */
object TrustDemoCatalog {
    val zones: List<String> = listOf("همه", "مرکز", "شمال", "جنوب")

    val defaultReceipts: List<TrustReceipt> = listOf(
        TrustReceipt(
            id = "rcpt-bakery-demo",
            shopName = "نانوایی نمونه آفتاب",
            offerTitle = "۱۰٪ تخفیف نمایشی سبد صبحانه",
            priceLabel = "۹۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۰/۳۰",
            terms = "رسید نمایشی محلی برای آزمایش؛ بدون پرداخت و بدون ارسال داده به مغازه.",
            issuedAtLabel = "ثبت محلی روی گوشی (نمایشی)"
        )
    )

    // Mirrors accepted demo quote IDs from deals without importing deals/*
    val knownQuoteReceipts: Map<String, TrustReceipt> = mapOf(
        "quote-rice-demo" to TrustReceipt(
            id = "rcpt-quote-rice-demo",
            shopName = "خواربارفروشی نمونه برکت",
            offerTitle = "بسته نمایشی برنج ۵ کیلویی",
            priceLabel = "۴۵۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۰/۳۰",
            terms = "تحویل حضوری نمونه؛ بدون پرداخت آنلاین و بدون ارسال داده به مغازه.",
            issuedAtLabel = "از پیشنهاد قبول‌شده نمایشی"
        ),
        "quote-fruit-demo" to TrustReceipt(
            id = "rcpt-quote-fruit-demo",
            shopName = "میوه‌فروشی نمونه باغ",
            offerTitle = "سبد نمایشی میوه فصل ۳ کیلویی",
            priceLabel = "۲۱۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۰۵",
            terms = "قیمت ساختگی برای بررسی رسید اعتماد؛ لغو در هر لحظه ممکن است.",
            issuedAtLabel = "از پیشنهاد قبول‌شده نمایشی"
        ),
        "quote-stationery-demo" to TrustReceipt(
            id = "rcpt-quote-stationery-demo",
            shopName = "نوشت‌افزار نمونه برگ",
            offerTitle = "پک نمایشی دفتر و خودکار",
            priceLabel = "۱۸۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۱۲",
            terms = "صرفاً برای تست رسید محلی روی گوشی؛ هیچ سفارشی ثبت نمی‌شود.",
            issuedAtLabel = "از پیشنهاد قبول‌شده نمایشی"
        ),
        "quote-home-demo" to TrustReceipt(
            id = "rcpt-quote-home-demo",
            shopName = "فروشگاه خانه نمونه نور",
            offerTitle = "مجموعه نمایشی شوینده خانگی",
            priceLabel = "۳۲۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۲۰",
            terms = "نمایشی و محلی؛ بدون تعهد خرید یا ذخیره اطلاعات بانکی.",
            issuedAtLabel = "از پیشنهاد قبول‌شده نمایشی"
        ),
        "gb-oil-demo" to TrustReceipt(
            id = "rcpt-gb-oil-demo",
            shopName = "سوپرمارکت نمونه سبز",
            offerTitle = "خرید گروهی نمایشی روغن و حبوبات",
            priceLabel = "۳۱۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۰/۲۸ — ساعت ۲۰:۰۰",
            terms = "رسید نمایشی خرید گروهی؛ پرداختی انجام نمی‌شود و داده‌ای ارسال نمی‌شود.",
            issuedAtLabel = "از خرید گروهی نمایشی"
        ),
        "gb-honey-demo" to TrustReceipt(
            id = "rcpt-gb-honey-demo",
            shopName = "عطاری نمونه کوهستان",
            offerTitle = "خرید گروهی نمایشی عسل محلی",
            priceLabel = "۴۳۰٬۰۰۰ تومان (نمایشی)",
            expiresAt = "۱۴۰۵/۱۱/۰۲ — ساعت ۱۸:۰۰",
            terms = "رسید نمایشی محلی؛ اطلاعاتی به هیچ مغازه‌ای نمی‌رود.",
            issuedAtLabel = "از خرید گروهی نمایشی"
        )
    )

    val mapPins: List<MapShopPin> = listOf(
        MapShopPin(
            id = "pin-bakery",
            name = "نانوایی نمونه آفتاب",
            category = "نان و خواربار",
            zone = "مرکز",
            relativeX = 0.28f,
            relativeY = 0.42f,
            distanceHint = "تقریباً ۲۰۰ متر (نمایشی)",
            statusLabel = "باز (نمایشی)",
            offerHint = "۱۰٪ تخفیف نمایشی سبد صبحانه"
        ),
        MapShopPin(
            id = "pin-cafe",
            name = "کافه نمونه سرو",
            category = "کافه و نوشیدنی",
            zone = "شمال",
            relativeX = 0.68f,
            relativeY = 0.26f,
            distanceHint = "تقریباً ۱۸۰ متر (نمایشی)",
            statusLabel = "باز (نمایشی)",
            offerHint = "۲۰٪ تخفیف نمایشی سفارش دوم"
        ),
        MapShopPin(
            id = "pin-market",
            name = "سوپرمارکت نمونه سبز",
            category = "فروشگاه روزمره",
            zone = "مرکز",
            relativeX = 0.56f,
            relativeY = 0.56f,
            distanceHint = "تقریباً ۳۵۰ متر (نمایشی)",
            statusLabel = "باز (نمایشی)",
            offerHint = "خرید گروهی نمایشی فعال"
        ),
        MapShopPin(
            id = "pin-books",
            name = "کتاب‌فروشی نمونه برگ",
            category = "کتاب و نوشت‌افزار",
            zone = "جنوب",
            relativeX = 0.25f,
            relativeY = 0.78f,
            distanceHint = "تقریباً ۴۲۰ متر (نمایشی)",
            statusLabel = "به‌زودی بسته می‌شود (نمایشی)",
            offerHint = "۱۲٪ تخفیف نمایشی کتاب‌های منتخب"
        ),
        MapShopPin(
            id = "pin-fruit",
            name = "میوه‌فروشی نمونه باغ",
            category = "میوه و تره‌بار",
            zone = "جنوب",
            relativeX = 0.74f,
            relativeY = 0.74f,
            distanceHint = "تقریباً ۳۰۰ متر (نمایشی)",
            statusLabel = "باز (نمایشی)",
            offerHint = "۸٪ تخفیف نمایشی میوه فصل"
        )
    )
}

object TrustReceiptMapOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun syncReceipts(
        existing: List<TrustReceipt>,
        acceptedQuoteIds: Set<String>,
        acceptedGroupIds: Set<String>
    ): List<TrustReceipt> {
        val byId = LinkedHashMap<String, TrustReceipt>()
        existing.forEach { byId[it.id] = it }
        (acceptedQuoteIds + acceptedGroupIds).forEach { key ->
            val receipt = TrustDemoCatalog.knownQuoteReceipts[key] ?: return@forEach
            if (receipt.id !in byId) {
                byId[receipt.id] = receipt
            }
        }
        if (byId.isEmpty()) {
            TrustDemoCatalog.defaultReceipts.forEach { byId[it.id] = it }
        }
        return byId.values.toList()
    }

    fun addReceiptIfAbsent(
        existing: List<TrustReceipt>,
        receipt: TrustReceipt
    ): Pair<List<TrustReceipt>, Boolean> {
        if (existing.any { it.id == receipt.id }) return existing to false
        return (listOf(receipt) + existing) to true
    }

    fun pinsForZone(zone: String): List<MapShopPin> {
        if (zone.isBlank() || zone == "همه") return TrustDemoCatalog.mapPins
        return TrustDemoCatalog.mapPins.filter { it.zone == zone }
    }

    fun encodeReceipts(receipts: List<TrustReceipt>): String =
        receipts.joinToString(RECORD_SEP) { r ->
            listOf(
                sanitize(r.id),
                sanitize(r.shopName),
                sanitize(r.offerTitle),
                sanitize(r.priceLabel),
                sanitize(r.expiresAt),
                sanitize(r.terms),
                sanitize(r.issuedAtLabel)
            ).joinToString(FIELD_SEP)
        }

    fun decodeReceipts(raw: String?): List<TrustReceipt> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 7 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
                TrustReceipt(
                    id = parts[0],
                    shopName = parts[1],
                    offerTitle = parts[2],
                    priceLabel = parts[3],
                    expiresAt = parts[4],
                    terms = parts[5],
                    issuedAtLabel = parts[6],
                    isDemo = true
                )
            }

    fun parsePipeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads receipts or reads device location. */
object LocalTrustReceiptsStore {
    private const val PREFS_RECEIPTS = "baios-trust-receipts"
    private const val KEY_RECEIPTS = "receipts"
    private const val PREFS_DEALS = "baios-local-deals"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_RECEIPTS, Context.MODE_PRIVATE)

    fun loadReceipts(context: Context): List<TrustReceipt> {
        val stored = TrustReceiptMapOps.decodeReceipts(prefs(context).getString(KEY_RECEIPTS, null))
        val dealsPrefs = context.getSharedPreferences(PREFS_DEALS, Context.MODE_PRIVATE)
        val acceptedQuotes = TrustReceiptMapOps.parsePipeIds(dealsPrefs.getString("accepted-demo-quotes", null))
        val joinedGroups = TrustReceiptMapOps.parsePipeIds(dealsPrefs.getString("joined-demo-groups", null))
        val synced = TrustReceiptMapOps.syncReceipts(stored, acceptedQuotes, joinedGroups)
        if (synced != stored) {
            prefs(context).edit().putString(KEY_RECEIPTS, TrustReceiptMapOps.encodeReceipts(synced)).apply()
        }
        return synced
    }

    fun addDemoReceipt(context: Context, receipt: TrustReceipt): Boolean {
        val (updated, added) = TrustReceiptMapOps.addReceiptIfAbsent(loadReceipts(context), receipt)
        if (added) {
            prefs(context).edit().putString(KEY_RECEIPTS, TrustReceiptMapOps.encodeReceipts(updated)).apply()
        }
        return added
    }
}

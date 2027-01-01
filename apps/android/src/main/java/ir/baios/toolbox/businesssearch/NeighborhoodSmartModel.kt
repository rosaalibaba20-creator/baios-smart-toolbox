package ir.baios.toolbox.businesssearch

import ir.baios.toolbox.club.LoyaltyResult
import ir.baios.toolbox.club.LoyaltyState
import ir.baios.toolbox.club.SmartQrLoyaltyOps

/**
 * «محله هوشمند من» — محصول دوم بایوس (آزمایشگاهی و نمایشی).
 * کاتالوگ مشترک ساختگی همدان: ۵ مغازه، ۲۰ مشتری، ۵۰ کالا/خدمت و ۱۰ پیشنهاد.
 * هیچ داده واقعی، پیام، پرداخت، سفارش یا سروری در کار نیست.
 * رتبه‌بندی از تبلیغ VIP اثر نمی‌گیرد و پیشنهاد منقضی فعال شمرده نمی‌شود.
 */
data class NeighborhoodCatalogItem(
    val id: String,
    val shopId: String,
    val titleFa: String,
    val keywords: List<String>,
    val priceToman: Long,
    val available: Boolean = true
)

data class NeighborhoodOffer(
    val id: String,
    val shopId: String,
    val titleFa: String,
    val discountPercent: Int,
    val validUntilEpochMs: Long
) {
    fun isActive(nowMs: Long): Boolean = nowMs <= validUntilEpochMs
}

data class NeighborhoodSearchHit(
    val item: NeighborhoodCatalogItem,
    val shopNameFa: String,
    val activeOffers: List<NeighborhoodOffer>
)

object NeighborhoodSmartOps {
    /** مترادف‌های گفتاری فارسی برای جست‌وجوی دقیق‌تر. */
    val synonymsFa: Map<String, String> = mapOf(
        "قهوه خونه" to "کافه", "قهوه‌خانه" to "کافه", "خوراکی" to "غذا",
        "لباس فروشی" to "پوشاک", "دارو خونه" to "داروخانه",
        "تعمیر موبایل" to "تعمیرات موبایل", "گوشی خراب" to "تعمیرات موبایل",
        "ارزون" to "ارزان", "نزدیکترین" to "نزدیک ترین",
        "کتاب فروشی" to "کتاب", "شیرینی فروشی" to "شیرینی"
    )

    fun expandSynonyms(normalized: String): String {
        var out = normalized
        synonymsFa.forEach { (from, to) ->
            out = out.replace(LocalBusinessSearchOps.normalize(from), LocalBusinessSearchOps.normalize(to))
        }
        return out
    }

    /** بودجه معتبر از متن فارسی: «زیر ۵۰۰ هزار تومان»، «تا ۲ میلیون»، «حداکثر ۳۰۰۰۰۰». */
    fun parseBudgetToman(raw: String): Long? {
        val t = LocalBusinessSearchOps.normalize(raw)
            .map { ch -> if (ch in '۰'..'۹') '0' + (ch - '۰') else ch }.joinToString("")
        val million = Regex("""(?:زیر|تا|حداکثر|کمتر از)\s*([0-9]+(?:\.[0-9]+)?)\s*میلیون""").find(t)
        if (million != null) {
            val value = million.groupValues[1].toDoubleOrNull() ?: return null
            return (value * 1_000_000).toLong().takeIf { it > 0 }
        }
        val thousand = Regex("""(?:زیر|تا|حداکثر|کمتر از)\s*([0-9]+)\s*هزار""").find(t)
        if (thousand != null) {
            return thousand.groupValues[1].toLongOrNull()?.times(1_000)?.takeIf { it > 0 }
        }
        val plain = Regex("""(?:زیر|تا|حداکثر|کمتر از)\s*([0-9]{4,})""").find(t)
        return plain?.groupValues?.get(1)?.toLongOrNull()?.takeIf { it > 0 }
    }

    private val itemTitlesFa = listOf(
        listOf("قهوه نمونه", "صبحانه نمونه", "کیک نمونه", "چای نمونه", "ساندویچ نمونه", "آبمیوه نمونه", "سالاد نمونه", "سوپ نمونه", "دسر نمونه", "بسته پذیرایی نمونه"),
        listOf("پیراهن نمونه", "مانتو نمونه", "شال نمونه", "کیف نمونه", "کفش نمونه", "شلوار نمونه", "تیشرت نمونه", "پالتو نمونه", "دامن نمونه", "کمربند نمونه"),
        listOf("کرم نمونه", "ضدآفتاب نمونه", "شامپو نمونه", "عطر نمونه", "رژ نمونه", "ماسک مو نمونه", "لوسیون نمونه", "صابون نمونه", "سرم نمونه", "برس نمونه"),
        listOf("کتاب داستان نمونه", "کتاب آموزشی نمونه", "دفتر نمونه", "خودکار نمونه", "مداد نمونه", "کیف کتاب نمونه", "بوکمارک نمونه", "تقویم نمونه", "اطلس نمونه", "رمان نمونه"),
        listOf("نان نمونه", "شیر نمونه", "پنیر نمونه", "تخم مرغ نمونه", "برنج نمونه", "روغن نمونه", "چای خشک نمونه", "قند نمونه", "ماست نمونه", "میوه نمونه")
    )

    /** ۵۰ کالا/خدمت ساختگی، ده مورد برای هر یک از پنج مغازه پایلوت باشگاه QR. */
    val catalog: List<NeighborhoodCatalogItem> = SmartQrLoyaltyOps.pilotShops.flatMapIndexed { shopIndex, shop ->
        itemTitlesFa[shopIndex].mapIndexed { itemIndex, title ->
            NeighborhoodCatalogItem(
                id = "nb-${shop.id}-${itemIndex + 1}",
                shopId = shop.id,
                titleFa = title,
                keywords = listOf(title.removeSuffix(" نمونه"), shop.tradeFa, shop.areaFa),
                priceToman = 50_000L + (shopIndex * 10 + itemIndex) * 25_000L,
                available = itemIndex != 9
            )
        }
    }

    /** ۱۰ پیشنهاد ساختگی؛ اعتبار زمانی هر پیشنهاد صریح کنترل می‌شود. */
    fun offers(nowMs: Long): List<NeighborhoodOffer> =
        SmartQrLoyaltyOps.pilotShops.flatMapIndexed { shopIndex, shop ->
            listOf(
                NeighborhoodOffer("of-${shop.id}-a", shop.id, "پیشنهاد امروز ${shop.tradeFa} (نمایشی)", 10 + shopIndex, nowMs + 24L * 60 * 60 * 1000),
                NeighborhoodOffer("of-${shop.id}-b", shop.id, "پیشنهاد پایان هفته ${shop.tradeFa} (نمایشی)", 5 + shopIndex, nowMs + 7L * 24 * 60 * 60 * 1000)
            )
        }

    fun searchCatalog(rawQuery: String, nowMs: Long, maxBudgetToman: Long? = parseBudgetToman(rawQuery)): List<NeighborhoodSearchHit> {
        val query = expandSynonyms(LocalBusinessSearchOps.normalize(rawQuery))
        val tokens = query.split(' ').filter { it.length >= 2 && it !in setOf("زیر", "تا", "حداکثر", "هزار", "میلیون", "تومان", "ارزان") && it.none(Char::isDigit) }
        val activeOffers = offers(nowMs).filter { it.isActive(nowMs) }.groupBy { it.shopId }
        return catalog.filter { item ->
            item.available &&
                (maxBudgetToman == null || item.priceToman <= maxBudgetToman) &&
                (tokens.isEmpty() || tokens.all { token ->
                    val haystack = LocalBusinessSearchOps.normalize(
                        "${item.titleFa} ${item.keywords.joinToString(" ")} " +
                            (SmartQrLoyaltyOps.shop(item.shopId)?.let { "${it.nameFa} ${it.tradeFa} ${it.areaFa}" } ?: "")
                    )
                    token in haystack
                })
        }.sortedBy { it.priceToman }.map { item ->
            NeighborhoodSearchHit(
                item = item,
                shopNameFa = SmartQrLoyaltyOps.shop(item.shopId)?.nameFa ?: item.shopId,
                activeOffers = activeOffers[item.shopId].orEmpty()
            )
        }
    }

    /**
     * اتصال آزمایشگاهی به دفتر امتیاز باشگاه QR موجود:
     * خرید آزمایشیِ کالای کاتالوگ، فقط برای عضو همان مغازه امتیاز می‌سازد.
     */
    fun trialCheckout(
        state: LoyaltyState, customerId: String, itemId: String,
        requestKey: String, nowMs: Long
    ): LoyaltyResult {
        val item = catalog.firstOrNull { it.id == itemId }
            ?: return LoyaltyResult(state, ir.baios.toolbox.club.LoyaltyFailure.INVALID_AMOUNT)
        if (!item.available) return LoyaltyResult(state, ir.baios.toolbox.club.LoyaltyFailure.INVALID_AMOUNT)
        return SmartQrLoyaltyOps.earn(state, item.shopId, customerId, item.priceToman, requestKey, nowMs)
    }
}

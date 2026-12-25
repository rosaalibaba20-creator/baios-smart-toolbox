package ir.baios.toolbox.market

import android.content.Context

const val MARKET_DEMO_LABEL = "نمایشی"
const val MARKET_FILTER_ALL = "همه"

data class NeighborListing(
    val id: String,
    val title: String,
    val category: String,
    val priceLabel: String,
    val sellerLabel: String,
    val conditions: String,
    val isUserCreated: Boolean = false,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «بازارچه همسایه‌ها».
 * Zero real calls, zero payments, zero personal contact details, and zero data sent outside the device.
 */
object NeighborMarketDemoCatalog {
    val categories: List<String> = listOf(
        "کتاب و لوازم",
        "خانه و آشپزخانه",
        "ورزشی",
        "اسباب‌بازی",
        "هدیه دست‌ساز"
    )

    val filterCategories: List<String> = listOf(MARKET_FILTER_ALL) + categories

    val seedListings: List<NeighborListing> = listOf(
        NeighborListing(
            id = "mkt-books-set",
            title = "مجموعه ۳ جلد رمان فارسی دست‌دوم تمیز",
            category = "کتاب و لوازم",
            priceLabel = "۱۸۰٬۰۰۰ تومان (نمایشی)",
            sellerLabel = "همسایه نمونه واحد ۴ (نمایشی)",
            conditions = "بدون تماس یا پرداخت واقعی؛ تحویل حضوری فرضی در فضای عمومی محله (نمایشی)."
        ),
        NeighborListing(
            id = "mkt-teapot",
            title = "قوری سرامیکی سالم و کم‌استفاده",
            category = "خانه و آشپزخانه",
            priceLabel = "۲۲۰٬۰۰۰ تومان (نمایشی)",
            sellerLabel = "همسایه نمونه کوچه شرقی (نمایشی)",
            conditions = "صرفاً برای نمایش آگهی همسایگی؛ هیچ شماره تماس یا درگاه پرداختی وجود ندارد (نمایشی)."
        ),
        NeighborListing(
            id = "mkt-yoga-mat",
            title = "زیرانداز ورزش خانگی",
            category = "ورزشی",
            priceLabel = "۱۵۰٬۰۰۰ تومان (نمایشی)",
            sellerLabel = "همسایه نمونه بلوک دوم (نمایشی)",
            conditions = "کاملاً تمیز و نمایشی؛ ذخیره علاقه‌مندی فقط روی همین گوشی انجام می‌شود (نمایشی)."
        ),
        NeighborListing(
            id = "mkt-wooden-toy",
            title = "پازل چوبی کودکانه کامل",
            category = "اسباب‌بازی",
            priceLabel = "رایگان / هدیه همسایگی (نمایشی)",
            sellerLabel = "همسایه نمونه محله (نمایشی)",
            conditions = "بدون پرداخت و بدون ارسال اطلاعات شخصی؛ تنها جهت نمایش کارکرد بازارچه (نمایشی)."
        ),
        NeighborListing(
            id = "mkt-ceramic-mug",
            title = "لیوان دست‌ساز سفالی لعاب‌دار",
            category = "هدیه دست‌ساز",
            priceLabel = "۱۳۵٬۰۰۰ تومان (نمایشی)",
            sellerLabel = "کارگاه خانگی نمونه (نمایشی)",
            conditions = "نمایشی — بدون تعهد خرید، بدون تماس و بدون ارسال داده به فروشنده یا مغازه."
        )
    )
}

/** Pure local logic for filtering, creating, favoriting, and encoding demo neighbor listings. */
object NeighborMarketOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun toLatinDigits(input: String): String = input.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun formatDemoPrice(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "رایگان / توافقی ($MARKET_DEMO_LABEL)"
        val numericOnly = toLatinDigits(trimmed).replace(",", "").replace("٬", "").replace(" ", "")
        val asLong = numericOnly.toLongOrNull()
        val base = if (asLong != null && asLong > 0L) {
            val withSep = numericOnly.reversed().chunked(3).joinToString("٬").reversed()
            "${toPersianDigits(withSep)} تومان"
        } else if (asLong == 0L) {
            "رایگان"
        } else {
            toPersianDigits(trimmed)
        }
        return if (MARKET_DEMO_LABEL in base) base else "$base ($MARKET_DEMO_LABEL)"
    }

    fun filterListings(
        listings: List<NeighborListing>,
        selectedCategory: String = MARKET_FILTER_ALL,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet()
    ): List<NeighborListing> = listings.filter { item ->
        val catOk = selectedCategory == MARKET_FILTER_ALL || item.category == selectedCategory
        val favOk = !favoritesOnly || item.id in favoriteIds
        catOk && favOk
    }

    fun mergeListings(
        seedListings: List<NeighborListing>,
        createdListings: List<NeighborListing>
    ): List<NeighborListing> = createdListings + seedListings

    fun createLocalListing(
        createdListings: List<NeighborListing>,
        title: String,
        category: String,
        rawPrice: String,
        conditions: String,
        nextNumber: Int
    ): Pair<List<NeighborListing>, NeighborListing?> {
        val cleanTitle = title.trim()
        val cleanConditions = conditions.trim()
        if (cleanTitle.isEmpty() || category !in NeighborMarketDemoCatalog.categories) {
            return createdListings to null
        }
        val safeNumber = if (nextNumber < 1) 1 else nextNumber
        val finalConditions = when {
            cleanConditions.isEmpty() ->
                "ثبت‌شده فقط روی همین گوشی؛ بدون تماس یا پرداخت واقعی ($MARKET_DEMO_LABEL)."
            MARKET_DEMO_LABEL in cleanConditions -> cleanConditions
            else -> "$cleanConditions ($MARKET_DEMO_LABEL)"
        }
        val listing = NeighborListing(
            id = "local-mkt-$safeNumber",
            title = cleanTitle,
            category = category,
            priceLabel = formatDemoPrice(rawPrice),
            sellerLabel = "آگهی نمایشی من روی گوشی ($MARKET_DEMO_LABEL)",
            conditions = finalConditions,
            isUserCreated = true,
            isDemo = true
        )
        return (listOf(listing) + createdListings) to listing
    }

    fun addFavorite(
        favoriteIds: Set<String>,
        validIds: Set<String>,
        listingId: String
    ): Pair<Set<String>, Boolean> {
        if (listingId !in validIds || listingId in favoriteIds) return favoriteIds to false
        return (favoriteIds + listingId) to true
    }

    fun removeFavorite(
        favoriteIds: Set<String>,
        listingId: String
    ): Pair<Set<String>, Boolean> {
        if (listingId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - listingId) to true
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

    fun encodeListings(listings: List<NeighborListing>): String =
        listings.joinToString("\n") { item ->
            listOf(
                item.id,
                item.title,
                item.category,
                item.priceLabel,
                item.sellerLabel,
                item.conditions
            ).joinToString("|") { escape(it) }
        }

    fun decodeListings(raw: String?): List<NeighborListing> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 6) return@mapNotNull null
            NeighborListing(
                id = unescape(parts[0]),
                title = unescape(parts[1]),
                category = unescape(parts[2]),
                priceLabel = unescape(parts[3]),
                sellerLabel = unescape(parts[4]),
                conditions = unescape(parts[5]),
                isUserCreated = true,
                isDemo = true
            )
        }
}

/** Local-only SharedPreferences storage. Never uploads listings or favorites to any shop or server. */
object LocalNeighborMarketStore {
    private const val PREFS = "baios-neighbor-market"
    private const val KEY_CREATED = "created-listings"
    private const val KEY_FAVORITES = "favorite-listing-ids"
    private const val KEY_NEXT_NUMBER = "next-listing-number"
    private const val INITIAL_LISTING_NUMBER = 200

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun createdListings(context: Context): List<NeighborListing> =
        NeighborMarketOps.decodeListings(prefs(context).getString(KEY_CREATED, null))

    fun listings(context: Context): List<NeighborListing> =
        NeighborMarketOps.mergeListings(
            seedListings = NeighborMarketDemoCatalog.seedListings,
            createdListings = createdListings(context)
        )

    fun favoriteIds(context: Context): Set<String> {
        val validIds = listings(context).map { it.id }.toSet()
        return NeighborMarketOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { it in validIds }
            .toSet()
    }

    fun createListing(
        context: Context,
        title: String,
        category: String,
        rawPrice: String,
        conditions: String
    ): NeighborListing? {
        val p = prefs(context)
        val nextNum = p.getInt(KEY_NEXT_NUMBER, INITIAL_LISTING_NUMBER)
        val (updated, created) = NeighborMarketOps.createLocalListing(
            createdListings = createdListings(context),
            title = title,
            category = category,
            rawPrice = rawPrice,
            conditions = conditions,
            nextNumber = nextNum
        )
        if (created != null) {
            p.edit()
                .putString(KEY_CREATED, NeighborMarketOps.encodeListings(updated))
                .putInt(KEY_NEXT_NUMBER, nextNum + 1)
                .apply()
        }
        return created
    }

    fun addFavorite(context: Context, listingId: String): Boolean {
        val validIds = listings(context).map { it.id }.toSet()
        val (updated, changed) = NeighborMarketOps.addFavorite(favoriteIds(context), validIds, listingId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborMarketOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, listingId: String): Boolean {
        val (updated, changed) = NeighborMarketOps.removeFavorite(favoriteIds(context), listingId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborMarketOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

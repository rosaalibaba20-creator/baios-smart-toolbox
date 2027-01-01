package ir.baios.toolbox.reviews

import android.content.Context

const val REVIEWS_DEMO_LABEL = "نمایشی"
const val ANTI_FAKE_POLICY_TEXT =
    "خرید ستاره، سفارش امتیاز و ثبت نظر ساختگی در این برنامه اکیداً ممنوع است. " +
        "نظر واقعی منفی یا انتقادی مشتریان حذف نمی‌شود و مغازه می‌تواند در کنار هر نظر پاسخ رسمی خود را بنویسد."

data class ShopReviewEntry(
    val id: String,
    val shopId: String,
    val author: String,
    val stars: Int,
    val comment: String,
    val shopReply: String? = null,
    val isUserSubmitted: Boolean = false,
    val isDemo: Boolean = true
)

data class ReviewableShop(
    val id: String,
    val name: String,
    val category: String,
    val sampleReviews: List<ShopReviewEntry>,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for "امتیاز و نظر مشتری".
 * Every shop, rating, review, and shop reply is explicitly labeled «نمایشی».
 * No real merchants, users, or external server calls exist here.
 */
object ReviewsDemoCatalog {
    val shops: List<ReviewableShop> = listOf(
        ReviewableShop(
            id = "rev-shop-bakery",
            name = "نانوایی نمونه آفتاب",
            category = "نان و خواربار",
            sampleReviews = listOf(
                ShopReviewEntry(
                    id = "s-bak-1",
                    shopId = "rev-shop-bakery",
                    author = "مشتری نمونه ۱",
                    stars = 5,
                    comment = "نان تازه و تحویل منظم بود (نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: ممنون از همراهی شما.",
                    isDemo = true
                ),
                ShopReviewEntry(
                    id = "s-bak-2",
                    shopId = "rev-shop-bakery",
                    author = "مشتری نمونه ۲",
                    stars = 2,
                    comment = "ساعت شلوغ صف طولانی بود و انتظار زیاد شد (نظر انتقادی نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: این نظر واقعی بد حذف نمی‌شود؛ در حال بهبود سرعت صف هستیم.",
                    isDemo = true
                )
            )
        ),
        ReviewableShop(
            id = "rev-shop-cafe",
            name = "کافه نمونه سرو",
            category = "کافه و نوشیدنی",
            sampleReviews = listOf(
                ShopReviewEntry(
                    id = "s-caf-1",
                    shopId = "rev-shop-cafe",
                    author = "مشتری نمونه ۳",
                    stars = 5,
                    comment = "فضای آرام و برخورد محترمانه (نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: خوشحالیم که تجربه خوبی داشتید.",
                    isDemo = true
                ),
                ShopReviewEntry(
                    id = "s-caf-2",
                    shopId = "rev-shop-cafe",
                    author = "مشتری نمونه ۴",
                    stars = 3,
                    comment = "کیفیت خوب بود ولی زمان آماده‌سازی کمی طولانی شد (نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: سپاس از بازخورد دقیق شما؛ زمان آماده‌سازی را بررسی می‌کنیم.",
                    isDemo = true
                )
            )
        ),
        ReviewableShop(
            id = "rev-shop-books",
            name = "کتاب‌فروشی نمونه برگ",
            category = "کتاب و لوازم‌التحریر",
            sampleReviews = listOf(
                ShopReviewEntry(
                    id = "s-bok-1",
                    shopId = "rev-shop-books",
                    author = "مشتری نمونه ۵",
                    stars = 4,
                    comment = "تنوع مناسب کتاب‌های فارسی و چیدمان تمیز (نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: از ثبت نظر صادقانه شما سپاسگزاریم.",
                    isDemo = true
                ),
                ShopReviewEntry(
                    id = "s-bok-2",
                    shopId = "rev-shop-books",
                    author = "مشتری نمونه ۶",
                    stars = 2,
                    comment = "موجودی یکی از کتاب‌های فهرست تمام شده بود (نظر انتقادی نمایشی).",
                    shopReply = "پاسخ نمایشی مغازه: نظر شما باقی می‌ماند و به‌روزرسانی موجودی را پیگیری می‌کنیم.",
                    isDemo = true
                )
            )
        )
    )

    fun shopById(id: String): ReviewableShop? = shops.firstOrNull { it.id == id }
}

/**
 * Pure local logic for customer ratings & reviews.
 * Intentionally has NO delete method so negative real reviews cannot be silently removed.
 */
object ShopReviewsOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun addUserReview(
        existingUserReviews: List<ShopReviewEntry>,
        shopId: String,
        stars: Int,
        rawComment: String
    ): Pair<List<ShopReviewEntry>, Boolean> {
        if (ReviewsDemoCatalog.shopById(shopId) == null) return existingUserReviews to false
        if (stars !in 1..5) return existingUserReviews to false
        val comment = sanitize(rawComment)
        if (comment.isEmpty()) return existingUserReviews to false
        val newEntry = ShopReviewEntry(
            id = "user-$shopId-${comment.hashCode()}-${existingUserReviews.size + 1}",
            shopId = shopId,
            author = "شما (ذخیره محلی روی گوشی)",
            stars = stars,
            comment = comment,
            shopReply = "پاسخ نمایشی مغازه: نظر شما ثبت و قابل مشاهده است؛ نظرهای انتقادی حذف نمی‌شوند.",
            isUserSubmitted = true,
            isDemo = true
        )
        return (listOf(newEntry) + existingUserReviews) to true
    }

    fun combinedReviews(shop: ReviewableShop, userReviews: List<ShopReviewEntry>): List<ShopReviewEntry> =
        userReviews.filter { it.shopId == shop.id } + shop.sampleReviews

    fun reviewCount(shop: ReviewableShop, userReviews: List<ShopReviewEntry>): Int =
        combinedReviews(shop, userReviews).size

    fun averageStars(shop: ReviewableShop, userReviews: List<ShopReviewEntry>): Double {
        val all = combinedReviews(shop, userReviews)
        if (all.isEmpty()) return 0.0
        val avg = all.map { it.stars }.average()
        return kotlin.math.round(avg * 10.0) / 10.0
    }

    fun encodeUserReviews(reviews: List<ShopReviewEntry>): String =
        reviews.joinToString(RECORD_SEP) { r ->
            listOf(
                sanitize(r.id),
                sanitize(r.shopId),
                sanitize(r.author),
                r.stars.toString(),
                sanitize(r.comment),
                sanitize(r.shopReply.orEmpty())
            ).joinToString(FIELD_SEP)
        }

    fun decodeUserReviews(raw: String?): List<ShopReviewEntry> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 5) return@mapNotNull null
                val stars = parts[3].toIntOrNull()?.takeIf { it in 1..5 } ?: return@mapNotNull null
                val shopId = parts[1]
                if (ReviewsDemoCatalog.shopById(shopId) == null) return@mapNotNull null
                val comment = parts[4]
                if (comment.isBlank()) return@mapNotNull null
                val reply = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
                ShopReviewEntry(
                    id = parts[0],
                    shopId = shopId,
                    author = parts[2].ifBlank { "شما (ذخیره محلی روی گوشی)" },
                    stars = stars,
                    comment = comment,
                    shopReply = reply,
                    isUserSubmitted = true,
                    isDemo = true
                )
            }
}

/** Local-only SharedPreferences store. Never sends reviews off the device. */
object LocalShopReviewsStore {
    private const val PREFS = "baios-shop-reviews"
    private const val KEY_USER_REVIEWS = "user-reviews"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun userReviews(context: Context): List<ShopReviewEntry> =
        ShopReviewsOps.decodeUserReviews(prefs(context).getString(KEY_USER_REVIEWS, null))

    fun submitReview(context: Context, shopId: String, stars: Int, comment: String): Boolean {
        val (updated, added) = ShopReviewsOps.addUserReview(userReviews(context), shopId, stars, comment)
        if (added) {
            prefs(context).edit().putString(KEY_USER_REVIEWS, ShopReviewsOps.encodeUserReviews(updated)).apply()
        }
        return added
    }
}

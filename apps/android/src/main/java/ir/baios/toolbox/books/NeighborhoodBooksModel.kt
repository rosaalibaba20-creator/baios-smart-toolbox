package ir.baios.toolbox.books

import android.content.Context

const val BOOKS_DEMO_LABEL = "نمایشی"
const val BOOKS_FILTER_ALL = "همه"

data class NeighborhoodBook(
    val id: String,
    val title: String,
    val topic: String,
    val loanDurationLabel: String,
    val lenderLabel: String,
    val conditions: String,
    val isAvailable: Boolean = true,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for «کتاب و امانت محله».
 * Shows topic, lending duration, and clear conditions with explicit «نمایشی» labels.
 * Zero exact addresses, zero phone numbers, zero real lending requests, and zero data sent outside the device.
 */
object NeighborhoodBooksDemoCatalog {
    val topics: List<String> = listOf(
        "داستان و رمان",
        "علمی و عمومی",
        "کودک و نوجوان",
        "توسعه فردی",
        "تاریخ و فرهنگ"
    )

    val filterTopics: List<String> = listOf(BOOKS_FILTER_ALL) + topics

    val books: List<NeighborhoodBook> = listOf(
        NeighborhoodBook(
            id = "bk-persian-short-stories",
            title = "مجموعه داستان‌های کوتاه فارسی",
            topic = "داستان و رمان",
            loanDurationLabel = "۱۴ روز امانت (نمایشی)",
            lenderLabel = "کتابخانه خانگی همسایه نمونه (نمایشی)",
            conditions = "تحویل و بازگشت با سالم نگه‌داشتن کتاب؛ بدون نشانی دقیق یا شماره تماس (نمایشی).",
            isAvailable = true
        ),
        NeighborhoodBook(
            id = "bk-everyday-science",
            title = "دانستنی‌های ساده علم در زندگی روزمره",
            topic = "علمی و عمومی",
            loanDurationLabel = "۱۰ روز امانت (نمایشی)",
            lenderLabel = "همسایه دوستدار کتاب نمونه (نمایشی)",
            conditions = "درخواست امانت فقط روی همین گوشی ثبت می‌شود و داده‌ای ارسال نمی‌گردد (نمایشی).",
            isAvailable = true
        ),
        NeighborhoodBook(
            id = "bk-kids-fables",
            title = "قصه‌های مصور کودکانه برای شب",
            topic = "کودک و نوجوان",
            loanDurationLabel = "۷ روز امانت (نمایشی)",
            lenderLabel = "خانواده نمونه محله (نمایشی)",
            conditions = "در حال امانت نمایشی؛ فقط قابل ذخیره در علاقه‌مندی‌های روی گوشی است (نمایشی).",
            isAvailable = false
        ),
        NeighborhoodBook(
            id = "bk-habits-guide",
            title = "راهنمای عملی ساخت عادت‌های خوب",
            topic = "توسعه فردی",
            loanDurationLabel = "۲۱ روز امانت (نمایشی)",
            lenderLabel = "همسایه بلوک شرقی نمونه (نمایشی)",
            conditions = "امانت رایگان و نمایشی؛ لطفاً بدون خط‌کشی یا تا کردن برگه‌ها (نمایشی).",
            isAvailable = true
        ),
        NeighborhoodBook(
            id = "bk-local-history",
            title = "آشنایی با معماری و فرهنگ ایرانی",
            topic = "تاریخ و فرهنگ",
            loanDurationLabel = "۱۴ روز امانت (نمایشی)",
            lenderLabel = "مجموعه‌دار نمونه محله (نمایشی)",
            conditions = "بدون پرداخت، بدون تماس واقعی و بدون نمایش نشانی دقیق (نمایشی).",
            isAvailable = true
        )
    )

    fun bookById(id: String): NeighborhoodBook? = books.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo books and managing on-device favorites and borrow requests. */
object NeighborhoodBooksOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun availabilityLabel(book: NeighborhoodBook, isRequested: Boolean): String = when {
        isRequested -> "درخواست امانت روی گوشی ثبت شد ($BOOKS_DEMO_LABEL)"
        book.isAvailable -> "آماده امانت ($BOOKS_DEMO_LABEL)"
        else -> "در حال امانت ($BOOKS_DEMO_LABEL)"
    }

    fun filterBooks(
        books: List<NeighborhoodBook>,
        selectedTopic: String = BOOKS_FILTER_ALL,
        favoritesOnly: Boolean = false,
        requestsOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        requestedIds: Set<String> = emptySet()
    ): List<NeighborhoodBook> = books.filter { item ->
        val topicOk = selectedTopic == BOOKS_FILTER_ALL || item.topic == selectedTopic
        val favOk = !favoritesOnly || item.id in favoriteIds
        val reqOk = !requestsOnly || item.id in requestedIds
        topicOk && favOk && reqOk
    }

    fun requestBorrow(requestedIds: Set<String>, bookId: String): Pair<Set<String>, Boolean> {
        val book = NeighborhoodBooksDemoCatalog.bookById(bookId) ?: return requestedIds to false
        if (!book.isAvailable || bookId in requestedIds) return requestedIds to false
        return (requestedIds + bookId) to true
    }

    fun cancelBorrow(requestedIds: Set<String>, bookId: String): Pair<Set<String>, Boolean> {
        if (bookId !in requestedIds) return requestedIds to false
        return (requestedIds - bookId) to true
    }

    fun addFavorite(favoriteIds: Set<String>, bookId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodBooksDemoCatalog.bookById(bookId) == null) return favoriteIds to false
        if (bookId in favoriteIds) return favoriteIds to false
        return (favoriteIds + bookId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, bookId: String): Pair<Set<String>, Boolean> {
        if (bookId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - bookId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads favorites or borrow requests outside the device. */
object LocalNeighborhoodBooksStore {
    private const val PREFS = "baios-neighborhood-books"
    private const val KEY_FAVORITES = "favorite-book-ids"
    private const val KEY_REQUESTS = "requested-book-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodBooksOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodBooksDemoCatalog.bookById(it) != null }
            .toSet()

    fun requestedIds(context: Context): Set<String> =
        NeighborhoodBooksOps.decodeIds(prefs(context).getString(KEY_REQUESTS, null))
            .filter { NeighborhoodBooksDemoCatalog.bookById(it) != null }
            .toSet()

    fun addFavorite(context: Context, bookId: String): Boolean {
        val (updated, changed) = NeighborhoodBooksOps.addFavorite(favoriteIds(context), bookId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodBooksOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, bookId: String): Boolean {
        val (updated, changed) = NeighborhoodBooksOps.removeFavorite(favoriteIds(context), bookId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodBooksOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun requestBorrow(context: Context, bookId: String): Boolean {
        val (updated, changed) = NeighborhoodBooksOps.requestBorrow(requestedIds(context), bookId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTS, NeighborhoodBooksOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun cancelBorrow(context: Context, bookId: String): Boolean {
        val (updated, changed) = NeighborhoodBooksOps.cancelBorrow(requestedIds(context), bookId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTS, NeighborhoodBooksOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}

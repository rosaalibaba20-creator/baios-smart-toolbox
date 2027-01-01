package ir.baios.toolbox.businesssearch

import android.content.Context
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

const val BUSINESS_SEARCH_DEMO_LABEL = "نمایشی"

/** Exact 8 categories for «جست‌وجوی کسب‌وکار محلی». */
enum class BusinessCategory(val titleFa: String, val keywords: List<String>) {
    FOOD("خوراک و رستوران", listOf("رستوران", "غذا", "کافه", "نانوایی", "فست فود", "ساندویچ", "خوراک", "آش", "پیتزا", "شیرینی")),
    CLOTHING("پوشاک", listOf("پوشاک", "لباس", "مانتو", "کفش", "بوتیک", "کیف", "شال", "خیاطی")),
    BEAUTY("آرایشی و بهداشتی", listOf("آرایشی", "بهداشتی", "عطر", "آرایشگاه", "سالن", "پوست", "مو")),
    REPAIRS("تعمیرات", listOf("تعمیرات", "تعمیرگاه", "تعمیر", "موبایل", "گوشی", "لپ تاپ", "لوازم خانگی", "خودرو", "برق")),
    HOME_SERVICES("خدمات خانه", listOf("خدمات خانه", "لوله کشی", "نظافت", "نقاشی", "کابینت", "تاسیسات", "کلیدسازی")),
    HEALTH("سلامت", listOf("سلامت", "داروخانه", "کلینیک", "درمانگاه", "پزشک", "عینک", "آزمایشگاه")),
    EDUCATION("آموزش", listOf("آموزش", "آموزشگاه", "زبان", "کلاس", "کتاب", "لوازم التحریر", "کامپیوتر")),
    OTHER("سایر", listOf("سایر", "گل", "هدیه", "ورزشی", "پت شاپ", "ابزار"))
}

data class HamedanNeighborhood(
    val id: String,
    val nameFa: String,
    val x: Float,
    val y: Float,
    val aliases: List<String> = emptyList()
)

data class DemoOffer(
    val id: String,
    val titleFa: String,
    val discountPercent: Int,
    val code: String,
    val expiresFa: String,
    val isDemo: Boolean = true,
    val validUntilEpochMs: Long? = 1_798_761_600_000L + 30L * 24 * 60 * 60 * 1000
) {
    // انقضای نامعلوم (null) فعال نیست و لحظه دقیق انقضا هم دیگر فعال نیست.
    fun isActive(nowMs: Long): Boolean =
        discountPercent in 1..100 && validUntilEpochMs != null && nowMs < validUntilEpochMs
}

data class DemoReview(
    val id: String,
    val authorFa: String,
    val stars: Int,
    val commentFa: String,
    val isDemo: Boolean = true
)

data class DemoDigitalItem(
    val keywords: List<String>,
    val itemNameFa: String,
    val available: Boolean,
    val priceRangeFa: String,
    val priceToman: Long? = null
)

data class LocalBusiness(
    val id: String,
    val nameFa: String,
    val category: BusinessCategory,
    val neighborhoodId: String,
    val neighborhoodNameFa: String,
    val x: Float,
    val y: Float,
    val rating: Double,
    val reviewCount: Int,
    val openHour: Int,
    val closeHour: Int,
    val hoursLabelFa: String,
    val descriptionFa: String,
    val isVip: Boolean,
    val offers: List<DemoOffer>,
    val reviews: List<DemoReview>,
    val digitalCatalog: List<DemoDigitalItem>,
    val isDemo: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sourceLabelFa: String? = null,
    val verificationLabelFa: String? = null,
    val addressLabelFa: String? = null,
    val phoneLabelFa: String? = null,
    val checkedLabelFa: String? = null,
    val imageLabelFa: String? = null,
    // منبع، پیوند و تاریخ منبع از تاریخ بررسی جدا نگه داشته می‌شوند تا
    // تاریخ استخراج داده با تاریخ راستی‌آزمایی یکی وانمود نشود.
    val sourceUrl: String? = null,
    val sourceDateLabelFa: String? = null,
    val reviewDateLabelFa: String? = null
) {
    // تخفیف فقط وقتی فعال است که درصد معتبر و اعتبار زمانیِ معلوم و آینده باشد.
    val hasDiscount: Boolean get() = hasActiveDiscount(System.currentTimeMillis())
    fun hasDiscount(nowMs: Long): Boolean = hasActiveDiscount(nowMs)
    fun activeOffers(nowMs: Long): List<DemoOffer> = offers.filter { it.isActive(nowMs) }
    fun hasActiveDiscount(nowMs: Long): Boolean = activeOffers(nowMs).isNotEmpty()
}

data class BusinessSearchFilter(
    val selectedCategory: BusinessCategory? = null,
    val onlyDiscount: Boolean = false,
    val onlyVip: Boolean = false,
    val onlyHighRating: Boolean = false,
    val sortByNearest: Boolean = false,
    val onlyOpenNow: Boolean = false
)

data class ParsedBusinessQuery(
    val cleanQuery: String,
    val matchedCategory: BusinessCategory?,
    val matchedNeighborhoodId: String?,
    val prefersNearest: Boolean,
    val maxBudgetToman: Long? = null
)

data class RankedBusiness(
    val business: LocalBusiness,
    // null یعنی فاصله معلوم نیست؛ از مختصات نمونه محله فاصله واقعی ساخته نمی‌شود.
    val distanceKm: Double?,
    val score: Double,
    val isOpenNow: Boolean,
    val hasDiscount: Boolean,
    val rankReasonFa: String
)

data class EmptySearchSuggestion(
    val messageFa: String,
    val suggestedNeighborhood: HamedanNeighborhood?,
    val suggestedCategory: BusinessCategory?
)

data class DigitalChatMessage(
    val fromUser: Boolean,
    val textFa: String
)

/**
 * 100% synthetic demo dataset for pilot city Hamedan.
 * ZERO real business names, addresses, phone numbers, or prices.
 * Every sample carries isDemo = true and explicit «نمایشی» labels.
 */
object HamedanDemoData {
    val neighborhoods: List<HamedanNeighborhood> = listOf(
        HamedanNeighborhood("bouali", "خیابان بوعلی", 0.50f, 0.45f, listOf("بوعلی", "خیابان بوعلی")),
        HamedanNeighborhood("emam", "میدان امام", 0.48f, 0.30f, listOf("میدان امام", "امام")),
        HamedanNeighborhood("saeidieh", "سعیدیه", 0.32f, 0.62f, listOf("سعیدیه")),
        HamedanNeighborhood("ostadan", "استادان", 0.24f, 0.42f, listOf("استادان")),
        HamedanNeighborhood("shariati", "شریعتی", 0.66f, 0.38f, listOf("شریعتی")),
        HamedanNeighborhood("mahdieh", "مهدیه", 0.58f, 0.68f, listOf("مهدیه")),
        HamedanNeighborhood("etemadieh", "اعتمادیه", 0.78f, 0.58f, listOf("اعتمادیه")),
        HamedanNeighborhood("madani", "شهرک مدنی", 0.20f, 0.18f, listOf("مدنی", "شهرک مدنی")),
        HamedanNeighborhood("ekbatan", "بازار اکباتان", 0.46f, 0.34f, listOf("اکباتان", "بازار اکباتان")),
        HamedanNeighborhood("qhaem", "میدان قائم", 0.38f, 0.52f, listOf("قائم", "میدان قائم")),
        HamedanNeighborhood("resalat", "میدان رسالت", 0.70f, 0.30f, listOf("رسالت", "میدان رسالت")),
        HamedanNeighborhood("pasdaran", "خیابان پاسداران", 0.62f, 0.48f, listOf("پاسداران", "خیابان پاسداران")),
        HamedanNeighborhood("honarestan", "خیابان هنرستان", 0.55f, 0.40f, listOf("هنرستان", "خیابان هنرستان"))
    )

    fun neighborhoodById(id: String?): HamedanNeighborhood? =
        neighborhoods.firstOrNull { it.id == id }

    val businesses: List<LocalBusiness> = listOf(
        LocalBusiness(
            id = "hmd-food-1",
            nameFa = "رستوران نمونه الوند (نمایشی)",
            category = BusinessCategory.FOOD,
            neighborhoodId = "bouali",
            neighborhoodNameFa = "خیابان بوعلی",
            x = 0.52f, y = 0.46f,
            rating = 4.7, reviewCount = 124,
            openHour = 11, closeHour = 23,
            hoursLabelFa = "۱۱ تا ۲۳ (نمایشی)",
            descriptionFa = "رستوران ساختگی در شهر پایلوت همدان برای نمایش جست‌وجوی محلی؛ هیچ نشانی یا شماره واقعی ندارد (نمایشی).",
            isVip = true,
            offers = listOf(DemoOffer("o1", "تخفیف نمایشی غذای روز", 15, "DEMO-HMD-101", "پایان هفته (نمایشی)")),
            reviews = listOf(
                DemoReview("r1", "کاربر نمایشی ۱", 5, "کیفیت نمونه و فضای آرام (نمایشی)."),
                DemoReview("r2", "کاربر نمایشی ۲", 4, "ساعت شلوغ کمی معطلی داشت (نمایشی).")
            ),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("کباب", "چلو", "ناهار"), "پرس نمونه غذا", true, "قیمت نمایشی و قطعی نیست"),
                DemoDigitalItem(listOf("سوپ", "آش"), "پیش‌غذای نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-food-2",
            nameFa = "کافه‌نان نمونه هگمتانه (نمایشی)",
            category = BusinessCategory.FOOD,
            neighborhoodId = "bouali",
            neighborhoodNameFa = "خیابان بوعلی",
            x = 0.47f, y = 0.43f,
            rating = 4.6, reviewCount = 89,
            openHour = 8, closeHour = 22,
            hoursLabelFa = "۸ تا ۲۲ (نمایشی)",
            descriptionFa = "کافه و نانوایی ساختگی جهت نمایش کارت و رتبه‌بندی محلی بدون اطلاعات واقعی (نمایشی).",
            isVip = false,
            offers = listOf(DemoOffer("o2", "پیشنهاد نمایشی صبحانه", 10, "DEMO-HMD-102", "تا پایان ماه (نمایشی)")),
            reviews = listOf(DemoReview("r3", "کاربر نمایشی ۳", 5, "برخورد محترمانه نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("قهوه", "لاته", "چای"), "نوشیدنی گرم نمونه", true, "قیمت نمایشی و قطعی نیست"),
                DemoDigitalItem(listOf("نان", "صبحانه"), "بسته صبحانه نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-repair-1",
            nameFa = "تعمیرگاه موبایل نمونه سینا (نمایشی)",
            category = BusinessCategory.REPAIRS,
            neighborhoodId = "bouali",
            neighborhoodNameFa = "خیابان بوعلی",
            x = 0.54f, y = 0.48f,
            rating = 4.5, reviewCount = 63,
            openHour = 9, closeHour = 21,
            hoursLabelFa = "۹ تا ۲۱ (نمایشی)",
            descriptionFa = "مرکز ساختگی تعمیرات موبایل برای آزمایش جست‌وجو و کارمند دیجیتال (نمایشی).",
            isVip = false,
            offers = listOf(DemoOffer("o3", "تخفیف نمایشی عیب‌یابی", 20, "DEMO-HMD-201", "۴۸ ساعت آینده (نمایشی)")),
            reviews = listOf(DemoReview("r4", "کاربر نمایشی ۴", 5, "تحویل به‌موقع نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("باتری", "موبایل", "گوشی"), "تعویض باتری نمونه", true, "قیمت نمایشی و قطعی نیست"),
                DemoDigitalItem(listOf("صفحه", "تاچ", "ال سی دی"), "صفحه‌نمایش نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-repair-2",
            nameFa = "تعمیرگاه نمونه دوردست (نمایشی VIP)",
            category = BusinessCategory.REPAIRS,
            neighborhoodId = "madani",
            neighborhoodNameFa = "شهرک مدنی",
            x = 0.18f, y = 0.16f,
            rating = 3.1, reviewCount = 19,
            openHour = 10, closeHour = 19,
            hoursLabelFa = "۱۰ تا ۱۹ (نمایشی)",
            descriptionFa = "نمونه ساختگی VIP با امتیاز پایین و فاصله زیاد جهت نمایش اینکه VIP نمی‌تواند کیفیت پایین را پنهان کند (نمایشی).",
            isVip = true,
            offers = emptyList(),
            reviews = listOf(DemoReview("r5", "کاربر نمایشی ۵", 3, "زمان انتظار طولانی نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("موبایل", "شارژر"), "کابل شارژ نمونه", false, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-cloth-1",
            nameFa = "پوشاک نمونه آبشار (نمایشی)",
            category = BusinessCategory.CLOTHING,
            neighborhoodId = "saeidieh",
            neighborhoodNameFa = "سعیدیه",
            x = 0.34f, y = 0.60f,
            rating = 4.4, reviewCount = 52,
            openHour = 10, closeHour = 22,
            hoursLabelFa = "۱۰ تا ۲۲ (نمایشی)",
            descriptionFa = "فروشگاه پوشاک ساختگی برای تست فیلتر و کد تخفیف نمایشی (نمایشی).",
            isVip = true,
            offers = listOf(DemoOffer("o4", "تخفیف نمایشی فصل", 25, "DEMO-HMD-301", "سه روز آینده (نمایشی)")),
            reviews = listOf(DemoReview("r6", "کاربر نمایشی ۶", 4, "تنوع رنگ نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("پیراهن", "لباس", "مانتو"), "پوشاک فصلی نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-beauty-1",
            nameFa = "آرایشی و بهداشتی نمونه نیلوفر (نمایشی)",
            category = BusinessCategory.BEAUTY,
            neighborhoodId = "ostadan",
            neighborhoodNameFa = "استادان",
            x = 0.26f, y = 0.44f,
            rating = 4.2, reviewCount = 41,
            openHour = 9, closeHour = 21,
            hoursLabelFa = "۹ تا ۲۱ (نمایشی)",
            descriptionFa = "فروشگاه ساختگی محصولات آرایشی و بهداشتی در همدان (نمایشی).",
            isVip = false,
            offers = listOf(DemoOffer("o5", "پیشنهاد نمایشی مراقبت پوست", 12, "DEMO-HMD-401", "این هفته (نمایشی)")),
            reviews = listOf(DemoReview("r7", "کاربر نمایشی ۷", 4, "بسته‌بندی مرتب نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("کرم", "پوست", "ضدآفتاب"), "محصول مراقبتی نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-home-1",
            nameFa = "خدمات خانه نمونه آفتاب (نمایشی)",
            category = BusinessCategory.HOME_SERVICES,
            neighborhoodId = "shariati",
            neighborhoodNameFa = "شریعتی",
            x = 0.65f, y = 0.40f,
            rating = 4.3, reviewCount = 34,
            openHour = 8, closeHour = 20,
            hoursLabelFa = "۸ تا ۲۰ (نمایشی)",
            descriptionFa = "تیم ساختگی خدمات خانه شامل نظافت و لوله‌کشی نمونه بدون تماس واقعی (نمایشی).",
            isVip = false,
            offers = emptyList(),
            reviews = listOf(DemoReview("r8", "کاربر نمایشی ۸", 4, "سرعت حضور نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("نظافت", "لوله", "تاسیسات"), "خدمات خانه نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-health-1",
            nameFa = "داروخانه نمونه امید (نمایشی)",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "emam",
            neighborhoodNameFa = "میدان امام",
            x = 0.49f, y = 0.31f,
            rating = 4.8, reviewCount = 156,
            openHour = 0, closeHour = 24,
            hoursLabelFa = "شبانه‌روزی (نمایشی)",
            descriptionFa = "نمونه ساختگی حوزه سلامت در میدان امام همدان؛ مشاوره پزشکی واقعی ارائه نمی‌دهد (نمایشی).",
            isVip = false,
            offers = listOf(DemoOffer("o6", "تخفیف نمایشی مکمل", 5, "DEMO-HMD-501", "تا پایان هفته (نمایشی)")),
            reviews = listOf(DemoReview("r9", "کاربر نمایشی ۹", 5, "دسترسی راحت نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("ویتامین", "مکمل", "ماسک"), "اقلام بهداشتی نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-edu-1",
            nameFa = "آموزشگاه زبان نمونه فردا (نمایشی)",
            category = BusinessCategory.EDUCATION,
            neighborhoodId = "mahdieh",
            neighborhoodNameFa = "مهدیه",
            x = 0.59f, y = 0.66f,
            rating = 4.6, reviewCount = 77,
            openHour = 9, closeHour = 21,
            hoursLabelFa = "۹ تا ۲۱ (نمایشی)",
            descriptionFa = "مرکز آموزشی ساختگی بدون ثبت‌نام یا پرداخت واقعی (نمایشی).",
            isVip = true,
            offers = listOf(DemoOffer("o7", "تخفیف نمایشی ترم اول", 18, "DEMO-HMD-601", "ثبت‌نام نمایشی")),
            reviews = listOf(DemoReview("r10", "کاربر نمایشی ۱۰", 5, "محیط آموزشی نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("زبان", "انگلیسی", "کلاس"), "دوره آموزشی نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        ),
        LocalBusiness(
            id = "hmd-other-1",
            nameFa = "گلفروشی و هدیه نمونه بهار (نمایشی)",
            category = BusinessCategory.OTHER,
            neighborhoodId = "etemadieh",
            neighborhoodNameFa = "اعتمادیه",
            x = 0.77f, y = 0.57f,
            rating = 4.5, reviewCount = 44,
            openHour = 9, closeHour = 22,
            hoursLabelFa = "۹ تا ۲۲ (نمایشی)",
            descriptionFa = "نمونه ساختگی در دسته سایر برای آزمایش تنوع دسته‌بندی‌ها (نمایشی).",
            isVip = false,
            offers = listOf(DemoOffer("o8", "پیشنهاد نمایشی دسته گل", 10, "DEMO-HMD-701", "مناسبتی (نمایشی)")),
            reviews = listOf(DemoReview("r11", "کاربر نمایشی ۱۱", 5, "طراحی زیبای نمونه (نمایشی).")),
            digitalCatalog = listOf(
                DemoDigitalItem(listOf("گل", "هدیه", "گلدون"), "بسته گل نمونه", true, "قیمت نمایشی و قطعی نیست")
            )
        )
    )
}

/** Pure search, parsing, ranking, QR matrix, and digital-employee logic. */
object LocalBusinessSearchOps {
    fun normalize(raw: String): String = raw
        .lowercase()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200c', ' ')
        .replace(Regex("[«»\"'.،!؟?]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun formatDistanceFa(km: Double): String {
        val rounded = (km * 10.0).roundToInt() / 10.0
        return if (rounded < 1.0) {
            val meters = (km * 1000).roundToInt().coerceAtLeast(50)
            "${toPersianDigits(meters.toString())} متر (تقریبی)"
        } else {
            "${toPersianDigits(rounded.toString())} کیلومتر (تقریبی)"
        }
    }

    fun formatRatingFa(rating: Double): String = toPersianDigits(rating.toString())

    fun formatDistanceLabelFa(business: LocalBusiness, distanceKm: Double?): String = when {
        distanceKm == null -> "فاصله نامشخص"
        business.isDemo -> "فاصله نمایشی: ${formatDistanceFa(distanceKm)}"
        else -> "فاصله تقریبی: ${formatDistanceFa(distanceKm)}"
    }

    fun formatRatingLabelFa(business: LocalBusiness): String =
        if (business.reviewCount > 0) {
            "امتیاز ${formatRatingFa(business.rating)} از ${toPersianDigits(business.reviewCount.toString())} نظر" +
                if (business.isDemo) " (نمایشی)" else ""
        } else {
            "امتیاز ثبت نشده است"
        }

    fun distanceKm(x1: Float, y1: Float, x2: Float, y2: Float): Double =
        hypot((x1 - x2).toDouble(), (y1 - y2).toDouble()) * 7.5

    fun isOpenAt(business: LocalBusiness, hour: Int): Boolean {
        if (business.openHour !in 0..23 || business.closeHour !in 0..24) return false
        if (business.openHour == business.closeHour) return false
        val h = hour.coerceIn(0, 23)
        if (business.openHour == 0 && business.closeHour >= 24) return true
        return if (business.closeHour > business.openHour) {
            h in business.openHour until business.closeHour
        } else {
            h >= business.openHour || h < business.closeHour
        }
    }

    private fun matchBestCategory(normalizedQuery: String): BusinessCategory? {
        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }.toSet()
        var bestCategory: BusinessCategory? = null
        var bestScore = 0
        for (cat in BusinessCategory.entries) {
            val candidates = cat.keywords + cat.titleFa
            for (rawKw in candidates) {
                val kw = normalize(rawKw)
                if (kw.isEmpty()) continue
                val matched = if (' ' in kw) {
                    " $kw " in " $normalizedQuery "
                } else {
                    kw in tokens || (kw.length >= 4 && tokens.any { it.startsWith(kw) })
                }
                if (matched && kw.length > bestScore) {
                    bestScore = kw.length
                    bestCategory = cat
                }
            }
        }
        return bestCategory
    }

    fun parseQuery(raw: String): ParsedBusinessQuery {
        val t = NeighborhoodSmartOps.expandSynonyms(normalize(raw))
        if (t.isEmpty()) return ParsedBusinessQuery("", null, null, false)
        val maxBudgetToman = NeighborhoodSmartOps.parseBudgetToman(raw)

        val prefersNearest = "نزدیک من" in t || "نزدیکترین" in t || "نزدیک ترین" in t || "نزدیک" in t
        val matchedNeighborhood = HamedanDemoData.neighborhoods.firstOrNull { n ->
            n.aliases.any { alias -> normalize(alias) in t } || normalize(n.nameFa) in t
        }
        val matchedCategory = matchBestCategory(t)

        var residual = t
        if (matchedNeighborhood != null) {
            residual = residual
                .replace("در ${normalize(matchedNeighborhood.nameFa)}", " ")
                .replace(normalize(matchedNeighborhood.nameFa), " ")
            matchedNeighborhood.aliases.forEach { alias ->
                residual = residual.replace("در ${normalize(alias)}", " ").replace(normalize(alias), " ")
            }
        }
        residual = residual.replace(Regex("""(زیر|تا|حداکثر|کمتر از)\s*[0-9۰-۹]+(\.[0-9]+)?\s*(میلیون|هزار)?\s*(تومان|ریال)?"""), " ")
        listOf("نزدیک من", "نزدیک ترین", "نزدیکترین", "در ", "تو ", "سمت ").forEach { filler ->
            residual = residual.replace(filler, " ")
        }
        residual = residual.replace(Regex("\\s+"), " ").trim()

        return ParsedBusinessQuery(
            cleanQuery = residual,
            matchedCategory = matchedCategory,
            matchedNeighborhoodId = matchedNeighborhood?.id,
            prefersNearest = prefersNearest,
            maxBudgetToman = maxBudgetToman
        )
    }

    /**
     * Transparent ranking:
     * - Proximity: 0..40
     * - Rating: 0..50
     * - Active (not expired) offer: +8
     * - VIP advertising has NO effect on ranking at all.
     */
    fun scoreOf(business: LocalBusiness, distanceKm: Double?, nowMs: Long = System.currentTimeMillis()): Double {
        val proximityPts = if (distanceKm == null) 0.0 else max(0.0, 5.0 - distanceKm) * 8.0
        // امتیاز نامعلوم امتیاز متوسط وانمود نمی‌شود و نمره رتبه نمی‌گیرد.
        val ratingPts = if (business.reviewCount > 0) {
            business.rating.coerceIn(0.0, 5.0) * 10.0
        } else {
            0.0
        }
        val offerPts = if (business.hasActiveDiscount(nowMs)) 8.0 else 0.0
        return proximityPts + ratingPts + offerPts
    }

    fun buildRankReason(business: LocalBusiness, distanceKm: Double?, isOpenNow: Boolean, nowMs: Long = System.currentTimeMillis()): String {
        val parts = mutableListOf<String>()
        if (distanceKm == null) parts += "فاصله نامشخص"
        else if (distanceKm <= 1.2) parts += "نزدیک به موقعیت انتخابی"
        else if (distanceKm >= 3.5) parts += "فاصله نسبتاً زیاد"

        if (business.reviewCount == 0) parts += "امتیاز ثبت نشده"
        else if (business.rating >= 4.4) parts += "امتیاز بالا"
        else if (business.rating < 3.6) parts += "امتیاز پایین‌تر"
        business.verificationLabelFa?.let { parts += it }

        if (business.hasActiveDiscount(nowMs)) parts += "دارای تخفیف فعال"
        if (isOpenNow) parts += "الان باز است"

        val base = if (parts.isEmpty()) "نتیجه متعادل در همدان" else parts.joinToString("، ")
        return if (business.isVip) {
            if ((business.reviewCount > 0 && business.rating < 3.8) || (distanceKm ?: 0.0) > 4.0) {
                "$base؛ برچسب VIP در رتبه‌بندی هیچ اثری ندارد و فاصله زیاد یا امتیاز پایین را پنهان نمی‌کند."
            } else {
                "$base (برچسب VIP تبلیغاتی است و در رتبه‌بندی اثری ندارد)."
            }
        } else {
            "$base."
        }
    }

    fun searchAndRank(
        businesses: List<LocalBusiness>,
        refX: Float,
        refY: Float,
        rawQuery: String,
        filter: BusinessSearchFilter,
        currentHour: Int,
        nowMs: Long = System.currentTimeMillis(),
        referenceIsRealLocation: Boolean = false,
        referenceLatitude: Double? = null,
        referenceLongitude: Double? = null
    ): List<RankedBusiness> {
        val parsed = parseQuery(rawQuery)
        val effectiveCategory = filter.selectedCategory ?: parsed.matchedCategory
        val effectiveNearest = filter.sortByNearest || parsed.prefersNearest
        val queryTokens = parsed.cleanQuery.split(' ').filter { it.length >= 2 }

        val ranked = businesses.mapNotNull { b ->
            if (effectiveCategory != null && b.category != effectiveCategory) return@mapNotNull null
            if (parsed.matchedNeighborhoodId != null && b.neighborhoodId != parsed.matchedNeighborhoodId) {
                return@mapNotNull null
            }
            if (filter.onlyDiscount && !b.hasActiveDiscount(nowMs)) return@mapNotNull null
            // واژه‌های دقیق پرسش (مثل رستوران، نانوایی، لباسشویی) باید در
            // خود کسب‌وکار باشند؛ هم‌دسته بودن به‌تنهایی کافی نیست.
            // عنوان دسته فقط وقتی عمومی است که کل پرسش همان عنوان باشد؛
            // «رستوران» به‌تنهایی واژه دقیق صنف است و نباید دور زده شود.
            val titleTokens = effectiveCategory?.titleFa?.let { normalize(it).split(' ') } ?: emptyList()
            val genericTokens = ((if (parsed.cleanQuery == normalize(effectiveCategory?.titleFa.orEmpty())) titleTokens else emptyList()) +
                listOf("غذا", "خوراک", "خدمات", "سایر", "و", "در", "نزدیک", "من", "ارزان", "تومان", "ریال", "هزار", "میلیون", "زیر", "تا", "حداکثر", "کمتر", "از"))
            val specificTokens = queryTokens.filter { it !in genericTokens && it.none(Char::isDigit) }
            val businessHaystack = normalize(
                "${b.nameFa} ${b.neighborhoodNameFa} ${b.descriptionFa} ${b.addressLabelFa.orEmpty()} " +
                    b.digitalCatalog.joinToString(" ") { it.keywords.joinToString(" ") + " " + it.itemNameFa }
            )
            if (specificTokens.isNotEmpty() && !specificTokens.all { it in businessHaystack }) {
                return@mapNotNull null
            }
            if (parsed.maxBudgetToman != null) {
                // بودجه فقط با کالای موجود، قیمت‌دار و مرتبط با پرسش سنجیده
                // می‌شود؛ کالای ارزان نامرتبط یا ناموجود آن را پاس نمی‌کند.
                // همه واژه‌های مشخص کالا باید در همان کالا باشند؛ مثلاً
                // «کفش چرمی» گران با «کفش معمولی» ارزان پاس نمی‌شود.
                // واژه‌های عنوان دسته (مثل رستوران در «خوراک و رستوران»)
                // نوع کسب‌وکارند، نه مشخصه کالا.
                val budgetTokens = specificTokens.filter { it !in titleTokens }
                val relevantPriced = b.digitalCatalog.filter { item ->
                    val itemHaystack = normalize(item.keywords.joinToString(" ") + " " + item.itemNameFa)
                    item.available && (item.priceToman ?: 0L) > 0L &&
                        budgetTokens.all { token -> token in itemHaystack }
                }.mapNotNull { it.priceToman }
                if (relevantPriced.isEmpty() || relevantPriced.none { it <= parsed.maxBudgetToman }) {
                    return@mapNotNull null
                }
            }
            if (filter.onlyVip && !b.isVip) return@mapNotNull null
            if (filter.onlyHighRating && (b.reviewCount == 0 || b.rating < 4.0)) return@mapNotNull null
            val openNow = isOpenAt(b, currentHour)
            if (filter.onlyOpenNow && !openNow) return@mapNotNull null

            // فاصله فقط برای داده نمایشی آزمایشگاه یا موقعیت واقعی کاربر
            // با مختصات واقعی کسب‌وکار حساب می‌شود؛ مرکز نمونه محله کافی نیست.
            val dist: Double? = when {
                b.isDemo -> distanceKm(refX, refY, b.x, b.y)
                referenceIsRealLocation && referenceLatitude != null && referenceLongitude != null &&
                    b.latitude != null && b.longitude != null ->
                    haversineKm(referenceLatitude, referenceLongitude, b.latitude, b.longitude)
                else -> null
            }
            RankedBusiness(
                business = b,
                distanceKm = dist,
                score = scoreOf(b, dist, nowMs),
                isOpenNow = openNow,
                hasDiscount = b.hasActiveDiscount(nowMs),
                rankReasonFa = buildRankReason(b, dist, openNow, nowMs)
            )
        }

        return if (effectiveNearest) {
            // نامشخص‌ها آخر می‌آیند و نزدیک وانمود نمی‌شوند.
            ranked.sortedWith(
                compareBy<RankedBusiness> { it.distanceKm == null }
                    .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                    .thenByDescending { it.score }
            )
        } else {
            // اولویت اعلام‌شده همدان: فرش ملی، پزشکی، پوشاک و رستوران‌ها.
            ranked.sortedWith(
                compareBy<RankedBusiness> { priorityTier(it.business) }
                    .thenByDescending { it.score }
                    .thenBy { it.distanceKm ?: Double.MAX_VALUE }
            )
        }
    }

    fun priorityTier(business: LocalBusiness): Int = when {
        business.id == "sourced-farsh-melli-hamedan" -> 0
        business.category == BusinessCategory.HEALTH -> 1
        business.category == BusinessCategory.CLOTHING -> 2
        business.category == BusinessCategory.FOOD -> 3
        else -> 4
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        return earthKm * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }

    /** Suggests the nearest neighborhood or similar category when no results match. */
    fun emptySuggestion(
        allBusinesses: List<LocalBusiness>,
        refX: Float,
        refY: Float,
        rawQuery: String,
        filter: BusinessSearchFilter
    ): EmptySearchSuggestion {
        val parsed = parseQuery(rawQuery)
        val cat = filter.selectedCategory ?: parsed.matchedCategory
        val nearestBusiness = allBusinesses
            .filter { cat == null || it.category == cat }
            .minByOrNull { distanceKm(refX, refY, it.x, it.y) }
            ?: allBusinesses.minByOrNull { distanceKm(refX, refY, it.x, it.y) }

        val suggestedNeighborhood = nearestBusiness?.let { HamedanDemoData.neighborhoodById(it.neighborhoodId) }
        val suggestedCategory = when {
            cat != null -> allBusinesses.firstOrNull { it.category != cat }?.category
            else -> nearestBusiness?.category
        }

        val message = buildString {
            append("در شهر همدان کسب‌وکاری با این شرط‌ها پیدا نشد.")
            if (suggestedNeighborhood != null) {
                append(" نزدیک‌ترین محله پیشنهادی: «${suggestedNeighborhood.nameFa}».")
            }
            if (suggestedCategory != null) {
                append(" دسته مشابه پیشنهادی: «${suggestedCategory.titleFa}».")
            }
        }
        return EmptySearchSuggestion(message, suggestedNeighborhood, suggestedCategory)
    }

    /** Generates an honest synthetic reply from the business digital employee. */
    fun replyFromDigitalEmployee(business: LocalBusiness, userMessage: String): String {
        if (!business.isDemo) {
            return "برای «${business.nameFa}» هنوز کاتالوگ، موجودی یا قیمت تأییدشده‌ای در بایوس ثبت نشده است؛ " +
                "بنابراین قیمت یا موجودی حدس زده نمی‌شود و هیچ پیام، تماس یا سفارشی ارسال نمی‌شود."
        }
        val q = normalize(userMessage)
        if (q.isBlank()) {
            return "نمایشی — نام کالای درخواستی را بنویس یا بگو تا موجودی و قیمت تقریبی (غیرقطعی) نمایشی اعلام شود."
        }
        val matched = business.digitalCatalog.firstOrNull { item ->
            item.keywords.any { normalize(it) in q } || normalize(item.itemNameFa) in q
        }
        return if (matched != null) {
            val stockText = if (matched.available) "احتمالاً موجود است" else "در حال حاضر ناموجود است"
            "پاسخ کارمند دیجیتال (نمایشی): «${matched.itemNameFa}» $stockText. " +
                "وضعیت قیمت: ${matched.priceRangeFa} — توجه: این پاسخ نمایشی است و قیمت قطعی نیست. هیچ سفارش، پیام یا اتصالی به مغازه واقعی ارسال نمی‌شود."
        } else {
            "پاسخ کارمند دیجیتال (نمایشی): برای «$userMessage» در ${business.nameFa} اطلاعات قطعی ثبت نشده است. " +
                "این پاسخ کاملاً نمایشی است و قیمت قطعی نیست؛ هیچ پیام، تماس یا سفارشی به مغازه واقعی ارسال نمی‌شود."
        }
    }

    /** Deterministic pseudo-QR matrix strictly for demo visual display (zero real coupon). */
    fun demoQrMatrix(seed: String, size: Int = 15): List<List<Boolean>> {
        var hash = seed.hashCode().toLong() and 0xFFFFFFFFL
        return List(size) { r ->
            List(size) { c ->
                val inTopLeft = r < 4 && c < 4
                val inTopRight = r < 4 && c >= size - 4
                val inBottomLeft = r >= size - 4 && c < 4
                if (inTopLeft || inTopRight || inBottomLeft) {
                    val lr = if (r >= size - 4) r - (size - 4) else r
                    val lc = if (c >= size - 4) c - (size - 4) else c
                    lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2 && (lr + lc) % 2 == 0)
                } else {
                    hash = (hash * 1103515245L + 12345L + (r * 31 + c)) and 0xFFFFFFFFL
                    ((hash shr 16) and 1L) == 1L
                }
            }
        }
    }

    fun encodeList(items: List<String>): String =
        items.map { it.trim().replace("|", " ").replace("\n", " ") }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString("|")

    fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

/** تصویر عمومی صنف؛ عکس خود کسب‌وکار وانمود نمی‌شود. */
fun BusinessCategory.genericImageLabelFa(): String = when (this) {
    BusinessCategory.FOOD -> "تصویر عمومی خوراک و رستوران"
    BusinessCategory.CLOTHING -> "تصویر عمومی پوشاک"
    BusinessCategory.BEAUTY -> "تصویر عمومی آرایشی و بهداشتی"
    BusinessCategory.REPAIRS -> "تصویر عمومی تعمیرات"
    BusinessCategory.HOME_SERVICES -> "تصویر عمومی خدمات خانه"
    BusinessCategory.HEALTH -> "تصویر عمومی سلامت"
    BusinessCategory.EDUCATION -> "تصویر عمومی آموزش"
    BusinessCategory.OTHER -> "تصویر عمومی کسب‌وکار"
}

/**
 * کلید تصویرسازی عمومی صنف طبق قفل تصویری دات.
 * فقط از دسته و واژه‌های صریح نام/برچسب موجود استفاده می‌شود؛
 * نوع کالا یا خدمت تازه از تصویر حدس زده نمی‌شود و در نبود شاهد،
 * تصویر عمومی همان دسته یا ویترین خنثی برمی‌گردد.
 */
fun LocalBusiness.cityArtKey(): String {
    val text = "$nameFa ${imageLabelFa.orEmpty()}"
    fun has(vararg words: String) = words.any { text.contains(it) }
    return when (category) {
        BusinessCategory.FOOD -> when {
            has("آش‌فروشی", "آش فروشی") -> "city_soup"
            has("فست‌فود", "فست فود", "ساندویچ", "پیتزا", "برگر") -> "city_fastfood"
            has("رستوران سنتی", "غذای سنتی", "دیزی") -> "city_traditional"
            else -> "city_food"
        }
        BusinessCategory.CLOTHING -> when {
            has("پوشاک کودک", "بچه‌گانه", "بچگانه", "سیسمونی") -> "city_children"
            has("پوشاک زنانه", "مانتو", "زنانه") -> "city_women"
            has("پوشاک مردانه", "مردانه", "پیراهن مردانه") -> "city_men"
            has("کفش") -> "city_shoes"
            else -> "city_clothes"
        }
        BusinessCategory.BEAUTY -> "city_beauty"
        BusinessCategory.REPAIRS -> "city_repair"
        BusinessCategory.HOME_SERVICES -> "city_home_services"
        BusinessCategory.HEALTH -> when {
            has("آزمایشگاه") -> "city_lab"
            has("درمانگاه", "کلینیک") -> "city_clinic"
            else -> "city_medical"
        }
        BusinessCategory.EDUCATION -> "city_education"
        BusinessCategory.OTHER -> if (has("فرش", "تابلوفرش", "گلیم")) "city_carpet" else "city_storefront"
    }
}

/** ترکیب داده نمای اصلی و آزمایشگاه؛ محدوده فقط شهر همدان است. */
object NeighborhoodDataOps {
    fun mainBusinesses(
        adminEntries: List<AdminBusinessEntry>,
        osmBusinesses: List<LocalBusiness>
    ): List<LocalBusiness> =
        HamedanSourcedBusinesses.businesses +
            adminEntries.filter { it.approved && !it.isTestSample }
                .mapNotNull { AdminBusinessOps.toLocalBusiness(it) } +
            osmBusinesses

    fun labBusinesses(adminEntries: List<AdminBusinessEntry>): List<LocalBusiness> =
        HamedanDemoData.businesses +
            adminEntries.filter { it.approved && it.isTestSample }
                .mapNotNull { AdminBusinessOps.toLocalBusiness(it) }
}

/** Isolated on-device store for personal search history, favorites, and reminders. */
object LocalBusinessSearchStore {
    private const val PREFS = "baios-local-business-search-life"
    private const val KEY_FAVORITES = "favorite-ids"
    private const val KEY_REMINDERS = "reminder-ids"
    private const val KEY_RECENT = "recent-searches"
    private const val MAX_RECENT = 8

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        LocalBusinessSearchOps.decodeList(prefs(context).getString(KEY_FAVORITES, null)).toSet()

    fun toggleFavorite(context: Context, id: String): Set<String> {
        val current = favoriteIds(context)
        val next = if (id in current) current - id else current + id
        prefs(context).edit().putString(KEY_FAVORITES, LocalBusinessSearchOps.encodeList(next.toList())).apply()
        return next
    }

    fun reminderIds(context: Context): Set<String> =
        LocalBusinessSearchOps.decodeList(prefs(context).getString(KEY_REMINDERS, null)).toSet()

    fun toggleReminder(context: Context, id: String): Set<String> {
        val current = reminderIds(context)
        val next = if (id in current) current - id else current + id
        prefs(context).edit().putString(KEY_REMINDERS, LocalBusinessSearchOps.encodeList(next.toList())).apply()
        return next
    }

    fun recentSearches(context: Context): List<String> =
        LocalBusinessSearchOps.decodeList(prefs(context).getString(KEY_RECENT, null)).take(MAX_RECENT)

    fun addRecentSearch(context: Context, query: String): List<String> {
        val clean = query.trim().take(60)
        if (clean.isEmpty()) return recentSearches(context)
        val next = (listOf(clean) + recentSearches(context).filterNot { it == clean }).take(MAX_RECENT)
        prefs(context).edit().putString(KEY_RECENT, LocalBusinessSearchOps.encodeList(next)).apply()
        return next
    }
}

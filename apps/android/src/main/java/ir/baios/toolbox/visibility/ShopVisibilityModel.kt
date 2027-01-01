package ir.baios.toolbox.visibility

const val VISIBILITY_DEMO_LABEL = "نمایشی"
const val SMALL_COUNT_THRESHOLD = 5

data class VisibleMetric(
    val id: String,
    val title: String,
    val rawCount: Int,
    val note: String,
    val isDemo: Boolean = true
) {
    val displayCount: String
        get() = ShopVisibilityOps.formatAggregateCount(rawCount)
}

data class HiddenItem(
    val id: String,
    val title: String,
    val explanation: String,
    val isDemo: Boolean = true
)

data class ConsentGateSample(
    val customerLabel: String = "مشتری نمونه (بدون نام واقعی)",
    val userConsented: Boolean = false,
    val isDemo: Boolean = true
) {
    val reachedShop: Boolean get() = userConsented
    val statusText: String
        get() = if (userConsented) {
            "نتیجه نمایشی: چون کاربر خودش رضایت داده، فقط یک تأیید کلی (بدون نام، مکان دقیق یا علاقه‌های خام) به مغازه نمایش داده می‌شود."
        } else {
            "نتیجه نمایشی: کاربر هنوز رضایت نداده است، پس مغازه هیچ چیزی از این مشتری نمی‌بیند."
        }
}

/**
 * Pure local logic and synthetic demo data for "مغازه چه می‌بیند و چه نمی‌بیند؟".
 * Small counts (< 5) are masked so individuals cannot be singled out.
 * Zero network calls, zero personal data, zero data sent to any shop.
 */
object ShopVisibilityOps {
    fun formatAggregateCount(count: Int): String = when {
        count <= 0 -> "— ($VISIBILITY_DEMO_LABEL)"
        count < SMALL_COUNT_THRESHOLD -> "کمتر از ۵ نفر ($VISIBILITY_DEMO_LABEL)"
        else -> "حدود $count نفر ($VISIBILITY_DEMO_LABEL)"
    }

    val visibleToShop: List<VisibleMetric> = listOf(
        VisibleMetric(
            id = "vis-satisfied",
            title = "شمار کلی مشتری‌های راضیِ محله",
            rawCount = 24,
            note = "فقط جمع کلی بدون نام و بدون جزئیات شخصی."
        ),
        VisibleMetric(
            id = "vis-offers",
            title = "شمار کلی پذیرش پیشنهاد نمایشی",
            rawCount = 12,
            note = "عدد تجمیعی فقط برای سنجش مفید بودن پیشنهاد."
        ),
        VisibleMetric(
            id = "vis-small",
            title = "گروه کوچک در محدوده خلوت",
            rawCount = 3,
            note = "عددهای خیلی کوچک دقیق نشان داده نمی‌شوند."
        )
    )

    val hiddenFromShop: List<HiddenItem> = listOf(
        HiddenItem(
            id = "hid-interests",
            title = "علاقه‌های شخصی",
            explanation = "فهرست علاقه‌ها فقط روی گوشی می‌ماند."
        ),
        HiddenItem(
            id = "hid-messages",
            title = "پیام‌های خصوصی",
            explanation = "محتوای پیام‌ها و یادداشت‌ها دیده نمی‌شود."
        ),
        HiddenItem(
            id = "hid-location",
            title = "مکان دقیق",
            explanation = "موقعیت لحظه‌ای یا نشانی دقیق کاربر فرستاده نمی‌شود."
        ),
        HiddenItem(
            id = "hid-tasks",
            title = "کارهای روزانه کاربر",
            explanation = "کارها، یادآوری‌ها و برنامه روزانه کاملاً محلی‌اند."
        )
    )

    fun toggleConsent(sample: ConsentGateSample): ConsentGateSample =
        sample.copy(userConsented = !sample.userConsented)
}

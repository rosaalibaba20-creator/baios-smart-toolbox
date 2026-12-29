package ir.baios.toolbox.about

import ir.baios.toolbox.AppVersion

/** One honest boundary item displayed on the local «درباره برنامه و نسخه» screen. */
data class AboutBoundary(
    val titleFa: String,
    val detailFa: String,
    val badgeFa: String
)

/** Structured, testable content for the About & Version screen. */
data class AboutAppInfo(
    val appNameFa: String,
    val versionLabelFa: String,
    val summaryFa: String,
    val boundaries: List<AboutBoundary>,
    val footerFa: String
)

/**
 * Pure builder for «درباره برنامه و نسخه».
 * Reuses [AppVersion.format] so the displayed version always matches the installed build.
 */
object AboutAppCatalog {
    const val DEFAULT_APP_NAME_FA = "جعبه‌ابزار بایوس"

    fun build(
        appName: String? = DEFAULT_APP_NAME_FA,
        versionName: String?
    ): AboutAppInfo {
        val safeName = appName?.trim().orEmpty().ifEmpty { DEFAULT_APP_NAME_FA }
        return AboutAppInfo(
            appNameFa = safeName,
            versionLabelFa = AppVersion.format(versionName),
            summaryFa = "دستیار هوشمند زندگی و محله با ابزارهای روزمره، تقویم و یادآوری شمسی، دستیار صوتی نوا و فضای جداگانه شخصی و کسب‌وکار؛ همگی روی همین گوشی.",
            boundaries = listOf(
                AboutBoundary(
                    titleFa = "داده‌های محلی روی گوشی",
                    detailFa = "یادداشت‌ها، حافظه دوم، یادآوری‌ها، تنظیمات، پروفایل، پشتیبان‌گیری و آموزش شروع کار فقط روی همین گوشی ذخیره می‌شوند و داده شخصی و کسب‌وکار کاملاً جدا هستند.",
                    badgeFa = "محلی"
                ),
                AboutBoundary(
                    titleFa = "بخش‌های نمایشی",
                    detailFa = "بخش‌هایی مانند محله من، خرید گروهی، امتیاز و نظر مغازه، منوی سه‌بعدی کافه، باشگاه مشتریان، کیف پول و خانه هوشمند نمایشی و محلی هستند و اتصال واقعی به بیرون ندارند.",
                    badgeFa = "نمایشی"
                ),
                AboutBoundary(
                    titleFa = "مرزهای ایمنی و ارتباط",
                    detailFa = "هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور به‌صورت خودکار انجام نمی‌شود؛ کارهای حساس پیش از باز شدن نیازمند تأیید لمسی هستند.",
                    badgeFa = "بدون ارسال"
                ),
                AboutBoundary(
                    titleFa = "بخش‌های به‌زودی",
                    detailFa = "قابلیت‌هایی که به دسترسی امن یا زیرساخت تأییدشده نیاز دارند (مانند ورود واقعی یا آخرین تماس‌گیرنده) صادقانه «به‌زودی» نشان داده می‌شوند و داده ساختگی نمایش نمی‌دهند.",
                    badgeFa = "به‌زودی"
                )
            ),
            footerFa = "هیچ قابلیتی از برنامه حذف نشده است و آیکون‌ها، رنگ‌ها و قالب فعلی حفظ شده‌اند."
        )
    }
}

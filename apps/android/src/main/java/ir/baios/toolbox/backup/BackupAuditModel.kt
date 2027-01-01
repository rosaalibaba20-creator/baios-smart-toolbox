package ir.baios.toolbox.backup

import ir.baios.toolbox.rooms.AppRoom

/** وضعیت پوشش هر بخش در پشتیبان‌گیری محلی فعلی. */
enum class BackupCoverageStatus(val titleFa: String) {
    IN_BACKUP("در پشتیبان هست"),
    NOT_IN_BACKUP("در پشتیبان نیست"),
    NO_DATA("داده‌ای ندارد")
}

data class BackupAuditEntry(
    val id: String,
    val titleFa: String,
    val status: BackupCoverageStatus,
    val routeFa: String,
    val reasonFa: String
)

/**
 * ممیزی صادقانه پوشش پشتیبان‌گیری محلی.
 *
 * بخش‌های «در پشتیبان هست» مستقیم از فهرست مجاز واقعی
 * [LocalBackupOps.allowedStoresFor] خوانده می‌شوند تا با کد پشتیبان
 * ناهماهنگ نشوند. بقیه بخش‌های دارای ذخیره جدا، صریح «در پشتیبان نیست»
 * گزارش می‌شوند. این ممیزی هیچ داده‌ای را جابه‌جا، حذف یا ارسال نمی‌کند.
 */
object BackupAuditModel {

    private fun notCovered(id: String, titleFa: String, routeFa: String) = BackupAuditEntry(
        id, titleFa, BackupCoverageStatus.NOT_IN_BACKUP, routeFa,
        "ذخیره محلی جدا دارد و در فهرست مجاز پشتیبان فعلی نیست؛ با حذف برنامه از بین می‌رود."
    )

    private fun noData(id: String, titleFa: String, routeFa: String, reasonFa: String) =
        BackupAuditEntry(id, titleFa, BackupCoverageStatus.NO_DATA, routeFa, reasonFa)

    /** بخش‌های دارای داده محلی که هنوز در پشتیبان نیستند. */
    val notCoveredEntries: List<BackupAuditEntry> = listOf(
        notCovered("second-memory", "حافظه دوم انسان", "قابلیت‌های آتی ← حافظه دوم انسان"),
        notCovered("garden", "باغ روابط انسانی", "قابلیت‌های آتی ← باغ روابط انسانی"),
        notCovered("tree", "درخت زندگی", "قابلیت‌های آتی ← درخت زندگی"),
        notCovered("inbox", "صندوق ورودی زندگی", "قابلیت‌های آتی ← صندوق ورودی زندگی"),
        notCovered("plan-day", "امروزم را بچین", "خانه و قابلیت‌های آتی ← امروزم را بچین"),
        notCovered("finance", "صندوق مالی و طلب و بدهی", "قابلیت‌های آتی ← صندوق مالی"),
        notCovered("deadline", "نگهبان مهلت و سررسیدها", "قابلیت‌های آتی ← نگهبان مهلت"),
        notCovered("subscriptions", "مدیر اشتراک‌ها", "قابلیت‌های آتی ← مدیر اشتراک‌ها"),
        notCovered("repeat-radar", "رادار خرید تکراری", "قابلیت‌های آتی ← رادار خرید تکراری"),
        notCovered("wallet", "کیف پول و عضویت", "قابلیت‌های آتی ← کیف پول و عضویت"),
        notCovered("club", "باشگاه مشتریان", "قابلیت‌های آتی ← باشگاه مشتریان"),
        notCovered("storefront", "ویترین‌ساز هوشمند", "اتاق کسب‌وکار و قابلیت‌های آتی ← ویترین‌ساز هوشمند"),
        notCovered("sales-lab", "آزمایشگاه فروش هفت‌روزه", "اتاق کسب‌وکار و قابلیت‌های آتی ← آزمایشگاه فروش"),
        notCovered("campaign-network", "همکاری تبلیغاتی فروشگاه‌های محلی", "اتاق کسب‌وکار و قابلیت‌های آتی ← همکاری تبلیغاتی"),
        notCovered("reward-architect", "طراح هوشمند پاداش", "اتاق کسب‌وکار و قابلیت‌های آتی ← طراح هوشمند پاداش"),
        notCovered("shop-mode", "حالت مغازه و گزارش پایان روز", "اتاق کسب‌وکار و قابلیت‌های آتی ← حالت مغازه"),
        notCovered("deposit", "رسید واریز با تأیید مالک", "اتاق کسب‌وکار و قابلیت‌های آتی ← رسید واریز"),
        notCovered("returning", "پیگیری مشتری برگشتی", "اتاق کسب‌وکار و قابلیت‌های آتی ← پیگیری مشتری برگشتی"),
        notCovered("business-search-admin", "ثبت و بررسی ادمین کسب‌وکار", "قابلیت‌های آتی ← جست‌وجوی کسب‌وکار محلی ← ثبت کسب‌وکار توسط ادمین"),
        notCovered("favorites-shortcuts", "علاقه‌مندی‌ها و میانبرهای خانه", "خانه و قابلیت‌های آتی ← علاقه‌مندی‌ها"),
        notCovered("modules-trust", "انتخاب ماژول‌ها و دفتر اعتماد", "قابلیت‌های آتی ← ماژول‌ها و دفتر اعتماد"),
        notCovered("topics", "موضوع‌ها و پیام‌های مدیر", "قابلیت‌های آتی ← موضوع‌ها و پیام‌های مدیر"),
        notCovered("accessibility-simple", "دسترسی‌پذیری و حالت ساده", "تنظیمات و قابلیت‌های آتی ← دسترسی‌پذیری و حالت ساده"),
        notCovered("feedback", "بازخورد و گزارش اشکال", "تنظیمات و قابلیت‌های آتی ← بازخورد و گزارش اشکال"),
        notCovered("phone-test", "چک‌لیست تست گوشی", "قابلیت‌های آتی ← چک‌لیست تست گوشی"),
        notCovered("room-calendar-annual", "تقویم اتاق و یادآور سالانه", "صفحه برنامه و تقویم شمسی"),
        notCovered("room-state", "وضعیت اتاق و فعال‌سازی کسب‌وکار", "کلید زندگی هوشمند و کسب‌وکار هوشمند در خانه"),
        notCovered("neighborhood-local", "بخش‌های محله من با ثبت محلی", "قابلیت‌های آتی ← محله من")
    )

    /** بخش‌های نمایشی یا محاسباتی که داده کاربر نگه نمی‌دارند. */
    val noDataEntries: List<BackupAuditEntry> = listOf(
        noData(
            "cafe-menu", "منوی سه‌بعدی کافه", "محله من و قابلیت‌های آتی ← منوی سه‌بعدی کافه",
            "نمایشی است و سفارش یا داده کاربر ذخیره نمی‌کند."
        ),
        noData(
            "today-offer", "پیشنهاد امروز محله", "خانه",
            "پیشنهاد نمایشی محلی است و سابقه خرید یا داده شخصی نگه نمی‌دارد."
        ),
        noData(
            "digital-employees-lab", "کارمندان دیجیتال من", "اتاق کسب‌وکار و قابلیت‌های آتی ← کارمندان دیجیتال من",
            "حالت آزمایشگاهی با داده ساختگی است؛ مأموریت و نتیجه واقعی کاربر در پشتیبان نیست."
        ),
        noData(
            "tinyasr-model", "مدل تشخیص صدای TinyASR", "تنظیمات ← مدل تبدیل صدا به متن",
            "فایل مدل جداگانه وارد گوشی می‌شود و داخل پشتیبان برنامه نیست؛ در صورت حذف باید دوباره وارد شود."
        )
    )

    /** فهرست کامل ممیزی برای یک اتاق؛ پوشش واقعی از کد پشتیبان خوانده می‌شود. */
    fun entries(room: AppRoom): List<BackupAuditEntry> {
        val covered = LocalBackupOps.allowedStoresFor(room).map { (storeName, titleFa) ->
            BackupAuditEntry(
                id = "covered-$storeName",
                titleFa = titleFa,
                status = BackupCoverageStatus.IN_BACKUP,
                routeFa = "قابلیت‌های آتی ← پشتیبان‌گیری و بازیابی",
                reasonFa = "ذخیره مجاز همین اتاق است؛ فقط مقدارهای متنی آن در پشتیبان می‌آید و اتاق دیگر دست نمی‌خورد."
            )
        }
        return covered + notCoveredEntries + noDataEntries
    }

    fun countByStatus(room: AppRoom, status: BackupCoverageStatus): Int =
        entries(room).count { it.status == status }

    /** متن گزارش آماده کپی؛ هیچ ارسالی خودکار انجام نمی‌شود. */
    fun report(room: AppRoom): String = buildString {
        appendLine("ممیزی پوشش پشتیبان‌گیری محلی دستیار زندگی هوشمند")
        appendLine("اتاق: ${room.titleFa}")
        BackupCoverageStatus.entries.forEach { status ->
            appendLine("${status.titleFa}: ${LocalBackupOps.countFa(countByStatus(room, status))} بخش")
        }
        appendLine("بازیابی فعلی ادغام غیرحذفی است: مقدارهای پشتیبان روی داده فعلی می‌نشیند و داده‌ای که در پشتیبان نیست حذف نمی‌شود؛ جایگزینی کامل انجام نمی‌شود.")
        append("این گزارش فقط روی همین گوشی ساخته شده و خودکار ارسال نشده است.")
    }
}

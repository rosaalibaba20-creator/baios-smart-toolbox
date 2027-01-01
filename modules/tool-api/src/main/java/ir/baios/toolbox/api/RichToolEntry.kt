package ir.baios.toolbox.api

/** Optional metadata; original ToolEntry contract remains unchanged for existing hosts. */
enum class ToolGroup(val label: String) {
    TEXT("متن"), LIST("فهرست"), MATH("محاسبات"), LIFE("روزمره و مالی"),
    TIME("زمان و تاریخ"), DIGITAL("دیجیتال"), DESIGN("رنگ و طراحی"), DATA("جدول و داده"),
    CONVERT("تبدیل واحد"), IMAGE("عکس و تصویر"), PDF("سند و PDF"),
    PRODUCTIVITY("بهره‌وری"), DEVICE("ابزار گوشی"), AUDIO("صدا و ویدیو")
}

interface RichToolEntry : ToolEntry {
    val category: ToolGroup
    val source: String
    val keywords: List<String> get() = listOf(category.label)
    val instructionsFa: String get() = "از کنترل‌های فارسی این صفحه برای اجرای ابزار استفاده کنید؛ پردازش محلی است."
}

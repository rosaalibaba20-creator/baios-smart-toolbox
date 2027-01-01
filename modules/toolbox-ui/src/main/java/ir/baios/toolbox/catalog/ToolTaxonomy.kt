package ir.baios.toolbox.catalog

import ir.baios.toolbox.suite.SuiteCategory

/** Nine final user-facing groups consolidating the original 14 technical categories. */
enum class FinalToolGroup(
    val label: String,
    val description: String,
    val categories: Set<SuiteCategory>
) {
    TEXT_AND_LIST(
        label = "متن و فهرست",
        description = "ویرایش، پاک‌سازی، استخراج و مرتب‌سازی متن و فهرست",
        categories = setOf(SuiteCategory.TEXT, SuiteCategory.LIST)
    ),
    MATH_AND_CONVERT(
        label = "محاسبات و تبدیل",
        description = "محاسبات عددی، هندسه و مبدل‌های واحد",
        categories = setOf(SuiteCategory.MATH, SuiteCategory.CONVERT)
    ),
    LIFE_AND_FINANCE(
        label = "روزمره و مالی",
        description = "تخفیف، دُنگی، بودجه، سفر و برآوردهای خانه",
        categories = setOf(SuiteCategory.LIFE)
    ),
    TIME_AND_PRODUCTIVITY(
        label = "زمان و بهره‌وری",
        description = "تاریخ، تقویم، زمان‌سنج، تمرکز و فهرست کارها",
        categories = setOf(SuiteCategory.TIME, SuiteCategory.PRODUCTIVITY)
    ),
    DATA_AND_DIGITAL(
        label = "داده و دیجیتال",
        description = "جدول‌های CSV/TSV، JSON، XML، کدگذاری و امنیت",
        categories = setOf(SuiteCategory.DATA, SuiteCategory.DIGITAL)
    ),
    IMAGE_AND_DESIGN(
        label = "تصویر و طراحی",
        description = "ویرایش و تبدیل عکس، رنگ و طراحی",
        categories = setOf(SuiteCategory.IMAGE, SuiteCategory.DESIGN)
    ),
    PDF_DOCUMENTS(
        label = "سند و PDF",
        description = "نمایش، ترکیب، تفکیک و ویرایش تصویری PDF",
        categories = setOf(SuiteCategory.PDF)
    ),
    AUDIO_VIDEO(
        label = "صدا و ویدیو",
        description = "پردازش فایل‌های صوتی WAV و ویدیو",
        categories = setOf(SuiteCategory.AUDIO)
    ),
    DEVICE_TOOLS(
        label = "ابزار گوشی",
        description = "باتری، حسگرها، نمایشگر و اطلاعات دستگاه",
        categories = setOf(SuiteCategory.DEVICE)
    )
}

/** A shared workbench that groups functionally overlapping tools without deleting any tool ID. */
data class ToolWorkbench(
    val id: String,
    val title: String,
    val description: String,
    val group: FinalToolGroup,
    val toolIds: List<String>,
    val representativeToolId: String = toolIds.first()
)

val sharedWorkbenches: List<ToolWorkbench> = listOf(
    ToolWorkbench(
        id = "wb.unit-converters",
        title = "میز کار مبدل‌های واحد",
        description = "همه مبدل‌های طول، دما، جرم، حجم، مساحت، سرعت، فشار، انرژی، زمان، زاویه و داده",
        group = FinalToolGroup.MATH_AND_CONVERT,
        toolIds = listOf(
            "baios.length-converter",
            "baios.convert-temperature",
            "baios.convert-mass",
            "baios.convert-volume",
            "baios.convert-area",
            "baios.convert-speed",
            "baios.convert-pressure",
            "baios.convert-energy",
            "baios.convert-time",
            "baios.convert-angle",
            "baios.convert-data-size",
            "baios.convert-data-rate"
        )
    ),
    ToolWorkbench(
        id = "wb.image-studio",
        title = "میز کار عکس و تصویر",
        description = "ویرایش، برش، تغییر اندازه، تبدیل فرمت، فشرده‌سازی و ابزارهای تصویر",
        group = FinalToolGroup.IMAGE_AND_DESIGN,
        toolIds = listOf(
            "baios.image-resize",
            "baios.image-crop",
            "baios.image-rotate",
            "baios.image-compress",
            "baios.image-format",
            "baios.image-watermark",
            "baios.image-opacity",
            "baios.image-gray",
            "baios.image-border",
            "baios.image-cover",
            "baios.image-info",
            "baios.image-strip-meta",
            "baios.image-color-pick",
            "baios.image-scan-qr",
            "baios.image-split",
            "baios.image-collage",
            "baios.image-compare",
            "baios.image-color-key",
            "baios.image-brightness",
            "baios.image-perspective"
        )
    ),
    ToolWorkbench(
        id = "wb.color-studio",
        title = "میز کار رنگ و طراحی",
        description = "تبدیل فرمت رنگ، کنتراست، طیف رنگ و نام نزدیک‌ترین رنگ",
        group = FinalToolGroup.IMAGE_AND_DESIGN,
        toolIds = listOf(
            "baios.color-format",
            "baios.color-contrast",
            "baios.color-palette",
            "baios.color-nearest"
        )
    ),
    ToolWorkbench(
        id = "wb.pdf-studio",
        title = "میز کار سند و PDF",
        description = "نمایش، ترکیب، تفکیک، چرخش، واترمارک، شماره‌گذاری و ساخت PDF",
        group = FinalToolGroup.PDF_DOCUMENTS,
        toolIds = listOf(
            "baios.pdf-reader",
            "baios.pdf-page-image",
            "baios.pdf-raster-range",
            "baios.pdf-images",
            "baios.pdf-merge-raster",
            "baios.pdf-split-zip",
            "baios.pdf-reorder-raster",
            "baios.pdf-rotate-raster",
            "baios.pdf-lower-resolution",
            "baios.pdf-contact-sheet",
            "baios.pdf-info",
            "baios.pdf-number-pages",
            "baios.pdf-watermark-raster",
            "baios.pdf-white-margin",
            "baios.pdf-text-document"
        )
    ),
    ToolWorkbench(
        id = "wb.csv-table",
        title = "میز کار جدول و CSV",
        description = "تبدیل، ادغام، تفکیک، فیلتر و بررسی جدول‌های CSV، TSV و Markdown",
        group = FinalToolGroup.DATA_AND_DIGITAL,
        toolIds = listOf(
            "baios.data-transpose",
            "baios.data-csv-tsv",
            "baios.data-tsv-csv",
            "baios.data-csv-json",
            "baios.data-json-csv",
            "baios.data-csv-check",
            "baios.data-csv-merge",
            "baios.data-csv-chunks",
            "baios.data-csv-move-column",
            "baios.data-csv-add-column",
            "baios.data-csv-delimiter",
            "baios.data-csv-filter",
            "baios.data-markdown-table"
        )
    ),
    ToolWorkbench(
        id = "wb.json-xml",
        title = "میز کار JSON و XML",
        description = "قالب‌بندی، مرتب‌سازی، مقایسه و بررسی ساختار JSON و XML",
        group = FinalToolGroup.DATA_AND_DIGITAL,
        toolIds = listOf(
            "baios.digital-json",
            "baios.data-json-sort",
            "baios.data-json-compare",
            "baios.data-xml-format",
            "baios.data-xml-check"
        )
    ),
    ToolWorkbench(
        id = "wb.wav-studio",
        title = "میز کار صدای WAV",
        description = "برش، اتصال، سرعت، بلندی، تکرار، موج صدا و تبدیل‌های WAV PCM",
        group = FinalToolGroup.AUDIO_VIDEO,
        toolIds = listOf(
            "baios.audio-wav-trim",
            "baios.audio-wav-join",
            "baios.audio-wav-speed",
            "baios.audio-wav-pcm8",
            "baios.audio-wav-gain",
            "baios.audio-wav-loop",
            "baios.audio-wav-waveform",
            "baios.audio-wav-resample",
            "baios.audio-wav-mono",
            "baios.audio-wav-fade"
        )
    ),
    ToolWorkbench(
        id = "wb.video-studio",
        title = "میز کار ویدیو و صدا",
        description = "برش، فریم، استوری‌بورد، چرخش، سرعت، استخراج و جایگزینی صدای ویدیو",
        group = FinalToolGroup.AUDIO_VIDEO,
        toolIds = listOf(
            "baios.audio-extract",
            "baios.audio-info",
            "baios.video-trim",
            "baios.video-storyboard",
            "baios.video-frame",
            "baios.video-rotate",
            "baios.video-info",
            "baios.video-speed",
            "baios.video-replace-audio",
            "baios.video-mute"
        )
    ),
    ToolWorkbench(
        id = "wb.text-workbench",
        title = "میز کار ویرایش و پاک‌سازی متن",
        description = "حذف تکرار، نرمال‌سازی فارسی، فاصله‌ها، جایگزینی، اتصال، تفکیک و تغییر متن",
        group = FinalToolGroup.TEXT_AND_LIST,
        toolIds = listOf(
            "baios.text-dedupe",
            "baios.text-case",
            "baios.text-normalize-fa",
            "baios.text-whitespace",
            "baios.text-remove-empty",
            "baios.text-find-replace",
            "baios.text-reverse",
            "baios.text-repeat",
            "baios.text-truncate",
            "baios.text-join",
            "baios.text-split",
            "baios.text-slug"
        )
    ),
    ToolWorkbench(
        id = "wb.date-workbench",
        title = "میز کار تاریخ و تقویم",
        description = "فاصله تاریخ، تقویم شمسی و میلادی، سن، روزهای کاری، ساعت جهانی و یونیکس",
        group = FinalToolGroup.TIME_AND_PRODUCTIVITY,
        toolIds = listOf(
            "baios.date-difference",
            "baios.date-add",
            "baios.date-weekday",
            "baios.date-age",
            "baios.date-leap",
            "baios.date-business-days",
            "baios.date-epoch",
            "baios.date-zone",
            "baios.date-expiry-status",
            "baios.date-persian"
        )
    ),
    ToolWorkbench(
        id = "wb.timer-focus",
        title = "میز کار زمان‌سنج و تمرکز",
        description = "کرنومتر، شمارش معکوس، پومودورو و زمان‌سنج چندمرحله‌ای",
        group = FinalToolGroup.TIME_AND_PRODUCTIVITY,
        toolIds = listOf(
            "baios.stopwatch",
            "baios.focus-timer",
            "baios.focus-pomodoro",
            "baios.timer-stages"
        )
    ),
    ToolWorkbench(
        id = "wb.todo-lists",
        title = "میز کار یادداشت و فهرست کارها",
        description = "یادداشت سریع، کارها، خرید، وسایل سفر و برنامه روزانه",
        group = FinalToolGroup.TIME_AND_PRODUCTIVITY,
        toolIds = listOf(
            "baios.note-quick",
            "baios.todo-checklist",
            "baios.todo-shopping",
            "baios.todo-packing",
            "baios.todo-dayplan"
        )
    )
)

private val categoryToFinalGroup: Map<SuiteCategory, FinalToolGroup> = buildMap {
    FinalToolGroup.entries.forEach { group ->
        group.categories.forEach { category -> put(category, group) }
    }
}

private val toolToWorkbench: Map<String, ToolWorkbench> = buildMap {
    sharedWorkbenches.forEach { wb ->
        wb.toolIds.forEach { toolId -> put(toolId, wb) }
    }
}

fun finalGroupOf(category: SuiteCategory): FinalToolGroup = categoryToFinalGroup.getValue(category)

fun workbenchesInGroup(group: FinalToolGroup): List<ToolWorkbench> =
    sharedWorkbenches.filter { it.group == group }

fun workbenchForTool(toolId: String): ToolWorkbench? = toolToWorkbench[toolId]

fun workbenchById(workbenchId: String): ToolWorkbench? =
    sharedWorkbenches.firstOrNull { it.id == workbenchId }

/**
 * Resolves a direct link ID (either a tool ID or a workbench ID) to the concrete tool ID to open.
 * Returns null if the ID is unknown.
 */
fun resolveDirectLink(targetId: String?, knownToolIds: Set<String>): String? {
    if (targetId.isNullOrBlank()) return null
    if (targetId in knownToolIds) return targetId
    val wb = workbenchById(targetId) ?: return null
    return wb.representativeToolId.takeIf { it in knownToolIds }
}

/**
 * Represents an item shown in the catalog grid when browsing groups without an active search query.
 * When searching, or viewing Favorites/Recent, individual tool tiles are always shown directly.
 */
sealed interface CatalogItem {
    val key: String

    data class WorkbenchItem(val workbench: ToolWorkbench) : CatalogItem {
        override val key: String = workbench.id
    }

    data class SingleToolItem(val toolId: String) : CatalogItem {
        override val key: String = toolId
    }
}

/** Builds grouped catalog items: overlapping tools collapse into their shared workbench card. */
fun buildGroupedCatalogItems(
    orderedToolIds: List<String>,
    selectedGroup: FinalToolGroup?
): List<CatalogItem> {
    val allowedToolIds = orderedToolIds.toSet()
    val emittedWorkbenches = mutableSetOf<String>()
    val result = mutableListOf<CatalogItem>()
    for (toolId in orderedToolIds) {
        val wb = workbenchForTool(toolId)
        if (wb != null && (selectedGroup == null || wb.group == selectedGroup)) {
            if (emittedWorkbenches.add(wb.id) && wb.toolIds.any { it in allowedToolIds }) {
                result += CatalogItem.WorkbenchItem(wb)
            }
        } else {
            result += CatalogItem.SingleToolItem(toolId)
        }
    }
    return result
}

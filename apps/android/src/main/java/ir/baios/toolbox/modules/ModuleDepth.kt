package ir.baios.toolbox.modules

import ir.baios.toolbox.rooms.AppRoom

enum class ModuleDepthStatus(val labelFa: String) {
    BUILT("موجود"),
    PARTIAL("بخشی موجود"),
    SOON("به‌زودی")
}

enum class ModuleDepthRoute {
    PLAN_DAY,
    MY_WEEK,
    NEEDS,
    OPEN_SLOTS,
    VOICE,
    MODULES,
    REMINDERS
}

data class ModuleDepthEntry(
    val id: String,
    val titleFa: String,
    val status: ModuleDepthStatus,
    val route: ModuleDepthRoute?,
    val routeLabelFa: String,
    val honestNoteFa: String,
    val voiceAliases: List<String>,
    val supportsRoomScope: Boolean = false
)

/**
 * Honest real-depth mapping for the 8 core life modules audited on Baios page.
 * - Zero fake data, zero fake results, zero automatic messages/calls/payments/uploads.
 * - Keeps ModuleCatalog.modules (the 6 opt-in consent switches) strictly unchanged.
 * - Separates personal (LIFE) and business (BUSINESS) routing where supported.
 */
object ModuleDepthCatalog {
    val entries: List<ModuleDepthEntry> = listOf(
        ModuleDepthEntry(
            id = "habits",
            titleFa = "عادت‌سازی",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.PLAN_DAY,
            routeLabelFa = "امروزم را بچین",
            honestNoteFa = "حلقه روزانه با پاسخ لمسی و گزارش محلی پنج از هفت موجود است؛ نمودار زنجیره بلندمدت عادت‌ها هنوز ساخته نشده است.",
            voiceAliases = listOf("عادت سازی", "عادتسازی", "ماژول عادت")
        ),
        ModuleDepthEntry(
            id = "health-lifestyle",
            titleFa = "سلامت و سبک زندگی",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.MY_WEEK,
            routeLabelFa = "هفته من و تندرستی",
            honestNoteFa = "مرور محلی هفته و سبک زندگی موجود است؛ مربی خواب، مدیریت دارو و پرونده کامل سلامت هنوز ساخته نشده‌اند.",
            voiceAliases = listOf("سلامت و سبک زندگی", "سبک زندگی")
        ),
        ModuleDepthEntry(
            id = "smart-shopping",
            titleFa = "خرید هوشمند",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.NEEDS,
            routeLabelFa = "اعلام نیاز و فهرست خرید",
            honestNoteFa = "ثبت نیاز و فهرست خرید محلی روی گوشی موجود است؛ مقایسه خودکار قیمت بازار و اتصال به مغازه فعال نیست.",
            voiceAliases = listOf("خرید هوشمند")
        ),
        ModuleDepthEntry(
            id = "opportunity-radar",
            titleFa = "رادار فرصت‌ها",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.OPEN_SLOTS,
            routeLabelFa = "ظرفیت خالی و رادار",
            honestNoteFa = "صفحه پایه ظرفیت خالی و رادار موجود است؛ پایش خودکار قیمت یا فرصت و اعلان خودکار غیرفعال است.",
            voiceAliases = listOf("رادار فرصت ها", "رادار فرصتها", "رادار فرصت")
        ),
        ModuleDepthEntry(
            id = "personal-learning",
            titleFa = "آموزش شخصی",
            status = ModuleDepthStatus.SOON,
            route = null,
            routeLabelFa = "هنوز ساخته نشده (به‌زودی)",
            honestNoteFa = "آموزش شخصی با مرور فاصله‌دار و واژگان روزانه هنوز ساخته نشده است؛ هیچ درس یا پیشرفت ساختگی نمایش داده نمی‌شود.",
            voiceAliases = listOf("آموزش شخصی")
        ),
        ModuleDepthEntry(
            id = "persian-talk",
            titleFa = "مکالمه فارسی",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.VOICE,
            routeLabelFa = "دستیار صوتی امید",
            honestNoteFa = "تشخیص فرمان‌های فارسی پایه (سبز/زرد/قرمز) روی گوشی فعال است؛ گفت‌وگوی پیوسته چندمرحله‌ای کامل هنوز در حال تکمیل است.",
            voiceAliases = listOf("مکالمه فارسی", "گفتگوی فارسی")
        ),
        ModuleDepthEntry(
            id = "personalize",
            titleFa = "شخصی‌سازی",
            status = ModuleDepthStatus.BUILT,
            route = ModuleDepthRoute.MODULES,
            routeLabelFa = "انتخاب بخش‌ها (همین صفحه)",
            honestNoteFa = "انتخاب مستقل بخش‌ها بدون پیش‌فعال‌سازی، محله و علاقه‌مندی اختیاری روی گوشی و دفتر اعتماد کاملاً محلی فعال است.",
            voiceAliases = listOf("شخصی سازی", "شخصیسازی")
        ),
        ModuleDepthEntry(
            id = "notifications",
            titleFa = "اعلان‌ها",
            status = ModuleDepthStatus.PARTIAL,
            route = ModuleDepthRoute.REMINDERS,
            routeLabelFa = "یادآورهای هوشمند",
            honestNoteFa = "اعلان محلی یادآورهای ثبت‌شده توسط کاربر (با جداسازی شخصی و کسب‌وکار) فعال است؛ مرکز اعلان مستقل هنوز ساخته نشده است.",
            voiceAliases = listOf("اعلان ها", "اعلانها", "مرکز اعلان"),
            supportsRoomScope = true
        )
    )

    fun byId(id: String?): ModuleDepthEntry? =
        if (id == null) null else entries.firstOrNull { it.id == id }

    fun counts(): Triple<Int, Int, Int> = Triple(
        entries.count { it.status == ModuleDepthStatus.BUILT },
        entries.count { it.status == ModuleDepthStatus.PARTIAL },
        entries.count { it.status == ModuleDepthStatus.SOON }
    )

    fun matchVoice(normalizedText: String): ModuleDepthEntry? {
        if (normalizedText.isBlank()) return null
        val t = normalizedText.replace('\u200c', ' ')
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")
            .trim()
        return entries.firstOrNull { entry ->
            entry.voiceAliases.any { alias -> alias in t }
        }
    }

    fun roomScopeLabelFa(entry: ModuleDepthEntry, room: AppRoom): String =
        if (entry.supportsRoomScope) {
            "فضای فعال: ${room.titleFa}"
        } else {
            "فقط روی گوشی"
        }
}

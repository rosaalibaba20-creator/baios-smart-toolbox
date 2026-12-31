package ir.baios.toolbox.phonetest

import android.content.Context

enum class PhoneTestState(val titleFa: String) {
    OK("درست"), BROKEN("اشکال دارد"), UNTESTED("تست نشده")
}

data class PhoneTestItem(val id: String, val titleFa: String, val hintFa: String)

object PhoneTestChecklistModel {
    val items = listOf(
        PhoneTestItem("home", "خانه و دکمه خانه", "از لایه دوم و جعبه ابزار با دکمه خانه به خانه اصلی برگرد."),
        PhoneTestItem("orbit-tiles", "منظومه و کاشی‌ها", "شخصی ۱۰ حوزه و کسب‌وکار ۷ حوزه مشترک؛ نماد منظومه و آیکون‌ها کامل و بدون برش باشند."),
        PhoneTestItem("room-switch", "کلید شخصی و کسب‌وکار", "گزینه فعال سبز باشد، کسب‌وکار فعال بماند و «دیگر نمایش نده» دوباره پرسیده نشود."),
        PhoneTestItem("settings-gear", "چرخ‌دنده تنظیمات", "چرخ‌دنده بالای خانه مستقیم صفحه تنظیمات را باز کند."),
        PhoneTestItem("speech-model", "مدل صدا در تنظیمات", "گوگل و TinyASR فقط در تنظیمات انتخاب شوند و مدل آماده جایگزین شود."),
        PhoneTestItem("microphone", "میکروفون سبز و قرمز", "آماده ضبط سبز با امواج و غیرفعال قرمز؛ اندازه قبلی حفظ شده باشد."),
        PhoneTestItem("future", "قابلیت‌های آتی", "فیلتر شخصی و کسب‌وکار و جست‌وجو درست کار کنند."),
        PhoneTestItem("business-search", "جست‌وجوی کسب‌وکار", "«رستوران مهدیه» و «خیابان بوعلی» و دکمه مسیریابی بلد یا نشان را امتحان کن."),
        PhoneTestItem("storefront", "ویترین‌ساز", "پیش‌نویس محصول بدون تأیید فروشنده منتشر نشود."),
        PhoneTestItem("digital-employees", "کارمندان دیجیتال", "حالت آزمایشگاهی روشن باشد و Mock نتیجه واقعی معرفی نشود.")
    )

    fun encode(states: Map<String, PhoneTestState>): String =
        items.joinToString("\n") { "${it.id}=${(states[it.id] ?: PhoneTestState.UNTESTED).name}" }

    fun decode(raw: String?): Map<String, PhoneTestState> {
        val parsed = raw.orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split("=", limit = 2)
            if (parts.size != 2) null else runCatching {
                parts[0].trim() to PhoneTestState.valueOf(parts[1].trim())
            }.getOrNull()
        }.toMap()
        return items.associate { it.id to (parsed[it.id] ?: PhoneTestState.UNTESTED) }
    }

    fun setState(states: Map<String, PhoneTestState>, id: String, state: PhoneTestState) =
        if (items.any { it.id == id }) states + (id to state) else states

    fun report(versionName: String, states: Map<String, PhoneTestState>): String = buildString {
        appendLine("گزارش تست گوشی دستیار زندگی هوشمند")
        appendLine("نسخه برنامه: ${versionName.ifBlank { "نامشخص" }}")
        items.forEachIndexed { index, item ->
            appendLine("${index + 1}. ${item.titleFa}: ${(states[item.id] ?: PhoneTestState.UNTESTED).titleFa}")
        }
        append("این گزارش فقط روی همین گوشی ساخته شده و خودکار ارسال نشده است.")
    }

    fun load(context: Context): Map<String, PhoneTestState> = decode(
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
    )

    fun save(context: Context, states: Map<String, PhoneTestState>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encode(states)).apply()
    }

    private const val PREFS = "baios-phone-test-checklist"
    private const val KEY = "states-v1"
}

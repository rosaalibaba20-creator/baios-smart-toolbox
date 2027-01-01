package ir.baios.toolbox.simplemode

import android.content.Context

/** Core daily actions available inside the calm, distraction-free Simple Mode screen. */
enum class SimpleActionId(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val emoji: String
) {
    VOICE(
        id = "voice",
        titleFa = "دستیار صوتی نوا",
        subtitleFa = "فرمان صوتی و کارهای سریع روی گوشی",
        emoji = "🎙️"
    ),
    PLAN_DAY(
        id = "plan_day",
        titleFa = "امروزم را بچین",
        subtitleFa = "سه کار مهم امروز، ساده و روشن",
        emoji = "🌅"
    ),
    REMINDERS(
        id = "reminders",
        titleFa = "یادآوری‌های شمسی",
        subtitleFa = "دیدن و ثبت یادآورهای روز",
        emoji = "⏰"
    ),
    CALENDAR(
        id = "calendar",
        titleFa = "تقویم شمسی",
        subtitleFa = "مرور روزها و برنامه‌های ماه",
        emoji = "📅"
    ),
    SECOND_MEMORY(
        id = "second_memory",
        titleFa = "حافظه دوم",
        subtitleFa = "یادداشت‌های مهم شخصی روی گوشی",
        emoji = "🧠"
    ),
    MORNING(
        id = "morning",
        titleFa = "گزارش صبحگاهی",
        subtitleFa = "حداکثر سه اولویت برای شروع روز",
        emoji = "☀️"
    ),
    NIGHTLY(
        id = "nightly",
        titleFa = "گزارش شبانه",
        subtitleFa = "مرور کوتاه پایان روز",
        emoji = "🌙"
    ),
    FINANCE(
        id = "finance",
        titleFa = "صندوق مالی",
        subtitleFa = "ثبت و مرور دخل و خرج روی گوشی",
        emoji = "💰"
    );

    companion object {
        val defaultIds: Set<String> = setOf(
            VOICE.id,
            PLAN_DAY.id,
            REMINDERS.id,
            CALENDAR.id
        )

        fun byId(id: String): SimpleActionId? = entries.firstOrNull { it.id == id }
    }
}

/** Local on-device preferences for «حالت ساده و کم‌حواس‌پرتی». */
data class SimpleModeSettings(
    val enabledIds: Set<String> = SimpleActionId.defaultIds,
    val largeButtons: Boolean = true,
    val showBriefHints: Boolean = true
) {
    val buttonMinHeightDp: Int get() = if (largeButtons) 78 else 60
}

/** Pure state and persistence logic for Simple Mode. */
object SimpleModeOps {
    fun visibleActions(settings: SimpleModeSettings): List<SimpleActionId> {
        val chosen = SimpleActionId.entries.filter { it.id in settings.enabledIds }
        return if (chosen.isNotEmpty()) chosen
        else SimpleActionId.entries.filter { it.id in SimpleActionId.defaultIds }
    }

    /**
     * Toggles a daily action on or off. Always keeps at least one action visible
     * so Simple Mode is never empty. Nothing is removed from the rest of the app.
     */
    fun toggleAction(settings: SimpleModeSettings, actionId: String): SimpleModeSettings {
        if (SimpleActionId.byId(actionId) == null) return settings
        val current = settings.enabledIds.filter { SimpleActionId.byId(it) != null }.toMutableSet()
        if (actionId in current) {
            if (current.size <= 1) return settings
            current.remove(actionId)
        } else {
            current.add(actionId)
        }
        return settings.copy(enabledIds = current)
    }

    fun resetDefaults(): SimpleModeSettings = SimpleModeSettings()

    fun encode(settings: SimpleModeSettings): String {
        val validIds = SimpleActionId.entries
            .map { it.id }
            .filter { it in settings.enabledIds }
            .ifEmpty { SimpleActionId.defaultIds.toList() }
            .joinToString(",")
        return "v1|${boolFlag(settings.largeButtons)}|${boolFlag(settings.showBriefHints)}|$validIds"
    }

    fun decode(raw: String?): SimpleModeSettings {
        val parts = raw?.trim()?.split('|') ?: return SimpleModeSettings()
        if (parts.size != 4 || parts[0] != "v1") return SimpleModeSettings()
        val parsedIds = parts[3]
            .split(',')
            .map { it.trim() }
            .filter { SimpleActionId.byId(it) != null }
            .toSet()
        val safeIds = parsedIds.ifEmpty { SimpleActionId.defaultIds }
        return SimpleModeSettings(
            enabledIds = safeIds,
            largeButtons = parts[1] == "1",
            showBriefHints = parts[2] == "1"
        )
    }

    private fun boolFlag(value: Boolean): String = if (value) "1" else "0"
}

/** On-device SharedPreferences storage for Simple Mode choices; never leaves the phone. */
object SimpleModeStore {
    private const val PREFS = "baios-simple-mode"
    private const val KEY = "settings"

    fun load(context: Context): SimpleModeSettings =
        SimpleModeOps.decode(
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, null)
        )

    fun save(context: Context, settings: SimpleModeSettings) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, SimpleModeOps.encode(settings))
            .apply()
    }
}

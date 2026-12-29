package ir.baios.toolbox.accessibility

import android.content.Context

/** Local accessibility preferences, persistent only on this phone. */
data class AccessibilitySettings(
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val largeTouchTargets: Boolean = false
) {
    val fontScale: Float get() = if (largeText) 1.25f else 1f
    val minTouchDp: Int get() = if (largeTouchTargets) 56 else 48
}

object AccessibilityOps {
    fun encode(s: AccessibilitySettings): String =
        "v1|${b(s.largeText)}|${b(s.highContrast)}|${b(s.largeTouchTargets)}"
    fun decode(raw: String?): AccessibilitySettings {
        val p = raw?.trim()?.split('|') ?: return AccessibilitySettings()
        if (p.size != 4 || p[0] != "v1") return AccessibilitySettings()
        return AccessibilitySettings(p[1] == "1", p[2] == "1", p[3] == "1")
    }
    private fun b(v: Boolean) = if (v) "1" else "0"
}

object AccessibilityStore {
    private const val PREFS = "baios-accessibility"
    private const val KEY = "settings"
    fun load(context: Context): AccessibilitySettings =
        AccessibilityOps.decode(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
    fun save(context: Context, settings: AccessibilitySettings) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, AccessibilityOps.encode(settings)).apply()
    }
}

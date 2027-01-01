package ir.baios.toolbox.favorites

import android.content.Context

/** علاقه‌مندی‌ها فقط روی گوشی می‌مانند؛ هیچ داده‌ای ارسال نمی‌شود. */
object FavoritesModel {
    const val MAX_PINNED = 12
    private const val PREFS = "baios-favorites"
    private const val KEY = "pinned-ids"

    fun sanitize(ids: Collection<String>, validIds: Set<String>): List<String> =
        ids.map { it.trim() }.filter { it in validIds }.distinct().take(MAX_PINNED)

    fun toggle(current: List<String>, id: String, validIds: Set<String>): List<String> {
        val clean = sanitize(current, validIds)
        return if (id in clean) clean - id else sanitize(clean + id, validIds)
    }

    fun load(context: Context, validIds: Set<String>): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty()
        return sanitize(raw.split(","), validIds)
    }

    fun save(context: Context, ids: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, ids.joinToString(",")).apply()
    }
}

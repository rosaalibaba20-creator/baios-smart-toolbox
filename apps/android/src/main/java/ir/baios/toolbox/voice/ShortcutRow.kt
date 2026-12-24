package ir.baios.toolbox.voice

/** Pure layout/tap rules for the selected-shortcuts row (unit-tested). */
object ShortcutRow {
    val names = listOf("ساعت", "ماشین حساب", "گالری", "تنظیمات", "تقویم", "مخاطبین")
    const val PER_ROW = 3

    /** Two balanced rows of three, so no chip is squeezed vertical. */
    fun rows(): List<List<String>> = names.chunked(PER_ROW)

    enum class Tap { OPEN, SELECT }

    /** Tapping a selected shortcut opens its app; tapping an unselected one selects it. */
    fun tapAction(name: String, selected: Set<String>): Tap =
        if (name in selected) Tap.OPEN else Tap.SELECT
}

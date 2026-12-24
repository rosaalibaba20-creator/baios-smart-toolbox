package ir.baios.toolbox.modules

import android.content.Context

/** Modular user choice (board decision, 2026-12-23): the user personally
 *  switches each section on or off, nothing is on by default, and a
 *  message may only come from a section the user switched on. Every
 *  change is written to the on-phone trust ledger («دفتر اعتماد») so the
 *  user can see exactly what they allowed and when. Demo offers exist
 *  only for switched-on sections and always carry a clear demo label.
 *  No real business data lives here. */
data class ToolboxModule(
    val id: String,
    val title: String,
    val description: String,
    val demoOffer: String,
)

object ModuleCatalog {
    val modules: List<ToolboxModule> = listOf(
        ToolboxModule(
            id = "shop_discounts",
            title = "تخفیف کسب‌وکار انتخابی",
            description = "فقط از کسب‌وکاری پیام می‌آید که خودت انتخابش کرده‌ای.",
            demoOffer = "تخفیف نمایشی مغازه آزمایشی محله، فقط برای دیدن شکل پیشنهاد.",
        ),
        ToolboxModule(
            id = "news",
            title = "خبرها",
            description = "خبرهای محله و شهر، فقط وقتی خودت این بخش را روشن کنی.",
            demoOffer = "خبر نمایشی محله، فقط برای دیدن شکل خبر.",
        ),
        ToolboxModule(
            id = "auctions",
            title = "حراج‌ها",
            description = "حراج‌های نزدیک تو، بدون پیام از بخش‌های خاموش.",
            demoOffer = "حراج نمایشی مغازه آزمایشی محله، فقط برای دیدن شکل حراج.",
        ),
        ToolboxModule(
            id = "group_buying",
            title = "خرید گروهی",
            description = "خرید گروهی با هم‌محله‌ای‌ها، فقط با انتخاب خودت.",
            demoOffer = "خرید گروهی نمایشی، فقط برای دیدن شکل پیشنهاد.",
        ),
        ToolboxModule(
            id = "need_announce",
            title = "اعلام نیاز",
            description = "نیازت را اعلام می‌کنی و فقط پاسخ همان نیاز می‌آید.",
            demoOffer = "اعلام نیاز نمایشی، فقط برای دیدن شکل پاسخ.",
        ),
        ToolboxModule(
            id = "education",
            title = "آموزش",
            description = "آموزش‌های کوتاه و کاربردی، فقط وقتی خودت بخواهی.",
            demoOffer = "آموزش نمایشی کوتاه، فقط برای دیدن شکل آموزش.",
        ),
    )

    fun byId(id: String): ToolboxModule? = modules.firstOrNull { it.id == id }
}

/** Pure selection logic: no Android types, unit-tested directly. */
object ModuleSelection {
    /** Nothing is on by default; an empty stored value means all off. */
    fun decode(stored: String?): Set<String> =
        stored.orEmpty().split(",").map { it.trim() }
            .filter { ModuleCatalog.byId(it) != null }
            .toSet()

    fun encode(enabled: Set<String>): String =
        ModuleCatalog.modules.map { it.id }.filter { it in enabled }
            .joinToString(",")

    /** Switching one section never touches the others. */
    fun toggled(enabled: Set<String>, moduleId: String, on: Boolean): Set<String> {
        if (ModuleCatalog.byId(moduleId) == null) return enabled
        return if (on) enabled + moduleId else enabled - moduleId
    }

    fun enabledModules(enabled: Set<String>): List<ToolboxModule> =
        ModuleCatalog.modules.filter { it.id in enabled }

    /** Demo offers come only from switched-on sections, each labelled. */
    fun demoOffers(enabled: Set<String>): List<String> =
        enabledModules(enabled).map { "«${it.title}» — نمایشی: ${it.demoOffer}" }
}

/** One trust-ledger line: when, which section, switched on or off. */
data class LedgerEntry(val atMillis: Long, val moduleId: String, val on: Boolean) {
    fun encode(): String = "$atMillis|$moduleId|${if (on) "on" else "off"}"

    fun label(dateText: String): String {
        val title = ModuleCatalog.byId(moduleId)?.title ?: moduleId
        val state = if (on) "روشن شد" else "خاموش شد"
        return "$dateText — «$title» $state"
    }

    companion object {
        fun decode(line: String): LedgerEntry? {
            val parts = line.split("|")
            if (parts.size != 3) return null
            val at = parts[0].toLongOrNull() ?: return null
            if (ModuleCatalog.byId(parts[1]) == null) return null
            if (parts[2] != "on" && parts[2] != "off") return null
            return LedgerEntry(at, parts[1], parts[2] == "on")
        }
    }
}

object TrustLedger {
    const val MAX_ENTRIES = 100

    fun decode(stored: String?): List<LedgerEntry> =
        stored.orEmpty().lines().mapNotNull { LedgerEntry.decode(it.trim()) }

    fun encode(entries: List<LedgerEntry>): String =
        entries.take(MAX_ENTRIES).joinToString("\n") { it.encode() }

    /** Newest first; the ledger only ever grows by the user's own taps. */
    fun appended(entries: List<LedgerEntry>, entry: LedgerEntry): List<LedgerEntry> =
        (listOf(entry) + entries).take(MAX_ENTRIES)
}

/** On-phone storage only. Choices and the ledger never leave the phone. */
object ModuleStore {
    private const val PREFS = "baios-modules"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LEDGER = "trust-ledger"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(context: Context): Set<String> =
        ModuleSelection.decode(prefs(context).getString(KEY_ENABLED, ""))

    fun ledger(context: Context): List<LedgerEntry> =
        TrustLedger.decode(prefs(context).getString(KEY_LEDGER, ""))

    /** Persists the new choice and records it in the trust ledger. */
    fun setEnabled(
        context: Context,
        moduleId: String,
        on: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): Set<String> {
        val next = ModuleSelection.toggled(enabled(context), moduleId, on)
        val entries = TrustLedger.appended(
            ledger(context), LedgerEntry(nowMillis, moduleId, on)
        )
        prefs(context).edit()
            .putString(KEY_ENABLED, ModuleSelection.encode(next))
            .putString(KEY_LEDGER, TrustLedger.encode(entries))
            .apply()
        return next
    }

    fun clearLedger(context: Context) {
        prefs(context).edit().remove(KEY_LEDGER).apply()
    }
}

package ir.baios.toolbox.week

import android.content.Context

const val WEEK_DEMO_LABEL = "نمایشی"
const val WEEK_PRIVACY_NOTE =
    "مغازه خود علاقه‌ها را نمی‌بیند؛ فقط نتیجه را می‌بیند، یعنی مشتری تازه‌ای که خودش رضایت داده است."

data class WeeklySummary(
    val toolsUsedCount: Int,
    val savedOffersCount: Int,
    val demoTicketsCount: Int,
    val followedShopsCount: Int,
    val isDemo: Boolean = true
)

data class UserInterest(
    val id: String,
    val label: String,
    val isDemo: Boolean = true
)

/**
 * Pure local logic for "هفته من".
 * All counts and user-chosen interests stay strictly on device.
 * Shops never see the raw interests list.
 */
object MyWeekOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun defaultInterests(): List<UserInterest> = listOf(
        UserInterest("int-bakery", "نان و خواربار"),
        UserInterest("int-cafe", "کافه و نوشیدنی"),
        UserInterest("int-books", "کتاب و نوشت‌افزار"),
        UserInterest("int-neighborhood", "تخفیف محله")
    )

    fun buildSummary(
        recentToolIds: List<String>,
        savedOfferCount: Int,
        demoTicketCount: Int,
        followedShopCount: Int
    ): WeeklySummary = WeeklySummary(
        toolsUsedCount = recentToolIds.distinct().size,
        savedOffersCount = savedOfferCount.coerceAtLeast(0),
        demoTicketsCount = demoTicketCount.coerceAtLeast(0),
        followedShopsCount = followedShopCount.coerceAtLeast(0),
        isDemo = true
    )

    fun addInterest(
        existing: List<UserInterest>,
        rawLabel: String
    ): Pair<List<UserInterest>, Boolean> {
        val label = sanitize(rawLabel)
        if (label.isEmpty()) return existing to false
        if (existing.any { it.label == label }) return existing to false
        val newItem = UserInterest(
            id = "int-${label.hashCode()}-${existing.size + 1}",
            label = label,
            isDemo = true
        )
        return (existing + newItem) to true
    }

    fun editInterest(
        existing: List<UserInterest>,
        id: String,
        rawNewLabel: String
    ): Pair<List<UserInterest>, Boolean> {
        val newLabel = sanitize(rawNewLabel)
        if (newLabel.isEmpty()) return existing to false
        if (existing.none { it.id == id }) return existing to false
        if (existing.any { it.id != id && it.label == newLabel }) return existing to false
        val updated = existing.map { item ->
            if (item.id == id) item.copy(label = newLabel) else item
        }
        return updated to true
    }

    fun removeInterest(
        existing: List<UserInterest>,
        id: String
    ): Pair<List<UserInterest>, Boolean> {
        if (existing.none { it.id == id }) return existing to false
        return existing.filterNot { it.id == id } to true
    }

    fun parsePipeList(raw: String?): List<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }

    fun parseNewlineList(raw: String?): List<String> =
        raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotBlank() }

    fun countRecords(raw: String?): Int =
        raw.orEmpty().split(RECORD_SEP).count { it.isNotBlank() }

    fun encodeInterests(interests: List<UserInterest>): String =
        interests.joinToString(RECORD_SEP) { i ->
            listOf(sanitize(i.id), sanitize(i.label)).joinToString(FIELD_SEP)
        }

    fun decodeInterests(raw: String?): List<UserInterest> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 2 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
                UserInterest(id = parts[0], label = parts[1], isDemo = true)
            }
}

/** Local-only store. Reads other on-device counts read-only; writes interests only to baios-my-week. */
object LocalMyWeekStore {
    private const val PREFS_WEEK = "baios-my-week"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_INTERESTS = "user-interests"

    private const val PREFS_TOOLBOX = "toolbox-ui"
    private const val PREFS_WALLET = "baios-local-wallet"
    private const val PREFS_VOICE = "baios-voice"
    private const val PREFS_TICKETS = "baios-capacity-tickets"

    private fun weekPrefs(context: Context) =
        context.getSharedPreferences(PREFS_WEEK, Context.MODE_PRIVATE)

    private fun ensureInitialized(context: Context) {
        val p = weekPrefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            p.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putString(KEY_INTERESTS, MyWeekOps.encodeInterests(MyWeekOps.defaultInterests()))
                .apply()
        }
    }

    fun loadInterests(context: Context): List<UserInterest> {
        ensureInitialized(context)
        return MyWeekOps.decodeInterests(weekPrefs(context).getString(KEY_INTERESTS, null))
    }

    fun saveInterests(context: Context, interests: List<UserInterest>) {
        weekPrefs(context).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_INTERESTS, MyWeekOps.encodeInterests(interests))
            .apply()
    }

    fun resetInterests(context: Context): List<UserInterest> {
        val defaults = MyWeekOps.defaultInterests()
        saveInterests(context, defaults)
        return defaults
    }

    fun loadWeeklySummary(context: Context): WeeklySummary {
        val toolboxPrefs = context.getSharedPreferences(PREFS_TOOLBOX, Context.MODE_PRIVATE)
        val walletPrefs = context.getSharedPreferences(PREFS_WALLET, Context.MODE_PRIVATE)
        val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
        val ticketPrefs = context.getSharedPreferences(PREFS_TICKETS, Context.MODE_PRIVATE)

        val recentTools = MyWeekOps.parsePipeList(toolboxPrefs.getString("recent", null))
        val walletOffers = MyWeekOps.parsePipeList(walletPrefs.getString("saved-offer-ids", null)).size
        val voiceOffers = MyWeekOps.parseNewlineList(voicePrefs.getString("saved-offers", null)).size
        val ticketsCount = MyWeekOps.countRecords(ticketPrefs.getString("active-tickets", null))
        val followedShops = MyWeekOps.parsePipeList(walletPrefs.getString("followed-shop-ids", null)).distinct().size

        return MyWeekOps.buildSummary(
            recentToolIds = recentTools,
            savedOfferCount = walletOffers + voiceOffers,
            demoTicketCount = ticketsCount,
            followedShopCount = followedShops
        )
    }
}

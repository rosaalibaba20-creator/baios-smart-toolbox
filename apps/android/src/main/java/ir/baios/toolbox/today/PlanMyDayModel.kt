package ir.baios.toolbox.today

import android.content.Context

const val MAX_TODAY_CARDS = 3
const val TODAY_DEMO_LABEL = "نمایشی"

enum class CardDomain(val label: String) {
    PERSONAL("شخصی"),
    BUSINESS("کسب‌وکار")
}

enum class CardSource(val label: String) {
    REMINDER("یادآوری"),
    TASK("کار"),
    SAVED_OFFER("پیشنهاد ذخیره‌شده"),
    NEED("نیاز ثبت‌شده")
}

enum class CardDecision(val label: String) {
    ACCEPTED("قبول‌شده"),
    DISMISSED("ردشده"),
    SNOOZED("موکول به بعد")
}

data class TodayCard(
    val id: String,
    val title: String,
    val source: CardSource,
    val domain: CardDomain,
    val reason: String,
    val isDemo: Boolean = true
)

/**
 * Pure local planner for "امروزم را بچین".
 * Picks at most 3 important cards from on-device data (or clearly labeled demo fallbacks).
 * No network calls, no real personal data, no side effects.
 */
object TodayPlanner {
    private val sourcePriority = mapOf(
        CardSource.REMINDER to 0,
        CardSource.TASK to 1,
        CardSource.NEED to 2,
        CardSource.SAVED_OFFER to 3
    )

    fun demoFallbackCandidates(): List<TodayCard> = listOf(
        TodayCard(
            id = "demo-reminder-water",
            title = "یادآوری نمونه: نوشیدن آب و استراحت کوتاه",
            source = CardSource.REMINDER,
            domain = CardDomain.PERSONAL,
            reason = "این یادآوری نمایشی برای نگه داشتن نظم و انرژی امروز پیشنهاد شده است.",
            isDemo = true
        ),
        TodayCard(
            id = "demo-task-calls",
            title = "کار نمونه: مرور کارهای اصلی روز",
            source = CardSource.TASK,
            domain = CardDomain.PERSONAL,
            reason = "مرور یک‌دقیقه‌ای کارها کمک می‌کند فقط روی سه اولویت مهم تمرکز کنید.",
            isDemo = true
        ),
        TodayCard(
            id = "demo-need-restock",
            title = "نیاز نمونه: بررسی کالای ضروری فروشگاه محله",
            source = CardSource.NEED,
            domain = CardDomain.BUSINESS,
            reason = "این نیاز ثبت‌شده نمونه می‌تواند با مقایسه پیشنهادهای محلی هزینه‌تان را کم کند.",
            isDemo = true
        ),
        TodayCard(
            id = "demo-offer-breakfast",
            title = "پیشنهاد نمونه: تخفیف نمایشی سبد صبحانه",
            source = CardSource.SAVED_OFFER,
            domain = CardDomain.BUSINESS,
            reason = "این پیشنهاد نمایشی در کیف گوشی ذخیره شده و پیش از پایان مهلت قابل بررسی است.",
            isDemo = true
        )
    )

    /**
     * Merges device items with synthetic demo items so the planner always has
     * clean candidates covering reminders, tasks, saved offers, and submitted needs.
     * Device items take priority over demo fallbacks.
     */
    fun buildCandidates(
        deviceReminders: List<String>,
        deviceTasks: List<String>,
        deviceSavedOffers: List<String>,
        deviceNeeds: List<String>
    ): List<TodayCard> {
        val result = mutableListOf<TodayCard>()

        deviceReminders.filter { it.isNotBlank() }.forEachIndexed { idx, text ->
            result += TodayCard(
                id = "dev-reminder-${text.trim().hashCode()}-$idx",
                title = text.trim(),
                source = CardSource.REMINDER,
                domain = CardDomain.PERSONAL,
                reason = "این یادآوری روی گوشی شما ثبت شده و برای پیگیری امروز در اولویت است.",
                isDemo = false
            )
        }
        deviceTasks.filter { it.isNotBlank() }.forEachIndexed { idx, text ->
            result += TodayCard(
                id = "dev-task-${text.trim().hashCode()}-$idx",
                title = text.trim(),
                source = CardSource.TASK,
                domain = CardDomain.PERSONAL,
                reason = "این کار در فهرست امروز گوشی شما قرار دارد و هنوز تکمیل نشده است.",
                isDemo = false
            )
        }
        deviceNeeds.filter { it.isNotBlank() }.forEachIndexed { idx, text ->
            result += TodayCard(
                id = "dev-need-${text.trim().hashCode()}-$idx",
                title = text.trim(),
                source = CardSource.NEED,
                domain = CardDomain.BUSINESS,
                reason = "این نیاز را روی گوشی ثبت کرده‌اید و می‌توانید پیشنهادهای مربوطه را بررسی کنید.",
                isDemo = false
            )
        }
        deviceSavedOffers.filter { it.isNotBlank() }.forEachIndexed { idx, text ->
            result += TodayCard(
                id = "dev-offer-${text.trim().hashCode()}-$idx",
                title = text.trim(),
                source = CardSource.SAVED_OFFER,
                domain = CardDomain.BUSINESS,
                reason = "این پیشنهاد را قبلاً ذخیره کرده‌اید و مرور امروز آن ممکن است مفید باشد.",
                isDemo = false
            )
        }

        val existingSources = result.map { it.source }.toSet()
        demoFallbackCandidates().forEach { demo ->
            if (demo.source !in existingSources || result.size < MAX_TODAY_CARDS) {
                result += demo
            }
        }
        return result.distinctBy { it.id }
    }

    /**
     * Returns at most [maxCards] cards that have not been dismissed or snoozed.
     * Accepted cards stay visible so the user sees their chosen focus for today.
     */
    fun selectTodayCards(
        candidates: List<TodayCard>,
        decisions: Map<String, CardDecision>,
        maxCards: Int = MAX_TODAY_CARDS
    ): List<TodayCard> {
        val active = candidates.filter { card ->
            val decision = decisions[card.id]
            decision != CardDecision.DISMISSED && decision != CardDecision.SNOOZED
        }
        return active
            .sortedWith(
                compareBy<TodayCard> { if (it.isDemo) 1 else 0 }
                    .thenBy { if (decisions[it.id] == CardDecision.ACCEPTED) 0 else 1 }
                    .thenBy { sourcePriority[it.source] ?: 99 }
            )
            .take(maxCards.coerceIn(0, MAX_TODAY_CARDS))
    }

    fun applyDecision(
        decisions: Map<String, CardDecision>,
        cardId: String,
        decision: CardDecision
    ): Map<String, CardDecision> {
        if (cardId.isBlank()) return decisions
        return decisions + (cardId to decision)
    }

    fun clearDecision(
        decisions: Map<String, CardDecision>,
        cardId: String
    ): Map<String, CardDecision> = decisions - cardId

    fun encodeDecisions(decisions: Map<String, CardDecision>): String =
        decisions.entries
            .sortedBy { it.key }
            .joinToString("\u001E") { (id, decision) -> "${id}\u001F${decision.name}" }

    fun decodeDecisions(raw: String?): Map<String, CardDecision> =
        raw.orEmpty()
            .split("\u001E")
            .mapNotNull { entry ->
                if (entry.isBlank()) return@mapNotNull null
                val parts = entry.split("\u001F")
                if (parts.size != 2 || parts[0].isBlank()) return@mapNotNull null
                val decision = CardDecision.entries.firstOrNull { it.name == parts[1] }
                    ?: return@mapNotNull null
                parts[0] to decision
            }
            .toMap()

    fun parseSimplePipeList(raw: String?): List<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }

    fun parseNewlineList(raw: String?): List<String> =
        raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotBlank() }

    fun parseNeedTitles(raw: String?): List<String> =
        raw.orEmpty()
            .split('\u001E')
            .mapNotNull { record ->
                val parts = record.split('\u001F')
                if (parts.size >= 2 && parts[1].isNotBlank()) parts[1].trim() else null
            }
}

/** Local-only store. Reads other on-device lists read-only; writes decisions only to its own prefs. */
object LocalTodayStore {
    private const val PREFS_TODAY = "baios-plan-my-day"
    private const val KEY_DECISIONS = "card-decisions"

    private const val PREFS_VOICE = "baios-voice"
    private const val PREFS_WALLET = "baios-local-wallet"
    private const val PREFS_DEALS = "baios-local-deals"

    private fun todayPrefs(context: Context) =
        context.getSharedPreferences(PREFS_TODAY, Context.MODE_PRIVATE)

    fun decisions(context: Context): Map<String, CardDecision> =
        TodayPlanner.decodeDecisions(todayPrefs(context).getString(KEY_DECISIONS, null))

    fun setDecision(context: Context, cardId: String, decision: CardDecision): Map<String, CardDecision> {
        val updated = TodayPlanner.applyDecision(decisions(context), cardId, decision)
        todayPrefs(context).edit().putString(KEY_DECISIONS, TodayPlanner.encodeDecisions(updated)).apply()
        return updated
    }

    fun undoDecision(context: Context, cardId: String): Map<String, CardDecision> {
        val updated = TodayPlanner.clearDecision(decisions(context), cardId)
        todayPrefs(context).edit().putString(KEY_DECISIONS, TodayPlanner.encodeDecisions(updated)).apply()
        return updated
    }

    fun resetAllDecisions(context: Context) {
        todayPrefs(context).edit().remove(KEY_DECISIONS).apply()
    }

    fun loadCandidates(context: Context): List<TodayCard> {
        val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
        val walletPrefs = context.getSharedPreferences(PREFS_WALLET, Context.MODE_PRIVATE)
        val dealsPrefs = context.getSharedPreferences(PREFS_DEALS, Context.MODE_PRIVATE)

        val reminders = TodayPlanner.parseNewlineList(voicePrefs.getString("notes", null))
        val tasks = TodayPlanner.parseNewlineList(voicePrefs.getString("tasks", null))
        val voiceOffers = TodayPlanner.parseNewlineList(voicePrefs.getString("saved-offers", null))
        val walletOffers = TodayPlanner.parseSimplePipeList(walletPrefs.getString("saved-offer-ids", null))
            .map { "پیشنهاد ذخیره‌شده کیف ($it)" }
        val needs = TodayPlanner.parseNeedTitles(dealsPrefs.getString("local-needs", null))

        return TodayPlanner.buildCandidates(
            deviceReminders = reminders,
            deviceTasks = tasks,
            deviceSavedOffers = voiceOffers + walletOffers,
            deviceNeeds = needs
        )
    }
}

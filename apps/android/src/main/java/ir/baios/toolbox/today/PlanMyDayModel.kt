package ir.baios.toolbox.today

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.secondmemory.SecondMemoryNote
import ir.baios.toolbox.secondmemory.SecondMemoryStore

const val MAX_TODAY_CARDS = 3

enum class CardDomain(val label: String) {
    PERSONAL("شخصی"),
    BUSINESS("کسب‌وکار")
}

enum class CardSource(val label: String) {
    REMINDER("یادآوری"),
    TASK("کار"),
    MEMORY("حافظه دوم"),
    GOAL("هدف")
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
    val priority: Int = 50
)

data class DailyResponse(
    val cardId: String,
    val decision: CardDecision,
    val jalaliDate: JalaliDate
)

data class DailyLoopReport(
    val recordedDaysInLastSeven: Int,
    val acceptedDaysInLastSeven: Int,
    val responsesInLastSeven: Int,
    val goalDays: Int = 5,
    val windowDays: Int = 7
) {
    val goalReached: Boolean get() = acceptedDaysInLastSeven >= goalDays
}

/**
 * Real on-phone planner for «امروزم را بچین».
 *
 * Candidates come only from records already stored on this phone:
 * Jalali room reminders, second-memory notes, and voice tasks/goals.
 * There is deliberately no demo fallback and no network or shop access.
 */
object TodayPlanner {
    fun reminderCards(
        reminders: List<RoomReminder>,
        today: JalaliDate,
        businessActivated: Boolean
    ): List<TodayCard> = reminders
        .filter { reminder ->
            !reminder.isDone &&
                (reminder.room == AppRoom.LIFE || businessActivated) &&
                (reminder.occursOn(today) || isOverdueOnce(reminder, today))
        }
        .sortedWith(compareBy<RoomReminder> { !isOverdueOnce(it, today) }.thenBy { it.timeLabel })
        .map { reminder ->
            val overdue = isOverdueOnce(reminder, today)
            TodayCard(
                id = "reminder:${reminder.room.id}:${reminder.id}:${today.formatNumericFa()}",
                title = reminder.title,
                source = CardSource.REMINDER,
                domain = if (reminder.room == AppRoom.BUSINESS) {
                    CardDomain.BUSINESS
                } else {
                    CardDomain.PERSONAL
                },
                reason = if (overdue) {
                    "این یادآوری ${reminder.dateLongFa} ساعت ${reminder.timeLabel} ثبت شده و هنوز انجام‌نشده مانده است."
                } else {
                    "این یادآوری برای امروز، ${today.formatLongFa()} ساعت ${reminder.timeLabel}، روی گوشی ثبت شده است."
                },
                priority = if (overdue) 0 else 10
            )
        }

    private fun isOverdueOnce(reminder: RoomReminder, today: JalaliDate): Boolean =
        reminder.intervalDays <= 0 && reminder.jalaliDate < today

    fun memoryCards(
        notes: List<SecondMemoryNote>,
        today: JalaliDate,
        businessActivated: Boolean
    ): List<TodayCard> = notes
        .filter { note ->
            (note.room == AppRoom.LIFE || businessActivated) &&
                note.text.isNotBlank() &&
                note.jalaliDate <= today &&
                note.jalaliDate.daysUntil(today) <= 7
        }
        .sortedWith(
            compareByDescending<SecondMemoryNote> { note ->
                note.tags.any { it in setOf("هدف", "کار", "مهم", "امروز") }
            }.thenByDescending { it.jalaliDate }
        )
        .map { note ->
            val important = note.tags.any { it in setOf("هدف", "کار", "مهم", "امروز") }
            TodayCard(
                id = "memory:${note.room.id}:${note.id}",
                title = note.text.trim(),
                source = CardSource.MEMORY,
                domain = if (note.room == AppRoom.BUSINESS) {
                    CardDomain.BUSINESS
                } else {
                    CardDomain.PERSONAL
                },
                reason = if (important) {
                    "این یادداشت حافظه دوم با برچسب مهم در ${note.dateLongFa} روی گوشی ثبت شده است."
                } else {
                    "این یادداشت تازه حافظه دوم در ${note.dateLongFa} روی گوشی ثبت شده است."
                },
                priority = if (important) 30 else 45
            )
        }

    fun voiceCards(tasks: List<String>, goals: List<String>): List<TodayCard> {
        val taskCards = tasks.filter { it.isNotBlank() }.distinct().mapIndexed { index, text ->
            TodayCard(
                id = "voice-task:${text.trim().hashCode()}:$index",
                title = text.trim(),
                source = CardSource.TASK,
                domain = CardDomain.PERSONAL,
                reason = "این کار در فهرست کارهای روی گوشی ثبت شده و هنوز در آن فهرست مانده است.",
                priority = 20
            )
        }
        val goalCards = goals.filter { it.isNotBlank() }.distinct().mapIndexed { index, text ->
            TodayCard(
                id = "voice-goal:${text.trim().hashCode()}:$index",
                title = text.trim(),
                source = CardSource.GOAL,
                domain = CardDomain.PERSONAL,
                reason = "این هدف روی گوشی ثبت شده است تا برای امروز یک قدم روشن از آن انتخاب شود.",
                priority = 40
            )
        }
        return taskCards + goalCards
    }

    fun buildCandidates(
        reminders: List<RoomReminder>,
        notes: List<SecondMemoryNote>,
        tasks: List<String>,
        goals: List<String>,
        today: JalaliDate,
        businessActivated: Boolean
    ): List<TodayCard> = (
        reminderCards(reminders, today, businessActivated) +
            voiceCards(tasks, goals) +
            memoryCards(notes, today, businessActivated)
        )
        .distinctBy { it.id }
        .sortedWith(compareBy<TodayCard> { it.priority }.thenBy { it.title })

    /**
     * At most three cards. A card answered today as rejected/postponed is
     * hidden for today; an accepted card stays visible as today's focus.
     * Yesterday's answer never hides a recurring item forever.
     */
    fun selectTodayCards(
        candidates: List<TodayCard>,
        responses: List<DailyResponse>,
        today: JalaliDate,
        maxCards: Int = MAX_TODAY_CARDS
    ): List<TodayCard> {
        val todayDecisions = responses
            .filter { it.jalaliDate == today }
            .associate { it.cardId to it.decision }
        return candidates
            .filter { card ->
                val decision = todayDecisions[card.id]
                decision != CardDecision.DISMISSED && decision != CardDecision.SNOOZED
            }
            .sortedWith(
                compareBy<TodayCard> {
                    if (todayDecisions[it.id] == CardDecision.ACCEPTED) 0 else 1
                }.thenBy { it.priority }.thenBy { it.title }
            )
            .take(maxCards.coerceIn(0, MAX_TODAY_CARDS))
    }

    fun applyResponse(
        responses: List<DailyResponse>,
        cardId: String,
        decision: CardDecision,
        today: JalaliDate
    ): List<DailyResponse> {
        if (cardId.isBlank() || !today.isValid()) return responses
        return responses.filterNot { it.cardId == cardId && it.jalaliDate == today } +
            DailyResponse(cardId, decision, today)
    }

    fun clearResponse(
        responses: List<DailyResponse>,
        cardId: String,
        today: JalaliDate
    ): List<DailyResponse> =
        responses.filterNot { it.cardId == cardId && it.jalaliDate == today }

    /** Honest report from recorded response days only; nothing is inferred. */
    fun report(responses: List<DailyResponse>, today: JalaliDate): DailyLoopReport {
        val firstDay = today.plusDays(-6)
        val recent = responses.filter { it.jalaliDate in firstDay..today }
        return DailyLoopReport(
            recordedDaysInLastSeven = recent.map { it.jalaliDate }.distinct().size,
            acceptedDaysInLastSeven = recent
                .filter { it.decision == CardDecision.ACCEPTED }
                .map { it.jalaliDate }
                .distinct()
                .size,
            responsesInLastSeven = recent.size
        )
    }

    fun encodeResponses(responses: List<DailyResponse>): String = responses
        .sortedWith(compareBy<DailyResponse> { it.jalaliDate }.thenBy { it.cardId })
        .joinToString("\u001E") { response ->
            listOf(
                response.cardId,
                response.decision.name,
                "${response.jalaliDate.year}/${response.jalaliDate.month}/${response.jalaliDate.day}"
            ).joinToString("\u001F")
        }

    fun decodeResponses(raw: String?): List<DailyResponse> = raw.orEmpty()
        .split("\u001E")
        .mapNotNull { entry ->
            if (entry.isBlank()) return@mapNotNull null
            val parts = entry.split("\u001F")
            if (parts.size != 3 || parts[0].isBlank()) return@mapNotNull null
            val decision = CardDecision.entries.firstOrNull { it.name == parts[1] }
                ?: return@mapNotNull null
            val dateParts = parts[2].split('/')
            if (dateParts.size != 3) return@mapNotNull null
            val date = JalaliDate(
                dateParts[0].toIntOrNull() ?: return@mapNotNull null,
                dateParts[1].toIntOrNull() ?: return@mapNotNull null,
                dateParts[2].toIntOrNull() ?: return@mapNotNull null
            )
            if (!date.isValid()) return@mapNotNull null
            DailyResponse(parts[0], decision, date)
        }

    fun parseNewlineList(raw: String?): List<String> =
        raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotBlank() }
}

/** Local-only store. Other records are read in place; responses stay on-phone. */
object LocalTodayStore {
    private const val PREFS_TODAY = "baios-plan-my-day"
    private const val KEY_RESPONSES = "daily-loop-responses-v1"
    private const val PREFS_VOICE = "baios-voice"

    private fun todayPrefs(context: Context) =
        context.getSharedPreferences(PREFS_TODAY, Context.MODE_PRIVATE)

    fun responses(context: Context): List<DailyResponse> =
        TodayPlanner.decodeResponses(todayPrefs(context).getString(KEY_RESPONSES, null))

    fun setDecision(
        context: Context,
        cardId: String,
        decision: CardDecision,
        today: JalaliDate = JalaliCalendar.today()
    ): List<DailyResponse> {
        val updated = TodayPlanner.applyResponse(responses(context), cardId, decision, today)
        todayPrefs(context).edit()
            .putString(KEY_RESPONSES, TodayPlanner.encodeResponses(updated))
            .apply()
        return updated
    }

    fun undoDecision(
        context: Context,
        cardId: String,
        today: JalaliDate = JalaliCalendar.today()
    ): List<DailyResponse> {
        val updated = TodayPlanner.clearResponse(responses(context), cardId, today)
        todayPrefs(context).edit()
            .putString(KEY_RESPONSES, TodayPlanner.encodeResponses(updated))
            .apply()
        return updated
    }

    fun loadCandidates(
        context: Context,
        today: JalaliDate = JalaliCalendar.today()
    ): List<TodayCard> {
        val roomState = LocalRoomStateStore.load(context)
        val rooms = if (roomState.businessActivated) {
            listOf(AppRoom.LIFE, AppRoom.BUSINESS)
        } else {
            listOf(AppRoom.LIFE)
        }
        val reminderStore = RoomReminderStore.fromContext(context)
        val memoryStore = SecondMemoryStore.fromContext(context)
        val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)

        return TodayPlanner.buildCandidates(
            reminders = rooms.flatMap { reminderStore.reminders(it) },
            notes = rooms.flatMap { memoryStore.notes(it) },
            tasks = TodayPlanner.parseNewlineList(voicePrefs.getString("tasks", null)),
            goals = TodayPlanner.parseNewlineList(voicePrefs.getString("goals", null)),
            today = today,
            businessActivated = roomState.businessActivated
        )
    }
}

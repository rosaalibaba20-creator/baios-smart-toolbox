package ir.baios.toolbox.morning

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.today.CardDomain
import ir.baios.toolbox.today.DailyLoopReport
import ir.baios.toolbox.today.LocalTodayStore
import ir.baios.toolbox.today.TodayCard
import ir.baios.toolbox.today.TodayPlanner

const val MAX_DAY_PRIORITIES = 3
const val MORNING_UPCOMING_DAYS = 7L

enum class ManagerDecision(val code: String, val titleFa: String) {
    ACCEPT("accept", "قبول"),
    LATER("later", "بعداً"),
    REJECT("reject", "رد");

    companion object {
        fun fromCode(code: String?): ManagerDecision? =
            entries.firstOrNull { it.code == code }
    }
}

data class DayPriority(
    val id: String,
    val title: String,
    val reasonFa: String,
    val sourceLabelFa: String,
    val rank: Int
)

data class StoredManagerResponse(
    val priorityId: String,
    val decision: ManagerDecision,
    val jalaliDate: JalaliDate
)

data class MorningReportSnapshot(
    val room: AppRoom,
    val today: JalaliDate,
    val todayReminders: List<RoomReminder>,
    val overdueReminders: List<RoomReminder>,
    val upcomingReminders: List<RoomReminder>,
    val tasks: List<String>,
    val goals: List<String>,
    val todayLoopAcceptedCount: Int,
    val todayLoopTotalResponses: Int,
    val loopReport: DailyLoopReport,
    val priorities: List<DayPriority>
) {
    val isCompletelyEmpty: Boolean
        get() = todayReminders.isEmpty() &&
            overdueReminders.isEmpty() &&
            upcomingReminders.isEmpty() &&
            tasks.isEmpty() &&
            goals.isEmpty() &&
            priorities.isEmpty()
}

/**
 * Pure Kotlin builder for «گزارش صبحگاهی و مدیر روز».
 * Uses ONLY real records already stored on this device. Never invents fake numbers or tasks.
 */
object MorningReportBuilder {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun build(
        room: AppRoom,
        today: JalaliDate,
        reminders: List<RoomReminder>,
        voiceTasks: List<String>,
        voiceGoals: List<String>,
        planCandidates: List<TodayCard>,
        loopReport: DailyLoopReport,
        todayLoopAcceptedCount: Int,
        todayLoopTotalResponses: Int
    ): MorningReportSnapshot {
        val roomReminders = reminders.filter { it.room == room && !it.isDone }

        val todayReminders = roomReminders.filter { it.occursOn(today) }

        val overdueReminders = roomReminders.filter {
            it.intervalDays <= 0 && it.jalaliDate < today
        }.sortedBy { it.jalaliDate }

        val upcomingReminders = roomReminders.filter { r ->
            if (r.occursOn(today)) return@filter false
            if (r.intervalDays <= 0 && r.jalaliDate < today) return@filter false
            val next = r.nextOccurrence(today) ?: return@filter false
            val days = today.daysUntil(next)
            days in 1L..MORNING_UPCOMING_DAYS
        }.sortedBy { it.nextOccurrence(today) }

        // Personal voice tasks and goals stay strictly in AppRoom.LIFE.
        val scopedTasks = if (room == AppRoom.LIFE) {
            voiceTasks.map { it.trim() }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        val scopedGoals = if (room == AppRoom.LIFE) {
            voiceGoals.map { it.trim() }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        val targetDomain = if (room == AppRoom.BUSINESS) CardDomain.BUSINESS else CardDomain.PERSONAL
        val scopedCandidates = planCandidates.filter { it.domain == targetDomain }

        val priorities = selectTopPriorities(
            today = today,
            overdueReminders = overdueReminders,
            todayReminders = todayReminders,
            upcomingReminders = upcomingReminders,
            planCandidates = scopedCandidates,
            tasks = scopedTasks,
            goals = scopedGoals
        )

        return MorningReportSnapshot(
            room = room,
            today = today,
            todayReminders = todayReminders,
            overdueReminders = overdueReminders,
            upcomingReminders = upcomingReminders,
            tasks = scopedTasks,
            goals = scopedGoals,
            todayLoopAcceptedCount = todayLoopAcceptedCount,
            todayLoopTotalResponses = todayLoopTotalResponses,
            loopReport = loopReport,
            priorities = priorities
        )
    }

    /** Picks at most 3 real priorities with short factual reasons; returns empty when no data exists. */
    private fun selectTopPriorities(
        today: JalaliDate,
        overdueReminders: List<RoomReminder>,
        todayReminders: List<RoomReminder>,
        upcomingReminders: List<RoomReminder>,
        planCandidates: List<TodayCard>,
        tasks: List<String>,
        goals: List<String>
    ): List<DayPriority> {
        val result = mutableListOf<DayPriority>()
        val seenIds = mutableSetOf<String>()

        fun addIfRoom(id: String, title: String, reason: String, source: String) {
            if (result.size >= MAX_DAY_PRIORITIES) return
            val clean = title.trim()
            if (clean.isBlank() || id in seenIds) return
            seenIds.add(id)
            result.add(
                DayPriority(
                    id = id,
                    title = clean,
                    reasonFa = reason,
                    sourceLabelFa = source,
                    rank = result.size + 1
                )
            )
        }

        overdueReminders.forEach { r ->
            val late = r.jalaliDate.daysUntil(today)
            addIfRoom(
                id = "rem-${r.id}",
                title = r.title,
                reason = "مهلت گذشته (${countLabel(late.toInt())} روز تأخیر)",
                source = "یادآوری گذشته"
            )
        }

        todayReminders.forEach { r ->
            val timePart = if (r.timeLabel.isNotBlank()) "ساعت ${toPersianDigits(r.timeLabel)}" else "بدون ساعت مشخص"
            addIfRoom(
                id = "rem-${r.id}",
                title = r.title,
                reason = "یادآور شمسی امروز ($timePart)",
                source = "یادآوری امروز"
            )
        }

        upcomingReminders.forEach { r ->
            val next = r.nextOccurrence(today)
            val days = if (next != null) today.daysUntil(next).toInt() else 1
            addIfRoom(
                id = "rem-${r.id}",
                title = r.title,
                reason = "مهلت نزدیک (${countLabel(days)} روز دیگر)",
                source = "مهلت نزدیک"
            )
        }

        planCandidates.forEach { card ->
            addIfRoom(
                id = "plan-${card.id}",
                title = card.title,
                reason = card.reason.ifBlank { "پیشنهادشده از حلقه امروزم را بچین" },
                source = "امروزم را بچین"
            )
        }

        tasks.forEachIndexed { idx, task ->
            addIfRoom(
                id = "task-$idx-${task.hashCode()}",
                title = task,
                reason = "کار ثبت‌شده روی همین گوشی",
                source = "کارها"
            )
        }

        goals.forEachIndexed { idx, goal ->
            addIfRoom(
                id = "goal-$idx-${goal.hashCode()}",
                title = goal,
                reason = "هدف ثبت‌شده روی همین گوشی",
                source = "هدف‌ها"
            )
        }

        return result
    }

    fun encodeResponses(responses: List<StoredManagerResponse>): String =
        responses.joinToString("\n") { r ->
            "${r.priorityId}\t${r.decision.code}\t${r.jalaliDate.year}/${r.jalaliDate.month}/${r.jalaliDate.day}"
        }

    fun decodeResponses(raw: String?): List<StoredManagerResponse> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 3) return@mapNotNull null
            val id = parts[0].trim()
            val decision = ManagerDecision.fromCode(parts[1].trim()) ?: return@mapNotNull null
            val dp = parts[2].trim().split('/')
            if (dp.size != 3) return@mapNotNull null
            val y = dp[0].toIntOrNull() ?: return@mapNotNull null
            val m = dp[1].toIntOrNull() ?: return@mapNotNull null
            val d = dp[2].toIntOrNull() ?: return@mapNotNull null
            val date = JalaliDate(y, m, d)
            if (id.isBlank() || !date.isValid()) return@mapNotNull null
            StoredManagerResponse(id, decision, date)
        }
    }

    fun applyDecision(
        responses: List<StoredManagerResponse>,
        priorityId: String,
        decision: ManagerDecision,
        today: JalaliDate
    ): List<StoredManagerResponse> {
        val filtered = responses.filterNot { it.priorityId == priorityId && it.jalaliDate == today }
        return filtered + StoredManagerResponse(priorityId, decision, today)
    }

    fun decisionForToday(
        responses: List<StoredManagerResponse>,
        priorityId: String,
        today: JalaliDate
    ): ManagerDecision? =
        responses.lastOrNull { it.priorityId == priorityId && it.jalaliDate == today }?.decision
}

/**
 * Isolated local-only store for Day Manager responses per room.
 * Reads existing on-device stores in place and NEVER invents fake items.
 */
object LocalMorningReportStore {
    private const val PREFS_VOICE = "baios-voice"
    private const val KEY_RESPONSES = "manager-responses-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-morning-report-business"
        else "baios-morning-report-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun loadResponses(context: Context, room: AppRoom): List<StoredManagerResponse> =
        MorningReportBuilder.decodeResponses(prefs(context, room).getString(KEY_RESPONSES, null))

    fun setDecision(
        context: Context,
        room: AppRoom,
        priorityId: String,
        decision: ManagerDecision,
        today: JalaliDate = JalaliCalendar.today()
    ): List<StoredManagerResponse> {
        val updated = MorningReportBuilder.applyDecision(
            loadResponses(context, room),
            priorityId,
            decision,
            today
        )
        prefs(context, room).edit()
            .putString(KEY_RESPONSES, MorningReportBuilder.encodeResponses(updated))
            .apply()
        return updated
    }

    fun loadSnapshot(
        context: Context,
        room: AppRoom,
        today: JalaliDate = JalaliCalendar.today()
    ): MorningReportSnapshot {
        val reminderStore = RoomReminderStore.fromContext(context)
        val reminders = reminderStore.reminders(room)
        val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
        val tasks = TodayPlanner.parseNewlineList(voicePrefs.getString("tasks", null))
        val goals = TodayPlanner.parseNewlineList(voicePrefs.getString("goals", null))
        val planCandidates = LocalTodayStore.loadCandidates(context, today)
        val allResponses = LocalTodayStore.responses(context)
        val todayLoopResponses = allResponses.filter { it.jalaliDate == today }
        val todayLoopAccepted = todayLoopResponses.count { it.decision.name == "ACCEPTED" }
        val loopReport = TodayPlanner.report(allResponses, today)

        return MorningReportBuilder.build(
            room = room,
            today = today,
            reminders = reminders,
            voiceTasks = tasks,
            voiceGoals = goals,
            planCandidates = planCandidates,
            loopReport = loopReport,
            todayLoopAcceptedCount = todayLoopAccepted,
            todayLoopTotalResponses = todayLoopResponses.size
        )
    }
}

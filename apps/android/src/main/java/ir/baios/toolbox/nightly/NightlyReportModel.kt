package ir.baios.toolbox.nightly

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.morning.LocalMorningReportStore
import ir.baios.toolbox.morning.ManagerDecision
import ir.baios.toolbox.morning.StoredManagerResponse
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.today.LocalTodayStore
import ir.baios.toolbox.today.TodayPlanner

/**
 * Snapshot for «گزارش شبانه» built strictly from real on-device data for one room.
 * Never invents fake tasks, reminders, or responses.
 */
data class NightlyReportSnapshot(
    val room: AppRoom,
    val today: JalaliDate,
    val tomorrow: JalaliDate,
    val completedTodayReminders: List<RoomReminder>,
    val remainingTodayReminders: List<RoomReminder>,
    val overdueReminders: List<RoomReminder>,
    val tomorrowReminders: List<RoomReminder>,
    val personalTasks: List<String>,
    val todayResponsesTotal: Int,
    val todayResponsesAccepted: Int,
    val todayResponsesLater: Int,
    val todayResponsesRejected: Int
) {
    val completedCount: Int get() = completedTodayReminders.size
    val remainingCount: Int get() = remainingTodayReminders.size + overdueReminders.size + personalTasks.size
    val tomorrowCount: Int get() = tomorrowReminders.size

    val isCompletelyEmpty: Boolean
        get() = completedTodayReminders.isEmpty() &&
            remainingTodayReminders.isEmpty() &&
            overdueReminders.isEmpty() &&
            tomorrowReminders.isEmpty() &&
            personalTasks.isEmpty() &&
            todayResponsesTotal == 0
}

/** Pure Kotlin builder for «گزارش شبانه» with strict room isolation. */
object NightlyReportBuilder {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countFa(count: Int): String = toPersianDigits(count.toString())

    fun build(
        room: AppRoom,
        today: JalaliDate,
        reminders: List<RoomReminder>,
        voiceTasks: List<String>,
        managerResponses: List<StoredManagerResponse>,
        todayLoopResponsesTotal: Int = 0,
        todayLoopResponsesAccepted: Int = 0
    ): NightlyReportSnapshot {
        val tomorrow = today.plusDays(1)
        val roomReminders = reminders.filter { it.room == room }

        val completedToday = roomReminders
            .filter { it.isDone && it.occursOn(today) }
            .sortedBy { it.timeLabel }

        val remainingToday = roomReminders
            .filter { !it.isDone && it.occursOn(today) }
            .sortedBy { it.timeLabel }

        val overdue = roomReminders
            .filter { !it.isDone && it.intervalDays <= 0 && it.jalaliDate < today }
            .sortedBy { it.jalaliDate }

        val tomorrowPlan = roomReminders
            .filter { !it.isDone && it.occursOn(tomorrow) }
            .sortedBy { it.timeLabel }

        // Personal voice tasks stay strictly in AppRoom.LIFE.
        val scopedTasks = if (room == AppRoom.LIFE) {
            voiceTasks.map { it.trim() }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        val todayManager = managerResponses.filter { it.jalaliDate == today }
        val mgrAccepted = todayManager.count { it.decision == ManagerDecision.ACCEPT }
        val mgrLater = todayManager.count { it.decision == ManagerDecision.LATER }
        val mgrRejected = todayManager.count { it.decision == ManagerDecision.REJECT }

        val totalResp = todayManager.size + if (room == AppRoom.LIFE) todayLoopResponsesTotal else 0
        val acceptedResp = mgrAccepted + if (room == AppRoom.LIFE) todayLoopResponsesAccepted else 0

        return NightlyReportSnapshot(
            room = room,
            today = today,
            tomorrow = tomorrow,
            completedTodayReminders = completedToday,
            remainingTodayReminders = remainingToday,
            overdueReminders = overdue,
            tomorrowReminders = tomorrowPlan,
            personalTasks = scopedTasks,
            todayResponsesTotal = totalResp,
            todayResponsesAccepted = acceptedResp,
            todayResponsesLater = mgrLater,
            todayResponsesRejected = mgrRejected
        )
    }
}

/** Loads real local data only; zero fake seeds, zero network calls. */
object LocalNightlyReportStore {
    private const val PREFS_VOICE = "baios_voice"

    fun loadSnapshot(
        context: Context,
        room: AppRoom,
        today: JalaliDate = JalaliCalendar.today()
    ): NightlyReportSnapshot {
        val reminders = RoomReminderStore.fromContext(context).reminders(room)
        val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
        val tasks = TodayPlanner.parseNewlineList(voicePrefs.getString("tasks", null))
        val managerResponses = LocalMorningReportStore.loadResponses(context, room)
        val loopToday = LocalTodayStore.responses(context).filter { it.jalaliDate == today }
        val loopAccepted = loopToday.count { it.decision.name == "ACCEPTED" }

        return NightlyReportBuilder.build(
            room = room,
            today = today,
            reminders = reminders,
            voiceTasks = tasks,
            managerResponses = managerResponses,
            todayLoopResponsesTotal = loopToday.size,
            todayLoopResponsesAccepted = loopAccepted
        )
    }
}

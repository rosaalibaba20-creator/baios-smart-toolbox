package ir.baios.toolbox.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import ir.baios.toolbox.MainActivity
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliMonthCalendar
import ir.baios.toolbox.rooms.AppRoom
import java.util.Calendar

/**
 * Real on-phone reminder alarms: an inexact AlarmManager alarm (no exact
 * -alarm permission needed) fires a notification at the reminder time,
 * then the next occurrence of a repeating reminder is scheduled.
 * Everything stays on the phone; nothing is sent anywhere.
 */
object ReminderAlarmScheduler {
    const val CHANNEL_ID = "baios-reminders"

    private fun requestCode(reminder: RoomReminder): Int =
        (reminder.room.id + ":" + reminder.id).hashCode()

    private fun pendingIntent(context: Context, reminder: RoomReminder): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_ROOM, reminder.room.id)
            putExtra(ReminderAlarmReceiver.EXTRA_ID, reminder.id)
        }
        return PendingIntent.getBroadcast(
            context, requestCode(reminder), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Millis of the next occurrence at the reminder's clock time, or null. */
    fun nextTriggerMillis(reminder: RoomReminder, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (reminder.isDone) return null
        val parts = RoomReminderOps.toLatinDigits(reminder.timeLabel).split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        var date = reminder.nextOccurrence(JalaliCalendar.today()) ?: return null
        repeat(400) {
            val (gy, gm, gd) = JalaliMonthCalendar.toGregorian(date)
            val cal = Calendar.getInstance()
            cal.clear()
            cal.set(gy, gm - 1, gd, hour, minute, 0)
            if (cal.timeInMillis > nowMillis) return cal.timeInMillis
            if (reminder.intervalDays <= 0) return null
            date = reminder.nextOccurrence(date.plusDays(1)) ?: return null
        }
        return null
    }

    fun schedule(context: Context, reminder: RoomReminder) {
        if (!ir.baios.toolbox.notifications.NotificationPrefStore.fromContext(context)
                .shouldNotify(reminder.room, reminder.id)
        ) {
            cancel(context, reminder)
            return
        }
        val trigger = nextTriggerMillis(reminder) ?: return
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, trigger, pendingIntent(context, reminder)
        )
    }

    fun cancel(context: Context, reminder: RoomReminder) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.cancel(pendingIntent(context, reminder))
    }

    fun scheduleAll(context: Context) {
        val store = RoomReminderStore.fromContext(context)
        AppRoom.entries.forEach { room ->
            store.reminders(room).forEach { schedule(context, it) }
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderAlarmScheduler.scheduleAll(context)
            return
        }
        val room = AppRoom.fromId(intent.getStringExtra(EXTRA_ROOM))
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        val store = RoomReminderStore.fromContext(context)
        val reminder = store.reminders(room).firstOrNull { it.id == id } ?: return
        if (reminder.isDone) return
        if (!ir.baios.toolbox.notifications.NotificationPrefStore.fromContext(context)
                .shouldNotify(reminder.room, reminder.id)
        ) return
        showNotification(context, reminder)
        // Repeating reminders: book the next occurrence right away.
        if (reminder.intervalDays > 0) {
            ReminderAlarmScheduler.schedule(context, reminder)
        }
    }

    private fun showNotification(context: Context, reminder: RoomReminder) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    ReminderAlarmScheduler.CHANNEL_ID,
                    "یادآورهای بایوس",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val open = PendingIntent.getActivity(
            context, reminder.id.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ReminderAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⏰ یادآور بایوس")
            .setContentText("${reminder.title} — ساعت ${reminder.timeLabel}")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            manager.notify(reminder.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Notification permission not granted yet; the reminder is
            // still stored and visible in the calendar.
        }
    }

    companion object {
        const val EXTRA_ROOM = "ir.baios.toolbox.extra.REMINDER_ROOM"
        const val EXTRA_ID = "ir.baios.toolbox.extra.REMINDER_ID"
    }
}

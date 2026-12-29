package ir.baios.toolbox.inbox

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.ui.AuroraPalette

/** This is a card in the existing inbox, not a new destination, store or alarm system. */
@Composable
internal fun CommitmentHunterCard(
    context: Context,
    room: AppRoom,
    refreshToken: Int,
    onInboxChanged: () -> Unit
) {
    var input by remember(room) { mutableStateOf("") }
    var proposals by remember(room) { mutableStateOf<List<CommitmentDraft>>(emptyList()) }
    var message by remember(room) { mutableStateOf("") }
    var revision by remember(room) { mutableStateOf(0) }
    var selected by remember(room) { mutableStateOf<CommitmentDraft?>(null) }
    var pending by remember(room) { mutableStateOf<CommitmentPlan?>(null) }
    val store = remember(context) { RoomReminderStore.fromContext(context) }
    val reminders = remember(room, refreshToken, revision) {
        store.reminders(room).filter { !it.isDone }.sortedWith(compareBy({ it.jalaliDate }, { it.timeLabel }))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AuroraPalette.ReadingPanel),
        border = BorderStroke(1.dp, AuroraPalette.Lime.copy(alpha = 0.5f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("شکارچی تعهدات", color = AuroraPalette.Lime, fontWeight = FontWeight.Bold)
            Text("متن یا بخشی از گفت‌وگو را خودتان وارد کنید. بایوس فقط پیشنهاد می‌دهد؛ تا تأیید نکنید چیزی ثبت نمی‌شود.", color = AuroraPalette.Text)
            OutlinedTextField(
                value = input,
                onValueChange = {
                    if (it.length <= CommitmentHunter.MAX_INPUT) { input = it; proposals = emptyList(); message = "" }
                    else message = "حداکثر ۲۰۰۰ نویسه وارد کنید."
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("متن یا گفت‌وگوی انتخابی") },
                placeholder = { Text("فردا ساعت چهار عصر به دوستم زنگ بزنم") },
                minLines = 2, maxLines = 4
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = input.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        proposals = CommitmentHunter.extract(input, JalaliCalendar.today())
                        message = if (proposals.isEmpty()) "تعهد روشنی پیدا نشد. می‌توانید آن را دستی در صندوق ثبت کنید."
                                  else "پیشنهادها را بررسی کنید؛ هنوز چیزی ذخیره نشده است."
                    }
                ) { Text("بررسی تعهدات") }
                OutlinedButton(onClick = { input = ""; proposals = emptyList(); selected = null; pending = null; message = "" }) {
                    Text("پاک‌کردن")
                }
            }
            if (message.isNotBlank()) Text(message, color = AuroraPalette.Text)
            proposals.forEach { draft ->
                key(draft) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AuroraPalette.Inset)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(draft.title, color = AuroraPalette.Text, fontWeight = FontWeight.Bold)
                            Text("تاریخ: ${draft.jalaliDate.ifBlank { "نامشخص" }}  |  ساعت: ${draft.time.ifBlank { "نامشخص" }}", color = AuroraPalette.Text)
                            Text(draft.hintFa, color = AuroraPalette.PaleLime)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { selected = draft }) { Text("بررسی و تأیید") }
                                TextButton(onClick = { proposals = proposals.filterNot { it == draft } }) { Text("رد") }
                            }
                        }
                    }
                }
            }

            Text("تعهدات زمان‌دار در یادآور و تقویم موجود", color = AuroraPalette.Lime, fontWeight = FontWeight.Bold)
            if (reminders.isEmpty()) Text("یادآور فعال ثبت نشده است.", color = AuroraPalette.Text)
            reminders.take(5).forEach { r ->
                Text("${r.title} • ${r.jalaliDate.formatNumericFa()} • ${r.timeLabel}", color = AuroraPalette.Text)
            }
            TextButton(onClick = {
                context.startActivity(Intent(context, RoomRemindersActivity::class.java)
                    .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id))
            }) { Text("دیدن و مدیریت همه یادآورها") }
        }
    }

    selected?.let { draft ->
        var title by remember(draft) { mutableStateOf(draft.title) }
        var date by remember(draft) { mutableStateOf(draft.jalaliDate) }
        var time by remember(draft) { mutableStateOf(draft.time) }
        var error by remember(draft) { mutableStateOf("") }
        if (pending == null) AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("اصلاح پیشنهاد") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اتاق: ${room.titleFa}")
                    OutlinedTextField(title, { title = it.take(INBOX_MAX_TEXT) }, label = { Text("عنوان کار") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(date, { date = it.take(10) }, label = { Text("تاریخ شمسی (۱۴۰۵/۱۰/۰۹)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(time, { time = it.take(5) }, label = { Text("ساعت ۲۴ ساعته (۱۶:۰۰)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("برای موعد دقیق، یادآور موجود در تقویم هم نمایش داده می‌شود؛ کار بدون ساعت در صندوق ذخیره می‌شود.")
                    if (error.isNotBlank()) Text(error)
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        val plan = CommitmentHunter.plan(room, title, date, time, CommitmentDestination.REMINDER)
                        if (plan == null) error = "عنوان، تاریخ و ساعت معتبر لازم است."
                        else pending = plan
                    }) { Text("پیش‌نمایش ثبت یادآور و تقویم") }
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        val plan = CommitmentHunter.plan(room, title, date, time, CommitmentDestination.INBOX)
                        if (plan == null) error = "عنوان و تاریخ معتبر لازم است (تاریخ می‌تواند خالی باشد)."
                        else pending = plan
                    }) { Text("پیش‌نمایش ثبت فقط در صندوق") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { selected = null }) { Text("انصراف") } }
        )
    }

    pending?.let { plan ->
        val timed = plan.destination == CommitmentDestination.REMINDER
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("تأیید نهایی") },
            text = { Text("اتاق: ${plan.room.titleFa}\nکار: ${plan.title}\nتاریخ: ${plan.date ?: "بدون تاریخ"}\n" +
                if (timed) "ساعت: ${plan.time}\nدر یادآور موجود ثبت و در تقویم نمایش داده می‌شود. اعلان طبق تنظیمات و مجوز فعلی گوشی است."
                else "فقط کار در صندوق ذخیره می‌شود؛ ساعت و اعلان ثبت نمی‌شود.") },
            confirmButton = {
                Button(onClick = {
                    // Recheck scope and state at the one explicit write boundary.
                    if (plan.room != room || (room == AppRoom.BUSINESS && !LocalRoomStateStore.load(context).businessActivated)) {
                        message = "دسترسی این اتاق معتبر نیست؛ چیزی ثبت نشد."
                    } else if (timed) {
                        if (CommitmentHunter.existingReminder(plan, store.reminders(room))) {
                            message = "این یادآور قبلاً ثبت شده است؛ تکرار نشد."
                        } else {
                            val created = store.addReminder(room, plan.title, plan.date!!, plan.time!!)
                            if (created == null) message = "ثبت یادآور انجام نشد."
                            else {
                                val scheduled = runCatching { ReminderAlarmScheduler.schedule(context, created) }.isSuccess
                                message = if (scheduled) "یادآور در تقویم و صندوق قابل مشاهده است؛ اعلان طبق تنظیمات گوشی."
                                          else "یادآور ثبت شد؛ آماده‌سازی اعلان ناموفق بود."
                                revision++
                                onInboxChanged()
                            }
                        }
                    } else {
                        if (CommitmentHunter.existingInbox(plan, LocalLifeInboxStore.load(context, room))) {
                            message = "این کار قبلاً در صندوق ثبت شده است؛ تکرار نشد."
                        } else {
                            val created = LocalLifeInboxStore.addItem(context, room, InboxKind.TASK, plan.title, "عمومی", plan.date)
                            message = if (created != null) "کار در صندوق ثبت شد." else "ثبت کار انجام نشد."
                            if (created != null) onInboxChanged()
                        }
                    }
                    if (message != "ثبت یادآور انجام نشد." && message != "ثبت کار انجام نشد." && !message.startsWith("دسترسی")) {
                        proposals = proposals.filterNot { it == selected }
                        if (proposals.isEmpty()) input = ""
                        selected = null
                    }
                    pending = null
                }) { Text("تأیید و ثبت") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("بازگشت و اصلاح") } }
        )
    }
}

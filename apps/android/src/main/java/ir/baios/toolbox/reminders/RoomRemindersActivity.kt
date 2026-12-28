package ir.baios.toolbox.reminders

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.AppRoomOps
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.ROOM_BUSINESS_ENTRY_MESSAGE
import ir.baios.toolbox.rooms.ROOM_DONT_SHOW_AGAIN_LABEL
import ir.baios.toolbox.rooms.RoomState

private val RemBg = AuroraPalette.Ink
private val RemCard = AuroraPalette.ReadingPanel
private val RemDeep = AuroraPalette.Inset
private val RemGold = AuroraPalette.Lime
private val RemSoftText = AuroraPalette.Text
private val RemDone = AuroraPalette.PaleLime

/** Glass shell: business reminders keep the original toolbox purple glass; life reminders use plum glass with lime. */
internal fun reminderPaletteHex(business: Boolean): List<Long> =
    if (business) listOf(0xFF171126, 0xE6261D39, 0xCC110D1D, 0xFFC9BBD7, 0xFFA78BFA)
    else listOf(0xFF1A1015, 0xE6271D21, 0xCC150B10, 0xFFF1DDE4, 0xFFE5FFA4)

/**
 * Room-isolated Solar Hijri (شمسی) reminders screen.
 * Each space («زندگی هوشمند» / «کسب‌وکار هوشمند») shows strictly its own reminders.
 * Business reminders remain hidden until the business room is activated inside the app.
 */
class RoomRemindersActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val requestedRoom = intent?.getStringExtra(EXTRA_ROOM_ID)?.let { AppRoom.fromId(it) }
        setContent {
            GlassScreen {
                RoomRemindersScreen(
                    context = this,
                    requestedRoom = requestedRoom,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.ROOM_ID"
    }
}

@Composable
private fun RoomRemindersScreen(
    context: android.content.Context,
    requestedRoom: AppRoom?,
    onBack: () -> Unit
) {
    val store = remember { RoomReminderStore.fromContext(context) }
    var roomState by remember { mutableStateOf(LocalRoomStateStore.load(context)) }
    var currentRoom by remember {
        mutableStateOf(RoomReminderOps.resolveVisibleRoom(roomState, requestedRoom))
    }
    var reminders by remember(currentRoom) { mutableStateOf(store.reminders(currentRoom)) }

    var smartInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(RoomReminderOps.todayJalaliNumericFa()) }
    var timeInput by remember { mutableStateOf("۰۹:۰۰") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var showBusinessNotice by remember { mutableStateOf(false) }
    var dontShowAgain by remember { mutableStateOf(false) }

    fun saveState(next: RoomState) {
        roomState = next
        LocalRoomStateStore.save(context, next)
    }

    fun switchRoom(target: AppRoom) {
        if (target == AppRoom.BUSINESS && !roomState.businessActivated) return
        val (nextState, shouldShowNotice) = AppRoomOps.switchTo(roomState, target)
        saveState(nextState)
        currentRoom = target
        reminders = store.reminders(target)
        feedback = null
        if (shouldShowNotice) {
            dontShowAgain = false
            showBusinessNotice = true
        }
    }

    val palette = reminderPaletteHex(currentRoom == AppRoom.BUSINESS)
    val remBg = Color(palette[0])
    val remCard = Color(palette[1])
    val remDeep = Color(palette[2])
    val remSoftText = Color(palette[3])
    val remDone = Color(palette[4])
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = RemGold,
        unfocusedBorderColor = remSoftText.copy(alpha = 0.6f),
        focusedLabelColor = RemGold,
        unfocusedLabelColor = remSoftText
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "یادآورهای ${currentRoom.titleFa}",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = RemGold
                    )
                    Text(
                        "تاریخ‌ها شمسی هستند و فقط در همین فضا ذخیره و دیده می‌شوند.",
                        fontSize = 12.sp,
                        color = remSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = RemGold, fontSize = 15.sp)
                }
            }

            if (roomState.businessActivated) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(remDeep)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppRoom.entries.forEach { room ->
                        val selected = currentRoom == room
                        Box(
                            Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) RemGold else Color.Transparent)
                                .semantics {
                                    contentDescription = room.titleFa
                                    role = Role.Tab
                                    this.selected = selected
                                }
                                .clickable { switchRoom(room) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                room.titleFa,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) remBg else Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RemGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, RemGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "فضای فعال: «${currentRoom.titleFa}» — یادآورهای این فضا جدا از فضای دیگر نگهداری می‌شوند و در آن دیده نمی‌شوند.",
                    color = RemGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = remDeep,
                    border = BorderStroke(1.dp, RemGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = remCard),
                border = BorderStroke(1.dp, RemGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "یادآور هوشمند؛ مثل دستیار قبلی با یک جمله",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RemGold
                    )
                    Text(
                        "تاریخ شمسی، ساعت، کار و تکرار را خودش می‌فهمد؛ مثلاً: «یک روز در میان ساعت ۸ صبح ورزش کنم» یا «هر شنبه ساعت ۹ صبح جلسه تیم».",
                        fontSize = 12.sp,
                        color = remSoftText
                    )
                    OutlinedTextField(
                        value = smartInput,
                        onValueChange = { smartInput = it },
                        label = { Text("جمله یادآور") },
                        singleLine = false,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val parsed = PersianReminderParser.parse(smartInput)
                            if (parsed == null) {
                                feedback = "جمله را کامل نفهمیدم؛ کار، ساعت یا تکرار را روشن‌تر بگویید، مثلاً: یک روز در میان ساعت ۸ صبح ورزش کنم."
                            } else {
                                ensureNotificationPermission()
                                val created = store.addReminder(
                                    room = currentRoom,
                                    title = parsed.title,
                                    rawJalaliDate = "${parsed.startDate.year}/${parsed.startDate.month}/${parsed.startDate.day}",
                                    rawTime = parsed.timeLabel,
                                    intervalDays = parsed.intervalDays,
                                    endJalaliDate = parsed.endDate
                                )
                                if (created != null) {
                                    ReminderAlarmScheduler.schedule(context, created)
                                    reminders = store.reminders(currentRoom)
                                    smartInput = ""
                                    feedback = "یادآور تنظیم شد: ${parsed.summaryFa()}؛ در تقویم شمسی هم مشخص است."
                                } else {
                                    feedback = "یادآور ذخیره نشد؛ یک بار دیگر تلاش کنید."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RemGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "تنظیم یادآور هوشمند",
                            color = remBg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = remCard),
                border = BorderStroke(1.dp, RemGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "افزودن یادآور به «${currentRoom.titleFa}»",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RemGold
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("عنوان یادآور") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateInput,
                            onValueChange = { dateInput = it },
                            label = { Text("تاریخ شمسی (۱۴۰۵/۱۰/۰۵)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = timeInput,
                            onValueChange = { timeInput = it },
                            label = { Text("ساعت") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Button(
                        onClick = {
                            val created = store.addReminder(
                                room = currentRoom,
                                title = titleInput,
                                rawJalaliDate = dateInput,
                                rawTime = timeInput
                            )
                            if (created != null) {
                                ensureNotificationPermission()
                                ReminderAlarmScheduler.schedule(context, created)
                                reminders = store.reminders(currentRoom)
                                titleInput = ""
                                feedback = "یادآور «${created.title}» برای ${created.dateLongFa} در «${created.roomLabel}» ذخیره شد."
                            } else {
                                feedback = "لطفاً عنوان را بنویسید و تاریخ شمسی معتبر وارد کنید (مثلاً ۱۴۰۵/۱۰/۰۵)."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RemGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "ذخیره در ${currentRoom.titleFa}",
                            color = remBg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (reminders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = remCard,
                    border = BorderStroke(1.dp, RemGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "هنوز یادآوری در «${currentRoom.titleFa}» ثبت نشده است.",
                        color = remSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                reminders.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = remCard),
                        border = BorderStroke(1.dp, if (item.isDone) remDone.copy(alpha = 0.6f) else RemGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isDone) remSoftText else Color.White,
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RemGold.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        item.roomLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RemGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "تاریخ شمسی: ${item.dateLongFa} (${item.dateNumericFa}) • ساعت ${item.timeLabel} • ${item.repeatLabelFa}" +
                                    (item.endJalaliDate?.let { " تا ${it.formatLongFa()}" } ?: ""),
                                fontSize = 12.sp,
                                color = if (item.isDone) remDone else remSoftText
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        store.toggleDone(currentRoom, item.id)
                                        reminders = store.reminders(currentRoom)
                                        val updated = reminders.firstOrNull { it.id == item.id }
                                        if (updated == null || updated.isDone) {
                                            ReminderAlarmScheduler.cancel(context, item)
                                        } else {
                                            ReminderAlarmScheduler.schedule(context, updated)
                                        }
                                    },
                                    border = BorderStroke(1.dp, remDone.copy(alpha = 0.7f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (item.isDone) "برگرداندن" else "انجام شد",
                                        color = remDone,
                                        fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        ReminderAlarmScheduler.cancel(context, item)
                                        store.deleteReminder(currentRoom, item.id)
                                        reminders = store.reminders(currentRoom)
                                        feedback = "یادآور از «${currentRoom.titleFa}» حذف شد."
                                    },
                                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("حذف", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBusinessNotice) {
        AlertDialog(
            onDismissRequest = {
                saveState(AppRoomOps.acknowledgeBusinessNotice(roomState, dontShowAgain))
                showBusinessNotice = false
            },
            title = { Text(AppRoom.BUSINESS.titleFa) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(ROOM_BUSINESS_ENTRY_MESSAGE, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dontShowAgain = !dontShowAgain }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = dontShowAgain, onCheckedChange = { dontShowAgain = it })
                        Text(ROOM_DONT_SHOW_AGAIN_LABEL, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        saveState(AppRoomOps.acknowledgeBusinessNotice(roomState, dontShowAgain))
                        showBusinessNotice = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RemGold)
                ) {
                    Text("متوجه شدم", color = remBg)
                }
            }
        )
    }
}
